package com.bogdandev.weatherstationapp.ml

enum class RainClass(val label: String, val displayName: String) {
    NO_RAIN("no_rain", "No rain"),
    LIGHT_RAIN("light_rain", "light rain or no rain"),
    MODERATE_RAIN("rain", "Rain"),
}

data class WeatherPrediction(
    val rainClass: RainClass,
    val confidence: Float,
    val probabilities: Map<RainClass, Float>,
    val predictedAt: Long = System.currentTimeMillis()
)