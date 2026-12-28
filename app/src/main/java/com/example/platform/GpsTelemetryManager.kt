package com.example.platform

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Looper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class GpsSnapshot(
    val hasFix: Boolean = false,
    val speedKmh: Float = 0f,
    val bearingDeg: Float = 0f,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val accuracyMeters: Float = 0f,
    val isBrakingAuto: Boolean = false,
    val deltaDistanceKm: Double = 0.0,
    val fixTimestampMillis: Long = 0L,
)

class GpsTelemetryManager(context: Context) {
    private val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager

    private val _snapshot = MutableStateFlow(GpsSnapshot())
    val snapshot: StateFlow<GpsSnapshot> = _snapshot.asStateFlow()

    private var lastLocation: Location? = null
    private var lastSpeedMs: Float = 0f
    private var lastUpdateMillis: Long = 0L
    private var isListening = false

    private val listener = LocationListener { location ->
        val now = System.currentTimeMillis()
        val prevLoc = lastLocation
        val dtSec = if (lastUpdateMillis > 0L) ((now - lastUpdateMillis) / 1000f).coerceAtLeast(0.1f) else 1f

        val rawSpeedMs = when {
            location.hasSpeed() -> location.speed.coerceAtLeast(0f)
            prevLoc != null && dtSec < 5f -> {
                val dist = prevLoc.distanceTo(location)
                (dist / dtSec).coerceAtLeast(0f)
            }
            else -> 0f
        }
        // Filter stationary GPS jitter
        val cleanSpeedMs = if (rawSpeedMs < 0.7f) 0f else rawSpeedMs
        val accelMs2 = (cleanSpeedMs - lastSpeedMs) / dtSec
        val autoBrake = lastSpeedMs > 1.5f && accelMs2 < -1.8f

        var deltaKm = 0.0
        if (prevLoc != null && location.accuracy <= 30f) {
            val dMeters = prevLoc.distanceTo(location)
            if (dMeters in 2.5f..500f && cleanSpeedMs > 0.7f) {
                deltaKm = dMeters / 1000.0
            }
        }

        val heading = if (location.hasBearing() && cleanSpeedMs > 1.0f) {
            location.bearing
        } else {
            _snapshot.value.bearingDeg
        }

        lastLocation = location
        lastSpeedMs = cleanSpeedMs
        lastUpdateMillis = now

        _snapshot.value = GpsSnapshot(
            hasFix = true,
            speedKmh = cleanSpeedMs * 3.6f,
            bearingDeg = heading,
            latitude = location.latitude,
            longitude = location.longitude,
            accuracyMeters = location.accuracy,
            isBrakingAuto = autoBrake,
            deltaDistanceKm = deltaKm,
            fixTimestampMillis = now,
        )
    }

    @SuppressLint("MissingPermission")
    fun startUpdates() {
        if (isListening) return
        runCatching {
            val gpsEnabled = locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)
            val netEnabled = locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
            if (gpsEnabled) {
                locationManager.requestLocationUpdates(
                    LocationManager.GPS_PROVIDER,
                    700L,
                    1f,
                    listener,
                    Looper.getMainLooper(),
                )
                isListening = true
            }
            if (netEnabled) {
                locationManager.requestLocationUpdates(
                    LocationManager.NETWORK_PROVIDER,
                    2000L,
                    5f,
                    listener,
                    Looper.getMainLooper(),
                )
                isListening = true
            }
        }
    }

    fun stopUpdates() {
        if (!isListening) return
        runCatching { locationManager.removeUpdates(listener) }
        isListening = false
    }

    fun consumeDistance() {
        if (_snapshot.value.deltaDistanceKm > 0.0) {
            _snapshot.value = _snapshot.value.copy(deltaDistanceKm = 0.0)
        }
    }
}
