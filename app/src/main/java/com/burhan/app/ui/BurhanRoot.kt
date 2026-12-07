package com.burhan.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.burhan.app.ui.app.AppViewModel
import com.burhan.app.ui.app.SessionState
import com.burhan.app.ui.auth.AuthNavHost
import com.burhan.app.ui.main.MainShell
import com.burhan.app.ui.splash.SplashScreen
import com.burhan.app.ui.theme.BurhanMotion
import kotlinx.coroutines.delay

@Composable
fun BurhanRoot(appViewModel: AppViewModel, factory: ViewModelProvider.Factory) {
    val session by appViewModel.sessionState.collectAsStateWithLifecycle()
    var splashDone by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!splashDone) delay(BurhanMotion.SplashMillis)
        splashDone = true
    }

    when (val current = session) {
        SessionState.Loading -> SplashScreen()
        SessionState.LoggedOut -> if (splashDone) AuthNavHost(factory) else SplashScreen()
        is SessionState.LoggedIn -> if (splashDone) {
            val settings = remember(current.user.id) { appViewModel.settingsFor(current.user.id) }
            MainShell(user = current.user, settings = settings, onLogout = appViewModel::logout)
        } else {
            SplashScreen()
        }
    }
}
