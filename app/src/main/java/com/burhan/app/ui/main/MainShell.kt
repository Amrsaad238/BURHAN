package com.burhan.app.ui.main

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import com.burhan.app.R
import com.burhan.app.data.db.UserEntity
import com.burhan.app.data.settings.UserSettingsRepository
import com.burhan.app.ui.components.BottomBarItem
import com.burhan.app.ui.components.BurhanBottomBar
import com.burhan.app.ui.components.BurhanScreenBackground
import com.burhan.app.ui.components.BurhanTopBar
import com.burhan.app.ui.components.EmptyState
import com.burhan.app.ui.settings.SettingsScreen
import com.burhan.app.ui.theme.BurhanMotion

private enum class MainTab(val labelRes: Int, val icon: ImageVector, val phase: Int) {
    Home(R.string.tab_home, Icons.Filled.Home, 2),
    Prayer(R.string.tab_prayer, Icons.Filled.Schedule, 2),
    Quran(R.string.tab_quran, Icons.AutoMirrored.Filled.MenuBook, 4),
    Adhkar(R.string.tab_adhkar, Icons.Filled.Favorite, 5),
    More(R.string.tab_more, Icons.Filled.GridView, 1),
}

/**
 * Phase 1 shell: five-tab bottom bar (RTL: "الرئيسية" is on the right). Sections that are not built yet
 * show an honest empty state — no fake content. "المزيد" shows the real settings built so far.
 */
@Composable
fun MainShell(user: UserEntity, settings: UserSettingsRepository, onLogout: () -> Unit) {
    var selected by rememberSaveable { mutableIntStateOf(0) }
    val tabs = MainTab.entries
    val items = tabs.map { BottomBarItem(stringResource(it.labelRes), it.icon) }

    BurhanScreenBackground {
        Scaffold(
            containerColor = Color.Transparent,
            bottomBar = { BurhanBottomBar(items, selected, onSelect = { selected = it }) },
        ) { padding ->
            Box(Modifier.fillMaxSize().padding(padding)) {
                Crossfade(
                    targetState = selected,
                    animationSpec = tween(BurhanMotion.Short),
                    label = "mainTab",
                ) { index ->
                    val tab = tabs[index]
                    if (tab == MainTab.More) {
                        SettingsScreen(user = user, settings = settings, onLogout = onLogout)
                    } else {
                        Column(Modifier.fillMaxSize()) {
                            BurhanTopBar(stringResource(tab.labelRes))
                            EmptyState(
                                icon = tab.icon,
                                title = stringResource(tab.labelRes),
                                message = stringResource(R.string.coming_message, tab.phase),
                            )
                        }
                    }
                }
            }
        }
    }
}
