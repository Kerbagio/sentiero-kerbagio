// JVM test for LandmarkMapViewModel with a fake list of spots (decision 13).
// Card: protects=selecting a spot and a trail, closing the sheet, and keeping the selection after
// the ViewModel is rebuilt; fails_when=dismiss leaves a trail drawn, a new spot keeps the old
// spot's trail, or the selection isn't in SavedStateHandle; no_claim=what MapLibre draws (phone)
package com.anthony.sentiero.ui.map

import androidx.lifecycle.SavedStateHandle
import com.anthony.sentiero.fakes.FakeLandmarkRepository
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
class LandmarkMapViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun selectingASpotThenATrailAndDismissClearsBoth() = runTest(dispatcher) {
        val viewModel = LandmarkMapViewModel(FakeLandmarkRepository(), SavedStateHandle())
        viewModel.select("qadisha-valley")
        viewModel.selectTrail(6)
        advanceUntilIdle()
        assertEquals("Qadisha Valley", viewModel.uiState.value.selected?.name)
        assertEquals(6L, viewModel.uiState.value.selectedTrailId)

        viewModel.select("chouf-cedars") // another spot: the old trail goes away
        advanceUntilIdle()
        assertEquals("Chouf Cedars", viewModel.uiState.value.selected?.name)
        assertNull(viewModel.uiState.value.selectedTrailId)

        viewModel.selectTrail(17)
        viewModel.dismiss()
        advanceUntilIdle()
        assertNull(viewModel.uiState.value.selected)
        assertNull(viewModel.uiState.value.selectedTrailId)
    }

    @Test
    fun theSelectionSurvivesANewViewModel() = runTest(dispatcher) {
        val saved = SavedStateHandle()
        LandmarkMapViewModel(FakeLandmarkRepository(), saved).apply {
            select("qadisha-valley")
            selectTrail(5)
        }

        val rebuilt = LandmarkMapViewModel(FakeLandmarkRepository(), saved)
        advanceUntilIdle()

        assertEquals("Qadisha Valley", rebuilt.uiState.value.selected?.name)
        assertEquals(5L, rebuilt.uiState.value.selectedTrailId)
    }
}
