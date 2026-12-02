package lt.roadweather.ui.filter

import androidx.compose.runtime.Immutable
import lt.roadweather.domain.model.RoadSurface
import lt.roadweather.domain.model.Station

/**
 * Map filter criteria.
 *
 * An empty selection set means "no restriction" rather than "match nothing",
 * which keeps the default state (show everything) representable without a
 * separate flag per criterion.
 *
 * [Immutable] matters here: this value is compared on every emission of the
 * filter pipeline, and Compose can skip recomposition only if it can trust the
 * comparison.
 */
@Immutable
data class FilterState(
    val roadCodes: Set<String> = emptySet(),
    val surfaces: Set<RoadSurface> = emptySet(),
    val minTemperatureC: Float = TEMPERATURE_MIN,
    val maxTemperatureC: Float = TEMPERATURE_MAX,
    val warningsOnly: Boolean = false,
) {

    val isTemperatureRestricted: Boolean
        get() = minTemperatureC > TEMPERATURE_MIN || maxTemperatureC < TEMPERATURE_MAX

    /** Number of active criteria, shown as a badge on the filter button. */
    val activeCriteriaCount: Int
        get() = listOf(
            roadCodes.isNotEmpty(),
            surfaces.isNotEmpty(),
            isTemperatureRestricted,
            warningsOnly,
        ).count { it }

    val isActive: Boolean get() = activeCriteriaCount > 0

    /**
     * Pure predicate, kept out of the ViewModel so filter behaviour is unit
     * testable without constructing Android or coroutine machinery.
     *
     * Note the temperature rule: when a range is set, stations whose air
     * temperature sensor reported nothing are excluded. Including them would
     * put stations on the map that cannot be known to satisfy the filter.
     */
    fun matches(station: Station): Boolean {
        if (roadCodes.isNotEmpty() && station.roadCode !in roadCodes) return false
        if (surfaces.isNotEmpty() && station.roadSurface !in surfaces) return false
        if (warningsOnly && !station.hasWarnings) return false

        if (isTemperatureRestricted) {
            val temperature = station.airTemperatureC ?: return false
            if (temperature < minTemperatureC || temperature > maxTemperatureC) return false
        }

        return true
    }

    companion object {
        /**
         * Slider bounds. Wide enough to cover any Lithuanian road temperature
         * with margin, so the extremes read as "no limit".
         */
        const val TEMPERATURE_MIN = -40f
        const val TEMPERATURE_MAX = 40f
    }
}
