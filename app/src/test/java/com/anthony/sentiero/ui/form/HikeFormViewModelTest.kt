// JVM test for HikeFormViewModel's Save with fake repositories instead of Room and the network.
// Card: protects=typed-but-unpicked area text never becomes an area, and a picked area is saved
// (DR-2D, rule 17); "Last hike" is preselected when a completed hike exists and Save copies it
// (CEO-6, rule 3); a trail from the map fills in the name, difficulty and area (2.18); Edit hike prefills
// the stored hike and saves its area unchanged (2.14); a tapped starting list replaces "Last hike" and is
// the one saved (2.29); fails_when=the typed text is saved as an area, the picked area is lost, the
// basics chip stays selected, Save ignores the selected chip, or editing creates a hike or drops the area;
// no_claim=Room writes the three columns (instrumented tests cover the database)
package com.anthony.sentiero.ui.form

import com.anthony.sentiero.domain.Area
import com.anthony.sentiero.domain.CompletedSummary
import com.anthony.sentiero.domain.Hike
import com.anthony.sentiero.domain.ListSource
import com.anthony.sentiero.domain.Difficulty
import com.anthony.sentiero.domain.Place
import com.anthony.sentiero.domain.PlaceSearchResult
import com.anthony.sentiero.domain.StartingList
import com.anthony.sentiero.fakes.FakeTrailRepository
import com.anthony.sentiero.fakes.FakeTripRepository
import com.anthony.sentiero.fakes.FakeWeatherRepository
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
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class HikeFormViewModelTest {

    // viewModelScope runs on Dispatchers.Main, which doesn't exist on a JVM; swap in a test one.
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun HikeFormViewModel.fillRequiredFields() {
        onRouteNameChange("Qadisha Valley")
        onDatePicked(LocalDate.of(2026, 12, 12))
        onDifficultyPicked(Difficulty.MODERATE)
    }

    @Test
    fun unpickedTextSavesWithoutAnAreaAndAPickedPlaceIsSaved() = runTest(dispatcher) {
        val bsharri = Place("Bsharri", "North Lebanon", "Lebanon", 34.25, 36.01)
        val repo = FakeTripRepository()
        val weather = FakeWeatherRepository(search = { PlaceSearchResult.Found(listOf(bsharri)) })

        // Typed, even searched, but never picked: saves with no area.
        val unpicked = HikeFormViewModel(repo, weather, FakeTrailRepository())
        unpicked.fillRequiredFields()
        unpicked.areaSearch.onTextChange("Bsharri")
        unpicked.areaSearch.submit()
        advanceUntilIdle()
        unpicked.save {}
        advanceUntilIdle()

        // Picked: saves the place's area.
        val picked = HikeFormViewModel(repo, weather, FakeTrailRepository())
        picked.fillRequiredFields()
        picked.areaSearch.pick(bsharri)
        picked.save {}
        advanceUntilIdle()

        assertEquals(listOf(null, Area("Bsharri, North Lebanon", 34.25, 36.01)), repo.createdAreas)
    }

    @Test
    fun lastHikeIsPreselectedWhenACompletedHikeExists() = runTest(dispatcher) {
        val chouf = Hike("chouf", "Chouf Cedars Loop", LocalDate.of(2026, 11, 22), Difficulty.EASY)
        val repo = FakeTripRepository()
        repo.completed.value = listOf(CompletedSummary(chouf, totalCount = 10, forgottenCount = 1, firstForgotten = "Sun hat"))
        val viewModel = HikeFormViewModel(repo, FakeWeatherRepository(), FakeTrailRepository())
        advanceUntilIdle()

        assertEquals(LastHikeOption("chouf", "Chouf Cedars Loop", 10), viewModel.uiState.value.lastHike)
        assertEquals(true, viewModel.uiState.value.startsFromLastHike)

        var saved: SavedHike? = null
        viewModel.fillRequiredFields()
        viewModel.save { saved = it }
        advanceUntilIdle()

        assertEquals(listOf<ListSource>(ListSource.LastHike("chouf")), repo.createdSources)
        assertEquals(SavedHike("new-hike", fromLastHike = true, fellBackToBasics = false), saved)
    }

    @Test
    fun aTrailIdFillsInTheFormAndAnUnknownIdStaysBlank() = runTest(dispatcher) {
        val repo = FakeTripRepository()
        val fromMap = HikeFormViewModel(repo, FakeWeatherRepository(), FakeTrailRepository(), trailId = "6")
        val unknown = HikeFormViewModel(repo, FakeWeatherRepository(), FakeTrailRepository(), trailId = "nowhere")
        advanceUntilIdle()

        assertEquals("Ehden to Qannoubine", fromMap.uiState.value.routeName)
        assertEquals(Difficulty.MODERATE, fromMap.uiState.value.difficulty)
        assertEquals(Area("Ehden, North Lebanon", 34.29, 35.96), fromMap.areaSearch.pickedArea)
        assertEquals(null, fromMap.uiState.value.date) // still the user's to pick
        assertEquals("", unknown.uiState.value.routeName)
        assertEquals(null, unknown.areaSearch.pickedArea)
    }

    @Test
    fun editModePrefillsAndSavesTheStoredAreaUnchanged() = runTest(dispatcher) {
        val bsharri = Area("Bsharri, North Lebanon", 34.25, 36.01)
        val stored = Hike("hike", "Qadisha Valley", LocalDate.of(2026, 12, 19), Difficulty.EASY, area = bsharri)
        val repo = FakeTripRepository(hike = stored)
        val viewModel = HikeFormViewModel(repo, FakeWeatherRepository(), FakeTrailRepository(), editId = "hike")
        advanceUntilIdle()

        val ui = viewModel.uiState.value
        assertEquals(true, ui.isEditing)
        assertEquals(listOf("Qadisha Valley", LocalDate.of(2026, 12, 19), Difficulty.EASY), listOf(ui.routeName, ui.date, ui.difficulty))
        assertEquals(bsharri, viewModel.areaSearch.pickedArea)

        viewModel.onDifficultyPicked(Difficulty.HARD)
        var saved: SavedHike? = null
        viewModel.save { saved = it }
        advanceUntilIdle()

        assertEquals(listOf(stored.copy(difficulty = Difficulty.HARD)), repo.updatedHikes)
        assertEquals(emptyList<Area?>(), repo.createdAreas) // nothing was created
        assertEquals("hike", saved?.id)
    }

    @Test
    fun aTappedStartingListReplacesLastHikeAndIsSaved() = runTest(dispatcher) {
        val chouf = Hike("chouf", "Chouf Cedars Loop", LocalDate.of(2026, 11, 22), Difficulty.EASY)
        val repo = FakeTripRepository()
        repo.completed.value = listOf(CompletedSummary(chouf, totalCount = 10, forgottenCount = 0, firstForgotten = null))
        val viewModel = HikeFormViewModel(repo, FakeWeatherRepository(), FakeTrailRepository())
        advanceUntilIdle()

        viewModel.onStartingListPicked(StartingList.OVERNIGHT)
        viewModel.onLastHikePicked()
        assertEquals(true, viewModel.uiState.value.startsFromLastHike) // back to the last hike
        viewModel.onStartingListPicked(StartingList.WINTER)
        assertEquals(false, viewModel.uiState.value.startsFromLastHike)

        viewModel.fillRequiredFields()
        viewModel.save {}
        advanceUntilIdle()
        assertEquals(listOf<ListSource>(ListSource.Template(StartingList.WINTER)), repo.createdSources)
    }
}
