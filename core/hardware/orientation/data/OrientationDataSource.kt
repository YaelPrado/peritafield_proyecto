package com.personal.peritafield.core.hardware.orientation.data

import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import com.personal.peritafield.core.hardware.HardwareUnavailableException
import javax.inject.Inject
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

/**
 * Rumbo a partir de TYPE_ROTATION_VECTOR (fusiona brújula, giroscopio y acelerómetro).
 * Es el norte magnético; no se corrige la declinación.
 */
class OrientationDataSource @Inject constructor(
    private val sensorManager: SensorManager?,
) {
    private val rotationSensor: Sensor?
        get() = sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)

    fun isAvailable(): Boolean = rotationSensor != null

    /** Emite el azimut en grados [0, 360). Libera el sensor en awaitClose. */
    fun getAzimuthStream(): Flow<Float> = callbackFlow {
        val manager = sensorManager
        val sensor = rotationSensor
        if (manager == null || sensor == null) {
            close(HardwareUnavailableException("Este dispositivo no tiene sensor de orientación"))
            return@callbackFlow
        }

        val rotation = FloatArray(9)
        val remapped = FloatArray(9)
        val orientation = FloatArray(3)
        var sinAvg = 0.0
        var cosAvg = 0.0
        var first = true

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                SensorManager.getRotationMatrixFromVector(rotation, event.values)

                // Con el teléfono casi horizontal, el rumbo es hacia donde apunta su parte superior.
                // Con el teléfono en vertical (lo normal al fotografiar), es hacia donde apunta la
                // cámara trasera, o sea el eje -Z del dispositivo.
                val matrix = if (abs(rotation[8]) > FLAT_THRESHOLD) {
                    rotation
                } else {
                    SensorManager.remapCoordinateSystem(
                        rotation, SensorManager.AXIS_X, SensorManager.AXIS_MINUS_Z, remapped,
                    )
                    remapped
                }
                SensorManager.getOrientation(matrix, orientation)
                val radians = orientation[0].toDouble()

                // Suavizado circular: promediar 359° y 1° como números daría 180°.
                if (first) {
                    sinAvg = sin(radians)
                    cosAvg = cos(radians)
                    first = false
                } else {
                    sinAvg += SMOOTHING * (sin(radians) - sinAvg)
                    cosAvg += SMOOTHING * (cos(radians) - cosAvg)
                }
                val degrees = Math.toDegrees(atan2(sinAvg, cosAvg)).toFloat()
                trySend((degrees + 360f) % 360f)
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        manager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
        awaitClose { manager.unregisterListener(listener) }
    }

    private companion object {
        const val FLAT_THRESHOLD = 0.7f
        const val SMOOTHING = 0.25
    }
}
