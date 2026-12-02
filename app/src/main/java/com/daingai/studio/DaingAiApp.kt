package com.daingai.studio

import android.app.Application
import com.daingai.studio.di.AppContainer

class DaingAiApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
