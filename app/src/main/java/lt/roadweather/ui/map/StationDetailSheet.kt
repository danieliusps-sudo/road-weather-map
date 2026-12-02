package lt.roadweather.ui.map

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import lt.roadweather.R
import lt.roadweather.domain.model.Station
import lt.roadweather.ui.common.LabeledValue
import lt.roadweather.ui.common.SectionHeader
import lt.roadweather.ui.common.bearingText
import lt.roadweather.ui.common.coordinatesText
import lt.roadweather.ui.common.frictionText
import lt.roadweather.ui.common.observedAtText
import lt.roadweather.ui.common.precipitationAmountText
import lt.roadweather.ui.common.precipitationText
import lt.roadweather.ui.common.roadPositionText
import lt.roadweather.ui.common.roadSurfaceText
import lt.roadweather.ui.common.stationNameText
import lt.roadweather.ui.common.temperatureText
import lt.roadweather.ui.common.visibilityText
import lt.roadweather.ui.common.warningText
import lt.roadweather.ui.common.windSpeedText

/**
 * Full reading for one station.
 *
 * A bottom sheet rather than a map info window: info windows are rendered as a
 * flat bitmap, so they cannot scroll, cannot be themed properly and are
 * invisible to TalkBack -- none of which works for fifteen fields and a
 * variable-length warnings list.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StationDetailSheet(
    station: Station,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp),
        ) {
            Text(
                text = stationNameText(station),
                style = MaterialTheme.typography.titleLarge,
            )

            roadPositionText(station)?.let { position ->
                Text(
                    text = position,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            observedAtText(station)?.let { observed ->
                Text(
                    text = stringResource(R.string.station_observed_at, observed),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }

            if (station.hasWarnings) {
                Spacer(Modifier.height(16.dp))
                SectionHeader(titleRes = R.string.section_warnings)
                station.warnings.forEach { warning ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(vertical = 2.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.WarningAmber,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                        )
                        Text(
                            text = warningText(warning),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(start = 8.dp),
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            SectionHeader(titleRes = R.string.section_surface)
            LabeledValue(R.string.label_road_surface, roadSurfaceText(station))
            LabeledValue(R.string.label_surface_temperature, temperatureText(station.surfaceTemperatureC))
            LabeledValue(R.string.label_freezing_point, temperatureText(station.freezingPointC))
            LabeledValue(R.string.label_friction, frictionText(station.frictionCoefficient))

            HorizontalDivider(modifier = Modifier.padding(top = 12.dp))

            SectionHeader(titleRes = R.string.section_air)
            LabeledValue(R.string.label_air_temperature, temperatureText(station.airTemperatureC))
            LabeledValue(R.string.label_dew_point, temperatureText(station.dewPointC))
            LabeledValue(R.string.label_visibility, visibilityText(station.visibilityM))

            HorizontalDivider(modifier = Modifier.padding(top = 12.dp))

            SectionHeader(titleRes = R.string.section_precipitation)
            LabeledValue(R.string.label_precipitation_type, precipitationText(station))
            LabeledValue(R.string.label_precipitation_amount, precipitationAmountText(station.precipitationMm))

            HorizontalDivider(modifier = Modifier.padding(top = 12.dp))

            SectionHeader(titleRes = R.string.section_wind)
            LabeledValue(R.string.label_wind_average, windSpeedText(station.windAverageMs))
            LabeledValue(R.string.label_wind_gust, windSpeedText(station.windGustMs))
            LabeledValue(R.string.label_wind_direction, bearingText(station.windDirectionDeg))

            HorizontalDivider(modifier = Modifier.padding(top = 12.dp))

            SectionHeader(titleRes = R.string.section_location)
            LabeledValue(R.string.label_coordinates, coordinatesText(station))

            Spacer(Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.data_attribution),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
