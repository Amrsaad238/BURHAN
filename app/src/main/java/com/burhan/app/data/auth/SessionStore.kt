package com.burhan.app.data.auth

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.sessionDataStore: DataStore<Preferences> by preferencesDataStore(name = "session")

/** Remembers which account is signed in on this device. */
class SessionStore(context: Context) {
    private val store = context.applicationContext.sessionDataStore
    private val key = stringPreferencesKey("current_user_id")

    val currentUserId: Flow<String?> = store.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { it[key] }

    suspend fun setCurrentUserId(id: String) {
        store.edit { it[key] = id }
    }

    suspend fun clear() {
        store.edit { it.remove(key) }
    }
}
