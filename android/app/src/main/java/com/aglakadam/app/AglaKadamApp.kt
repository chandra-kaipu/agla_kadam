package com.aglakadam.app

import android.app.Application
import com.aglakadam.app.di.AppContainer

class AglaKadamApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        System.loadLibrary("sqlcipher")
        container = AppContainer(this)
    }

    override fun onTerminate() {
        container.voiceSpeaker.shutdown()
        super.onTerminate()
    }
}
