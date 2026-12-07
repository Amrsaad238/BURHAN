package com.burhan.app.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStoreFile
import com.burhan.app.domain.prayer.PrayerCities
import com.burhan.app.domain.prayer.PrayerLocation
import com.burhan.app.domain.prayer.PrayerLocationResolver
import com.burhan.app.ui.theme.ThemeMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

/** Prayer-time location settings of one account. */
data class PrayerPrefs(
    val cityId: String,
    val autoLocation: Boolean,
    val autoLat: Double?,
    val autoLon: Double?,
    val permissionAsked: Boolean,
) {
    fun toLocation(): PrayerLocation = PrayerLocationResolver.resolve(cityId, autoLocation, autoLat, autoLon)
}

/**
 * Settings of ONE account, stored in its own file ("user_settings_<userId>"), so accounts never
 * share or see each other's settings. Later phases add their settings here.
 */
class UserSettingsRepository(context: Context, userId: String, scope: CoroutineScope) {
    private val appContext = context.applicationContext
    private val store: DataStore<Preferences> = PreferenceDataStoreFactory.create(
        scope = scope,
        produceFile = { appContext.preferencesDataStoreFile("user_settings_$userId") },
    )
    private val themeKey = stringPreferencesKey("theme_mode")

    private val cityKey = stringPreferencesKey("prayer_city_id")
    private val autoLocationKey = booleanPreferencesKey("prayer_auto_location")
    private val autoLatKey = doublePreferencesKey("prayer_auto_lat")
    private val autoLonKey = doublePreferencesKey("prayer_auto_lon")
    private val permissionAskedKey = booleanPreferencesKey("prayer_location_permission_asked")

    val themeMode: Flow<ThemeMode> = store.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { prefs ->
            prefs[themeKey]?.let { name -> ThemeMode.entries.firstOrNull { it.name == name } } ?: ThemeMode.DARK
        }

    suspend fun setThemeMode(mode: ThemeMode) {
        store.edit { it[themeKey] = mode.name }
    }

    /** Defaults: city = 6 أكتوبر, automatic location = on (asks for permission once). */
    val prayerPrefs: Flow<PrayerPrefs> = store.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { prefs ->
            PrayerPrefs(
                cityId = prefs[cityKey] ?: PrayerCities.DEFAULT_ID,
                autoLocation = prefs[autoLocationKey] ?: true,
                autoLat = prefs[autoLatKey],
                autoLon = prefs[autoLonKey],
                permissionAsked = prefs[permissionAskedKey] ?: false,
            )
        }

    suspend fun setCity(cityId: String) {
        store.edit { it[cityKey] = cityId }
    }

    suspend fun setAutoLocation(enabled: Boolean) {
        store.edit { it[autoLocationKey] = enabled }
    }

    suspend fun setAutoPoint(latitude: Double, longitude: Double) {
        store.edit {
            it[autoLatKey] = latitude
            it[autoLonKey] = longitude
        }
    }

    suspend fun markPermissionAsked() {
        store.edit { it[permissionAskedKey] = true }
    }
}
