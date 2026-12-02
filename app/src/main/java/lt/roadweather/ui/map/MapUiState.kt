package lt.roadweather.ui.map

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import kotlinx.collections.immutable.PersistentList
import kotlinx.collections.immutable.persistentListOf
import lt.roadweather.domain.model.Station
import lt.roadweather.ui.filter.FilterState

/**
 * State of the map screen.
 *
 * Lists are [PersistentList] rather than [List]: Compose treats `List` as an
 * unstable type and compares unstable parameters by identity, so a freshly
 * allocated list would force recomposition on every emission even when the
 * contents were unchanged.
 *
 * [errorRes] is a resource id, not a message, for the same reason as elsewhere:
 * the ViewModel outlives a language change and must not freeze text.
 */
@Immutable
data class MapUiState(
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    @StringRes val errorRes: Int? = null,
    val stations: PersistentList<Station> = persistentListOf(),
    val visibleStations: PersistentList<Station> = persistentListOf(),
    val availableRoadCodes: PersistentList<String> = persistentListOf(),
    val filters: FilterState = FilterState(),
    val selectedStationId: String? = null,
) {
    /**
     * Looked up across all stations rather than visible ones, so an open detail
     * sheet does not vanish when a filter change hides its marker.
     */
    val selectedStation: Station?
        get() = selectedStationId?.let { id -> stations.firstOrNull { it.id == id } }

    val isEmptyAfterFiltering: Boolean
        get() = !isLoading && errorRes == null && stations.isNotEmpty() && visibleStations.isEmpty()
}
