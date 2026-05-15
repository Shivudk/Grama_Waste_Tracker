@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.grama.waste

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Assignment
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Feedback
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Recycling
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Report
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.Polyline
import com.google.maps.android.compose.rememberCameraPositionState
import com.grama.waste.data.AppNotification
import com.grama.waste.data.AppUser
import com.grama.waste.data.AdminAreaSelection
import com.grama.waste.data.AssignmentStatus
import com.grama.waste.data.BlackspotReport
import com.grama.waste.data.DriverTracking
import com.grama.waste.data.FeedbackItem
import com.grama.waste.data.PriorityLevel
import com.grama.waste.data.ReportStatus
import com.grama.waste.data.UserRole
import com.grama.waste.data.UserStatus
import com.grama.waste.data.WasteType
import com.grama.waste.data.WorkAssignment
import com.grama.waste.data.KarnatakaHierarchy
import kotlinx.coroutines.delay
import com.grama.waste.ui.theme.GramaWasteTheme
import com.grama.waste.util.DistanceUtils
import com.grama.waste.util.ImageTools
import com.grama.waste.util.LocaleManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val viewModel: GramaWasteViewModel = viewModel()
            GramaWasteTheme(darkTheme = viewModel.uiState.darkMode) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    GramWasteApp(viewModel)
                }
            }
        }
    }
}

private object Routes {
    const val Home = "home"
    const val Map = "map"
    const val Report = "report"
    const val History = "history"
    const val Guide = "guide"
    const val Complaints = "complaints"
    const val Assignments = "assignments"
    const val Feedback = "feedback"
    const val Driver = "driver"
    const val DriverResolved = "driver_resolved"
    const val DriverProgress = "driver_progress"
    const val DriverMap = "driver_map"
    const val Profile = "profile"
}

private data class Destination(
    val route: String,
    @param:StringRes val label: Int,
    val icon: ImageVector
)

@Composable
private fun GramWasteApp(viewModel: GramaWasteViewModel) {
    val state = viewModel.uiState
    val context = LocalContext.current
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    var hasLocationPermission by remember { mutableStateOf(context.hasLocationPermission()) }
    var toastedNotificationId by rememberSaveable(state.currentUser?.id) { mutableStateOf("") }

    val locationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        hasLocationPermission = result.values.any { it }
        viewModel.refreshUserLocation()
    }
    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {}

    LaunchedEffect(state.message, state.language) {
        state.message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.consumeMessage()
        }
    }

    LaunchedEffect(state.currentUser?.id) {
        if (state.currentUser != null) {
            if (!hasLocationPermission) {
                locationLauncher.launch(
                    arrayOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    )
                )
            } else {
                viewModel.refreshUserLocation()
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            ) {
                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    val latestUnreadNotification = state.notifications.firstOrNull { !it.read }
    LaunchedEffect(latestUnreadNotification?.id) {
        if (latestUnreadNotification != null && latestUnreadNotification.id != toastedNotificationId) {
            Toast.makeText(
                context,
                latestUnreadNotification.title.ifBlank { context.getString(R.string.app_name) },
                Toast.LENGTH_SHORT
            ).show()
            toastedNotificationId = latestUnreadNotification.id
        }
    }

    when {
        state.isAuthLoading -> LoadingScreen(state.language)
        state.currentUser == null -> AuthScreen(
            state = state,
            onLogin = viewModel::login,
            onRegister = viewModel::registerAccount,
            onResetPassword = viewModel::requestPasswordReset,
            snackbarHostState = snackbarHostState
        )
        else -> MainScaffold(
            state = state,
            navController = navController,
            snackbarHostState = snackbarHostState,
            hasLocationPermission = hasLocationPermission,
            onLocate = {
                if (context.hasLocationPermission()) {
                    hasLocationPermission = true
                    viewModel.refreshUserLocation()
                } else {
                    locationLauncher.launch(
                        arrayOf(
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                        )
                    )
                }
            },
            viewModel = viewModel
        )
    }
}

@Composable
private fun MainScaffold(
    state: GramaWasteUiState,
    navController: NavHostController,
    snackbarHostState: SnackbarHostState,
    hasLocationPermission: Boolean,
    onLocate: () -> Unit,
    viewModel: GramaWasteViewModel
) {
    val context = LocalContext.current
    val user = state.currentUser ?: return
    val destinations = remember(user.role) { destinationsFor(user) }
    val navEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navEntry?.destination?.route?.substringBefore("/")
    val utilityRoutes = remember { setOf(Routes.Profile, Routes.DriverMap) }

    LaunchedEffect(user.role, currentRoute) {
        if (currentRoute != null && destinations.none { it.route == currentRoute } && currentRoute !in utilityRoutes) {
            navController.navigate(Routes.Home) {
                popUpTo(0)
                launchSingleTop = true
            }
        }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = l(R.string.app_name, state.language),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = {
                        if (currentRoute == Routes.Profile) {
                            if (!navController.popBackStack()) {
                                navController.navigate(Routes.Home) { launchSingleTop = true }
                            }
                        } else {
                            navController.navigate(Routes.Profile) { launchSingleTop = true }
                        }
                    }) {
                        Icon(Icons.Rounded.AccountCircle, contentDescription = l(R.string.profile, state.language))
                    }
                },
                actions = {
                    NotificationBell(
                        notifications = state.notifications,
                        language = state.language,
                        onRead = viewModel::markNotificationRead,
                        onReadAll = viewModel::markAllNotificationsRead
                    )
                    IconButton(onClick = onLocate) {
                        Icon(Icons.Rounded.MyLocation, contentDescription = l(R.string.locate, state.language))
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            NavigationBar {
                destinations.forEach { destination ->
                    NavigationBarItem(
                        selected = currentRoute == destination.route,
                        onClick = {
                            navController.navigate(destination.route) {
                                popUpTo(Routes.Home) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(destination.icon, contentDescription = null) },
                        label = { Text(l(destination.label, state.language), maxLines = 1) }
                    )
                }
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            NavHost(navController = navController, startDestination = Routes.Home) {
                composable(Routes.Home) {
                    when {
                        user.isAdmin -> AdminDashboardScreen(state, navController, viewModel::approveDriver, viewModel::rejectDriver)
                        user.isDriver -> DriverDashboardScreen(state, hasLocationPermission, viewModel, navController)
                        else -> PeopleDashboardScreen(state, hasLocationPermission, navController)
                    }
                }
                composable(Routes.Map) {
                    PeopleMapScreen(state, hasLocationPermission)
                }
                composable(Routes.Report) {
                    ReportScreen(state, viewModel::submitBlackspot, onLocate)
                }
                composable(Routes.History) {
                    ReportHistoryScreen(state, onReReport = {
                        navController.navigate(Routes.Report)
                    })
                }
                composable(Routes.Guide) {
                    GuideScreen(state.language)
                }
                composable(Routes.Complaints) {
                    ComplaintManagementScreen(state, viewModel::escalateReport, viewModel::markReportResolved, viewModel::rejectReport)
                }
                composable(Routes.Assignments) {
                    AssignmentManagementScreen(
                        state = state,
                        hasLocationPermission = hasLocationPermission,
                        onAssign = viewModel::assignReportToDriver,
                        onReassign = viewModel::assignReportToDriver,
                        onExport = viewModel::exportReports
                    )
                }
                composable(Routes.Feedback) {
                    FeedbackScreen(state, viewModel::submitFeedback)
                }
                composable(Routes.Driver) {
                    DriverWorkScreen(state, hasLocationPermission, viewModel, navController)
                }
                composable(Routes.DriverResolved) {
                    DriverResolvedReportScreen(state, viewModel::completeAssignedWork)
                }
                composable(Routes.DriverProgress) {
                    DriverProgressScreen(state)
                }
                composable("${Routes.DriverMap}/{reportId}") { entry ->
                    val reportId = entry.arguments?.getString("reportId").orEmpty()
                    DriverNavigationMapScreen(
                        state = state,
                        reportId = reportId,
                        hasLocationPermission = hasLocationPermission,
                        onOpenNavigation = { latLng ->
                            context.openGoogleNavigation(latLng)
                        }
                    )
                }
                composable(Routes.Profile) {
                    ProfileScreen(
                        state = state,
                        onSave = viewModel::updateProfile,
                        onPassword = viewModel::changePassword,
                        onLanguage = viewModel::setLanguage,
                        onDarkMode = viewModel::toggleDarkMode,
                        onLogout = {
                            viewModel.logout()
                            navController.navigate(Routes.Home) { popUpTo(0) }
                        }
                    )
                }
            }
            AnimatedVisibility(visible = state.isBusy) {
                BusyOverlay(state.language)
            }
        }
    }
}

private fun destinationsFor(user: AppUser): List<Destination> {
    return when {
        user.isAdmin -> listOf(
            Destination(Routes.Home, R.string.nav_home, Icons.Rounded.Home),
            Destination(Routes.Complaints, R.string.nav_complaints, Icons.Rounded.Report),
            Destination(Routes.Assignments, R.string.nav_assignments, Icons.Rounded.Assignment),
            Destination(Routes.Feedback, R.string.nav_feedback, Icons.Rounded.Feedback),
            Destination(Routes.Guide, R.string.nav_guide, Icons.Rounded.Recycling)
        )
        user.isDriver -> listOf(
            Destination(Routes.Home, R.string.nav_home, Icons.Rounded.Home),
            Destination(Routes.Driver, R.string.nav_driver, Icons.Rounded.LocalShipping),
            Destination(Routes.DriverResolved, R.string.nav_resolved, Icons.Rounded.AddAPhoto),
            Destination(Routes.DriverProgress, R.string.nav_progress, Icons.Rounded.CheckCircle),
            Destination(Routes.Guide, R.string.nav_guide, Icons.Rounded.Recycling)
        )
        else -> listOf(
            Destination(Routes.Home, R.string.nav_home, Icons.Rounded.Home),
            Destination(Routes.Map, R.string.nav_map, Icons.Rounded.Map),
            Destination(Routes.Report, R.string.nav_report, Icons.Rounded.AddAPhoto),
            Destination(Routes.History, R.string.nav_history, Icons.Rounded.History),
            Destination(Routes.Guide, R.string.nav_guide, Icons.Rounded.Recycling)
        )
    }
}

@Composable
private fun LoadingScreen(language: String) {
    val alpha by rememberInfiniteTransition(label = "loading").animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "alpha"
    )
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.linearGradient(listOf(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.background))),
        contentAlignment = Alignment.Center
    ) {
        ElevatedCard(
            modifier = Modifier.padding(24.dp),
            colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f))
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = alpha)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Recycling, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary)
                }
                CircularProgressIndicator()
                Text(l(R.string.loading_title, language), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(l(R.string.loading_subtitle, language), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun AuthScreen(
    state: GramaWasteUiState,
    onLogin: (String, String) -> Unit,
    onRegister: (String, String, String, AdminAreaSelection, String, String) -> Unit,
    onResetPassword: (String) -> Unit,
    snackbarHostState: SnackbarHostState
) {
    var registerMode by rememberSaveable { mutableStateOf(false) }
    var name by rememberSaveable { mutableStateOf("") }
    var phone by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var district by rememberSaveable { mutableStateOf("") }
    var taluk by rememberSaveable { mutableStateOf("") }
    var hobli by rememberSaveable { mutableStateOf("") }
    var panchayat by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var role by rememberSaveable { mutableStateOf(UserRole.People) }
    var passwordVisible by rememberSaveable { mutableStateOf(false) }

    Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(Brush.linearGradient(listOf(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.secondaryContainer)))
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(20.dp),
                verticalArrangement = Arrangement.Center
            ) {
                item {
                    ElevatedCard(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f))
                    ) {
                        Column(
                            modifier = Modifier.padding(22.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            LogoHeader(state.language)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(!registerMode, onClick = { registerMode = false }, label = { Text(l(R.string.login, state.language)) })
                                FilterChip(registerMode, onClick = { registerMode = true }, label = { Text(l(R.string.register, state.language)) })
                            }
                            Crossfade(targetState = registerMode, label = "auth") { isRegister ->
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    if (isRegister) {
                                        AppTextField(name, { name = it }, R.string.full_name, state.language)
                                        AppTextField(email, { email = it }, R.string.email, state.language)
                                        AdminAreaPicker(
                                            district = district,
                                            taluk = taluk,
                                            hobli = hobli,
                                            gramPanchayat = panchayat,
                                            language = state.language,
                                            hierarchy = state.adminHierarchy,
                                            loading = state.isHierarchyLoading,
                                            onDistrict = {
                                                district = it
                                                taluk = ""
                                                hobli = ""
                                                panchayat = ""
                                            },
                                            onTaluk = {
                                                taluk = it
                                                hobli = ""
                                                panchayat = ""
                                            },
                                            onHobli = {
                                                hobli = it
                                                panchayat = ""
                                            },
                                            onGramPanchayat = { panchayat = it }
                                        )
                                        Text(l(R.string.account_type, state.language), style = MaterialTheme.typography.labelLarge)
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            RoleChip(UserRole.People, role, state.language) { role = it }
                                            RoleChip(UserRole.Driver, role, state.language) { role = it }
                                            RoleChip(UserRole.Admin, role, state.language) { role = it }
                                        }
                                        if (role == UserRole.Driver) {
                                            InfoCard(R.string.driver_approval_note, state.language, Icons.Rounded.Warning)
                                        }
                                    }
                                    AppTextField(phone, { phone = it }, R.string.phone_number, state.language)
                                    OutlinedTextField(
                                        value = password,
                                        onValueChange = { password = it },
                                        modifier = Modifier.fillMaxWidth(),
                                        label = { Text(l(R.string.password, state.language)) },
                                        singleLine = true,
                                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                        trailingIcon = {
                                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                                Icon(
                                                    if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                                    contentDescription = null
                                                )
                                            }
                                        }
                                    )
                                    Button(
                                        onClick = {
                                            if (isRegister) {
                                                onRegister(name, phone, email, AdminAreaSelection(district, taluk, hobli, panchayat), password, role)
                                            } else {
                                                onLogin(phone, password)
                                            }
                                        },
                                        enabled = !state.isAuthWorking,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        if (state.isAuthWorking) CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                        Spacer(Modifier.width(8.dp))
                                        Text(l(if (isRegister) R.string.create_account else R.string.login, state.language))
                                    }
                                    if (!isRegister) {
                                        TextButton(
                                            onClick = { onResetPassword(phone.ifBlank { email }) },
                                            modifier = Modifier.align(Alignment.End)
                                        ) {
                                            Text(l(R.string.forgot_password, state.language))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LogoHeader(language: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .size(86.dp)
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.tertiary))),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.Recycling, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(44.dp))
        }
        Spacer(Modifier.height(12.dp))
        Text(l(R.string.app_name, language), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text(l(R.string.welcome_subtitle, language), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun RoleChip(role: String, selected: String, language: String, onSelect: (String) -> Unit) {
    FilterChip(
        selected = role == selected,
        onClick = { onSelect(role) },
        label = { Text(roleText(role, language)) },
        leadingIcon = {
            Icon(
                when (role) {
                    UserRole.Admin -> Icons.Rounded.AdminPanelSettings
                    UserRole.Driver -> Icons.Rounded.LocalShipping
                    else -> Icons.Rounded.Home
                },
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
        }
    )
}

@Composable
private fun AdminDashboardScreen(
    state: GramaWasteUiState,
    navController: NavHostController,
    onApproveDriver: (String) -> Unit,
    onRejectDriver: (String) -> Unit
) {
    val lang = state.language
    val activeDrivers = state.users.count { it.isDriver }
    val pendingDrivers = state.users.filter { it.role == UserRole.Driver && it.status == UserStatus.Pending }
    val activeReports = state.reports.count { !isClosedReportStatus(it.status) }
    val completedReports = state.reports.count { isSolvedReportStatus(it.status) }
    val pendingComplaints = state.reports.count { isPendingReportStatus(it.status) || it.status == ReportStatus.Escalated }
    val completionPercent = percent(completedReports, state.reports.size)
    val driverPercent = percent(activeDrivers, state.users.count { it.role == UserRole.Driver }.coerceAtLeast(1))
    val collectionPercent = percent(state.assignments.count { it.status == AssignmentStatus.Completed }, state.assignments.size)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            HeroCard(
                title = l(R.string.admin_dashboard, lang),
                subtitle = state.currentUser?.panchayatName.orEmpty(),
                icon = Icons.Rounded.AdminPanelSettings
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(onClick = { navController.navigate(Routes.Assignments) }, modifier = Modifier.weight(1f)) {
                        Text(l(R.string.assign, lang))
                    }
                    OutlinedButton(onClick = { navController.navigate(Routes.Complaints) }, modifier = Modifier.weight(1f)) {
                        Text(l(R.string.nav_complaints, lang))
                    }
                }
            }
        }
        item {
            DashboardGrid(
                listOf(
                    Metric("Driver approvals", pendingDrivers.size.toString(), Icons.Rounded.AdminPanelSettings),
                    Metric(l(R.string.active_drivers, lang), activeDrivers.toString(), Icons.Rounded.LocalShipping),
                    Metric(l(R.string.active_reports, lang), activeReports.toString(), Icons.Rounded.Report),
                    Metric(l(R.string.completed_reports, lang), completedReports.toString(), Icons.Rounded.CheckCircle),
                    Metric(l(R.string.pending_complaints, lang), pendingComplaints.toString(), Icons.Rounded.Warning)
                )
            )
        }
        item {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ProgressCard(l(R.string.report_completion, lang), completionPercent, lang, Modifier.weight(1f))
                ProgressCard(l(R.string.driver_availability, lang), driverPercent, lang, Modifier.weight(1f))
                ProgressCard(l(R.string.collection_progress, lang), collectionPercent, lang, Modifier.weight(1f))
            }
        }
        item { MiniBarChart(l(R.string.weekly_report_graph, lang), weeklyBuckets(state.reports.map { it.createdAt })) }
        item { MiniBarChart(l(R.string.monthly_collection_graph, lang), monthlyBuckets(state.assignments.map { it.completedAt })) }
        item { MiniBarChart(l(R.string.driver_performance_chart, lang), driverPerformanceValues(state.assignments, state.users)) }
        item { MiniBarChart(l(R.string.complaint_resolution_graph, lang), listOf(pendingComplaints, completedReports, state.feedback.size)) }
        item { PendingDriverApprovalPanel(pendingDrivers, lang, onApproveDriver, onRejectDriver) }
        item { NotificationPanel(state.notifications, lang) }
    }
}

@Composable
private fun PeopleDashboardScreen(
    state: GramaWasteUiState,
    hasLocationPermission: Boolean,
    navController: NavHostController
) {
    val lang = state.language
    val myReports = state.reports.filter { it.reporterId == state.currentUser?.id }
    val todayCount = myReports.count { isToday(it.createdAt) }
    val rewardTotal = state.rewards.sumOf { it.amount }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            HeroCard(l(R.string.people_dashboard, lang), state.currentUser?.panchayatName.orEmpty(), Icons.Rounded.Home) {
                Button(onClick = { navController.navigate(Routes.Report) }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.AddAPhoto, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(l(R.string.submit_report, lang))
                }
            }
        }
        item {
            DashboardGrid(
                listOf(
                    Metric(l(R.string.total_reports_submitted, lang), myReports.size.toString(), Icons.Rounded.Report),
                    Metric(l(R.string.daily_report_count, lang), todayCount.toString(), Icons.Rounded.CheckCircle),
                    Metric(l(R.string.total_earned_money, lang), l(R.string.amount_inr, lang, rewardTotal), Icons.Rounded.AccountCircle)
                )
            )
        }
        item { PeopleTrackingCard(state, hasLocationPermission) }
        item {
            SectionHeader(l(R.string.report_status_tracking, lang), l(R.string.nav_history, lang)) {
                navController.navigate(Routes.History)
            }
        }
        items(myReports.take(4), key = { it.id }) { report ->
            ReportStatusCard(report, lang)
        }
        if (myReports.isEmpty()) item { EmptyCard(R.string.empty_reports, lang) }
    }
}

@Composable
private fun DriverDashboardScreen(
    state: GramaWasteUiState,
    hasLocationPermission: Boolean,
    viewModel: GramaWasteViewModel,
    navController: NavHostController
) {
    val lang = state.language
    val driverId = state.currentUser?.id.orEmpty()
    val latestDriver = state.users.firstOrNull { it.id == driverId } ?: state.currentUser
    val panchayatDrivers = state.users.filter { it.isDriver }
    val assigned = state.assignments.filter { it.driverId == driverId && it.status != AssignmentStatus.Completed }
    val assignedReportIds = assigned.map { it.reportId }.toSet()
    val directlyAssignedReports = state.reports.filter {
        it.assignedDriverId == driverId &&
            it.id !in assignedReportIds &&
            !isClosedReportStatus(it.status)
    }
    val completed = state.assignments.count { it.driverId == driverId && it.status == AssignmentStatus.Completed }
    val earnings = state.earnings.sumOf { it.tripAmount + it.incentiveAmount }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            HeroCard(l(R.string.driver_dashboard, lang), state.currentUser?.panchayatName.orEmpty(), Icons.Rounded.LocalShipping) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(onClick = viewModel::publishMyLocationAsTractor, modifier = Modifier.weight(1f)) {
                        Text(l(R.string.publish_gps, lang))
                    }
                    OutlinedButton(onClick = viewModel::publishDemoTractorPulse, modifier = Modifier.weight(1f)) {
                        Text(l(R.string.demo_pulse, lang))
                    }
                }
            }
        }
        item {
            DashboardGrid(
                listOf(
                    Metric(l(R.string.assigned_works, lang), assigned.size.toString(), Icons.Rounded.Assignment),
                    Metric(l(R.string.rides_completed, lang), completed.toString(), Icons.Rounded.CheckCircle),
                    Metric(l(R.string.earnings_summary, lang), l(R.string.amount_inr, lang, earnings), Icons.Rounded.AccountCircle),
                    Metric(l(R.string.panchayat_drivers, lang), panchayatDrivers.size.toString(), Icons.Rounded.LocalShipping),
                    Metric(l(R.string.same_panchayat_reports, lang), state.reports.size.toString(), Icons.Rounded.Report)
                )
            )
        }
        latestDriver?.let { driver ->
            item { DriverDetailsCard(driver, lang) }
        }
        item { LiveDriverTrackingMap(state.driverTracking.filter { it.driverId == driverId }, state.reports, hasLocationPermission, lang) }
        items(assigned, key = { it.id }) { assignment ->
            val report = state.reports.firstOrNull { it.id == assignment.reportId }
            AssignmentWorkCard(
                assignment = assignment,
                report = report,
                language = lang,
                onStart = { viewModel.updateAssignmentStatus(assignment.id, AssignmentStatus.InProgress) },
                onNavigate = { report?.id?.let { navController.navigate("${Routes.DriverMap}/$it") } }
            )
        }
        items(directlyAssignedReports, key = { "report_${it.id}" }) { report ->
            DriverReportOnlyCard(report, lang) {
                navController.navigate("${Routes.DriverMap}/${report.id}")
            }
        }
        if (assigned.isEmpty() && directlyAssignedReports.isEmpty()) item { EmptyCard(R.string.empty_state, lang) }
    }
}

@Composable
private fun DriverDetailsCard(driver: AppUser, language: String) {
    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(58.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.AccountCircle, contentDescription = null, modifier = Modifier.size(42.dp), tint = MaterialTheme.colorScheme.primary)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(driver.name.ifBlank { l(R.string.driver_details, language) }, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(l(R.string.active_driver_profile, language), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                }
            }
            ProfileLine(R.string.phone_number, driver.phone, language)
            ProfileLine(R.string.email, driver.email, language)
            ProfileLine(R.string.gram_panchayat_name, driver.panchayatName, language)
            ProfileLine(R.string.role, roleText(driver.role, language), language)
        }
    }
}

@Composable
private fun PendingDriverApprovalPanel(
    pendingDrivers: List<AppUser>,
    language: String,
    onApprove: (String) -> Unit,
    onReject: (String) -> Unit
) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.elevatedCardColors(
            containerColor = if (pendingDrivers.isEmpty()) {
                MaterialTheme.colorScheme.surface
            } else {
                MaterialTheme.colorScheme.tertiaryContainer
            }
        )
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column(Modifier.weight(1f)) {
                    Text("Driver approval", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text("${pendingDrivers.size} waiting for admin action", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (pendingDrivers.isEmpty()) {
                InfoCardText("No driver approvals pending", "", Icons.Rounded.CheckCircle)
            } else {
                pendingDrivers.forEach { driver ->
                    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Icon(Icons.Rounded.LocalShipping, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Column(Modifier.weight(1f)) {
                                    Text(driver.name.ifBlank { l(R.string.tractor_driver, language) }, fontWeight = FontWeight.SemiBold)
                                    Text(driver.phone, style = MaterialTheme.typography.bodySmall)
                                    Text(driver.gramPanchayat.ifBlank { driver.panchayatName }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = { onApprove(driver.id) }, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Approve driver")
                                }
                                OutlinedButton(onClick = { onReject(driver.id) }, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Rounded.Close, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Reject")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DriverReportOnlyCard(report: BlackspotReport, language: String, onNavigate: () -> Unit) {
    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(report.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(statusText(displayReportStatus(report), language) + " · " + priorityText(report.priority, language))
            Text(report.description, maxLines = 2, overflow = TextOverflow.Ellipsis)
            OutlinedButton(onClick = onNavigate, modifier = Modifier.fillMaxWidth()) {
                Text(l(R.string.open_navigation, language))
            }
        }
    }
}

@Composable
private fun PeopleMapScreen(state: GramaWasteUiState, hasLocationPermission: Boolean) {
    val lang = state.language
    val tracking = state.driverTracking
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { HeroCard(l(R.string.live_tracking, lang), l(R.string.arrival_estimate, lang), Icons.Rounded.Map) {} }
        item { LiveDriverTrackingMap(tracking, state.reports, hasLocationPermission, lang) }
        item {
            state.tractorLocation?.let { tractor ->
                val user = state.userLocation
                val vehicle = LatLng(tractor.latitude, tractor.longitude)
                val distance = user?.let { DistanceUtils.distanceMeters(it, vehicle) }
                InfoCardText(
                    title = l(R.string.vehicle_status, lang),
                    body = if (distance == null) l(if (tractor.online) R.string.online else R.string.offline, lang)
                    else "${DistanceUtils.readableDistance(distance)}"
                )
            } ?: EmptyCard(R.string.no_active_tracking, lang)
        }
    }
}

@Composable
private fun ReportScreen(
    state: GramaWasteUiState,
    onSubmit: (String, String, AdminAreaSelection, String, String, String) -> Unit,
    onLocate: () -> Unit
) {
    val lang = state.language
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var title by rememberSaveable { mutableStateOf("") }
    var details by rememberSaveable { mutableStateOf("") }
    var district by rememberSaveable { mutableStateOf(state.currentUser?.district.orEmpty()) }
    var taluk by rememberSaveable { mutableStateOf(state.currentUser?.taluk.orEmpty()) }
    var hobli by rememberSaveable { mutableStateOf(state.currentUser?.hobli.orEmpty()) }
    var panchayat by rememberSaveable { mutableStateOf(state.currentUser?.gramPanchayat?.ifBlank { state.currentUser.panchayatName }.orEmpty()) }
    var priority by rememberSaveable { mutableStateOf(PriorityLevel.Medium) }
    var waste by rememberSaveable { mutableStateOf(WasteType.Mixed.label) }
    var imageBase64 by rememberSaveable { mutableStateOf("") }
    val preview = remember(imageBase64) { ImageTools.base64ToBitmap(imageBase64)?.asImageBitmap() }
    val myReports = state.reports.filter { it.reporterId == state.currentUser?.id }
    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bitmap ->
        bitmap?.let { imageBase64 = ImageTools.bitmapToBase64(it) }
    }
    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        scope.launch {
            val bitmap = withContext(Dispatchers.IO) { ImageTools.bitmapFromUri(context, uri) }
            bitmap?.let { imageBase64 = ImageTools.bitmapToBase64(it) }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { HeroCard(l(R.string.unsolved_report, lang), l(R.string.track_complaint_status, lang), Icons.Rounded.Report) {} }
        item { AppTextField(title, { title = it }, R.string.report_title, lang) }
        item { AppTextField(details, { details = it }, R.string.details, lang, minLines = 3) }
        item {
            AdminAreaPicker(
                district = district,
                taluk = taluk,
                hobli = hobli,
                gramPanchayat = panchayat,
                language = lang,
                hierarchy = state.adminHierarchy,
                loading = state.isHierarchyLoading,
                onDistrict = {
                    district = it
                    taluk = ""
                    hobli = ""
                    panchayat = ""
                },
                onTaluk = {
                    taluk = it
                    hobli = ""
                    panchayat = ""
                },
                onHobli = {
                    hobli = it
                    panchayat = ""
                },
                onGramPanchayat = { panchayat = it }
            )
        }
        item { ChoiceSection(R.string.priority, lang, listOf(PriorityLevel.High, PriorityLevel.Medium, PriorityLevel.Low), priority, { priority = it }) { priorityText(it, lang) } }
        item { ChoiceSection(R.string.waste_model, lang, WasteType.entries.map { it.label }, waste, { waste = it }) { wasteText(it, lang) } }
        item { PhotoPickerCard(preview, lang, { cameraLauncher.launch(null) }, { galleryLauncher.launch("image/*") }) }
        item { LocationCard(state.userLocation, state.isLocating, lang, onLocate) }
        item {
            Button(
                onClick = { onSubmit(title, details, AdminAreaSelection(district, taluk, hobli, panchayat), priority, waste, imageBase64) },
                enabled = !state.isSubmitting,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (state.isSubmitting) CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(8.dp))
                Text(l(R.string.submit_report, lang))
            }
        }
        item { Text(l(R.string.complaint_tracking_card, lang), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold) }
        items(myReports.take(5), key = { it.id }) { report ->
            ReportStatusCard(report, lang)
        }
        if (myReports.isEmpty()) item { EmptyCard(R.string.empty_reports, lang) }
    }
}

@Composable
private fun ReportHistoryScreen(state: GramaWasteUiState, onReReport: () -> Unit) {
    val lang = state.language
    var statusFilter by rememberSaveable { mutableStateOf("ALL") }
    var dateFilter by rememberSaveable { mutableStateOf("ALL") }
    val reports = state.reports.filter { it.reporterId == state.currentUser?.id }
        .filter { report -> (statusFilter == "ALL" || displayReportStatus(report) == statusFilter) && dateMatches(report.createdAt, dateFilter) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { HeroCard(l(R.string.report_history, lang), l(R.string.reward_history, lang), Icons.Rounded.History) {} }
        item {
            FilterPanel(lang, statusFilter, { statusFilter = it }, dateFilter, { dateFilter = it })
        }
        items(reports, key = { it.id }) { report ->
            ReportStatusCard(report, lang, onReReport)
        }
        if (reports.isEmpty()) item { EmptyCard(R.string.empty_reports, lang) }
    }
}

@Composable
private fun AssignmentManagementScreen(
    state: GramaWasteUiState,
    hasLocationPermission: Boolean,
    onAssign: (String, String) -> Unit,
    onReassign: (String, String) -> Unit,
    onExport: (String, List<BlackspotReport>) -> Unit
) {
    val lang = state.language
    val activeDrivers = state.users.filter { it.isDriver && it.panchayatKey == state.currentUser?.panchayatKey }
    var driverFilter by rememberSaveable { mutableStateOf("ALL") }
    var statusFilter by rememberSaveable { mutableStateOf("ALL") }
    var startDate by rememberSaveable { mutableStateOf<Long?>(null) }
    var endDate by rememberSaveable { mutableStateOf<Long?>(null) }
    var startPicker by rememberSaveable { mutableStateOf(false) }
    var endPicker by rememberSaveable { mutableStateOf(false) }
    val filtered = state.reports.filter { report ->
        (driverFilter == "ALL" || report.assignedDriverId == driverFilter) &&
            (statusFilter == "ALL" || report.assignmentStatus == statusFilter || report.status == statusFilter) &&
            (startDate?.let { report.createdAt >= startOfDay(it) } ?: true) &&
            (endDate?.let { report.createdAt <= endOfDay(it) } ?: true)
    }

    if (startPicker) AppDatePickerDialog(startDate, lang, { startPicker = false }) { startDate = it; startPicker = false }
    if (endPicker) AppDatePickerDialog(endDate, lang, { endPicker = false }) { endDate = it; endPicker = false }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { HeroCard(l(R.string.assignment_management, lang), l(R.string.active_drivers_only, lang), Icons.Rounded.Assignment) {} }
        item {
            AssignmentFilters(
                lang = lang,
                activeDrivers = activeDrivers,
                driverFilter = driverFilter,
                onDriver = { driverFilter = it },
                statusFilter = statusFilter,
                onStatus = { statusFilter = it },
                startDate = startDate,
                endDate = endDate,
                onStart = { startPicker = true },
                onEnd = { endPicker = true },
                onPdf = { onExport("PDF", filtered) },
                onExcel = { onExport("Excel", filtered) }
            )
        }
        item { LiveDriverTrackingMap(state.driverTracking, state.reports, hasLocationPermission, lang) }
        items(filtered, key = { it.id }) { report ->
            AssignmentReportCard(report, activeDrivers, lang, onAssign, onReassign)
        }
        if (filtered.isEmpty()) item { EmptyCard(R.string.empty_reports, lang) }
    }
}

@Composable
private fun ComplaintManagementScreen(
    state: GramaWasteUiState,
    onEscalate: (String, String) -> Unit,
    onResolve: (String, String) -> Unit,
    onReject: (String, String) -> Unit
) {
    val lang = state.language
    var priority by rememberSaveable { mutableStateOf("ALL") }
    val reports = state.reports.filter { !isClosedReportStatus(it.status) && (priority == "ALL" || it.priority == priority) }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { HeroCard(l(R.string.complaint_management, lang), l(R.string.attach_comments, lang), Icons.Rounded.Warning) {} }
        item {
            ChoiceSection(R.string.priority, lang, listOf("ALL", PriorityLevel.High, PriorityLevel.Medium, PriorityLevel.Low), priority, { priority = it }) {
                if (it == "ALL") l(R.string.all, lang) else priorityText(it, lang)
            }
        }
        items(reports, key = { it.id }) { report ->
            ComplaintCard(report, lang, onEscalate, onResolve, onReject)
        }
        if (reports.isEmpty()) item { EmptyCard(R.string.empty_reports, lang) }
    }
}

@Composable
private fun FeedbackScreen(
    state: GramaWasteUiState,
    onSubmit: (String, Int, String, String) -> Unit
) {
    val lang = state.language
    var search by rememberSaveable { mutableStateOf("") }
    var message by rememberSaveable { mutableStateOf("") }
    var rating by rememberSaveable { mutableStateOf(5) }
    val feedback = state.feedback.filter {
        search.isBlank() || it.message.contains(search, true) || it.fromName.contains(search, true)
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { HeroCard(l(R.string.feedback_management, lang), l(R.string.rating, lang), Icons.Rounded.Feedback) {} }
        if (state.currentUser?.isAdmin != true) {
            item {
                OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        AppTextField(message, { message = it }, R.string.complaint_reason, lang, minLines = 3)
                        ChoiceSection(R.string.rating, lang, (1..5).map { it.toString() }, rating.toString(), { rating = it.toInt() }) { it }
                        Button(onClick = { onSubmit(message, rating, "", "") }, modifier = Modifier.fillMaxWidth()) {
                            Text(l(R.string.submit_feedback, lang))
                        }
                    }
                }
            }
        }
        item {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(l(R.string.search_feedback, lang)) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true
            )
        }
        items(feedback, key = { it.id }) { item -> FeedbackCard(item, lang) }
        if (feedback.isEmpty()) item { EmptyCard(R.string.empty_feedback, lang) }
    }
}

@Composable
private fun DriverWorkScreen(
    state: GramaWasteUiState,
    hasLocationPermission: Boolean,
    viewModel: GramaWasteViewModel,
    navController: NavHostController
) {
    DriverDashboardScreen(state, hasLocationPermission, viewModel, navController)
}

@Composable
private fun DriverResolvedReportScreen(
    state: GramaWasteUiState,
    onComplete: (String, String, String) -> Unit
) {
    val lang = state.language
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedReportId by rememberSaveable { mutableStateOf("") }
    var notes by rememberSaveable { mutableStateOf("") }
    var imageBase64 by rememberSaveable { mutableStateOf("") }
    val preview = remember(imageBase64) { ImageTools.base64ToBitmap(imageBase64)?.asImageBitmap() }
    val assignments = state.assignments.filter { it.driverId == state.currentUser?.id && it.status != AssignmentStatus.Completed }
    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        scope.launch {
            val bitmap = withContext(Dispatchers.IO) { ImageTools.bitmapFromUri(context, uri) }
            bitmap?.let { imageBase64 = ImageTools.bitmapToBase64(it) }
        }
    }
    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bitmap ->
        bitmap?.let { imageBase64 = ImageTools.bitmapToBase64(it) }
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { HeroCard(l(R.string.driver_resolved_report, lang), l(R.string.before_after_upload, lang), Icons.Rounded.AddAPhoto) {} }
        item {
            ChoiceSection(R.string.assigned_works, lang, assignments.map { it.reportId }, selectedReportId, { selectedReportId = it }) { id ->
                state.reports.firstOrNull { it.id == id }?.title ?: id
            }
        }
        item { PhotoPickerCard(preview, lang, { cameraLauncher.launch(null) }, { galleryLauncher.launch("image/*") }) }
        item { AppTextField(notes, { notes = it }, R.string.work_notes, lang, minLines = 3) }
        item {
            Button(onClick = { onComplete(selectedReportId, imageBase64, notes) }, modifier = Modifier.fillMaxWidth()) {
                Text(l(R.string.submit_completed_work, lang))
            }
        }
    }
}

@Composable
private fun DriverProgressScreen(state: GramaWasteUiState) {
    val lang = state.language
    val completed = state.assignments.count { it.driverId == state.currentUser?.id && it.status == AssignmentStatus.Completed }
    val assigned = state.assignments.count { it.driverId == state.currentUser?.id }
    val earnings = state.earnings.sumOf { it.tripAmount + it.incentiveAmount }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { HeroCard(l(R.string.daily_work_progress, lang), l(R.string.incentive_history, lang), Icons.Rounded.CheckCircle) {} }
        item {
            DashboardGrid(
                listOf(
                    Metric(l(R.string.rides_completed, lang), completed.toString(), Icons.Rounded.Route),
                    Metric(l(R.string.assigned_works, lang), assigned.toString(), Icons.Rounded.Assignment),
                    Metric(l(R.string.monthly_salary_payout, lang), "₹$earnings", Icons.Rounded.AccountCircle)
                )
            )
        }
        item { MiniBarChart(l(R.string.monthly_salary_payout, lang), state.earnings.map { it.tripAmount + it.incentiveAmount }) }
        item { MiniBarChart(l(R.string.incentive_history, lang), state.earnings.map { it.incentiveAmount }) }
    }
}

@Composable
private fun DriverNavigationMapScreen(
    state: GramaWasteUiState,
    reportId: String,
    hasLocationPermission: Boolean,
    onOpenNavigation: (LatLng) -> Unit
) {
    val lang = state.language
    val report = state.reports.firstOrNull { it.id == reportId }
    val destination = report?.let { LatLng(it.latitude, it.longitude) } ?: DefaultVillageLocation
    val origin = state.userLocation ?: state.driverTracking.firstOrNull { it.driverId == state.currentUser?.id }?.let {
        LatLng(it.latitude, it.longitude)
    }
    val points = listOfNotNull(origin, destination)
    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(origin ?: destination, 14f)
    }
    LaunchedEffect(origin, destination) {
        runCatching { cameraPositionState.animate(CameraUpdateFactory.newLatLngZoom(origin ?: destination, 14f)) }
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { HeroCard(l(R.string.route_to_destination, lang), report?.title.orEmpty(), Icons.Rounded.Route) {} }
        item {
            OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                GoogleMap(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(420.dp),
                    cameraPositionState = cameraPositionState,
                    properties = MapProperties(isMyLocationEnabled = hasLocationPermission),
                    uiSettings = MapUiSettings(myLocationButtonEnabled = hasLocationPermission, zoomControlsEnabled = false)
                ) {
                    origin?.let { Marker(MarkerState(it), title = l(R.string.driver, lang)) }
                    Marker(MarkerState(destination), title = report?.title ?: l(R.string.report_title, lang))
                    if (points.size == 2) Polyline(points = points, color = MaterialTheme.colorScheme.primary, width = 8f)
                }
            }
        }
        item {
            Button(onClick = { onOpenNavigation(destination) }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Rounded.Route, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(l(R.string.open_navigation, lang))
            }
        }
    }
}

@Composable
private fun GuideScreen(language: String) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { HeroCard(l(R.string.guide_title, language), l(R.string.guide_subtitle, language), Icons.Rounded.Recycling) {} }
        item { GuideCard(Icons.Rounded.Recycling, R.string.guide_dry_title, R.string.guide_dry_body, language, MaterialTheme.colorScheme.secondaryContainer) }
        item { GuideCard(Icons.Rounded.CheckCircle, R.string.guide_wet_title, R.string.guide_wet_body, language, MaterialTheme.colorScheme.primaryContainer) }
        item { GuideCard(Icons.Rounded.Warning, R.string.guide_hazard_title, R.string.guide_hazard_body, language, MaterialTheme.colorScheme.tertiaryContainer) }
        item {
            OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(l(R.string.guide_checklist, language), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    GuideLine(R.string.guide_check_1, language)
                    GuideLine(R.string.guide_check_2, language)
                    GuideLine(R.string.guide_check_3, language)
                }
            }
        }
    }
}

@Composable
private fun ProfileScreen(
    state: GramaWasteUiState,
    onSave: (String, String, AdminAreaSelection) -> Unit,
    onPassword: (String) -> Unit,
    onLanguage: (String) -> Unit,
    onDarkMode: () -> Unit,
    onLogout: () -> Unit
) {
    val lang = state.language
    val user = state.currentUser ?: return
    var name by rememberSaveable(user.id) { mutableStateOf(user.name) }
    var email by rememberSaveable(user.id) { mutableStateOf(user.email) }
    var district by rememberSaveable(user.id) { mutableStateOf(user.district) }
    var taluk by rememberSaveable(user.id) { mutableStateOf(user.taluk) }
    var hobli by rememberSaveable(user.id) { mutableStateOf(user.hobli) }
    var panchayat by rememberSaveable(user.id) { mutableStateOf(user.gramPanchayat.ifBlank { user.panchayatName }) }
    var newPassword by rememberSaveable { mutableStateOf("") }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            HeroCard(l(R.string.profile, lang), roleText(user.role, lang), Icons.Rounded.AccountCircle) {}
        }
        item {
            OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(
                        modifier = Modifier
                            .size(86.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.AccountCircle, contentDescription = null, modifier = Modifier.size(64.dp), tint = MaterialTheme.colorScheme.primary)
                    }
                    AppTextField(name, { name = it }, R.string.full_name, lang)
                    AppTextField(email, { email = it }, R.string.email, lang)
                    AdminAreaPicker(
                        district = district,
                        taluk = taluk,
                        hobli = hobli,
                        gramPanchayat = panchayat,
                        language = lang,
                        hierarchy = state.adminHierarchy,
                        loading = state.isHierarchyLoading,
                        onDistrict = {
                            district = it
                            taluk = ""
                            hobli = ""
                            panchayat = ""
                        },
                        onTaluk = {
                            taluk = it
                            hobli = ""
                            panchayat = ""
                        },
                        onHobli = {
                            hobli = it
                            panchayat = ""
                        },
                        onGramPanchayat = { panchayat = it }
                    )
                    ProfileLine(R.string.phone_number, user.phone, lang)
                    ProfileLine(R.string.role, roleText(user.role, lang), lang)
                    ProfileLine(R.string.joining_date, formatDateTime(user.createdAt), lang)
                    Button(onClick = { onSave(name, email, AdminAreaSelection(district, taluk, hobli, panchayat)) }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Rounded.Save, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(l(R.string.save_profile, lang))
                    }
                }
            }
        }
        item {
            OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(l(R.string.language_preference, lang), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(state.language == "en", onClick = { onLanguage("en") }, label = { Text(l(R.string.english, lang)) })
                        FilterChip(state.language == "kn", onClick = { onLanguage("kn") }, label = { Text(l(R.string.kannada, lang)) })
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.DarkMode, contentDescription = null)
                            Text(l(R.string.dark_mode, lang))
                        }
                        Switch(checked = state.darkMode, onCheckedChange = { onDarkMode() })
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Notifications, contentDescription = null)
                        Text(l(R.string.label_value_format, lang, l(R.string.notification_settings, lang), l(R.string.enabled, lang)))
                    }
                }
            }
        }
        item {
            OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    AppTextField(newPassword, { newPassword = it }, R.string.change_password, lang, visualTransformation = PasswordVisualTransformation())
                    Button(onClick = { onPassword(newPassword) }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Rounded.Lock, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(l(R.string.change_password, lang))
                    }
                    OutlinedButton(onClick = onLogout, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Rounded.Logout, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(l(R.string.logout, lang))
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroCard(title: String, subtitle: String, icon: ImageVector, content: @Composable ColumnScope.() -> Unit) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.elevatedCardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 6.dp)
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.linearGradient(
                        listOf(
                            MaterialTheme.colorScheme.primaryContainer,
                            MaterialTheme.colorScheme.secondaryContainer,
                            MaterialTheme.colorScheme.tertiaryContainer
                        )
                    )
                )
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Box(
                    modifier = Modifier
                        .size(58.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.82f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    if (subtitle.isNotBlank()) {
                        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            content()
        }
    }
}

private data class Metric(val title: String, val value: String, val icon: ImageVector)

@Composable
private fun DashboardGrid(metrics: List<Metric>) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        metrics.forEach { metric ->
            MetricCard(metric, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun MetricCard(metric: Metric, modifier: Modifier = Modifier) {
    ElevatedCard(
        modifier = modifier,
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 3.dp)
    ) {
        Column(
            Modifier
                .background(Brush.verticalGradient(listOf(MaterialTheme.colorScheme.surface, MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(metric.icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(21.dp))
            }
            Text(metric.title, style = MaterialTheme.typography.labelLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(metric.value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun ProgressCard(title: String, percent: Int, language: String, modifier: Modifier = Modifier) {
    OutlinedCard(modifier = modifier) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(78.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.tertiary))),
                contentAlignment = Alignment.Center
            ) {
                Text(l(R.string.percent_format, language, percent), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimary)
            }
            Text(title, style = MaterialTheme.typography.labelLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun MiniBarChart(title: String, values: List<Int>) {
    val safe = values.ifEmpty { listOf(0, 0, 0, 0) }
    val max = safe.maxOrNull()?.coerceAtLeast(1) ?: 1
    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                safe.takeLast(8).forEach { value ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height((24 + value * 90 / max).dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Brush.verticalGradient(listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.tertiary)))
                    )
                }
            }
        }
    }
}

@Composable
private fun NotificationPanel(notifications: List<AppNotification>, language: String) {
    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Rounded.Notifications, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(l(R.string.realtime_notifications, language), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            }
            notifications.take(5).forEach { notification ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(if (notification.read) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.primary)
                    )
                    Column(Modifier.weight(1f)) {
                        Text(notification.title, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.SemiBold)
                        if (notification.body.isNotBlank()) {
                            Text(notification.body, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
            if (notifications.isEmpty()) Text(l(R.string.no_notifications, language))
        }
    }
}

@Composable
private fun NotificationBell(
    notifications: List<AppNotification>,
    language: String,
    onRead: (String) -> Unit,
    onReadAll: () -> Unit
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val unreadCount = notifications.count { !it.read }
    Box {
        IconButton(onClick = { expanded = !expanded }) {
            BadgedBox(
                badge = {
                    if (unreadCount > 0) {
                        Badge { Text(unreadCount.coerceAtMost(99).toString()) }
                    }
                }
            ) {
                Icon(Icons.Rounded.Notifications, contentDescription = l(R.string.notification_center, language))
            }
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = {
                    Column {
                        Text(l(R.string.notification_center, language), fontWeight = FontWeight.SemiBold)
                        Text(l(R.string.unread_notifications, language, unreadCount), style = MaterialTheme.typography.bodySmall)
                    }
                },
                onClick = {
                    onReadAll()
                    expanded = false
                }
            )
            HorizontalDivider()
            if (notifications.isEmpty()) {
                DropdownMenuItem(text = { Text(l(R.string.no_notifications, language)) }, onClick = { expanded = false })
            } else {
                notifications.take(6).forEach { notification ->
                    DropdownMenuItem(
                        text = {
                            Column {
                                Text(
                                    notification.title.ifBlank { l(R.string.app_name, language) },
                                    fontWeight = if (notification.read) FontWeight.Normal else FontWeight.SemiBold
                                )
                                if (notification.body.isNotBlank()) {
                                    Text(notification.body, maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        },
                        onClick = {
                            onRead(notification.id)
                            expanded = false
                        }
                    )
                }
                HorizontalDivider()
                DropdownMenuItem(
                    text = { Text(l(R.string.mark_all_read, language)) },
                    onClick = {
                        onReadAll()
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
private fun PeopleTrackingCard(state: GramaWasteUiState, hasLocationPermission: Boolean) {
    LiveDriverTrackingMap(state.driverTracking, state.reports, hasLocationPermission, state.language)
}

@Composable
private fun LiveDriverTrackingMap(
    tracking: List<DriverTracking>,
    reports: List<BlackspotReport>,
    hasLocationPermission: Boolean,
    language: String
) {
    val target = tracking.firstOrNull()?.let { LatLng(it.latitude, it.longitude) }
        ?: reports.firstOrNull()?.let { LatLng(it.latitude, it.longitude) }
        ?: DefaultVillageLocation
    val cameraState = rememberCameraPositionState { position = CameraPosition.fromLatLngZoom(target, 13f) }
    LaunchedEffect(target) {
        runCatching { cameraState.animate(CameraUpdateFactory.newLatLngZoom(target, 13f)) }
    }
    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
        Column {
            GoogleMap(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(270.dp),
                cameraPositionState = cameraState,
                properties = MapProperties(isMyLocationEnabled = hasLocationPermission),
                uiSettings = MapUiSettings(myLocationButtonEnabled = hasLocationPermission, zoomControlsEnabled = false)
            ) {
                tracking.forEach { driver ->
                    val position = LatLng(driver.latitude, driver.longitude)
                    Marker(MarkerState(position), title = driver.driverName, snippet = if (driver.online) l(R.string.online, language) else l(R.string.offline, language))
                    if (driver.routePath.size > 1) {
                        Polyline(
                            points = driver.routePath.map { LatLng(it.latitude, it.longitude) },
                            color = MaterialTheme.colorScheme.primary,
                            width = 6f
                        )
                    }
                }
                reports.filter { it.status != ReportStatus.Resolved }.forEach { report ->
                    Marker(MarkerState(LatLng(report.latitude, report.longitude)), title = report.title, snippet = priorityText(report.priority, language))
                }
            }
            FlowRow(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (tracking.isEmpty()) {
                    AssistChip(onClick = {}, label = { Text(l(R.string.no_active_tracking, language)) })
                } else {
                    tracking.forEach {
                        AssistChip(onClick = {}, label = { Text(it.driverName + " · " + if (it.online) l(R.string.online, language) else l(R.string.offline, language)) })
                    }
                }
            }
        }
    }
}

@Composable
private fun AssignmentFilters(
    lang: String,
    activeDrivers: List<AppUser>,
    driverFilter: String,
    onDriver: (String) -> Unit,
    statusFilter: String,
    onStatus: (String) -> Unit,
    startDate: Long?,
    endDate: Long?,
    onStart: () -> Unit,
    onEnd: () -> Unit,
    onPdf: () -> Unit,
    onExcel: () -> Unit
) {
    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(l(R.string.filters, lang), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            ChoiceSection(R.string.status, lang, listOf("ALL", AssignmentStatus.Pending, AssignmentStatus.InProgress, AssignmentStatus.Completed), statusFilter, onStatus) {
                if (it == "ALL") l(R.string.all, lang) else assignmentStatusText(it, lang)
            }
            ChoiceSection(R.string.driver, lang, listOf("ALL") + activeDrivers.map { it.id }, driverFilter, onDriver) { id ->
                if (id == "ALL") l(R.string.all, lang) else activeDrivers.firstOrNull { it.id == id }?.name ?: id
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onStart, modifier = Modifier.weight(1f)) {
                    Text(startDate?.let { formatShortDate(it) } ?: l(R.string.start_date, lang))
                }
                OutlinedButton(onClick = onEnd, modifier = Modifier.weight(1f)) {
                    Text(endDate?.let { formatShortDate(it) } ?: l(R.string.end_date, lang))
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onPdf, modifier = Modifier.weight(1f)) { Text(l(R.string.export_pdf, lang)) }
                OutlinedButton(onClick = onExcel, modifier = Modifier.weight(1f)) { Text(l(R.string.export_excel, lang)) }
            }
        }
    }
}

@Composable
private fun FilterPanel(
    lang: String,
    statusFilter: String,
    onStatus: (String) -> Unit,
    dateFilter: String,
    onDate: (String) -> Unit
) {
    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            ChoiceSection(
                R.string.status,
                lang,
                listOf("ALL", ReportStatus.Pending, ReportStatus.Assigned, ReportStatus.InProgress, ReportStatus.Solved, ReportStatus.Rejected),
                statusFilter,
                onStatus
            ) {
                if (it == "ALL") l(R.string.all, lang) else statusText(it, lang)
            }
            ChoiceSection(R.string.date, lang, listOf("ALL", "TODAY", "WEEK", "OLDER"), dateFilter, onDate) {
                when (it) {
                    "TODAY" -> l(R.string.today, lang)
                    "WEEK" -> l(R.string.last_7_days, lang)
                    "OLDER" -> l(R.string.older, lang)
                    else -> l(R.string.all, lang)
                }
            }
        }
    }
}

@Composable
private fun AssignmentReportCard(
    report: BlackspotReport,
    activeDrivers: List<AppUser>,
    language: String,
    onAssign: (String, String) -> Unit,
    onReassign: (String, String) -> Unit
) {
    var selectedDriver by rememberSaveable(report.id) { mutableStateOf(report.assignedDriverId) }
    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(report.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(statusText(report.status, language) + " · " + assignmentStatusText(report.assignmentStatus, language) + " · " + priorityText(report.priority, language))
            ChoiceSection(R.string.driver, language, activeDrivers.map { it.id }, selectedDriver, { selectedDriver = it }) { id ->
                activeDrivers.firstOrNull { it.id == id }?.name ?: id
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { onAssign(report.id, selectedDriver) }, enabled = selectedDriver.isNotBlank(), modifier = Modifier.weight(1f)) {
                    Text(l(R.string.assign, language))
                }
                OutlinedButton(onClick = { onReassign(report.id, selectedDriver) }, enabled = selectedDriver.isNotBlank(), modifier = Modifier.weight(1f)) {
                    Text(l(R.string.reassign, language))
                }
            }
        }
    }
}

@Composable
private fun AssignmentWorkCard(
    assignment: WorkAssignment,
    report: BlackspotReport?,
    language: String,
    onStart: () -> Unit,
    onNavigate: () -> Unit
) {
    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(report?.title.orEmpty().ifBlank { assignment.reportId }, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(priorityText(assignment.priority, language) + " · " + assignmentStatusText(assignment.status, language))
            Text(report?.description.orEmpty(), maxLines = 2, overflow = TextOverflow.Ellipsis)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (assignment.status == AssignmentStatus.Pending) {
                    Button(onClick = onStart, modifier = Modifier.weight(1f)) { Text(l(R.string.accept_start, language)) }
                }
                OutlinedButton(onClick = onNavigate, modifier = Modifier.weight(1f)) { Text(l(R.string.open_navigation, language)) }
            }
        }
    }
}

@Composable
private fun ComplaintCard(
    report: BlackspotReport,
    language: String,
    onEscalate: (String, String) -> Unit,
    onResolve: (String, String) -> Unit,
    onReject: (String, String) -> Unit
) {
    var adminComment by rememberSaveable(report.id) { mutableStateOf("") }
    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(report.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(priorityText(report.priority, language) + " · " + statusText(displayReportStatus(report), language))
            Text(report.description, maxLines = 3, overflow = TextOverflow.Ellipsis)
            if (report.assignedDriverName.isNotBlank()) {
                ProfileLine(R.string.assigned_driver, report.assignedDriverName, language)
            }
            AppTextField(adminComment, { adminComment = it }, R.string.admin_comments, language, minLines = 2)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { onEscalate(report.id, adminComment) }, modifier = Modifier.weight(1f)) { Text(l(R.string.escalate, language)) }
                OutlinedButton(onClick = { onResolve(report.id, adminComment) }, modifier = Modifier.weight(1f)) { Text(l(R.string.complete, language)) }
            }
            OutlinedButton(onClick = { onReject(report.id, adminComment) }, modifier = Modifier.fillMaxWidth()) {
                Text(l(R.string.reject, language))
            }
        }
    }
}

@Composable
private fun ComplaintTimeline(report: BlackspotReport, language: String) {
    val current = displayReportStatus(report)
    val steps = listOf(
        ReportStatus.Pending,
        ReportStatus.Assigned,
        ReportStatus.InProgress,
        if (current == ReportStatus.Rejected) ReportStatus.Rejected else ReportStatus.Solved
    )
    val currentIndex = steps.indexOf(current).takeIf { it >= 0 } ?: when {
        isSolvedReportStatus(current) -> steps.lastIndex
        current == ReportStatus.Open -> 0
        current == ReportStatus.Escalated -> 1
        else -> 0
    }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        steps.forEachIndexed { index, status ->
            val active = index <= currentIndex
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                if (active) Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(14.dp))
            }
            if (index < steps.lastIndex) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(3.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (index < currentIndex) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                )
            }
        }
    }
    Text(statusText(current, language), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
}

@Composable
private fun ReportStatusCard(report: BlackspotReport, language: String, onReReport: (() -> Unit)? = null) {
    var expanded by rememberSaveable(report.id) { mutableStateOf(false) }
    val image = remember(report.imageBase64) { ImageTools.base64ToBitmap(report.imageBase64)?.asImageBitmap() }
    val proofImage = remember(report.afterImageBase64) { ImageTools.base64ToBitmap(report.afterImageBase64)?.asImageBitmap() }
    val currentStatus = displayReportStatus(report)
    OutlinedCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded }
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                image?.let {
                    Image(it, contentDescription = null, modifier = Modifier.size(74.dp).clip(RoundedCornerShape(16.dp)), contentScale = ContentScale.Crop)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(report.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(statusText(currentStatus, language) + " · " + statusDescription(currentStatus, language))
                    Text(if (expanded) l(R.string.tap_close_details, language) else l(R.string.tap_open_details, language), color = MaterialTheme.colorScheme.primary)
                }
            }
            ComplaintTimeline(report, language)
            if (expanded) {
                when (currentStatus) {
                    ReportStatus.Pending, ReportStatus.Open -> InfoCardText(l(R.string.waiting_status, language), l(R.string.status_pending_desc, language), Icons.Rounded.Refresh)
                    ReportStatus.Assigned, ReportStatus.InProgress -> {
                        ProfileLine(R.string.worker_assigned_details, report.assignedDriverName.ifBlank { l(R.string.pending, language) }, language)
                        if (report.assignmentId.isNotBlank()) ProfileLine(R.string.assigned_works, report.assignmentId, language)
                    }
                    ReportStatus.Solved, ReportStatus.Resolved -> {
                        ProfileLine(R.string.solved_on, formatDateTime(report.completedAt).ifBlank { l(R.string.not_available, language) }, language)
                        if (proofImage != null) {
                            Text(l(R.string.proof_image, language), style = MaterialTheme.typography.labelLarge)
                            Image(proofImage, contentDescription = null, modifier = Modifier.fillMaxWidth().height(160.dp).clip(RoundedCornerShape(16.dp)), contentScale = ContentScale.Crop)
                        }
                    }
                    ReportStatus.Rejected -> {
                        ProfileLine(R.string.rejected_reason, report.rejectionReason.ifBlank { report.comments }, language)
                    }
                }
                ProfileLine(R.string.assigned_driver, report.assignedDriverName.ifBlank { l(R.string.pending, language) }, language)
                val created = formatDateTime(report.createdAt).ifBlank { l(R.string.not_available, language) }
                val endTime = report.completedAt.takeIf { it > 0L } ?: report.rejectedAt
                val completed = formatDateTime(endTime).ifBlank { l(R.string.not_available, language) }
                ProfileLine(R.string.report_timeline, l(R.string.timeline_format, language, created, completed), language)
                ProfileLine(R.string.rewards_earned, l(R.string.amount_inr, language, 100), language)
                onReReport?.let {
                    OutlinedButton(onClick = it, modifier = Modifier.fillMaxWidth()) {
                        Text(l(R.string.re_report, language))
                    }
                }
            }
        }
    }
}

@Composable
private fun FeedbackCard(item: FeedbackItem, language: String) {
    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(item.fromName.ifBlank { l(R.string.feedback_management, language) }, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(l(R.string.rating, language) + ": ${item.rating}/5")
            Text(item.message)
        }
    }
}

@Composable
private fun GuideCard(icon: ImageVector, title: Int, body: Int, language: String, color: Color) {
    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.outlinedCardColors(containerColor = color)
    ) {
        Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(42.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(l(title, language), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(l(body, language), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun GuideLine(text: Int, language: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        Text(l(text, language), modifier = Modifier.weight(1f))
    }
}

@Composable
private fun PhotoPickerCard(preview: ImageBitmap?, language: String, onCamera: () -> Unit, onGallery: () -> Unit) {
    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (preview != null) {
                Image(preview, contentDescription = null, modifier = Modifier.fillMaxWidth().height(190.dp).clip(RoundedCornerShape(18.dp)), contentScale = ContentScale.Crop)
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Rounded.AddAPhoto, contentDescription = null, modifier = Modifier.size(42.dp))
                        Text(l(R.string.add_photo, language))
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = onCamera, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.PhotoCamera, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(l(R.string.camera, language))
                }
                OutlinedButton(onClick = onGallery, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.UploadFile, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(l(R.string.gallery, language))
                }
            }
        }
    }
}

@Composable
private fun LocationCard(location: LatLng?, locating: Boolean, language: String, onLocate: () -> Unit) {
    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(Icons.Rounded.MyLocation, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Column(modifier = Modifier.weight(1f)) {
                Text(l(if (location == null) R.string.gps_needed else R.string.gps_attached, language), fontWeight = FontWeight.SemiBold)
                Text(location?.let { "%.5f, %.5f".format(it.latitude, it.longitude) } ?: l(R.string.locate, language), style = MaterialTheme.typography.bodySmall)
            }
            TextButton(onClick = onLocate, enabled = !locating) { Text(if (locating) l(R.string.please_wait, language) else l(R.string.locate, language)) }
        }
    }
}

@Composable
private fun AppTextField(
    value: String,
    onValue: (String) -> Unit,
    @StringRes label: Int,
    language: String,
    minLines: Int = 1,
    visualTransformation: VisualTransformation = VisualTransformation.None
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValue,
        modifier = Modifier.fillMaxWidth(),
        label = { Text(l(label, language)) },
        minLines = minLines,
        visualTransformation = visualTransformation
    )
}

@Composable
private fun AdminAreaPicker(
    district: String,
    taluk: String,
    hobli: String,
    gramPanchayat: String,
    language: String,
    hierarchy: KarnatakaHierarchy,
    loading: Boolean,
    onDistrict: (String) -> Unit,
    onTaluk: (String) -> Unit,
    onHobli: (String) -> Unit,
    onGramPanchayat: (String) -> Unit
) {
    val districts = remember(hierarchy) { hierarchy.districtNames() }
    val taluks = remember(hierarchy, district) { hierarchy.talukNames(district) }
    val hoblis = remember(hierarchy, district, taluk) { hierarchy.hobliNames(district, taluk) }
    val gramPanchayats = remember(hierarchy, district, taluk, hobli) { hierarchy.gramPanchayatNames(district, taluk, hobli) }
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Map, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                }
                Column(Modifier.weight(1f)) {
                    Text(l(R.string.admin_hierarchy, language), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text("District -> Taluk -> Hobli -> Gram Panchayat", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    "1 ${l(R.string.district, language)}" to district,
                    "2 ${l(R.string.taluk, language)}" to taluk,
                    "3 ${l(R.string.hobli, language)}" to hobli,
                    "4 ${l(R.string.gram_panchayat_name, language)}" to gramPanchayat
                ).forEach { (label, selected) ->
                    AssistChip(
                        onClick = {},
                        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        leadingIcon = {
                            Icon(
                                if (selected.isBlank()) Icons.Rounded.Warning else Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    )
                }
            }
            SearchableDropdownField(
                value = district,
                onValue = onDistrict,
                options = districts,
                label = l(R.string.district, language),
                enabled = true,
                loading = loading
            )
            SearchableDropdownField(
                value = taluk,
                onValue = onTaluk,
                options = taluks,
                label = l(R.string.taluk, language),
                enabled = district.isNotBlank(),
                loading = loading
            )
            SearchableDropdownField(
                value = hobli,
                onValue = onHobli,
                options = hoblis,
                label = l(R.string.hobli, language),
                enabled = taluk.isNotBlank(),
                loading = loading
            )
            SearchableDropdownField(
                value = gramPanchayat,
                onValue = onGramPanchayat,
                options = gramPanchayats,
                label = l(R.string.gram_panchayat_name, language),
                enabled = hobli.isNotBlank(),
                loading = loading
            )
        }
    }
}

@Composable
private fun SearchableDropdownField(
    value: String,
    onValue: (String) -> Unit,
    options: List<String>,
    label: String,
    enabled: Boolean,
    loading: Boolean
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    var debouncedValue by rememberSaveable { mutableStateOf(value) }
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    LaunchedEffect(isFocused, enabled, options) {
        if (isFocused && enabled && options.isNotEmpty()) expanded = true
    }
    LaunchedEffect(value) {
        delay(180)
        debouncedValue = value
    }
    val matches = remember(debouncedValue, options) {
        val query = debouncedValue.trim().lowercase()
        options.filter { option ->
            query.isBlank() || option.lowercase().contains(query)
        }.take(20)
    }
    Box(modifier = Modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = value,
            onValueChange = {
                onValue(it)
                expanded = true
            },
            interactionSource = interactionSource,
            enabled = enabled,
            modifier = Modifier.fillMaxWidth(),
            label = { Text(label) },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            trailingIcon = {
                if (loading) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                }
            },
            singleLine = true
        )
        DropdownMenu(
            expanded = enabled && expanded && (matches.isNotEmpty() || value.isNotBlank()),
            onDismissRequest = { expanded = false },
            modifier = Modifier.fillMaxWidth()
        ) {
            if (matches.isEmpty()) {
                DropdownMenuItem(
                    text = { Text(if (loading) "Loading..." else "No matches") },
                    onClick = { expanded = false }
                )
            } else {
                matches.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(option) },
                        onClick = {
                            onValue(option)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ChoiceSection(
    @StringRes title: Int,
    language: String,
    values: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
    label: @Composable (String) -> String
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(l(title, language), style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            values.forEach { value ->
                FilterChip(selected = selected == value, onClick = { onSelect(value) }, label = { Text(label(value)) })
            }
        }
    }
}

@Composable
private fun InfoCard(@StringRes message: Int, language: String, icon: ImageVector) {
    InfoCardText(title = l(message, language), body = "", icon = icon)
}

@Composable
private fun InfoCardText(title: String, body: String, icon: ImageVector = Icons.Rounded.Notifications) {
    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.SemiBold)
                if (body.isNotBlank()) Text(body, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String, action: String, onAction: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        TextButton(onClick = onAction) { Text(action) }
    }
}

@Composable
private fun EmptyCard(@StringRes text: Int, language: String) {
    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(Icons.Rounded.Recycling, contentDescription = null, modifier = Modifier.size(44.dp), tint = MaterialTheme.colorScheme.primary)
            Text(l(text, language), style = MaterialTheme.typography.bodyLarge)
        }
    }
}

@Composable
private fun ProfileLine(@StringRes label: Int, value: String, language: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(l(label, language), style = MaterialTheme.typography.labelLarge, modifier = Modifier.width(132.dp))
        Text(value.ifBlank { l(R.string.not_available, language) }, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun AppDatePickerDialog(initial: Long?, language: String, onDismiss: () -> Unit, onSelected: (Long) -> Unit) {
    val state = rememberDatePickerState(initialSelectedDateMillis = initial)
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = { state.selectedDateMillis?.let(onSelected) ?: onDismiss() }) {
                Text(l(R.string.apply, language))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(l(R.string.cancel, language)) } }
    ) {
        DatePicker(state = state)
    }
}

@Composable
private fun BusyOverlay(language: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background.copy(alpha = 0.62f)),
        contentAlignment = Alignment.Center
    ) {
        ElevatedCard {
            Row(Modifier.padding(18.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(modifier = Modifier.size(26.dp), strokeWidth = 3.dp)
                Text(l(R.string.please_wait, language))
            }
        }
    }
}

@Composable
private fun l(@StringRes id: Int, language: String, vararg args: Any): String {
    return LocaleManager.text(LocalContext.current, language, id, *args)
}

@Composable
private fun roleText(role: String, language: String): String {
    return l(when (role) {
        UserRole.Admin -> R.string.admin
        UserRole.Driver -> R.string.tractor_driver
        else -> R.string.people
    }, language)
}

@Composable
private fun priorityText(priority: String, language: String): String {
    return l(when (priority) {
        PriorityLevel.High -> R.string.high
        PriorityLevel.Low -> R.string.low
        else -> R.string.medium
    }, language)
}

@Composable
private fun wasteText(waste: String, language: String): String {
    return l(when (waste) {
        WasteType.Dry.label -> R.string.dry
        WasteType.Wet.label -> R.string.wet
        WasteType.Hazardous.label -> R.string.hazardous
        else -> R.string.mixed
    }, language)
}

@Composable
private fun statusText(status: String, language: String): String {
    return l(when (status) {
        ReportStatus.Pending -> R.string.pending
        ReportStatus.Assigned -> R.string.assigned
        ReportStatus.InProgress -> R.string.in_progress
        ReportStatus.Solved -> R.string.solved
        ReportStatus.Resolved -> R.string.completed
        ReportStatus.Rejected -> R.string.rejected
        ReportStatus.Escalated -> R.string.escalated
        "ONLINE" -> R.string.online
        "OFFLINE" -> R.string.offline
        else -> R.string.pending
    }, language)
}

private fun displayReportStatus(report: BlackspotReport): String {
    return when {
        isSolvedReportStatus(report.status) -> ReportStatus.Solved
        report.status == ReportStatus.Open -> ReportStatus.Pending
        report.status == ReportStatus.InProgress -> ReportStatus.InProgress
        report.status == ReportStatus.Assigned -> ReportStatus.Assigned
        report.status == ReportStatus.Rejected -> ReportStatus.Rejected
        report.assignedDriverId.isNotBlank() -> ReportStatus.Assigned
        else -> ReportStatus.Pending
    }
}

private fun isSolvedReportStatus(status: String): Boolean {
    return status == ReportStatus.Solved || status == ReportStatus.Resolved
}

private fun isPendingReportStatus(status: String): Boolean {
    return status == ReportStatus.Pending || status == ReportStatus.Open
}

private fun isClosedReportStatus(status: String): Boolean {
    return isSolvedReportStatus(status) || status == ReportStatus.Rejected
}

@Composable
private fun statusDescription(status: String, language: String): String {
    return l(when (status) {
        ReportStatus.Assigned -> R.string.status_assigned_desc
        ReportStatus.InProgress -> R.string.status_in_progress_desc
        ReportStatus.Solved, ReportStatus.Resolved -> R.string.status_solved_desc
        ReportStatus.Rejected -> R.string.status_rejected_desc
        else -> R.string.status_pending_desc
    }, language)
}

@Composable
private fun assignmentStatusText(status: String, language: String): String {
    return l(when (status) {
        AssignmentStatus.InProgress -> R.string.in_progress
        AssignmentStatus.Completed -> R.string.completed
        else -> R.string.pending
    }, language)
}

private fun formatDateTime(timestamp: Long): String {
    if (timestamp <= 0L) return ""
    return SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date(timestamp))
}

private fun formatShortDate(timestamp: Long): String {
    return SimpleDateFormat("dd MMM", Locale.getDefault()).format(Date(timestamp))
}

private fun startOfDay(timestamp: Long): Long {
    return Calendar.getInstance().apply {
        timeInMillis = timestamp
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
}

private fun endOfDay(timestamp: Long): Long {
    return Calendar.getInstance().apply {
        timeInMillis = timestamp
        set(Calendar.HOUR_OF_DAY, 23)
        set(Calendar.MINUTE, 59)
        set(Calendar.SECOND, 59)
        set(Calendar.MILLISECOND, 999)
    }.timeInMillis
}

private fun dateMatches(timestamp: Long, filter: String): Boolean {
    return when (filter) {
        "TODAY" -> isToday(timestamp)
        "WEEK" -> isWithinLastDays(timestamp, 7)
        "OLDER" -> timestamp > 0 && !isWithinLastDays(timestamp, 7)
        else -> true
    }
}

private fun isToday(timestamp: Long): Boolean {
    if (timestamp <= 0) return false
    val now = Calendar.getInstance()
    val other = Calendar.getInstance().apply { timeInMillis = timestamp }
    return now.get(Calendar.YEAR) == other.get(Calendar.YEAR) && now.get(Calendar.DAY_OF_YEAR) == other.get(Calendar.DAY_OF_YEAR)
}

private fun isWithinLastDays(timestamp: Long, days: Int): Boolean {
    if (timestamp <= 0) return false
    val cutoff = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -days) }.timeInMillis
    return timestamp >= cutoff
}

private fun percent(done: Int, total: Int): Int {
    if (total <= 0) return 0
    return (done * 100 / total).coerceIn(0, 100)
}

private fun weeklyBuckets(timestamps: List<Long>): List<Int> {
    val now = Calendar.getInstance()
    return (6 downTo 0).map { daysAgo ->
        val target = Calendar.getInstance().apply {
            timeInMillis = now.timeInMillis
            add(Calendar.DAY_OF_YEAR, -daysAgo)
        }
        timestamps.count { timestamp ->
            timestamp > 0 && Calendar.getInstance().apply { timeInMillis = timestamp }.let {
                it.get(Calendar.YEAR) == target.get(Calendar.YEAR) && it.get(Calendar.DAY_OF_YEAR) == target.get(Calendar.DAY_OF_YEAR)
            }
        }
    }
}

private fun monthlyBuckets(timestamps: List<Long>): List<Int> {
    val now = Calendar.getInstance()
    return (5 downTo 0).map { monthAgo ->
        val target = Calendar.getInstance().apply {
            timeInMillis = now.timeInMillis
            add(Calendar.MONTH, -monthAgo)
        }
        timestamps.count { timestamp ->
            timestamp > 0 && Calendar.getInstance().apply { timeInMillis = timestamp }.let {
                it.get(Calendar.YEAR) == target.get(Calendar.YEAR) && it.get(Calendar.MONTH) == target.get(Calendar.MONTH)
            }
        }
    }
}

private fun driverPerformanceValues(assignments: List<WorkAssignment>, users: List<AppUser>): List<Int> {
    return users.filter { it.isDriver }.map { driver ->
        assignments.count { it.driverId == driver.id && it.status == AssignmentStatus.Completed }
    }
}

private fun Context.hasLocationPermission(): Boolean {
    val fine = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
    val coarse = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION)
    return fine == PackageManager.PERMISSION_GRANTED || coarse == PackageManager.PERMISSION_GRANTED
}

private fun Context.openGoogleNavigation(destination: LatLng) {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse("google.navigation:q=${destination.latitude},${destination.longitude}"))
    intent.setPackage("com.google.android.apps.maps")
    runCatching { startActivity(intent) }.onFailure {
        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/maps/dir/?api=1&destination=${destination.latitude},${destination.longitude}")))
    }
}

private val DefaultVillageLocation = LatLng(15.3173, 75.7139)
