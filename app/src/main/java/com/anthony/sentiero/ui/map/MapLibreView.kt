// UI layer (component): the MapLibre map inside Compose. MapLibre is a classic Android View, so
// AndroidView hosts it and a lifecycle observer passes on start / resume / pause / stop / destroy.
// All MapLibre code stays in this file: the screen only passes trails in and gets a tapped id back.
// It draws the land and the marked trails: no location layer, no "my location" button.
package com.anthony.sentiero.ui.map

import android.content.Context
import android.graphics.RectF
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.anthony.sentiero.R
import com.anthony.sentiero.domain.LatLon
import com.anthony.sentiero.domain.Spot
import com.anthony.sentiero.domain.Trail
import com.anthony.sentiero.domain.TrailGrade
import com.anthony.sentiero.domain.trailGrade
import com.anthony.sentiero.domain.trailMiddle
import com.anthony.sentiero.ui.theme.LightColors
import com.anthony.sentiero.ui.theme.TrailEasy
import com.anthony.sentiero.ui.theme.color
import kotlinx.coroutines.delay
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapLibreMapOptions
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.expressions.Expression.eq
import org.maplibre.android.style.expressions.Expression.get
import org.maplibre.android.style.expressions.Expression.interpolate
import org.maplibre.android.style.expressions.Expression.linear
import org.maplibre.android.style.expressions.Expression.literal
import org.maplibre.android.style.expressions.Expression.stop
import org.maplibre.android.style.expressions.Expression.switchCase
import org.maplibre.android.style.expressions.Expression.toColor
import org.maplibre.android.style.expressions.Expression.zoom
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.HillshadeLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory.circleColor
import org.maplibre.android.style.layers.PropertyFactory.circleOpacity
import org.maplibre.android.style.layers.PropertyFactory.circleRadius
import org.maplibre.android.style.layers.PropertyFactory.circleStrokeColor
import org.maplibre.android.style.layers.PropertyFactory.circleStrokeOpacity
import org.maplibre.android.style.layers.PropertyFactory.circleStrokeWidth
import org.maplibre.android.style.layers.PropertyFactory.hillshadeExaggeration
import org.maplibre.android.style.layers.PropertyFactory.hillshadeHighlightColor
import org.maplibre.android.style.layers.PropertyFactory.hillshadeShadowColor
import org.maplibre.android.style.layers.PropertyFactory.iconAllowOverlap
import org.maplibre.android.style.layers.PropertyFactory.iconIgnorePlacement
import org.maplibre.android.style.layers.PropertyFactory.iconImage
import org.maplibre.android.style.layers.PropertyFactory.iconOpacity
import org.maplibre.android.style.layers.PropertyFactory.iconPadding
import org.maplibre.android.style.layers.PropertyFactory.iconSize
import org.maplibre.android.style.layers.PropertyFactory.lineCap
import org.maplibre.android.style.layers.PropertyFactory.lineColor
import org.maplibre.android.style.layers.PropertyFactory.lineDasharray
import org.maplibre.android.style.layers.PropertyFactory.lineJoin
import org.maplibre.android.style.layers.PropertyFactory.lineWidth
import org.maplibre.android.style.layers.PropertyFactory.symbolPlacement
import org.maplibre.android.style.layers.PropertyFactory.symbolSpacing
import org.maplibre.android.style.layers.PropertyFactory.textAllowOverlap
import org.maplibre.android.style.layers.PropertyFactory.textAnchor
import org.maplibre.android.style.layers.PropertyFactory.textColor
import org.maplibre.android.style.layers.PropertyFactory.textField
import org.maplibre.android.style.layers.PropertyFactory.textFont
import org.maplibre.android.style.layers.PropertyFactory.textHaloColor
import org.maplibre.android.style.layers.PropertyFactory.textHaloWidth
import org.maplibre.android.style.layers.PropertyFactory.textOffset
import org.maplibre.android.style.layers.PropertyFactory.textRadialOffset
import org.maplibre.android.style.layers.PropertyFactory.textSize
import org.maplibre.android.style.layers.PropertyFactory.textVariableAnchor
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.android.style.sources.RasterDemSource
import org.maplibre.android.style.sources.TileSet
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.Geometry
import org.maplibre.geojson.LineString
import org.maplibre.geojson.MultiLineString
import org.maplibre.geojson.Point

private const val STYLE_URL = "https://tiles.openfreemap.org/styles/liberty" // free, no key
private const val LOAD_TIMEOUT_MS = 10_000L // the same as the forecast's requests

// Sources (the data) and layers (how it is drawn).
private const val TERRAIN = "terrain"
private const val TRAILS = "trails"
private const val TRAIL_OUTLINE = "trail-outline"
private const val TRAIL_GAPS = "trail-gaps"
private const val TRAIL_ARROWS = "trail-arrows"
private const val TRAIL_ENDS = "trail-ends"
private const val HIKERS = "hikers"
private const val SPOTS = "spots"
private const val START_FINISH = "start-finish"

@Composable
fun MapLibreView(
    trails: List<Trail>,
    spots: List<Spot>,
    selected: Trail?,
    onTrailClick: (String) -> Unit,
    onLoaded: () -> Unit,
    onFailed: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    // The map keeps its listeners for its whole life; these make them call the newest lambdas.
    val currentOnTrailClick by rememberUpdatedState(onTrailClick)
    val currentOnLoaded by rememberUpdatedState(onLoaded)
    val currentOnFailed by rememberUpdatedState(onFailed)

    // textureMode: the map moves and fades with the screen, like any other view.
    val mapView = remember {
        MapView(context, MapLibreMapOptions.createFromAttributes(context).textureMode(true)).apply { onCreate(null) }
    }
    var map by remember { mutableStateOf<MapLibreMap?>(null) }
    var style by remember { mutableStateOf<Style?>(null) }
    var cameraPlaced by remember { mutableStateOf(false) }

    ForwardLifecycle(mapView)

    LaunchedEffect(mapView) {
        mapView.addOnDidFailLoadingMapListener { currentOnFailed() } // the server answered with an error
        mapView.getMapAsync { m ->
            m.uiSettings.isTiltGesturesEnabled = false // a flat map, north up
            m.uiSettings.isRotateGesturesEnabled = false
            val reach = with(density) { 20.dp.toPx() } // a finger is wider than a trail
            m.addOnMapClickListener { tapped ->
                val at = m.projection.toScreenLocation(tapped)
                val finger = RectF(at.x - reach, at.y - reach, at.x + reach, at.y + reach)
                // The nearest hiker wins, then a line passing under the finger.
                val hit = m.queryRenderedFeatures(finger, HIKERS).minByOrNull { hiker ->
                    val point = hiker.geometry() as Point
                    tapped.distanceTo(LatLng(point.latitude(), point.longitude()))
                }
                    ?: m.queryRenderedFeatures(finger, TRAILS).firstOrNull()
                hit?.let { currentOnTrailClick(it.getStringProperty("id")) }
                hit != null
            }
            m.setStyle(STYLE_URL) { loaded ->
                addHillShading(loaded)
                addIcons(loaded, context)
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

    // The data: every trail, its two ends, its hiker, and the famous spots.
    LaunchedEffect(style, trails, spots) {
        val s = style ?: return@LaunchedEffect
        s.show(TRAILS, trails.map { it.feature(it.line()) })
        s.show(TRAIL_GAPS, trails.flatMap { trail -> trail.gaps.map { gap -> trail.feature(line(gap)) } })
        s.show(TRAIL_ENDS, trails.flatMap { listOf(it.feature(it.start.point()), it.feature(it.finish.point())) })
        s.show(HIKERS, trails.map { it.feature(trailMiddle(it).point()) })
        s.show(SPOTS, spots.map { spot ->
            Feature.fromGeometry(spot.position.point()).apply { addStringProperty("name", spot.name) }
        })
    }

    // The open trail: the others fade, Start and Finish appear, and the camera moves to it.
    // It runs only when the selection changes, so it never fights the user's own zooming.
    LaunchedEffect(style, trails, selected) {
        val s = style ?: return@LaunchedEffect
        highlight(s, selected?.id)
        s.show(START_FINISH, selected?.let {
            listOf(
                endFeature(it.start, "start", context.getString(R.string.trail_start)),
                endFeature(it.finish, "finish", context.getString(R.string.trail_finish)),
            )
        }.orEmpty())

        val shown = (selected?.let { listOf(it) } ?: trails).flatMap { it.segments.flatten() }
        if (shown.isEmpty()) return@LaunchedEffect
        withFrameNanos {} // opening a trail can resize the map: fit the camera to the new size, not the old one
        val edge = with(density) { (if (selected == null) 24.dp else 48.dp).roundToPx() }
        val colorKey = with(density) { 40.dp.roundToPx() } // keep Start clear of the color key on top
        val camera = fit(shown, edge, top = edge + colorKey)
        // A new map starts on the whole world: jump the first time, glide after that.
        if (cameraPlaced) map?.animateCamera(camera, 700) else map?.moveCamera(camera)
        cameraPlaced = true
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

// The map stays light in the dark theme too, so it always uses the light colors (DESIGN.md).
private fun addIcons(style: Style, context: Context) {
    TrailGrade.entries.forEach { style.addImage(it.name, badge(context, it.color.toArgb(), R.drawable.ic_hiking, 30)) }
    style.addImage("start", badge(context, TrailEasy.toArgb(), R.drawable.ic_play_arrow, 26))
    style.addImage("finish", badge(context, LightColors.onSurface.toArgb(), R.drawable.ic_sports_score, 26))
    style.addImage("trail-arrow", directionArrow(context))
}

/** The layers, bottom to top. They start empty; the data comes from the sources of the same name. */
private fun addLayers(style: Style) {
    listOf(TRAILS, TRAIL_GAPS, TRAIL_ENDS, HIKERS, SPOTS, START_FINISH).forEach { style.addSource(GeoJsonSource(it)) }
    val trailColor = toColor(get("color"))
    val white = LightColors.surfaceContainerLowest.toArgb()

    // A white outline under each line keeps it readable over roads, forest and shading.
    style.addLayer(
        LineLayer(TRAIL_OUTLINE, TRAILS).withProperties(
            lineColor(white), lineWidth(byZoom(5f, 11f)), lineCap(Property.LINE_CAP_ROUND), lineJoin(Property.LINE_JOIN_ROUND),
        ),
    )
    // Dots where the map data has a hole: the trail goes on, but its exact path isn't known.
    style.addLayer(
        LineLayer(TRAIL_GAPS, TRAIL_GAPS).withProperties(
            lineColor(trailColor), lineWidth(byZoom(2f, 4f)), lineCap(Property.LINE_CAP_ROUND), lineDasharray(arrayOf(0.1f, 2f)),
        ),
    )
    style.addLayer(
        LineLayer(TRAILS, TRAILS).withProperties(
            lineColor(trailColor), lineWidth(byZoom(3f, 7f)), lineCap(Property.LINE_CAP_ROUND), lineJoin(Property.LINE_JOIN_ROUND),
        ),
    )
    style.addLayer(
        SymbolLayer(TRAIL_ARROWS, TRAILS).withProperties(
            iconImage("trail-arrow"), symbolPlacement(Property.SYMBOL_PLACEMENT_LINE), symbolSpacing(40f),
            iconAllowOverlap(true), iconIgnorePlacement(true),
        ),
    )
    style.addLayer(
        CircleLayer(TRAIL_ENDS, TRAIL_ENDS).withProperties(
            circleColor(white), circleRadius(byZoom(1.5f, 4f)), circleStrokeColor(trailColor), circleStrokeWidth(byZoom(1.5f, 2.5f)),
        ),
    )
    style.addLayer(
        SymbolLayer(SPOTS, SPOTS).withProperties(
            textField(get("name")), textFont(arrayOf("Noto Sans Italic")), textSize(13f),
            // The name moves to a free side of its place, so a hiker doesn't cover it.
            textVariableAnchor(arrayOf("center", "left", "right", "top", "bottom")), textRadialOffset(1f),
            textColor(LightColors.primary.toArgb()), textHaloColor(white), textHaloWidth(1.5f),
        ),
    )
    style.addLayer(
        SymbolLayer(HIKERS, HIKERS).withProperties(
            iconImage(get("grade")), iconSize(byZoom(0.6f, 1.1f)), iconPadding(0f), // no overlap: hidden hikers appear on zooming in
        ),
    )
    style.addLayer(
        SymbolLayer(START_FINISH, START_FINISH).withProperties(
            iconImage(get("icon")), iconAllowOverlap(true), iconIgnorePlacement(true),
            textField(get("name")), textFont(arrayOf("Noto Sans Bold")), textSize(14f), textAllowOverlap(true),
            textAnchor(Property.TEXT_ANCHOR_BOTTOM), textOffset(arrayOf(0f, -1.1f)),
            textColor(LightColors.onSurface.toArgb()), textHaloColor(white), textHaloWidth(2f),
        ),
    )
    highlight(style, null)
}

/** With a trail open, the others fade but stay tappable, and only the open one shows its direction. */
private fun highlight(style: Style, selectedId: String?) {
    val isSelected = eq(get("id"), literal(selectedId.orEmpty()))
    val opacity = if (selectedId == null) literal(1f) else switchCase(isSelected, literal(1f), literal(0.3f))
    // Lines get a paler color instead: a see-through line shows dark blots where it crosses itself.
    val color = if (selectedId == null) toColor(get("color")) else switchCase(isSelected, toColor(get("color")), toColor(get("paleColor")))
    listOf(TRAILS, TRAIL_GAPS).forEach { style.getLayer(it)?.setProperties(lineColor(color)) }
    style.getLayer(TRAIL_ENDS)?.setProperties(circleOpacity(opacity), circleStrokeOpacity(opacity))
    style.getLayer(HIKERS)?.setProperties(iconOpacity(opacity))
    style.getLayerAs<SymbolLayer>(TRAIL_ARROWS)?.setFilter(isSelected)
}

/** A size that grows from [far] (the whole map) to [near] (one trail filling the screen). */
private fun byZoom(far: Float, near: Float): Expression = interpolate(linear(), zoom(), stop(8f, far), stop(13f, near))

private fun Style.show(source: String, features: List<Feature>) {
    getSourceAs<GeoJsonSource>(source)?.setGeoJson(FeatureCollection.fromFeatures(features))
}

/** One drawn piece of a trail, carrying what the layers and the tap need: its id, grade and color. */
private fun Trail.feature(geometry: Geometry): Feature {
    val trail = this
    val grade = trailGrade(trail)
    return Feature.fromGeometry(geometry).apply {
        addStringProperty("id", trail.id)
        addStringProperty("grade", grade.name)
        addStringProperty("color", hex(grade.color))
        addStringProperty("paleColor", hex(lerp(grade.color, Color.White, 0.65f)))
    }
}

private fun hex(color: Color): String = String.format("#%06X", color.toArgb() and 0xFFFFFF)

private fun endFeature(at: LatLon, icon: String, label: String): Feature = Feature.fromGeometry(at.point()).apply {
    addStringProperty("icon", icon)
    addStringProperty("name", label)
}

private fun LatLon.point(): Point = Point.fromLngLat(longitude, latitude)
private fun line(points: List<LatLon>) = LineString.fromLngLats(points.map { it.point() })
private fun Trail.line() = MultiLineString.fromLngLats(segments.map { line -> line.map { it.point() } })

private fun fit(points: List<LatLon>, edge: Int, top: Int) = CameraUpdateFactory.newLatLngBounds(
    LatLngBounds.Builder().includes(points.map { LatLng(it.latitude, it.longitude) }).build(), edge, top, edge, edge,
)
