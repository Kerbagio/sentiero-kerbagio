// Data layer: remembers the °C / °F choice between launches. It is one small value, so it
// lives in SharedPreferences (built into Android, no new dependency) instead of Room.
// The interface lets ViewModel tests use an in-memory fake.
package com.anthony.sentiero.data

import android.content.Context
import com.anthony.sentiero.domain.Units
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

interface UnitsPreference {
    val units: StateFlow<Units>
    fun set(units: Units)
}

class SharedPrefsUnitsPreference(context: Context) : UnitsPreference {
    private val prefs = context.getSharedPreferences("sentiero_settings", Context.MODE_PRIVATE)

    // Read once at start; an unknown or missing value means metric.
    private val _units = MutableStateFlow(
        Units.entries.firstOrNull { it.name == prefs.getString(KEY, null) } ?: Units.METRIC,
    )
    override val units: StateFlow<Units> = _units.asStateFlow()

    override fun set(units: Units) {
        prefs.edit().putString(KEY, units.name).apply() // apply() writes in the background
        _units.value = units
    }

    private companion object {
        const val KEY = "units"
    }
}
