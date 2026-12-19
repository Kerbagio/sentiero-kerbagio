// Instrumented test: runs on the phone because Room needs Android's real SQLite.
// It uses an in-memory database, so every test starts empty and nothing touches the app's saved hikes.
// Card: protects=ticks persist in Room and the aggregate counts follow; the Completed list's order,
// forgotten count and first forgotten item; completed hikes leave Upcoming; fails_when=`setPacked`,
// the JOIN queries or their ORDER BY break, or deleting a hike leaves its items behind; no_claim=surviving a real process restart (in-memory
// database; the manual restart test covers it)
package com.anthony.sentiero.data.local

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.anthony.sentiero.data.RoomTripRepository
import com.anthony.sentiero.domain.Difficulty
import com.anthony.sentiero.fakes.FakeReminderScheduler
import com.anthony.sentiero.domain.templateFor
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Instant
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class TripDaoTest {

    private lateinit var db: SentieroDatabase
    private lateinit var repo: RoomTripRepository

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            SentieroDatabase::class.java,
        ).build()
        repo = RoomTripRepository(db, db.tripDao(), db.checklistDao(), FakeReminderScheduler())
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun createHikeInsertsTheTripAndItsItemsInPositionOrder() = runTest {
        val id = repo.createHike("Jabal Moussa Reserve", LocalDate.of(2026, 11, 21), Difficulty.MODERATE).id

        val trip = db.tripDao().observeTrip(id).first()
        assertEquals("Jabal Moussa Reserve", trip?.routeName)

        val items = db.checklistDao().observeItems(id).first()
        assertEquals(templateFor(Difficulty.MODERATE), items.map { it.label })
        assertEquals((0 until 12).toList(), items.map { it.position })
        assertEquals(true, items.none { it.isPacked })
    }

    @Test
    fun upcomingCountsFollowTheTicks() = runTest {
        val id = repo.createHike("Jabal Moussa Reserve", LocalDate.of(2026, 11, 21), Difficulty.MODERATE).id

        val before = db.tripDao().observeUpcoming().first().single()
        assertEquals(0, before.packedCount)
        assertEquals(12, before.totalCount)

        db.checklistDao().observeItems(id).first().take(3).forEach {
            db.checklistDao().setPacked(it.id, true)
        }

        val after = db.tripDao().observeUpcoming().first().single()
        assertEquals(3, after.packedCount)
        assertEquals(12, after.totalCount)
    }

    private suspend fun completedHike(route: String, date: LocalDate, completedAt: String): String {
        val id = repo.createHike(route, date, Difficulty.EASY).id
        db.tripDao().setCompletedAt(id, Instant.parse(completedAt))
        return id
    }

    @Test
    fun completedIsNewestDateFirstThenLatestMarkedDone() = runTest {
        completedHike("Chouf Cedars", LocalDate.of(2026, 10, 25), "2026-10-25T18:00:00Z")
        completedHike("Qadisha Valley", LocalDate.of(2026, 10, 31), "2026-10-31T17:00:00Z")
        completedHike("Jabal Moussa", LocalDate.of(2026, 10, 31), "2026-11-01T09:00:00Z") // same date, marked later

        val routes = db.tripDao().observeCompleted().first().map { it.trip.routeName }

        assertEquals(listOf("Jabal Moussa", "Qadisha Valley", "Chouf Cedars"), routes)
    }

    @Test
    fun completedCountsForgottenAndNamesTheFirstByPosition() = runTest {
        val id = completedHike("Chouf Cedars", LocalDate.of(2026, 10, 25), "2026-10-25T18:00:00Z")
        val items = db.checklistDao().observeItems(id).first() // Easy: 10 items, in position order
        db.checklistDao().markForgotten(id, listOf(items[6].id, items[2].id, items[8].id))

        val row = db.tripDao().observeCompleted().first().single()

        assertEquals(10, row.totalCount)
        assertEquals(3, row.forgottenCount)
        assertEquals(items[2].label, row.firstForgotten) // lowest position, not the first marked
    }

    @Test
    fun upcomingLeavesOutCompletedHikes() = runTest {
        repo.createHike("Faraya Trail", LocalDate.of(2026, 12, 12), Difficulty.MODERATE)
        completedHike("Chouf Cedars", LocalDate.of(2026, 10, 25), "2026-10-25T18:00:00Z")

        assertEquals(listOf("Faraya Trail"), db.tripDao().observeUpcoming().first().map { it.trip.routeName })
        assertEquals(listOf("Chouf Cedars"), db.tripDao().observeCompleted().first().map { it.trip.routeName })
    }

    @Test
    fun deletingATripRemovesItsItems() = runTest {
        val gone = repo.createHike("Chouf Cedars", LocalDate.of(2026, 10, 25), Difficulty.EASY).id
        val kept = repo.createHike("Faraya Trail", LocalDate.of(2026, 12, 12), Difficulty.MODERATE).id

        db.tripDao().deleteTrip(gone)

        assertEquals(null, db.tripDao().getTrip(gone))
        assertEquals(emptyList<Any>(), db.checklistDao().getItems(gone)) // ON DELETE CASCADE
        assertEquals(12, db.checklistDao().getItems(kept).size) // other hikes untouched
    }
}
