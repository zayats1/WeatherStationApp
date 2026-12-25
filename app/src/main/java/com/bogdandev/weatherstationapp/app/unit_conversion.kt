package com.bogdandev.weatherstationapp.app


fun kPaToAtm(pressure: Double): Double {
    return pressure * 0.00986923267
}

fun celsiusToFahrenheit(temperature: Double): Double {
    return temperature * 1.8 + 32
}