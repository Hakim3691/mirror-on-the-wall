package com.mirror.app.data

import android.content.Context
import androidx.datastore.preferences.preferencesDataStore
import com.mirror.app.data.model.ModelDownloadManager
import com.mirror.app.data.model.ModelRepository
import com.mirror.app.data.onboarding.OnboardingRepository
import java.io.File

private val Context.onboardingDataStore by preferencesDataStore(name = "mirror_onboarding")

class AppContainer(context: Context) {

    private val appContext = context.applicationContext

    val onboardingRepository = OnboardingRepository(appContext.onboardingDataStore)

    val modelDownloadManager = ModelDownloadManager(File(appContext.filesDir, "models"))

    val modelRepository = ModelRepository(modelDownloadManager)
}
