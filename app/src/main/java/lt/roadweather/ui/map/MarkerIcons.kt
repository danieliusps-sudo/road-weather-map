package lt.roadweather.ui.map

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import com.google.android.gms.maps.model.BitmapDescriptor
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import lt.roadweather.R
import lt.roadweather.domain.model.RoadSurface
import lt.roadweather.domain.model.Station

/**
 * Visual grouping for markers, ordered by how much a driver should care.
 *
 * A station carrying an active warning is shown as a warning regardless of its
 * surface state, because that is the thing worth noticing on a glance at the map.
 */
enum class StationMarkerCategory(
    val hue: Float,
    @StringRes val labelRes: Int,
) {
    WARNING(BitmapDescriptorFactory.HUE_RED, R.string.legend_warning),
    ICE(BitmapDescriptorFactory.HUE_VIOLET, R.string.surface_ice),
    SNOW(BitmapDescriptorFactory.HUE_AZURE, R.string.surface_snow),
    WET(BitmapDescriptorFactory.HUE_BLUE, R.string.surface_wet),
    DAMP(BitmapDescriptorFactory.HUE_CYAN, R.string.surface_damp),
    DRY(BitmapDescriptorFactory.HUE_GREEN, R.string.surface_dry),
    UNKNOWN(BitmapDescriptorFactory.HUE_ORANGE, R.string.value_unknown),
    ;

    /**
     * Swatch shown in the legend, derived from [hue] rather than picked from a
     * second palette: a hand-written colour drifts from the hue the Maps SDK
     * actually paints the pin, and a legend that disagrees with the map is
     * worse than none -- it previously showed ICE in WARNING's red.
     */
    val legendColor: Color
        get() = Color.hsv(hue, LEGEND_SATURATION, LEGEND_VALUE)
}

/** Matches the saturation and depth of the Maps SDK's default pin artwork. */
private const val LEGEND_SATURATION = 0.85f
private const val LEGEND_VALUE = 0.8f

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
 * Stable wrapper around the icon lookup.
 *
 * A bare [Map] is an unstable type to the Compose compiler, which then compares
 * the parameter by identity and can never skip the composable that receives it
 * -- so the whole marker loop re-ran on every recomposition of the map screen.
 * Marking a dedicated holder [Immutable] restores skipping.
 */
@Immutable
class MarkerIcons(private val byCategory: Map<StationMarkerCategory, BitmapDescriptor?>) {
    operator fun get(category: StationMarkerCategory): BitmapDescriptor? = byCategory[category]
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
fun rememberMarkerIcons(): MarkerIcons = remember {
    MarkerIcons(
        StationMarkerCategory.entries.associateWith { category ->
            runCatching { BitmapDescriptorFactory.defaultMarker(category.hue) }.getOrNull()
        }
    )
}
