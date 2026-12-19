// JVM test for CompletedViewModel's search (rule 13, 2.15) with the fake repository.
// Card: protects=typing filters the rows, clearing restores them, and the field needs 3 hikes;
// fails_when=the query isn't combined with the list, or a hidden search keeps filtering;
// no_claim=the field's look and the keyboard (phone)
package com.anthony.sentiero.ui.completed

import com.anthony.sentiero.domain.CompletedSummary
import com.anthony.sentiero.domain.Difficulty
import com.anthony.sentiero.domain.Hike
import com.anthony.sentiero.fakes.FakeTripRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
class CompletedViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val clock = Clock.fixed(Instant.parse("2026-12-19T09:00:00Z"), ZoneOffset.UTC)

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun done(id: String, notes: String) = CompletedSummary(
        Hike(id, "Route $id", LocalDate.of(2026, 10, 25), Difficulty.EASY, notes = notes, completedAt = Instant.EPOCH),
        totalCount = 10, forgottenCount = 0, firstForgotten = null,
    )

    private val threeHikes = listOf(done("a", "Mud near the spring"), done("b", "lots of mud"), done("c", "Windy"))

    private fun CompletedViewModel.content() = uiState.value as CompletedUiState.Content

    @Test
    fun typingFiltersTheRowsAndClearingRestoresThem() = runTest(dispatcher) {
        val repo = FakeTripRepository().apply { completed.value = threeHikes }
        val viewModel = CompletedViewModel(repo, clock)
        backgroundScope.launch { viewModel.uiState.collect {} } // like the screen: the flow runs while collected

        viewModel.onQueryChange("mud")
        advanceUntilIdle()
        assertEquals(listOf("a", "b"), viewModel.content().rows.map { it.id })

        viewModel.onQueryChange("zzz")
        advanceUntilIdle()
        assertEquals(CompletedUiState.Content(rows = emptyList(), showSearch = true), viewModel.uiState.value)

        viewModel.onQueryChange("")
        advanceUntilIdle()
        assertEquals(3, viewModel.content().rows.size)
    }

    @Test
    fun belowThreeHikesTheFieldHidesAndItsTextIsCleared() = runTest(dispatcher) {
        val repo = FakeTripRepository().apply { completed.value = threeHikes }
        val viewModel = CompletedViewModel(repo, clock)
        backgroundScope.launch { viewModel.uiState.collect {} }
        viewModel.onQueryChange("mud")
        advanceUntilIdle()

        repo.completed.value = threeHikes.drop(1) // one hike deleted or moved back
        advanceUntilIdle()

        assertEquals("", viewModel.query.value)
        assertEquals(false, viewModel.content().showSearch)
        assertEquals(listOf("b", "c"), viewModel.content().rows.map { it.id })
    }
}
