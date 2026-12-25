package com.bogdandev.weatherstationapp.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.bogdandev.weatherstationapp.data.SavedMeasurements
import kotlin.Boolean

@Composable
fun PressureChart(
    measurements: List<SavedMeasurements>,
    modifier: Modifier = Modifier,
    isSi: Boolean,
) {
    MeasurementChart(
        measurements = measurements,
        title = "Pressure",
        unit = if(isSi) {"kPa"} else {"atm"},
        valueSelector = { it.pressure },
        modifier = modifier
    )
}

@Composable
fun HumidityChart(
    measurements: List<SavedMeasurements>,
    modifier: Modifier = Modifier ,
    isSi: Boolean,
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
    modifier: Modifier = Modifier ,
    isSi: Boolean,
) {
    MeasurementChart(
        measurements = measurements,
        title = "Temperature",
        unit =  if(isSi) {"*C"} else {"F"},
        valueSelector = { it.temperature },
        modifier = modifier
    )
}