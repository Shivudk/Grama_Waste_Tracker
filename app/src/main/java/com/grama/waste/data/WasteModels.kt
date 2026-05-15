package com.grama.waste.data

data class TractorLocation(
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val updatedAt: Long = 0L,
    val driverName: String = "KacharaGaadi",
    val driverId: String = "",
    val district: String = "",
    val districtKey: String = "",
    val taluk: String = "",
    val talukKey: String = "",
    val hobli: String = "",
    val hobliKey: String = "",
    val gramPanchayat: String = "",
    val gramPanchayatKey: String = "",
    val panchayatName: String = "",
    val panchayatKey: String = "",
    val routeName: String = "Village route",
    val speedKmph: Double = 12.0,
    val online: Boolean = false
)

data class BlackspotReport(
    val id: String = "",
    val title: String = "",
    val description: String = "",
    val wasteType: String = "Mixed",
    val district: String = "",
    val districtKey: String = "",
    val taluk: String = "",
    val talukKey: String = "",
    val hobli: String = "",
    val hobliKey: String = "",
    val gramPanchayat: String = "",
    val gramPanchayatKey: String = "",
    val panchayatName: String = "",
    val panchayatKey: String = "",
    val priority: String = PriorityLevel.Medium,
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val imageBase64: String = "",
    val beforeImageBase64: String = "",
    val afterImageBase64: String = "",
    val status: String = ReportStatus.Pending,
    val assignmentStatus: String = AssignmentStatus.Pending,
    val assignedDriverId: String = "",
    val assignedDriverName: String = "",
    val assignmentId: String = "",
    val reporterLabel: String = "Resident",
    val reporterId: String = "",
    val comments: String = "",
    val rejectionReason: String = "",
    val completionNotes: String = "",
    val rejectedAt: Long = 0L,
    val completedAt: Long = 0L,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
)

data class AppUser(
    val id: String = "",
    val name: String = "",
    val phone: String = "",
    val email: String = "",
    val authUid: String = "",
    val district: String = "",
    val districtKey: String = "",
    val taluk: String = "",
    val talukKey: String = "",
    val hobli: String = "",
    val hobliKey: String = "",
    val gramPanchayat: String = "",
    val gramPanchayatKey: String = "",
    val panchayatName: String = "",
    val panchayatKey: String = "",
    val role: String = UserRole.People,
    val status: String = UserStatus.Active,
    val passwordHash: String = "",
    val passwordSalt: String = "",
    val fcmToken: String = "",
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
    val approvedBy: String = "",
    val approvedAt: Long = 0L
) {
    val isAdmin: Boolean
        get() = role == UserRole.Admin && status == UserStatus.Active

    val isDriver: Boolean
        get() = role == UserRole.Driver && status == UserStatus.Active
}

data class WorkAssignment(
    val id: String = "",
    val reportId: String = "",
    val driverId: String = "",
    val driverName: String = "",
    val district: String = "",
    val districtKey: String = "",
    val taluk: String = "",
    val talukKey: String = "",
    val hobli: String = "",
    val hobliKey: String = "",
    val gramPanchayat: String = "",
    val gramPanchayatKey: String = "",
    val panchayatName: String = "",
    val panchayatKey: String = "",
    val status: String = AssignmentStatus.Pending,
    val priority: String = PriorityLevel.Medium,
    val assignedBy: String = "",
    val assignedAt: Long = 0L,
    val acceptedAt: Long = 0L,
    val completedAt: Long = 0L,
    val notes: String = "",
    val updatedAt: Long = 0L
)

data class FeedbackItem(
    val id: String = "",
    val fromUserId: String = "",
    val fromName: String = "",
    val targetDriverId: String = "",
    val targetDriverName: String = "",
    val reportId: String = "",
    val district: String = "",
    val districtKey: String = "",
    val taluk: String = "",
    val talukKey: String = "",
    val hobli: String = "",
    val hobliKey: String = "",
    val gramPanchayat: String = "",
    val gramPanchayatKey: String = "",
    val panchayatName: String = "",
    val panchayatKey: String = "",
    val rating: Int = 0,
    val type: String = FeedbackType.Citizen,
    val message: String = "",
    val status: String = "OPEN",
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
)

data class AppNotification(
    val id: String = "",
    val userId: String = "",
    val role: String = "",
    val district: String = "",
    val districtKey: String = "",
    val taluk: String = "",
    val talukKey: String = "",
    val hobli: String = "",
    val hobliKey: String = "",
    val gramPanchayat: String = "",
    val gramPanchayatKey: String = "",
    val panchayatName: String = "",
    val panchayatKey: String = "",
    val title: String = "",
    val body: String = "",
    val type: String = NotificationType.Info,
    val read: Boolean = false,
    val createdAt: Long = 0L
)

data class RewardEntry(
    val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val reportId: String = "",
    val district: String = "",
    val districtKey: String = "",
    val taluk: String = "",
    val talukKey: String = "",
    val hobli: String = "",
    val hobliKey: String = "",
    val gramPanchayat: String = "",
    val gramPanchayatKey: String = "",
    val panchayatName: String = "",
    val panchayatKey: String = "",
    val amount: Int = 0,
    val reason: String = "",
    val createdAt: Long = 0L
)

data class DriverEarning(
    val id: String = "",
    val driverId: String = "",
    val driverName: String = "",
    val assignmentId: String = "",
    val district: String = "",
    val districtKey: String = "",
    val taluk: String = "",
    val talukKey: String = "",
    val hobli: String = "",
    val hobliKey: String = "",
    val gramPanchayat: String = "",
    val gramPanchayatKey: String = "",
    val panchayatName: String = "",
    val panchayatKey: String = "",
    val tripAmount: Int = 250,
    val incentiveAmount: Int = 0,
    val createdAt: Long = 0L
)

data class DriverTracking(
    val driverId: String = "",
    val driverName: String = "",
    val assignmentId: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val district: String = "",
    val districtKey: String = "",
    val taluk: String = "",
    val talukKey: String = "",
    val hobli: String = "",
    val hobliKey: String = "",
    val gramPanchayat: String = "",
    val gramPanchayatKey: String = "",
    val panchayatName: String = "",
    val panchayatKey: String = "",
    val online: Boolean = false,
    val lastActiveAt: Long = 0L,
    val routePath: List<TrackingPoint> = emptyList()
)

data class TrackingPoint(
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val timestamp: Long = 0L
)

object UserRole {
    const val People = "PEOPLE"
    const val Driver = "TRACTOR_DRIVER"
    const val Admin = "ADMIN"
}

object UserStatus {
    const val Active = "ACTIVE"
    const val Pending = "PENDING"
    const val Rejected = "REJECTED"
}

object ReportStatus {
    const val Pending = "PENDING"
    const val Open = "OPEN"
    const val Assigned = "ASSIGNED"
    const val InProgress = "IN_PROGRESS"
    const val Solved = "SOLVED"
    const val Resolved = "RESOLVED"
    const val Rejected = "REJECTED"
    const val Escalated = "ESCALATED"
}

object AssignmentStatus {
    const val Pending = "PENDING"
    const val InProgress = "IN_PROGRESS"
    const val Completed = "COMPLETED"
}

object PriorityLevel {
    const val High = "HIGH"
    const val Medium = "MEDIUM"
    const val Low = "LOW"
}

object FeedbackType {
    const val Citizen = "CITIZEN"
    const val Driver = "DRIVER"
}

object NotificationType {
    const val Info = "INFO"
    const val ReportSubmitted = "REPORT_SUBMITTED"
    const val WorkAssigned = "WORK_ASSIGNED"
    const val WorkAccepted = "WORK_ACCEPTED"
    const val WorkCompleted = "WORK_COMPLETED"
    const val ComplaintUnresolved = "COMPLAINT_UNRESOLVED"
    const val FeedbackSubmitted = "FEEDBACK_SUBMITTED"
}

enum class WasteType(val label: String) {
    Mixed("Mixed"),
    Dry("Dry"),
    Wet("Wet"),
    Hazardous("Hazardous")
}

data class AdminAreaSelection(
    val district: String = "",
    val taluk: String = "",
    val hobli: String = "",
    val gramPanchayat: String = ""
)

data class FirebaseSubscription(
    val close: () -> Unit
)
