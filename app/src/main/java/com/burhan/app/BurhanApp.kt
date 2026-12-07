package com.burhan.app

import android.app.Application
import com.burhan.app.di.AppContainer

class BurhanApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
