package lt.roadweather.domain.model

import androidx.annotation.StringRes

/**
 * A single warning attached to a station.
 *
 * @param code stable machine code from the feed, e.g. `KDB_003`.
 * @param rawLabel the feed's own Lithuanian wording, kept as a fallback for codes
 *   this app does not yet know.
 * @param labelRes localised label when [code] is recognised, otherwise `null`.
 */
data class StationWarning(
    val code: String,
    val rawLabel: String,
    @StringRes val labelRes: Int?,
) {
    /** True when the app has a translation and need not fall back to [rawLabel]. */
    val isRecognised: Boolean get() = labelRes != null
}
