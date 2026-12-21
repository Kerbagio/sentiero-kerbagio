// Instrumented test for RoomTripRepository's write paths, against a real (in-memory) Room database,
// because appending and Undo depend on real SQL: MAX(position), transactions and primary keys.
// Card: protects=append and Undo (2.1); the Mark-as-done save is complete and all-or-nothing, and
// Undo keeps the journal (2.6, T3, rule 5); a list started from the last hike puts its forgotten items
// first, unpacked, with fresh flags, and a deleted source falls back to the template (2.9, rule 9, T6);
// a chosen starting list is the one saved, in its order (2.29);
// Edit journal keeps completedAt and removes only rows added after the hike (2.13, ENG-R10);
// Edit hike changes the details and clears the area, and leaves the list untouched (2.14, answer 3);
// the reminder follows every change to its hike: on, off, date edit, delete, Mark as done (2.16, ENG-R6);
// fails_when=a write path skips a step, a failed save leaves half its writes, the copy loses order or
// flags, or a deleted source gives an empty list; no_claim=real process death (in-memory database)
package com.anthony.sentiero.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.anthony.sentiero.data.local.SentieroDatabase
import android.database.sqlite.SQLiteConstraintException
import com.anthony.sentiero.domain.Area
import com.anthony.sentiero.domain.Difficulty
import com.anthony.sentiero.domain.JournalDraft
import com.anthony.sentiero.domain.ListSource
import com.anthony.sentiero.domain.StartingList
import com.anthony.sentiero.domain.templateFor
import com.anthony.sentiero.domain.NewItem
import com.anthony.sentiero.domain.ReminderContent
import com.anthony.sentiero.fakes.FakeReminderScheduler
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.ZonedDateTime

@RunWith(AndroidJUnit4::class)
class RoomTripRepositoryTest {

    private lateinit var db: SentieroDatabase
    private lateinit var repo: RoomTripRepository
    private val reminders = FakeReminderScheduler()

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            SentieroDatabase::class.java,
        ).build()
        repo = RoomTripRepository(db, db.tripDao(), db.checklistDao(), reminders, Clock.fixed(DONE_AT, ZoneOffset.UTC))
    }

    @After
    fun tearDown() = db.close()

    private suspend fun newModerateHike() =
        repo.createHike("Jabal Moussa Reserve", LocalDate.of(2026, 11, 21), Difficulty.MODERATE).id

    @Test
    fun addItemAppendsAtMaxPlusOneTrimsAndIgnoresBlank() = runTest {
        val id = newModerateHike() // positions 0..11

        assertTrue(repo.addItem(id, "  Headlamp  "))
        assertFalse(repo.addItem(id, "   "))

        val items = repo.observeItems(id).first()
        assertEquals(13, items.size) // the blank one wrote nothing
        val added = items.last()
        assertEquals("Headlamp", added.label)
        assertEquals(12, added.position)
        assertFalse(added.isPacked)
    }

    @Test
    fun deleteThenRestoreGivesBackTheSameIdPositionAndPackedState() = runTest {
        val id = newModerateHike()
        val snacks = repo.observeItems(id).first().first { it.label == "Snacks" }
        repo.setPacked(snacks.id, true)

        val removed = repo.deleteItem(snacks.id)!!
        assertEquals(11, repo.observeItems(id).first().size)
        repo.restoreItem(id, removed)

        val items = repo.observeItems(id).first()
        val back = items.first { it.label == "Snacks" }
        assertEquals(12, items.size)
        assertEquals(snacks.id, back.id)
        assertEquals(snacks.position, back.position)
        assertTrue(back.isPacked)
        assertEquals(1, items.indexOf(back)) // second on the list again, as before
    }

    @Test
    fun saveJournalMarkDoneWritesEverythingAndTurnsTheReminderOff() = runTest {
        val id = newModerateHike()
        db.tripDao().setReminderOn(id, true)
        val items = db.checklistDao().getItems(id)

        repo.saveJournal(id, JournalDraft("Windy at the top.", forgottenIds = setOf(items[3].id)), markDone = true)

        val trip = db.tripDao().getTrip(id)!!
        assertEquals("Windy at the top.", trip.notes)
        assertEquals(DONE_AT, trip.completedAt)
        assertFalse(trip.reminderOn)
        assertEquals(listOf(items[3].id), db.checklistDao().getItems(id).filter { it.forgotten }.map { it.id })
    }

    @Test
    fun addedRowsAreAppendedInOrderAndFlaggedAddedAfterHike() = runTest {
        val id = newModerateHike() // positions 0..11
        val added = listOf(NewItem("a1", "Headlamp", forgotten = true), NewItem("a2", "Gloves", forgotten = false))

        repo.saveJournal(id, JournalDraft("", forgottenIds = emptySet(), added = added), markDone = true)

        val items = db.checklistDao().getItems(id)
        assertEquals(14, items.size)
        val (headlamp, gloves) = items.takeLast(2)
        assertEquals(listOf("Headlamp", "Gloves"), listOf(headlamp.label, gloves.label))
        assertEquals(listOf(12, 13), listOf(headlamp.position, gloves.position))
        assertTrue(headlamp.addedAfterHike && gloves.addedAfterHike)
        assertTrue(headlamp.forgotten)
        assertFalse(gloves.forgotten)
        assertFalse(headlamp.isPacked || gloves.isPacked)
    }

    @Test
    fun aFailingSaveWritesNothing() = runTest {
        val id = newModerateHike()
        val items = db.checklistDao().getItems(id)
        // The new row reuses an existing id, so its insert fails after the notes and flags were written.
        val bad = JournalDraft("Should not stay", forgottenIds = setOf(items[0].id), added = listOf(NewItem(items[1].id, "Headlamp", forgotten = true)))

        val failed = try {
            repo.saveJournal(id, bad, markDone = true)
            false
        } catch (e: SQLiteConstraintException) {
            true
        }

        assertTrue(failed)
        val trip = db.tripDao().getTrip(id)!!
        assertEquals("", trip.notes)
        assertEquals(null, trip.completedAt)
        assertTrue(db.checklistDao().getItems(id).none { it.forgotten })
        assertEquals(12, db.checklistDao().getItems(id).size)
    }

    @Test
    fun reopenKeepsNotesAndFlags() = runTest {
        val id = newModerateHike()
        val items = db.checklistDao().getItems(id)
        repo.saveJournal(id, JournalDraft("Bring more water.", forgottenIds = setOf(items[2].id)), markDone = true)

        repo.reopenHike(id)

        val trip = db.tripDao().getTrip(id)!!
        assertEquals(null, trip.completedAt)
        assertEquals("Bring more water.", trip.notes)
        assertEquals(listOf(items[2].id), db.checklistDao().getItems(id).filter { it.forgotten }.map { it.id })
        assertEquals(listOf(id), db.tripDao().observeUpcoming().first().map { it.trip.id })
    }

    @Test
    fun editJournalKeepsCompletedAtAndDeletesOnlyAddedAfterHikeRows() = runTest {
        val id = newModerateHike() // 12 template items
        repo.saveJournal(id, JournalDraft("Muddy.", emptySet(), added = listOf(NewItem("h1", "Headlamp", forgotten = true))), markDone = true)
        val doneAt = Instant.parse("2026-11-21T15:00:00Z") // differs from the clock, so a rewrite would show
        db.tripDao().setCompletedAt(id, doneAt)
        val firstTemplateItem = db.checklistDao().getItems(id).first().id

        // 2.13: the sheet saves with markDone = false. A template id in removedIds must not be deleted (ENG-R10).
        repo.saveJournal(id, JournalDraft("Very muddy.", emptySet(), removedIds = setOf("h1", firstTemplateItem)), markDone = false)

        val trip = db.tripDao().getTrip(id)!!
        assertEquals(doneAt, trip.completedAt)
        assertEquals("Very muddy.", trip.notes)
        val items = db.checklistDao().getItems(id)
        assertEquals(12, items.size)
        assertTrue(items.none { it.id == "h1" })
        assertTrue(items.any { it.id == firstTemplateItem })
    }

    @Test
    fun lastHikeCopyPutsForgottenFirstUnpackedWithFreshFlags() = runTest {
        val chouf = repo.createHike("Chouf Cedars Loop", LocalDate.of(2026, 11, 22), Difficulty.EASY).id
        val old = db.checklistDao().getItems(chouf)
        old.take(3).forEach { repo.setPacked(it.id, true) }
        // Forgot the 5th and 8th items, and one added after the hike ("Sun hat").
        val sunHat = NewItem("sun-hat", "Sun hat", forgotten = true)
        repo.saveJournal(chouf, JournalDraft("", setOf(old[4].id, old[7].id), added = listOf(sunHat)), markDone = true)

        val result = repo.createHike("Faraya Trail", LocalDate.of(2026, 12, 12), Difficulty.HARD, source = ListSource.LastHike(chouf))

        val copy = db.checklistDao().getItems(result.id)
        val forgotten = listOf(old[4].label, old[7].label, "Sun hat")
        val rest = old.map { it.label } - setOf(old[4].label, old[7].label)
        assertFalse(result.fellBackToTemplate)
        assertEquals(forgotten + rest, copy.map { it.label })      // forgotten first, each group in old order
        assertEquals(copy.indices.toList(), copy.map { it.position })
        assertEquals(List(3) { true } + List(rest.size) { false }, copy.map { it.carriedOver })
        assertTrue(copy.none { it.isPacked || it.forgotten || it.addedAfterHike })
        assertEquals(old.size + 1, db.checklistDao().getItems(chouf).size) // the source is untouched
    }

    @Test
    fun aChosenStartingListIsSavedInOrder() = runTest {
        val source = ListSource.Template(StartingList.OVERNIGHT)
        val result = repo.createHike("Qadisha Valley", LocalDate.of(2027, 5, 8), Difficulty.MODERATE, source = source)

        assertFalse(result.fellBackToTemplate)
        assertEquals(
            templateFor(Difficulty.MODERATE, StartingList.OVERNIGHT),
            db.checklistDao().getItems(result.id).map { it.label },
        )
    }

    @Test
    fun deletedLastHikeFallsBackToTheTemplate() = runTest {
        val chouf = repo.createHike("Chouf Cedars Loop", LocalDate.of(2026, 11, 22), Difficulty.EASY).id
        repo.deleteHike(chouf)

        val result = repo.createHike("Faraya Trail", LocalDate.of(2026, 12, 12), Difficulty.MODERATE, source = ListSource.LastHike(chouf))

        assertTrue(result.fellBackToTemplate)
        assertEquals(templateFor(Difficulty.MODERATE), db.checklistDao().getItems(result.id).map { it.label })
    }

    @Test
    fun updateHikeChangesTheDetailsAndLeavesTheItemsUntouched() = runTest {
        val id = repo.createHike(
            "Jabal Moussa Reserve", LocalDate.of(2026, 11, 21), Difficulty.EASY,
            area = Area("Yahchouch, Keserwan", 34.03, 35.72),
        ).id
        val items = db.checklistDao().getItems(id)
        repo.setPacked(items[0].id, true)
        val before = db.checklistDao().getItems(id)

        repo.updateHike(id, "  Jabal Moussa Loop ", LocalDate.of(2026, 12, 19), Difficulty.HARD, area = null)

        val trip = db.tripDao().getTrip(id)!!
        assertEquals("Jabal Moussa Loop", trip.routeName)
        assertEquals(LocalDate.of(2026, 12, 19), trip.date)
        assertEquals(Difficulty.HARD, trip.difficulty)
        assertEquals(listOf(null, null, null), listOf(trip.areaLabel, trip.latitude, trip.longitude)) // R3-2
        assertEquals(before, db.checklistDao().getItems(id)) // same rows, packed state and order (answer 3)
    }

    // "Now" is Sat 28 Nov 2026, 16:00 UTC in these tests.
    private suspend fun hikeOn(day: LocalDate) = repo.createHike("Chouf Cedars Loop", day, Difficulty.EASY).id
    private fun at18(day: String) = ZonedDateTime.of(LocalDate.parse(day).atTime(18, 0), ZoneOffset.UTC)

    @Test
    fun turningTheReminderOnSchedulesOffCancelsAndTooLateWritesNothing() = runTest {
        val id = hikeOn(LocalDate.of(2026, 11, 29)) // tomorrow: tonight's 18:00 is still ahead
        assertTrue(repo.setReminder(id, true))
        assertEquals(listOf(id to at18("2026-11-28")), reminders.scheduled)
        assertEquals(ReminderContent("Chouf Cedars Loop", itemsLeft = 10), repo.reminderContent(id))

        assertTrue(repo.setReminder(id, false))
        assertEquals(listOf(id), reminders.cancelled)
        assertEquals(null, repo.reminderContent(id))

        val today = hikeOn(LocalDate.of(2026, 11, 28))
        assertFalse(repo.setReminder(today, true))
        assertFalse(db.tripDao().getTrip(today)!!.reminderOn)
        assertEquals(1, reminders.scheduled.size)
    }

    @Test
    fun aDateEditMovesTheReminderAndTooLateTurnsItOff() = runTest {
        val id = hikeOn(LocalDate.of(2026, 12, 12))
        repo.setReminder(id, true)

        repo.updateHike(id, "Chouf", LocalDate.of(2026, 12, 19), Difficulty.EASY, area = null)
        assertEquals(id to at18("2026-12-18"), reminders.scheduled.last())
        assertEquals(null, repo.reminderContent(id)) // on, but the hike isn't tomorrow

        repo.updateHike(id, "Chouf", LocalDate.of(2026, 11, 28), Difficulty.EASY, area = null)
        assertFalse(db.tripDao().getTrip(id)!!.reminderOn)
        assertEquals(listOf(id), reminders.cancelled)
    }

    @Test
    fun deleteAndMarkAsDoneCancelTheReminder() = runTest {
        val deleted = hikeOn(LocalDate.of(2026, 12, 12))
        val done = hikeOn(LocalDate.of(2026, 12, 12))

        repo.deleteHike(deleted)
        repo.saveJournal(done, JournalDraft("", emptySet()), markDone = true)
        repo.saveJournal(done, JournalDraft("Edited.", emptySet()), markDone = false) // Edit journal: nothing to cancel

        assertEquals(listOf(deleted, done), reminders.cancelled)
    }

    private companion object {
        val DONE_AT: Instant = Instant.parse("2026-11-28T16:00:00Z")
    }
}
