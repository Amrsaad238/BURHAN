package com.burhan.app

import android.app.Application
import com.burhan.app.di.AppContainer
import com.burhan.app.domain.prayer.PrayerSystem
import com.burhan.app.widget.WidgetUpdateScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

class BurhanApp : Application() {
    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        // If a widget is already on the home screen, make sure its update chain is alive (no-op otherwise).
        WidgetUpdateScheduler.ensureScheduledIfWidgetPresent(this)
        // Phase 3: prayer alarms follow the signed-in account (sign-in, app start, sign-out).
        appScope.launch {
            container.sessionStore.currentUserId.distinctUntilChanged().collect { id ->
                if (id == null) PrayerSystem.onLogout(this@BurhanApp) else PrayerSystem.onLogin(this@BurhanApp)
            }
        }
    }
}
