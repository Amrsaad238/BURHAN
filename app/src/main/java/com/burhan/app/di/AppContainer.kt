@file:OptIn(ExperimentalCoroutinesApi::class)

package com.burhan.app.di

import android.content.Context
import androidx.room.Room
import com.burhan.app.BuildConfig
import com.burhan.app.data.auth.AuthRepository
import com.burhan.app.data.auth.GoogleSignInHelper
import com.burhan.app.data.auth.SessionStore
import com.burhan.app.data.db.BurhanDatabase
import com.burhan.app.data.db.MIGRATION_1_2
import com.burhan.app.data.location.DeviceLocationClient
import com.burhan.app.data.prayer.PrayerRepository
import com.burhan.app.data.settings.UserSettingsRepository
import com.burhan.app.ui.theme.ThemeMode
import com.burhan.app.data.local.quran.QuranDatabase
import com.burhan.app.data.repository.QuranRepository
import com.burhan.app.data.repository.TafsirRepository
import com.burhan.app.domain.quran.QuranAudioPlayer
import com.burhan.app.widget.PrayerWidget
import androidx.glance.appwidget.updateAll
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap

/** Manual dependency injection (no Hilt) to keep the build simple. */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val database: BurhanDatabase by lazy {
        Room.databaseBuilder(appContext, BurhanDatabase::class.java, "burhan.db")
            .addMigrations(MIGRATION_1_2)
            .build()
    }
    val sessionStore: SessionStore by lazy { SessionStore(appContext) }
    val authRepository: AuthRepository by lazy { AuthRepository(database.userDao(), sessionStore) }
    val googleSignIn: GoogleSignInHelper by lazy {
        GoogleSignInHelper(appContext, BuildConfig.GOOGLE_WEB_CLIENT_ID)
    }

    // Phase 2
    val prayerRepository: PrayerRepository by lazy { PrayerRepository(database.prayerDayDao()) }
    val deviceLocation: DeviceLocationClient by lazy { DeviceLocationClient(appContext) }

    private val settingsCache = ConcurrentHashMap<String, UserSettingsRepository>()

    fun settingsFor(userId: String): UserSettingsRepository =
        settingsCache.getOrPut(userId) { UserSettingsRepository(appContext, userId, appScope) }

    /** Theme of the signed-in account; dark before sign-in. */
    val themeModeFlow: Flow<ThemeMode> by lazy {
        sessionStore.currentUserId.flatMapLatest { id ->
            if (id == null) flowOf(ThemeMode.DARK) else settingsFor(id).themeMode
        }
    }

    // Phase 4: Quran
    val quranDatabase: QuranDatabase by lazy { QuranDatabase.getInstance(appContext) }
    val quranRepository: QuranRepository by lazy { QuranRepository(quranDatabase) }
    val quranAudioPlayer: QuranAudioPlayer by lazy { QuranAudioPlayer(appContext) }
    val tafsirRepository: TafsirRepository by lazy { TafsirRepository(appContext) }

    init {
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            quranRepository.populateIfEmpty(appContext)
        }
    }

    /** Re-draws every placed prayer widget (after a city/location change). Never throws. */
    suspend fun refreshWidgets() {
        try {
            PrayerWidget().updateAll(appContext)
            com.burhan.app.work.PrayerTimeUpdateWorker.enqueueNow(appContext) // Phase 3: re-schedule adhan for the new place
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // The widget is optional; a failed refresh must never affect the app.
        }
    }
}
