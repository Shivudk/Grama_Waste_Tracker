package com.gramawaste.tracker.ui

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gramawaste.tracker.data.BlackspotReport
import com.gramawaste.tracker.data.Coordinate
import com.gramawaste.tracker.data.ReportSeverity
import com.gramawaste.tracker.data.ReportStatus
import com.gramawaste.tracker.data.TractorLocation
import com.gramawaste.tracker.data.WasteRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class TrackerUiState(
    val tractor: TractorLocation = TractorLocation(),
    val reports: List<BlackspotReport> = sampleReports,
    val userLocation: Coordinate = Coordinate(),
    val selectedTab: AppTab = AppTab.Track,
    val language: AppLanguage = AppLanguage.English,
    val voiceAlertsEnabled: Boolean = true,
    val isLiveTracking: Boolean = false,
    val isLiveReports: Boolean = false,
)

enum class AppTab {
    Track,
    Report,
    Guide,
    Admin,
}

enum class AppLanguage {
    English,
    Kannada,
}

class TrackerViewModel(
    private val repository: WasteRepository = WasteRepository(),
) : ViewModel() {
    private val _uiState = MutableStateFlow(TrackerUiState())
    val uiState: StateFlow<TrackerUiState> = _uiState.asStateFlow()

    init {
        observeFirebase()
        startDemoRoute()
    }

    fun selectTab(tab: AppTab) {
        _uiState.value = _uiState.value.copy(selectedTab = tab)
    }

    fun toggleLanguage() {
        val next = if (_uiState.value.language == AppLanguage.English) {
            AppLanguage.Kannada
        } else {
            AppLanguage.English
        }
        _uiState.value = _uiState.value.copy(language = next)
    }

    fun toggleVoiceAlerts() {
        _uiState.value = _uiState.value.copy(
            voiceAlertsEnabled = !_uiState.value.voiceAlertsEnabled,
        )
    }

    fun submitReport(
        title: String,
        location: String,
        severity: ReportSeverity,
        imageUri: Uri?,
    ) {
        viewModelScope.launch {
            runCatching {
                repository.submitReport(
                    title = title,
                    location = location,
                    severity = severity,
                    coordinate = _uiState.value.userLocation,
                    imageUri = imageUri,
                )
            }.onFailure {
                val localReport = BlackspotReport(
                    id = "local-${System.currentTimeMillis()}",
                    title = title,
                    location = location,
                    severity = severity,
                    coordinate = _uiState.value.userLocation,
                    submittedAt = "Saved offline",
                )
                _uiState.value = _uiState.value.copy(
                    reports = listOf(localReport) + _uiState.value.reports,
                )
            }
        }
    }

    fun updateStatus(reportId: String, status: ReportStatus) {
        _uiState.value = _uiState.value.copy(
            reports = _uiState.value.reports.map {
                if (it.id == reportId) it.copy(status = status) else it
            },
        )

        viewModelScope.launch {
            runCatching { repository.updateReportStatus(reportId, status) }
        }
    }

    private fun observeFirebase() {
        viewModelScope.launch {
            runCatching {
                repository.observeTractorLocation().collect { location ->
                    if (location != null) {
                        _uiState.value = _uiState.value.copy(
                            tractor = location,
                            isLiveTracking = true,
                        )
                    }
                }
            }
        }

        viewModelScope.launch {
            runCatching {
                repository.observeReports().collect { reports ->
                    if (reports.isNotEmpty()) {
                        _uiState.value = _uiState.value.copy(
                            reports = reports,
                            isLiveReports = true,
                        )
                    }
                }
            }
        }
    }

    private fun startDemoRoute() {
        viewModelScope.launch {
            while (true) {
                kotlinx.coroutines.delay(2600)
                if (!_uiState.value.isLiveTracking) {
                    val current = _uiState.value.tractor
                    val nextProgress = if (current.routeProgress >= 88) 18 else current.routeProgress + 7
                    _uiState.value = _uiState.value.copy(
                        tractor = current.copy(
                            latitude = current.latitude + 0.0004,
                            longitude = current.longitude + 0.0005,
                            routeProgress = nextProgress,
                            etaMinutes = maxOf(1, (88 - nextProgress) / 8),
                            updatedAt = "just now",
                        ),
                    )
                }
            }
        }
    }
}

val sampleReports = listOf(
    BlackspotReport(
        id = "GW-104",
        title = "Waste pile near school compound",
        location = "Govt School Road",
        severity = ReportSeverity.High,
        submittedAt = "Today, 8:40 AM",
    ),
    BlackspotReport(
        id = "GW-103",
        title = "Drain blocked by plastic bags",
        location = "Market cross",
        severity = ReportSeverity.Medium,
        status = ReportStatus.Assigned,
        submittedAt = "Yesterday, 5:10 PM",
    ),
)
