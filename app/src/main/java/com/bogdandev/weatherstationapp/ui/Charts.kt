package com.bogdandev.weatherstationapp.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.bogdandev.weatherstationapp.data.SavedMeasurements
import com.bogdandev.weatherstationapp.data.TimeRange
import kotlin.Boolean

@Composable
fun PressureChart(
    measurements: List<SavedMeasurements>,
    modifier: Modifier = Modifier,
    isSi: Boolean,
    selectedRange: TimeRange,
) {
    MeasurementChart(
        measurements = measurements,
        title = "Pressure",
        unit = if(isSi) {"kPa"} else {"atm"},
        valueSelector = { it.pressure },
        modifier = modifier,
        selectedRange= selectedRange,
    )
}

@Composable
fun HumidityChart(
    measurements: List<SavedMeasurements>,
    modifier: Modifier = Modifier ,
    isSi: Boolean,
    selectedRange: TimeRange,
) {
    MeasurementChart(
        measurements = measurements,
        title = "Humidity",
        unit = "%",
        valueSelector = { it.humidity },
        modifier = modifier,
        selectedRange= selectedRange,
    )
}

@Composable
fun TemperatureChart(
    measurements: List<SavedMeasurements>,
    modifier: Modifier = Modifier ,
    isSi: Boolean,
    selectedRange: TimeRange,
) {
    MeasurementChart(
        measurements = measurements,
        title = "Temperature",
        unit =  if(isSi) {"*C"} else {"F"},
        valueSelector = { it.temperature },
        modifier = modifier,
        selectedRange= selectedRange,
    )
}