package com.mirror.app.ui.model

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.mirror.app.data.model.ModelRepository
import kotlinx.coroutines.launch

class ModelSetupViewModel(
    private val repository: ModelRepository,
) : ViewModel() {

    val state = repository.state

    init {
        viewModelScope.launch { repository.refresh() }
    }

    fun download() {
        viewModelScope.launch { repository.downloadAll() }
    }

    fun retry() {
        download()
    }

    fun refresh() {
        viewModelScope.launch { repository.refresh() }
    }

    fun enqueueBackground(context: Context) {
        repository.enqueueBackgroundDownload(context)
    }

    companion object {
        fun factory(repository: ModelRepository) = viewModelFactory {
            initializer { ModelSetupViewModel(repository) }
        }
    }
}
