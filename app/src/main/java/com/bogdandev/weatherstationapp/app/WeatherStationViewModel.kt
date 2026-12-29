package com.bogdandev.weatherstationapp.app

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bogdandev.weatherstationapp.data.SavedMeasurements
import com.bogdandev.weatherstationapp.data.SavedMeasurementsDao
import com.bogdandev.weatherstationapp.data.SavedProviders
import com.bogdandev.weatherstationapp.data.SavedProvidersDao
import com.bogdandev.weatherstationapp.data.TimeRange
import com.bogdandev.weatherstationapp.ml.WeatherClassifier
import com.bogdandev.weatherstationapp.ml.WeatherPrediction
import dagger.hilt.android.lifecycle.HiltViewModel
import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import io.ktor.client.network.sockets.ConnectTimeoutException
import io.ktor.client.network.sockets.SocketTimeoutException
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.plugins.timeout
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.statement.bodyAsText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.net.ConnectException
import java.net.SocketException
import javax.inject.Inject
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds

const val TIMEOUT_MS: Long = 5000L
const val REQUEST_INTERVAL_MS: Long = 1000L
val DEFAULT_STATION: SavedProviders = SavedProviders(
    url = "http://192.168.1.1"
)

const val ACTUATOR: String = "/set_actuator"
@HiltViewModel
class WeatherStationViewModel @Inject constructor(
    private val savedProvidersDao: SavedProvidersDao,
    private val savedMeasurementsDao: SavedMeasurementsDao,
    private val weatherClassifier: WeatherClassifier
) :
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

    private var _isActuatorOn = MutableStateFlow(false)
    val isActuatorOn  = _isActuatorOn .asStateFlow()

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

    fun getMeasurements(timeForm: Long, timeTo: Long): Flow<List<SavedMeasurements>>? {
        var measurements: Flow<List<SavedMeasurements>>? = null
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                measurements = savedMeasurementsDao.getMeasurementsInTime(timeForm, timeTo)
            }
        }
        return measurements
    }


    private val _selectedRange =
        MutableStateFlow(TimeRange.LAST_HOUR)

    val selectedRange = _selectedRange.asStateFlow()

    private val _customRange =
        MutableStateFlow<Pair<Long, Long>?>(null)


    @OptIn(ExperimentalCoroutinesApi::class)
    val measurements: StateFlow<List<SavedMeasurements>> =
        combine(
            _selectedRange,
            _customRange
        ) { range, custom ->
            val now = System.currentTimeMillis()

            when (range) {
                TimeRange.CUSTOM -> custom
                else -> {
                    val duration = range.durationMillis
                    if (duration != null) {
                        (now - duration) to now
                    } else {
                        null
                    }
                }
            }
        }.flatMapLatest { interval ->
            if (interval == null) {
                flowOf(emptyList())
            } else {
                savedMeasurementsDao.getMeasurementsInTime(
                    timeFrom = interval.first,
                    timeTo = interval.second
                )
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    fun selectRange(range: TimeRange) {
        _selectedRange.value = range
    }

    fun setCustomRange(from: Long, to: Long) {
        _customRange.value = from to to
    }


   fun deleteSelectedMeasurements() {
        val now = System.currentTimeMillis()

        val interval: Pair<Long, Long>? = when (val range = _selectedRange.value) {
            TimeRange.CUSTOM -> _customRange.value
            else -> range.durationMillis?.let {
                (now - it) to now
            }
        }
        Log.d("deleteSelectedMeasurements","deleted measurements ${_selectedRange.value}")

        interval?.let { (from, to) ->
            viewModelScope.launch {
                withContext(Dispatchers.IO) { // save to db
                    savedMeasurementsDao.deleteMeasurements(from, to)
                }
            }

        }

    }



    fun toggleActuator(state: Boolean, url: String){
        _isActuatorOn.value = state
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                val theUrl = "$url$ACTUATOR/$state"
                Log.d("toggleActuator", "ActuatorState=${state}, url=$theUrl")

                try {
                    val response = client.post(theUrl) {
                        timeout {
                            requestTimeoutMillis = TIMEOUT_MS
                        }
                    }
                } catch (e: Exception) {
                    Log.e("toggleActuator", "failed to toggle actuator: $e")
                }
            }
        }
    }



    private val _prediction = MutableStateFlow<WeatherPrediction?>(null)
    val prediction: StateFlow<WeatherPrediction?> = _prediction.asStateFlow()

    private val _predictionError = MutableStateFlow<String?>(null)
    val predictionError: StateFlow<String?> = _predictionError.asStateFlow()

    fun predictWeather() {
        viewModelScope.launch {
            try {
                _predictionError.value = null

                val measurements = withContext(Dispatchers.IO) {
                    savedMeasurementsDao.getLatestMeasurements(WeatherClassifier.SEQUENCE_LENGTH)
                }

                val result = withContext(Dispatchers.Default) {
                    weatherClassifier.predict(measurements)
                }

                _prediction.value = result

            } catch (e: Exception) {
                _predictionError.value = e.message ?: "Prediction failed"
            }
        }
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
                    withContext(Dispatchers.IO) { // save to db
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

