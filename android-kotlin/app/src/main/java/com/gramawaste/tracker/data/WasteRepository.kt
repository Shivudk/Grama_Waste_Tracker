package com.gramawaste.tracker.data

import android.net.Uri
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.time.Instant

class WasteRepository(
    private val database: FirebaseDatabase = FirebaseDatabase.getInstance(),
    private val storage: FirebaseStorage = FirebaseStorage.getInstance(),
) {
    fun observeTractorLocation(tractorId: String = "primary"): Flow<TractorLocation?> =
        callbackFlow {
            val ref = database.getReference("tractors/$tractorId/location")
            val listener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    trySend(snapshot.getValue(TractorLocation::class.java))
                }

                override fun onCancelled(error: DatabaseError) {
                    close(error.toException())
                }
            }

            ref.addValueEventListener(listener)
            awaitClose { ref.removeEventListener(listener) }
        }

    fun observeReports(): Flow<List<BlackspotReport>> =
        callbackFlow {
            val ref = database.getReference("reports")
            val listener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val reports = snapshot.children.mapNotNull { child ->
                        child.getValue(BlackspotReport::class.java)?.copy(id = child.key.orEmpty())
                    }.sortedByDescending { it.submittedAt }

                    trySend(reports)
                }

                override fun onCancelled(error: DatabaseError) {
                    close(error.toException())
                }
            }

            ref.addValueEventListener(listener)
            awaitClose { ref.removeEventListener(listener) }
        }

    suspend fun submitReport(
        title: String,
        location: String,
        severity: ReportSeverity,
        coordinate: Coordinate,
        imageUri: Uri?,
    ) {
        val reportRef = database.getReference("reports").push()
        val reportId = reportRef.key ?: "report-${System.currentTimeMillis()}"
        val imageUrl = imageUri?.let { uploadReportImage(reportId, it) }
        val report = BlackspotReport(
            id = reportId,
            title = title,
            location = location,
            severity = severity,
            coordinate = coordinate,
            imageUrl = imageUrl,
            submittedAt = Instant.now().toString(),
        )

        reportRef.setValue(report).await()
    }

    suspend fun updateReportStatus(reportId: String, status: ReportStatus) {
        database.getReference("reports/$reportId")
            .updateChildren(
                mapOf(
                    "status" to status.name,
                    "updatedAt" to Instant.now().toString(),
                ),
            )
            .await()
    }

    private suspend fun uploadReportImage(reportId: String, imageUri: Uri): String {
        val ref = storage.reference.child("blackspot-reports/$reportId.jpg")
        ref.putFile(imageUri).await()
        return ref.downloadUrl.await().toString()
    }
}
