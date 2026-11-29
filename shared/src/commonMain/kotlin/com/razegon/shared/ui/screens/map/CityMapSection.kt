package com.razegon.shared.ui.screens.map

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import coil3.ImageLoader
import com.razegon.shared.domain.model.PlaceData
import com.razegon.shared.domain.model.WikimediaImage
import com.razegon.shared.map.marker.toMarkerStyle
import com.razegon.shared.ui.components.map.FullscreenIcon
import com.razegon.shared.ui.components.map.MapMarker
import org.maplibre.compose.camera.CameraPosition
import org.maplibre.compose.map.MaplibreMap
import org.maplibre.compose.map.rememberMapState
import org.maplibre.compose.overlay.MapOverlay
import org.maplibre.compose.overlay.include
import org.maplibre.compose.sources.GeoJsonData
import org.maplibre.compose.sources.rememberGeoJsonSource
import org.maplibre.compose.style.BaseStyle
import org.maplibre.spatialk.geojson.Position
import com.razegon.shared.ui.components.map.CityPlacePreviewCard
import org.maplibre.compose.interaction.ClickResult
import org.maplibre.compose.interaction.MapInteractions
import com.razegon.shared.domain.model.MapArea
import org.maplibre.compose.map.CameraConstraints
import org.maplibre.spatialk.geojson.BoundingBox

private const val CITY_MAP_STYLE_URL =
    "https://tiles.openfreemap.org/styles/liberty"



/**
 * Displays child places on a city map.
 *
 * This component is responsible only for browsing city attractions.
 * It does not request location permissions or track the user's position.
 */
@Composable
fun CityMapSection(
    placeData: PlaceData,
    children: List<PlaceData>,
    modifier: Modifier = Modifier,
    onPlaceClick: (PlaceData) -> Unit,
    onExpandClick: () -> Unit = {},
    isFullscreen: Boolean = false,
    selectedPlaceId: Int?,
    onPlaceSelected: (Int?) -> Unit,
    wikimediaImages: Map<Int, WikimediaImage>,
    imageLoader: ImageLoader
) {
    // Ignore places without valid coordinates.
    val mappedChildren = children.filter { child ->
        val latitude = child.place.latitude
        val longitude = child.place.longitude

        latitude != null &&
                longitude != null &&
                latitude.isFinite() &&
                longitude.isFinite() &&
                latitude in -90.0..90.0 &&
                longitude in -180.0..180.0
    }

    // Prefer the city's own coordinates; otherwise use the center of its children.
    val centerLatitude = placeData.place.latitude
        ?: mappedChildren.mapNotNull { it.place.latitude }
            .takeIf { it.isNotEmpty() }
            ?.average()

    val centerLongitude = placeData.place.longitude
        ?: mappedChildren.mapNotNull { it.place.longitude }
            .takeIf { it.isNotEmpty() }
            ?.average()

    if (centerLatitude == null || centerLongitude == null) {
        return
    }

    val latitudes = mappedChildren.mapNotNull { it.place.latitude }
    val longitudes = mappedChildren.mapNotNull { it.place.longitude }

    val padding = 0.02

    val mapArea = if (latitudes.isNotEmpty() && longitudes.isNotEmpty()) {
        val south = latitudes.min() - padding
        val north = latitudes.max() + padding
        val west = longitudes.min() - padding
        val east = longitudes.max() + padding

        MapArea(
            south = south.coerceAtLeast(-90.0),
            west = west.coerceAtLeast(-180.0),
            north = north.coerceAtMost(90.0),
            east = east.coerceAtMost(180.0),
            minZoom = 11.0,
            maxZoom = 18.0
        )
    } else {
        MapArea(
            south = centerLatitude - 0.05,
            west = centerLongitude - 0.05,
            north = centerLatitude + 0.05,
            east = centerLongitude + 0.05,
            minZoom = 11.0,
            maxZoom = 18.0
        )
    }

    // GeoJSON uses [longitude, latitude] coordinate order.
    val geoJson = buildString {
        append("""{"type":"FeatureCollection","features":[""")

        append(
            mappedChildren.joinToString(",") { child ->
                """{"type":"Feature","properties":{"placeId":${child.place.placeId},"iconKey":"${child.place.placeType.toMarkerStyle().iconKey}"},"geometry":{"type":"Point","coordinates":[${child.place.longitude},${child.place.latitude}]}}"""
            }
        )

        append("]}")
    }

    val mapState = rememberMapState(
        baseStyle = BaseStyle.Uri(CITY_MAP_STYLE_URL),
        initialCameraPosition = CameraPosition(
            center = Position(
                latitude = centerLatitude,
                longitude = centerLongitude
            ),
            zoom = (placeData.place.zoom ?: 13f).toDouble()
        )
    ) {

        val placesSource = rememberGeoJsonSource(
            data = GeoJsonData.JsonString(geoJson)
        ) {
            cluster = true
            clusterRadius = 60
            clusterMinPoints = 2
            clusterMaxZoom = 15
        }

        MapMarker(
            source = placesSource,
            places = mappedChildren,
            onPlaceClick = { place ->
                onPlaceSelected(place.place.placeId)
            }
        )

    }

    val cameraConstraints = CameraConstraints {
        boundingBox = BoundingBox(
            west = mapArea.west,
            south = mapArea.south,
            east = mapArea.east,
            north = mapArea.north
        )

        minZoom = mapArea.minZoom
        maxZoom = mapArea.maxZoom
    } ?: CameraConstraints.Standard

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Color.LightGray)
    ) {
        MaplibreMap(
            state = mapState,
            modifier = Modifier.fillMaxSize(),
            cameraConstraints = cameraConstraints,
            interactions = MapInteractions {
                callbacks {
                    click {
                        onUnhandled {
                            onPlaceSelected(null)
                            ClickResult.Consume
                        }
                    }
                }
            }
        ) {

            include(MapOverlay.None)

            Surface(
                onClick = onExpandClick,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 24.dp, end = 8.dp)
                    .size(32.dp),
                shape = CircleShape,
                color = Color.White,
                shadowElevation = 4.dp
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    FullscreenIcon(isFullscreen = isFullscreen)
                }
            }
        }

        CityPlacePreviewCard(
            placeData = mappedChildren.firstOrNull {
                it.place.placeId == selectedPlaceId
            },
            wikimediaImages = wikimediaImages,
            imageLoader = imageLoader,
            isFullscreen = isFullscreen,
            onDetailsClick = onPlaceClick,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(12.dp)
        )
    }
}

