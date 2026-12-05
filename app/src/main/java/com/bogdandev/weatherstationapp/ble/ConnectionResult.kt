package com.bogdandev.weatherstationapp.ble

// a little similar to rust's result type
sealed interface ConnectionResult {
    object ConnectionEstablished: ConnectionResult
    data class Error(val message: String) : ConnectionResult
}