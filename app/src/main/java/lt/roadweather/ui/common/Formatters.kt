package lt.roadweather.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import lt.roadweather.R
import lt.roadweather.domain.model.PrecipitationType
import lt.roadweather.domain.model.RoadSurface
import lt.roadweather.domain.model.Station
import lt.roadweather.domain.model.StationWarning
import java.text.DateFormat
import java.util.Date
import java.util.Locale

/**
 * Value formatting for display.
 *
 * Units live in `strings.xml` as positional templates, so a translation can put
 * the unit where that language expects it rather than always trailing the
 * number. Numbers themselves are formatted with the *default* locale, which
 * follows the per-app language the user chose -- that is what decides whether a
 * decimal separator is "." or ",".
 *
 * All of these are composables so they re-resolve after a language change.
 */

fun formatDecimal(value: Double, decimals: Int = 1): String =
    String.format(Locale.getDefault(), "%.${decimals}f", value)

@Composable
fun temperatureText(value: Double?): String? =
    value?.let { stringResource(R.string.unit_celsius, formatDecimal(it)) }

@Composable
fun windSpeedText(value: Double?): String? =
    value?.let { stringResource(R.string.unit_metres_per_second, formatDecimal(it)) }

@Composable
fun bearingText(value: Int?): String? =
    value?.let { stringResource(R.string.unit_degrees, it.toString()) }

@Composable
fun precipitationAmountText(value: Double?): String? =
    value?.let { stringResource(R.string.unit_millimetres, formatDecimal(it)) }

/** Switches to kilometres past 1000 m, where metres stop being readable. */
@Composable
fun visibilityText(metres: Double?): String? = when {
    metres == null -> null
    metres >= 1_000 -> stringResource(R.string.unit_kilometres, formatDecimal(metres / 1_000, 1))
    else -> stringResource(R.string.unit_metres, formatDecimal(metres, 0))
}

@Composable
fun frictionText(value: Double?): String? = value?.let { formatDecimal(it, 2) }

@Composable
fun roadPositionText(station: Station): String? {
    val road = station.roadCode ?: return null
    val kilometer = station.kilometer ?: return road
    return stringResource(R.string.format_road_position, road, formatDecimal(kilometer, 3))
}

/**
 * Heading for a station, used on the marker and in the detail sheet.
 *
 * Composed here rather than in the mapper: when the feed supplies no label the
 * fallback has to be built from `format_road_position`, so that the road/km
 * wording and its order follow the interface language instead of a Kotlin
 * literal. The bare id is the last resort and always exists.
 */
@Composable
fun stationNameText(station: Station): String =
    station.name ?: roadPositionText(station) ?: station.id

/**
 * Prefers the epoch timestamp, which can be rendered in the user's language and
 * time zone; falls back to the feed's own pre-formatted string when absent.
 */
@Composable
fun observedAtText(station: Station): String? {
    val millis = station.observedAtEpochMillis ?: return station.observedAtRaw
    val formatter = DateFormat.getDateTimeInstance(
        DateFormat.SHORT,
        DateFormat.SHORT,
        Locale.getDefault(),
    )
    return formatter.format(Date(millis))
}

/**
 * Surface condition label.
 *
 * When this app has no mapping for the reported value, the feed's own wording is
 * shown rather than a bare "Unknown": the raw text is Lithuanian, which is
 * exactly right for `lt` users and still informative for everyone else.
 */
@Composable
fun roadSurfaceText(station: Station): String =
    if (station.roadSurface == RoadSurface.UNKNOWN && station.roadSurfaceRaw != null) {
        station.roadSurfaceRaw
    } else {
        stringResource(station.roadSurface.labelRes)
    }

/**
 * Precipitation label. The coarse family is translated; the feed's full phrase
 * ("light short-term rain") is appended when it adds detail.
 */
@Composable
fun precipitationText(station: Station): String {
    val family = if (station.precipitation == PrecipitationType.UNKNOWN &&
        station.precipitationRaw != null
    ) {
        station.precipitationRaw
    } else {
        stringResource(station.precipitation.labelRes)
    }

    val raw = station.precipitationRaw
    val addsDetail = raw != null &&
        !raw.equals(family, ignoreCase = true) &&
        station.precipitation != PrecipitationType.NONE &&
        station.precipitation != PrecipitationType.UNKNOWN

    return if (addsDetail) {
        stringResource(R.string.format_value_with_detail, family, raw!!)
    } else {
        family
    }
}

@Composable
fun warningText(warning: StationWarning): String =
    warning.labelRes?.let { stringResource(it) } ?: warning.rawLabel

@Composable
fun coordinatesText(station: Station): String = stringResource(
    R.string.format_coordinates,
    formatDecimal(station.latitude, 5),
    formatDecimal(station.longitude, 5),
)
