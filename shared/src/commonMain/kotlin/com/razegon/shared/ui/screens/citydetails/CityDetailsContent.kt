package com.razegon.shared.ui.screens.citydetails

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil3.ImageLoader
import com.razegon.shared.domain.model.PlaceData
import com.razegon.shared.domain.model.WikidataInfo
import com.razegon.shared.domain.model.WikimediaImage
import com.razegon.shared.openAppSettings
import com.razegon.shared.ui.components.DetailsPager
import com.razegon.shared.ui.components.PlaceListItem
import com.razegon.shared.ui.components.WikidataInfoSection
import com.razegon.shared.ui.components.createPages
import com.razegon.shared.ui.components.map.MapLocationButton
import com.razegon.shared.ui.screens.map.CityMapSection
import kotlinx.coroutines.awaitCancellation
import org.maplibre.compose.location.LocationState
import org.maplibre.compose.location.rememberDefaultLocationProvider
import org.maplibre.compose.location.rememberLocationState

@Composable
fun CityDetailsContent(
    placeData: PlaceData,
    children: List<PlaceData>,
    wikidataInfo: WikidataInfo?,
    wikimediaImages: Map<Int, WikimediaImage>,
    imageLoader: ImageLoader,
    onPlaceClick: (PlaceData) -> Unit,
    isMapFullscreen: Boolean,
    onOpenFullscreen: () -> Unit,
    onCloseFullscreen: () -> Unit,
    selectedPlaceId: Int?,
    onPlaceSelected: (Int?) -> Unit
) {
    var showMap by remember { mutableStateOf(true) }

    val pages = createPages(
        wikimediaImages = wikimediaImages,
        images = placeData.place.placeImages,
        descriptions = placeData.content.descriptions,
        wikimediaRefs = placeData.place.wikimediaImages
    )

    val pagerState = rememberPagerState(
        pageCount = { pages.size }
    )

    var openedAppSettings by remember {
        mutableStateOf(false)
    }

    var locationProviderVersion by remember {
        mutableIntStateOf(0)
    }

    val locationState = key(locationProviderVersion) {
        rememberLocationState(
            provider = rememberDefaultLocationProvider(),
            enabled = isMapFullscreen ||
                    (pagerState.currentPage == 0 && showMap)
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
            awaitCancellation()
        } finally {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val snackbarHostState = remember {
        SnackbarHostState()
    }

    val openAppSettings = openAppSettings()

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize()
    ) {
        val normalPanelHeight = (maxHeight - 12.dp) * 0.5f
        val pagerHeight by animateDpAsState(
            targetValue = if (pagerState.currentPage == 0 && !isMapFullscreen) {
                normalPanelHeight
            } else {
                maxHeight
            }
        )

        if (isMapFullscreen) {
            CityMapSection(
                placeData = placeData,
                children = children,
                modifier = Modifier.fillMaxSize(),
                onPlaceClick = onPlaceClick,
                onExpandClick = onCloseFullscreen,
                isFullscreen = true,
                selectedPlaceId = selectedPlaceId,
                onPlaceSelected = onPlaceSelected,
                wikimediaImages = wikimediaImages,
                imageLoader = imageLoader,
                locationState = locationState
            )
        } else {
            DetailsPager(
                placeData = placeData,
                pages = pages,
                wikimediaImages = wikimediaImages,
                imageLoader = imageLoader,
                pagerState = pagerState,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(pagerHeight)
            ) {
                wikidataInfo?.let { info ->
                    WikidataInfoSection(info = info)
                }
            }

            if (pagerState.currentPage == 0) {
                CityBottomPanel(
                    placeData = placeData,
                    children = children,
                    showMap = showMap,
                    onShowMapChange = { showMap = it },
                    selectedPlaceId = selectedPlaceId,
                    onPlaceSelected = onPlaceSelected,
                    wikimediaImages = wikimediaImages,
                    imageLoader = imageLoader,
                    locationState = locationState,
                    onPlaceClick = onPlaceClick,
                    onOpenFullscreen = onOpenFullscreen,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(normalPanelHeight)
                        .align(Alignment.BottomCenter)
                )
            }
        }
    }

    if (isMapFullscreen) {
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

    SnackbarHost(
        hostState = snackbarHostState
    )
}

@Composable
private fun CityBottomPanel(
    placeData: PlaceData,
    children: List<PlaceData>,
    showMap: Boolean,
    onShowMapChange: (Boolean) -> Unit,
    selectedPlaceId: Int?,
    onPlaceSelected: (Int?) -> Unit,
    wikimediaImages: Map<Int, WikimediaImage>,
    imageLoader: ImageLoader,
    locationState: LocationState,
    onPlaceClick: (PlaceData) -> Unit,
    onOpenFullscreen: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Mapa")

            Switch(
                checked = showMap,
                onCheckedChange = onShowMapChange,
                modifier = Modifier.scale(0.75f)
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            if (showMap) {
                CityMapSection(
                    placeData = placeData,
                    children = children,
                    modifier = Modifier.fillMaxSize(),
                    onPlaceClick = onPlaceClick,
                    onExpandClick = onOpenFullscreen,
                    isFullscreen = false,
                    selectedPlaceId = selectedPlaceId,
                    onPlaceSelected = onPlaceSelected,
                    wikimediaImages = wikimediaImages,
                    imageLoader = imageLoader,
                    locationState = locationState
                )
            } else {
                LazyRow(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(children) { child ->
                        val imageUrl = child.place.wikimediaImages
                            .firstOrNull()
                            ?.let { imageRef ->
                                wikimediaImages[imageRef.pageId]?.let { image ->
                                    image.thumbnailUrl ?: image.url
                                }
                            } ?: child.place.placeImages.firstOrNull()

                        PlaceListItem(
                            placeData = child,
                            imageLoader = imageLoader,
                            imageUrl = imageUrl,
                            modifier = Modifier.width(180.dp),
                            imageHeight = 140.dp,
                            onClick = onPlaceClick
                        )
                    }
                }
            }
        }
    }
}
