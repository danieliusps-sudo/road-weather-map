package lt.roadweather.data.repository

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import lt.roadweather.R
import lt.roadweather.core.DataResult
import lt.roadweather.data.mapper.StationMapper
import lt.roadweather.data.remote.EismoInfoApi
import lt.roadweather.di.IoDispatcher
import lt.roadweather.domain.model.Station
import lt.roadweather.domain.repository.AuthRepository
import lt.roadweather.domain.repository.StationRepository
import retrofit2.HttpException
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Fetches station readings, with an in-memory cache and a refresh floor.
 *
 * The response is around 160 KB and the stations themselves update only every
 * few minutes, so refetching on every screen entry would waste the user's data
 * and hammer a free public service for identical bytes. Within
 * [MIN_REFRESH_INTERVAL_MS] the cached list is returned instead; explicit
 * pull-to-refresh passes `forceRefresh = true` and bypasses it.
 */
@Singleton
class StationRepositoryImpl @Inject constructor(
    private val api: EismoInfoApi,
    private val mapper: StationMapper,
    private val authRepository: AuthRepository,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : StationRepository {

    private val mutex = Mutex()
    private var cached: List<Station> = emptyList()
    private var lastFetchNanos: Long = 0L

    override suspend fun getStations(forceRefresh: Boolean): DataResult<List<Station>> {
        // The assignment's requirement that only authenticated users may query
        // the API is enforced here, at the single point where the request is
        // actually made, rather than only by hiding the screen.
        if (authRepository.currentUserId == null) {
            return DataResult.Error(R.string.error_sign_in_required)
        }

        return mutex.withLock {
            if (!forceRefresh && isCacheFresh()) {
                return@withLock DataResult.Success(cached)
            }
            fetch()
        }
    }

    private fun isCacheFresh(): Boolean {
        if (cached.isEmpty()) return false
        val age = System.nanoTime() - lastFetchNanos
        return age in 0 until MIN_REFRESH_INTERVAL_NANOS
    }

    /**
     * Note the deliberately narrow `catch` clauses. Catching [Exception] here
     * would also swallow `CancellationException`, which would break coroutine
     * cancellation when the user leaves the screen mid-request.
     */
    private suspend fun fetch(): DataResult<List<Station>> =
        try {
            val stations = withContext(ioDispatcher) {
                mapper.mapAll(api.getRoadWeatherStations())
            }
            cached = stations
            lastFetchNanos = System.nanoTime()
            if (stations.isEmpty()) {
                DataResult.Error(R.string.error_no_stations)
            } else {
                DataResult.Success(stations)
            }
        } catch (e: IOException) {
            DataResult.Error(R.string.error_network, e)
        } catch (e: HttpException) {
            DataResult.Error(R.string.error_server, e)
        } catch (e: SerializationException) {
            // The feed changed shape. Worth a distinct message: retrying will
            // not help, unlike a network error.
            DataResult.Error(R.string.error_unexpected_data, e)
        }

    private companion object {
        const val MIN_REFRESH_INTERVAL_MS = 60_000L
        const val MIN_REFRESH_INTERVAL_NANOS = MIN_REFRESH_INTERVAL_MS * 1_000_000L
    }
}
