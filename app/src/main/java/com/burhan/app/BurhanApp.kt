package com.burhan.app

import android.app.Application
import com.burhan.app.di.AppContainer
import com.burhan.app.widget.WidgetUpdateScheduler

class BurhanApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        // If a widget is already on the home screen, make sure its update chain is alive (no-op otherwise).
        WidgetUpdateScheduler.ensureScheduledIfWidgetPresent(this)
    }
}
