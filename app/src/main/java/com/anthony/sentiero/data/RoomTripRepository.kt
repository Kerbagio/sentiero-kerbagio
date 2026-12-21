// Data layer: the Room version of TripRepository. It turns Room entities into domain types,
// so entities never leave this file, and it runs "create a hike" as one transaction
// (trip + items, all or nothing), including the copy of the last hike's list (2.9). It also owns the
// reminder (ENG-R6): whatever changes a hike goes through here, so its reminder can't be missed.
package com.anthony.sentiero.data

import android.database.sqlite.SQLiteConstraintException
import android.util.Log
import androidx.room.withTransaction
import com.anthony.sentiero.data.local.ChecklistDao
import com.anthony.sentiero.data.local.ChecklistItemEntity
import com.anthony.sentiero.data.local.SentieroDatabase
import com.anthony.sentiero.data.local.TripDao
import com.anthony.sentiero.data.local.TripEntity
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
import com.anthony.sentiero.domain.StartingList
import com.anthony.sentiero.domain.reminderAt
import com.anthony.sentiero.domain.templateFor
import com.anthony.sentiero.reminder.ReminderScheduler
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZonedDateTime
import java.util.UUID

class RoomTripRepository(
    private val db: SentieroDatabase,
    private val tripDao: TripDao,
    private val checklistDao: ChecklistDao,
    private val reminders: ReminderScheduler,
    private val clock: Clock = Clock.systemDefaultZone(), // "now" for Mark as done and the reminder; tests pass a fixed one
) : TripRepository {
    override fun observeUpcoming(): Flow<List<HikeSummary>> =
        tripDao.observeUpcoming().map { rows ->
            rows.map { HikeSummary(it.trip.toHike(), it.packedCount, it.totalCount) }
        }

    override fun observeCompleted(): Flow<List<CompletedSummary>> =
        tripDao.observeCompleted().map { rows ->
            rows.map { CompletedSummary(it.trip.toHike(), it.totalCount, it.forgottenCount, it.firstForgotten) }
        }

    override fun observeHike(id: String): Flow<Hike?> =
        tripDao.observeTrip(id).map { it?.toHike() }

    override fun observeItems(tripId: String): Flow<List<PackingItem>> =
        checklistDao.observeItems(tripId).map { items ->
            items.map { it.toPackingItem() }
        }

    /** Saves the hike and its starting packing list together (template or last hike). */
    override suspend fun createHike(
        routeName: String, date: LocalDate, difficulty: Difficulty, area: Area?, source: ListSource,
    ): CreateResult {
        // The three area columns are always written together: all set, or all null.
        val trip = TripEntity(
            routeName = routeName.trim(), date = date, difficulty = difficulty,
            areaLabel = area?.label, latitude = area?.latitude, longitude = area?.longitude,
        )
        return db.withTransaction {
            // Read the source inside the transaction, so it can't be deleted halfway through the copy.
            val copied = (source as? ListSource.LastHike)?.let { copyOf(it.tripId, trip.id) }
            val fellBack = source is ListSource.LastHike && copied == null
            val list = (source as? ListSource.Template)?.list ?: StartingList.DAY_HIKE
            val items = copied ?: templateFor(difficulty, list).mapIndexed { index, label ->
                ChecklistItemEntity(tripId = trip.id, label = label, position = index)
            }
            tripDao.insertTrip(trip)
            checklistDao.insertAll(items)
            CreateResult(trip.id, fellBackToTemplate = fellBack)
        }
    }

    /**
     * Rule 9: what was forgotten comes first (carriedOver = true), then the rest, each group in
     * its old order. Every copy starts unpacked with fresh flags. Null when the source is gone (T6).
     */
    private suspend fun copyOf(sourceId: String, newTripId: String): List<ChecklistItemEntity>? {
        tripDao.getTrip(sourceId) ?: return null
        val (forgotten, rest) = checklistDao.getItems(sourceId).partition { it.forgotten }
        return (forgotten + rest).mapIndexed { index, old ->
            ChecklistItemEntity(tripId = newTripId, label = old.label, position = index, carriedOver = old.forgotten)
        }
    }

    override suspend fun updateHike(id: String, routeName: String, date: LocalDate, difficulty: Difficulty, area: Area?) {
        val reminderOn = tripDao.getTrip(id)?.reminderOn ?: return // the hike is gone
        val fireAt = reminderAt(date, ZonedDateTime.now(clock))
        db.withTransaction {
            tripDao.updateDetails(id, routeName.trim(), date, difficulty, area?.label, area?.latitude, area?.longitude)
            if (reminderOn && fireAt == null) tripDao.setReminderOn(id, false)
        }
        // After the save: move the reminder to the new date, or drop it if that is too soon.
        if (reminderOn) {
            if (fireAt != null) reminders.schedule(id, fireAt) else reminders.cancel(id)
        }
    }

    override suspend fun setReminder(id: String, on: Boolean): Boolean {
        if (!on) {
            tripDao.setReminderOn(id, false)
            reminders.cancel(id)
            return true
        }
        val trip = tripDao.getTrip(id) ?: return false
        val fireAt = reminderAt(trip.date, ZonedDateTime.now(clock)) ?: return false
        tripDao.setReminderOn(id, true)
        reminders.schedule(id, fireAt)
        return true
    }

    override suspend fun reminderContent(id: String): ReminderContent? {
        val trip = tripDao.getTrip(id) ?: return null
        // The message says "Tomorrow", so a job that runs a day late (phone switched off) must stay quiet.
        val isTomorrow = trip.date == LocalDate.now(clock).plusDays(1)
        if (trip.completedAt != null || !trip.reminderOn || !isTomorrow) return null
        return ReminderContent(trip.routeName, itemsLeft = checklistDao.getItems(id).count { !it.isPacked })
    }

    override suspend fun setArea(id: String, area: Area) =
        tripDao.setArea(id, area.label, area.latitude, area.longitude)

    override suspend fun setPacked(itemId: String, packed: Boolean) =
        checklistDao.setPacked(itemId, packed)

    override suspend fun addItem(tripId: String, label: String): Boolean {
        val clean = label.trim()
        if (clean.isEmpty()) return false
        insertAppended(tripId, UUID.randomUUID().toString(), clean, forgotten = false, addedAfterHike = false)
        return true
    }

    override suspend fun journalSource(id: String): JournalSource? {
        val trip = tripDao.getTrip(id) ?: return null
        return JournalSource(trip.notes, checklistDao.getItems(id).map { it.toPackingItem() })
    }

    /**
     * One transaction (T3): notes, forgotten flags, removed and added rows, and (with [markDone])
     * the completion all land together, or none of them do.
     */
    override suspend fun saveJournal(id: String, draft: JournalDraft, markDone: Boolean) {
        db.withTransaction {
            tripDao.setNotes(id, draft.notes)
            checklistDao.clearForgotten(id)
            if (draft.forgottenIds.isNotEmpty()) checklistDao.markForgotten(id, draft.forgottenIds.toList())
            if (draft.removedIds.isNotEmpty()) checklistDao.deleteAddedAfterHike(id, draft.removedIds.toList())
            draft.added.forEach { insertAppended(id, it.id, it.label, forgotten = it.forgotten, addedAfterHike = true) }
            if (markDone) {
                tripDao.setCompletedAt(id, Instant.now(clock))
                tripDao.setReminderOn(id, false) // decision 6
            }
        }
        if (markDone) reminders.cancel(id) // after the save, so a failed save keeps the reminder
    }

    override suspend fun reopenHike(id: String) = tripDao.setCompletedAt(id, null)

    override suspend fun deleteHike(id: String) {
        tripDao.deleteTrip(id)
        reminders.cancel(id)
    }

    override suspend fun deleteItem(itemId: String): PackingItem? = db.withTransaction {
        val item = checklistDao.getItem(itemId) ?: return@withTransaction null
        checklistDao.delete(itemId)
        item.toPackingItem()
    }

    override suspend fun restoreItem(tripId: String, item: PackingItem) {
        try {
            checklistDao.insert(
                ChecklistItemEntity(
                    id = item.id, tripId = tripId, label = item.label, isPacked = item.isPacked,
                    position = item.position, forgotten = item.forgotten,
                    carriedOver = item.carriedOver, addedAfterHike = item.addedAfterHike,
                )
            )
        } catch (e: SQLiteConstraintException) {
            // The hike was deleted before Undo was tapped: nothing to put the item back into.
            Log.w("Sentiero/Db", "restoreItem skipped: hike $tripId is gone", e)
        }
    }

    /**
     * The one way to add an item at the end of a list (ENG-R8). The transaction makes
     * "read the next position, then insert" one step, so two fast adds never share a position.
     * The Mark-as-done sheet (2.6/2.10) reuses it with its own flags.
     */
    private suspend fun insertAppended(
        tripId: String, id: String, label: String, forgotten: Boolean, addedAfterHike: Boolean,
    ) = db.withTransaction {
        val position = checklistDao.nextPosition(tripId)
        checklistDao.insert(
            ChecklistItemEntity(
                id = id, tripId = tripId, label = label, position = position,
                forgotten = forgotten, addedAfterHike = addedAfterHike,
            )
        )
    }

    private fun TripEntity.toHike() = Hike(
        id, routeName, date, difficulty,
        area = toArea(), notes = notes, completedAt = completedAt, reminderOn = reminderOn,
    )

    /** An area only when all three columns are set; otherwise the hike has none. */
    private fun TripEntity.toArea(): Area? =
        if (areaLabel != null && latitude != null && longitude != null) Area(areaLabel, latitude, longitude) else null

    private fun ChecklistItemEntity.toPackingItem() =
        PackingItem(id, label, isPacked, position, forgotten, carriedOver, addedAfterHike)
}
