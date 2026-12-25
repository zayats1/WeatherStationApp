package com.bogdandev.weatherstationapp.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.bogdandev.weatherstationapp.data.SavedMeasurements
import com.bogdandev.weatherstationapp.data.TimeRange
import com.patrykandpatrick.vico.compose.cartesian.CartesianChartHost
import com.patrykandpatrick.vico.compose.cartesian.Scroll
import com.patrykandpatrick.vico.compose.cartesian.Zoom
import com.patrykandpatrick.vico.compose.cartesian.axis.HorizontalAxis
import com.patrykandpatrick.vico.compose.cartesian.axis.VerticalAxis
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianChartModelProducer
import com.patrykandpatrick.vico.compose.cartesian.data.lineModel
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberLineCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.rememberCartesianChart
import kotlinx.datetime.TimeZoneContext
import com.patrykandpatrick.vico.compose.cartesian.rememberVicoZoomState
import com.patrykandpatrick.vico.compose.cartesian.rememberVicoScrollState


import kotlin.time.Instant

import kotlinx.datetime.toLocalDateTime

@Composable
fun MeasurementChart(
    measurements: List<SavedMeasurements>,
    title: String,
    unit: String,
    valueSelector: (SavedMeasurements) -> Double,
    modifier: Modifier = Modifier,
    selectedRange: TimeRange,
) {
    val modelProducer = remember {
        CartesianChartModelProducer()
    }


    fun roundTo4 (value: Double ) : Double { // prevents vico crash (vico supports up to 4 digits)
        return  kotlin.math.round(value * 10_000) / 10_000
    }
    LaunchedEffect(measurements) {
        if (measurements.isEmpty()) return@LaunchedEffect


        val startTime = measurements.first().timestamp

        val xValues = measurements.map {
            (it.timestamp - startTime) / 60_000.0
        }

        val yValues = measurements.map(valueSelector)

        modelProducer.runTransaction {
            lineModel {
                series(
                    x = xValues.map {
                        roundTo4(it)
                    },
                    y = yValues.map {
                        roundTo4(it)
                    }
                )
            }
        }
    }


    val sortedMeasurements = remember(measurements) {
        measurements.sortedBy { it.timestamp }
    }




    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = "$title ($unit)",
            style = MaterialTheme.typography.titleMedium
        )
        key(selectedRange) {

            val zoomState = rememberVicoZoomState(
                initialZoom = Zoom.Content
            )

            val scrollState = rememberVicoScrollState(
                initialScroll = Scroll.Absolute.Start
            )
            val firstTimestamp = sortedMeasurements.firstOrNull()?.timestamp ?: 0L
            CartesianChartHost(
                chart = rememberCartesianChart(
                    rememberLineCartesianLayer(),
                    startAxis = VerticalAxis.rememberStart(
                        valueFormatter = { _, value, _ ->
                            "%.1f".format(value)
                        }
                    ),
                    bottomAxis = HorizontalAxis.rememberBottom(
                        valueFormatter = { _, value, _ ->

                            formatTimestamp(
                                firstTimestamp + (value * 60_000).toLong()
                            )
                        }
                    )
                ),
                modelProducer = modelProducer,
                zoomState = zoomState,
                scrollState = scrollState,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
            )
        }
    }
}

fun formatTimestamp(timestamp: Long): String {
    val timeZone = TimeZoneContext.System.currentTimeZone()

    val time = Instant
        .fromEpochMilliseconds(timestamp)
        .toLocalDateTime(timeZone)
        .time

    return "%02d:%02d".format(time.hour, time.minute)
}