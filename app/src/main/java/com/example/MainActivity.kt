package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.model.MonthlyRecord
import com.example.data.remote.FirestoreMoneyTrackerRepository
import com.example.data.remote.FirestoreProvider
import com.example.ui.AiCoachViewModel
import com.example.ui.AppTab
import com.example.ui.MoneyTrackerViewModel
import com.example.ui.auth.GoogleSignInHelper
import com.example.ui.auth.GoogleSignInOutcome
import com.example.ui.components.MonthRecordEditorDialog
import com.example.ui.screens.AiCoachScreen
import com.example.ui.screens.AnalyticsGoalsScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.RecordsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.TakarHishabTheme
import com.example.util.BengaliFormat
import com.example.util.CrashDiagnostics
import com.example.util.MonthlyPdfExporter
import com.example.util.configureAppCheck
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent before any UI, ViewModels, or Firebase calls
        configureAppCheck(this, intent)
        // Record any uncaught exception cleanly so device-specific issues can be diagnosed without guesswork
        CrashDiagnostics.install(applicationContext)

        enableEdgeToEdge()
        setContent {
            TakarHishabTheme {
                TakarHishabAuthGate()
            }
        }
    }
}

@Composable
private fun TakarHishabAuthGate() {
    val context = LocalContext.current
    val isFirebaseReady = remember(context) { GoogleSignInHelper.isFirebaseReady(context) }
    var lastCrashReport by remember(context) {
        mutableStateOf(CrashDiagnostics.getLastCrashReport(context))
    }

    if (!isFirebaseReady) {
        // External APK built without google-services.json: avoid fatal FirebaseApp crash and run locally
        OfflineWorkspaceHost(
            reasonEmail = "অফলাইন মোড (ক্লাউড সিঙ্কের জন্য google-services.json প্রয়োজন)"
        )
        return
    }

    val scope = rememberCoroutineScope()
    val authResult = remember { runCatching { Firebase.auth } }
    val auth = authResult.getOrNull()

    if (auth == null) {
        OfflineWorkspaceHost(
            reasonEmail = "অফলাইন মোড (Auth শুরু করতে সমস্যা হয়েছে)"
        )
        return
    }

    var currentUser by remember { mutableStateOf<FirebaseUser?>(auth.currentUser) }
    var isSigningIn by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }
    var forceOfflineFallback by remember { mutableStateOf(false) }
    var cloudInitRetryTick by remember { mutableIntStateOf(0) }

    // Observe FirebaseAuth state reactively
    DisposableEffect(auth) {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            val nextUser = firebaseAuth.currentUser
            if (currentUser?.uid != nextUser?.uid) {
                currentUser = nextUser
            }
        }
        auth.addAuthStateListener(listener)
        onDispose {
            auth.removeAuthStateListener(listener)
        }
    }

    // Attempt silent auto sign-in once if user is not signed in and not already signing in
    LaunchedEffect(Unit) {
        if (auth.currentUser == null && !isSigningIn) {
            val autoUser = GoogleSignInHelper.attemptAutoSignIn(context)
            if (autoUser != null && currentUser?.uid != autoUser.uid) {
                currentUser = autoUser
            }
        }
    }

    if (forceOfflineFallback) {
        OfflineWorkspaceHost(
            reasonEmail = "অফলাইন ব্যাকআপ মোড (স্থানীয় সংরক্ষণ)"
        )
        return
    }

    Column(modifier = Modifier.fillMaxSize()) {
        val crashSummary = lastCrashReport
        if (!crashSummary.isNullOrBlank()) {
            LastCrashDiagnosticBanner(
                report = crashSummary,
                onDismiss = {
                    CrashDiagnostics.clearLastCrashReport(context)
                    lastCrashReport = null
                }
            )
        }

        val user = currentUser
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            if (user == null) {
                AuthScreen(
                    isSigningIn = isSigningIn,
                    errorMessage = authError,
                    onGoogleSignInClick = {
                        if (!isSigningIn) {
                            scope.launch {
                                isSigningIn = true
                                authError = null
                                try {
                                    when (val outcome = GoogleSignInHelper.signInWithGoogle(context)) {
                                        is GoogleSignInOutcome.Success -> {
                                            if (currentUser?.uid != outcome.user.uid) {
                                                currentUser = outcome.user
                                            }
                                        }
                                        GoogleSignInOutcome.Cancelled -> {
                                            // User cancelled picker cleanly; no error banner needed
                                        }
                                        is GoogleSignInOutcome.Error -> {
                                            authError = outcome.message
                                        }
                                    }
                                } finally {
                                    isSigningIn = false
                                }
                            }
                        }
                    }
                )
            } else {
                // Key the entire authenticated subtree by UID so account switches cleanly reset listeners & ViewModels
                val uid = user.uid
                key(uid, cloudInitRetryTick) {
                    val repoResult = remember(uid, cloudInitRetryTick) {
                        runCatching {
                            FirestoreMoneyTrackerRepository(
                                db = FirestoreProvider.getDatabase(context),
                                expectedUid = uid
                            )
                        }
                    }
                    val cloudRepo = repoResult.getOrNull()
                    if (cloudRepo == null) {
                        val initError = repoResult.exceptionOrNull()
                        CloudInitErrorScreen(
                            errorDetail = initError?.let {
                                "${it::class.java.simpleName}: ${it.localizedMessage ?: "অজানা ত্রুটি"}"
                            } ?: "ক্লাউড ডেটাবেস শুরু করা যায়নি।",
                            onRetry = { cloudInitRetryTick++ },
                            onContinueOffline = { forceOfflineFallback = true },
                            onSignOut = {
                                scope.launch {
                                    GoogleSignInHelper.signOut(context)
                                    currentUser = null
                                }
                            }
                        )
                    } else {
                        TakarHishabWorkspace(
                            repository = cloudRepo,
                            sessionKey = uid,
                            userDisplayName = user.displayName,
                            userEmail = user.email,
                            isOnlineCloudSession = true,
                            onSignOut = {
                                scope.launch {
                                    GoogleSignInHelper.signOut(context)
                                    currentUser = null
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OfflineWorkspaceHost(reasonEmail: String) {
    val context = LocalContext.current
    val localRepo = remember(context) {
        com.example.data.repository.LocalMoneyTrackerRepository(
            com.example.data.local.AppDatabase.getInstance(context).moneyDao()
        )
    }
    key("local_offline_session") {
        TakarHishabWorkspace(
            repository = localRepo,
            sessionKey = "local_offline_session",
            userDisplayName = "Md Abu Saim",
            userEmail = reasonEmail,
            isOnlineCloudSession = false,
            onSignOut = {}
        )
    }
}

@Composable
private fun LastCrashDiagnosticBanner(
    report: String,
    onDismiss: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    Surface(
        color = MaterialTheme.colorScheme.errorContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
        modifier = Modifier
            .fillMaxWidth()
            .safeDrawingPadding()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .testTag("last_crash_diagnostic_banner")
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = "আগের বার অ্যাপ বন্ধ হওয়ার কারণ (ডায়াগনস্টিক):",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onErrorContainer
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = report,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(
                    onClick = { clipboard.setText(AnnotatedString(report)) }
                ) {
                    Icon(
                        imageVector = Icons.Filled.ContentCopy,
                        contentDescription = "কপি করুন"
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("কপি")
                }
                TextButton(onClick = onDismiss) {
                    Text("বন্ধ করুন")
                }
            }
        }
    }
}

@Composable
private fun CloudInitErrorScreen(
    errorDetail: String,
    onRetry: () -> Unit,
    onContinueOffline: () -> Unit,
    onSignOut: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .testTag("cloud_init_error_screen"),
        color = MaterialTheme.colorScheme.background
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier.widthIn(max = 460.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.CloudOff,
                    contentDescription = "ক্লাউড সংযোগ ত্রুটি",
                    tint = MaterialTheme.colorScheme.error
                )
                Text(
                    text = "অনলাইন ডেটাবেস চালু করতে সমস্যা হয়েছে",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground
                )
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = errorDetail,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(14.dp)
                    )
                }
                Button(
                    onClick = onRetry,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("cloud_init_retry_button")
                ) {
                    Icon(imageVector = Icons.Filled.Refresh, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("পুনরায় চেষ্টা করুন")
                }
                FilledTonalButton(
                    onClick = onContinueOffline,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("cloud_init_offline_button")
                ) {
                    Text("অফলাইন মোডে চালিয়ে যান")
                }
                OutlinedButton(
                    onClick = onSignOut,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("cloud_init_signout_button")
                ) {
                    Text("অ্যাকাউন্ট পরিবর্তন / সাইন আউট")
                }
            }
        }
    }
}

private data class NavDestination(
    val tab: AppTab,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
)

@Composable
private fun TakarHishabWorkspace(
    repository: com.example.data.repository.MoneyTrackerRepository,
    sessionKey: String,
    userDisplayName: String?,
    userEmail: String?,
    isOnlineCloudSession: Boolean,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current

    val viewModel: MoneyTrackerViewModel = viewModel(
        key = "money_tracker_$sessionKey",
        factory = viewModelFactory {
            initializer {
                MoneyTrackerViewModel(
                    repository = repository,
                    userId = sessionKey
                )
            }
        }
    )

    val aiCoachViewModel: AiCoachViewModel = viewModel(key = "ai_coach_$sessionKey")

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val coachState by aiCoachViewModel.uiState.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    // Editor dialog state
    var editingRecord by remember { mutableStateOf<MonthlyRecord?>(null) }
    var isEditingExisting by remember { mutableStateOf(false) }
    var editorError by remember { mutableStateOf<String?>(null) }

    // PDF options dialog & pending PDF export target
    var pdfDialogRecord by remember { mutableStateOf<MonthlyRecord?>(null) }
    var pendingPdfExportRecord by remember { mutableStateOf<MonthlyRecord?>(null) }

    // Collect ViewModel snackbar messages
    LaunchedEffect(viewModel) {
        viewModel.snackbarMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Back press from secondary tabs returns to Dashboard
    BackHandler(enabled = uiState.selectedTab != AppTab.DASHBOARD && editingRecord == null) {
        viewModel.selectTab(AppTab.DASHBOARD)
    }

    // Storage Access Framework (zero-permission) Launchers
    val jsonBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        val json = viewModel.buildBackupJson()
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(json.toByteArray(Charsets.UTF_8))
                        } ?: error("OutputStream null")
                    }.isSuccess
                }
                if (ok) {
                    viewModel.emitMessage("JSON ব্যাকআপ ফাইল সফলভাবে সংরক্ষিত হয়েছে।")
                } else {
                    viewModel.emitMessage("ব্যাকআপ ফাইল সংরক্ষণ করতে সমস্যা হয়েছে।")
                }
            }
        }
    }

    val jsonRestoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val content = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)
                            ?.use { it.readText() }
                    }.getOrNull()
                }
                if (content != null) {
                    viewModel.restoreFromBackupJson(content)
                } else {
                    viewModel.emitMessage("ব্যাকআপ ফাইল পড়া যায়নি।")
                }
            }
        }
    }

    val csvExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        val csv = viewModel.buildCsvContent()
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(csv.toByteArray(Charsets.UTF_8))
                        } ?: error("OutputStream null")
                    }.isSuccess
                }
                if (ok) {
                    viewModel.emitMessage("CSV ফাইল সফলভাবে ডাউনলোড হয়েছে।")
                } else {
                    viewModel.emitMessage("CSV ফাইল তৈরি করতে সমস্যা হয়েছে।")
                }
            }
        }
    }

    val pdfExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        val targetRecord = pendingPdfExportRecord
        pendingPdfExportRecord = null
        if (uri != null && targetRecord != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            MonthlyPdfExporter.writeMonthlyPdfToStream(
                                context = context,
                                record = targetRecord,
                                summary = uiState.summary,
                                outputStream = out
                            )
                        } ?: error("OutputStream null")
                    }.isSuccess
                }
                if (ok) {
                    viewModel.emitMessage(
                        "${BengaliFormat.monthYearLabel(targetRecord.month, targetRecord.year)} মাসের PDF রিপোর্ট সংরক্ষিত হয়েছে।"
                    )
                } else {
                    viewModel.emitMessage("PDF রিপোর্ট তৈরি করতে সমস্যা হয়েছে।")
                }
            }
        }
    }

    val triggerPdfDownload: (MonthlyRecord) -> Unit = { record ->
        pendingPdfExportRecord = record
        val monthPadded = record.month.toString().padStart(2, '0')
        pdfExportLauncher.launch("takar_hishab_${record.year}_${monthPadded}.pdf")
    }

    val triggerPdfPrint: (MonthlyRecord) -> Unit = { record ->
        MonthlyPdfExporter.printMonthlyPdf(context, record, uiState.summary)
    }

    val openNewMonthEditor: () -> Unit = {
        editorError = null
        isEditingExisting = false
        editingRecord = viewModel.createPrefilledRecord()
    }

    val openEditMonthEditor: (MonthlyRecord) -> Unit = { record ->
        editorError = null
        isEditingExisting = true
        editingRecord = record
    }

    val destinations = remember {
        listOf(
            NavDestination(
                tab = AppTab.DASHBOARD,
                label = "ড্যাশবোর্ড",
                selectedIcon = Icons.Filled.Dashboard,
                unselectedIcon = Icons.Outlined.Dashboard,
                tag = "nav_dashboard"
            ),
            NavDestination(
                tab = AppTab.RECORDS,
                label = "হিসাব",
                selectedIcon = Icons.Filled.ReceiptLong,
                unselectedIcon = Icons.Outlined.ReceiptLong,
                tag = "nav_records"
            ),
            NavDestination(
                tab = AppTab.ANALYTICS,
                label = "চার্ট",
                selectedIcon = Icons.Filled.Analytics,
                unselectedIcon = Icons.Outlined.Analytics,
                tag = "nav_analytics"
            ),
            NavDestination(
                tab = AppTab.AI_COACH,
                label = "AI পরামর্শ",
                selectedIcon = Icons.Filled.AutoAwesome,
                unselectedIcon = Icons.Outlined.AutoAwesome,
                tag = "nav_ai_coach"
            ),
            NavDestination(
                tab = AppTab.SETTINGS,
                label = "সেটিংস",
                selectedIcon = Icons.Filled.Tune,
                unselectedIcon = Icons.Outlined.Tune,
                tag = "nav_settings"
            )
        )
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavRail = maxWidth >= 680.dp

            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = {
                    SnackbarHost(hostState = snackbarHostState) { data ->
                        Snackbar(
                            snackbarData = data,
                            shape = RoundedCornerShape(14.dp),
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                },
                bottomBar = {
                    if (!useNavRail) {
                        Column {
                            HorizontalDivider(
                                thickness = 1.dp,
                                color = MaterialTheme.colorScheme.outlineVariant
                            )
                            NavigationBar(
                                windowInsets = WindowInsets.navigationBars,
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                                tonalElevation = 0.dp
                            ) {
                                destinations.forEach { dest ->
                                    val selected = uiState.selectedTab == dest.tab
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { viewModel.selectTab(dest.tab) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = dest.label
                                            )
                                        },
                                        label = { Text(dest.label, maxLines = 1) },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = MaterialTheme.colorScheme.primary,
                                            selectedTextColor = MaterialTheme.colorScheme.primary,
                                            indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                        ),
                                        modifier = Modifier.testTag(dest.tag)
                                    )
                                }
                            }
                        }
                    }
                },
                floatingActionButton = {
                    if (uiState.selectedTab == AppTab.RECORDS) {
                        ExtendedFloatingActionButton(
                            onClick = openNewMonthEditor,
                            icon = { Icon(imageVector = Icons.Filled.Add, contentDescription = null) },
                            text = { Text("নতুন মাস") },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.testTag("fab_add_month")
                        )
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useNavRail) {
                        NavigationRail(
                            modifier = Modifier.fillMaxHeight(),
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                        ) {
                            Spacer(modifier = Modifier.height(12.dp))
                            destinations.forEach { dest ->
                                val selected = uiState.selectedTab == dest.tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(dest.tab) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label
                                        )
                                    },
                                    label = { Text(dest.label, maxLines = 1) },
                                    modifier = Modifier.testTag(dest.tag)
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        if (uiState.isLoading) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    CircularProgressIndicator()
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        text = "ক্লাউড থেকে আপনার হিসাব লোড হচ্ছে...",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .widthIn(max = 860.dp)
                                    .fillMaxWidth()
                            ) {
                                when (uiState.selectedTab) {
                                    AppTab.DASHBOARD -> DashboardScreen(
                                        uiState = uiState,
                                        userDisplayName = userDisplayName,
                                        isOnlineCloudSession = isOnlineCloudSession,
                                        onAddNewMonth = openNewMonthEditor,
                                        onOpenRecords = { viewModel.selectTab(AppTab.RECORDS) },
                                        onOpenAnalytics = { viewModel.selectTab(AppTab.ANALYTICS) },
                                        onOpenAiCoach = { viewModel.selectTab(AppTab.AI_COACH) },
                                        onEditRecord = openEditMonthEditor,
                                        onExportPdf = { rec -> pdfDialogRecord = rec },
                                        onRetrySync = { viewModel.retryCloudSync() }
                                    )

                                    AppTab.RECORDS -> RecordsScreen(
                                        uiState = uiState,
                                        onAddNewMonth = openNewMonthEditor,
                                        onEditRecord = openEditMonthEditor,
                                        onDeleteRecord = { viewModel.deleteMonthlyRecord(it) },
                                        onQuickAddExpense = { rec, item ->
                                            viewModel.quickAddCustomExpense(rec, item)
                                        },
                                        onExportPdf = { rec -> pdfDialogRecord = rec }
                                    )

                                    AppTab.ANALYTICS -> AnalyticsGoalsScreen(
                                        uiState = uiState
                                    )

                                    AppTab.AI_COACH -> AiCoachScreen(
                                        moneyState = uiState,
                                        coachState = coachState,
                                        onAnalyzeFinances = {
                                            aiCoachViewModel.analyzeMyFinances(
                                                summary = uiState.summary,
                                                records = uiState.records,
                                                plan = uiState.planSettings
                                            )
                                        },
                                        onSendQuestion = { q ->
                                            aiCoachViewModel.sendQuestion(
                                                question = q,
                                                summary = uiState.summary,
                                                records = uiState.records,
                                                plan = uiState.planSettings
                                            )
                                        },
                                        onClearChat = { aiCoachViewModel.clearConversation() }
                                    )

                                    AppTab.SETTINGS -> SettingsScreen(
                                        uiState = uiState,
                                        userDisplayName = userDisplayName,
                                        userEmail = userEmail,
                                        isOnlineCloudSession = isOnlineCloudSession,
                                        onSignOut = onSignOut,
                                        onSavePlanSettings = { viewModel.savePlanSettings(it) },
                                        onDownloadBackupJson = {
                                            val stamp = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
                                            jsonBackupLauncher.launch("takar_hishab_backup_$stamp.json")
                                        },
                                        onConfirmRestoreBackup = {
                                            jsonRestoreLauncher.launch(arrayOf("application/json", "*/*"))
                                        },
                                        onDownloadCsv = {
                                            val stamp = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
                                            csvExportLauncher.launch("takar_hishab_records_$stamp.csv")
                                        },
                                        onDownloadMonthPdf = triggerPdfDownload,
                                        onPrintMonthPdf = triggerPdfPrint
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Add / Edit Monthly Record Full Dialog
    editingRecord?.let { initial ->
        MonthRecordEditorDialog(
            initialRecord = initial,
            isEditing = isEditingExisting,
            errorMessage = editorError,
            onClearError = { editorError = null },
            onDismiss = {
                editingRecord = null
                editorError = null
            },
            onSave = { updated ->
                viewModel.saveMonthlyRecord(
                    record = updated,
                    isEditing = isEditingExisting,
                    onSuccess = {
                        editingRecord = null
                        editorError = null
                    },
                    onError = { msg ->
                        editorError = msg
                    }
                )
            }
        )
    }

    // PDF Export / Print Choice Dialog when tapped from Dashboard or Record Card
    pdfDialogRecord?.let { rec ->
        AlertDialog(
            onDismissRequest = { pdfDialogRecord = null },
            icon = {
                Icon(
                    imageVector = Icons.Filled.PictureAsPdf,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = {
                Text("${BengaliFormat.monthYearLabel(rec.month, rec.year)} — PDF রিপোর্ট")
            },
            text = {
                Column {
                    Text(
                        text = "এই মাসের সম্পূর্ণ খরচের বিবরণ, অতিরিক্ত খাত এবং সঞ্চয় সারসংক্ষেপসহ পরিষ্কার A4 রিপোর্ট ডাউনলোড বা প্রিন্ট করুন।"
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = {
                            val target = rec
                            pdfDialogRecord = null
                            triggerPdfDownload(target)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("dialog_pdf_download_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(imageVector = Icons.Filled.PictureAsPdf, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("PDF ফাইল ডাউনলোড করুন")
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    FilledTonalButton(
                        onClick = {
                            val target = rec
                            pdfDialogRecord = null
                            triggerPdfPrint(target)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("dialog_pdf_print_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(imageVector = Icons.Filled.Print, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("সরাসরি প্রিন্ট / Save as PDF")
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { pdfDialogRecord = null }) {
                    Text("বন্ধ করুন")
                }
            }
        )
    }
}
