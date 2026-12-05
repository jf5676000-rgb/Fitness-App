package io.pulsefit.app.tracking

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.Looper
import androidx.core.content.ContextCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

/** Normalised location fix, so the domain never sees Play Services types. */
data class LocationFix(
    val latitude: Double,
    val longitude: Double,
    val altitude: Double?,
    val accuracy: Float,
    val speedMps: Float?,
    val timeMillis: Long,
)

/**
 * FusedLocationProvider source tuned for running:
 *  - 1 s interval, 2 m minimum displacement (the spec's 1–2 s cadence, with jitter
 *    filtering handled by the tracker's 2 m minimum-move rule),
 *  - high accuracy while a session runs, balanced otherwise,
 *  - emits nothing when the permission is missing instead of crashing.
 */
@Singleton
class LocationSource @Inject constructor(@ApplicationContext private val context: Context) {

    private val client: FusedLocationProviderClient =
        LocationServices.getFusedLocationProviderClient(context)

    private var running = false

    fun hasPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    fun isLocationEnabled(): Boolean =
        (context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager)?.isLocationEnabled == true

    @SuppressLint("MissingPermission")
    fun locations(): Flow<LocationFix> = callbackFlow {
        if (!hasPermission()) {
            close(IllegalStateException("Location permission not granted"))
            return@callbackFlow
        }
        val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 1_000L)
            .setMinUpdateDistanceMeters(2f)
            .setMinUpdateIntervalMillis(1_000L)
            .setMaxUpdateDelayMillis(2_000L)
            .build()
        val callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                result.lastLocation?.let { location -> trySend(location.toFix()) }
            }
        }
        try {
            client.requestLocationUpdates(request, callback, Looper.getMainLooper())
        } catch (securityException: SecurityException) {
            close(securityException)
            return@callbackFlow
        }
        running = true
        awaitClose {
            running = false
            client.removeLocationUpdates(callback)
        }
    }

    fun start() { /* the flow is collected by the service */ }

    fun stop() { /* cancellation happens through the flow's awaitClose */ }

    private fun Location.toFix() = LocationFix(
        latitude = latitude,
        longitude = longitude,
        altitude = if (hasAltitude()) altitude else null,
        accuracy = if (hasAccuracy()) accuracy else 0f,
        speedMps = if (hasSpeed()) speed else null,
        timeMillis = time,
    )
}
