// JVM unit test for HikeDetailViewModel, run against fake repositories instead of Room and the
// network, with a fixed clock so "today" never moves.
// Card: protects=absolute tick writes, last tap wins (CEO T7), and the forecast panel's states
// (offline Error → Retry → Content, no row, journal mode never fetches) and the saved °C | °F choice;
// fails_when=the ViewModel computes `!current`, offline shows the generic error, Retry stays stuck,
// a completed hike calls the API, a failed tick or units change crashes the app, or switching units is not saved or changes the chips; no_claim=Room write ordering and real network timing (fakes)
package com.anthony.sentiero.ui.detail

import android.database.sqlite.SQLiteException
import com.anthony.sentiero.domain.Area
import com.anthony.sentiero.domain.DailyForecast
import com.anthony.sentiero.domain.Difficulty
import com.anthony.sentiero.domain.ForecastResult
import com.anthony.sentiero.domain.Hike
import com.anthony.sentiero.domain.Units
import com.anthony.sentiero.domain.WeatherFailure
import com.anthony.sentiero.fakes.FakeTripRepository
import com.anthony.sentiero.fakes.FakeUnitsPreference
import com.anthony.sentiero.fakes.FakeWeatherRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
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
import java.io.IOException
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
class HikeDetailViewModelTest {

    // viewModelScope runs on Dispatchers.Main, which doesn't exist on a JVM; swap in a test one.
    private val dispatcher = StandardTestDispatcher()

    // "Today" is always Sat 28 Nov 2026 in these tests.
    private val clock = Clock.fixed(Instant.parse("2026-11-28T10:00:00Z"), ZoneOffset.UTC)
    private val hikeDate = LocalDate.of(2026, 12, 5)
    private val bsharri = Area("Bsharri, North Lebanon", 34.25, 36.01)
    private val placedHike = Hike("hike", "Qadisha Valley", hikeDate, Difficulty.MODERATE, area = bsharri)
    private val sunny = DailyForecast(hikeDate, minC = 6, maxC = 14, rainPct = 10, windKmh = 18, uv = 3)

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun tickingAnItemSavesTrue() = runTest(dispatcher) {
        val repo = FakeTripRepository()
        val viewModel = HikeDetailViewModel("hike", repo, FakeWeatherRepository(), clock, FakeUnitsPreference())

        viewModel.onTick("water", checked = true)
        advanceUntilIdle()

        assertEquals(listOf("water" to true), repo.setPackedCalls)
        assertEquals(true, repo.items.value.single().isPacked)
    }

    @Test
    fun tickThenUntickFastEndsUnpacked() = runTest(dispatcher) {
        val repo = FakeTripRepository()
        val viewModel = HikeDetailViewModel("hike", repo, FakeWeatherRepository(), clock, FakeUnitsPreference())

        // Both taps arrive before either write runs, like a fast double tap.
        viewModel.onTick("water", checked = true)
        viewModel.onTick("water", checked = false)
        advanceUntilIdle()

        assertEquals(listOf("water" to true, "water" to false), repo.setPackedCalls)
        assertEquals(false, repo.items.value.single().isPacked)
    }

    @Test
    fun offlineShowsOfflineErrorAndRetryShowsContent() = runTest(dispatcher) {
        var online = false
        val weather = FakeWeatherRepository(forecast = { _, _ ->
            if (online) ForecastResult.Day(sunny) else ForecastResult.Failed(WeatherFailure.OFFLINE)
        })
        val viewModel = HikeDetailViewModel("hike", FakeTripRepository(placedHike), weather, clock, FakeUnitsPreference())
        advanceUntilIdle()
        assertEquals(ForecastPanelUi.Error(noRow = false, offline = true), viewModel.forecast.value)

        online = true
        viewModel.retryForecast()
        advanceUntilIdle()

        assertEquals(ForecastPanelUi.Content(bsharri.label, hikeDate, sunny), viewModel.forecast.value)
        assertEquals(2, weather.forecastCalls)
    }

    @Test
    fun noRowForTheDateShowsNoRowError() = runTest(dispatcher) {
        val weather = FakeWeatherRepository(forecast = { _, _ -> ForecastResult.NoRowForDate })
        val viewModel = HikeDetailViewModel("hike", FakeTripRepository(placedHike), weather, clock, FakeUnitsPreference())
        advanceUntilIdle()

        assertEquals(ForecastPanelUi.Error(noRow = true, offline = false), viewModel.forecast.value)
    }

    @Test
    fun journalModeIsHiddenAndNeverFetches() = runTest(dispatcher) {
        val completed = placedHike.copy(completedAt = Instant.parse("2026-11-28T09:00:00Z"))
        val weather = FakeWeatherRepository(forecast = { _, _ -> ForecastResult.Day(sunny) })
        val viewModel = HikeDetailViewModel("hike", FakeTripRepository(completed), weather, clock, FakeUnitsPreference())
        advanceUntilIdle()

        assertEquals(ForecastPanelUi.Hidden, viewModel.forecast.value)
        assertEquals(0, weather.forecastCalls)
    }

    @Test
    fun unitsStartFromTheSavedChoiceAndSwitchingSavesIt_chipsStayTheSame() = runTest(dispatcher) {
        val rainy = sunny.copy(rainPct = 70)
        val weather = FakeWeatherRepository(forecast = { _, _ -> ForecastResult.Day(rainy) })
        val saved = FakeUnitsPreference(Units.IMPERIAL)
        val viewModel = HikeDetailViewModel("hike", FakeTripRepository(placedHike), weather, clock, saved)
        backgroundScope.launch { viewModel.suggestions.collect {} } // WhileSubscribed needs a collector
        backgroundScope.launch { viewModel.units.collect {} }
        advanceUntilIdle()

        assertEquals(Units.IMPERIAL, viewModel.units.value)
        val chipsInFahrenheit = viewModel.suggestions.value

        viewModel.onUnitsChange(Units.METRIC)
        advanceUntilIdle()

        assertEquals(Units.METRIC, saved.units.value)
        assertEquals(Units.METRIC, viewModel.units.value)
        assertEquals(listOf("Rain jacket", "Dry bag"), chipsInFahrenheit)
        assertEquals(chipsInFahrenheit, viewModel.suggestions.value)
    }

    @Test
    fun aFailedTickSaysSoInsteadOfCrashing() = runTest(dispatcher) {
        val repo = FakeTripRepository().apply { setPackedFailure = SQLiteException("disk full") }
        val viewModel = HikeDetailViewModel("hike", repo, FakeWeatherRepository(), clock, FakeUnitsPreference())

        viewModel.onTick("water", checked = true)
        advanceUntilIdle()

        assertEquals(HikeDetailEvent.SaveFailed, viewModel.events.first())
        assertEquals(false, repo.items.value.single().isPacked)
    }

    @Test
    fun aFailedUnitsChangeSaysSoInsteadOfCrashing() = runTest(dispatcher) {
        val units = FakeUnitsPreference().apply { failure = IOException("disk full") }
        val viewModel = HikeDetailViewModel("hike", FakeTripRepository(), FakeWeatherRepository(), clock, units)

        viewModel.onUnitsChange(Units.IMPERIAL)
        advanceUntilIdle()

        assertEquals(HikeDetailEvent.SaveFailed, viewModel.events.first())
    }
}
