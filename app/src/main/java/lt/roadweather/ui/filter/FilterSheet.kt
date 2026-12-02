package lt.roadweather.ui.filter

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.PersistentList
import lt.roadweather.R
import lt.roadweather.domain.model.RoadSurface
import lt.roadweather.ui.common.SectionHeader
import lt.roadweather.ui.common.formatDecimal

/**
 * Filter editor.
 *
 * Edits a local draft and only reports it on "apply". That is deliberate: the
 * temperature range is a slider, and feeding every drag frame into the live
 * filter would rebuild a 200-marker map tens of times per second.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FilterSheet(
    initialFilters: FilterState,
    availableRoadCodes: PersistentList<String>,
    visibleCount: Int,
    totalCount: Int,
    onApply: (FilterState) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var draft by remember { mutableStateOf(initialFilters) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp),
        ) {
            Text(
                text = stringResource(R.string.filter_title),
                style = MaterialTheme.typography.titleLarge,
            )
            Text(
                text = stringResource(R.string.filter_showing_count, visibleCount, totalCount),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            SectionHeader(titleRes = R.string.filter_section_surface)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RoadSurface.entries.forEach { surface ->
                    val selected = surface in draft.surfaces
                    FilterChip(
                        selected = selected,
                        onClick = {
                            draft = draft.copy(
                                surfaces = draft.surfaces.toggle(surface),
                            )
                        },
                        label = { Text(stringResource(surface.labelRes)) },
                    )
                }
            }

            SectionHeader(titleRes = R.string.filter_section_temperature)
            Text(
                text = stringResource(
                    R.string.filter_temperature_range,
                    formatDecimal(draft.minTemperatureC.toDouble(), 0),
                    formatDecimal(draft.maxTemperatureC.toDouble(), 0),
                ),
                style = MaterialTheme.typography.bodyMedium,
            )
            RangeSlider(
                value = draft.minTemperatureC..draft.maxTemperatureC,
                onValueChange = { range ->
                    draft = draft.copy(
                        minTemperatureC = range.start,
                        maxTemperatureC = range.endInclusive,
                    )
                },
                valueRange = FilterState.TEMPERATURE_MIN..FilterState.TEMPERATURE_MAX,
                steps = TEMPERATURE_STEPS,
            )
            Text(
                text = stringResource(R.string.filter_temperature_hint),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (availableRoadCodes.isNotEmpty()) {
                SectionHeader(titleRes = R.string.filter_section_road)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    availableRoadCodes.forEach { code ->
                        FilterChip(
                            selected = code in draft.roadCodes,
                            onClick = {
                                draft = draft.copy(roadCodes = draft.roadCodes.toggle(code))
                            },
                            label = { Text(code) },
                        )
                    }
                }
            }

            SectionHeader(titleRes = R.string.filter_section_warnings)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = stringResource(R.string.filter_warnings_only),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.weight(1f),
                )
                Switch(
                    checked = draft.warningsOnly,
                    onCheckedChange = { draft = draft.copy(warningsOnly = it) },
                )
            }

            Spacer(Modifier.height(24.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                TextButton(
                    onClick = {
                        draft = FilterState()
                        onReset()
                    },
                    modifier = Modifier.weight(1f),
                ) {
                    Text(stringResource(R.string.action_reset_filters))
                }
                Button(
                    onClick = { onApply(draft) },
                    modifier = Modifier.weight(1f),
                ) {
                    Text(stringResource(R.string.action_apply_filters))
                }
            }

            Spacer(Modifier.height(8.dp))
            MarkerLegend()
        }
    }
}

private fun <T> Set<T>.toggle(item: T): Set<T> =
    if (item in this) this - item else this + item

private const val TEMPERATURE_STEPS = 79
