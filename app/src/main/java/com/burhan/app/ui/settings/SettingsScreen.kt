package com.burhan.app.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.DoNotDisturbOn
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.burhan.app.BuildConfig
import com.burhan.app.R
import com.burhan.app.data.db.AuthProvider
import com.burhan.app.data.db.UserEntity
import com.burhan.app.data.settings.UserSettingsRepository
import com.burhan.app.ui.components.BurhanCard
import com.burhan.app.ui.components.BurhanChoiceTile
import com.burhan.app.ui.components.BurhanDialog
import com.burhan.app.ui.components.BurhanSecondaryButton
import com.burhan.app.ui.components.BurhanTopBar
import com.burhan.app.ui.components.SectionTitle
import com.burhan.app.ui.theme.ThemeMode
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    user: UserEntity,
    settings: UserSettingsRepository,
    onLogout: () -> Unit,
    onOpenAdhanSettings: () -> Unit = {},
    onOpenDndSettings: () -> Unit = {},
) {
    val themeMode by settings.themeMode.collectAsStateWithLifecycle(initialValue = ThemeMode.DARK)
    val scope = rememberCoroutineScope()
    var confirmLogout by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        BurhanTopBar(stringResource(R.string.settings_title))

        SectionTitle(stringResource(R.string.settings_account))
        BurhanCard {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = user.displayName.trim().take(1),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Column(Modifier.weight(1f)) {
                    Text(user.displayName, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = user.email,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = stringResource(
                            if (user.provider == AuthProvider.GOOGLE) R.string.settings_provider_google
                            else R.string.settings_provider_password,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        SectionTitle(stringResource(R.string.settings_appearance))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ThemeChoice(R.string.theme_dark, ThemeMode.DARK, themeMode, Modifier.weight(1f)) {
                scope.launch { settings.setThemeMode(it) }
            }
            ThemeChoice(R.string.theme_light, ThemeMode.LIGHT, themeMode, Modifier.weight(1f)) {
                scope.launch { settings.setThemeMode(it) }
            }
            ThemeChoice(R.string.theme_system, ThemeMode.SYSTEM, themeMode, Modifier.weight(1f)) {
                scope.launch { settings.setThemeMode(it) }
            }
        }

        SectionTitle(stringResource(R.string.settings_prayer_alerts))
        BurhanSecondaryButton(
            text = stringResource(R.string.settings_adhan),
            onClick = onOpenAdhanSettings,
            icon = Icons.Filled.NotificationsActive,
        )
        BurhanSecondaryButton(
            text = stringResource(R.string.settings_dnd),
            onClick = onOpenDndSettings,
            icon = Icons.Filled.DoNotDisturbOn,
        )

        SectionTitle(stringResource(R.string.settings_about))
        BurhanCard {
            Text(stringResource(R.string.about_version, BuildConfig.VERSION_NAME), style = MaterialTheme.typography.bodyLarge)
            Text(
                text = stringResource(R.string.about_phase),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Spacer(Modifier.height(4.dp))
        BurhanSecondaryButton(
            text = stringResource(R.string.settings_logout),
            onClick = { confirmLogout = true },
            icon = Icons.AutoMirrored.Filled.ExitToApp,
        )
        Spacer(Modifier.height(16.dp))
    }

    if (confirmLogout) {
        BurhanDialog(
            title = stringResource(R.string.logout_confirm_title),
            message = stringResource(R.string.logout_confirm_message),
            confirmText = stringResource(R.string.confirm_logout_yes),
            dismissText = stringResource(R.string.cancel),
            onConfirm = {
                confirmLogout = false
                onLogout()
            },
            onDismiss = { confirmLogout = false },
        )
    }
}

@Composable
private fun ThemeChoice(
    labelRes: Int,
    mode: ThemeMode,
    current: ThemeMode,
    modifier: Modifier,
    onSelect: (ThemeMode) -> Unit,
) {
    BurhanChoiceTile(
        text = stringResource(labelRes),
        selected = current == mode,
        onClick = { onSelect(mode) },
        modifier = modifier,
    )
}
