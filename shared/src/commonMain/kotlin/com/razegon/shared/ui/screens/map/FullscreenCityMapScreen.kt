package com.razegon.shared.ui.screens.map

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.razegon.shared.presentation.model.CityMapUiState
import coil3.ImageLoader
import com.razegon.shared.domain.model.WikimediaImage
import com.razegon.shared.domain.model.PlaceData
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.razegon.shared.openAppSettings
import com.razegon.shared.ui.components.map.MapLocationButton
import org.maplibre.compose.location.rememberDefaultLocationProvider
import org.maplibre.compose.location.rememberLocationState

@Composable
fun FullscreenCityMapScreen(
    uiState: CityMapUiState,
    onPlaceClick: (PlaceData) -> Unit,
    onBackClick: () -> Unit,
    selectedPlaceId: Int?,
    onPlaceSelected: (Int?) -> Unit,
    wikimediaImages: Map<Int, WikimediaImage>,
    imageLoader: ImageLoader
) {
    var openedAppSettings by remember {
        mutableStateOf(false)
    }

    var locationProviderVersion by remember {
        mutableIntStateOf(0)
    }

    val locationState = key(locationProviderVersion) {
        rememberLocationState(
            provider = rememberDefaultLocationProvider(),
            enabled = true
        )
    }

    val lifecycleOwner = LocalLifecycleOwner.current

    LaunchedEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && openedAppSettings) {
                openedAppSettings = false
                locationProviderVersion++
            }
        }

        lifecycleOwner.lifecycle.addObserver(observer)

        try {
            kotlinx.coroutines.awaitCancellation()
        } finally {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val snackbarHostState = remember {
        SnackbarHostState()
    }

    val openAppSettings = openAppSettings()

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState)
        }
    ) { innerPadding ->

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            val placeData = uiState.placeData

            if (placeData != null) {
                CityMapSection(
                    placeData = placeData,
                    children = uiState.children,
                    modifier = Modifier.fillMaxSize(),
                    onPlaceClick = onPlaceClick,
                    onExpandClick = onBackClick,
                    isFullscreen = true,
                    selectedPlaceId = selectedPlaceId,
                    onPlaceSelected = onPlaceSelected,
                    wikimediaImages = wikimediaImages,
                    imageLoader = imageLoader,
                    locationState = locationState
                )
            } else if (uiState.isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.Center)
                )
            } else {
                Text(
                    text = uiState.error ?: "Nie udało się wczytać mapy miasta.",
                    modifier = Modifier.align(Alignment.Center)
                )
            }
        }

        MapLocationButton(
            permission = locationState.permission,
            snackbarHostState = snackbarHostState,
            onRequestPermission = {
                locationState.requestPermission()
            },
            onOpenSettings = {
                openedAppSettings = true
                openAppSettings()
            }
        )
    }
}
