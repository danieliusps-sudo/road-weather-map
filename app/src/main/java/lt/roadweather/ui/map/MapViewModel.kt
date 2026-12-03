package lt.roadweather.ui.map

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.PersistentList
import kotlinx.collections.immutable.toPersistentList
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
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
 * Filtering happens here, never inside composition. The map's content is a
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

    /**
     * Depends only on the data and the criteria -- deliberately not on the
     * selected station. Folding selection in here would re-filter every station
     * and rebuild three lists each time the user tapped a marker, to produce a
     * result that cannot have changed.
     */
    private val filteredStations: Flow<FilteredStations> =
        combine(stations, filters) { all, filter ->
            FilteredStations(
                all = all.toPersistentList(),
                visible = all.filter(filter::matches).toPersistentList(),
                roadCodes = all.mapNotNull { it.roadCode }
                    .distinct()
                    .sorted()
                    .toPersistentList(),
                filters = filter,
            )
        }

    val uiState: StateFlow<MapUiState> =
        combine(filteredStations, selectedStationId, loadState) { data, selectedId, load ->
            MapUiState(
                isLoading = load.isLoading,
                isRefreshing = load.isRefreshing,
                errorRes = load.errorRes,
                stations = data.all,
                visibleStations = data.visible,
                availableRoadCodes = data.roadCodes,
                filters = data.filters,
                selectedStationId = selectedId,
            )
        }
            // No distinctUntilChanged here: stateIn already drops equal values,
            // and a second deep comparison of two 200-element lists on every
            // emission is the sort of work this class exists to avoid.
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
                    // Previously loaded stations stay on screen: a failed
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

    /** Result of the filtering stage, kept off the UI state until selection joins it. */
    private data class FilteredStations(
        val all: PersistentList<Station>,
        val visible: PersistentList<Station>,
        val roadCodes: PersistentList<String>,
        val filters: FilterState,
    )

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
