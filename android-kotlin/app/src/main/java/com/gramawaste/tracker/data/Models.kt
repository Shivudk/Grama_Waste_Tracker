package com.gramawaste.tracker.data

data class Coordinate(
    val latitude: Double = 12.9841,
    val longitude: Double = 77.5134,
)

data class TractorLocation(
    val latitude: Double = 12.981,
    val longitude: Double = 77.509,
    val etaMinutes: Int = 9,
    val routeProgress: Int = 18,
    val updatedAt: String = "just now",
)

enum class ReportStatus {
    Open,
    Assigned,
    Resolved,
}

enum class ReportSeverity {
    Low,
    Medium,
    High,
}

data class BlackspotReport(
    val id: String = "",
    val title: String = "",
    val location: String = "",
    val severity: ReportSeverity = ReportSeverity.Medium,
    val status: ReportStatus = ReportStatus.Open,
    val coordinate: Coordinate = Coordinate(),
    val imageUrl: String? = null,
    val submittedAt: String = "",
)
