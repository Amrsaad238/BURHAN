package com.burhan.app.ui.main

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.derivedStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.burhan.app.BurhanApp
import com.burhan.app.R
import com.burhan.app.data.db.UserEntity
import com.burhan.app.data.settings.UserSettingsRepository
import com.burhan.app.ui.calendar.CalendarScreen
import com.burhan.app.ui.components.BottomBarItem
import com.burhan.app.ui.components.BurhanBottomBar
import com.burhan.app.ui.components.BurhanScreenBackground
import com.burhan.app.ui.components.BurhanTopBar
import com.burhan.app.ui.components.EmptyState
import com.burhan.app.ui.home.HomeScreen
import com.burhan.app.ui.prayer.PrayerTimesScreen
import com.burhan.app.ui.prayer.PrayerViewModel
import com.burhan.app.ui.prayer.PrayerViewModelFactory
import com.burhan.app.ui.quran.QuranMainScreen
import com.burhan.app.ui.quran.QuranRtl
import com.burhan.app.ui.settings.AdhanSettingsScreen
import com.burhan.app.ui.settings.DndSettingsScreen
import com.burhan.app.ui.settings.SettingsScreen
import com.burhan.app.ui.theme.BurhanMotion
import com.burhan.quran.ui.QuranSection
import androidx.navigation.NavType
import androidx.navigation.navArgument

private object Routes {
    const val HOME = "home"
    const val PRAYER = "prayer"
    const val CALENDAR = "calendar"
    const val QURAN = "quran"
    const val ADHKAR = "adhkar"
    const val MORE = "more"
    const val ADHAN_SETTINGS = "adhan_settings"
    const val DND_SETTINGS = "dnd_settings"
}

private enum class MainTab(val route: String, val labelRes: Int, val icon: ImageVector, val phase: Int) {
    Home(Routes.HOME, R.string.tab_home, Icons.Filled.Home, 2),
    Prayer(Routes.PRAYER, R.string.tab_prayer, Icons.Filled.Schedule, 2),
    Quran(Routes.QURAN, R.string.tab_quran, Icons.AutoMirrored.Filled.MenuBook, 4),
    Adhkar(Routes.ADHKAR, R.string.tab_adhkar, Icons.Filled.Favorite, 5),
    More(Routes.MORE, R.string.tab_more, Icons.Filled.GridView, 1),
}

/**
 * Main shell: five-tab bottom bar (RTL: "الرئيسية" is on the right) driving a NavHost.
 * Home / Prayer / Calendar are real (Phase 2). Quran and Adhkar are not built yet and say so honestly.
 * The Calendar is a pushed screen under the Prayer tab. "المزيد" shows the real settings.
 */
@Composable
fun MainShell(user: UserEntity, settings: UserSettingsRepository, onLogout: () -> Unit) {
    val context = LocalContext.current
    val container = remember { (context.applicationContext as BurhanApp).container }
    val prayerFactory = remember(user.id) { PrayerViewModelFactory(container, user.id) }
    val prayerVm: PrayerViewModel = viewModel(key = "prayer_${user.id}", factory = prayerFactory)

    // ---- location permission: asked once on first use; the same launcher serves the settings switch ----
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        prayerVm.onPermissionResult(granted)
    }
    val requestLocationPermission: () -> Unit = {
        permissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
    }
    val prayerPrefs by prayerVm.prefs.collectAsStateWithLifecycle()
    LaunchedEffect(prayerPrefs?.autoLocation, prayerPrefs?.permissionAsked) {
        val current = prayerPrefs ?: return@LaunchedEffect
        if (current.autoLocation && !current.permissionAsked && !prayerVm.hasLocationPermission()) {
            requestLocationPermission()
        }
    }
    LaunchedEffect(user.id) { prayerVm.onAppStart() }
    LifecycleEventEffect(Lifecycle.Event.ON_START) { prayerVm.onAppStart() }

    // ---- navigation ----
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val route = backStackEntry?.destination?.route
    val tabs = MainTab.entries
    val selectedIndex = tabs.indexOfFirst { tab ->
        tab.route == route ||
            (tab == MainTab.Prayer && route == Routes.CALENDAR) ||
            (tab == MainTab.More && (route == Routes.ADHAN_SETTINGS || route == Routes.DND_SETTINGS))
    }.coerceAtLeast(0)
    val items = tabs.map { BottomBarItem(stringResource(it.labelRes), it.icon) }

    // Hide bottom bar on Quran routes (QuranSection + reader + about)
    val hideBottomBar = remember(navController) {
        derivedStateOf {
            val route = navController.currentBackStackEntryAsState().value?.destination?.route
            route?.startsWith("quran") == true
        }
    }

    val openCalendar: () -> Unit = {
        navController.navigate(Routes.CALENDAR) { launchSingleTop = true }
    }

    BurhanScreenBackground {
        Scaffold(
            containerColor = Color.Transparent,
            bottomBar = {
                if (!hideBottomBar.value) {
                    BurhanBottomBar(items, selectedIndex, onSelect = { index ->
                        navController.navigate(tabs[index].route) {
                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    })
                }
            },
        ) { padding ->
            Box(Modifier.fillMaxSize().padding(padding)) {
                NavHost(
                    navController = navController,
                    startDestination = Routes.HOME,
                    modifier = Modifier.fillMaxSize(),
                    enterTransition = { fadeIn(tween(BurhanMotion.Short)) },
                    exitTransition = { fadeOut(tween(BurhanMotion.Short)) },
                    popEnterTransition = { fadeIn(tween(BurhanMotion.Short)) },
                    popExitTransition = { fadeOut(tween(BurhanMotion.Short)) },
                ) {
                    composable(Routes.HOME) {
                        HomeScreen(vm = prayerVm, onOpenCalendar = openCalendar)
                    }
                    composable(Routes.PRAYER) {
                        PrayerTimesScreen(
                            vm = prayerVm,
                            onOpenCalendar = openCalendar,
                            onRequestLocationPermission = requestLocationPermission,
                        )
                    }
                    composable(Routes.CALENDAR) {
                        CalendarScreen(vm = prayerVm, onBack = { navController.popBackStack() })
                    }
                    // --- Quran Routes (Phase 4) ---
                    composable(Routes.QURAN) {
                        QuranRtl {
                            QuranSection(
                                accountId = user.id,
                                onExit = { navController.popBackStack() }
                            )
                        }
                    }
                    composable(
                        route = "quran_reader/{surahId}?ayah={ayah}",
                        arguments = listOf(
                            navArgument("surahId") { type = NavType.IntType },
                            navArgument("ayah") { type = NavType.IntType; defaultValue = 1 }
                        )
                    ) { backStackEntry ->
                        val surahId = backStackEntry.arguments?.getInt("surahId") ?: 1
                        val ayah = backStackEntry.arguments?.getInt("ayah") ?: 1
                        QuranRtl {
                            com.burhan.app.ui.quran.QuranReaderScreen(
                                userId = user.id,
                                surahId = surahId,
                                startAyah = ayah,
                                repository = container.quranRepository,
                                tafsirRepository = container.tafsirRepository,
                                audioPlayer = container.quranAudioPlayer,
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                    composable("quran_about") {
                        QuranRtl { com.burhan.app.ui.quran.QuranAboutScreen(onBack = { navController.popBackStack() }) }
                    }
                    composable(Routes.ADHKAR) { NotBuiltYet(MainTab.Adhkar) }
                    composable(Routes.MORE) {
                        SettingsScreen(
                            user = user,
                            settings = settings,
                            onLogout = onLogout,
                            onOpenAdhanSettings = { navController.navigate(Routes.ADHAN_SETTINGS) { launchSingleTop = true } },
                            onOpenDndSettings = { navController.navigate(Routes.DND_SETTINGS) { launchSingleTop = true } },
                        )
                    }
                    composable(Routes.ADHAN_SETTINGS) { AdhanSettingsScreen(userId = user.id) }
                    composable(Routes.DND_SETTINGS) { DndSettingsScreen(userId = user.id) }
                }
            }
        }
    }
}

@Composable
private fun NotBuiltYet(tab: MainTab) {
    Column(Modifier.fillMaxSize()) {
        BurhanTopBar(stringResource(tab.labelRes))
        EmptyState(
            icon = tab.icon,
            title = stringResource(tab.labelRes),
            message = stringResource(R.string.coming_message, tab.phase),
        )
    }
}
