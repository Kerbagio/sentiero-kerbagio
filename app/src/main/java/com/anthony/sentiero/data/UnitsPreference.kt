// Data layer: remembers the °C / °F choice between launches. It is one small setting, so it
// lives in Preferences DataStore (the course's tool for preferences, week 6) instead of Room.
// The interface lets ViewModel tests use an in-memory fake.
package com.anthony.sentiero.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.SharedPreferencesMigration
import androidx.datastore.preferences.preferencesDataStore
import com.anthony.sentiero.domain.Units
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

// One settings file for the app. The migration moves a choice saved by the older
// SharedPreferences version ("sentiero_settings") into DataStore once, then deletes the old file.
val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "settings",
    produceMigrations = { context -> listOf(SharedPreferencesMigration(context, "sentiero_settings")) },
)

interface UnitsPreference {
    val units: Flow<Units>
    suspend fun set(units: Units)
}

class DataStoreUnitsPreference(private val dataStore: DataStore<Preferences>) : UnitsPreference {

    // A file that can't be read means "nothing saved", so the panel falls back to metric.
    override val units: Flow<Units> = dataStore.data
        .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
        .map { prefs -> Units.entries.firstOrNull { it.name == prefs[UNITS_KEY] } ?: Units.METRIC }

    override suspend fun set(units: Units) {
        dataStore.edit { prefs -> prefs[UNITS_KEY] = units.name }
    }

    private companion object {
        val UNITS_KEY = stringPreferencesKey("units") // same key as before, so the migration keeps it
    }
}
