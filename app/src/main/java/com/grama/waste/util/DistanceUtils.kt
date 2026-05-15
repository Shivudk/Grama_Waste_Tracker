package com.grama.waste.util

import com.google.android.gms.maps.model.LatLng
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

object DistanceUtils {
    fun distanceMeters(from: LatLng, to: LatLng): Double {
        val earthRadius = 6_371_000.0
        val dLat = Math.toRadians(to.latitude - from.latitude)
        val dLon = Math.toRadians(to.longitude - from.longitude)
        val lat1 = Math.toRadians(from.latitude)
        val lat2 = Math.toRadians(to.latitude)

        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(lat1) * cos(lat2) * sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return earthRadius * c
    }

    fun etaMinutes(distanceMeters: Double, speedKmph: Double): Int {
        val speed = speedKmph.coerceAtLeast(6.0)
        val minutes = (distanceMeters / 1000.0) / speed * 60.0
        return ceil(minutes).toInt().coerceAtLeast(1)
    }

    fun readableDistance(distanceMeters: Double): String {
        return if (distanceMeters < 1000) {
            "${distanceMeters.toInt()} m"
        } else {
            "%.1f km".format(distanceMeters / 1000.0)
        }
    }
}
