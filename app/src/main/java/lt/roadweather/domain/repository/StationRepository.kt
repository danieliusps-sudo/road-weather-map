package lt.roadweather.domain.repository

import lt.roadweather.core.DataResult
import lt.roadweather.domain.model.Station

interface StationRepository {

    /**
     * Fetches the current station readings.
     *
     * @param forceRefresh bypasses the cache's minimum refresh interval. Used by
     *   explicit pull-to-refresh, not by ordinary screen entry.
     */
    suspend fun getStations(forceRefresh: Boolean = false): DataResult<List<Station>>
}
