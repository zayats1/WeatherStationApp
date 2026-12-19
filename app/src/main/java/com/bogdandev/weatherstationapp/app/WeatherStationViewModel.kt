package com.bogdandev.weatherstationapp.app

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bogdandev.weatherstationapp.data.SavedMeasurements
import com.bogdandev.weatherstationapp.data.SavedMeasurementsDao
import com.bogdandev.weatherstationapp.data.SavedProviders
import com.bogdandev.weatherstationapp.data.SavedProvidersDao
import dagger.hilt.android.lifecycle.HiltViewModel
import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import io.ktor.client.network.sockets.ConnectTimeoutException
import io.ktor.client.network.sockets.SocketTimeoutException
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.plugins.timeout
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.net.ConnectException
import java.net.SocketException
import javax.inject.Inject
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds

const val TIMEOUT_MS: Long = 1000L
const val REQUEST_INTERVAL_MS: Long = 100L
val DEFAULT_STATION: SavedProviders = SavedProviders(
    url = "http://192.168.1.1"
)

@HiltViewModel
class WeatherStationViewModel @Inject constructor(private val savedProvidersDao: SavedProvidersDao,
                                                  private val savedMeasurementsDao: SavedMeasurementsDao) :
    ViewModel() {
    private var isActive = true
    private val client = HttpClient(CIO)
    private var _weatherInfo = MutableStateFlow(WeatherInfo())
    val weatherInfo = _weatherInfo.asStateFlow()
    private var _isConnected = MutableStateFlow(false)
    val isConnected = _isConnected.asStateFlow()
    private var _isSI = MutableStateFlow(true)
    val isSi = _isSI.asStateFlow()
    private var _savedProvider = MutableStateFlow(
        DEFAULT_STATION
    )
    val savedProvider = _savedProvider.asStateFlow()

    init {
        //Do your database's operations here
        viewModelScope.launch {
            // it needs context otherwise room trows   Cannot access database on the main thread since it may potentially lock the UI for a long period of time.
            withContext(Dispatchers.IO) {
                savedProvidersDao.insertAll(
                    DEFAULT_STATION
                )
                val addresses = savedProvidersDao.getAll()

                Log.d("db", addresses.toString())
                _savedProvider.value = addresses[0]

                fetchWeatherInfo(savedProvider.value.url)
            }
        }
    }

    fun selectSi() {
        _isSI.value = true
    }

    fun selectImperial() {
        _isSI.value = false
    }

    fun getProviders(): List<SavedProviders>? {
        var providers: List<SavedProviders>? = null
        viewModelScope.launch {

            withContext(Dispatchers.IO) {
                providers = savedProvidersDao.getAll()
            }
        }
        return providers
    }

    private suspend fun fetchWeatherInfo(url: String) {
        _weatherInfo.value = WeatherInfo()
        _isConnected.value = false
        var isConnected = false
        while (isActive) {
            try {
                val response = client.get(url) {
                    timeout {
                        requestTimeoutMillis = TIMEOUT_MS
                    }

                }
                val responseBody = response.bodyAsText()
                if (responseBody.isNotEmpty()) {
                    isConnected = true
                }
                Log.d("fetchWeatherInfo response", response.toString())
                Log.d("fetchWeatherInfo content", responseBody)
                try {
                    this._weatherInfo.value = Json.decodeFromString<WeatherInfo>(responseBody)
                    val measurements = this._weatherInfo.value;
                    Log.d("fetchWeatherInfo JSON", measurements.toString())
                    val currentTime = Clock.System.now()
                    val timestamp = currentTime.toEpochMilliseconds()
                    val savedMeasurements = SavedMeasurements(
                        temperature = measurements.temperature,
                        pressure = measurements.pressure,
                        humidity = measurements.humidity,
                        timestamp = timestamp,
                    )
                    withContext(Dispatchers.IO) {
                        savedMeasurementsDao.insertAll(
                            savedMeasurements
                    )
                    }

                } catch (e: SerializationException) {
                    Log.w("fetchWeatherInfo json", e.toString())

                } catch (e: IllegalArgumentException) {
                    Log.w("fetchWeatherInfo json", e.toString())
                } catch (e: NullPointerException) {
                    Log.w("fetchWeatherInfo json", e.toString())
                }
            } catch (e: ConnectException) {
                Log.i("fetchWeatherInfo", "Connect the freaking station")
                Log.e(
                    "fetchWeatherInfo",
                    e.toString()
                )   // weather station sends data asynchronously, so it can throw the exception
            } catch (e: ConnectTimeoutException) {
                Log.i("fetchWeatherInfo", "Connect the freaking station")
                Log.e("fetchWeatherInfo", e.toString())
                isConnected = false
            } catch (e: SocketTimeoutException) {
                Log.i("fetchWeatherInfo", "Connect the freaking wifi!!!")
                Log.e("fetchWeatherInfo", e.toString())
                isConnected = false
            } catch (e: SocketException) {
                Log.i("fetchWeatherInfo", "Connect the freaking station!!!")
                Log.e("fetchWeatherInfo", e.toString())
                isConnected = false
            } catch (e: HttpRequestTimeoutException) {
                Log.i("fetchWeatherInfo", "Slow slime!!!")
                Log.e("fetchWeatherInfo", e.toString())
                isConnected = false
            } catch (e: Exception) {
                Log.wtf("fetchWeatherInfo", "I don't know !!!")
                Log.e("fetchWeatherInfo", e.toString())
                isConnected = false
            } finally {
                delay(REQUEST_INTERVAL_MS.milliseconds)
                _isConnected.value = isConnected
            }
        }
    }
}

