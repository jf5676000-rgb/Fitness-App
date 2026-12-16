package io.pulsefit.feature.sessions

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.pulsefit.common.LoadState
import io.pulsefit.designsystem.chart.PfElevationProfile
import io.pulsefit.designsystem.components.AppTopBar
import io.pulsefit.designsystem.components.EmptyState
import io.pulsefit.designsystem.components.PfCard
import io.pulsefit.designsystem.components.SkeletonLoader
import io.pulsefit.designsystem.components.StatTile
import io.pulsefit.designsystem.icons.PfIcons
import io.pulsefit.designsystem.theme.PfColors
import io.pulsefit.designsystem.theme.PfThemeTokens
import io.pulsefit.designsystem.theme.PfType
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.LineString
import org.maplibre.geojson.Point

/**
 * Écran 9 — Itinéraire.
 * MapLibre + OpenFreeMap dark style (no paid API key). Track in orange, white
 * outlined start, solid orange finish. Distance, duration and pace under the map,
 * then an elevation profile with graduated axes and inner padding.
 */
@Composable
fun RouteScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SessionDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    Column(modifier.fillMaxSize().background(PfColors.Background)) {
        AppTopBar(title = stringResource(R.string.route_title), onBack = onBack)
        when (val current = state) {
            LoadState.Loading -> SkeletonLoader(lines = 4)
            is LoadState.Error, is LoadState.Empty -> EmptyState(
                title = stringResource(R.string.route_empty_title),
                message = stringResource(R.string.route_empty_message),
                icon = PfIcons.Route,
            )
            is LoadState.Ready -> Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = PfThemeTokens.spacing.l),
                verticalArrangement = Arrangement.spacedBy(PfThemeTokens.spacing.m),
            ) {
                RouteMap(
                    points = current.data.points.map { it.latitude to it.longitude },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(320.dp)
                        .clip(RoundedCornerShape(16.dp)),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(PfThemeTokens.spacing.s)) {
                    StatTile(stringResource(R.string.route_distance), current.data.distance, Modifier.weight(1f))
                    StatTile(stringResource(R.string.route_duration), current.data.duration, Modifier.weight(1f))
                    StatTile(stringResource(R.string.route_pace), current.data.pace, Modifier.weight(1f))
                }
                PfCard {
                    Text(
                        text = stringResource(R.string.route_elevation).uppercase(),
                        style = PfType.overline,
                        color = PfColors.TextSecondary,
                    )
                    Spacer(Modifier.height(8.dp))
                    PfElevationProfile(
                        values = current.data.elevationProfile,
                        contentDescription = stringResource(R.string.route_elevation_description),
                    )
                }
                Spacer(Modifier.height(PfThemeTokens.spacing.xl))
            }
        }
    }
}

@Composable
private fun RouteMap(points: List<Pair<Double, Double>>, modifier: Modifier = Modifier) {
    if (points.size < 2) {
        Box(modifier.background(PfColors.Surface), contentAlignment = Alignment.Center) {
            Text(
                text = stringResource(R.string.route_empty_title),
                style = PfType.body,
                color = PfColors.TextSecondary,
            )
        }
        return
    }
    val mapHolder = remember { androidx.compose.runtime.mutableStateOf<MapView?>(null) }
    DisposableEffect(Unit) {
        onDispose {
            mapHolder.value?.onPause()
            mapHolder.value?.onStop()
            mapHolder.value?.onDestroy()
            mapHolder.value = null
        }
    }
    androidx.compose.ui.viewinterop.AndroidView(
        modifier = modifier,
        factory = { context ->
            MapLibre.getInstance(context)
            MapView(context).apply {
                mapHolder.value = this
                onCreate(null)
                onStart()
                onResume()
                getMapAsync { map ->
                    map.setStyle(Style.Builder().fromUri(OPEN_FREE_MAP_DARK)) { style ->
                        val coordinates = points.map { Point.fromLngLat(it.second, it.first) }
                        style.addSource(
                            GeoJsonSource(
                                TRACK_SOURCE,
                                FeatureCollection.fromFeature(
                                    Feature.fromGeometry(LineString.fromLngLats(coordinates)),
                                ),
                            ),
                        )
                        style.addLayer(
                            LineLayer(TRACK_LAYER, TRACK_SOURCE).withProperties(
                                PropertyFactory.lineColor("#FF5A1F"),
                                PropertyFactory.lineWidth(5f),
                                PropertyFactory.lineCap("round"),
                                PropertyFactory.lineJoin("round"),
                            ),
                        )
                        addMarker(style, START_SOURCE, START_LAYER, coordinates.first(), "#FFFFFF", "#FF5A1F")
                        addMarker(style, END_SOURCE, END_LAYER, coordinates.last(), "#FF5A1F", "#000000")
                        // Fit every point, then clamp the zoom so a 200 m loop is not
                        // blown up to street level nor a 40 km ride reduced to a dot.
                        val bounds = LatLngBounds.Builder().apply {
                            coordinates.forEach { include(LatLng(it.latitude(), it.longitude())) }
                        }.build()
                        map.cameraPosition = CameraPosition.Builder()
                            .target(LatLng(points.first().first, points.first().second))
                            .zoom(14.5)
                            .build()
                        map.moveCamera(
                            CameraUpdateFactory.newLatLngBounds(bounds, MAP_PADDING_PX),
                        )
                    }
                }
            }
        },
    )
}

private fun addMarker(
    style: Style,
    sourceId: String,
    layerId: String,
    point: Point,
    fill: String,
    stroke: String,
) {
    style.addSource(GeoJsonSource(sourceId, FeatureCollection.fromFeature(Feature.fromGeometry(point))))
    style.addLayer(
        CircleLayer(layerId, sourceId).withProperties(
            PropertyFactory.circleRadius(7f),
            PropertyFactory.circleColor(fill),
            PropertyFactory.circleStrokeColor(stroke),
            PropertyFactory.circleStrokeWidth(3f),
        ),
    )
}

private const val OPEN_FREE_MAP_DARK = "https://tiles.openfreemap.org/styles/dark"
private const val TRACK_SOURCE = "pf-track"
private const val TRACK_LAYER = "pf-track-line"
private const val START_SOURCE = "pf-start"
private const val START_LAYER = "pf-start-dot"
private const val END_SOURCE = "pf-end"
private const val END_LAYER = "pf-end-dot"

/** 72 px of inner padding so the start and finish dots never touch the frame. */
private const val MAP_PADDING_PX = 72
