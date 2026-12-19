package com.bogdandev.weatherstationapp.app


import com.bogdandev.weatherstationapp.bluetooth.BluetoothDeviceDomain

data class BluetoothUIState(
    val scannedDevices:List<BluetoothDeviceDomain> = emptyList(),
    val pairedDevices : List<BluetoothDeviceDomain> = emptyList(),
    val isConnected: Boolean = false,
    val isConnecting:Boolean = false,
    val errorMessage: String? = null,
)