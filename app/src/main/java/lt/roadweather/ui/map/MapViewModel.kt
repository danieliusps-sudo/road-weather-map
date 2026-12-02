package lt.roadweather.ui.map

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.toPersistentList
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import lt.roadweather.core.DataResult
import lt.roadweather.domain.model.Station
import lt.roadweather.domain.repository.StationRepository
import lt.roadweather.ui.filter.FilterState
import javax.inject.Inject

/**
 * Drives the map screen.
 *
 * Filtering happens here, in a `combine` over the loaded stations and the
 * current criteria -- never inside composition. The map's content is a
 * subcomposition with its own applier, so recomputing a 200-element list there
 * costs considerably more than in ordinary UI.
 */
@HiltViewModel
class MapViewModel @Inject constructor(
    private val stationRepository: StationRepository,
) : ViewModel() {

    private val stations = MutableStateFlow<List<Station>>(emptyList())
    private val filters = MutableStateFlow(FilterState())
    private val selectedStationId = MutableStateFlow<String?>(null)
    private val loadState = MutableStateFlow(LoadState())

    val uiState: StateFlow<MapUiState> =
        combine(stations, filters, selectedStationId, loadState) { all, filter, selectedId, load ->
            MapUiState(
                isLoading = load.isLoading,
                isRefreshing = load.isRefreshing,
                errorRes = load.errorRes,
                stations = all.toPersistentList(),
                visibleStations = all.filter(filter::matches).toPersistentList(),
                availableRoadCodes = all.mapNotNull { it.roadCode }
                    .distinct()
                    .sorted()
                    .toPersistentList(),
                filters = filter,
                selectedStationId = selectedId,
            )
        }
            // Guards against re-emitting an identical state, which would
            // otherwise replace every marker on the map for no reason.
            .distinctUntilChanged()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(SUBSCRIPTION_TIMEOUT_MS),
                initialValue = MapUiState(isLoading = true),
            )

    init {
        load(forceRefresh = false)
    }

    fun refresh() = load(forceRefresh = true)

    private fun load(forceRefresh: Boolean) {
        loadState.update {
            if (forceRefresh) {
                it.copy(isRefreshing = true, errorRes = null)
            } else {
                it.copy(isLoading = true, errorRes = null)
            }
        }

        viewModelScope.launch {
            when (val result = stationRepository.getStations(forceRefresh)) {
                is DataResult.Success -> {
                    stations.value = result.data
                    loadState.value = LoadState()
                }

                is DataResult.Error -> {
                    // Previously loaded stations are kept on screen: a failed
                    // refresh should not blank out usable, if stale, data.
                    loadState.value = LoadState(errorRes = result.messageRes)
                }

                DataResult.Loading -> Unit
            }
        }
    }

    fun onFiltersChange(newFilters: FilterState) {
        filters.value = newFilters
    }

    fun clearFilters() {
        filters.value = FilterState()
    }

    fun onStationSelected(stationId: String?) {
        selectedStationId.value = stationId
    }

    fun dismissError() {
        loadState.update { it.copy(errorRes = null) }
    }

    /** Grouped so a single update cannot leave loading and error inconsistent. */
    private data class LoadState(
        val isLoading: Boolean = false,
        val isRefreshing: Boolean = false,
        val errorRes: Int? = null,
    )

    private companion object {
        const val SUBSCRIPTION_TIMEOUT_MS = 5_000L
    }
}
