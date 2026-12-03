package com.razegon.shared.ui.components.map.location

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.razegon.shared.ui.components.map.getGpsAccuracyColor
import org.maplibre.compose.layers.LocationIndicatorLayer
import org.maplibre.compose.location.LocationState
import org.maplibre.compose.util.MaplibreComposable
import org.maplibre.spatialk.units.International.Meters

@Composable
@MaplibreComposable
fun MapUserLocationLayer(
    locationState: LocationState,
    onUserLocationClick: () -> Unit = {}
) {
    val accuracyMeters = locationState.lastLocation
        ?.horizontalAccuracy
        ?.toDouble(Meters)

    val accuracyColor = getGpsAccuracyColor(accuracyMeters)

    LocationIndicatorLayer(
        id = "user-location",
        locationState = locationState,
        accuracyRadiusColor = accuracyColor.copy(alpha = 0.15f),
        accuracyRadiusBorderColor = accuracyColor,
        hitPadding = 30.dp,
        onClick = {
            onUserLocationClick()
            org.maplibre.compose.interaction.ClickResult.Consume
        }
    )
}
