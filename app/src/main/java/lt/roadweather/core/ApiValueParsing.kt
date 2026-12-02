package lt.roadweather.core

/**
 * Coercion helpers for the Eismo Info feed, where **every** JSON value arrives as
 * a quoted string or null -- including numbers -- and "missing" is expressed
 * inconsistently as `null`, an absent key, or an empty string.
 *
 * Keeping these in one place (rather than scattering `?.toDoubleOrNull()` calls)
 * means the odd cases are unit-testable in isolation.
 */

/** Treats empty and whitespace-only strings as absent values. */
fun String?.blankToNull(): String? = this?.trim()?.takeIf { it.isNotEmpty() }

/**
 * Parses a numeric field. Tolerates a comma decimal separator, which Lithuanian
 * locale formatting can produce, and rejects non-finite results so a stray
 * "NaN" or "Infinity" cannot reach the map as a marker position.
 */
fun String?.toApiDouble(): Double? =
    blankToNull()
        ?.replace(',', '.')
        ?.toDoubleOrNull()
        ?.takeIf { it.isFinite() }

fun String?.toApiInt(): Int? = toApiDouble()?.toInt()

/** Converts the feed's Unix *seconds* timestamp to epoch milliseconds. */
fun String?.unixSecondsToEpochMillis(): Long? =
    blankToNull()?.toLongOrNull()?.takeIf { it > 0L }?.times(1_000L)

/**
 * True when a latitude/longitude pair is usable as a map position. Guards
 * against the (0, 0) "null island" that missing coordinates often decode to.
 */
fun isPlausibleCoordinate(latitude: Double, longitude: Double): Boolean =
    latitude in -90.0..90.0 &&
        longitude in -180.0..180.0 &&
        !(latitude == 0.0 && longitude == 0.0)
