package lt.roadweather.data.mapper

import lt.roadweather.core.blankToNull
import lt.roadweather.core.isPlausibleCoordinate
import lt.roadweather.core.toApiDouble
import lt.roadweather.core.toApiInt
import lt.roadweather.core.unixSecondsToEpochMillis
import lt.roadweather.data.remote.dto.StationConditionsDto
import lt.roadweather.data.remote.dto.WarningDto
import lt.roadweather.domain.model.PrecipitationType
import lt.roadweather.domain.model.RoadSurface
import lt.roadweather.domain.model.Station
import lt.roadweather.domain.model.StationWarning
import lt.roadweather.domain.model.WarningCatalog
import javax.inject.Inject

/**
 * Turns wire DTOs into domain [Station]s.
 *
 * All of the feed's awkwardness is concentrated here on purpose -- quoted
 * numbers, empty strings standing for null, Lithuanian free text where an enum
 * belongs, and records with no usable position. Keeping it in one injectable
 * class means every one of those cases has a unit test rather than being
 * scattered across the UI as defensive null checks.
 */
class StationMapper @Inject constructor() {

    /**
     * Maps a whole response, dropping records that cannot be placed on a map.
     *
     * A station without an id or without plausible coordinates has nothing to
     * contribute to a map screen, and silently skipping it is better than
     * failing the entire request over one bad row.
     */
    fun mapAll(dtos: List<StationConditionsDto>): List<Station> = dtos.mapNotNull(::map)

    /** Returns `null` when the record cannot be represented as a map marker. */
    fun map(dto: StationConditionsDto): Station? {
        val id = dto.id.blankToNull() ?: return null
        val latitude = dto.latitude.toApiDouble() ?: return null
        val longitude = dto.longitude.toApiDouble() ?: return null
        if (!isPlausibleCoordinate(latitude, longitude)) return null

        val roadCode = dto.road.blankToNull()
        val kilometer = dto.kilometer.toApiDouble()

        return Station(
            id = id,
            name = stationName(dto, roadCode, kilometer, id),
            latitude = latitude,
            longitude = longitude,
            roadCode = roadCode,
            kilometer = kilometer,
            observedAtEpochMillis = dto.observedAtUnix.unixSecondsToEpochMillis(),
            observedAtRaw = dto.observedAt.blankToNull(),
            airTemperatureC = dto.airTemperature.toApiDouble(),
            surfaceTemperatureC = dto.surfaceTemperature.toApiDouble(),
            dewPointC = dto.dewPoint.toApiDouble(),
            freezingPointC = dto.freezingPoint.toApiDouble(),
            windAverageMs = dto.windAverage.toApiDouble(),
            windGustMs = dto.windGust.toApiDouble(),
            windDirectionDeg = dto.windDirection.toApiInt(),
            visibilityM = dto.visibility.toApiDouble(),
            frictionCoefficient = dto.friction.toApiDouble(),
            precipitationMm = dto.precipitationAmount.toApiDouble(),
            precipitation = PrecipitationType.fromApi(dto.precipitationType),
            precipitationRaw = dto.precipitationType.blankToNull(),
            roadSurface = RoadSurface.fromApi(dto.roadSurface),
            roadSurfaceRaw = dto.roadSurface.blankToNull(),
            warnings = dto.warnings.mapNotNull(::mapWarning),
        )
    }

    /**
     * Station labels are shown on markers, so an empty one would render a blank
     * row. Falls back through road position to the bare id, which always exists.
     */
    private fun stationName(
        dto: StationConditionsDto,
        roadCode: String?,
        kilometer: Double?,
        id: String,
    ): String {
        dto.name.blankToNull()?.let { return it }
        if (roadCode != null && kilometer != null) return "$roadCode ${formatKm(kilometer)}"
        roadCode?.let { return it }
        return id
    }

    private fun formatKm(kilometer: Double): String =
        if (kilometer % 1.0 == 0.0) "${kilometer.toInt()} km" else "$kilometer km"

    /**
     * A warning with neither a code nor a label carries no information and is
     * dropped. When the code is unknown to [WarningCatalog] the feed's own
     * wording is kept, so the row stays correct even if untranslated.
     */
    private fun mapWarning(dto: WarningDto): StationWarning? {
        val code = dto.code.blankToNull()
        val rawLabel = dto.name.blankToNull()
        if (code == null && rawLabel == null) return null

        val resolvedCode = code ?: UNKNOWN_WARNING_CODE
        return StationWarning(
            code = resolvedCode,
            rawLabel = rawLabel ?: resolvedCode,
            labelRes = code?.let(WarningCatalog::labelResFor),
        )
    }

    private companion object {
        const val UNKNOWN_WARNING_CODE = "UNKNOWN"
    }
}
