package lt.roadweather.data.mapper

import kotlinx.serialization.json.Json
import lt.roadweather.data.remote.dto.StationConditionsDto
import lt.roadweather.domain.model.PrecipitationType
import lt.roadweather.domain.model.RoadSurface
import lt.roadweather.domain.model.Station
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Covers every coercion the feed forces on us. These are the cases that would
 * otherwise surface as a blank row, a marker at (0, 0) or a crash.
 */
class StationMapperTest {

    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
    }
    private val mapper = StationMapper()

    private val stations: List<Station> by lazy {
        val raw = requireNotNull(
            javaClass.classLoader?.getResourceAsStream("weather-conditions-service.json")
        ).bufferedReader().use { it.readText() }
        mapper.mapAll(json.decodeFromString<List<StationConditionsDto>>(raw))
    }

    private fun station(id: String): Station =
        stations.firstOrNull { it.id == id }
            ?: error("station $id was dropped by the mapper")

    @Test
    fun `quoted numbers become numbers`() {
        val station = station("290")
        assertEquals(1.3, station.airTemperatureC!!, TOLERANCE)
        assertEquals(0.81, station.frictionCoefficient!!, TOLERANCE)
        assertEquals(245, station.windDirectionDeg)
        assertEquals(55.700797, station.latitude, TOLERANCE)
    }

    @Test
    fun `comma decimal separator is accepted`() {
        // Record 511 reports "6,2" rather than "6.2".
        assertEquals(6.2, station("511").airTemperatureC!!, TOLERANCE)
    }

    @Test
    fun `null sensor readings stay null rather than becoming zero`() {
        // Zero would be a plausible-looking lie: it reads as "freezing" for a
        // temperature and "no wind" for a wind speed.
        val station = station("323")
        assertNull(station.airTemperatureC)
        assertNull(station.windAverageMs)
        assertNull(station.visibilityM)
    }

    @Test
    fun `empty string surface becomes UNKNOWN and keeps no raw value`() {
        val station = station("323")
        assertEquals(RoadSurface.UNKNOWN, station.roadSurface)
        assertNull(station.roadSurfaceRaw)
    }

    @Test
    fun `lithuanian surface wording maps to enum constants`() {
        assertEquals(RoadSurface.WET, station("290").roadSurface)
        assertEquals(RoadSurface.SNOW, station("410").roadSurface)
        assertEquals(RoadSurface.DAMP, station("511").roadSurface)
        assertEquals(RoadSurface.ICE, station("700").roadSurface)
        assertEquals(RoadSurface.DRY, station("900").roadSurface)
    }

    @Test
    fun `unrecognised surface wording falls back to the raw text`() {
        val station = station("604")
        assertEquals(RoadSurface.UNKNOWN, station.roadSurface)
        // Retained so the UI can still show what the feed actually said.
        assertEquals("Visiškai nauja danga", station.roadSurfaceRaw)
    }

    @Test
    fun `composed precipitation phrases map to a coarse family`() {
        assertEquals(PrecipitationType.NONE, station("290").precipitation)
        assertEquals(PrecipitationType.SNOW, station("410").precipitation)
        assertEquals(PrecipitationType.RAIN, station("511").precipitation)
        assertEquals(PrecipitationType.FOG, station("604").precipitation)
        // The full phrase is preserved for the detail sheet.
        assertEquals("Trumpalaikis lietus, silpnas", station("511").precipitationRaw)
    }

    @Test
    fun `missing precipitation is UNKNOWN not NONE`() {
        // "No reading" and "nothing falling" are different facts.
        assertEquals(PrecipitationType.UNKNOWN, station("323").precipitation)
    }

    @Test
    fun `known warning code gets a localised label`() {
        val warning = station("290").warnings.single()
        assertEquals("KDB_003", warning.code)
        assertTrue(warning.isRecognised)
    }

    @Test
    fun `unknown warning code falls back to the feed wording`() {
        val warnings = station("410").warnings
        val unknown = warnings.first { it.code == "KDB_017" }
        assertFalse(unknown.isRecognised)
        assertEquals("Apsnigta kelio danga", unknown.rawLabel)
    }

    @Test
    fun `warning without a code is kept using its name`() {
        val warnings = station("410").warnings
        assertEquals(2, warnings.size)
        assertNotNull(warnings.firstOrNull { it.rawLabel == "Snygis" })
    }

    @Test
    fun `absent and null warning lists both yield no warnings`() {
        assertTrue(station("604").warnings.isEmpty())
        assertTrue(station("511").warnings.isEmpty())
        assertFalse(station("604").hasWarnings)
    }

    @Test
    fun `records without usable coordinates are dropped`() {
        // 801 has null lat/lng; 802 sits on "null island" at (0, 0).
        assertNull(stations.firstOrNull { it.id == "801" })
        assertNull(stations.firstOrNull { it.id == "802" })
    }

    @Test
    fun `record without an id is dropped`() {
        assertNull(stations.firstOrNull { it.id.isEmpty() })
    }

    @Test
    fun `one bad record does not discard the rest`() {
        // Three records are unusable; everything else must still arrive.
        assertEquals(7, stations.size)
    }

    @Test
    fun `blank station name stays null for the UI to localise`() {
        // The fallback label is composed from string resources in the UI layer
        // (stationNameText), so the mapper must not invent one here.
        assertNull(station("900").name)
        assertEquals("A11", station("900").roadCode)
        assertEquals(12.0, station("900").kilometer!!, TOLERANCE)
    }

    @Test
    fun `unix timestamp becomes epoch milliseconds`() {
        assertEquals(1_796_197_840_000L, station("290").observedAtEpochMillis)
    }

    private companion object {
        const val TOLERANCE = 0.000001
    }
}
