package lt.roadweather.data.remote

import kotlinx.serialization.json.Json
import lt.roadweather.data.remote.dto.StationConditionsDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Guards the wire contract.
 *
 * The fixture reproduces the awkward parts of real `weather-conditions-service`
 * responses: quoted numbers, `null` sensors, an empty-string enum, a missing
 * `perspejimai` key, an explicit `"perspejimai": null`, unused
 * `konstrukcijos_temp_NNN` fields and an unknown field the publisher might add
 * later. If any of those starts throwing, this test fails rather than the app.
 *
 * Replace the fixture with a fresh capture to re-check against today's feed:
 *   curl -s https://eismoinfo.lt/weather-conditions-service \
 *     -o app/src/test/resources/weather-conditions-service.json
 */
class JsonContractTest {

    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        isLenient = false
    }

    private fun fixture(): String =
        requireNotNull(
            javaClass.classLoader?.getResourceAsStream(FIXTURE_NAME)
        ) { "Missing test fixture $FIXTURE_NAME" }
            .bufferedReader()
            .use { it.readText() }

    private fun decode(): List<StationConditionsDto> =
        json.decodeFromString(fixture())

    @Test
    fun `whole payload decodes without throwing`() {
        val stations = decode()
        assertTrue("fixture should contain records", stations.isNotEmpty())
    }

    @Test
    fun `unknown fields are ignored`() {
        // The last record carries an invented extra key; strict parsing would
        // throw here, which is the failure mode this configuration prevents.
        val stations = decode()
        assertNotNull(stations.firstOrNull { it.id == "900" })
    }

    @Test
    fun `absent warnings key decodes to an empty list`() {
        val station = decode().first { it.id == "604" }
        assertEquals(emptyList<Any>(), station.warnings)
    }

    @Test
    fun `explicitly null warnings decodes to an empty list`() {
        // Needs coerceInputValues: the property is non-nullable with a default,
        // and an explicit null would otherwise be a parse error.
        val station = decode().first { it.id == "511" }
        assertEquals(emptyList<Any>(), station.warnings)
    }

    @Test
    fun `null sensor values survive as nulls`() {
        val station = decode().first { it.id == "323" }
        assertNull(station.airTemperature)
        assertNull(station.visibility)
        assertEquals("", station.roadSurface)
    }

    @Test
    fun `numbers stay strings on the wire`() {
        val station = decode().first { it.id == "290" }
        assertEquals("1.3", station.airTemperature)
        assertEquals("55.700797", station.latitude)
    }

    private companion object {
        const val FIXTURE_NAME = "weather-conditions-service.json"
    }
}
