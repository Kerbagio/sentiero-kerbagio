// UI layer (component): the MapLibre map inside Compose. MapLibre is a classic Android View, so
// AndroidView hosts it and a lifecycle observer passes on start / resume / pause / stop / destroy.
// All MapLibre code stays in this file: the screen only passes spots in and gets a tapped id back.
// It only draws the land, the spots and their trails: no location layer, no "my location" button.
package com.anthony.sentiero.ui.map

import android.graphics.RectF
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.anthony.sentiero.domain.Landmark
import com.anthony.sentiero.domain.LatLon
import com.anthony.sentiero.domain.haversineKm
import com.anthony.sentiero.ui.theme.LightColors
import kotlinx.coroutines.delay
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapLibreMapOptions
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression.color
import org.maplibre.android.style.expressions.Expression.eq
import org.maplibre.android.style.expressions.Expression.get
import org.maplibre.android.style.expressions.Expression.literal
import org.maplibre.android.style.expressions.Expression.switchCase
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.HillshadeLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory.circleColor
import org.maplibre.android.style.layers.PropertyFactory.circleRadius
import org.maplibre.android.style.layers.PropertyFactory.circleStrokeColor
import org.maplibre.android.style.layers.PropertyFactory.circleStrokeWidth
import org.maplibre.android.style.layers.PropertyFactory.hillshadeExaggeration
import org.maplibre.android.style.layers.PropertyFactory.hillshadeHighlightColor
import org.maplibre.android.style.layers.PropertyFactory.hillshadeShadowColor
import org.maplibre.android.style.layers.PropertyFactory.lineCap
import org.maplibre.android.style.layers.PropertyFactory.lineColor
import org.maplibre.android.style.layers.PropertyFactory.lineJoin
import org.maplibre.android.style.layers.PropertyFactory.lineWidth
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.android.style.sources.RasterDemSource
import org.maplibre.android.style.sources.TileSet
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.MultiLineString
import org.maplibre.geojson.Point

private const val STYLE_URL = "https://tiles.openfreemap.org/styles/liberty" // free, no key
private const val LOAD_TIMEOUT_MS = 10_000L // the same as the forecast's requests
private const val SPOTS = "spots"   // each name is used for a source and the layer that draws it
private const val TRAILS = "trails"
private const val SELECTED_TRAIL = "selected-trail"
private const val TERRAIN = "terrain"

@Composable
fun MapLibreView(
    landmarks: List<Landmark>,
    selected: Landmark?,
    selectedTrailId: Long?,
    onSpotClick: (String) -> Unit,
    onLoaded: () -> Unit,
    onFailed: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    // The map keeps its listeners for its whole life; these make them call the newest lambdas.
    val currentOnSpotClick by rememberUpdatedState(onSpotClick)
    val currentOnLoaded by rememberUpdatedState(onLoaded)
    val currentOnFailed by rememberUpdatedState(onFailed)

    // textureMode: the map moves and fades with the screen, like any other view.
    val mapView = remember {
        MapView(context, MapLibreMapOptions.createFromAttributes(context).textureMode(true)).apply { onCreate(null) }
    }
    var map by remember { mutableStateOf<MapLibreMap?>(null) }
    var style by remember { mutableStateOf<Style?>(null) }

    ForwardLifecycle(mapView)

    LaunchedEffect(mapView) {
        mapView.addOnDidFailLoadingMapListener { currentOnFailed() } // the server answered with an error
        mapView.getMapAsync { m ->
            m.uiSettings.isTiltGesturesEnabled = false // a flat map, north up
            m.uiSettings.isRotateGesturesEnabled = false
            val reach = with(density) { 24.dp.toPx() } // a 48dp touch target around an 8dp marker
            m.addOnMapClickListener { tapped ->
                val at = m.projection.toScreenLocation(tapped)
                val here = LatLon(tapped.latitude, tapped.longitude)
                m.queryRenderedFeatures(RectF(at.x - reach, at.y - reach, at.x + reach, at.y + reach), SPOTS)
                    .minByOrNull { haversineKm(here, (it.geometry() as Point).toLatLon()) } // neighbours: take the nearest
                    ?.let { currentOnSpotClick(it.getStringProperty("id")) }
                true
            }
            m.setStyle(STYLE_URL) { loaded ->
                addHillShading(loaded)
                addLayers(loaded)
                map = m
                style = loaded
                currentOnLoaded()
            }
        }
    }

    // With no network MapLibre reports nothing and waits forever, so stop waiting after 10 s.
    // A map saved from an earlier visit loads well before that, even offline.
    LaunchedEffect(mapView) {
        delay(LOAD_TIMEOUT_MS)
        if (style == null) currentOnFailed()
    }

    // Markers. The first camera position shows every spot.
    LaunchedEffect(style, landmarks) {
        if (landmarks.isEmpty()) return@LaunchedEffect
        style?.getSourceAs<GeoJsonSource>(SPOTS)?.setGeoJson(
            FeatureCollection.fromFeatures(landmarks.map { spot ->
                Feature.fromGeometry(Point.fromLngLat(spot.longitude, spot.latitude)).apply { addStringProperty("id", spot.id) }
            })
        )
        map?.moveCamera(fit(landmarks.map { LatLon(it.latitude, it.longitude) }, with(density) { 40.dp.roundToPx() }))
    }

    // The selected spot's marker and trails, and the selected trail on top.
    LaunchedEffect(style, selected, selectedTrailId) {
        val s = style ?: return@LaunchedEffect
        highlightSpot(s, selected?.id)
        val (picked, others) = selected?.trails.orEmpty().partition { it.osmId == selectedTrailId }
        s.getSourceAs<GeoJsonSource>(TRAILS)?.setGeoJson(lines(others.flatMap { it.segments }))
        s.getSourceAs<GeoJsonSource>(SELECTED_TRAIL)?.setGeoJson(lines(picked.flatMap { it.segments }))
        // Show the picked trail, or all of the spot's trails until one is picked.
        val shown = picked.ifEmpty { others }.flatMap { it.segments.flatten() }
        if (shown.isNotEmpty()) map?.animateCamera(fit(shown, with(density) { 48.dp.roundToPx() }))
    }

    AndroidView(factory = { mapView }, modifier = modifier)
}

/** MapView needs the screen's lifecycle calls, and one onDestroy when it leaves the screen. */
@Composable
private fun ForwardLifecycle(mapView: MapView) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
                else -> Unit // onCreate ran when the view was built; onDestroy runs below
            }
        }
        lifecycle.addObserver(observer) // also replays START and RESUME if they already happened
        onDispose {
            lifecycle.removeObserver(observer)
            // Removed while the screen is still showing (the error replaces the map): stop it first.
            if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) mapView.onPause()
            if (lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) mapView.onStop()
            mapView.onDestroy()
        }
    }
}

// The map stays light in the dark theme too, so it always uses the light colors (DESIGN.md).
private val primary = LightColors.primary.toArgb()
private val primaryContainer = LightColors.primaryContainer.toArgb()
private val outline = LightColors.outline.toArgb()

/**
 * Shades valleys and ridges from free elevation tiles (AWS Open Data, no key). It goes under the
 * roads, so they stay readable. If these tiles fail to load, the map just shows without shading.
 */
private fun addHillShading(style: Style) {
    val elevation = TileSet("2.2.0", "https://s3.amazonaws.com/elevation-tiles-prod/terrarium/{z}/{x}/{y}.png").apply {
        encoding = "terrarium" // how the height is packed into each pixel's color
        setMaxZoom(15f)
        // The map's "i" dialog only lists credits written as links.
        attribution = "<a href=\"https://registry.opendata.aws/terrain-tiles/\">Terrain: Mapzen, AWS Open Data</a>"
    }
    style.addSource(RasterDemSource(TERRAIN, elevation, 256))
    val shading = HillshadeLayer(TERRAIN, TERRAIN).withProperties(
        hillshadeExaggeration(0.4f),
        hillshadeShadowColor(arrayOf("#4D4D4D")),
        hillshadeHighlightColor(arrayOf("#FFFFFF")),
    )
    val firstRoad = style.layers.firstOrNull { it is LineLayer && it.sourceLayer == "transportation" }
    if (firstRoad != null) style.addLayerBelow(shading, firstRoad.id) else style.addLayer(shading)
}

/** Empty sources and the layers that draw them, bottom to top: other trails, selected trail, markers. */
private fun addLayers(style: Style) {
    listOf(TRAILS, SELECTED_TRAIL, SPOTS).forEach { style.addSource(GeoJsonSource(it)) }
    style.addLayer(
        LineLayer(TRAILS, TRAILS).withProperties(lineColor(outline), lineWidth(2f)),
    )
    style.addLayer(
        LineLayer(SELECTED_TRAIL, SELECTED_TRAIL).withProperties(
            lineColor(primary), lineWidth(4f), lineCap(Property.LINE_CAP_ROUND), lineJoin(Property.LINE_JOIN_ROUND),
        ),
    )
    style.addLayer(
        CircleLayer(SPOTS, SPOTS).withProperties(circleStrokeColor(Color.White.toArgb()), circleStrokeWidth(2f)),
    )
    highlightSpot(style, null)
}

/** DESIGN.md: 8dp primary-container markers; the selected one is 10dp primary. */
private fun highlightSpot(style: Style, selectedId: String?) {
    val isSelected = eq(get("id"), literal(selectedId.orEmpty()))
    style.getLayer(SPOTS)?.setProperties(
        circleColor(switchCase(isSelected, color(primary), color(primaryContainer))),
        circleRadius(switchCase(isSelected, literal(10f), literal(8f))),
    )
}

private fun lines(segments: List<List<LatLon>>): Feature =
    Feature.fromGeometry(MultiLineString.fromLngLats(segments.map { line -> line.map { Point.fromLngLat(it.longitude, it.latitude) } }))

private fun fit(points: List<LatLon>, paddingPx: Int) = CameraUpdateFactory.newLatLngBounds(
    LatLngBounds.Builder().includes(points.map { LatLng(it.latitude, it.longitude) }).build(), paddingPx,
)

private fun Point.toLatLon() = LatLon(latitude(), longitude())
