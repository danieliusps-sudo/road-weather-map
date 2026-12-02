package lt.roadweather.ui.map

import lt.roadweather.domain.model.PrecipitationType
import lt.roadweather.domain.model.RoadSurface
import lt.roadweather.domain.model.Station
import lt.roadweather.domain.model.StationWarning
import lt.roadweather.ui.filter.FilterState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Filtering is a pure predicate on purpose, so it can be tested without a
 * ViewModel, a dispatcher or an Android runtime.
 */
class FilterLogicTest {

    private val dryWarmA1 = station(
        id = "1",
        roadCode = "A01",
        surface = RoadSurface.DRY,
        airTemperatureC = 12.0,
    )

    private val icyColdA2 = station(
        id = "2",
        roadCode = "A02",
        surface = RoadSurface.ICE,
        airTemperatureC = -8.0,
        warnings = listOf(
            StationWarning(code = "KDB_009", rawLabel = "Plikledis", labelRes = null)
        ),
    )

    private val wetNoTemperature = station(
        id = "3",
        roadCode = "A01",
        surface = RoadSurface.WET,
        airTemperatureC = null,
    )

    private val all = listOf(dryWarmA1, icyColdA2, wetNoTemperature)

    @Test
    fun `default filter matches everything`() {
        val filter = FilterState()
        assertFalse(filter.isActive)
        assertEquals(all, all.filter(filter::matches))
    }

    @Test
    fun `empty selection sets mean no restriction`() {
        // The alternative encoding -- empty means "match nothing" -- would make
        // the default state unrepresentable without an extra flag.
        val filter = FilterState(roadCodes = emptySet(), surfaces = emptySet())
        assertEquals(3, all.count(filter::matches))
    }

    @Test
    fun `road filter keeps only the selected roads`() {
        val filter = FilterState(roadCodes = setOf("A01"))
        assertEquals(listOf(dryWarmA1, wetNoTemperature), all.filter(filter::matches))
    }

    @Test
    fun `surface filter accepts several selections at once`() {
        val filter = FilterState(surfaces = setOf(RoadSurface.ICE, RoadSurface.WET))
        assertEquals(listOf(icyColdA2, wetNoTemperature), all.filter(filter::matches))
    }

    @Test
    fun `warnings only filter keeps stations with warnings`() {
        val filter = FilterState(warningsOnly = true)
        assertEquals(listOf(icyColdA2), all.filter(filter::matches))
    }

    @Test
    fun `temperature range excludes readings outside it`() {
        val filter = FilterState(minTemperatureC = -20f, maxTemperatureC = 0f)
        assertTrue(filter.isTemperatureRestricted)
        assertEquals(listOf(icyColdA2), all.filter(filter::matches))
    }

    @Test
    fun `temperature range bounds are inclusive`() {
        val filter = FilterState(minTemperatureC = 12f, maxTemperatureC = 12f)
        assertTrue(filter.matches(dryWarmA1))
    }

    @Test
    fun `stations without a temperature reading are hidden while a range is set`() {
        // They cannot be shown to satisfy the filter, so including them would
        // put unverifiable markers on the map.
        val filter = FilterState(minTemperatureC = -40f, maxTemperatureC = 0f)
        assertFalse(filter.matches(wetNoTemperature))
    }

    @Test
    fun `stations without a temperature reading are shown when no range is set`() {
        assertTrue(FilterState().matches(wetNoTemperature))
    }

    @Test
    fun `criteria combine as a conjunction`() {
        val filter = FilterState(
            roadCodes = setOf("A01"),
            surfaces = setOf(RoadSurface.ICE),
        )
        assertEquals(emptyList<Station>(), all.filter(filter::matches))
    }

    @Test
    fun `active criteria are counted for the badge`() {
        val filter = FilterState(
            roadCodes = setOf("A01"),
            surfaces = setOf(RoadSurface.WET),
            warningsOnly = true,
            minTemperatureC = -10f,
        )
        assertEquals(4, filter.activeCriteriaCount)
    }

    private fun station(
        id: String,
        roadCode: String?,
        surface: RoadSurface,
        airTemperatureC: Double?,
        warnings: List<StationWarning> = emptyList(),
    ) = Station(
        id = id,
        name = "Station $id",
        latitude = 55.0,
        longitude = 24.0,
        roadCode = roadCode,
        kilometer = null,
        observedAtEpochMillis = null,
        observedAtRaw = null,
        airTemperatureC = airTemperatureC,
        surfaceTemperatureC = null,
        dewPointC = null,
        freezingPointC = null,
        windAverageMs = null,
        windGustMs = null,
        windDirectionDeg = null,
        visibilityM = null,
        frictionCoefficient = null,
        precipitationMm = null,
        precipitation = PrecipitationType.UNKNOWN,
        precipitationRaw = null,
        roadSurface = surface,
        roadSurfaceRaw = null,
        warnings = warnings,
    )
}
