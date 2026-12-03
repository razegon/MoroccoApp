package com.razegon.shared.ui.components.map

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.ImageLoader
import coil3.compose.AsyncImage
import com.razegon.shared.domain.model.PlaceData
import com.razegon.shared.domain.model.WikimediaImage
import org.maplibre.spatialk.geojson.Position
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

@Composable
fun CityPlacePreviewCard(
    placeData: PlaceData?,
    wikimediaImages: Map<Int, WikimediaImage>,
    imageLoader: ImageLoader,
    userLocation: Position? = null,
    isFullscreen: Boolean = false,
    onDetailsClick: (PlaceData) -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedContent(
        targetState = placeData,
        modifier = modifier,
        contentKey = { it?.place?.placeId },
        transitionSpec = {
            (fadeIn() + slideInVertically { it / 2 }) togetherWith
                    (fadeOut() + slideOutVertically { it / 2 })
        },
        label = "poiPreview"
    ) { selected ->

        // Use the target state supplied by AnimatedContent.
        // This avoids reading an outdated external placeData value
        // while the card is transitioning between selected places.
        selected?.let { place ->

            // Calculate the straight-line distance from the user's
            // current GPS position to the selected place.
            // The value is recalculated whenever userLocation changes.
            val distanceMeters = userLocation?.let { location ->

                val latitude = place.place.latitude
                val longitude = place.place.longitude

                if (latitude != null && longitude != null) {
                    calculateDistanceMeters(
                        startLatitude = location.latitude,
                        startLongitude = location.longitude,
                        endLatitude = latitude,
                        endLongitude = longitude
                    )
                } else {
                    null
                }
            }

            // Prefer a Wikimedia thumbnail; use the place's own
            // image as a fallback when no Wikimedia image is available.
            val imageUrl = place.place.wikimediaImages
                .firstNotNullOfOrNull { imageRef ->
                    imageRef?.let { wikimediaImages[it.pageId] }
                        ?.let { image ->
                            image.thumbnailUrl ?: image.url
                        }
                }
                ?: place.place.placeImages
                    .firstOrNull { !it.isNullOrBlank() }

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(
                        max = if (isFullscreen) 560.dp else 440.dp
                    ),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                elevation = CardDefaults.cardElevation(
                    defaultElevation = 8.dp
                )
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AsyncImage(
                        model = imageUrl,
                        imageLoader = imageLoader,
                        contentDescription = place.content.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(
                                if (isFullscreen) 116.dp else 96.dp
                            )
                            .clip(RoundedCornerShape(14.dp))
                    )

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            // Display the place category.
                            Text(
                                text = place.place.placeType.name
                                    .replace('_', ' ')
                                    .lowercase()
                                    .replaceFirstChar { it.uppercase() },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )

                            // Display the place name.
                            Text(
                                text = place.content.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )

                            // Display a short description of the place.
                            Text(
                                text = place.content.snippet
                                    ?: place.content.descriptions.firstOrNull()
                                    ?: "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = if (isFullscreen) 3 else 2,
                                overflow = TextOverflow.Ellipsis
                            )

                            // Show the distance only when both GPS position
                            // and valid coordinates of the selected place exist.
                            distanceMeters?.let { distance ->
                                Text(
                                    text = "Od Ciebie: ${formatDistance(distance)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        // Open the full details of the selected place.
                        Button(
                            onClick = { onDetailsClick(place) },
                            modifier = Modifier.padding(top = 6.dp)
                        ) {
                            Text("Szczegóły")
                        }
                    }
                }
            }
        }
    }
}

/**
 * Calculates the great-circle distance between two geographic coordinates
 * using the Haversine formula.
 *
 * The result represents straight-line distance over the Earth's surface,
 * not a road or walking route.
 *
 * @return Distance in meters, or null when coordinates are invalid.
 */
private fun calculateDistanceMeters(
    startLatitude: Double,
    startLongitude: Double,
    endLatitude: Double,
    endLongitude: Double
): Double? {

    // Reject invalid or non-finite geographic coordinates.
    if (
        !startLatitude.isFinite() ||
        !startLongitude.isFinite() ||
        !endLatitude.isFinite() ||
        !endLongitude.isFinite() ||
        startLatitude !in -90.0..90.0 ||
        endLatitude !in -90.0..90.0 ||
        startLongitude !in -180.0..180.0 ||
        endLongitude !in -180.0..180.0
    ) {
        return null
    }

    // Mean radius of the Earth in meters.
    val earthRadiusMeters = 6_371_000.0

    // Convert degrees to radians using Kotlin Multiplatform math.
    val degreesToRadians = kotlin.math.PI / 180.0

    val lat1 = startLatitude * degreesToRadians
    val lat2 = endLatitude * degreesToRadians

    val deltaLat = (endLatitude - startLatitude) * degreesToRadians
    val deltaLon = (endLongitude - startLongitude) * degreesToRadians

    // Haversine formula.
    val sinHalfLat = sin(deltaLat / 2)
    val sinHalfLon = sin(deltaLon / 2)

    val a = sinHalfLat * sinHalfLat +
            cos(lat1) * cos(lat2) *
            sinHalfLon * sinHalfLon

    // Clamp the intermediate value to avoid floating-point errors
    // causing an invalid square root near antipodal coordinates.
    val clampedA = a.coerceIn(0.0, 1.0)

    val centralAngle = 2 * atan2(
        sqrt(clampedA),
        sqrt(1.0 - clampedA)
    )

    return earthRadiusMeters * centralAngle
}

/**
 * Formats distance according to the display threshold:
 * - below 1000 meters: rounded whole meters (e.g. 850 m)
 * - from 1000 meters: kilometers with one decimal place (e.g. 1,4 km)
 *
 * Uses integer arithmetic for predictable formatting in commonMain.
 */
private fun formatDistance(distanceMeters: Double): String {
    // Round the distance before checking the display unit.
    val roundedMeters = distanceMeters.roundToInt()

    return if (roundedMeters >= 1000.0) {

        // Calculate kilometers in tenths to avoid locale-dependent formatting.
        val tenthsOfKilometer = (roundedMeters / 100.0).roundToInt()

        val wholeKilometers = tenthsOfKilometer / 10
        val decimalPart = tenthsOfKilometer % 10

        "$wholeKilometers,$decimalPart km"
    } else {

        // Display rounded distance in whole meters.
        "$roundedMeters m"
    }
}
