// Test double for TripRepository, shared by the ViewModel tests: keeps one hike and its
// items in memory (as flows, like Room) and records the writes a test wants to check.
// Writes update the flows, so a ViewModel sees its own changes come back, as with Room.
package com.anthony.sentiero.fakes

import com.anthony.sentiero.data.TripRepository
import com.anthony.sentiero.domain.Area
import com.anthony.sentiero.domain.CompletedSummary
import com.anthony.sentiero.domain.Difficulty
import com.anthony.sentiero.domain.Hike
import com.anthony.sentiero.domain.HikeSummary
import com.anthony.sentiero.domain.PackingItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import java.time.LocalDate

class FakeTripRepository(
    hike: Hike? = Hike("hike", "Jabal Moussa Reserve", LocalDate.of(2026, 11, 21), Difficulty.MODERATE),
    items: List<PackingItem> = listOf(PackingItem("water", "Water (2 L)", isPacked = false)),
) : TripRepository {
    val hike = MutableStateFlow(hike)
    val items = MutableStateFlow(items)

    val setPackedCalls = mutableListOf<Pair<String, Boolean>>()
    val createdAreas = mutableListOf<Area?>()

    override fun observeUpcoming(): Flow<List<HikeSummary>> = flowOf(emptyList())
    val completed = MutableStateFlow<List<CompletedSummary>>(emptyList())
    override fun observeCompleted(): Flow<List<CompletedSummary>> = completed
    override fun observeHike(id: String): Flow<Hike?> = hike
    override fun observeItems(tripId: String): Flow<List<PackingItem>> = items

    override suspend fun createHike(routeName: String, date: LocalDate, difficulty: Difficulty, area: Area?): String {
        createdAreas += area
        return "new-hike"
    }

    override suspend fun setArea(id: String, area: Area) {
        hike.value = hike.value?.copy(area = area)
    }

    override suspend fun setPacked(itemId: String, packed: Boolean) {
        setPackedCalls += itemId to packed
        items.value = items.value.map { if (it.id == itemId) it.copy(isPacked = packed) else it }
    }

    // Not needed by the current tests; they exist so the fake matches the interface.
    override suspend fun addItem(tripId: String, label: String) = false
    override suspend fun deleteItem(itemId: String): PackingItem? = null
    override suspend fun restoreItem(tripId: String, item: PackingItem) = Unit
}
