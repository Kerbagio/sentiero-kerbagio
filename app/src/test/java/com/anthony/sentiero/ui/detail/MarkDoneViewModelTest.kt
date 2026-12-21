// JVM test for MarkDoneViewModel with a fake repository (answer 1, T2, rule 5, ENG-R9, ENG-R10).
// Card: protects=the sheet opens from what was saved, "Discard your notes?" appears only after an
// edit, and a failed save keeps the draft; fails_when=the sheet opens empty, closing always asks,
// or a failure loses the typed notes; a typed duplicate adds a copy, or ✕ shows on the list's own
// items, or text left in the add field is lost on Save; no_claim=the sheet's look and the dismiss gestures (phone)
package com.anthony.sentiero.ui.detail

import android.database.sqlite.SQLiteException
import com.anthony.sentiero.domain.Difficulty
import com.anthony.sentiero.domain.Hike
import com.anthony.sentiero.domain.PackingItem
import com.anthony.sentiero.fakes.FakeTripRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class MarkDoneViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun repo() = FakeTripRepository(
        hike = Hike("hike", "Qadisha Valley", LocalDate.of(2026, 11, 28), Difficulty.EASY, notes = "Windy."),
        items = listOf(
            PackingItem("water", "Water (2 L)", isPacked = true),
            PackingItem("hat", "Sun hat", isPacked = false, position = 1, forgotten = true),
            PackingItem("map", "Paper map", isPacked = false, position = 2, addedAfterHike = true),
        ),
    )

    @Test
    fun opensFromTheSavedNotesAndFlags() = runTest(dispatcher) {
        val vm = MarkDoneViewModel("hike", repo())
        vm.start()
        advanceUntilIdle()

        val ui = vm.ui.value
        assertTrue(ui.loaded)
        assertEquals("Windy.", ui.notes)
        assertEquals(listOf(false, true, false), ui.rows.map { it.forgotten })
    }

    @Test
    fun hasChangesOnlyAfterAnEdit() = runTest(dispatcher) {
        val vm = MarkDoneViewModel("hike", repo())
        vm.start()
        advanceUntilIdle()
        assertFalse(vm.ui.value.hasChanges)

        vm.onToggleForgot("water")
        assertTrue(vm.ui.value.hasChanges)
        vm.onToggleForgot("water") // back to what was saved
        assertFalse(vm.ui.value.hasChanges)

        vm.onNotesChange("Windy. Bring a headlamp.")
        assertTrue(vm.ui.value.hasChanges)
    }

    @Test
    fun aFailedSaveKeepsTheDraft() = runTest(dispatcher) {
        val repo = repo().apply { saveJournalFailure = SQLiteException("disk full") }
        val vm = MarkDoneViewModel("hike", repo)
        vm.start()
        advanceUntilIdle()
        vm.onNotesChange("Lost the trail after the spring.")
        vm.onToggleForgot("water")

        vm.save(markDone = true)
        advanceUntilIdle()

        val ui = vm.ui.value
        assertTrue(ui.saveFailed)
        assertFalse(ui.isSaving)
        assertEquals("Lost the trail after the spring.", ui.notes)
        assertEquals(listOf(true, true, false), ui.rows.map { it.forgotten })
        assertTrue(ui.hasChanges)
    }

    @Test
    fun aDuplicateLabelFlagsTheExistingRowInsteadOfAddingACopy() = runTest(dispatcher) {
        val vm = MarkDoneViewModel("hike", repo())
        vm.start()
        advanceUntilIdle()

        vm.onAddTextChange(" water (2 l) ")
        vm.onAddForgotten()

        val ui = vm.ui.value
        assertEquals(3, ui.rows.size) // no copy
        assertTrue(ui.rows.first { it.id == "water" }.forgotten)
        assertEquals("", ui.addText)
    }

    @Test
    fun crossShowsOnlyOnNewOrAddedAfterHikeRows() = runTest(dispatcher) {
        val repo = repo()
        val vm = MarkDoneViewModel("hike", repo)
        vm.start()
        advanceUntilIdle()

        vm.onAddTextChange("Headlamp")
        vm.onAddForgotten()
        assertEquals(listOf(false, false, true, true), vm.ui.value.rows.map { it.removable })
        val headlamp = vm.ui.value.rows.last()
        assertTrue(headlamp.isNew && headlamp.forgotten)

        vm.onRemoveRow("water") // the list's own item: no ✕, so nothing happens
        vm.onRemoveRow(headlamp.id) // new row: leaves the draft, nothing to delete
        vm.onRemoveRow("map") // added after an earlier hike: deleted on Save
        assertEquals(listOf("water", "hat"), vm.ui.value.rows.map { it.id })
        assertTrue(vm.ui.value.hasChanges)

        vm.save(markDone = true)
        advanceUntilIdle()
        val draft = repo.savedJournals.single().first
        assertEquals(setOf("map"), draft.removedIds)
        assertTrue(draft.added.isEmpty())
    }

    @Test
    fun textLeftInTheAddFieldIsSavedAndCountsAsAChange() = runTest(dispatcher) {
        val repo = repo()
        val vm = MarkDoneViewModel("hike", repo)
        vm.start()
        advanceUntilIdle()

        vm.onAddTextChange("Headlamp") // typed, but Done was never pressed
        assertTrue(vm.ui.value.hasChanges) // so closing asks "Discard your notes?"

        vm.save(markDone = true)
        advanceUntilIdle()
        val added = repo.savedJournals.single().first.added.single()
        assertEquals("Headlamp", added.label)
        assertTrue(added.forgotten)
    }
}
