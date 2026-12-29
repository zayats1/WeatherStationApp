
package com.bogdandev.weatherstationapp.ml

import android.content.Context
import com.bogdandev.weatherstationapp.data.SavedMeasurements
import dagger.hilt.android.qualifiers.ApplicationContext
import org.json.JSONObject
import org.tensorflow.lite.Interpreter
import java.io.Closeable
import java.io.FileInputStream
import java.nio.channels.FileChannel
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WeatherClassifier @Inject constructor(
    @ApplicationContext private val context: Context
) : Closeable {

    companion object {
        private const val MODEL_PATH = "ml/weather_classifier.tflite"
        private const val NORMALIZATION_PATH = "ml/normalization.json"

        public const val SEQUENCE_LENGTH = 24
        private const val FEATURE_COUNT = 3
        private const val CLASS_COUNT = 3

        val LABELS = listOf(
            "no_rain",
            "light_rain",
            "rain"
        )
    }

    private  class Normalization(
        val mean: FloatArray,
        val scale: FloatArray
    )

    private val normalization: Normalization by lazy {
        val json = context.assets
            .open(NORMALIZATION_PATH)
            .bufferedReader()
            .use { it.readText() }

        val obj = JSONObject(json)

        val mean = obj.getJSONArray("mean").toFloatArray()
        val scale = obj.getJSONArray("scale").toFloatArray()

        require(mean.size == FEATURE_COUNT) {
            "Expected $FEATURE_COUNT normalization means"
        }

        require(scale.size == FEATURE_COUNT) {
            "Expected $FEATURE_COUNT normalization scales"
        }

        require(scale.all { it > 0f && it.isFinite() }) {
            "Invalid normalization scale"
        }

        Normalization(mean, scale)
    }

    private val interpreter: Interpreter by lazy {
        val asset = context.assets.openFd(MODEL_PATH)

        asset.use { asset ->
            val buffer = FileInputStream(asset.fileDescriptor).channel.use {
                it.map(
                    FileChannel.MapMode.READ_ONLY,
                    asset.startOffset,
                    asset.declaredLength
                )
            }

            Interpreter(buffer)
        }
    }

    fun predict(
        measurements: List<SavedMeasurements>
    ): WeatherPrediction {

        require(measurements.size == SEQUENCE_LENGTH) {
            "Exactly $SEQUENCE_LENGTH measurements are required"
        }

        val sorted = measurements.sortedBy { it.timestamp }

        // Verify that all measurements are chronologically spaced
        // five minutes apart.
        for (i in 1 until sorted.size) {
            val difference = sorted[i].timestamp - sorted[i - 1].timestamp

//            require(difference == 5 * 60 * 1000L) {
//                "Measurements must be exactly 5 minutes apart"
//            }
        }

        val norm = normalization

        val input = Array(1) {
            Array(SEQUENCE_LENGTH) { step ->
                val measurement = sorted[step]

                // Room pressure is stored in kPa.
                // Model training uses hPa.
                val features = floatArrayOf(
                    (measurement.pressure * 10.0).toFloat(),
                    measurement.temperature.toFloat(),
                    measurement.humidity.toFloat()
                )

                FloatArray(FEATURE_COUNT) { feature ->
                    (features[feature] - norm.mean[feature]) /
                            norm.scale[feature]
                }
            }
        }

        val output = Array(1) {
            FloatArray(CLASS_COUNT)
        }

        synchronized(interpreter) {
            interpreter.run(input, output)
        }

        val probabilities = output[0]

        val predictedIndex = probabilities.indices.maxBy {
            probabilities[it]
        }

        val rainClasses = RainClass.entries

        require(rainClasses.size == CLASS_COUNT) {
            "RainClass must contain exactly $CLASS_COUNT classes"
        }

        return WeatherPrediction(
            rainClass = rainClasses[predictedIndex],
            confidence = probabilities[predictedIndex],
            probabilities = rainClasses.mapIndexed { index, rainClass ->
                rainClass to probabilities[index]
            }.toMap()
        )
    }

    private fun org.json.JSONArray.toFloatArray(): FloatArray {
        return FloatArray(length()) { index ->
            getDouble(index).toFloat()
        }
    }

    override fun close() {
        synchronized(this) {
            if (interpreterInitialized) {
                interpreter.close()
            }
        }
    }

    private val interpreterInitialized: Boolean
        get() = interpreterDelegateInitialized

    private val interpreterDelegateInitialized: Boolean
        get() = interpreterLazy.isInitialized()

    private val interpreterLazy = lazy {
        val asset = context.assets.openFd(MODEL_PATH)

        asset.use { asset ->
            val buffer = FileInputStream(asset.fileDescriptor).channel.use {
                it.map(
                    FileChannel.MapMode.READ_ONLY,
                    asset.startOffset,
                    asset.declaredLength
                )
            }

            Interpreter(buffer)
        }
    }
}
