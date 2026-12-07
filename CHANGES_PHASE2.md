# Phase 2 — file list (burhan_phase2_final)

This zip is the COMPLETE project: Phase 1 + Phase 2 merged. Nothing needs to be merged by hand.

## Modified Phase 1 files (full files, not snippets)
- gradle/libs.versions.toml      (+adhan 1.2.1, glance 1.1.0, play-services-location 21.0.1, work 2.9.1;
                                  keeps commit 70d611d fixes: composeBom = "2024.09.00", name = "compose-bom";
                                  ksp already matches kotlin 2.0.20)
- app/build.gradle.kts           (+4 dependencies, versionCode 2 / versionName 0.2.0)
- app/src/main/AndroidManifest.xml (+ACCESS_COARSE_LOCATION, +location uses-feature optional, +widget receiver)
- app/src/main/res/values/strings.xml (+Phase 2 strings, about_phase text)
- app/.../BurhanApp.kt           (keeps the widget update chain alive if a widget exists)
- app/.../di/AppContainer.kt     (+Room migration 1->2, prayerRepository, deviceLocation, refreshWidgets)
- app/.../data/db/BurhanDatabase.kt (version 2, +PrayerDayEntity)
- app/.../data/settings/UserSettingsRepository.kt (+city, auto-location, last fix, permission-asked)
- app/.../ui/main/MainShell.kt   (NavHost; Home/Prayer/Calendar wired; permission handling)
- README.md

## New files
- domain/prayer: PrayerModels.kt, PrayerCities.kt, PrayerCalculator.kt
- util/TimeFormat.kt
- data/db: PrayerDayEntity.kt, PrayerDayDao.kt, Migrations.kt
- data/prayer/PrayerRepository.kt, data/location/DeviceLocationClient.kt
- ui/prayer: PrayerViewModel.kt, PrayerComponents.kt, PrayerTimesScreen.kt
- ui/home/HomeScreen.kt, ui/calendar/CalendarScreen.kt
- widget: PrayerWidget.kt, PrayerWidgetReceiver.kt, WidgetData.kt, WidgetUpdateWorker.kt, WidgetUpdateScheduler.kt
- res/xml/prayer_widget_info.xml, res/layout/glance_default_loading_layout.xml
- tests: PrayerLogicTest.kt, TimeFormatTest.kt

## Unchanged Phase 1 files
Everything else (auth, theme, components, CI workflow, wrapper properties, icons).
