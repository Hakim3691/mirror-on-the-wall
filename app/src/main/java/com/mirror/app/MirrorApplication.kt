package com.mirror.app

import android.app.Application
import com.mirror.app.data.AppContainer

class MirrorApplication : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
