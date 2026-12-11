package com.mirror.app.ui.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.mirror.app.data.onboarding.BiologyPool
import com.mirror.app.data.onboarding.OnboardingRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class OnboardingStep {
    WELCOME,
    AGE,
    NOTICE,
    POOL,
    READY,
}

data class OnboardingUiState(
    val step: OnboardingStep = OnboardingStep.WELCOME,
    val ageConfirmed: Boolean = false,
    val noticeAccepted: Boolean = false,
    val biologyPool: BiologyPool? = null,
    val saving: Boolean = false,
) {
    val canContinue: Boolean
        get() = when (step) {
            OnboardingStep.WELCOME -> true
            OnboardingStep.AGE -> ageConfirmed
            OnboardingStep.NOTICE -> noticeAccepted
            OnboardingStep.POOL -> biologyPool != null
            OnboardingStep.READY -> true
        }
}

class OnboardingViewModel(
    private val repository: OnboardingRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(OnboardingUiState())
    val uiState = _uiState.asStateFlow()

    fun next() {
        val state = _uiState.value
        if (!state.canContinue || state.saving) return

        when (state.step) {
            OnboardingStep.WELCOME -> _uiState.update { it.copy(step = OnboardingStep.AGE) }
            OnboardingStep.AGE -> _uiState.update { it.copy(step = OnboardingStep.NOTICE) }
            OnboardingStep.NOTICE -> _uiState.update { it.copy(step = OnboardingStep.POOL) }
            OnboardingStep.POOL -> _uiState.update { it.copy(step = OnboardingStep.READY) }
            OnboardingStep.READY -> finish()
        }
    }

    fun back() {
        val state = _uiState.value
        if (state.saving) return

        val previous = when (state.step) {
            OnboardingStep.WELCOME -> OnboardingStep.WELCOME
            OnboardingStep.AGE -> OnboardingStep.WELCOME
            OnboardingStep.NOTICE -> OnboardingStep.AGE
            OnboardingStep.POOL -> OnboardingStep.NOTICE
            OnboardingStep.READY -> OnboardingStep.POOL
        }
        _uiState.update { it.copy(step = previous) }
    }

    fun setAgeConfirmed(value: Boolean) {
        _uiState.update { it.copy(ageConfirmed = value) }
    }

    fun setNoticeAccepted(value: Boolean) {
        _uiState.update { it.copy(noticeAccepted = value) }
    }

    fun setPool(pool: BiologyPool) {
        _uiState.update { it.copy(biologyPool = pool) }
    }

    private fun finish() {
        val state = _uiState.value
        val pool = state.biologyPool ?: return
        if (!state.ageConfirmed || !state.noticeAccepted) return

        viewModelScope.launch {
            _uiState.update { it.copy(saving = true) }
            runCatching {
                repository.setAgeConfirmed(true)
                repository.setNoticeAccepted(true)
                repository.setBiologyPool(pool)
                repository.completeOnboarding()
            }.onFailure {
                _uiState.update { it.copy(saving = false) }
            }
        }
    }

    companion object {
        fun factory(repository: OnboardingRepository) = viewModelFactory {
            initializer { OnboardingViewModel(repository) }
        }
    }
}
