package lt.roadweather.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class WarningDto(
    @SerialName("pavadinimas") val name: String? = null,
    @SerialName("kodas") val code: String? = null,
)
