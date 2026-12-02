package lt.roadweather.domain.model

import androidx.compose.runtime.Immutable

/**
 * A road weather station and its latest reading, after normalisation.
 *
 * Every measurement is nullable because the feed's sensors report
 * independently -- a station may know the air temperature but not the road
 * surface temperature. Raw API wording is carried alongside the normalised
 * enums so the detail view can show the original phrase when this app has no
 * translation for it.
 *
 * Marked [Immutable] so Compose can skip recomposition when an unchanged
 * station is re-emitted by the filter pipeline.
 */
@Immutable
data class Station(
    val id: String,
    /**
     * The feed's own label, or `null` when it reports none. A display name is
     * composed in the UI layer (`stationNameText`) rather than here, so that
     * the fallback can be built from string resources instead of literals.
     */
    val name: String?,
    val latitude: Double,
    val longitude: Double,
    val roadCode: String?,
    val kilometer: Double?,
    val observedAtEpochMillis: Long?,
    val observedAtRaw: String?,
    val airTemperatureC: Double?,
    val surfaceTemperatureC: Double?,
    val dewPointC: Double?,
    val freezingPointC: Double?,
    val windAverageMs: Double?,
    val windGustMs: Double?,
    val windDirectionDeg: Int?,
    val visibilityM: Double?,
    val frictionCoefficient: Double?,
    val precipitationMm: Double?,
    val precipitation: PrecipitationType,
    val precipitationRaw: String?,
    val roadSurface: RoadSurface,
    val roadSurfaceRaw: String?,
    val warnings: List<StationWarning>,
) {
    val hasWarnings: Boolean get() = warnings.isNotEmpty()
}
