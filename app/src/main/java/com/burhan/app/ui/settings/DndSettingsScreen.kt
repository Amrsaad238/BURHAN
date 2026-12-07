package com.burhan.app.ui.settings

import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.sp
import com.burhan.app.data.preferences.DndConfig
import com.burhan.app.data.preferences.PrayerSettingsRepository
import com.burhan.app.domain.dnd.DndManager
import com.burhan.app.work.PrayerTimeUpdateWorker
import kotlinx.coroutines.launch
import java.util.Locale

private const val SLEEP_STEP_MINUTES = 30
private const val DAY_MINUTES = 24 * 60

private fun formatMinutes(minutes: Int): String =
    String.format(Locale.US, "%02d:%02d", minutes / 60, minutes % 60)

@Composable
fun DndSettingsScreen(userId: String) {
    val context = LocalContext.current
    val repo = remember { PrayerSettingsRepository(context) }
    val manager = remember { DndManager(context) }
    val scope = rememberCoroutineScope()
    val dnd by remember(userId) { repo.dndConfig(userId) }.collectAsState(initial = DndConfig())

    val tick = rememberResumeTick()
    val granted = remember(tick) { manager.isPolicyAccessGranted() }

    fun change(block: suspend () -> Unit) {
        scope.launch {
            block()
            PrayerTimeUpdateWorker.enqueueNow(context)
        }
    }

    SettingsList("وضع الهدوء") {
        if (!granted) {
            item {
                SettingsCard(background = PrayerUiColors.Warning) {
                    Text(
                        "عشان التطبيق يقدر يفعّل وضع الهدوء لازم تمنحه صلاحية \"عدم الإزعاج\" من إعدادات الهاتف.",
                        color = PrayerUiColors.Ivory,
                        fontSize = 15.sp
                    )
                    OutlinedButton(onClick = { manager.openPolicyAccessSettings() }) {
                        Text("منح الصلاحية")
                    }
                }
            }
        }

        item {
            SettingsCard {
                SwitchRow(
                    label = "هدوء تلقائي وقت الصلاة",
                    checked = dnd.autoDnd,
                    onChange = { v -> change { repo.setAutoDnd(userId, v) } },
                    enabled = granted || dnd.autoDnd,
                    sub = "يبدأ مع الإقامة ويرجّع الوضع الأصلي بعد المدة"
                )
                if (dnd.autoDnd) {
                    StepperRow(
                        label = "مدة الهدوء",
                        valueText = "${dnd.dndDurationMinutes} د",
                        onMinus = { change { repo.setDndDurationMinutes(userId, dnd.dndDurationMinutes - 5) } },
                        onPlus = { change { repo.setDndDurationMinutes(userId, dnd.dndDurationMinutes + 5) } },
                        minusEnabled = dnd.dndDurationMinutes > 5,
                        plusEnabled = dnd.dndDurationMinutes < 120
                    )
                }
            }
        }

        item {
            SettingsCard {
                SwitchRow(
                    label = "هدوء وقت النوم",
                    checked = dnd.sleepDnd,
                    onChange = { v -> change { repo.setSleepDnd(userId, v) } },
                    enabled = granted || dnd.sleepDnd,
                    sub = "يتفعّل كل يوم في الفترة اللي تحددها"
                )
                if (dnd.sleepDnd) {
                    StepperRow(
                        label = "بداية النوم",
                        valueText = formatMinutes(dnd.sleepStartMinutes),
                        onMinus = {
                            change {
                                repo.setSleepStartMinutes(
                                    userId, (dnd.sleepStartMinutes + DAY_MINUTES - SLEEP_STEP_MINUTES) % DAY_MINUTES
                                )
                            }
                        },
                        onPlus = {
                            change {
                                repo.setSleepStartMinutes(
                                    userId, (dnd.sleepStartMinutes + SLEEP_STEP_MINUTES) % DAY_MINUTES
                                )
                            }
                        }
                    )
                    StepperRow(
                        label = "نهاية النوم",
                        valueText = formatMinutes(dnd.sleepEndMinutes),
                        onMinus = {
                            change {
                                repo.setSleepEndMinutes(
                                    userId, (dnd.sleepEndMinutes + DAY_MINUTES - SLEEP_STEP_MINUTES) % DAY_MINUTES
                                )
                            }
                        },
                        onPlus = {
                            change {
                                repo.setSleepEndMinutes(
                                    userId, (dnd.sleepEndMinutes + SLEEP_STEP_MINUTES) % DAY_MINUTES
                                )
                            }
                        }
                    )
                }
            }
        }

        item {
            SettingsCard {
                Text(
                    "التطبيق مبيلمسش الهدوء لو انت مفعّله بنفسك، ولا بيقفله لو كنت إنت اللي شغّلته.",
                    color = PrayerUiColors.SoftGold,
                    fontSize = 13.sp
                )
            }
        }
    }
}
