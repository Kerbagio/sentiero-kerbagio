// JVM test for TrailMapViewModel with a fake list of trails (decision 13).
// Card: protects=opening a trail, closing it, and keeping it open after the ViewModel is rebuilt;
// fails_when=dismiss leaves a trail open or the open trail isn't in SavedStateHandle;
// no_claim=what MapLibre draws (phone)
package com.anthony.sentiero.ui.map

import androidx.lifecycle.SavedStateHandle
import com.anthony.sentiero.fakes.FakeTrailRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TrailMapViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun openingAnotherTrailReplacesTheFirstAndDismissClosesIt() = runTest(dispatcher) {
        val viewModel = TrailMapViewModel(FakeTrailRepository(), SavedStateHandle())
        viewModel.select("6")
        advanceUntilIdle()
        assertEquals("Ehden to Qannoubine", viewModel.uiState.value.selected?.title)

        viewModel.select("19")
        advanceUntilIdle()
        assertEquals("Barouk to Maasser", viewModel.uiState.value.selected?.title)

        viewModel.dismiss()
        advanceUntilIdle()
        assertNull(viewModel.uiState.value.selected)
        assertEquals(2, viewModel.uiState.value.trails.size) // the map still shows them all
    }

    @Test
    fun theOpenTrailSurvivesANewViewModel() = runTest(dispatcher) {
        val saved = SavedStateHandle()
        TrailMapViewModel(FakeTrailRepository(), saved).select("6")

        val rebuilt = TrailMapViewModel(FakeTrailRepository(), saved)
        advanceUntilIdle()

        assertEquals("Ehden to Qannoubine", rebuilt.uiState.value.selected?.title)
    }
}
