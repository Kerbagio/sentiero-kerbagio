// JVM unit test for HikeDetailViewModel's tick, run against a fake repository instead of Room,
// so it checks only the ViewModel's own decision: save the checkbox's new value as-is.
// Card: protects=absolute writes, last tap wins (CEO T7); fails_when=the ViewModel computes
// `!current`; no_claim=Room write ordering (fake repository)
package com.anthony.sentiero.ui.detail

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
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HikeDetailViewModelTest {

    // viewModelScope runs on Dispatchers.Main, which doesn't exist on a JVM; swap in a test one.
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun tickingAnItemSavesTrue() = runTest(dispatcher) {
        val repo = FakeTripRepository()
        val viewModel = HikeDetailViewModel("hike", repo)

        viewModel.onTick("water", checked = true)
        advanceUntilIdle()

        assertEquals(listOf("water" to true), repo.setPackedCalls)
        assertEquals(true, repo.items.value.single().isPacked)
    }

    @Test
    fun tickThenUntickFastEndsUnpacked() = runTest(dispatcher) {
        val repo = FakeTripRepository()
        val viewModel = HikeDetailViewModel("hike", repo)

        // Both taps arrive before either write runs, like a fast double tap.
        viewModel.onTick("water", checked = true)
        viewModel.onTick("water", checked = false)
        advanceUntilIdle()

        assertEquals(listOf("water" to true, "water" to false), repo.setPackedCalls)
        assertEquals(false, repo.items.value.single().isPacked)
    }
}
