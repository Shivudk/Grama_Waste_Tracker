package com.grama.waste.notification

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.google.android.gms.maps.model.LatLng
import com.google.firebase.database.FirebaseDatabase
import com.grama.waste.R
import com.grama.waste.data.TractorLocation
import com.grama.waste.location.LocationProvider
import com.grama.waste.util.DistanceUtils
import kotlinx.coroutines.tasks.await
import java.util.concurrent.TimeUnit

class TractorProximityWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        return runCatching {
            val provider = LocationProvider(applicationContext)
            val userLocation = provider.lastSavedLocation() ?: return Result.success()
            val databaseUrl = applicationContext.getString(R.string.firebase_database_url)
            val snapshot = FirebaseDatabase.getInstance(databaseUrl)
                .reference
                .child("tractor")
                .child("current")
                .get()
                .await()

            val tractor = snapshot.getValue(TractorLocation::class.java) ?: return Result.success()
            val tractorLocation = LatLng(tractor.latitude, tractor.longitude)
            val distance = DistanceUtils.distanceMeters(userLocation, tractorLocation)

            if (distance <= AlertRadiusMeters) {
                val eta = DistanceUtils.etaMinutes(distance, tractor.speedKmph)
                NotificationHelper.sendArrivalAlert(applicationContext, eta, distance.toInt())
            }

            Result.success()
        }.getOrElse {
            Result.retry()
        }
    }

    companion object {
        private const val WorkName = "tractor_proximity_monitor"
        private const val AlertRadiusMeters = 700.0

        fun schedule(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val request = PeriodicWorkRequestBuilder<TractorProximityWorker>(
                15,
                TimeUnit.MINUTES
            )
                .setConstraints(constraints)
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WorkName,
                ExistingPeriodicWorkPolicy.UPDATE,
                request
            )
        }
    }
}
