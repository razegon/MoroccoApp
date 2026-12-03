package com.razegon.shared.ui.components.map.location

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import org.maplibre.spatialk.geojson.Position

@Composable
fun MapLocationTrackingEffect(
    location: Position?,
    isTracking: Boolean,
    onLocationUpdate: suspend (Position) -> Unit
) {
    LaunchedEffect(isTracking, location) {
        if (isTracking && location != null) {
            onLocationUpdate(location)
        }
    }
}
