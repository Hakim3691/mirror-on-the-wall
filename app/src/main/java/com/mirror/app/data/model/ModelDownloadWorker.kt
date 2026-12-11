package com.mirror.app.data.model

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ListenableWorker
import androidx.work.WorkerParameters
import java.io.File

class ModelDownloadWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): ListenableWorker.Result {
        val manager = ModelDownloadManager(File(applicationContext.filesDir, "models"))
        return try {
            for (artifact in manager.missingArtifacts()) {
                if (manager.download(artifact).isFailure) {
                    return ListenableWorker.Result.retry()
                }
            }
            ListenableWorker.Result.success()
        } catch (_: Exception) {
            ListenableWorker.Result.retry()
        }
    }
}
