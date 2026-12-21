// Data layer: the single door to hike data. ViewModels depend on this interface, never on
// Room or the DAOs, so tests can hand them a fake and RoomTripRepository can change freely.
// Spec 2 adds one method per task (add/delete item, journal, delete hike, ...).
package com.anthony.sentiero.data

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
import java.time.LocalDate

interface TripRepository {
    fun observeUpcoming(): Flow<List<HikeSummary>>
    fun observeCompleted(): Flow<List<CompletedSummary>>
    fun observeHike(id: String): Flow<Hike?>
    fun observeItems(tripId: String): Flow<List<PackingItem>>

    /**
     * Saves the hike (with its [area], if one was picked) and its starting packing list together:
     * the starting list in [source], or a copy of the hike in it (rule 9). If that hike is gone,
     * the day-hike basics are used and the result says so.
     */
    suspend fun createHike(
        routeName: String, date: LocalDate, difficulty: Difficulty,
        area: Area? = null, source: ListSource = ListSource.Template(),
    ): CreateResult

    /**
     * Edit hike (2.14): saves the name, date, difficulty and area as given ([area] null = no area).
     * The packing list is never touched, even when the difficulty changes (answer 3).
     */
    suspend fun updateHike(id: String, routeName: String, date: LocalDate, difficulty: Difficulty, area: Area?)

    /** Gives an existing hike its area (the Add-area sheet on the detail screen). */
    suspend fun setArea(id: String, area: Area)

    /** Saves [packed] as-is (absolute value), so the last tap always wins. */
    suspend fun setPacked(itemId: String, packed: Boolean)

    /** Appends an unpacked item at the end. Returns false (and writes nothing) if [label] is blank. */
    suspend fun addItem(tripId: String, label: String): Boolean

    /** The saved notes and list, read once when the Mark-as-done sheet opens; null if the hike is gone. */
    suspend fun journalSource(id: String): JournalSource?

    /** Saves the sheet's draft in one transaction; with [markDone] the hike also moves to Completed. */
    suspend fun saveJournal(id: String, draft: JournalDraft, markDone: Boolean)

    /** Undo of Mark as done: back to Upcoming, keeping notes, flags and added items (rule 5). */
    suspend fun reopenHike(id: String)

    /** Deletes the hike with its list and notes, for good (2.7; the dialog asks first). */
    suspend fun deleteHike(id: String)

    /**
     * Turns the evening-before reminder on or off (2.16). Returns false, and writes nothing, when it is
     * too late to turn it on. Every other change to a hike updates its reminder by itself (ENG-R6).
     */
    suspend fun setReminder(id: String, on: Boolean): Boolean

    /** What to say the evening before; null if the hike is gone, done, not tomorrow, or its reminder is off. */
    suspend fun reminderContent(id: String): ReminderContent?

    /** Deletes the item and returns it as it was, for Undo; null if it was already gone. */
    suspend fun deleteItem(itemId: String): PackingItem?

    /** Undo: puts the item back with the same id, position and flags. */
    suspend fun restoreItem(tripId: String, item: PackingItem)
}
