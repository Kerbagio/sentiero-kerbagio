// Instrumented test for RoomTripRepository's write paths, against a real (in-memory) Room database,
// because appending and Undo depend on real SQL: MAX(position), transactions and primary keys.
// Card: protects=append and Undo (2.1); the Mark-as-done save is complete and all-or-nothing, and
// Undo keeps the journal (2.6, T3, rule 5); fails_when=a write path skips a step or a failed save
// leaves half its writes; no_claim=real process death (in-memory database)
package com.anthony.sentiero.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.anthony.sentiero.data.local.SentieroDatabase
import android.database.sqlite.SQLiteConstraintException
import com.anthony.sentiero.domain.Difficulty
import com.anthony.sentiero.domain.JournalDraft
import com.anthony.sentiero.domain.NewItem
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

@RunWith(AndroidJUnit4::class)
class RoomTripRepositoryTest {

    private lateinit var db: SentieroDatabase
    private lateinit var repo: RoomTripRepository

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            SentieroDatabase::class.java,
        ).build()
        repo = RoomTripRepository(db, db.tripDao(), db.checklistDao(), Clock.fixed(DONE_AT, ZoneOffset.UTC))
    }

    @After
    fun tearDown() = db.close()

    private suspend fun newModerateHike() =
        repo.createHike("Jabal Moussa Reserve", LocalDate.of(2026, 11, 21), Difficulty.MODERATE)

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

    private companion object {
        val DONE_AT: Instant = Instant.parse("2026-11-28T16:00:00Z")
    }
}
