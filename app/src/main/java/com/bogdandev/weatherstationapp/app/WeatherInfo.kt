package com.bogdandev.weatherstationapp.app

import kotlinx.serialization.Serializable


@Serializable
data class WeatherInfo(
    val pressure: Double = 0.0,
    val humidity: Double = 0.0,
    val temperature: Double = 0.0,
) {
    fun toImperial(): WeatherInfo {
        return WeatherInfo(
            pressure = kPaToAtm(pressure),
            humidity = humidity,
            temperature = celsiusToFahrenheit(temperature)
        )
    }


}

