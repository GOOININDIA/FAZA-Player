package com.example.gprs.engine

import android.annotation.SuppressLint
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.display.DisplayManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import android.view.Display
import android.view.Surface
import com.example.gprs.model.GprsAccuracyMode

class GprsLocationSensorManager(
    private val context: Context,
    private val onLocationChanged: (Location) -> Unit,
    private val onCompassChanged: (Float) -> Unit
) {
    private val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val displayManager = context.getSystemService(DisplayManager::class.java)

    private var isLocationListening = false
    private var isCompassListening = false

    private val rotationMatrix = FloatArray(9)
    private val remappedMatrix = FloatArray(9)
    private val orientationAngles = FloatArray(3)
    private val gravity = FloatArray(3)
    private val geomagnetic = FloatArray(3)
    private var hasGravity = false
    private var hasGeomagnetic = false
    private var smoothedAzimuth = 0f

    val hasCompassSensor: Boolean
        get() = sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR) != null ||
            (sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) != null &&
                sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD) != null)

    fun isLocationServiceEnabled(): Boolean {
        val lm = locationManager ?: return false
        return runCatching {
            lm.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
                lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
        }.getOrDefault(false)
    }

    private val locationListener = object : LocationListener {
        override fun onLocationChanged(location: Location) {
            onLocationChanged.invoke(location)
        }

        @Deprecated("Deprecated in Java")
        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
        override fun onProviderEnabled(provider: String) = Unit
        override fun onProviderDisabled(provider: String) = Unit
    }

    private val sensorListener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent) {
            val computed = when (event.sensor.type) {
                Sensor.TYPE_ROTATION_VECTOR -> {
                    SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                    remapAndGetAzimuth()
                }
                Sensor.TYPE_ACCELEROMETER -> {
                    System.arraycopy(event.values, 0, gravity, 0, 3)
                    hasGravity = true
                    if (hasGeomagnetic && SensorManager.getRotationMatrix(rotationMatrix, null, gravity, geomagnetic)) {
                        remapAndGetAzimuth()
                    } else null
                }
                Sensor.TYPE_MAGNETIC_FIELD -> {
                    System.arraycopy(event.values, 0, geomagnetic, 0, 3)
                    hasGeomagnetic = true
                    if (hasGravity && SensorManager.getRotationMatrix(rotationMatrix, null, gravity, geomagnetic)) {
                        remapAndGetAzimuth()
                    } else null
                }
                else -> null
            } ?: return

            // Smooth shortest-angle wrap
            var delta = computed - smoothedAzimuth
            if (delta > 180f) delta -= 360f
            if (delta < -180f) delta += 360f
            smoothedAzimuth = ((smoothedAzimuth + delta * 0.22f) % 360f + 360f) % 360f
            onCompassChanged(smoothedAzimuth)
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
    }

    private fun remapAndGetAzimuth(): Float {
        val rotation = displayManager?.getDisplay(Display.DEFAULT_DISPLAY)?.rotation ?: Surface.ROTATION_0
        val (axisX, axisY) = when (rotation) {
            Surface.ROTATION_90 -> SensorManager.AXIS_Y to SensorManager.AXIS_MINUS_X
            Surface.ROTATION_180 -> SensorManager.AXIS_MINUS_X to SensorManager.AXIS_MINUS_Y
            Surface.ROTATION_270 -> SensorManager.AXIS_MINUS_Y to SensorManager.AXIS_X
            else -> SensorManager.AXIS_X to SensorManager.AXIS_Y
        }
        SensorManager.remapCoordinateSystem(rotationMatrix, axisX, axisY, remappedMatrix)
        SensorManager.getOrientation(remappedMatrix, orientationAngles)
        val deg = Math.toDegrees(orientationAngles[0].toDouble()).toFloat()
        return ((deg % 360f) + 360f) % 360f
    }

    @SuppressLint("MissingPermission")
    fun startLocation(accuracyMode: GprsAccuracyMode) {
        val lm = locationManager ?: return
        stopLocation()

        val minTimeMs = when (accuracyMode) {
            GprsAccuracyMode.HIGH -> 1800L
            GprsAccuracyMode.BALANCED -> 4000L
            GprsAccuracyMode.BATTERY -> 9000L
        }
        val minDistanceM = when (accuracyMode) {
            GprsAccuracyMode.HIGH -> 2f
            GprsAccuracyMode.BALANCED -> 8f
            GprsAccuracyMode.BATTERY -> 25f
        }

        val providers = buildList {
            if (accuracyMode != GprsAccuracyMode.BATTERY) {
                add(LocationManager.GPS_PROVIDER)
            }
            add(LocationManager.NETWORK_PROVIDER)
            add(LocationManager.PASSIVE_PROVIDER)
        }

        // Seed with freshest last-known fix immediately
        var bestLastKnown: Location? = null
        providers.forEach { provider ->
            runCatching {
                val loc = lm.getLastKnownLocation(provider)
                if (loc != null && (bestLastKnown == null || loc.time > (bestLastKnown?.time ?: 0L))) {
                    bestLastKnown = loc
                }
            }
        }
        bestLastKnown?.let(onLocationChanged)

        // Request active updates only while screen is visible
        var registered = false
        providers.forEach { provider ->
            runCatching {
                if (lm.isProviderEnabled(provider)) {
                    lm.requestLocationUpdates(
                        provider,
                        minTimeMs,
                        minDistanceM,
                        locationListener,
                        Looper.getMainLooper()
                    )
                    registered = true
                }
            }
        }
        isLocationListening = registered
    }

    fun stopLocation() {
        if (isLocationListening) {
            runCatching { locationManager?.removeUpdates(locationListener) }
            isLocationListening = false
        }
    }

    fun startCompass() {
        val sm = sensorManager ?: return
        if (isCompassListening) return
        val rotSensor = sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        if (rotSensor != null) {
            isCompassListening = sm.registerListener(sensorListener, rotSensor, SensorManager.SENSOR_DELAY_UI)
        } else {
            val acc = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
            val mag = sm.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
            if (acc != null && mag != null) {
                sm.registerListener(sensorListener, acc, SensorManager.SENSOR_DELAY_UI)
                sm.registerListener(sensorListener, mag, SensorManager.SENSOR_DELAY_UI)
                isCompassListening = true
            }
        }
    }

    fun stopCompass() {
        if (isCompassListening) {
            runCatching { sensorManager?.unregisterListener(sensorListener) }
            isCompassListening = false
        }
    }

    fun stopAll() {
        stopLocation()
        stopCompass()
    }
}
