package com.skar.worklog.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import android.os.SystemClock
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import com.skar.worklog.data.LocationFix
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

/** One-shot location using the platform LocationManager (no Play Services needed). */
class LocationProvider(context: Context) {
    private val context = context.applicationContext
    private val manager = context.getSystemService(LocationManager::class.java)

    fun hasPermission(): Boolean = hasFine() || hasCoarse()

    private fun hasFine() = granted(Manifest.permission.ACCESS_FINE_LOCATION)
    private fun hasCoarse() = granted(Manifest.permission.ACCESS_COARSE_LOCATION)
    private fun granted(p: String) =
        ContextCompat.checkSelfPermission(context, p) == PackageManager.PERMISSION_GRANTED

    /** A fresh fix, or a recent last-known one; null if none could be found within [timeoutMs]. */
    @SuppressLint("MissingPermission")
    suspend fun current(timeoutMs: Long = 30_000): LocationFix? {
        if (!hasPermission() || manager == null) return null
        lastKnown(maxAgeMs = 60_000)?.let { return it.toFix() }

        val provider = provider() ?: return lastKnown(maxAgeMs = Long.MAX_VALUE)?.toFix()
        val fresh = withTimeoutOrNull(timeoutMs) {
            suspendCancellableCoroutine<Location?> { cont ->
                val signal = CancellationSignal()
                cont.invokeOnCancellation { signal.cancel() }
                LocationManagerCompat.getCurrentLocation(
                    manager, provider, signal, ContextCompat.getMainExecutor(context),
                ) { location -> if (cont.isActive) cont.resume(location) }
            }
        }
        return (fresh ?: lastKnown(maxAgeMs = 10 * 60_000))?.toFix()
    }

    private fun provider(): String? {
        val m = manager ?: return null
        val candidates = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) add(LocationManager.FUSED_PROVIDER)
            if (hasFine()) add(LocationManager.GPS_PROVIDER)
            add(LocationManager.NETWORK_PROVIDER)
        }
        return candidates.firstOrNull { runCatching { m.isProviderEnabled(it) }.getOrDefault(false) }
    }

    @SuppressLint("MissingPermission")
    private fun lastKnown(maxAgeMs: Long): Location? {
        val m = manager ?: return null
        val now = SystemClock.elapsedRealtimeNanos()
        return m.getProviders(true)
            .mapNotNull { runCatching { m.getLastKnownLocation(it) }.getOrNull() }
            .filter { (now - it.elapsedRealtimeNanos) / 1_000_000 <= maxAgeMs }
            .minByOrNull { if (it.hasAccuracy()) it.accuracy else Float.MAX_VALUE }
    }

    private fun Location.toFix() =
        LocationFix(latitude, longitude, if (hasAccuracy()) accuracy else null)
}
