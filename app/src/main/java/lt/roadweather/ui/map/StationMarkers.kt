package lt.roadweather.ui.map

import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import com.google.android.gms.maps.model.BitmapDescriptor
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.MapsComposeExperimentalApi
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import kotlinx.collections.immutable.PersistentList
import lt.roadweather.domain.model.Station
import lt.roadweather.ui.common.stationNameText

/**
 * Renders one map pin per station.
 *
 * Uses plain [Marker], not `MarkerComposable`/`MarkerInfoWindow`: those
 * rasterise a Compose subtree into a bitmap for every marker, which is what
 * makes a few hundred pins stutter. Around 200 native markers need no
 * clustering.
 *
 * Each marker is wrapped in [key] so that adding or removing stations through
 * filtering updates the affected pins instead of rebuilding the whole set.
 */
@OptIn(MapsComposeExperimentalApi::class)
@Composable
fun StationMarkers(
    stations: PersistentList<Station>,
    icons: Map<StationMarkerCategory, BitmapDescriptor?>,
    onStationClick: (Station) -> Unit,
) {
    stations.forEach { station ->
        key(station.id) {
            val markerState = remember(station.id, station.latitude, station.longitude) {
                MarkerState(position = LatLng(station.latitude, station.longitude))
            }

            Marker(
                state = markerState,
                // Shown by the Maps accessibility layer and on long press; the
                // detail sheet is the real presentation.
                title = stationNameText(station),
                icon = icons[station.markerCategory()],
                onClick = {
                    onStationClick(station)
                    // true suppresses the default info window, leaving the
                    // bottom sheet as the single detail surface.
                    true
                },
            )
        }
    }
}
