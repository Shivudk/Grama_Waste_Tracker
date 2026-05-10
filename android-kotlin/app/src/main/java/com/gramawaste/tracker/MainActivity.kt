package com.gramawaste.tracker

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gramawaste.tracker.data.BlackspotReport
import com.gramawaste.tracker.data.Coordinate
import com.gramawaste.tracker.data.ReportSeverity
import com.gramawaste.tracker.data.ReportStatus
import com.gramawaste.tracker.data.TractorLocation
import com.gramawaste.tracker.ui.AppLanguage
import com.gramawaste.tracker.ui.AppTab
import com.gramawaste.tracker.ui.TrackerUiState
import com.gramawaste.tracker.ui.TrackerViewModel
import java.util.Locale
import java.io.File
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

private val Green = Color(0xFF145A32)
private val DarkGreen = Color(0xFF113C2B)
private val SoftGreen = Color(0xFFE3ECE5)
private val Page = Color(0xFFF4F7F1)
private const val AlertDistanceMeters = 700.0

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        createNotificationChannel()

        setContent {
            MaterialTheme {
                Surface(color = Page, modifier = Modifier.fillMaxSize()) {
                    GramaWasteApp()
                }
            }
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                "arrival-alerts",
                "Arrival alerts",
                NotificationManager.IMPORTANCE_HIGH,
            )
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }
}

@Composable
fun GramaWasteApp(viewModel: TrackerViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsState()
    val strings = remember(state.language) { AppStrings.forLanguage(state.language) }
    val context = LocalContext.current
    var hasSentArrivalAlert by remember { mutableStateOf(false) }
    val tts = rememberTextToSpeech(state.language)
    val distanceMeters = distanceBetween(state.userLocation, state.tractor)
    val predictedEta = estimateEta(distanceMeters)

    PermissionRequester()

    LaunchedEffect(predictedEta, distanceMeters, state.voiceAlertsEnabled, state.language) {
        if (predictedEta <= 5 && distanceMeters <= AlertDistanceMeters && !hasSentArrivalAlert) {
            val message = "${strings.tractorMessage} $predictedEta ${strings.minutes}"
            showArrivalNotification(context, strings.tractorNearby, message)
            if (state.voiceAlertsEnabled) {
                tts?.speak(message, TextToSpeech.QUEUE_FLUSH, null, "arrival-alert")
            }
            hasSentArrivalAlert = true
        }

        if (predictedEta > 8) {
            hasSentArrivalAlert = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Header(
            strings = strings,
            language = state.language,
            onToggleLanguage = viewModel::toggleLanguage,
        )
        Tabs(
            selected = state.selectedTab,
            strings = strings,
            onSelect = viewModel::selectTab,
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            when (state.selectedTab) {
                AppTab.Track -> TrackScreen(
                    state = state,
                    strings = strings,
                    distanceMeters = distanceMeters,
                    predictedEta = predictedEta,
                    onToggleVoice = viewModel::toggleVoiceAlerts,
                )

                AppTab.Report -> ReportScreen(
                    strings = strings,
                    onSubmit = viewModel::submitReport,
                )

                AppTab.Guide -> WasteGuideScreen(strings)
                AppTab.Admin -> AdminScreen(
                    strings = strings,
                    reports = state.reports,
                    isLiveReports = state.isLiveReports,
                    onUpdateStatus = viewModel::updateStatus,
                )
            }
        }
    }
}

@Composable
private fun Header(
    strings: AppStrings,
    language: AppLanguage,
    onToggleLanguage: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(44.dp)
                .background(Green, RoundedCornerShape(8.dp)),
        ) {
            Text("G", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Black)
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(strings.appName, color = DarkGreen, fontSize = 21.sp, fontWeight = FontWeight.Black)
            Text(strings.subtitle, color = Color(0xFF52635A), fontSize = 12.sp)
        }
        OutlinedButton(onClick = onToggleLanguage) {
            Text(if (language == AppLanguage.English) "ಕನ್ನಡ" else "EN")
        }
    }
}

@Composable
private fun Tabs(selected: AppTab, strings: AppStrings, onSelect: (AppTab) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(SoftGreen, RoundedCornerShape(8.dp))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        AppTab.entries.forEach { tab ->
            val active = tab == selected
            Button(
                onClick = { onSelect(tab) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (active) Color.White else SoftGreen,
                    contentColor = Green,
                ),
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier.weight(1f),
            ) {
                Text(strings.tab(tab), fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun TrackScreen(
    state: TrackerUiState,
    strings: AppStrings,
    distanceMeters: Double,
    predictedEta: Int,
    onToggleVoice: () -> Unit,
) {
    Card(colors = CardDefaults.cardColors(containerColor = DarkGreen), shape = RoundedCornerShape(8.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(strings.notify, color = Color(0xFFA7E0BC), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text(strings.tractorMessage, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Black)
                Text("${formatDistance(distanceMeters)} ${strings.distanceAway}", color = Color(0xFFCFE8D6), fontSize = 12.sp)
            }
            EtaBadge(predictedEta, strings.minutes)
        }
    }

    InfoPanel(
        title = strings.etaPrediction,
        body = strings.speedBasis,
        value = "$predictedEta ${strings.minutes}",
    )

    Text(strings.liveMap, color = DarkGreen, fontSize = 21.sp, fontWeight = FontWeight.Black)
    VillageMap(state.tractor, state.reports.take(3), showReports = false)
    InfoPanel(
        title = strings.voiceAlert,
        body = if (state.voiceAlertsEnabled) strings.voiceOn else strings.voiceOff,
        trailing = {
            Switch(checked = state.voiceAlertsEnabled, onCheckedChange = { onToggleVoice() })
        },
    )
}

@Composable
private fun EtaBadge(minutes: Int, label: String) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .background(Color(0xFFF2C94C), RoundedCornerShape(8.dp))
            .padding(horizontal = 14.dp, vertical = 8.dp),
    ) {
        Text("$minutes", color = DarkGreen, fontSize = 28.sp, fontWeight = FontWeight.Black)
        Text(label, color = DarkGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun ReportScreen(
    strings: AppStrings,
    onSubmit: (String, String, ReportSeverity, android.net.Uri?) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var severity by remember { mutableStateOf(ReportSeverity.Medium) }
    var imageUri by remember { mutableStateOf<android.net.Uri?>(null) }
    var pendingCameraUri by remember { mutableStateOf<android.net.Uri?>(null) }
    val context = LocalContext.current
    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) {
        imageUri = it
    }
    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        if (success) {
            imageUri = pendingCameraUri
        }
    }

    Text(strings.reportTitle, color = DarkGreen, fontSize = 21.sp, fontWeight = FontWeight.Black)
    OutlinedTextField(
        value = title,
        onValueChange = { title = it },
        label = { Text(strings.reportName) },
        modifier = Modifier.fillMaxWidth(),
    )
    OutlinedTextField(
        value = location,
        onValueChange = { location = it },
        label = { Text(strings.reportLocation) },
        minLines = 2,
        modifier = Modifier.fillMaxWidth(),
    )
    Text(strings.severity, color = DarkGreen, fontWeight = FontWeight.Bold)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ReportSeverity.entries.forEach {
            FilterChip(
                selected = severity == it,
                onClick = { severity = it },
                label = { Text(strings.severityLabel(it)) },
            )
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedButton(onClick = { imagePicker.launch("image/*") }, modifier = Modifier.weight(1f)) {
            Text(strings.addPhoto)
        }
        OutlinedButton(
            onClick = {
                val uri = createBlackspotImageUri(context)
                pendingCameraUri = uri
                cameraLauncher.launch(uri)
            },
            modifier = Modifier.weight(1f),
        ) {
            Text(strings.takePhoto)
        }
    }
    Text(
        if (imageUri == null) strings.attach else strings.photoAttached,
        color = Color(0xFF607269),
        fontSize = 13.sp,
    )
    Button(
        onClick = {
            if (title.isNotBlank() && location.isNotBlank()) {
                onSubmit(title, location, severity, imageUri)
                title = ""
                location = ""
                imageUri = null
                severity = ReportSeverity.Medium
            }
        },
        colors = ButtonDefaults.buttonColors(containerColor = Green),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(strings.submit)
    }
}

@Composable
private fun WasteGuideScreen(strings: AppStrings) {
    Text(strings.guideTitle, color = DarkGreen, fontSize = 21.sp, fontWeight = FontWeight.Black)
    GuideCard("Dry waste", strings.dryWaste, "Paper, plastic, glass, metal", Color(0xFF2F80ED))
    GuideCard("Wet waste", strings.wetWaste, "Food scraps, peels, garden waste", Color(0xFF219653))
    GuideCard("Hazardous waste", strings.hazardousWaste, "Batteries, bulbs, chemicals", Color(0xFFEB5757))
}

@Composable
private fun GuideCard(icon: String, title: String, examples: String, color: Color) {
    Card(shape = RoundedCornerShape(8.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(56.dp)
                    .background(color, RoundedCornerShape(8.dp)),
            ) {
                Text(icon.take(1), color = Color.White, fontWeight = FontWeight.Black)
            }
            Column(modifier = Modifier.padding(start = 14.dp)) {
                Text(title, color = DarkGreen, fontSize = 17.sp, fontWeight = FontWeight.Black)
                Text(examples, color = Color(0xFF607269), fontSize = 13.sp)
            }
        }
    }
}

@Composable
private fun AdminScreen(
    strings: AppStrings,
    reports: List<BlackspotReport>,
    isLiveReports: Boolean,
    onUpdateStatus: (String, ReportStatus) -> Unit,
) {
    var filter by remember { mutableStateOf("All") }
    val filteredReports = reports.filter {
        filter == "All" || it.status.name == filter || it.severity.name == filter
    }

    Text(strings.adminTitle, color = DarkGreen, fontSize = 21.sp, fontWeight = FontWeight.Black)
    Text(if (isLiveReports) strings.firebaseReports else strings.localReports, color = Green, fontWeight = FontWeight.Bold)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        StatCard("${reports.count { it.status != ReportStatus.Resolved }}", strings.openReports, Modifier.weight(1f))
        StatCard("${reports.count { it.severity == ReportSeverity.High }}", strings.highPriority, Modifier.weight(1f))
        StatCard("${reports.count { it.status == ReportStatus.Resolved }}", strings.resolved, Modifier.weight(1f))
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("All", "Open", "Assigned", "Resolved", "High").forEach {
            FilterChip(selected = filter == it, onClick = { filter = it }, label = { Text(it) })
        }
    }
    VillageMap(TractorLocation(routeProgress = 62), filteredReports.take(3), showReports = true)
    filteredReports.forEach { report ->
        ReportCard(report, strings, onUpdateStatus)
    }
}

@Composable
private fun StatCard(value: String, label: String, modifier: Modifier = Modifier) {
    Card(modifier = modifier, colors = CardDefaults.cardColors(containerColor = Color.White)) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(value, color = DarkGreen, fontSize = 24.sp, fontWeight = FontWeight.Black)
            Text(label, color = Color(0xFF607269), fontSize = 11.sp)
        }
    }
}

@Composable
private fun ReportCard(
    report: BlackspotReport,
    strings: AppStrings,
    onUpdateStatus: (String, ReportStatus) -> Unit,
) {
    Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(8.dp)) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text(report.id, color = Green, fontSize = 12.sp, fontWeight = FontWeight.Black)
                Text("${report.severity.name} · ${report.status.name}", color = DarkGreen, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            Text(report.title, color = DarkGreen, fontSize = 15.sp, fontWeight = FontWeight.Black)
            Text("${report.location} - ${report.submittedAt}", color = Color(0xFF607269), fontSize = 13.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (report.status == ReportStatus.Open) {
                    OutlinedButton(onClick = { onUpdateStatus(report.id, ReportStatus.Assigned) }) {
                        Text(strings.markAssigned)
                    }
                }
                if (report.status != ReportStatus.Resolved) {
                    Button(
                        onClick = { onUpdateStatus(report.id, ReportStatus.Resolved) },
                        colors = ButtonDefaults.buttonColors(containerColor = Green),
                    ) {
                        Text(strings.markResolved)
                    }
                }
            }
        }
    }
}

@Composable
private fun VillageMap(
    tractor: TractorLocation,
    reports: List<BlackspotReport>,
    showReports: Boolean,
) {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(290.dp)
            .background(Color(0xFFD8EED4), RoundedCornerShape(8.dp))
            .border(1.dp, Color(0xFFB9D1BF), RoundedCornerShape(8.dp)),
    ) {
        val route = listOf(
            Offset(size.width * .13f, size.height * .72f),
            Offset(size.width * .27f, size.height * .58f),
            Offset(size.width * .42f, size.height * .61f),
            Offset(size.width * .55f, size.height * .45f),
            Offset(size.width * .70f, size.height * .42f),
            Offset(size.width * .84f, size.height * .26f),
        )

        for (index in 0 until route.lastIndex) {
            drawLine(Color(0xFFF7F3DF), route[index], route[index + 1], 22f, StrokeCap.Round)
            drawLine(Color(0xFF6FCF97), route[index], route[index + 1], 6f, StrokeCap.Round)
        }

        route.forEach { drawCircle(Color.White, 12f, it) }
        val progress = tractor.routeProgress.coerceIn(0, 100) / 100f
        val tractorPoint = route[(progress * (route.lastIndex)).roundToInt().coerceIn(0, route.lastIndex)]
        drawCircle(Color(0xFFF2994A), 24f, tractorPoint)
        drawCircle(Color(0xFF2F80ED), 20f, Offset(size.width * .72f, size.height * .36f))

        if (showReports) {
            reports.forEachIndexed { index, report ->
                drawCircle(
                    if (report.severity == ReportSeverity.High) Color(0xFFEB5757) else Color(0xFFF2C94C),
                    18f,
                    Offset(size.width * (.24f + index * .18f), size.height * (.33f + index * .13f)),
                )
            }
        }
    }
}

@Composable
private fun InfoPanel(
    title: String,
    body: String,
    value: String? = null,
    trailing: @Composable (() -> Unit)? = null,
) {
    Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(8.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, color = DarkGreen, fontSize = 16.sp, fontWeight = FontWeight.Black)
                Text(body, color = Color(0xFF607269), fontSize = 13.sp)
            }
            if (value != null) {
                Text(value, color = Color(0xFF1D4ED8), fontWeight = FontWeight.Black)
            }
            trailing?.invoke()
        }
    }
}

@Composable
private fun PermissionRequester() {
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) {}

    LaunchedEffect(Unit) {
        val permissions = buildList {
            add(Manifest.permission.CAMERA)
            add(Manifest.permission.ACCESS_FINE_LOCATION)
            add(Manifest.permission.ACCESS_COARSE_LOCATION)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.POST_NOTIFICATIONS)
                add(Manifest.permission.READ_MEDIA_IMAGES)
            }
        }
        launcher.launch(permissions.toTypedArray())
    }
}

@Composable
private fun rememberTextToSpeech(language: AppLanguage): TextToSpeech? {
    val context = LocalContext.current
    var textToSpeech by remember { mutableStateOf<TextToSpeech?>(null) }

    DisposableEffect(language) {
        val tts = TextToSpeech(context) {
            textToSpeech?.language =
                if (language == AppLanguage.Kannada) Locale("kn", "IN") else Locale("en", "IN")
        }
        textToSpeech = tts
        onDispose { tts.shutdown() }
    }

    return textToSpeech
}

private fun createBlackspotImageUri(context: Context): android.net.Uri {
    val imageDir = File(context.cacheDir, "images").apply { mkdirs() }
    val imageFile = File(imageDir, "blackspot-${System.currentTimeMillis()}.jpg")
    return FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        imageFile,
    )
}

private fun showArrivalNotification(context: Context, title: String, message: String) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        // Runtime permission is requested in Compose. If the user denies it, notify() is ignored by OS policy.
    }

    val notification = NotificationCompat.Builder(context, "arrival-alerts")
        .setSmallIcon(android.R.drawable.ic_dialog_info)
        .setContentTitle(title)
        .setContentText(message)
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .build()

    runCatching {
        NotificationManagerCompat.from(context).notify(1001, notification)
    }
}

private fun distanceBetween(first: Coordinate, second: TractorLocation): Double {
    val earthRadiusMeters = 6371000.0
    val latitudeDelta = Math.toRadians(second.latitude - first.latitude)
    val longitudeDelta = Math.toRadians(second.longitude - first.longitude)
    val firstLatitude = Math.toRadians(first.latitude)
    val secondLatitude = Math.toRadians(second.latitude)
    val haversine = sin(latitudeDelta / 2) * sin(latitudeDelta / 2) +
        cos(firstLatitude) * cos(secondLatitude) *
        sin(longitudeDelta / 2) * sin(longitudeDelta / 2)

    return 2 * earthRadiusMeters * atan2(sqrt(haversine), sqrt(1 - haversine))
}

private fun estimateEta(distanceMeters: Double): Int {
    val metersPerMinute = (12 * 1000) / 60.0
    return maxOf(1, kotlin.math.ceil(distanceMeters / metersPerMinute).toInt())
}

private fun formatDistance(distanceMeters: Double): String =
    if (distanceMeters >= 1000) {
        "${String.format(Locale.US, "%.1f", distanceMeters / 1000)} km"
    } else {
        "${distanceMeters.roundToInt()} m"
    }

data class AppStrings(
    val appName: String,
    val subtitle: String,
    val notify: String,
    val tractorNearby: String,
    val tractorMessage: String,
    val minutes: String,
    val distanceAway: String,
    val etaPrediction: String,
    val speedBasis: String,
    val liveMap: String,
    val voiceAlert: String,
    val voiceOn: String,
    val voiceOff: String,
    val reportTitle: String,
    val reportName: String,
    val reportLocation: String,
    val severity: String,
    val takePhoto: String,
    val addPhoto: String,
    val attach: String,
    val photoAttached: String,
    val submit: String,
    val guideTitle: String,
    val dryWaste: String,
    val wetWaste: String,
    val hazardousWaste: String,
    val adminTitle: String,
    val openReports: String,
    val highPriority: String,
    val resolved: String,
    val firebaseReports: String,
    val localReports: String,
    val markAssigned: String,
    val markResolved: String,
) {
    fun tab(tab: AppTab): String = when (tab) {
        AppTab.Track -> if (this == Kannada) "ಲೈವ್" else "Track"
        AppTab.Report -> if (this == Kannada) "ವರದಿ" else "Report"
        AppTab.Guide -> if (this == Kannada) "ಮಾರ್ಗ" else "Guide"
        AppTab.Admin -> if (this == Kannada) "ನಿರ್ವಹಣೆ" else "Admin"
    }

    fun severityLabel(severity: ReportSeverity): String = when (severity) {
        ReportSeverity.Low -> if (this == Kannada) "ಕಡಿಮೆ" else "Low"
        ReportSeverity.Medium -> if (this == Kannada) "ಮಧ್ಯಮ" else "Medium"
        ReportSeverity.High -> if (this == Kannada) "ಹೆಚ್ಚು" else "High"
    }

    companion object {
        val English = AppStrings(
            appName = "Grama-Waste Tracker",
            subtitle = "Track the collection tractor, report blackspots, and learn segregation.",
            notify = "Proximity alert is active",
            tractorNearby = "Tractor is nearby",
            tractorMessage = "The tractor will reach your location in",
            minutes = "minutes",
            distanceAway = "away from you",
            etaPrediction = "ETA prediction",
            speedBasis = "Based on tractor distance and rural route speed",
            liveMap = "Live village route",
            voiceAlert = "Voice alert",
            voiceOn = "On",
            voiceOff = "Off",
            reportTitle = "Report a garbage blackspot",
            reportName = "Short description",
            reportLocation = "Location note",
            severity = "Severity",
            takePhoto = "Take photo",
            addPhoto = "Choose photo",
            attach = "Photo and GPS will be attached",
            photoAttached = "Photo selected",
            submit = "Submit report",
            guideTitle = "Waste segregation guide",
            dryWaste = "Dry waste",
            wetWaste = "Wet waste",
            hazardousWaste = "Hazardous waste",
            adminTitle = "Panchayat report dashboard",
            openReports = "Open reports",
            highPriority = "High priority",
            resolved = "Resolved",
            firebaseReports = "Firebase reports",
            localReports = "Local demo reports",
            markAssigned = "Assign",
            markResolved = "Resolve",
        )

        val Kannada = AppStrings(
            appName = "ಗ್ರಾಮ ವೇಸ್ಟ್ ಟ್ರ್ಯಾಕರ್",
            subtitle = "ಕಸ ವಾಹನವನ್ನು ಟ್ರ್ಯಾಕ್ ಮಾಡಿ, ಕಸದ ಸ್ಥಳಗಳನ್ನು ವರದಿ ಮಾಡಿ.",
            notify = "ಹತ್ತಿರದ ಎಚ್ಚರಿಕೆ ಸಕ್ರಿಯವಾಗಿದೆ",
            tractorNearby = "ಟ್ರ್ಯಾಕ್ಟರ್ ಹತ್ತಿರದಲ್ಲಿದೆ",
            tractorMessage = "ಟ್ರ್ಯಾಕ್ಟರ್ ನಿಮ್ಮ ಸ್ಥಳಕ್ಕೆ ತಲುಪಲು",
            minutes = "ನಿಮಿಷ",
            distanceAway = "ನಿಮ್ಮಿಂದ ದೂರ",
            etaPrediction = "ETA ಅಂದಾಜು",
            speedBasis = "ಟ್ರ್ಯಾಕ್ಟರ್ ದೂರ ಮತ್ತು ಗ್ರಾಮ ಮಾರ್ಗದ ವೇಗ ಆಧಾರಿತ",
            liveMap = "ಗ್ರಾಮದ ಲೈವ್ ಮಾರ್ಗ",
            voiceAlert = "ಧ್ವನಿ ಎಚ್ಚರಿಕೆ",
            voiceOn = "ಆನ್",
            voiceOff = "ಆಫ್",
            reportTitle = "ಕಸದ ಕಪ್ಪು ಸ್ಥಳ ವರದಿ ಮಾಡಿ",
            reportName = "ಸಣ್ಣ ವಿವರಣೆ",
            reportLocation = "ಸ್ಥಳದ ವಿವರ",
            severity = "ತೀವ್ರತೆ",
            takePhoto = "ಫೋಟೋ ತೆಗೆಯಿರಿ",
            addPhoto = "ಫೋಟೋ ಆಯ್ಕೆಮಾಡಿ",
            attach = "ಫೋಟೋ ಮತ್ತು GPS ಸ್ಥಳ ಸೇರಿಸಲಾಗುತ್ತದೆ",
            photoAttached = "ಫೋಟೋ ಆಯ್ಕೆಮಾಡಲಾಗಿದೆ",
            submit = "ವರದಿ ಸಲ್ಲಿಸಿ",
            guideTitle = "ಕಸ ವಿಂಗಡಣೆ ಮಾರ್ಗದರ್ಶಿ",
            dryWaste = "ಒಣ ಕಸ",
            wetWaste = "ಒದ್ದೆ ಕಸ",
            hazardousWaste = "ಅಪಾಯಕಾರಿ ಕಸ",
            adminTitle = "ಪಂಚಾಯತ್ ವರದಿ ಡ್ಯಾಶ್ಬೋರ್ಡ್",
            openReports = "ತೆರೆದ ವರದಿ",
            highPriority = "ಹೆಚ್ಚಿನ ಆದ್ಯತೆ",
            resolved = "ಪರಿಹರಿಸಲಾಗಿದೆ",
            firebaseReports = "Firebase ವರದಿಗಳು",
            localReports = "ಸ್ಥಳೀಯ ಡೆಮೋ ವರದಿಗಳು",
            markAssigned = "ನಿಯೋಜಿಸಿ",
            markResolved = "ಪರಿಹರಿಸಿ",
        )

        fun forLanguage(language: AppLanguage): AppStrings =
            if (language == AppLanguage.Kannada) Kannada else English
    }
}
