package com.burhan.app.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.burhan.app.domain.prayer.Prayer
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.Calendar

private val Context.prayerDataStore: DataStore<Preferences> by preferencesDataStore(name = "prayer_settings")

data class PrayerConfig(
    val adhanEnabled: Boolean = true,
    val adhanSound: String = SOUND_FULL,
    val iqamahDurationMinutes: Int = 15,
    /** 0 = تنبيه قبل الصلاة مقفول */
    val preAdhanMinutes: Int = 15,
    val notifyAtPrayer: Boolean = true,
    val notifyAtIqamah: Boolean = true
) {
    companion object {
        const val SOUND_FULL = "full"     // أذان كامل (لو الملف موجود) وإلا Fallback
        const val SOUND_ALERT = "alert"   // إشعار + اهتزاز + نص الأذان بدون صوت
        fun defaultFor(prayer: Prayer) = PrayerConfig(iqamahDurationMinutes = prayer.defaultIqamahMinutes)
    }
}

data class DndConfig(
    val autoDnd: Boolean = false,
    val dndDurationMinutes: Int = 20,
    val sleepDnd: Boolean = false,
    val sleepStartMinutes: Int = 22 * 60,
    val sleepEndMinutes: Int = 6 * 60
) {
    fun isSleepWindowActive(nowMillis: Long = System.currentTimeMillis()): Boolean {
        if (!sleepDnd || sleepStartMinutes == sleepEndMinutes) return false
        val c = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val now = c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE)
        return if (sleepStartMinutes < sleepEndMinutes) {
            now in sleepStartMinutes until sleepEndMinutes
        } else {
            now >= sleepStartMinutes || now < sleepEndMinutes
        }
    }
}

/** كل المفاتيح مربوطة بـ userId، فكل حساب له إعداداته المنفصلة. */
class PrayerSettingsRepository(context: Context) {

    private val store: DataStore<Preferences> = context.applicationContext.prayerDataStore

    private fun scope(userId: String): String =
        "u" + userId.toByteArray().joinToString("") { "%02x".format(it) }

    private fun pKey(userId: String, prayer: Prayer, field: String) = "${scope(userId)}.${prayer.key}.$field"
    private fun gKey(userId: String, field: String) = "${scope(userId)}.g.$field"

    private fun Preferences.toPrayerConfig(userId: String, prayer: Prayer): PrayerConfig {
        val d = PrayerConfig.defaultFor(prayer)
        return PrayerConfig(
            adhanEnabled = this[booleanPreferencesKey(pKey(userId, prayer, "adhan_on"))] ?: d.adhanEnabled,
            adhanSound = this[stringPreferencesKey(pKey(userId, prayer, "sound"))] ?: d.adhanSound,
            iqamahDurationMinutes = this[intPreferencesKey(pKey(userId, prayer, "iqamah_min"))] ?: d.iqamahDurationMinutes,
            preAdhanMinutes = this[intPreferencesKey(pKey(userId, prayer, "pre_min"))] ?: d.preAdhanMinutes,
            notifyAtPrayer = this[booleanPreferencesKey(pKey(userId, prayer, "notify_prayer"))] ?: d.notifyAtPrayer,
            notifyAtIqamah = this[booleanPreferencesKey(pKey(userId, prayer, "notify_iqamah"))] ?: d.notifyAtIqamah
        )
    }

    private fun Preferences.toDndConfig(userId: String): DndConfig {
        val d = DndConfig()
        return DndConfig(
            autoDnd = this[booleanPreferencesKey(gKey(userId, "auto_dnd"))] ?: d.autoDnd,
            dndDurationMinutes = this[intPreferencesKey(gKey(userId, "dnd_minutes"))] ?: d.dndDurationMinutes,
            sleepDnd = this[booleanPreferencesKey(gKey(userId, "sleep_dnd"))] ?: d.sleepDnd,
            sleepStartMinutes = this[intPreferencesKey(gKey(userId, "sleep_start"))] ?: d.sleepStartMinutes,
            sleepEndMinutes = this[intPreferencesKey(gKey(userId, "sleep_end"))] ?: d.sleepEndMinutes
        )
    }

    // ---------- القراءة ----------
    fun prayerConfig(userId: String, prayer: Prayer): Flow<PrayerConfig> =
        store.data.map { it.toPrayerConfig(userId, prayer) }

    fun allPrayerConfigs(userId: String): Flow<Map<Prayer, PrayerConfig>> =
        store.data.map { prefs -> Prayer.values().associateWith { prefs.toPrayerConfig(userId, it) } }

    suspend fun prayerConfigOnce(userId: String, prayer: Prayer): PrayerConfig =
        prayerConfig(userId, prayer).first()

    fun dndConfig(userId: String): Flow<DndConfig> = store.data.map { it.toDndConfig(userId) }

    suspend fun dndConfigOnce(userId: String): DndConfig = dndConfig(userId).first()

    // ---------- الكتابة (لكل صلاة) ----------
    suspend fun setAdhanEnabled(userId: String, prayer: Prayer, value: Boolean) {
        store.edit { it[booleanPreferencesKey(pKey(userId, prayer, "adhan_on"))] = value }
    }

    suspend fun setAdhanSound(userId: String, prayer: Prayer, value: String) {
        store.edit { it[stringPreferencesKey(pKey(userId, prayer, "sound"))] = value }
    }

    suspend fun setIqamahMinutes(userId: String, prayer: Prayer, value: Int) {
        store.edit { it[intPreferencesKey(pKey(userId, prayer, "iqamah_min"))] = value.coerceIn(1, 90) }
    }

    suspend fun setPreAdhanMinutes(userId: String, prayer: Prayer, value: Int) {
        store.edit { it[intPreferencesKey(pKey(userId, prayer, "pre_min"))] = value.coerceIn(0, 120) }
    }

    suspend fun setNotifyAtPrayer(userId: String, prayer: Prayer, value: Boolean) {
        store.edit { it[booleanPreferencesKey(pKey(userId, prayer, "notify_prayer"))] = value }
    }

    suspend fun setNotifyAtIqamah(userId: String, prayer: Prayer, value: Boolean) {
        store.edit { it[booleanPreferencesKey(pKey(userId, prayer, "notify_iqamah"))] = value }
    }

    // ---------- الكتابة (وضع الهدوء، لكل حساب) ----------
    suspend fun setAutoDnd(userId: String, value: Boolean) {
        store.edit { it[booleanPreferencesKey(gKey(userId, "auto_dnd"))] = value }
    }

    suspend fun setDndDurationMinutes(userId: String, value: Int) {
        store.edit { it[intPreferencesKey(gKey(userId, "dnd_minutes"))] = value.coerceIn(5, 120) }
    }

    suspend fun setSleepDnd(userId: String, value: Boolean) {
        store.edit { it[booleanPreferencesKey(gKey(userId, "sleep_dnd"))] = value }
    }

    suspend fun setSleepStartMinutes(userId: String, value: Int) {
        store.edit { it[intPreferencesKey(gKey(userId, "sleep_start"))] = value.coerceIn(0, 1439) }
    }

    suspend fun setSleepEndMinutes(userId: String, value: Int) {
        store.edit { it[intPreferencesKey(gKey(userId, "sleep_end"))] = value.coerceIn(0, 1439) }
    }
}
