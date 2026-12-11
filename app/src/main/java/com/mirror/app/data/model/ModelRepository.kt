package com.mirror.app.data.model

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

sealed interface ModelSetupState {
    data object Checking : ModelSetupState
    data object Ready : ModelSetupState
    data class Missing(
        val missing: List<ModelArtifact>,
        val totalBytes: Long,
    ) : ModelSetupState

    data class Downloading(
        val progress: Float,
        val currentName: String,
    ) : ModelSetupState

    data class Error(val message: String) : ModelSetupState
}

class ModelRepository(private val manager: ModelDownloadManager) {

    private val _state = MutableStateFlow<ModelSetupState>(ModelSetupState.Checking)
    val state: StateFlow<ModelSetupState> = _state.asStateFlow()

    private val downloadMutex = Mutex()

    suspend fun refresh() {
        val missing = manager.missingArtifacts()
        _state.value = if (missing.isEmpty()) {
            ModelSetupState.Ready
        } else {
            ModelSetupState.Missing(missing, missing.sumOf { it.expectedBytes })
        }
    }

    suspend fun downloadAll() = downloadMutex.withLock {
        val missing = manager.missingArtifacts()
        if (missing.isEmpty()) {
            _state.value = ModelSetupState.Ready
            return@withLock
        }

        val total = missing.sumOf { it.expectedBytes }.coerceAtLeast(1L)
        var completed = 0L

        for (artifact in missing) {
            _state.value = ModelSetupState.Downloading(
                progress = completed.toFloat() / total,
                currentName = artifact.displayName,
            )

            var failed = false
            manager.download(artifact) { read, _ ->
                val overall = (completed + read).coerceAtMost(total)
                _state.value = ModelSetupState.Downloading(
                    progress = overall.toFloat() / total,
                    currentName = artifact.displayName,
                )
            }.onFailure { error ->
                failed = true
                _state.value = ModelSetupState.Error(error.message ?: "Download failed")
            }

            if (failed) {
                return@withLock
            }
            completed += artifact.expectedBytes
        }

        _state.value = ModelSetupState.Ready
    }

    fun enqueueBackgroundDownload(context: Context) {
        val request = OneTimeWorkRequestBuilder<ModelDownloadWorker>()
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build(),
            )
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            "mirror-model-download",
            ExistingWorkPolicy.KEEP,
            request,
        )
    }
}
