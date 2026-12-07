package com.burhan.app.ui.settings

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import com.burhan.app.data.preferences.PrayerConfig
import com.burhan.app.data.preferences.PrayerSettingsRepository
import com.burhan.app.domain.prayer.AdhanPlayerService
import com.burhan.app.domain.prayer.Prayer
import com.burhan.app.domain.prayer.PrayerTimeScheduler
import com.burhan.app.work.PrayerTimeUpdateWorker
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdhanSettingsScreen(userId: String) {
    val context = LocalContext.current
    val repo = remember { PrayerSettingsRepository(context) }
    val scope = rememberCoroutineScope()
    val configs by remember(userId) { repo.allPrayerConfigs(userId) }.collectAsState(initial = emptyMap())

    val tick = rememberResumeTick()
    val notificationsOk = remember(tick) { NotificationManagerCompat.from(context).areNotificationsEnabled() }
    val exactOk = remember(tick) { PrayerTimeScheduler(context).canScheduleExactAlarms() }
    val hasAudio = remember { AdhanPlayerService.hasAnyAudio(context) }

    var askedNotificationOnce by rememberSaveable { mutableStateOf(false) }
    val notificationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        PrayerTimeUpdateWorker.enqueueNow(context)
    }

    // أي تغيير في الإعدادات يعيد جدولة التنبيهات
    fun change(block: suspend () -> Unit) {
        scope.launch {
            block()
            PrayerTimeUpdateWorker.enqueueNow(context)
        }
    }

    SettingsList("إعدادات الأذان") {
        if (!notificationsOk) {
            item {
                SettingsCard(background = PrayerUiColors.Warning) {
                    Text(
                        "الإشعارات مقفولة، فمش هتوصلك تنبيهات الصلاة.",
                        color = PrayerUiColors.Ivory,
                        fontSize = 15.sp
                    )
                    OutlinedButton(onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !askedNotificationOnce) {
                            askedNotificationOnce = true
                            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            openNotificationSettings(context)
                        }
                    }) { Text("السماح بالإشعارات") }
                }
            }
        }
        if (!exactOk) {
            item {
                SettingsCard(background = PrayerUiColors.Warning) {
                    Text(
                        "صلاحية المنبّه الدقيق مقفولة، فالأذان ممكن يتأخر كام دقيقة.",
                        color = PrayerUiColors.Ivory,
                        fontSize = 15.sp
                    )
                    OutlinedButton(onClick = { openExactAlarmSettings(context) }) { Text("منح الصلاحية") }
                }
            }
        }
        if (!hasAudio) {
            item {
                SettingsCard {
                    Text(
                        "ملف صوت الأذان مش مضاف للتطبيق، فهيظهر إشعار واهتزاز ونص الأذان بدل الصوت.",
                        color = PrayerUiColors.SoftGold,
                        fontSize = 13.sp
                    )
                }
            }
        }

        items(Prayer.values().toList()) { prayer ->
            val cfg = configs[prayer] ?: PrayerConfig.defaultFor(prayer)
            SettingsCard {
                Text(prayer.arabicName, color = PrayerUiColors.SoftGold, fontSize = 18.sp, fontWeight = FontWeight.Bold)

                SwitchRow(
                    label = "تشغيل الأذان",
                    checked = cfg.adhanEnabled,
                    onChange = { v -> change { repo.setAdhanEnabled(userId, prayer, v) } }
                )

                if (cfg.adhanEnabled) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = cfg.adhanSound == PrayerConfig.SOUND_FULL,
                            onClick = { change { repo.setAdhanSound(userId, prayer, PrayerConfig.SOUND_FULL) } },
                            label = { Text("أذان كامل") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = PrayerUiColors.SoftGold,
                                selectedLabelColor = PrayerUiColors.DeepNavy
                            )
                        )
                        FilterChip(
                            selected = cfg.adhanSound == PrayerConfig.SOUND_ALERT,
                            onClick = { change { repo.setAdhanSound(userId, prayer, PrayerConfig.SOUND_ALERT) } },
                            label = { Text("إشعار واهتزاز") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = PrayerUiColors.SoftGold,
                                selectedLabelColor = PrayerUiColors.DeepNavy
                            )
                        )
                    }
                } else {
                    SwitchRow(
                        label = "إشعار وقت الصلاة",
                        checked = cfg.notifyAtPrayer,
                        onChange = { v -> change { repo.setNotifyAtPrayer(userId, prayer, v) } }
                    )
                }

                StepperRow(
                    label = "تنبيه قبل الصلاة",
                    valueText = if (cfg.preAdhanMinutes == 0) "مقفول" else "${cfg.preAdhanMinutes} د",
                    onMinus = { change { repo.setPreAdhanMinutes(userId, prayer, cfg.preAdhanMinutes - 5) } },
                    onPlus = { change { repo.setPreAdhanMinutes(userId, prayer, cfg.preAdhanMinutes + 5) } },
                    minusEnabled = cfg.preAdhanMinutes > 0,
                    plusEnabled = cfg.preAdhanMinutes < 120
                )

                StepperRow(
                    label = "مدة الإقامة بعد الأذان",
                    valueText = "${cfg.iqamahDurationMinutes} د",
                    onMinus = { change { repo.setIqamahMinutes(userId, prayer, cfg.iqamahDurationMinutes - 5) } },
                    onPlus = { change { repo.setIqamahMinutes(userId, prayer, cfg.iqamahDurationMinutes + 5) } },
                    minusEnabled = cfg.iqamahDurationMinutes > 5,
                    plusEnabled = cfg.iqamahDurationMinutes < 90
                )

                SwitchRow(
                    label = "إشعار الإقامة",
                    checked = cfg.notifyAtIqamah,
                    onChange = { v -> change { repo.setNotifyAtIqamah(userId, prayer, v) } }
                )
            }
        }
    }
}

private fun openNotificationSettings(context: Context) {
    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }
}

private fun openExactAlarmSettings(context: Context) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
    val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}"))
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }
}
