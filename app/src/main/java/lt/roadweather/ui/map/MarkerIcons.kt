package lt.roadweather.ui.map

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import com.google.android.gms.maps.model.BitmapDescriptor
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import lt.roadweather.R
import lt.roadweather.domain.model.RoadSurface
import lt.roadweather.domain.model.Station
import lt.roadweather.ui.theme.SurfaceDamp
import lt.roadweather.ui.theme.SurfaceDry
import lt.roadweather.ui.theme.SurfaceIce
import lt.roadweather.ui.theme.SurfaceSnow
import lt.roadweather.ui.theme.SurfaceUnknown
import lt.roadweather.ui.theme.SurfaceWet

/**
 * Visual grouping for markers, ordered by how much a driver should care.
 *
 * A station carrying an active warning is shown as a warning regardless of its
 * surface state, because that is the thing worth noticing on a glance at the map.
 */
enum class StationMarkerCategory(
    val hue: Float,
    val legendColor: Color,
    @StringRes val labelRes: Int,
) {
    WARNING(BitmapDescriptorFactory.HUE_RED, SurfaceIce, R.string.legend_warning),
    ICE(BitmapDescriptorFactory.HUE_VIOLET, SurfaceIce, R.string.surface_ice),
    SNOW(BitmapDescriptorFactory.HUE_AZURE, SurfaceSnow, R.string.surface_snow),
    WET(BitmapDescriptorFactory.HUE_BLUE, SurfaceWet, R.string.surface_wet),
    DAMP(BitmapDescriptorFactory.HUE_CYAN, SurfaceDamp, R.string.surface_damp),
    DRY(BitmapDescriptorFactory.HUE_GREEN, SurfaceDry, R.string.surface_dry),
    UNKNOWN(BitmapDescriptorFactory.HUE_ORANGE, SurfaceUnknown, R.string.value_unknown),
}

fun Station.markerCategory(): StationMarkerCategory = when {
    hasWarnings -> StationMarkerCategory.WARNING
    roadSurface == RoadSurface.ICE -> StationMarkerCategory.ICE
    roadSurface == RoadSurface.SNOW -> StationMarkerCategory.SNOW
    roadSurface == RoadSurface.WET -> StationMarkerCategory.WET
    roadSurface == RoadSurface.DAMP -> StationMarkerCategory.DAMP
    roadSurface == RoadSurface.DRY -> StationMarkerCategory.DRY
    else -> StationMarkerCategory.UNKNOWN
}

/**
 * Builds one [BitmapDescriptor] per category, once.
 *
 * Creating descriptors inside the marker loop is the usual cause of map jank:
 * it allocates per marker per recomposition. Seven are enough for any number of
 * stations.
 *
 * [BitmapDescriptorFactory] throws if the Maps SDK has not initialised, so the
 * call is guarded; `RoadWeatherApplication` initialises it at startup, and on
 * the unlikely failure path a null icon simply means the Maps default pin.
 */
@Composable
fun rememberMarkerIcons(): Map<StationMarkerCategory, BitmapDescriptor?> = remember {
    StationMarkerCategory.entries.associateWith { category ->
        runCatching { BitmapDescriptorFactory.defaultMarker(category.hue) }.getOrNull()
    }
}
