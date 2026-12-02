package lt.roadweather.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * One element of the `weather-conditions-service` array, mapped field for field.
 *
 * Every property is a nullable [String] with a default, which mirrors the feed
 * rather than tidying it up:
 *
 *  * the feed quotes **all** values, numbers included, so `String` is the honest
 *    wire type -- declaring `Double` here would make a single malformed reading
 *    fail the whole response;
 *  * sensors report independently, so any field can be `null`;
 *  * keys are omitted entirely on some records, which the defaults absorb.
 *
 * Conversion to numbers and enums happens in `StationMapper`, where it can be
 * tested. The feed also carries roughly twenty `konstrukcijos_temp_NNN` bridge
 * sensor fields and the LKS94 `ilguma`/`platuma` pair; both are unused here and
 * are discarded by `ignoreUnknownKeys`.
 */
@Serializable
data class StationConditionsDto(
    @SerialName("id") val id: String? = null,
    @SerialName("pavadinimas") val name: String? = null,
    @SerialName("irenginys") val road: String? = null,
    @SerialName("numeris") val number: String? = null,
    @SerialName("kilometras") val kilometer: String? = null,

    @SerialName("surinkimo_data") val observedAt: String? = null,
    @SerialName("surinkimo_data_unix") val observedAtUnix: String? = null,

    @SerialName("oro_temperatura") val airTemperature: String? = null,
    @SerialName("dangos_temperatura") val surfaceTemperature: String? = null,
    @SerialName("rasos_taskas") val dewPoint: String? = null,
    @SerialName("uzsalimo_taskas") val freezingPoint: String? = null,

    @SerialName("vejo_greitis_vidut") val windAverage: String? = null,
    @SerialName("vejo_greitis_maks") val windGust: String? = null,
    @SerialName("vejo_kryptis") val windDirection: String? = null,

    @SerialName("matomumas") val visibility: String? = null,
    @SerialName("sukibimo_koeficientas") val friction: String? = null,

    @SerialName("krituliu_tipas") val precipitationType: String? = null,
    @SerialName("krituliu_kiekis") val precipitationAmount: String? = null,
    @SerialName("kelio_danga") val roadSurface: String? = null,

    @SerialName("lat") val latitude: String? = null,
    @SerialName("lng") val longitude: String? = null,

    /**
     * Absent on many records, occasionally explicitly `null`. Both collapse to an
     * empty list: the default covers the absent key, and `coerceInputValues`
     * (set in the Json configuration) covers the explicit null, so no call site
     * has to distinguish "no warnings" from "no warnings field".
     */
    @SerialName("perspejimai") val warnings: List<WarningDto> = emptyList(),
)
