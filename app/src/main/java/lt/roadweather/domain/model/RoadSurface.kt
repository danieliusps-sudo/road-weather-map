package lt.roadweather.domain.model

import androidx.annotation.StringRes
import lt.roadweather.R
import java.util.Locale

/**
 * Road surface state, normalised from the feed's Lithuanian free text.
 *
 * The raw API wording is matched here but never shown: each constant carries a
 * localisable label instead, so the same reading reads "Wet" or "Šlapia"
 * depending on the user's language rather than on the server's.
 */
enum class RoadSurface(@StringRes val labelRes: Int) {
    DRY(R.string.surface_dry),
    DAMP(R.string.surface_damp),
    WET(R.string.surface_wet),
    SNOW(R.string.surface_snow),
    ICE(R.string.surface_ice),
    UNKNOWN(R.string.value_unknown),
    ;

    companion object {

        /**
         * Maps raw feed text to a constant by keyword, not equality: the feed
         * mixes bare states ("Šlapia") with qualified ones, and an exact-match
         * table would silently degrade to UNKNOWN the first time wording changed.
         */
        fun fromApi(raw: String?): RoadSurface {
            val value = raw?.trim()?.lowercase(Locale.ROOT)
            if (value.isNullOrEmpty()) return UNKNOWN
            return when {
                value.contains("apledij") || value.contains("ledas") ||
                    value.contains("plik") || value.contains("šerk") -> ICE

                value.contains("snieg") || value.contains("apsnig") ||
                    value.contains("šlapdrib") -> SNOW

                value.contains("šlap") -> WET
                value.contains("drėgn") -> DAMP
                value.contains("saus") -> DRY
                else -> UNKNOWN
            }
        }
    }
}
