package com.bogdandev.weatherstationapp.data

enum class TimeRange(
    val label: String,
    val durationMillis: Long?
) {
    LAST_HOUR("1h", 60 * 60 * 1000L),
    LAST_6_HOURS("6h", 6 * 60 * 60 * 1000L),
    LAST_24_HOURS("24h", 24 * 60 * 60 * 1000L),
    LAST_7_DAYS("7d", 7 * 24 * 60 * 60 * 1000L),
    CUSTOM("Custom", null)
}