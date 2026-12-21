package com.bogdandev.weatherstationapp.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.bogdandev.weatherstationapp.data.SavedMeasurements

@Composable
fun PressureChart(
    measurements: List<SavedMeasurements>,
    modifier: Modifier = Modifier
) {
    MeasurementChart(
        measurements = measurements,
        title = "Pressure",
        unit = "kPa",
        valueSelector = { it.pressure },
        modifier = modifier
    )
}

@Composable
fun HumidityChart(
    measurements: List<SavedMeasurements>,
    modifier: Modifier = Modifier
) {
    MeasurementChart(
        measurements = measurements,
        title = "Humidity",
        unit = "%",
        valueSelector = { it.humidity },
        modifier = modifier
    )
}

@Composable
fun TemperatureChart(
    measurements: List<SavedMeasurements>,
    modifier: Modifier = Modifier
) {
    MeasurementChart(
        measurements = measurements,
        title = "Temperature",
        unit = "*C",
        valueSelector = { it.temperature },
        modifier = modifier
    )
}