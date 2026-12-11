package com.mirror.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.mirror.app.data.AppContainer
import com.mirror.app.data.model.ModelRepository
import com.mirror.app.data.model.ModelSetupState
import com.mirror.app.data.onboarding.OnboardingRepository
import com.mirror.app.ui.main.MainScreen
import com.mirror.app.ui.model.ModelSetupScreen
import com.mirror.app.ui.model.ModelSetupViewModel
import com.mirror.app.ui.onboarding.OnboardingScreen
import com.mirror.app.ui.onboarding.OnboardingViewModel
import com.mirror.app.ui.theme.MirrorCanvas
import com.mirror.app.ui.theme.ThroneGold
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface RootUiState {
    data object Loading : RootUiState
    data object Onboarding : RootUiState
    data object ModelSetup : RootUiState
    data object Main : RootUiState
}

class RootViewModel(
    onboardingRepository: OnboardingRepository,
    modelRepository: ModelRepository,
) : ViewModel() {

    val state: StateFlow<RootUiState> = combine(
        onboardingRepository.state,
        modelRepository.state,
    ) { onboarding, models ->
        when {
            !onboarding.complete -> RootUiState.Onboarding
            models is ModelSetupState.Ready -> RootUiState.Main
            else -> RootUiState.ModelSetup
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = RootUiState.Loading,
    )

    init {
        viewModelScope.launch { modelRepository.refresh() }
    }

    companion object {
        fun factory(container: AppContainer) = viewModelFactory {
            initializer {
                RootViewModel(
                    onboardingRepository = container.onboardingRepository,
                    modelRepository = container.modelRepository,
                )
            }
        }
    }
}

@Composable
fun MirrorApp(container: AppContainer) {
    val rootViewModel: RootViewModel = viewModel(factory = RootViewModel.factory(container))
    val state by rootViewModel.state.collectAsStateWithLifecycle()

    when (state) {
        RootUiState.Loading -> LoadingScreen()
        RootUiState.Onboarding -> {
            val onboardingViewModel: OnboardingViewModel = viewModel(
                factory = OnboardingViewModel.factory(container.onboardingRepository),
            )
            OnboardingScreen(onboardingViewModel)
        }
        RootUiState.ModelSetup -> {
            val modelViewModel: ModelSetupViewModel = viewModel(
                factory = ModelSetupViewModel.factory(container.modelRepository),
            )
            ModelSetupScreen(modelViewModel)
        }
        RootUiState.Main -> MainScreen()
    }
}

@Composable
private fun LoadingScreen() {
    Surface(color = MirrorCanvas, modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = ThroneGold)
        }
    }
}
