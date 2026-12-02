package lt.roadweather.data.remote

/**
 * Wire-level constants.
 *
 * These are protocol values, not user-facing text, so they stay in source
 * instead of `strings.xml`. Putting them in resources would let the device
 * locale decide which endpoint is called -- a localisable "constant" is a bug.
 */
object ApiLiterals {

    /** Must keep the trailing slash: Retrofit resolves relative paths against it. */
    const val BASE_URL = "https://eismoinfo.lt/"

    const val ROAD_WEATHER_PATH = "weather-conditions-service"

    /** Identifies this client politely to a public service. Carries no user data. */
    const val USER_AGENT = "RoadWeatherMap/1.0 (Android; student project)"
}
