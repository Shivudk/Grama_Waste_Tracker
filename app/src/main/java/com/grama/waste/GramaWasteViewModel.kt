package com.grama.waste

import android.app.Application
import android.content.Context
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.os.Environment
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.android.gms.maps.model.LatLng
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.messaging.FirebaseMessaging
import com.grama.waste.data.AppNotification
import com.grama.waste.data.AppUser
import com.grama.waste.data.AdminAreaSelection
import com.grama.waste.data.AssignmentStatus
import com.grama.waste.data.BlackspotReport
import com.grama.waste.data.DriverEarning
import com.grama.waste.data.DriverTracking
import com.grama.waste.data.FeedbackItem
import com.grama.waste.data.FirebaseRepository
import com.grama.waste.data.FirebaseSubscription
import com.grama.waste.data.KarnatakaAdminData
import com.grama.waste.data.KarnatakaHierarchy
import com.grama.waste.data.NotificationType
import com.grama.waste.data.PriorityLevel
import com.grama.waste.data.ReportStatus
import com.grama.waste.data.RewardEntry
import com.grama.waste.data.TractorLocation
import com.grama.waste.data.UserRole
import com.grama.waste.data.UserStatus
import com.grama.waste.data.WasteType
import com.grama.waste.data.WorkAssignment
import com.grama.waste.location.LocationProvider
import com.grama.waste.notification.NotificationHelper
import com.grama.waste.notification.TractorProximityWorker
import com.grama.waste.util.DistanceUtils
import com.grama.waste.util.LocaleManager
import com.grama.waste.util.PasswordHasher
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlin.math.cos
import kotlin.math.sin

data class GramaWasteUiState(
    val currentUser: AppUser? = null,
    val users: List<AppUser> = emptyList(),
    val tractorLocation: TractorLocation? = null,
    val reports: List<BlackspotReport> = emptyList(),
    val assignments: List<WorkAssignment> = emptyList(),
    val feedback: List<FeedbackItem> = emptyList(),
    val notifications: List<AppNotification> = emptyList(),
    val rewards: List<RewardEntry> = emptyList(),
    val earnings: List<DriverEarning> = emptyList(),
    val driverTracking: List<DriverTracking> = emptyList(),
    val adminHierarchy: KarnatakaHierarchy = KarnatakaAdminData.defaultHierarchy,
    val userLocation: LatLng? = null,
    val language: String = "en",
    val darkMode: Boolean = false,
    val isAuthLoading: Boolean = true,
    val isAuthWorking: Boolean = false,
    val isBusy: Boolean = false,
    val isLocating: Boolean = false,
    val isSubmitting: Boolean = false,
    val isHierarchyLoading: Boolean = true,
    val backendError: String? = null,
    val message: String? = null
)

private data class RegistrationOutcome(
    val status: String,
    val resetReady: Boolean
)

class GramaWasteViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = FirebaseRepository(application)
    private val auth = FirebaseAuth.getInstance()
    private val locationProvider = LocationProvider(application)
    private val sessionStore = application.getSharedPreferences("session", Context.MODE_PRIVATE)
    private val settingsStore = application.getSharedPreferences("settings", Context.MODE_PRIVATE)
    private var usersSubscription: FirebaseSubscription? = null
    private var tractorSubscription: FirebaseSubscription? = null
    private var reportsSubscription: FirebaseSubscription? = null
    private var assignmentsSubscription: FirebaseSubscription? = null
    private var feedbackSubscription: FirebaseSubscription? = null
    private var notificationsSubscription: FirebaseSubscription? = null
    private var rewardsSubscription: FirebaseSubscription? = null
    private var earningsSubscription: FirebaseSubscription? = null
    private var trackingSubscription: FirebaseSubscription? = null
    private var hierarchySubscription: FirebaseSubscription? = null
    private var lastNotificationAt = 0L
    private val knownNotificationIds = mutableSetOf<String>()
    private var notificationsInitialized = false
    private var demoStep = 0

    var uiState by mutableStateOf(
        GramaWasteUiState(
            userLocation = locationProvider.lastSavedLocation(),
            language = settingsStore.getString(LanguageKey, "en") ?: "en",
            darkMode = settingsStore.getBoolean(DarkModeKey, false)
        )
    )
        private set

    init {
        NotificationHelper.createChannels(application)
        TractorProximityWorker.schedule(application)
        observeKarnatakaHierarchy()
        restoreSession()
    }

    private fun observeKarnatakaHierarchy() {
        hierarchySubscription?.close?.invoke()
        val hierarchy = runCatching { repository.loadKarnatakaHierarchyFromAssets() }
            .getOrElse { KarnatakaAdminData.defaultHierarchy }
        uiState = uiState.copy(
            adminHierarchy = hierarchy,
            isHierarchyLoading = false,
            backendError = null
        )
    }

    private fun restoreSession() {
        val userId = sessionStore.getString(SessionUserId, null)
        if (userId.isNullOrBlank()) {
            uiState = uiState.copy(isAuthLoading = false)
            return
        }

        viewModelScope.launch {
            val user = runCatching { repository.getUser(userId) }.getOrNull()
            if (user?.status == UserStatus.Active) {
                uiState = uiState.copy(currentUser = user, isAuthLoading = false)
                observeRealtimeForUser(user)
                syncFcmToken(user)
            } else {
                clearSession()
                uiState = uiState.copy(isAuthLoading = false)
            }
        }
    }

    private fun observeUsersForPanchayat(user: AppUser) {
        usersSubscription?.close?.invoke()
        usersSubscription = repository.observeUsers(
            panchayatKey = user.panchayatKey,
            panchayatName = user.panchayatName,
            onValue = { users ->
                val refreshedCurrentUser = users.firstOrNull { it.id == uiState.currentUser?.id }
                uiState = uiState.copy(
                    currentUser = refreshedCurrentUser ?: uiState.currentUser,
                    users = users,
                    backendError = null
                )
            },
            onError = { error ->
                uiState = uiState.copy(backendError = error)
            }
        )
    }

    private fun observeRealtimeForUser(user: AppUser) {
        closeRealtimeSubscriptions()
        knownNotificationIds.clear()
        notificationsInitialized = false
        observeUsersForPanchayat(user)

        tractorSubscription = repository.observeTractor(
            onValue = { tractor ->
                val visibleTractor = tractor?.takeIf {
                    user.panchayatKey.isBlank() || it.panchayatKey.isBlank() || it.panchayatKey == user.panchayatKey
                }
                uiState = uiState.copy(tractorLocation = visibleTractor, backendError = null)
                visibleTractor?.let { maybeSendArrivalNotification(it) }
            },
            onError = { error -> uiState = uiState.copy(backendError = error) }
        )

        reportsSubscription = repository.observeReports(
            panchayatKey = if (user.role == UserRole.People) "" else user.gramPanchayatKey.ifBlank { user.panchayatKey },
            panchayatName = if (user.role == UserRole.People) "" else user.gramPanchayat.ifBlank { user.panchayatName },
            reporterId = if (user.role == UserRole.People) user.id else "",
            assignedDriverId = if (user.isDriver) user.id else "",
            onValue = { reports -> uiState = uiState.copy(reports = reports, backendError = null) },
            onError = { error -> uiState = uiState.copy(backendError = error) }
        )

        assignmentsSubscription = repository.observeAssignments(
            panchayatKey = user.panchayatKey,
            panchayatName = user.panchayatName,
            driverId = if (user.isDriver) user.id else "",
            onValue = { assignments -> uiState = uiState.copy(assignments = assignments, backendError = null) },
            onError = { error -> uiState = uiState.copy(backendError = error) }
        )

        feedbackSubscription = repository.observeFeedback(
            panchayatKey = user.panchayatKey,
            panchayatName = user.panchayatName,
            onValue = { feedback -> uiState = uiState.copy(feedback = feedback, backendError = null) },
            onError = { error -> uiState = uiState.copy(backendError = error) }
        )

        notificationsSubscription = repository.observeNotifications(
            userId = user.id,
            role = user.role,
            panchayatKey = user.panchayatKey,
            onValue = { notifications ->
                val nextIds = notifications.mapNotNull { it.id.takeIf(String::isNotBlank) }.toSet()
                if (notificationsInitialized) {
                    notifications
                        .filter { it.id.isNotBlank() && it.id !in knownNotificationIds && !it.read }
                        .take(3)
                        .forEach { notification ->
                            NotificationHelper.sendAppNotification(
                                getApplication(),
                                notification.title.ifBlank { "Gram Waste Tracker" },
                                notification.body,
                                notification.id.hashCode()
                            )
                        }
                } else {
                    notificationsInitialized = true
                }
                knownNotificationIds.clear()
                knownNotificationIds.addAll(nextIds)
                uiState = uiState.copy(notifications = notifications, backendError = null)
            },
            onError = { error -> uiState = uiState.copy(backendError = error) }
        )

        trackingSubscription = repository.observeDriverTracking(
            panchayatKey = user.panchayatKey,
            panchayatName = user.panchayatName,
            onValue = { tracking -> uiState = uiState.copy(driverTracking = tracking, backendError = null) },
            onError = { error -> uiState = uiState.copy(backendError = error) }
        )

        if (user.role == UserRole.People) {
            rewardsSubscription = repository.observeRewards(
                userId = user.id,
                onValue = { rewards -> uiState = uiState.copy(rewards = rewards, backendError = null) },
                onError = { error -> uiState = uiState.copy(backendError = error) }
            )
        }

        if (user.isDriver) {
            earningsSubscription = repository.observeDriverEarnings(
                driverId = user.id,
                onValue = { earnings -> uiState = uiState.copy(earnings = earnings, backendError = null) },
                onError = { error -> uiState = uiState.copy(backendError = error) }
            )
        }
    }

    private fun closeRealtimeSubscriptions() {
        usersSubscription?.close?.invoke()
        tractorSubscription?.close?.invoke()
        reportsSubscription?.close?.invoke()
        assignmentsSubscription?.close?.invoke()
        feedbackSubscription?.close?.invoke()
        notificationsSubscription?.close?.invoke()
        rewardsSubscription?.close?.invoke()
        earningsSubscription?.close?.invoke()
        trackingSubscription?.close?.invoke()
        usersSubscription = null
        tractorSubscription = null
        reportsSubscription = null
        assignmentsSubscription = null
        feedbackSubscription = null
        notificationsSubscription = null
        rewardsSubscription = null
        earningsSubscription = null
        trackingSubscription = null
        notificationsInitialized = false
        knownNotificationIds.clear()
    }

    fun registerAccount(name: String, phone: String, email: String, area: AdminAreaSelection, password: String, role: String) {
        val cleanName = name.trim()
        val cleanPhone = normalizePhone(phone)
        val cleanEmail = email.trim().lowercase()
        val cleanArea = cleanArea(area)
        val cleanPanchayat = cleanArea.gramPanchayat
        val cleanPassword = password.trim()

        when {
            cleanName.length < 2 -> {
                uiState = uiState.copy(message = "Enter the full name.")
                return
            }

            cleanPhone.length < 10 -> {
                uiState = uiState.copy(message = "Enter a valid phone number.")
                return
            }

            !isValidEmail(cleanEmail) -> {
                uiState = uiState.copy(message = "Enter a valid Gmail or email address.")
                return
            }

            cleanPanchayat.length < 3 -> {
                uiState = uiState.copy(message = "Enter Gram Panchayat name.")
                return
            }

            cleanPassword.length < 6 -> {
                uiState = uiState.copy(message = "Password must be at least 6 characters.")
                return
            }
        }

        viewModelScope.launch {
            uiState = uiState.copy(isAuthWorking = true, message = null)
            var createdAuthUser = false
            runCatching {
                if (repository.getUserByPhone(cleanPhone) != null) {
                    error("This phone number is already registered.")
                }
                if (repository.getUserByEmail(cleanEmail) != null) {
                    error("This email is already registered.")
                }

                val salt = PasswordHasher.newSalt()
                val status = if (role == UserRole.Driver) UserStatus.Pending else UserStatus.Active
                val authUid = runCatching {
                    val authResult = auth.createUserWithEmailAndPassword(cleanEmail, cleanPassword).await()
                    createdAuthUser = true
                    authResult.user?.uid.orEmpty()
                }.getOrElse { error ->
                    if (error.isFirebaseAuthConfigurationIssue()) {
                        ""
                    } else {
                        throw error
                    }
                }
                repository.registerUser(
                    AppUser(
                        id = cleanPhone,
                        name = cleanName,
                        phone = cleanPhone,
                        email = cleanEmail,
                        authUid = authUid,
                        district = cleanArea.district,
                        districtKey = repository.panchayatKey(cleanArea.district),
                        taluk = cleanArea.taluk,
                        talukKey = repository.panchayatKey(cleanArea.taluk),
                        hobli = cleanArea.hobli,
                        hobliKey = repository.panchayatKey(cleanArea.hobli),
                        gramPanchayat = cleanPanchayat,
                        gramPanchayatKey = repository.panchayatKey(cleanPanchayat),
                        panchayatName = cleanPanchayat,
                        panchayatKey = repository.panchayatKey(cleanPanchayat),
                        role = role,
                        status = status,
                        passwordSalt = salt,
                        passwordHash = PasswordHasher.hash(cleanPhone, cleanPassword, salt)
                    )
                )
                auth.signOut()
                RegistrationOutcome(status = status, resetReady = authUid.isNotBlank())
            }.onSuccess { outcome ->
                uiState = uiState.copy(
                    isAuthWorking = false,
                    message = when {
                        outcome.status == UserStatus.Pending && outcome.resetReady ->
                            "Driver registration sent. Admin approval is required before login."
                        outcome.status == UserStatus.Pending ->
                            "Driver registration sent. Enable Firebase Email/Password Auth for reset email."
                        outcome.resetReady ->
                            "Registration complete. Please login."
                        else ->
                            "Registration complete. Please login. Enable Firebase Email/Password Auth for reset email."
                    }
                )
            }.onFailure { error ->
                if (createdAuthUser) {
                    runCatching { auth.currentUser?.delete()?.await() }
                }
                auth.signOut()
                uiState = uiState.copy(
                    isAuthWorking = false,
                    message = error.localizedMessage ?: "Registration failed."
                )
            }
        }
    }

    fun login(phone: String, password: String) {
        val cleanPhone = normalizePhone(phone)
        val cleanPassword = password.trim()

        if (cleanPhone.length < 10 || cleanPassword.isBlank()) {
            uiState = uiState.copy(message = "Enter phone number and password.")
            return
        }

        viewModelScope.launch {
            uiState = uiState.copy(isAuthWorking = true, message = null)
            runCatching {
                val user = repository.getUserByPhone(cleanPhone) ?: error("Account not found.")
                if (user.authUid.isNotBlank() && user.email.isNotBlank()) {
                    runCatching {
                        auth.signInWithEmailAndPassword(user.email, cleanPassword).await()
                    }.getOrElse { error ->
                        if (error.isFirebaseAuthConfigurationIssue()) {
                            verifyStoredPassword(user, cleanPhone, cleanPassword)
                        } else {
                            throw error
                        }
                    }
                } else {
                    verifyStoredPassword(user, cleanPhone, cleanPassword)
                    tryUpgradeFirebaseAuth(user, cleanPassword)
                }
                when (user.status) {
                    UserStatus.Pending -> error("Driver account is waiting for Admin approval.")
                    UserStatus.Rejected -> error("Driver registration was rejected by Admin.")
                }
                user
            }.onSuccess { user ->
                sessionStore.edit().putString(SessionUserId, user.id).apply()
                uiState = uiState.copy(
                    currentUser = user,
                    isAuthWorking = false,
                    message = "Welcome, ${user.name}."
                )
                observeRealtimeForUser(user)
                syncFcmToken(user)
            }.onFailure { error ->
                auth.signOut()
                uiState = uiState.copy(
                    isAuthWorking = false,
                    message = error.localizedMessage ?: "Login failed."
                )
            }
        }
    }

    fun logout() {
        clearSession()
        auth.signOut()
        closeRealtimeSubscriptions()
        uiState = uiState.copy(
            currentUser = null,
            users = emptyList(),
            reports = emptyList(),
            assignments = emptyList(),
            feedback = emptyList(),
            notifications = emptyList(),
            rewards = emptyList(),
            earnings = emptyList(),
            driverTracking = emptyList(),
            message = "Logged out."
        )
    }

    private fun syncFcmToken(user: AppUser) {
        viewModelScope.launch {
            runCatching {
                val token = FirebaseMessaging.getInstance().token.await()
                repository.saveFcmToken(user.id, token)
            }
        }
    }

    fun requestPasswordReset(identifier: String) {
        val cleanIdentifier = identifier.trim().lowercase()
        if (cleanIdentifier.isBlank()) {
            uiState = uiState.copy(message = "Enter registered phone number or email.")
            return
        }

        viewModelScope.launch {
            uiState = uiState.copy(isAuthWorking = true, message = null)
            runCatching {
                val user = if (cleanIdentifier.contains("@")) {
                    repository.getUserByEmail(cleanIdentifier)
                } else {
                    repository.getUserByPhone(normalizePhone(cleanIdentifier))
                } ?: error("No account found for this phone or email.")

                if (user.email.isBlank()) {
                    error("This account does not have an email for reset.")
                }
                if (user.authUid.isBlank()) {
                    error("Password reset is not active for this account yet. Enable Firebase Email/Password Auth, then login once with your current password.")
                }

                auth.sendPasswordResetEmail(user.email).await()
                user.email
            }.onSuccess { email ->
                uiState = uiState.copy(
                    isAuthWorking = false,
                    message = "Password reset email sent to $email."
                )
            }.onFailure { error ->
                uiState = uiState.copy(
                    isAuthWorking = false,
                    message = if (error.isFirebaseAuthConfigurationIssue()) {
                        "Enable Email/Password in Firebase Authentication, then try reset again."
                    } else {
                        error.localizedMessage ?: "Could not send reset email."
                    }
                )
            }
        }
    }

    fun approveDriver(driverId: String) {
        val admin = uiState.currentUser
        if (admin?.isAdmin != true) {
            uiState = uiState.copy(message = "Only Admin can approve drivers.")
            return
        }

        viewModelScope.launch {
            runCatching {
                repository.approveDriver(driverId, admin.id)
            }.onSuccess {
                uiState = uiState.copy(message = "Driver approved.")
            }.onFailure { error ->
                uiState = uiState.copy(message = error.localizedMessage ?: "Could not approve driver.")
            }
        }
    }

    fun rejectDriver(driverId: String) {
        val admin = uiState.currentUser
        if (admin?.isAdmin != true) {
            uiState = uiState.copy(message = "Only Admin can reject drivers.")
            return
        }

        viewModelScope.launch {
            runCatching {
                repository.rejectDriver(driverId, admin.id)
            }.onSuccess {
                uiState = uiState.copy(message = "Driver rejected.")
            }.onFailure { error ->
                uiState = uiState.copy(message = error.localizedMessage ?: "Could not reject driver.")
            }
        }
    }

    private fun observeBackend() {
        tractorSubscription = repository.observeTractor(
            onValue = { tractor ->
                uiState = uiState.copy(tractorLocation = tractor, backendError = null)
                tractor?.let { maybeSendArrivalNotification(it) }
            },
            onError = { error ->
                uiState = uiState.copy(backendError = error)
            }
        )

        reportsSubscription = repository.observeReports(
            onValue = { reports ->
                uiState = uiState.copy(reports = reports, backendError = null)
            },
            onError = { error ->
                uiState = uiState.copy(backendError = error)
            }
        )
    }

    fun refreshUserLocation() {
        viewModelScope.launch {
            uiState = uiState.copy(isLocating = true)
            val location = locationProvider.currentLocation()
            uiState = uiState.copy(
                userLocation = location,
                isLocating = false,
                message = if (location == null) "Location is not available yet." else null
            )
            uiState.tractorLocation?.let { maybeSendArrivalNotification(it) }
        }
    }

    fun submitBlackspot(
        title: String,
        description: String,
        area: AdminAreaSelection,
        priority: String,
        wasteType: String,
        imageBase64: String
    ) {
        val cleanTitle = title.trim()
        val cleanDescription = description.trim()
        val fallbackUser = uiState.currentUser
        val cleanArea = cleanArea(area).let {
            if (it.gramPanchayat.isNotBlank()) it else AdminAreaSelection(
                district = fallbackUser?.district.orEmpty(),
                taluk = fallbackUser?.taluk.orEmpty(),
                hobli = fallbackUser?.hobli.orEmpty(),
                gramPanchayat = fallbackUser?.gramPanchayat?.ifBlank { fallbackUser.panchayatName }.orEmpty()
            )
        }
        val cleanPanchayat = cleanArea.gramPanchayat

        if (cleanTitle.isBlank()) {
            uiState = uiState.copy(message = "Add a short report title.")
            return
        }
        if (cleanPanchayat.length < 3) {
            uiState = uiState.copy(message = "Add Gram Panchayat name.")
            return
        }
        if (imageBase64.isBlank()) {
            uiState = uiState.copy(message = "Add a blackspot photo.")
            return
        }

        viewModelScope.launch {
            uiState = uiState.copy(isSubmitting = true, message = null)
            val location = uiState.userLocation ?: locationProvider.currentLocation()
            if (location == null) {
                uiState = uiState.copy(
                    isSubmitting = false,
                    message = "Location is required for blackspot reports."
                )
                return@launch
            }

            runCatching {
                repository.submitReport(
                    BlackspotReport(
                        title = cleanTitle,
                        description = cleanDescription,
                        wasteType = wasteType,
                        district = cleanArea.district,
                        districtKey = repository.panchayatKey(cleanArea.district),
                        taluk = cleanArea.taluk,
                        talukKey = repository.panchayatKey(cleanArea.taluk),
                        hobli = cleanArea.hobli,
                        hobliKey = repository.panchayatKey(cleanArea.hobli),
                        gramPanchayat = cleanPanchayat,
                        gramPanchayatKey = repository.panchayatKey(cleanPanchayat),
                        panchayatName = cleanPanchayat,
                        panchayatKey = repository.panchayatKey(cleanPanchayat),
                        priority = priority.ifBlank { PriorityLevel.Medium },
                        latitude = location.latitude,
                        longitude = location.longitude,
                        imageBase64 = imageBase64,
                        beforeImageBase64 = imageBase64,
                        reporterLabel = uiState.currentUser?.name ?: "Resident",
                        reporterId = uiState.currentUser?.id.orEmpty()
                    )
                )
            }.onSuccess {
                uiState = uiState.copy(
                    isSubmitting = false,
                    userLocation = location,
                    message = "Blackspot report submitted."
                )
            }.onFailure { error ->
                uiState = uiState.copy(
                    isSubmitting = false,
                    message = error.localizedMessage ?: "Could not submit the report."
                )
            }
        }
    }

    fun publishMyLocationAsTractor() {
        val user = uiState.currentUser
        if (user?.isAdmin != true && user?.isDriver != true) {
            uiState = uiState.copy(message = "Only Admin or approved Tractor Driver can publish vehicle location.")
            return
        }

        viewModelScope.launch {
            val location = uiState.userLocation ?: locationProvider.currentLocation()
            if (location == null) {
                uiState = uiState.copy(message = "Current location is needed first.")
                return@launch
            }

            runCatching {
                repository.publishTractorLocation(
                    TractorLocation(
                        latitude = location.latitude,
                        longitude = location.longitude,
                        driverName = user.name,
                        driverId = user.id,
                        panchayatName = user.panchayatName,
                        panchayatKey = user.panchayatKey,
                        routeName = if (user.isDriver) "Driver live route" else "Admin live update"
                    )
                )
                if (user.isDriver) {
                    val activeAssignment = uiState.assignments.firstOrNull {
                        it.driverId == user.id && it.status == AssignmentStatus.InProgress
                    }
                    val existingPath = uiState.driverTracking.firstOrNull { it.driverId == user.id }?.routePath.orEmpty()
                    repository.updateDriverTracking(user, activeAssignment?.id.orEmpty(), location, existingPath)
                }
            }.onSuccess {
                uiState = uiState.copy(userLocation = location, message = "Tractor location published.")
            }.onFailure { error ->
                uiState = uiState.copy(message = error.localizedMessage ?: "Could not publish location.")
            }
        }
    }

    fun publishDemoTractorPulse() {
        val user = uiState.currentUser
        if (user?.isAdmin != true && user?.isDriver != true) {
            uiState = uiState.copy(message = "Only Admin or approved Tractor Driver can send demo vehicle pulses.")
            return
        }

        viewModelScope.launch {
            val base = uiState.userLocation ?: LatLng(15.3173, 75.7139)
            demoStep += 1
            val angle = demoStep * 0.7
            val radius = 0.004 + (demoStep % 4) * 0.0007
            val demoLocation = LatLng(
                base.latitude + sin(angle) * radius,
                base.longitude + cos(angle) * radius
            )

            runCatching {
                repository.publishTractorLocation(
                    TractorLocation(
                        latitude = demoLocation.latitude,
                        longitude = demoLocation.longitude,
                        driverName = user.name,
                        driverId = user.id,
                        panchayatName = user.panchayatName,
                        panchayatKey = user.panchayatKey,
                        routeName = "Demo village loop"
                    )
                )
            }.onSuccess {
                uiState = uiState.copy(message = "Demo tractor pulse sent.")
            }.onFailure { error ->
                uiState = uiState.copy(message = error.localizedMessage ?: "Could not send demo pulse.")
            }
        }
    }

    fun markReportResolved(reportId: String, comments: String = "") {
        val admin = uiState.currentUser
        if (admin?.isAdmin != true) {
            uiState = uiState.copy(message = "Only Admin can resolve reports.")
            return
        }
        val report = uiState.reports.firstOrNull { it.id == reportId }
        if (report == null) {
            uiState = uiState.copy(message = "Report not found.")
            return
        }

        viewModelScope.launch {
            runCatching {
                repository.updateReportStatus(report, ReportStatus.Solved, admin, comments.trim())
            }.onSuccess {
                uiState = uiState.copy(message = "Report marked resolved.")
            }.onFailure { error ->
                uiState = uiState.copy(message = error.localizedMessage ?: "Could not update report.")
            }
        }
    }

    fun escalateReport(reportId: String, comments: String = "") {
        val user = uiState.currentUser
        if (user?.isAdmin != true) {
            uiState = uiState.copy(message = "Only Admin can escalate complaints.")
            return
        }
        val report = uiState.reports.firstOrNull { it.id == reportId }
        if (report == null) {
            uiState = uiState.copy(message = "Report not found.")
            return
        }
        viewModelScope.launch {
            uiState = uiState.copy(isBusy = true)
            runCatching {
                repository.updateReportStatus(report, ReportStatus.Escalated, user, comments.trim())
            }.onSuccess {
                uiState = uiState.copy(isBusy = false, message = "Complaint escalated.")
            }.onFailure { error ->
                uiState = uiState.copy(isBusy = false, message = error.localizedMessage ?: "Could not escalate complaint.")
            }
        }
    }

    fun rejectReport(reportId: String, reason: String) {
        val admin = uiState.currentUser
        if (admin?.isAdmin != true) {
            uiState = uiState.copy(message = "Only Admin can reject complaints.")
            return
        }
        val cleanReason = reason.trim()
        if (cleanReason.length < 3) {
            uiState = uiState.copy(message = "Add rejection reason.")
            return
        }
        val report = uiState.reports.firstOrNull { it.id == reportId }
        if (report == null) {
            uiState = uiState.copy(message = "Report not found.")
            return
        }
        viewModelScope.launch {
            uiState = uiState.copy(isBusy = true)
            runCatching {
                repository.rejectReport(report, admin, cleanReason)
            }.onSuccess {
                uiState = uiState.copy(isBusy = false, message = "Complaint rejected.")
            }.onFailure { error ->
                uiState = uiState.copy(isBusy = false, message = error.localizedMessage ?: "Could not reject complaint.")
            }
        }
    }

    fun assignReportToDriver(reportId: String, driverId: String) {
        val admin = uiState.currentUser
        if (admin?.isAdmin != true) {
            uiState = uiState.copy(message = "Only Admin can assign work.")
            return
        }
        val report = uiState.reports.firstOrNull { it.id == reportId }
        val adminPanchayatKey = admin.gramPanchayatKey.ifBlank { admin.panchayatKey }
        val driver = uiState.users.firstOrNull {
            it.id == driverId &&
                it.isDriver &&
                it.gramPanchayatKey.ifBlank { it.panchayatKey } == adminPanchayatKey
        }
        if (report == null || driver == null) {
            uiState = uiState.copy(message = "Select a valid report and active driver.")
            return
        }

        viewModelScope.launch {
            uiState = uiState.copy(isBusy = true)
            runCatching {
                repository.assignReport(report, driver, admin)
            }.onSuccess {
                uiState = uiState.copy(isBusy = false, message = "Work assigned to ${driver.name}.")
            }.onFailure { error ->
                uiState = uiState.copy(isBusy = false, message = error.localizedMessage ?: "Could not assign work.")
            }
        }
    }

    fun updateAssignmentStatus(assignmentId: String, status: String) {
        val user = uiState.currentUser
        val assignment = uiState.assignments.firstOrNull { it.id == assignmentId }
        if (assignment == null) {
            uiState = uiState.copy(message = "Assignment not found.")
            return
        }
        if (user?.isAdmin != true && assignment.driverId != user?.id) {
            uiState = uiState.copy(message = "You cannot update this assignment.")
            return
        }

        viewModelScope.launch {
            uiState = uiState.copy(isBusy = true)
            runCatching {
                repository.updateAssignmentStatus(assignment, status)
            }.onSuccess {
                uiState = uiState.copy(isBusy = false, message = "Assignment updated.")
            }.onFailure { error ->
                uiState = uiState.copy(isBusy = false, message = error.localizedMessage ?: "Could not update assignment.")
            }
        }
    }

    fun completeAssignedWork(reportId: String, afterImageBase64: String, notes: String) {
        val driver = uiState.currentUser
        if (driver?.isDriver != true) {
            uiState = uiState.copy(message = "Only approved drivers can submit resolved work.")
            return
        }
        if (afterImageBase64.isBlank()) {
            uiState = uiState.copy(message = "Upload cleaned area photo.")
            return
        }
        val report = uiState.reports.firstOrNull { it.id == reportId }
        val assignment = uiState.assignments.firstOrNull { it.reportId == reportId && it.driverId == driver.id }
        if (report == null || assignment == null) {
            uiState = uiState.copy(message = "Assigned work not found.")
            return
        }

        viewModelScope.launch {
            uiState = uiState.copy(isBusy = true)
            val location = uiState.userLocation ?: locationProvider.currentLocation()
            if (location == null) {
                uiState = uiState.copy(isBusy = false, message = "GPS location is required.")
                return@launch
            }
            runCatching {
                repository.completeAssignment(assignment, report, driver, afterImageBase64, notes.trim(), location)
            }.onSuccess {
                uiState = uiState.copy(isBusy = false, userLocation = location, message = "Resolved report submitted.")
            }.onFailure { error ->
                uiState = uiState.copy(isBusy = false, message = error.localizedMessage ?: "Could not complete work.")
            }
        }
    }

    fun submitFeedback(message: String, rating: Int, reportId: String = "", driverId: String = "") {
        val user = uiState.currentUser
        if (user == null) {
            uiState = uiState.copy(message = "Login is required.")
            return
        }
        if (message.trim().length < 3) {
            uiState = uiState.copy(message = "Add feedback details.")
            return
        }
        val driver = uiState.users.firstOrNull { it.id == driverId }
        viewModelScope.launch {
            uiState = uiState.copy(isBusy = true)
            runCatching {
                repository.submitFeedback(
                    FeedbackItem(
                        fromUserId = user.id,
                        fromName = user.name,
                        targetDriverId = driverId,
                        targetDriverName = driver?.name.orEmpty(),
                        reportId = reportId,
                        panchayatName = user.panchayatName,
                        panchayatKey = user.panchayatKey,
                        rating = rating.coerceIn(1, 5),
                        type = if (user.isDriver) "DRIVER" else "CITIZEN",
                        message = message.trim()
                    )
                )
            }.onSuccess {
                uiState = uiState.copy(isBusy = false, message = "Feedback submitted.")
            }.onFailure { error ->
                uiState = uiState.copy(isBusy = false, message = error.localizedMessage ?: "Could not submit feedback.")
            }
        }
    }

    fun exportReports(format: String, reports: List<BlackspotReport>) {
        val context = getApplication<Application>()
        if (reports.isEmpty()) {
            uiState = uiState.copy(message = "No reports to export.")
            return
        }
        viewModelScope.launch {
            uiState = uiState.copy(isBusy = true)
            runCatching {
                val dir = context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS) ?: context.filesDir
                if (!dir.exists()) dir.mkdirs()
                if (format == "PDF") {
                    exportReportsPdf(File(dir, "grama_reports_${System.currentTimeMillis()}.pdf"), reports)
                } else {
                    exportReportsCsv(File(dir, "grama_reports_${System.currentTimeMillis()}.csv"), reports)
                }
            }.onSuccess { file ->
                uiState = uiState.copy(isBusy = false, message = "$format exported: ${file.name}")
            }.onFailure { error ->
                uiState = uiState.copy(isBusy = false, message = error.localizedMessage ?: "Export failed.")
            }
        }
    }

    fun setLanguage(language: String) {
        settingsStore.edit().putString(LanguageKey, language).apply()
        uiState = uiState.copy(language = language)
    }

    fun toggleDarkMode() {
        val next = !uiState.darkMode
        settingsStore.edit().putBoolean(DarkModeKey, next).apply()
        uiState = uiState.copy(darkMode = next)
    }

    fun markNotificationRead(notificationId: String) {
        val role = uiState.currentUser?.role ?: UserRole.People
        viewModelScope.launch {
            runCatching { repository.markNotificationRead(notificationId, role) }
        }
    }

    fun markAllNotificationsRead() {
        val role = uiState.currentUser?.role ?: UserRole.People
        val ids = uiState.notifications.filterNot { it.read }.map { it.id }
        viewModelScope.launch {
            runCatching { repository.markNotificationsRead(ids, role) }
        }
    }

    fun updateProfile(name: String, email: String, area: AdminAreaSelection) {
        val user = uiState.currentUser
        if (user == null) {
            uiState = uiState.copy(message = "Login is required.")
            return
        }
        val cleanName = name.trim()
        val cleanEmail = email.trim().lowercase()
        val cleanArea = cleanArea(area)
        val cleanPanchayat = cleanArea.gramPanchayat
        when {
            cleanName.length < 2 -> {
                uiState = uiState.copy(message = "Enter the full name.")
                return
            }
            !isValidEmail(cleanEmail) -> {
                uiState = uiState.copy(message = "Enter a valid email address.")
                return
            }
            cleanPanchayat.length < 3 -> {
                uiState = uiState.copy(message = "Enter Gram Panchayat name.")
                return
            }
        }
        viewModelScope.launch {
            uiState = uiState.copy(isBusy = true)
            runCatching {
                repository.updateUserProfile(user.id, cleanName, cleanEmail, cleanArea)
                user.copy(
                    name = cleanName,
                    email = cleanEmail,
                    district = cleanArea.district,
                    districtKey = repository.panchayatKey(cleanArea.district),
                    taluk = cleanArea.taluk,
                    talukKey = repository.panchayatKey(cleanArea.taluk),
                    hobli = cleanArea.hobli,
                    hobliKey = repository.panchayatKey(cleanArea.hobli),
                    gramPanchayat = cleanPanchayat,
                    gramPanchayatKey = repository.panchayatKey(cleanPanchayat),
                    panchayatName = cleanPanchayat,
                    panchayatKey = repository.panchayatKey(cleanPanchayat),
                    updatedAt = System.currentTimeMillis()
                )
            }.onSuccess { updated ->
                uiState = uiState.copy(isBusy = false, currentUser = updated, message = "Profile updated.")
                observeRealtimeForUser(updated)
            }.onFailure { error ->
                uiState = uiState.copy(isBusy = false, message = error.localizedMessage ?: "Could not update profile.")
            }
        }
    }

    fun changePassword(newPassword: String) {
        val user = uiState.currentUser
        if (user == null) {
            uiState = uiState.copy(message = "Login is required.")
            return
        }
        if (newPassword.length < 6) {
            uiState = uiState.copy(message = "Password must be at least 6 characters.")
            return
        }
        viewModelScope.launch {
            uiState = uiState.copy(isBusy = true)
            val salt = PasswordHasher.newSalt()
            val hash = PasswordHasher.hash(user.phone, newPassword, salt)
            runCatching {
                repository.updateUserPassword(user.id, hash, salt)
                runCatching { auth.currentUser?.updatePassword(newPassword)?.await() }
                user.copy(passwordHash = hash, passwordSalt = salt, updatedAt = System.currentTimeMillis())
            }.onSuccess { updated ->
                uiState = uiState.copy(isBusy = false, currentUser = updated, message = "Password changed.")
            }.onFailure { error ->
                uiState = uiState.copy(isBusy = false, message = error.localizedMessage ?: "Could not change password.")
            }
        }
    }

    fun consumeMessage() {
        uiState = uiState.copy(message = null)
    }

    private fun maybeSendArrivalNotification(tractor: TractorLocation) {
        val user = uiState.userLocation ?: return
        val tractorLatLng = LatLng(tractor.latitude, tractor.longitude)
        val distance = DistanceUtils.distanceMeters(user, tractorLatLng)
        val now = System.currentTimeMillis()
        if (distance <= AlertRadiusMeters && now - lastNotificationAt > NotificationCooldownMs) {
            val eta = DistanceUtils.etaMinutes(distance, tractor.speedKmph)
            NotificationHelper.sendArrivalAlert(getApplication(), eta, distance.toInt())
            lastNotificationAt = now
        }
    }

    override fun onCleared() {
        closeRealtimeSubscriptions()
        hierarchySubscription?.close?.invoke()
        super.onCleared()
    }

    private fun clearSession() {
        sessionStore.edit().remove(SessionUserId).apply()
    }

    private fun normalizePhone(phone: String): String {
        return phone.filter { it.isDigit() }.takeLast(10)
    }

    private fun cleanArea(area: AdminAreaSelection): AdminAreaSelection {
        return AdminAreaSelection(
            district = area.district.trim(),
            taluk = area.taluk.trim(),
            hobli = area.hobli.trim(),
            gramPanchayat = area.gramPanchayat.trim()
        )
    }

    private fun isValidEmail(email: String): Boolean {
        return email.contains("@") && email.substringAfter("@").contains(".") && email.length >= 6
    }

    private fun verifyStoredPassword(user: AppUser, phone: String, password: String) {
        val expected = PasswordHasher.hash(phone, password, user.passwordSalt)
        if (expected != user.passwordHash) error("Invalid password.")
    }

    private suspend fun tryUpgradeFirebaseAuth(user: AppUser, password: String) {
        if (user.email.isBlank() || user.authUid.isNotBlank()) return

        val authUid = runCatching {
            auth.createUserWithEmailAndPassword(user.email, password).await().user?.uid.orEmpty()
        }.getOrDefault("")

        if (authUid.isNotBlank()) {
            repository.updateUserAuthUid(user.id, authUid)
        }
        auth.signOut()
    }

    private fun Throwable.isFirebaseAuthConfigurationIssue(): Boolean {
        val text = sequenceOf(message, localizedMessage, cause?.message)
            .filterNotNull()
            .joinToString(" ")
            .uppercase()
        return text.contains("CONFIGURATION_NOT_FOUND") ||
            text.contains("OPERATION_NOT_ALLOWED") ||
            text.contains("PASSWORD_LOGIN_DISABLED")
    }

    private fun exportReportsCsv(file: File, reports: List<BlackspotReport>): File {
        val header = "Report ID,Title,Status,Waste,Priority,Panchayat,Driver,Created,Completed\n"
        val rows = reports.joinToString("\n") { report ->
            listOf(
                report.id,
                report.title,
                report.status,
                report.wasteType,
                report.priority,
                report.panchayatName,
                report.assignedDriverName,
                report.createdAt.toString(),
                report.completedAt.toString()
            ).joinToString(",") { value -> "\"${value.replace("\"", "\"\"")}\"" }
        }
        file.writeText(header + rows)
        return file
    }

    private fun exportReportsPdf(file: File, reports: List<BlackspotReport>): File {
        val document = PdfDocument()
        val paint = Paint().apply { textSize = 12f }
        var pageNumber = 1
        var page = document.startPage(PdfDocument.PageInfo.Builder(595, 842, pageNumber).create())
        var y = 40f
        fun draw(text: String) {
            if (y > 800f) {
                document.finishPage(page)
                pageNumber += 1
                page = document.startPage(PdfDocument.PageInfo.Builder(595, 842, pageNumber).create())
                y = 40f
            }
            page.canvas.drawText(text.take(92), 32f, y, paint)
            y += 20f
        }
        draw(localizedText(R.string.pdf_reports_title))
        reports.forEach { report ->
            draw("${report.title} | ${reportStatusLabel(report.status)} | ${wasteLabel(report.wasteType)} | ${priorityLabel(report.priority)}")
            draw("${localizedText(R.string.gram_panchayat_name)}: ${report.panchayatName} | ${localizedText(R.string.driver)}: ${report.assignedDriverName.ifBlank { localizedText(R.string.unassigned) }}")
            draw(" ")
        }
        document.finishPage(page)
        FileOutputStream(file).use { document.writeTo(it) }
        document.close()
        return file
    }

    companion object {
        private const val SessionUserId = "user_id"
        private const val LanguageKey = "language"
        private const val DarkModeKey = "dark_mode"
        private const val AlertRadiusMeters = 700.0
        private const val NotificationCooldownMs = 4 * 60 * 1000L
    }

    private fun localizedText(id: Int, vararg args: Any): String {
        return LocaleManager.text(getApplication(), uiState.language, id, *args)
    }

    private fun reportStatusLabel(status: String): String {
        return localizedText(
            when (status) {
                ReportStatus.InProgress -> R.string.in_progress
                ReportStatus.Resolved -> R.string.completed
                ReportStatus.Escalated -> R.string.escalated
                else -> R.string.pending
            }
        )
    }

    private fun priorityLabel(priority: String): String {
        return localizedText(
            when (priority) {
                PriorityLevel.High -> R.string.high
                PriorityLevel.Low -> R.string.low
                else -> R.string.medium
            }
        )
    }

    private fun wasteLabel(waste: String): String {
        return localizedText(
            when (waste) {
                WasteType.Dry.label -> R.string.dry
                WasteType.Wet.label -> R.string.wet
                WasteType.Hazardous.label -> R.string.hazardous
                else -> R.string.mixed
            }
        )
    }
}
