// Test double for UnitsPreference: keeps the choice in memory instead of DataStore,
// so ViewModel tests run on the JVM and can check what was saved.
package com.anthony.sentiero.fakes

import com.anthony.sentiero.data.UnitsPreference
import com.anthony.sentiero.domain.Units
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class FakeUnitsPreference(initial: Units = Units.METRIC) : UnitsPreference {
    private val _units = MutableStateFlow(initial)
    override val units: StateFlow<Units> = _units

    /** Set it to make saving fail, like a full disk. */
    var failure: Exception? = null

    override suspend fun set(units: Units) {
        failure?.let { throw it }
        _units.value = units
    }
}
