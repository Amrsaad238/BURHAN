# Phase 3 — file list (burhan_phase3_final)

COMPLETE project: Phase 1 + 2 + 3. Nothing to merge by hand.

## Modified Phase 1/2 files (small additive edits only)
- gradle/libs.versions.toml: +media3 1.4.1 (composeBom 2024.09.00 and compose-bom untouched)
- app/build.gradle.kts: +media3-exoplayer, versionCode 3 / versionName 0.3.0
- AndroidManifest.xml: +8 permissions, +PrayerAlarmReceiver, +BootReceiver, +AdhanPlayerService
- BurhanApp.kt: follows the signed-in account (login/app start -> schedule, logout -> cancel everything)
- di/AppContainer.kt: refreshWidgets() also re-schedules the adhan (city/location change)
- ui/main/MainShell.kt: routes adhan_settings / dnd_settings (under the "More" tab)
- ui/settings/SettingsScreen.kt: section "الأذان والتنبيهات" (2 buttons; new params have defaults)
- res/values/strings.xml: +3 strings, about_phase text

## Not touched
MainActivity, HomeScreen, PrayerCalculator, PrayerRepository, CalendarScreen, widget, auth, theme, Room.

## New files
- domain/prayer: Prayer, BurhanBridge (the ONLY link to phase 1/2), PrayerTimeScheduler, AdhanPlayerService, PrayerSystem
- domain/dnd/DndManager, receivers/{PrayerAlarmReceiver,BootReceiver}, work/PrayerTimeUpdateWorker
- notifications/PrayerNotificationManager, data/preferences/PrayerSettingsRepository
- ui/settings/{SettingsComponents,AdhanSettingsScreen,DndSettingsScreen}
- res/drawable/ic_notification_prayer.xml, test Phase3LogicTest

## Audio (not included)
Add res/raw/adhan_normal.mp3 (and optionally adhan_fajr.mp3). Without them the fallback
(high-priority notification + vibration + adhan text) is used.
