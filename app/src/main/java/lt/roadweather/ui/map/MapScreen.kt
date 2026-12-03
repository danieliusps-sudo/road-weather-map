package lt.roadweather.ui.map

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapType
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.rememberCameraPositionState
import lt.roadweather.R
import lt.roadweather.ui.common.ErrorBanner
import lt.roadweather.ui.filter.ActiveFilterChips
import lt.roadweather.ui.filter.FilterSheet

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapScreen(
    onOpenSettings: () -> Unit,
    onSignOut: () -> Unit,
    viewModel: MapViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showFilterSheet by remember { mutableStateOf(false) }

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(LITHUANIA_CENTRE, COUNTRY_ZOOM)
    }
    val markerIcons = rememberMarkerIcons()

    // Centres the map on a tapped station so the bottom sheet does not cover it.
    val selectedStation = state.selectedStation
    LaunchedEffect(selectedStation?.id) {
        val target = selectedStation ?: return@LaunchedEffect
        // Only re-centres. The zoom level stays wherever the user left it, so
        // tapping a marker cannot strand them at a zoom they did not choose.
        cameraPositionState.animate(
            update = CameraUpdateFactory.newLatLng(
                LatLng(target.latitude, target.longitude),
            ),
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.map_title)) },
                actions = {
                    IconButton(
                        onClick = viewModel::refresh,
                        enabled = !state.isLoading && !state.isRefreshing,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = stringResource(R.string.action_refresh),
                        )
                    }
                    IconButton(onClick = { showFilterSheet = true }) {
                        BadgedBox(
                            badge = {
                                if (state.filters.isActive) {
                                    Badge {
                                        Text(state.filters.activeCriteriaCount.toString())
                                    }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Filled.FilterList,
                                contentDescription = stringResource(R.string.action_filter),
                            )
                        }
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(
                            imageVector = Icons.Filled.Settings,
                            contentDescription = stringResource(R.string.action_settings),
                        )
                    }
                    IconButton(onClick = onSignOut) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = stringResource(R.string.action_sign_out),
                        )
                    }
                },
            )
        },
    ) { contentPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPadding)
        ) {
            GoogleMap(
                modifier = Modifier.fillMaxSize(),
                cameraPositionState = cameraPositionState,
                properties = remember { MapProperties(mapType = MapType.NORMAL) },
                uiSettings = remember {
                    MapUiSettings(
                        zoomControlsEnabled = true,
                        // The app requests no location permission: every station
                        // carries its own coordinates, so there is nothing to
                        // gain from the user's position.
                        myLocationButtonEnabled = false,
                    )
                },
            ) {
                StationMarkers(
                    stations = state.visibleStations,
                    icons = markerIcons,
                    onStationClick = { viewModel.onStationSelected(it.id) },
                )
            }

            Column(modifier = Modifier.fillMaxWidth()) {
                if (state.isLoading || state.isRefreshing) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
                state.errorRes?.let { errorRes ->
                    ErrorBanner(
                        messageRes = errorRes,
                        onDismiss = viewModel::dismissError,
                    )
                }
                ActiveFilterChips(
                    filters = state.filters,
                    onFiltersChange = viewModel::onFiltersChange,
                    onClearAll = viewModel::clearFilters,
                )
            }

            if (state.isEmptyAfterFiltering) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(24.dp),
                ) {
                    Text(
                        text = stringResource(R.string.map_no_stations_match),
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            }
        }
    }

    if (showFilterSheet) {
        FilterSheet(
            initialFilters = state.filters,
            availableRoadCodes = state.availableRoadCodes,
            visibleCount = state.visibleStations.size,
            totalCount = state.stations.size,
            onApply = { newFilters ->
                viewModel.onFiltersChange(newFilters)
                showFilterSheet = false
            },
            onReset = viewModel::clearFilters,
            onDismiss = { showFilterSheet = false },
        )
    }

    selectedStation?.let { station ->
        StationDetailSheet(
            station = station,
            onDismiss = { viewModel.onStationSelected(null) },
        )
    }
}

/** Roughly the geographic centre of Lithuania, with a zoom that frames the country. */
private val LITHUANIA_CENTRE = LatLng(55.17, 23.88)
private const val COUNTRY_ZOOM = 6.6f
