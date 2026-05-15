package com.grama.waste.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.maps.model.LatLng
import kotlinx.coroutines.tasks.await

class LocationProvider(private val context: Context) {
    private val client = LocationServices.getFusedLocationProviderClient(context)
    private val preferences = context.getSharedPreferences("location_cache", Context.MODE_PRIVATE)

    fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION)
        return fine == PackageManager.PERMISSION_GRANTED || coarse == PackageManager.PERMISSION_GRANTED
    }

    @SuppressLint("MissingPermission")
    suspend fun currentLocation(): LatLng? {
        if (!hasLocationPermission()) return lastSavedLocation()

        val fresh = runCatching {
            client.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, null).await()
        }.getOrNull()

        val location = fresh ?: runCatching { client.lastLocation.await() }.getOrNull()
        return location?.let { LatLng(it.latitude, it.longitude) }?.also(::saveLocation)
            ?: lastSavedLocation()
    }

    fun saveLocation(location: LatLng) {
        preferences.edit()
            .putFloat("latitude", location.latitude.toFloat())
            .putFloat("longitude", location.longitude.toFloat())
            .apply()
    }

    fun lastSavedLocation(): LatLng? {
        if (!preferences.contains("latitude") || !preferences.contains("longitude")) return null
        return LatLng(
            preferences.getFloat("latitude", 0f).toDouble(),
            preferences.getFloat("longitude", 0f).toDouble()
        )
    }
}
