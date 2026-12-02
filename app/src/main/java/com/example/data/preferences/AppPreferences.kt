package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.skateDataStore: DataStore<Preferences> by preferencesDataStore(name = "skatepark_prefs")

class AppPreferences(context: Context) {
    private val appContext = context.applicationContext

    val offlineModeEnabled: Flow<Boolean> = appContext.skateDataStore.data.map { prefs ->
        prefs[KEY_OFFLINE_MODE] ?: false
    }

    suspend fun setOfflineModeEnabled(enabled: Boolean) {
        appContext.skateDataStore.edit { prefs ->
            prefs[KEY_OFFLINE_MODE] = enabled
        }
    }

    private companion object {
        val KEY_OFFLINE_MODE = booleanPreferencesKey("offline_mode_enabled")
    }
}
