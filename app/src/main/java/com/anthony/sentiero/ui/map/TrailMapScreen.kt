// UI layer (screen): the Map tab. The map is on top and the same trails are rows below it, so every
// trail also works offline and with TalkBack. Opening a trail swaps the rows for its details and
// "Plan this hike"; the map above stays free to zoom and drag, which a modal sheet would block.
// The rows can be closed, which leaves the screen to the map.
package com.anthony.sentiero.ui.map

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.anthony.sentiero.R
import com.anthony.sentiero.domain.Trail
import com.anthony.sentiero.domain.TrailGrade
import com.anthony.sentiero.domain.trailGrade
import com.anthony.sentiero.domain.trailLengthKm
import com.anthony.sentiero.domain.walkingMinutes
import com.anthony.sentiero.ui.components.sentieroTopBarColors
import com.anthony.sentiero.ui.theme.LightColors
import com.anthony.sentiero.ui.theme.color
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrailMapScreen(
    viewModel: TrailMapViewModel,
    onPlanHike: (trailId: String) -> Unit,
    bottomBar: @Composable () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val listState = rememberLazyListState() // kept here, so closing a trail returns to the same row
    // Only this screen cares whether the list is open, so it isn't in the ViewModel. It survives rotation.
    var listOpen by rememberSaveable { mutableStateOf(true) }

    // Back closes the trail first, then leaves the tab.
    BackHandler(enabled = state.selected != null, onBack = viewModel::dismiss)

    Scaffold(
        topBar = {
            TopAppBar(
                colors = sentieroTopBarColors(),
                title = {
                    Column {
                        Text(
                            stringResource(R.string.app_full_name),
                            style = MaterialTheme.typography.labelMedium,
                        )
                        Text(stringResource(R.string.tab_map), style = MaterialTheme.typography.headlineSmall)
                    }
                },
            )
        },
        bottomBar = bottomBar,
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            MapArea(state, viewModel, modifier = Modifier.fillMaxWidth().weight(0.58f))
            val below = Modifier.fillMaxWidth().weight(0.42f)
            val trail = state.selected
            if (trail == null) {
                TrailList(
                    trails = state.trails,
                    open = listOpen,
                    onToggle = { listOpen = !listOpen },
                    listState = listState,
                    onClick = viewModel::select,
                    // Closed, only its heading is left, and the map gets the rest of the height.
                    modifier = if (listOpen) below else Modifier.fillMaxWidth(),
                )
            } else {
                TrailPanel(trail, onPlanHike = { onPlanHike(trail.id) }, onClose = viewModel::dismiss, modifier = below)
            }
        }
    }
}

/** The map with its color key, a spinner until its style has loaded, or the error with Retry. */
@Composable
private fun MapArea(state: TrailMapUiState, viewModel: TrailMapViewModel, modifier: Modifier) {
    Box(contentAlignment = Alignment.Center, modifier = modifier.background(MaterialTheme.colorScheme.surfaceContainer)) {
        if (state.tiles == MapTiles.Failed) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
                Text(stringResource(R.string.map_failed), style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
                TextButton(onClick = viewModel::retryTiles) { Text(stringResource(R.string.retry)) }
            }
        } else {
            MapLibreView(
                trails = state.trails,
                spots = state.spots,
                selected = state.selected,
                onTrailClick = viewModel::select,
                onLoaded = viewModel::tilesLoaded,
                onFailed = viewModel::tilesFailed,
                modifier = Modifier.fillMaxSize(),
            )
            if (state.tiles == MapTiles.Loading) CircularProgressIndicator()
            ColorKey(
                grades = state.trails.map(::trailGrade).distinct().sorted(),
                modifier = Modifier.align(Alignment.TopStart).padding(8.dp),
            )
        }
    }
}

/** What the line colors mean; only the grades on the map. Light in both themes, like the map. */
@Composable
private fun ColorKey(grades: List<TrailGrade>, modifier: Modifier) {
    if (grades.isEmpty()) return
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .background(LightColors.surface.copy(alpha = 0.92f), MaterialTheme.shapes.small)
            .padding(horizontal = 10.dp, vertical = 6.dp),
    ) {
        grades.forEach { grade ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(Modifier.size(width = 16.dp, height = 4.dp).background(grade.color, CircleShape))
                Text(gradeName(grade), style = MaterialTheme.typography.labelMedium, color = LightColors.onSurface)
            }
        }
    }
}

/** The heading is always there and opens or closes the rows under it. */
@Composable
private fun TrailList(
    trails: List<Trail>,
    open: Boolean,
    onToggle: () -> Unit,
    listState: LazyListState,
    onClick: (String) -> Unit,
    modifier: Modifier,
) {
    Column(modifier = modifier) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggle)
                .heightIn(min = 56.dp)
                .padding(horizontal = 16.dp),
        ) {
            Text(
                stringResource(R.string.map_heading),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f).semantics { heading() },
            )
            Icon(
                if (open) Icons.Filled.KeyboardArrowDown else Icons.Filled.KeyboardArrowUp,
                contentDescription = stringResource(if (open) R.string.hide_trails else R.string.show_trails),
            )
        }
        if (open) {
            HorizontalDivider()
            LazyColumn(state = listState) {
                items(trails, key = { it.id }) { trail ->
                    TrailRow(trail, onClick = { onClick(trail.id) })
                    HorizontalDivider()
                }
            }
        }
    }
}

@Composable
private fun TrailRow(trail: Trail, onClick: () -> Unit) {
    val grade = trailGrade(trail)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .heightIn(min = 72.dp)
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        HikerBadge(grade, size = 36.dp)
        Column {
            Text(trail.title, style = MaterialTheme.typography.titleLarge)
            Text(
                stringResource(R.string.trail_meta, gradeName(grade), kmText(trail), timeText(walkingMinutes(trail))),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** The open trail: its numbers and the button. The text scrolls, so the button is always visible. */
@Composable
private fun TrailPanel(trail: Trail, onPlanHike: () -> Unit, onClose: () -> Unit, modifier: Modifier) {
    val grade = trailGrade(trail)
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Column(modifier = modifier.background(MaterialTheme.colorScheme.surfaceContainerLow)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(start = 16.dp, end = 4.dp, top = 8.dp),
        ) {
            HikerBadge(grade, size = 36.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text(trail.title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
                Text(
                    listOfNotNull(gradeName(grade), trail.ref).joinToString(" · "),
                    style = MaterialTheme.typography.bodyMedium,
                    color = muted,
                )
            }
            IconButton(onClick = onClose) {
                Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.close_trail))
            }
        }
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            Row(modifier = Modifier.fillMaxWidth()) {
                Stat(R.string.stat_distance, kmText(trail), Modifier.weight(1f))
                Stat(R.string.stat_time, timeText(walkingMinutes(trail)), Modifier.weight(1f))
                Stat(R.string.stat_climb, stringResource(R.string.metres, trail.climbM), Modifier.weight(1f))
                Stat(R.string.stat_descent, stringResource(R.string.metres, trail.descentM), Modifier.weight(1f))
            }
            if (trail.warning) {
                Text(
                    stringResource(R.string.trail_warning),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            if (trail.near.isNotEmpty()) {
                Text(stringResource(R.string.trail_near, trail.near.joinToString(", ")), style = MaterialTheme.typography.bodyMedium)
            }
            if (trail.gaps.isNotEmpty()) {
                Text(stringResource(R.string.trail_gaps), style = MaterialTheme.typography.bodyMedium)
            }
            Text(stringResource(R.string.trail_note), style = MaterialTheme.typography.bodyMedium, color = muted)
        }
        Button(
            onClick = onPlanHike,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        ) { Text(stringResource(R.string.plan_this_hike)) }
    }
}

@Composable
private fun Stat(label: Int, value: String, modifier: Modifier) {
    // Read together by TalkBack: "Distance, 8.6 km".
    Column(modifier = modifier.semantics(mergeDescendants = true) {}) {
        Text(stringResource(label), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleMedium)
    }
}

/** The same badge as on the map. Its meaning is also written next to it, so it needs no description. */
@Composable
private fun HikerBadge(grade: TrailGrade, size: Dp) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(size).background(Color.White, CircleShape).padding(2.dp).background(grade.color, CircleShape),
    ) {
        Icon(painterResource(R.drawable.ic_hiking), contentDescription = null, tint = Color.White, modifier = Modifier.size(size * 0.6f))
    }
}

@Composable
private fun gradeName(grade: TrailGrade): String = stringResource(
    when (grade) {
        TrailGrade.EASY -> R.string.grade_easy
        TrailGrade.MODERATE -> R.string.grade_moderate
        TrailGrade.HARD -> R.string.grade_hard
        TrailGrade.VERY_HARD -> R.string.grade_very_hard
    }
)

@Composable
private fun kmText(trail: Trail): String =
    stringResource(R.string.km, String.format(Locale.ENGLISH, "%.1f", trailLengthKm(trail)))

/** "3 h", "2 h 30" or "30 min"; [minutes] is always a whole number of half hours. */
@Composable
private fun timeText(minutes: Int): String = when {
    minutes < 60 -> stringResource(R.string.half_hour)
    minutes % 60 == 0 -> stringResource(R.string.hours, minutes / 60)
    else -> stringResource(R.string.hours_half, minutes / 60)
}
