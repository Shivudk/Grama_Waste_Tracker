package com.grama.waste.data

import android.content.Context
import com.google.android.gms.maps.model.LatLng
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import com.grama.waste.R
import kotlinx.coroutines.tasks.await
import org.json.JSONObject

class FirebaseRepository(context: Context) {
    private val appContext = context.applicationContext
    private val databaseUrl = context.getString(R.string.firebase_database_url)
    private val database = FirebaseDatabase.getInstance(databaseUrl)
    private val root = database.reference

    fun loadKarnatakaHierarchyFromAssets(): KarnatakaHierarchy {
        val text = appContext.assets.open("karnataka_master_database.json")
            .bufferedReader()
            .use { it.readText() }
        val rootObject = JSONObject(text)
        val districtsArray = rootObject.optJSONArray("districts") ?: return KarnatakaAdminData.defaultHierarchy
        val districts = buildList {
            for (districtIndex in 0 until districtsArray.length()) {
                val districtObject = districtsArray.optJSONObject(districtIndex) ?: continue
                val districtName = districtObject.optString("districtName")
                    .ifBlank { districtObject.optString("name") }
                    .trim()
                if (districtName.isBlank()) continue
                val taluksArray = districtObject.optJSONArray("taluks")
                val taluks = buildList {
                    if (taluksArray != null) {
                        for (talukIndex in 0 until taluksArray.length()) {
                            val talukObject = taluksArray.optJSONObject(talukIndex) ?: continue
                            val talukName = talukObject.optString("talukName")
                                .ifBlank { talukObject.optString("name") }
                                .trim()
                            if (talukName.isBlank()) continue
                            val gramPanchayats = talukObject.optJSONArray("gramPanchayats")
                                .toStringList()
                                .ifEmpty { listOf(talukName) }
                            val hoblis = talukObject.optJSONArray("hoblis")
                                .toStringList()
                                .ifEmpty { listOf("$talukName Hobli") }
                                .map { hobliName ->
                                    KarnatakaHobli(
                                        name = if (hobliName.endsWith("Hobli", ignoreCase = true)) hobliName else "$hobliName Hobli",
                                        gramPanchayats = gramPanchayats
                                    )
                                }
                            add(KarnatakaTaluk(talukName, hoblis))
                        }
                    }
                }
                add(KarnatakaDistrict(districtName, taluks))
            }
        }
        return KarnatakaHierarchy(districts).withFallback(KarnatakaAdminData.defaultHierarchy)
    }

    fun observeKarnatakaHierarchy(
        onValue: (KarnatakaHierarchy) -> Unit,
        onError: (String) -> Unit
    ): FirebaseSubscription {
        val reference = root.child("masterData").child("karnataka")
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val districts = snapshot.child("districts").children.mapNotNull { districtSnapshot ->
                    val name = districtSnapshot.child("name").getValue(String::class.java).orEmpty()
                    if (name.isBlank()) return@mapNotNull null
                    val taluks = districtSnapshot.child("taluks").children.mapNotNull { talukSnapshot ->
                        val talukName = talukSnapshot.child("name").getValue(String::class.java).orEmpty()
                        if (talukName.isBlank()) return@mapNotNull null
                        val hoblis = talukSnapshot.child("hoblis").children.mapNotNull { hobliSnapshot ->
                            val hobliName = hobliSnapshot.child("name").getValue(String::class.java).orEmpty()
                            if (hobliName.isBlank()) return@mapNotNull null
                            val gramPanchayats = hobliSnapshot.child("gramPanchayats").children.mapNotNull {
                                it.getValue(String::class.java)?.trim()?.takeIf(String::isNotBlank)
                            }
                            KarnatakaHobli(hobliName, gramPanchayats)
                        }
                        KarnatakaTaluk(talukName, hoblis)
                    }
                    KarnatakaDistrict(name, taluks)
                }
                val firebaseHierarchy = KarnatakaHierarchy(districts)
                onValue(firebaseHierarchy.withFallback(KarnatakaAdminData.defaultHierarchy))
            }

            override fun onCancelled(error: DatabaseError) {
                onError(error.message)
            }
        }
        reference.addValueEventListener(listener)
        return FirebaseSubscription { reference.removeEventListener(listener) }
    }

    fun observeUsers(
        panchayatKey: String = "",
        panchayatName: String = "",
        onValue: (List<AppUser>) -> Unit,
        onError: (String) -> Unit
    ): FirebaseSubscription {
        val reference = root.child("users")
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val users = snapshot.children.mapNotNull { child ->
                    child.getValue(AppUser::class.java)?.copy(id = child.key.orEmpty())
                }.filter {
                    matchesPanchayat(it.gramPanchayatKey.ifBlank { it.panchayatKey }, it.gramPanchayat.ifBlank { it.panchayatName }, panchayatKey, panchayatName)
                }.sortedWith(compareBy<AppUser> { it.status != UserStatus.Pending }.thenByDescending { it.createdAt })
                onValue(users)
            }

            override fun onCancelled(error: DatabaseError) {
                onError(error.message)
            }
        }
        reference.addValueEventListener(listener)
        return FirebaseSubscription { reference.removeEventListener(listener) }
    }

    suspend fun getUser(userId: String): AppUser? {
        return root.child("users")
            .child(userId)
            .get()
            .await()
            .getValue(AppUser::class.java)
            ?.copy(id = userId)
    }

    suspend fun getUserByPhone(phoneKey: String): AppUser? = getUser(phoneKey)

    suspend fun getUserByEmail(email: String): AppUser? {
        val userId = root.child("userEmails")
            .child(emailKey(email))
            .get()
            .await()
            .getValue(String::class.java)
            ?: return null
        return getUser(userId)
    }

    suspend fun registerUser(user: AppUser) {
        val now = System.currentTimeMillis()
        val gramPanchayat = user.gramPanchayat.ifBlank { user.panchayatName }
        val gramPanchayatKey = user.gramPanchayatKey.ifBlank { panchayatKey(gramPanchayat) }
        val cleanUser = user.copy(
            districtKey = user.districtKey.ifBlank { panchayatKey(user.district) },
            talukKey = user.talukKey.ifBlank { panchayatKey(user.taluk) },
            hobliKey = user.hobliKey.ifBlank { panchayatKey(user.hobli) },
            gramPanchayat = gramPanchayat,
            gramPanchayatKey = gramPanchayatKey,
            panchayatName = gramPanchayat,
            panchayatKey = gramPanchayatKey,
            createdAt = now,
            updatedAt = now
        )
        val updates = mutableMapOf<String, Any>(
            "users/${user.id}" to cleanUser
        )
        if (user.email.isNotBlank()) {
            updates["userEmails/${emailKey(user.email)}"] = user.id
        }
        if (user.authUid.isNotBlank()) {
            updates["userAuth/${user.authUid}"] = user.id
        }
        root.updateChildren(updates)
            .await()
    }

    suspend fun updateUserAuthUid(userId: String, authUid: String) {
        val now = System.currentTimeMillis()
        root.updateChildren(
            mapOf(
                "users/$userId/authUid" to authUid,
                "users/$userId/updatedAt" to now,
                "userAuth/$authUid" to userId
            )
        ).await()
    }

    suspend fun updateUserProfile(userId: String, name: String, email: String, area: AdminAreaSelection) {
        val key = panchayatKey(area.gramPanchayat)
        root.child("users")
            .child(userId)
            .updateChildren(
                mapOf(
                    "name" to name,
                    "email" to email,
                    "district" to area.district,
                    "districtKey" to panchayatKey(area.district),
                    "taluk" to area.taluk,
                    "talukKey" to panchayatKey(area.taluk),
                    "hobli" to area.hobli,
                    "hobliKey" to panchayatKey(area.hobli),
                    "gramPanchayat" to area.gramPanchayat,
                    "gramPanchayatKey" to key,
                    "panchayatName" to area.gramPanchayat,
                    "panchayatKey" to key,
                    "updatedAt" to System.currentTimeMillis()
                )
            )
            .await()
        if (email.isNotBlank()) {
            root.child("userEmails").child(emailKey(email)).setValue(userId).await()
        }
    }

    suspend fun updateUserPassword(userId: String, passwordHash: String, passwordSalt: String) {
        root.child("users")
            .child(userId)
            .updateChildren(
                mapOf(
                    "passwordHash" to passwordHash,
                    "passwordSalt" to passwordSalt,
                    "updatedAt" to System.currentTimeMillis()
                )
            )
            .await()
    }

    suspend fun approveDriver(driverId: String, adminId: String) {
        val now = System.currentTimeMillis()
        root.child("users")
            .child(driverId)
            .updateChildren(
                mapOf(
                    "status" to UserStatus.Active,
                    "approvedBy" to adminId,
                    "approvedAt" to now,
                    "updatedAt" to now
                )
            )
            .await()
    }

    suspend fun rejectDriver(driverId: String, adminId: String) {
        val now = System.currentTimeMillis()
        root.child("users")
            .child(driverId)
            .updateChildren(
                mapOf(
                    "status" to UserStatus.Rejected,
                    "approvedBy" to adminId,
                    "approvedAt" to now,
                    "updatedAt" to now
                )
            )
            .await()
    }

    fun observeTractor(
        onValue: (TractorLocation?) -> Unit,
        onError: (String) -> Unit
    ): FirebaseSubscription {
        val reference = root.child("tractor").child("current")
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                onValue(snapshot.getValue(TractorLocation::class.java))
            }

            override fun onCancelled(error: DatabaseError) {
                onError(error.message)
            }
        }
        reference.addValueEventListener(listener)
        return FirebaseSubscription { reference.removeEventListener(listener) }
    }

    fun observeReports(
        panchayatKey: String = "",
        panchayatName: String = "",
        reporterId: String = "",
        assignedDriverId: String = "",
        onValue: (List<BlackspotReport>) -> Unit,
        onError: (String) -> Unit
    ): FirebaseSubscription {
        val reference = root.child("reports")
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val reports = snapshot.children.mapNotNull { child ->
                    child.getValue(BlackspotReport::class.java)?.copy(id = child.key.orEmpty())
                }.filter {
                    (reporterId.isBlank() || it.reporterId == reporterId) &&
                        (assignedDriverId.isBlank() || it.assignedDriverId == assignedDriverId) &&
                        matchesPanchayat(it.gramPanchayatKey.ifBlank { it.panchayatKey }, it.gramPanchayat.ifBlank { it.panchayatName }, panchayatKey, panchayatName)
                }.sortedByDescending { it.createdAt }
                onValue(reports)
            }

            override fun onCancelled(error: DatabaseError) {
                onError(error.message)
            }
        }
        reference.addValueEventListener(listener)
        return FirebaseSubscription { reference.removeEventListener(listener) }
    }

    suspend fun submitReport(report: BlackspotReport) {
        val key = root.child("reports").push().key ?: error("Could not create report id")
        val now = System.currentTimeMillis()
        val gramPanchayat = report.gramPanchayat.ifBlank { report.panchayatName }
        val gramPanchayatKey = report.gramPanchayatKey.ifBlank { panchayatKey(gramPanchayat) }
        val cleanReport = report.copy(
            id = key,
            districtKey = report.districtKey.ifBlank { panchayatKey(report.district) },
            talukKey = report.talukKey.ifBlank { panchayatKey(report.taluk) },
            hobliKey = report.hobliKey.ifBlank { panchayatKey(report.hobli) },
            gramPanchayat = gramPanchayat,
            gramPanchayatKey = gramPanchayatKey,
            panchayatName = gramPanchayat,
            panchayatKey = gramPanchayatKey,
            status = ReportStatus.Pending,
            assignmentStatus = AssignmentStatus.Pending,
            createdAt = now,
            updatedAt = now
        )
        val rewardKey = root.child("rewards").push().key ?: "reward_$key"
        val updates = mutableMapOf<String, Any>(
            "reports/$key" to cleanReport
        )
        if (cleanReport.reporterId.isNotBlank()) {
            updates["rewards/$rewardKey"] = RewardEntry(
                id = rewardKey,
                userId = cleanReport.reporterId,
                userName = cleanReport.reporterLabel,
                reportId = key,
                district = cleanReport.district,
                districtKey = cleanReport.districtKey,
                taluk = cleanReport.taluk,
                talukKey = cleanReport.talukKey,
                hobli = cleanReport.hobli,
                hobliKey = cleanReport.hobliKey,
                gramPanchayat = cleanReport.gramPanchayat,
                gramPanchayatKey = cleanReport.gramPanchayatKey,
                panchayatName = cleanReport.panchayatName,
                panchayatKey = cleanReport.panchayatKey,
                amount = 100,
                reason = "Valid waste report",
                createdAt = now
            )
        }
        val adminNotificationKey = root.child(adminNotificationPath()).push().key ?: "admin_report_$key"
        val peopleNotificationKey = root.child(peopleNotificationPath()).push().key ?: "people_report_$key"
        updates["${adminNotificationPath()}/$adminNotificationKey"] = AppNotification(
            id = adminNotificationKey,
            userId = "",
            role = UserRole.Admin,
            district = cleanReport.district,
            districtKey = cleanReport.districtKey,
            taluk = cleanReport.taluk,
            talukKey = cleanReport.talukKey,
            hobli = cleanReport.hobli,
            hobliKey = cleanReport.hobliKey,
            gramPanchayat = cleanReport.gramPanchayat,
            gramPanchayatKey = cleanReport.gramPanchayatKey,
            panchayatName = cleanReport.panchayatName,
            panchayatKey = cleanReport.panchayatKey,
            title = "New report submitted",
            body = cleanReport.title,
            type = NotificationType.ReportSubmitted,
            createdAt = now
        )
        if (cleanReport.reporterId.isNotBlank()) {
            updates["${peopleNotificationPath()}/$peopleNotificationKey"] = AppNotification(
                id = peopleNotificationKey,
                userId = cleanReport.reporterId,
                role = UserRole.People,
                district = cleanReport.district,
                districtKey = cleanReport.districtKey,
                taluk = cleanReport.taluk,
                talukKey = cleanReport.talukKey,
                hobli = cleanReport.hobli,
                hobliKey = cleanReport.hobliKey,
                gramPanchayat = cleanReport.gramPanchayat,
                gramPanchayatKey = cleanReport.gramPanchayatKey,
                panchayatName = cleanReport.panchayatName,
                panchayatKey = cleanReport.panchayatKey,
                title = "Complaint submitted",
                body = cleanReport.title,
                type = NotificationType.ReportSubmitted,
                createdAt = now
            )
        }
        root.updateChildren(updates).await()
    }

    suspend fun updateReportStatus(reportId: String, status: String) {
        root.child("reports")
            .child(reportId)
            .updateChildren(
                mapOf(
                    "status" to status,
                    "updatedAt" to System.currentTimeMillis()
                )
            )
            .await()
    }

    suspend fun updateReportStatus(report: BlackspotReport, status: String, admin: AppUser, comments: String = "") {
        val now = System.currentTimeMillis()
        val notificationKey = root.child(peopleNotificationPath()).push().key ?: "notification_${report.id}_$now"
        val values = mutableMapOf<String, Any>(
            "reports/${report.id}/status" to status,
            "reports/${report.id}/updatedAt" to now
        )
        if (report.reporterId.isNotBlank()) {
            values["${peopleNotificationPath()}/$notificationKey"] = AppNotification(
                id = notificationKey,
                userId = report.reporterId,
                role = UserRole.People,
                panchayatName = report.panchayatName,
                panchayatKey = report.panchayatKey,
                title = "Complaint status updated",
                body = "${report.title}: $status",
                type = NotificationType.Info,
                createdAt = now
            )
        }
        if (comments.isNotBlank()) {
            values["reports/${report.id}/comments"] = comments
        }
        root.updateChildren(values).await()
    }

    suspend fun rejectReport(report: BlackspotReport, admin: AppUser, reason: String) {
        val now = System.currentTimeMillis()
        val notificationKey = root.child(peopleNotificationPath()).push().key ?: "notification_${report.id}_rejected"
        val values = mutableMapOf<String, Any>(
                "reports/${report.id}/status" to ReportStatus.Rejected,
                "reports/${report.id}/rejectionReason" to reason,
                "reports/${report.id}/comments" to reason,
                "reports/${report.id}/rejectedAt" to now,
                "reports/${report.id}/updatedAt" to now
        )
        if (report.reporterId.isNotBlank()) {
            values["${peopleNotificationPath()}/$notificationKey"] = AppNotification(
                    id = notificationKey,
                    userId = report.reporterId,
                    role = UserRole.People,
                    panchayatName = report.panchayatName,
                    panchayatKey = report.panchayatKey,
                    title = "Complaint rejected",
                    body = reason,
                    type = NotificationType.Info,
                    createdAt = now
                )
        }
        root.updateChildren(values).await()
    }

    suspend fun markNotificationRead(notificationId: String, role: String) {
        if (notificationId.isBlank()) return
        root.child(notificationPathForRole(role)).child(notificationId).child("read").setValue(true).await()
    }

    suspend fun markNotificationsRead(notificationIds: List<String>, role: String) {
        val path = notificationPathForRole(role)
        val updates = notificationIds.filter { it.isNotBlank() }.associate { "$path/$it/read" to true }
        if (updates.isNotEmpty()) root.updateChildren(updates).await()
    }

    suspend fun saveFcmToken(userId: String, token: String) {
        if (userId.isBlank() || token.isBlank()) return
        root.child("users").child(userId).child("fcmToken").setValue(token).await()
    }

    suspend fun publishTractorLocation(location: TractorLocation) {
        root.child("tractor")
            .child("current")
            .setValue(
                location.copy(
                    panchayatKey = panchayatKey(location.panchayatName),
                    updatedAt = System.currentTimeMillis(),
                    online = true
                )
            )
            .await()
    }

    fun observeAssignments(
        panchayatKey: String,
        panchayatName: String = "",
        driverId: String = "",
        onValue: (List<WorkAssignment>) -> Unit,
        onError: (String) -> Unit
    ): FirebaseSubscription {
        val reference = root.child("assignments")
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                onValue(snapshot.children.mapNotNull { child ->
                    child.getValue(WorkAssignment::class.java)?.copy(id = child.key.orEmpty())
                }.filter {
                    (driverId.isBlank() || it.driverId == driverId) &&
                        matchesPanchayat(it.gramPanchayatKey.ifBlank { it.panchayatKey }, it.gramPanchayat.ifBlank { it.panchayatName }, panchayatKey, panchayatName)
                }.sortedByDescending { it.assignedAt })
            }

            override fun onCancelled(error: DatabaseError) {
                onError(error.message)
            }
        }
        reference.addValueEventListener(listener)
        return FirebaseSubscription { reference.removeEventListener(listener) }
    }

    fun observeFeedback(
        panchayatKey: String,
        panchayatName: String = "",
        onValue: (List<FeedbackItem>) -> Unit,
        onError: (String) -> Unit
    ): FirebaseSubscription {
        val reference = root.child("feedback")
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                onValue(snapshot.children.mapNotNull { child ->
                    child.getValue(FeedbackItem::class.java)?.copy(id = child.key.orEmpty())
                }.filter {
                    matchesPanchayat(it.gramPanchayatKey.ifBlank { it.panchayatKey }, it.gramPanchayat.ifBlank { it.panchayatName }, panchayatKey, panchayatName)
                }.sortedByDescending { it.createdAt })
            }

            override fun onCancelled(error: DatabaseError) {
                onError(error.message)
            }
        }
        reference.addValueEventListener(listener)
        return FirebaseSubscription { reference.removeEventListener(listener) }
    }

    fun observeNotifications(
        userId: String,
        role: String,
        panchayatKey: String,
        onValue: (List<AppNotification>) -> Unit,
        onError: (String) -> Unit
    ): FirebaseSubscription {
        val reference = root.child(notificationPathForRole(role))
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val notifications = snapshot.children.mapNotNull { child ->
                    child.getValue(AppNotification::class.java)?.copy(id = child.key.orEmpty())
                }.filter { item ->
                    (item.userId.isBlank() || item.userId == userId) &&
                        (item.role.isBlank() || item.role == role) &&
                        (item.gramPanchayatKey.ifBlank { item.panchayatKey }.isBlank() || item.gramPanchayatKey.ifBlank { item.panchayatKey } == panchayatKey)
                }.sortedByDescending { it.createdAt }
                onValue(notifications)
            }

            override fun onCancelled(error: DatabaseError) {
                onError(error.message)
            }
        }
        reference.addValueEventListener(listener)
        return FirebaseSubscription { reference.removeEventListener(listener) }
    }

    fun observeRewards(
        userId: String,
        onValue: (List<RewardEntry>) -> Unit,
        onError: (String) -> Unit
    ): FirebaseSubscription {
        val query = root.child("rewards").orderByChild("userId").equalTo(userId)
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                onValue(snapshot.children.mapNotNull { child ->
                    child.getValue(RewardEntry::class.java)?.copy(id = child.key.orEmpty())
                }.sortedByDescending { it.createdAt })
            }

            override fun onCancelled(error: DatabaseError) {
                onError(error.message)
            }
        }
        query.addValueEventListener(listener)
        return FirebaseSubscription { query.removeEventListener(listener) }
    }

    fun observeDriverEarnings(
        driverId: String,
        onValue: (List<DriverEarning>) -> Unit,
        onError: (String) -> Unit
    ): FirebaseSubscription {
        val query = root.child("earnings").orderByChild("driverId").equalTo(driverId)
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                onValue(snapshot.children.mapNotNull { child ->
                    child.getValue(DriverEarning::class.java)?.copy(id = child.key.orEmpty())
                }.sortedByDescending { it.createdAt })
            }

            override fun onCancelled(error: DatabaseError) {
                onError(error.message)
            }
        }
        query.addValueEventListener(listener)
        return FirebaseSubscription { query.removeEventListener(listener) }
    }

    fun observeDriverTracking(
        panchayatKey: String,
        panchayatName: String = "",
        onValue: (List<DriverTracking>) -> Unit,
        onError: (String) -> Unit
    ): FirebaseSubscription {
        val reference = root.child("driverTracking")
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                onValue(snapshot.children.mapNotNull { child ->
                    child.getValue(DriverTracking::class.java)?.copy(driverId = child.key.orEmpty())
                }.filter {
                    matchesPanchayat(it.gramPanchayatKey.ifBlank { it.panchayatKey }, it.gramPanchayat.ifBlank { it.panchayatName }, panchayatKey, panchayatName)
                }.sortedByDescending { it.lastActiveAt })
            }

            override fun onCancelled(error: DatabaseError) {
                onError(error.message)
            }
        }
        reference.addValueEventListener(listener)
        return FirebaseSubscription { reference.removeEventListener(listener) }
    }

    suspend fun assignReport(report: BlackspotReport, driver: AppUser, admin: AppUser) {
        val key = root.child("assignments").push().key ?: error("Could not create assignment id")
        val now = System.currentTimeMillis()
        val assignment = WorkAssignment(
            id = key,
            reportId = report.id,
            driverId = driver.id,
            driverName = driver.name,
            district = report.district.ifBlank { admin.district },
            districtKey = report.districtKey.ifBlank { admin.districtKey },
            taluk = report.taluk.ifBlank { admin.taluk },
            talukKey = report.talukKey.ifBlank { admin.talukKey },
            hobli = report.hobli.ifBlank { admin.hobli },
            hobliKey = report.hobliKey.ifBlank { admin.hobliKey },
            gramPanchayat = report.gramPanchayat.ifBlank { admin.gramPanchayat.ifBlank { admin.panchayatName } },
            gramPanchayatKey = report.gramPanchayatKey.ifBlank { admin.gramPanchayatKey.ifBlank { admin.panchayatKey } },
            panchayatName = report.gramPanchayat.ifBlank { admin.gramPanchayat.ifBlank { admin.panchayatName } },
            panchayatKey = report.gramPanchayatKey.ifBlank { admin.gramPanchayatKey.ifBlank { admin.panchayatKey } },
            status = AssignmentStatus.Pending,
            priority = report.priority,
            assignedBy = admin.id,
            assignedAt = now,
            updatedAt = now
        )
        val notificationKey = root.child(workerNotificationPath()).push().key ?: "notification_$key"
        val values = mutableMapOf<String, Any>(
                "assignments/$key" to assignment,
                "reports/${report.id}/assignmentId" to key,
                "reports/${report.id}/assignedDriverId" to driver.id,
                "reports/${report.id}/assignedDriverName" to driver.name,
                "reports/${report.id}/assignmentStatus" to AssignmentStatus.Pending,
                "reports/${report.id}/status" to ReportStatus.Assigned,
                "reports/${report.id}/updatedAt" to now,
                "${workerNotificationPath()}/$notificationKey" to AppNotification(
                    id = notificationKey,
                    userId = driver.id,
                    role = UserRole.Driver,
                    district = assignment.district,
                    districtKey = assignment.districtKey,
                    taluk = assignment.taluk,
                    talukKey = assignment.talukKey,
                    hobli = assignment.hobli,
                    hobliKey = assignment.hobliKey,
                    gramPanchayat = assignment.gramPanchayat,
                    gramPanchayatKey = assignment.gramPanchayatKey,
                    panchayatName = assignment.panchayatName,
                    panchayatKey = assignment.panchayatKey,
                    title = "Work assigned",
                    body = report.title,
                    type = NotificationType.WorkAssigned,
                    createdAt = now
                )
        )
        if (report.reporterId.isNotBlank()) {
            values["${peopleNotificationPath()}/${notificationKey}_reporter"] = AppNotification(
                    id = "${notificationKey}_reporter",
                    userId = report.reporterId,
                    role = UserRole.People,
                    panchayatName = report.panchayatName,
                    panchayatKey = report.panchayatKey,
                    title = "Worker assigned",
                    body = "${driver.name} assigned to ${report.title}",
                    type = NotificationType.WorkAssigned,
                    createdAt = now
                )
        }
        root.updateChildren(values).await()
    }

    suspend fun updateAssignmentStatus(assignment: WorkAssignment, status: String) {
        val now = System.currentTimeMillis()
        val values = mutableMapOf<String, Any>(
            "assignments/${assignment.id}/status" to status,
            "assignments/${assignment.id}/updatedAt" to now,
            "reports/${assignment.reportId}/assignmentStatus" to status,
            "reports/${assignment.reportId}/updatedAt" to now
        )
        if (status == AssignmentStatus.InProgress) {
            val notificationKey = root.child(adminNotificationPath()).push().key ?: "notification_${assignment.id}_accepted"
            values["assignments/${assignment.id}/acceptedAt"] = now
            values["reports/${assignment.reportId}/status"] = ReportStatus.InProgress
            values["${adminNotificationPath()}/$notificationKey"] = AppNotification(
                id = notificationKey,
                role = UserRole.Admin,
                panchayatName = assignment.panchayatName,
                panchayatKey = assignment.panchayatKey,
                title = "Worker started",
                body = assignment.driverName,
                type = NotificationType.WorkAccepted,
                createdAt = now
            )
        }
        root.updateChildren(values).await()
    }

    suspend fun completeAssignment(
        assignment: WorkAssignment,
        report: BlackspotReport,
        driver: AppUser,
        afterImageBase64: String,
        notes: String,
        location: LatLng
    ) {
        val now = System.currentTimeMillis()
        val earningKey = root.child("earnings").push().key ?: "earning_${assignment.id}"
        val notificationKey = root.child(adminNotificationPath()).push().key ?: "notification_${assignment.id}"
        val values = mutableMapOf<String, Any>(
                "assignments/${assignment.id}/status" to AssignmentStatus.Completed,
                "assignments/${assignment.id}/completedAt" to now,
                "assignments/${assignment.id}/updatedAt" to now,
                "reports/${report.id}/status" to ReportStatus.Solved,
                "reports/${report.id}/assignmentStatus" to AssignmentStatus.Completed,
                "reports/${report.id}/afterImageBase64" to afterImageBase64,
                "reports/${report.id}/completionNotes" to notes,
                "reports/${report.id}/completedAt" to now,
                "reports/${report.id}/updatedAt" to now,
                "reports/${report.id}/latitude" to location.latitude,
                "reports/${report.id}/longitude" to location.longitude,
                "earnings/$earningKey" to DriverEarning(
                    id = earningKey,
                    driverId = driver.id,
                    driverName = driver.name,
                    assignmentId = assignment.id,
                    panchayatName = driver.panchayatName,
                    panchayatKey = driver.panchayatKey,
                    tripAmount = 250,
                    incentiveAmount = if (now - assignment.assignedAt < 24 * 60 * 60 * 1000L) 50 else 0,
                    createdAt = now
                ),
                "${adminNotificationPath()}/$notificationKey" to AppNotification(
                    id = notificationKey,
                    role = UserRole.Admin,
                    panchayatName = driver.panchayatName,
                    panchayatKey = driver.panchayatKey,
                    title = "Work completed",
                    body = report.title,
                    type = NotificationType.WorkCompleted,
                    createdAt = now
                )
        )
        if (report.reporterId.isNotBlank()) {
            values["${peopleNotificationPath()}/${notificationKey}_reporter"] = AppNotification(
                    id = "${notificationKey}_reporter",
                    userId = report.reporterId,
                    role = UserRole.People,
                    panchayatName = driver.panchayatName,
                    panchayatKey = driver.panchayatKey,
                    title = "Complaint solved",
                    body = report.title,
                    type = NotificationType.WorkCompleted,
                    createdAt = now
                )
        }
        root.updateChildren(values).await()
    }

    suspend fun submitFeedback(feedback: FeedbackItem) {
        val key = root.child("feedback").push().key ?: error("Could not create feedback id")
        val now = System.currentTimeMillis()
        val cleanFeedback = feedback.copy(
            id = key,
            panchayatKey = panchayatKey(feedback.panchayatName),
            createdAt = now,
            updatedAt = now
        )
        val notificationKey = root.child(adminNotificationPath()).push().key ?: "notification_$key"
        root.updateChildren(
            mapOf(
                "feedback/$key" to cleanFeedback,
                "${adminNotificationPath()}/$notificationKey" to AppNotification(
                    id = notificationKey,
                    role = UserRole.Admin,
                    panchayatName = cleanFeedback.panchayatName,
                    panchayatKey = cleanFeedback.panchayatKey,
                    title = "Feedback submitted",
                    body = cleanFeedback.message,
                    type = NotificationType.FeedbackSubmitted,
                    createdAt = now
                )
            )
        ).await()
    }

    suspend fun updateDriverTracking(driver: AppUser, assignmentId: String, location: LatLng, existingPath: List<TrackingPoint>) {
        val now = System.currentTimeMillis()
        val nextPath = (existingPath + TrackingPoint(location.latitude, location.longitude, now)).takeLast(80)
        root.child("driverTracking")
            .child(driver.id)
            .setValue(
                DriverTracking(
                    driverId = driver.id,
                    driverName = driver.name,
                    assignmentId = assignmentId,
                    latitude = location.latitude,
                    longitude = location.longitude,
                    panchayatName = driver.panchayatName,
                    panchayatKey = driver.panchayatKey,
                    online = true,
                    lastActiveAt = now,
                    routePath = nextPath
                )
            )
            .await()
    }

    private fun emailKey(email: String): String {
        return email.trim()
            .lowercase()
            .replace(".", ",")
            .replace("#", "_")
            .replace("$", "_")
            .replace("[", "_")
            .replace("]", "_")
            .replace("/", "_")
    }

    private fun matchesPanchayat(
        itemPanchayatKey: String,
        itemPanchayatName: String,
        targetPanchayatKey: String,
        targetPanchayatName: String
    ): Boolean {
        if (targetPanchayatKey.isBlank() && targetPanchayatName.isBlank()) return true
        val normalizedTarget = targetPanchayatKey.ifBlank { panchayatKey(targetPanchayatName) }
        val normalizedItem = itemPanchayatKey.ifBlank { panchayatKey(itemPanchayatName) }
        return normalizedTarget.isNotBlank() && normalizedItem == normalizedTarget
    }

    fun panchayatKey(name: String): String {
        return name.trim()
            .lowercase()
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
    }

    private fun notificationPathForRole(role: String): String {
        return when (role) {
            UserRole.Admin -> adminNotificationPath()
            UserRole.Driver -> workerNotificationPath()
            else -> peopleNotificationPath()
        }
    }

    private fun peopleNotificationPath() = "peopleNotifications"

    private fun adminNotificationPath() = "adminNotifications"

    private fun workerNotificationPath() = "workerNotifications"

    private fun org.json.JSONArray?.toStringList(): List<String> {
        if (this == null) return emptyList()
        return buildList {
            for (index in 0 until length()) {
                val value = optString(index).trim()
                if (value.isNotBlank()) add(value)
            }
        }.distinctBy { it.normalized() }
    }
}
