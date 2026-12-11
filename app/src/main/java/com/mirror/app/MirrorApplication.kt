package com.mirror.app

import android.app.Activity
import android.app.Application
import android.os.Bundle
import com.mirror.app.data.AppContainer

class MirrorApplication : Application(), Application.ActivityLifecycleCallbacks {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        registerActivityLifecycleCallbacks(this)
    }

    // Tracks whether the app is visible to the user. When the app goes to the
    // background, the microphone must stop. When it returns, listening resumes.
    var isInForeground = true
        private set

    fun addForegroundListener(listener: (Boolean) -> Unit): () -> Unit {
        foregroundListeners.add(listener)
        listener(isInForeground)
        return { foregroundListeners.remove(listener) }
    }

    private val foregroundListeners = mutableSetOf<(Boolean) -> Unit>()

    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {
    }

    override fun onActivityStarted(activity: Activity) {
    }

    override fun onActivityResumed(activity: Activity) {
        isInForeground = true
        foregroundListeners.forEach { it(true) }
    }

    override fun onActivityPaused(activity: Activity) {
        isInForeground = false
        foregroundListeners.forEach { it(false) }
    }

    override fun onActivityStopped(activity: Activity) {
    }

    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) {
    }

    override fun onActivityDestroyed(activity: Activity) {
    }
}
