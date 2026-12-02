package lt.roadweather.core

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Reads and writes the app's language.
 *
 * Uses the AndroidX per-app locale API, which is a platform feature on API 33+
 * and a library backport below it. The backport needs the
 * `AppLocalesMetadataHolderService` entry in the manifest and an
 * `AppCompatActivity`; both are in place.
 *
 * Nothing here caches a resolved string. Changing the language recreates the
 * activity, and composables re-read their resources on the way back up.
 */
@Singleton
class AppLocaleManager @Inject constructor() {

    /** Selected language tag, or `null` when following the system language. */
    fun currentLanguageTag(): String? =
        AppCompatDelegate.getApplicationLocales()
            .takeIf { !it.isEmpty }
            ?.get(0)
            ?.language

    /** Passing `null` hands the choice back to the system. */
    fun setLanguage(languageTag: String?) {
        val locales = if (languageTag.isNullOrBlank()) {
            LocaleListCompat.getEmptyLocaleList()
        } else {
            LocaleListCompat.forLanguageTags(languageTag)
        }
        AppCompatDelegate.setApplicationLocales(locales)
    }

    companion object {
        /** Tags shipped by the app; must stay in step with `res/xml/locales_config.xml`. */
        val SUPPORTED_LANGUAGE_TAGS = listOf("en", "lt")
    }
}
