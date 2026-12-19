package com.bogdandev.weatherstationapp.bluetooth

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothSocket
import android.content.Context
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.io.IOException
import java.util.UUID

const val SERVICE_UUID:String = "a0624a2f-ce7e-479c-8901-7a6659826eb1" // Hardcoded random UUID for WeatherStationService
// const val SERVICE_UUID:String = "..." // for debug

@Suppress("MissingPermission")
class AndroidBluetoothController(
    private val context: Context
) : BluetoothController {

    private var currentClientSocket: BluetoothSocket? = null

    private val bluetoothManager by lazy {
        context.getSystemService(BluetoothManager::class.java)
    }

    private val bluetoothAdapter by lazy {
        bluetoothManager?.adapter
    }

    private val bluetoothStateReceiver =
        BluetoothStateReceiver { isConnected, device ->
            if (bluetoothAdapter?.bondedDevices?.contains(device) == true) {
                _isConnected.update { isConnected }
            } else {
                CoroutineScope(Dispatchers.IO).launch {
                    _errors.tryEmit("Can't connect to a non paired device")
                }
            }
        }


    private val _scannedDevices = MutableStateFlow<List<BluetoothDeviceDomain>>(emptyList())
    override val scannedDevices: StateFlow<List<BluetoothDeviceDomain>>
        get() =  _scannedDevices.asStateFlow()

    private val _pairedDevices = MutableStateFlow<List<BluetoothDeviceDomain>>(emptyList())
    override val pairedDevices: StateFlow<List<BluetoothDeviceDomain>>
        get() =  _pairedDevices.asStateFlow()


    private val _isConnected = MutableStateFlow<Boolean>(false)
    override val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

    private val _errors = MutableSharedFlow<String>()
    override val errors: SharedFlow<String>
        get() = _errors.asSharedFlow()

    private val foundDeviceReceiver = FoundDeviceReceiver { device ->
        if (hasPermission(Manifest.permission.BLUETOOTH_CONNECT)) {
            _scannedDevices.update { devices ->
                if (devices.any { it.address == device.address }) devices
                else devices + device.toDomain()
            }
        }
    }

    init {
        updatePairedDevices()
        context.registerReceiver(
            bluetoothStateReceiver,
            IntentFilter().apply {
                addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
                addAction(BluetoothDevice.ACTION_ACL_CONNECTED)
                addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
            }
        )
    }



    override fun startDiscovery() {
        if (!hasPermission(Manifest.permission.BLUETOOTH_SCAN)) {
            return
        }

        context.registerReceiver(
            foundDeviceReceiver,
            IntentFilter(BluetoothDevice.ACTION_FOUND)
        )
        updatePairedDevices()
        Log.d("BT", "Starting discovery")
       val started =    bluetoothAdapter?.startDiscovery()



        Log.d("BT", "Discovery started: $started")
    }

    override fun stopDiscovery() {
        if (!hasPermission(Manifest.permission.BLUETOOTH_SCAN)) {
            return
        }
        bluetoothAdapter?.cancelDiscovery()
    }

    override fun release() {
        context.unregisterReceiver(foundDeviceReceiver)
        context.unregisterReceiver(bluetoothStateReceiver)
        closeConnection()
    }


    override fun connectToDevice(deviceDomain: BluetoothDeviceDomain): Flow<ConnectionResult> {
        return flow {
            if (!hasPermission(Manifest.permission.BLUETOOTH_CONNECT)) {
                throw SecurityException("No Bluetooth connect permission")
            }

            val adapter = bluetoothAdapter
                ?: throw IOException("Bluetooth adapter unavailable")

            val device = adapter.getRemoteDevice(deviceDomain.address)

            // Stop discovery before connecting.
            if (hasPermission(Manifest.permission.BLUETOOTH_SCAN)) {
                adapter.cancelDiscovery()
            }

            val socket = device.createRfcommSocketToServiceRecord(
                UUID.fromString(SERVICE_UUID)
            )

            currentClientSocket = socket

            try {
                socket.connect()

                emit(ConnectionResult.ConnectionEstablished)

            } catch (e: IOException) {
                socket.close()
                currentClientSocket = null

                emit(
                    ConnectionResult.Error(
                        e.localizedMessage ?: "Connection failed"
                    )
                )
            }

        }.catch { throwable ->
            closeConnection()

            emit(
                ConnectionResult.Error(
                    throwable.localizedMessage ?: "Bluetooth connection failed"
                )
            )
        }.flowOn(Dispatchers.IO)
    }

    override fun closeConnection() {
       currentClientSocket?.close()
       currentClientSocket = null
    }


    private fun updatePairedDevices() {
        if (!hasPermission(Manifest.permission.BLUETOOTH_CONNECT)) {
            return
        }
        _pairedDevices.value = bluetoothAdapter?.bondedDevices?.map { it.toDomain() }.orEmpty()
    }

    private fun hasPermission(permission: String): Boolean {
        return context.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED
    }


}