package lt.roadweather.data.remote

import lt.roadweather.data.remote.dto.StationConditionsDto
import retrofit2.http.GET

/**
 * Eismo Info open road data, published by Via Lietuva.
 *
 * The endpoint is public and unauthenticated. The app's Firebase sign-in gates
 * *access to this screen*, and no Firebase token is attached to these requests:
 * sending a user's identity token to an unrelated third-party host would leak
 * it for no benefit.
 */
interface EismoInfoApi {

    /** Latest reading from every road weather station. Returns a JSON array. */
    @GET(ApiLiterals.ROAD_WEATHER_PATH)
    suspend fun getRoadWeatherStations(): List<StationConditionsDto>
}
