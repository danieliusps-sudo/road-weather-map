package lt.roadweather.ui.filter

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import lt.roadweather.R
import lt.roadweather.ui.common.formatDecimal

/**
 * Shows which filters are narrowing the map, each individually removable.
 *
 * Without this a user who filtered earlier sees a sparse map and no indication
 * why -- the commonest confusion in a filtered map UI.
 */
@Composable
fun ActiveFilterChips(
    filters: FilterState,
    onFiltersChange: (FilterState) -> Unit,
    onClearAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!filters.isActive) return

    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        filters.surfaces.forEach { surface ->
            RemovableChip(label = stringResource(surface.labelRes)) {
                onFiltersChange(filters.copy(surfaces = filters.surfaces - surface))
            }
        }

        filters.roadCodes.forEach { code ->
            RemovableChip(label = code) {
                onFiltersChange(filters.copy(roadCodes = filters.roadCodes - code))
            }
        }

        if (filters.isTemperatureRestricted) {
            RemovableChip(
                label = stringResource(
                    R.string.filter_temperature_range,
                    formatDecimal(filters.minTemperatureC.toDouble(), 0),
                    formatDecimal(filters.maxTemperatureC.toDouble(), 0),
                )
            ) {
                onFiltersChange(
                    filters.copy(
                        minTemperatureC = FilterState.TEMPERATURE_MIN,
                        maxTemperatureC = FilterState.TEMPERATURE_MAX,
                    )
                )
            }
        }

        if (filters.warningsOnly) {
            RemovableChip(label = stringResource(R.string.filter_warnings_only)) {
                onFiltersChange(filters.copy(warningsOnly = false))
            }
        }

        AssistChip(
            onClick = onClearAll,
            label = { Text(stringResource(R.string.action_clear_all_filters)) },
        )
    }
}

@Composable
private fun RemovableChip(label: String, onRemove: () -> Unit) {
    InputChip(
        selected = true,
        onClick = onRemove,
        label = { Text(label) },
        trailingIcon = {
            Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = stringResource(R.string.action_remove_filter, label),
            )
        },
    )
}
