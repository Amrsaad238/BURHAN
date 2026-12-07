@file:OptIn(ExperimentalCoroutinesApi::class)

package com.burhan.app.di

import android.content.Context
import androidx.room.Room
import com.burhan.app.BuildConfig
import com.burhan.app.data.auth.AuthRepository
import com.burhan.app.data.auth.GoogleSignInHelper
import com.burhan.app.data.auth.SessionStore
import com.burhan.app.data.db.BurhanDatabase
import com.burhan.app.data.settings.UserSettingsRepository
import com.burhan.app.ui.theme.ThemeMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import java.util.concurrent.ConcurrentHashMap

/** Manual dependency injection (no Hilt) to keep the build simple. */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val database: BurhanDatabase by lazy {
        Room.databaseBuilder(appContext, BurhanDatabase::class.java, "burhan.db").build()
    }
    val sessionStore: SessionStore by lazy { SessionStore(appContext) }
    val authRepository: AuthRepository by lazy { AuthRepository(database.userDao(), sessionStore) }
    val googleSignIn: GoogleSignInHelper by lazy {
        GoogleSignInHelper(appContext, BuildConfig.GOOGLE_WEB_CLIENT_ID)
    }

    private val settingsCache = ConcurrentHashMap<String, UserSettingsRepository>()

    fun settingsFor(userId: String): UserSettingsRepository =
        settingsCache.getOrPut(userId) { UserSettingsRepository(appContext, userId, appScope) }

    /** Theme of the signed-in account; dark before sign-in. */
    val themeModeFlow: Flow<ThemeMode> by lazy {
        sessionStore.currentUserId.flatMapLatest { id ->
            if (id == null) flowOf(ThemeMode.DARK) else settingsFor(id).themeMode
        }
    }
}
