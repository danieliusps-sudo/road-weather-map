package lt.roadweather.domain.model

import androidx.annotation.StringRes
import lt.roadweather.R
import java.util.Locale

/**
 * Precipitation, deliberately coarse.
 *
 * The feed reports composed intensity phrases ("Trumpalaikis lietus, silpnas",
 * "Snygis, silpnas"), so enumerating observed values exactly would break as soon
 * as a new combination appeared. Only the family is modelled; the full original
 * phrase travels alongside on [Station.precipitationRaw] and is shown in the
 * station detail sheet.
 */
enum class PrecipitationType(@StringRes val labelRes: Int) {
    NONE(R.string.precipitation_none),
    MIST(R.string.precipitation_mist),
    FOG(R.string.precipitation_fog),
    RAIN(R.string.precipitation_rain),
    SNOW(R.string.precipitation_snow),
    SLEET(R.string.precipitation_sleet),
    HAIL(R.string.precipitation_hail),
    OTHER(R.string.precipitation_other),
    UNKNOWN(R.string.value_unknown),
    ;

    companion object {

        fun fromApi(raw: String?): PrecipitationType {
            val value = raw?.trim()?.lowercase(Locale.ROOT)
            if (value.isNullOrEmpty()) return UNKNOWN
            return when {
                // Checked before the precipitation families: this phrase is the
                // feed's explicit "nothing falling" value.
                value.contains("nėra") -> NONE

                value.contains("kruš") -> HAIL
                value.contains("šlapdrib") -> SLEET
                value.contains("snyg") || value.contains("snieg") -> SNOW
                value.contains("liet") || value.contains("laša") -> RAIN
                value.contains("rūk") -> FOG
                value.contains("migl") -> MIST
                else -> OTHER
            }
        }
    }
}
