package com.bogdandev.weatherstationapp.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.bogdandev.weatherstationapp.app.WeatherStationViewModel
import com.bogdandev.weatherstationapp.app.celsiusToFahrenheit
import com.bogdandev.weatherstationapp.app.kPaToAtm
import com.bogdandev.weatherstationapp.data.TimeRange
import com.patrykandpatrick.vico.compose.common.vicoTheme


@Composable
fun ChartScreen( modifier:Modifier =Modifier,model: WeatherStationViewModel, navController: NavController)
{
    val selectedRange by model.selectedRange.collectAsState()
    val measurements by model.measurements.collectAsState()


    var showDatePicker by remember {
        mutableStateOf(false)
    }

    val isSi by model.isSi.collectAsState()

    Surface(modifier.fillMaxSize()) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp, top =40.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        TimeRangeSelector(
            selectedRange = selectedRange,
            onRangeSelected = { range ->
                if (range == TimeRange.CUSTOM) {
                    showDatePicker = true
                } else {
                    model.selectRange(range)
                }
            }
        )
        val displayMeasurements = remember(measurements,isSi){
        measurements.map { measurement ->
                if (isSi) {
                    measurement
                } else {
                    measurement.copy(
                    temperature = celsiusToFahrenheit(measurement.temperature),
                    pressure = kPaToAtm(measurement.pressure)
                    )
                }
            }
        }



        if (displayMeasurements.isEmpty()) {
            Text("No measurements available for this period.")
        } else {
            TemperatureChart(displayMeasurements, Modifier,isSi,selectedRange)
            PressureChart(displayMeasurements, Modifier,  isSi,selectedRange)
            HumidityChart(displayMeasurements, Modifier, isSi,selectedRange)
        }
        DisplayBar(modifier = modifier) {
            DeleteMeasurementsButton(
                onDelete = {
                    model.deleteSelectedMeasurements()
                },
                modifier = Modifier.padding(4.dp)
            )

            GoBack(modifier = modifier, navController = navController)
        }
    }

    if (showDatePicker) {
        CustomDateRangeDialog(
            onDismiss = {
                showDatePicker = false
            },
            onConfirm = { from, to ->
                model.setCustomRange(from, to)
                model.selectRange(TimeRange.CUSTOM)
                showDatePicker = false
            }
        )

    }
    }


}

@Composable
fun TimeRangeSelector(
    selectedRange: TimeRange,
    onRangeSelected: (TimeRange) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        TimeRange.entries.forEach { range ->
            FilterChip(
                selected = selectedRange == range,
                onClick = { onRangeSelected(range) },
                label = { Text(range.label) }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomDateRangeDialog(
    onDismiss: () -> Unit,
    onConfirm: (Long, Long) -> Unit
) {
    val datePickerState = rememberDateRangePickerState()

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    val start = datePickerState.selectedStartDateMillis
                    val end = datePickerState.selectedEndDateMillis

                    if (start != null && end != null) {
                        onConfirm(
                            start,
                            end + 24 * 60 * 60 * 1000L - 1
                        )
                    }
                },
                enabled = datePickerState.selectedStartDateMillis != null &&
                        datePickerState.selectedEndDateMillis != null
            ) {
                Text("Apply")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    ) {
        DateRangePicker(
            state = datePickerState,
            modifier = Modifier.weight(1f),
            title = {
                Text("Select measurement period")
            }
        )
    }
}
