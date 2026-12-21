// Test double for TripRepository, shared by the ViewModel tests: keeps one hike and its
// items in memory (as flows, like Room) and records the writes a test wants to check.
// Writes update the flows, so a ViewModel sees its own changes come back, as with Room.
package com.anthony.sentiero.fakes

import com.anthony.sentiero.data.TripRepository
import com.anthony.sentiero.domain.Area
import com.anthony.sentiero.domain.CompletedSummary
import com.anthony.sentiero.domain.CreateResult
import com.anthony.sentiero.domain.Difficulty
import com.anthony.sentiero.domain.Hike
import com.anthony.sentiero.domain.HikeSummary
import com.anthony.sentiero.domain.JournalDraft
import com.anthony.sentiero.domain.JournalSource
import com.anthony.sentiero.domain.ListSource
import com.anthony.sentiero.domain.PackingItem
import com.anthony.sentiero.domain.ReminderContent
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
    val createdSources = mutableListOf<ListSource>()

    override fun observeUpcoming(): Flow<List<HikeSummary>> = flowOf(emptyList())
    val completed = MutableStateFlow<List<CompletedSummary>>(emptyList())
    override fun observeCompleted(): Flow<List<CompletedSummary>> = completed
    override fun observeHike(id: String): Flow<Hike?> = hike
    override fun observeItems(tripId: String): Flow<List<PackingItem>> = items

    override suspend fun createHike(
        routeName: String, date: LocalDate, difficulty: Difficulty, area: Area?, source: ListSource,
    ): CreateResult {
        createdAreas += area
        createdSources += source
        return CreateResult("new-hike", fellBackToTemplate = false)
    }

    val updatedHikes = mutableListOf<Hike>()
    override suspend fun updateHike(id: String, routeName: String, date: LocalDate, difficulty: Difficulty, area: Area?) {
        updatedHikes += Hike(id, routeName, date, difficulty, area)
    }

    override suspend fun setArea(id: String, area: Area) {
        hike.value = hike.value?.copy(area = area)
    }

    /** Set it to make the next ticks fail, like a full disk. */
    var setPackedFailure: Exception? = null

    override suspend fun setPacked(itemId: String, packed: Boolean) {
        setPackedFailure?.let { throw it }
        setPackedCalls += itemId to packed
        items.value = items.value.map { if (it.id == itemId) it.copy(isPacked = packed) else it }
    }

    /** What the next saveJournal does: nothing (the default), or throw to simulate a failed save. */
    var saveJournalFailure: Exception? = null
    val savedJournals = mutableListOf<Pair<JournalDraft, Boolean>>()

    override suspend fun journalSource(id: String): JournalSource? =
        hike.value?.let { JournalSource(it.notes, items.value) }

    override suspend fun saveJournal(id: String, draft: JournalDraft, markDone: Boolean) {
        saveJournalFailure?.let { throw it }
        savedJournals += draft to markDone
    }

    override suspend fun reopenHike(id: String) = Unit
    override suspend fun deleteHike(id: String) {
        hike.value = null
    }

    // Not needed by the current tests; they exist so the fake matches the interface.
    override suspend fun setReminder(id: String, on: Boolean) = true
    override suspend fun reminderContent(id: String): ReminderContent? = null
    override suspend fun addItem(tripId: String, label: String) = false
    override suspend fun deleteItem(itemId: String): PackingItem? = null
    override suspend fun restoreItem(tripId: String, item: PackingItem) = Unit
}
