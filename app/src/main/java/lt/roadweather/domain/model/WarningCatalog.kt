package lt.roadweather.domain.model

import androidx.annotation.StringRes
import lt.roadweather.R

/**
 * Translations for warning codes published by the feed.
 *
 * This map is intentionally short. Only codes actually observed in live
 * responses are listed, because inventing labels for unseen codes would produce
 * confidently wrong translations. Anything unlisted falls back to the feed's own
 * wording, which is always present in the payload, so an unknown code degrades
 * to untranslated-but-correct rather than to a blank row.
 *
 * To extend: observe the code in a response, confirm its meaning, add it here
 * plus a `warning_<code>` string in every `strings.xml`.
 */
object WarningCatalog {

    private val labels: Map<String, Int> = mapOf(
        "KDB_003" to R.string.warning_kdb_003,
    )

    @StringRes
    fun labelResFor(code: String): Int? = labels[code.trim().uppercase()]
}
