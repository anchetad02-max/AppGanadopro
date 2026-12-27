package com.example

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Agriculture
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Vaccines
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Pets
import androidx.compose.material.icons.outlined.Vaccines
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.AuthScreen
import com.example.auth.isFirebaseConfigured
import com.example.auth.onGoogleSignInClicked
import com.example.auth.signOut
import com.example.calendar.buildHerdAgendaEvents
import com.example.data.FarmProfilePrefs
import com.example.data.LivestockRepository
import com.example.data.LocalLivestockRepository
import com.example.data.NetworkMonitor
import com.example.data.buildHeaderDisplayTitle
import com.example.data.buildHeaderSubtitle
import com.example.drive.buildDriveBackupPayload
import com.example.model.Animal
import com.example.model.AnimalCategory
import com.example.model.AnimalSex
import com.example.model.PregnancyRecord
import com.example.ui.components.AppUpdateDialog
import com.example.ui.components.AppUpdateDialogPhase
import com.example.ui.screens.AgendaCalendarSheet
import com.example.ui.screens.AnimalFormSheet
import com.example.ui.screens.CalvingFormSheet
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DriveBackupSheet
import com.example.ui.screens.InseminationFormSheet
import com.example.ui.screens.InventoryScreen
import com.example.ui.screens.PregnancyFormSheet
import com.example.ui.screens.ReproduccionScreen
import com.example.ui.screens.SanidadPesoScreen
import com.example.ui.screens.SprayBathFormSheet
import com.example.ui.screens.VaccinationFormSheet
import com.example.ui.screens.WeightFormSheet
import com.example.ui.theme.GanadoProTheme
import com.example.update.AppUpdateCheckResult
import com.example.update.AppUpdateChecker
import com.example.update.AppUpdateInfo
import com.example.update.AppUpdatePrefs
import com.example.update.shouldPromptUpdate
import com.example.ui.theme.MonoCodeStyle
import com.example.ui.theme.StatusHealthy
import com.example.ui.theme.StatusHealthyBg
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningBg
import com.example.viewmodel.CalendarViewModel
import com.example.viewmodel.DriveBackupViewModel
import com.example.viewmodel.GanadoViewModel
import com.example.viewmodel.RecordDisplayMode
import com.example.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

enum class GanadoTab(
    val labelRes: Int,
    val selectedIcon: ImageVector? = null,
    val unselectedIcon: ImageVector? = null,
    @DrawableRes val customIconRes: Int? = null
) {
    RESUMEN(R.string.nav_resumen, Icons.Filled.Dashboard, Icons.Outlined.Dashboard),
    INVENTARIO(R.string.nav_inventario, Icons.Filled.Pets, Icons.Outlined.Pets),
    SANIDAD(R.string.nav_sanidad, Icons.Filled.Vaccines, Icons.Outlined.Vaccines),
    REPRODUCCION(R.string.nav_reproduccion, customIconRes = R.drawable.ic_cow_pregnant)
}

private sealed interface ActiveFormModal {
    data class AnimalModal(
        val initial: Animal? = null,
        val defaultCategory: AnimalCategory = AnimalCategory.VACA
    ) : ActiveFormModal
    data class VaccinationModal(val preselected: List<Animal> = emptyList()) : ActiveFormModal
    data class WeightModal(
        val preselected: List<Animal> = emptyList(),
        val engordeOnly: Boolean = false
    ) : ActiveFormModal
    data class SprayBathModal(val preselected: List<Animal> = emptyList()) : ActiveFormModal
    data class InseminationModal(val preselectedCows: List<Animal> = emptyList()) : ActiveFormModal
    data object PregnancyModal : ActiveFormModal
    data class CalvingModal(val preselectedCow: Animal? = null, val linkedPregnancy: PregnancyRecord? = null) : ActiveFormModal
}

private const val PREFS_NAME = "ganado_prefs"
private const val KEY_OFFLINE_LOCAL_MODE = "offline_local_mode"
private const val KEY_RECORD_DISPLAY_MODE = "record_display_mode"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        isFirebaseConfigured(applicationContext)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            GanadoProTheme {
                AppContent()
            }
        }
    }
}

@Composable
fun AppContent() {
    val context = LocalContext.current
    val prefs = remember(context) {
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }
    val firebaseAvailable = remember(context) { isFirebaseConfigured(context) }
    var currentUser by remember {
        mutableStateOf(if (firebaseAvailable) Firebase.auth.currentUser else null)
    }
    var isOfflineLocalMode by remember {
        mutableStateOf(prefs.getBoolean(KEY_OFFLINE_LOCAL_MODE, false))
    }

    DisposableEffect(firebaseAvailable) {
        if (!firebaseAvailable) {
            onDispose { }
        } else {
            val listener = FirebaseAuth.AuthStateListener { auth ->
                currentUser = auth.currentUser
                if (auth.currentUser != null && isOfflineLocalMode) {
                    isOfflineLocalMode = false
                    prefs.edit().putBoolean(KEY_OFFLINE_LOCAL_MODE, false).apply()
                }
            }
            Firebase.auth.addAuthStateListener(listener)
            onDispose { Firebase.auth.removeAuthStateListener(listener) }
        }
    }

    val user = currentUser
    when {
        user != null -> {
            val uid = user.uid
            key(uid) {
                MainGanadoShell(
                    sessionKey = uid,
                    isCloudSession = true,
                    currentUserId = uid,
                    rancherName = user.displayName?.substringBefore(" ")?.takeIf { it.isNotBlank() } ?: "Ganadero",
                    rancherEmail = user.email ?: "",
                    onExitOfflineMode = {}
                )
            }
        }
        isOfflineLocalMode -> {
            key("local_offline") {
                MainGanadoShell(
                    sessionKey = "local_offline",
                    isCloudSession = false,
                    currentUserId = null,
                    rancherName = "Ganadero",
                    rancherEmail = "",
                    onExitOfflineMode = {
                        isOfflineLocalMode = false
                        prefs.edit().putBoolean(KEY_OFFLINE_LOCAL_MODE, false).apply()
                    }
                )
            }
        }
        else -> {
            AuthScreen(
                onAuthSuccess = {
                    isOfflineLocalMode = false
                    prefs.edit().putBoolean(KEY_OFFLINE_LOCAL_MODE, false).apply()
                    currentUser = if (firebaseAvailable) Firebase.auth.currentUser else null
                },
                onContinueOffline = {
                    isOfflineLocalMode = true
                    prefs.edit().putBoolean(KEY_OFFLINE_LOCAL_MODE, true).apply()
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainGanadoShell(
    sessionKey: String,
    isCloudSession: Boolean,
    currentUserId: String?,
    rancherName: String,
    rancherEmail: String,
    onExitOfflineMode: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val networkMonitor = remember(context) { NetworkMonitor(context) }
    val isOnline by networkMonitor.isOnline.collectAsStateWithLifecycle(
        initialValue = networkMonitor.isCurrentlyOnline()
    )
    val localRepo = remember(context) { LocalLivestockRepository(context) }
    val localPendingCount by localRepo.observeLocalRecordCount().collectAsStateWithLifecycle(initialValue = 0)

    val viewModel: GanadoViewModel = viewModel(
        key = sessionKey,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val dataSource = if (isCloudSession && currentUserId != null) {
                    LivestockRepository(
                        db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id)),
                        userId = currentUserId,
                        isOnlineProvider = { networkMonitor.isCurrentlyOnline() }
                    )
                } else {
                    LocalLivestockRepository(app)
                }
                GanadoViewModel(dataSource)
            }
        }
    )

    val animalsState by viewModel.animalsState.collectAsStateWithLifecycle()
    val vaccinationsState by viewModel.vaccinationsState.collectAsStateWithLifecycle()
    val weightsState by viewModel.weightsState.collectAsStateWithLifecycle()
    val sprayBathsState by viewModel.sprayBathsState.collectAsStateWithLifecycle()
    val inseminationsState by viewModel.inseminationsState.collectAsStateWithLifecycle()
    val pregnanciesState by viewModel.pregnanciesState.collectAsStateWithLifecycle()
    val calvingsState by viewModel.calvingsState.collectAsStateWithLifecycle()
    val kpis by viewModel.kpis.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val displayMode by viewModel.displayMode.collectAsStateWithLifecycle()
    val feedbackMessage by viewModel.feedbackMessage.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()

    val prefs = remember(context) {
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }
    var farmProfile by remember(context, sessionKey) {
        mutableStateOf(FarmProfilePrefs.read(context))
    }
    LaunchedEffect(rancherEmail) {
        if (rancherEmail.isNotBlank() && farmProfile.preferredGoogleEmail.isBlank()) {
            farmProfile = FarmProfilePrefs.savePreferredGoogleEmail(context, rancherEmail)
        }
    }
    LaunchedEffect(prefs) {
        val savedMode = RecordDisplayMode.fromRaw(prefs.getString(KEY_RECORD_DISPLAY_MODE, null))
        viewModel.setDisplayMode(savedMode)
    }
    val handleDisplayModeChange: (RecordDisplayMode) -> Unit = { mode ->
        viewModel.setDisplayMode(mode)
        prefs.edit().putString(KEY_RECORD_DISPLAY_MODE, mode.name).apply()
    }

    val animalsList = (animalsState as? UiState.Success)?.data.orEmpty()
    val vaccinationsList = (vaccinationsState as? UiState.Success)?.data.orEmpty()
    val weightsList = (weightsState as? UiState.Success)?.data.orEmpty()
    val sprayBathsList = (sprayBathsState as? UiState.Success)?.data.orEmpty()
    val inseminationsList = (inseminationsState as? UiState.Success)?.data.orEmpty()
    val pregnanciesList = (pregnanciesState as? UiState.Success)?.data.orEmpty()
    val calvingsList = (calvingsState as? UiState.Success)?.data.orEmpty()
    val femalesList = remember(animalsList) { animalsList.filter { it.sexo == AnimalSex.HEMBRA.name } }
    val bullsList = remember(animalsList) { animalsList.filter { it.sexo == AnimalSex.MACHO.name } }
    val herdAgendaEvents = remember(pregnanciesList, inseminationsList, vaccinationsList, calvingsList) {
        buildHerdAgendaEvents(
            pregnancies = pregnanciesList,
            inseminations = inseminationsList,
            vaccinations = vaccinationsList,
            calvings = calvingsList
        )
    }

    val allDataLoaded = animalsState is UiState.Success &&
        vaccinationsState is UiState.Success &&
        weightsState is UiState.Success &&
        sprayBathsState is UiState.Success &&
        inseminationsState is UiState.Success &&
        pregnanciesState is UiState.Success &&
        calvingsState is UiState.Success

    val currentBackupPayload = remember(
        animalsList,
        vaccinationsList,
        weightsList,
        sprayBathsList,
        inseminationsList,
        pregnanciesList,
        calvingsList,
        isCloudSession,
        farmProfile.farmName,
        farmProfile.ownerName
    ) {
        buildDriveBackupPayload(
            animals = animalsList,
            vaccinations = vaccinationsList,
            weights = weightsList,
            inseminations = inseminationsList,
            pregnancies = pregnanciesList,
            calvings = calvingsList,
            sourceMode = if (isCloudSession) "cloud" else "local",
            farmName = farmProfile.farmName,
            ownerName = farmProfile.ownerName,
            sprayBaths = sprayBathsList
        )
    }

    val calendarViewModel: CalendarViewModel = viewModel()
    val calendarState by calendarViewModel.uiState.collectAsStateWithLifecycle()
    val calendarAuthLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { activityResult ->
        calendarViewModel.handleAuthorizationResult(context, activityResult.data)
    }

    LaunchedEffect(calendarState.pendingResolution) {
        val pending = calendarState.pendingResolution ?: return@LaunchedEffect
        calendarViewModel.clearPendingResolution()
        calendarAuthLauncher.launch(IntentSenderRequest.Builder(pending.intentSender).build())
    }

    val driveBackupViewModel: DriveBackupViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                DriveBackupViewModel(app)
            }
        }
    )
    val driveState by driveBackupViewModel.uiState.collectAsStateWithLifecycle()
    val driveAuthLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { activityResult ->
        driveBackupViewModel.handleAuthorizationResult(context, activityResult.data)
    }

    LaunchedEffect(driveState.pendingResolution) {
        val pending = driveState.pendingResolution ?: return@LaunchedEffect
        driveBackupViewModel.clearPendingResolution()
        driveAuthLauncher.launch(IntentSenderRequest.Builder(pending.intentSender).build())
    }

    var currentTab by remember { mutableStateOf(GanadoTab.RESUMEN) }
    var sanidadSubTab by remember { mutableIntStateOf(0) }
    var reproSubTab by remember { mutableIntStateOf(0) }
    var activeModal by remember { mutableStateOf<ActiveFormModal?>(null) }
    var showAccountDialog by remember { mutableStateOf(false) }
    var showFarmProfileDialog by remember(sessionKey) {
        mutableStateOf(!farmProfile.profileConfigured && farmProfile.farmName.isBlank())
    }
    var showCalendarSheet by remember { mutableStateOf(false) }
    var showDriveSheet by remember { mutableStateOf(false) }
    var isSyncingLocal by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, driveBackupViewModel, calendarViewModel) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                driveBackupViewModel.refreshFromStore()
                calendarViewModel.refreshDeviceCalendarState(context, herdAgendaEvents)
                farmProfile = FarmProfilePrefs.read(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(
        allDataLoaded,
        herdAgendaEvents
    ) {
        if (allDataLoaded) {
            calendarViewModel.onHerdDataUpdated(context, herdAgendaEvents)
        }
    }

    LaunchedEffect(
        allDataLoaded,
        isOnline,
        currentBackupPayload,
        driveState.isConnected,
        driveState.autoBackupEnabled
    ) {
        if (allDataLoaded) {
            driveBackupViewModel.onHerdDataUpdated(
                context = context,
                payload = currentBackupPayload,
                isOnline = isOnline
            )
        }
    }

    LaunchedEffect(driveState.statusMessage, showDriveSheet) {
        val msg = driveState.statusMessage
        if (!showDriveSheet && msg != null) {
            snackbarHostState.showSnackbar(msg)
            driveBackupViewModel.clearMessages()
        }
    }

    LaunchedEffect(feedbackMessage) {
        feedbackMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearFeedback()
        }
    }

    var availableUpdate by remember { mutableStateOf<AppUpdateInfo?>(null) }
    var updateDialogPhase by remember { mutableStateOf<AppUpdateDialogPhase>(AppUpdateDialogPhase.Ready) }
    var isCheckingUpdate by remember { mutableStateOf(false) }
    var hasCheckedUpdateOnStart by remember { mutableStateOf(false) }

    LaunchedEffect(isOnline) {
        if (isOnline && !hasCheckedUpdateOnStart && BuildConfig.UPDATE_MANIFEST_URL.isNotBlank()) {
            hasCheckedUpdateOnStart = true
            val result = AppUpdateChecker.checkForUpdate()
            if (result is AppUpdateCheckResult.UpdateAvailable) {
                val dismissed = AppUpdatePrefs.getDismissedVersionCode(context)
                if (shouldPromptUpdate(
                        remote = result.info,
                        currentVersionCode = BuildConfig.VERSION_CODE,
                        dismissedVersionCode = dismissed,
                        ignoreDismissed = false
                    )
                ) {
                    updateDialogPhase = AppUpdateDialogPhase.Ready
                    availableUpdate = result.info
                }
            }
        }
    }

    if (currentTab != GanadoTab.RESUMEN) {
        BackHandler {
            currentTab = GanadoTab.RESUMEN
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useRail) {
                NavigationRail(
                    containerColor = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxHeight()
                        .windowInsetsPadding(WindowInsets.navigationBars)
                ) {
                    GanadoTab.entries.forEach { tab ->
                        val selected = currentTab == tab
                        NavigationRailItem(
                            selected = selected,
                            onClick = { currentTab = tab },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            icon = {
                                val iconRes = tab.customIconRes
                                if (iconRes != null) {
                                    Icon(
                                        painter = painterResource(iconRes),
                                        contentDescription = stringResource(tab.labelRes),
                                        modifier = Modifier.size(24.dp)
                                    )
                                } else {
                                    val vector = if (selected) tab.selectedIcon else tab.unselectedIcon
                                    if (vector != null) {
                                        Icon(
                                            imageVector = vector,
                                            contentDescription = stringResource(tab.labelRes)
                                        )
                                    }
                                }
                            },
                            label = { Text(stringResource(tab.labelRes)) }
                        )
                    }
                }
            }

            Scaffold(
                modifier = Modifier.weight(1f),
                containerColor = MaterialTheme.colorScheme.background,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 0.dp
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .windowInsetsPadding(WindowInsets.statusBars)
                                    .height(48.dp)
                                    .padding(start = 14.dp, end = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(0.dp)
                                ) {
                                    Text(
                                        text = buildHeaderDisplayTitle(
                                            farmName = farmProfile.farmName,
                                            fallbackAppName = stringResource(R.string.app_name)
                                        ),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.testTag("top_bar_farm_title")
                                    )
                                    Text(
                                        text = buildHeaderSubtitle(
                                            ownerName = farmProfile.ownerName,
                                            tabLabel = stringResource(currentTab.labelRes)
                                        ),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(
                                    onClick = { showDriveSheet = true },
                                    modifier = Modifier
                                        .size(44.dp)
                                        .testTag("open_drive_backup_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Backup,
                                        contentDescription = stringResource(R.string.drive_backup_title),
                                        modifier = Modifier.size(20.dp),
                                        tint = if (driveState.pendingBackup) {
                                            StatusWarning
                                        } else if (driveState.isConnected) {
                                            StatusHealthy
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }
                                IconButton(
                                    onClick = { showCalendarSheet = true },
                                    modifier = Modifier
                                        .size(44.dp)
                                        .testTag("open_calendar_agenda_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CalendarMonth,
                                        contentDescription = stringResource(R.string.calendar_title),
                                        modifier = Modifier.size(20.dp),
                                        tint = if (calendarState.isIntegrated) {
                                            StatusHealthy
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }
                                ConnectivityStatusChip(
                                    isCloudSession = isCloudSession,
                                    isOnline = isOnline,
                                    onClick = { showAccountDialog = true }
                                )
                                IconButton(
                                    onClick = { showAccountDialog = true },
                                    modifier = Modifier
                                        .size(44.dp)
                                        .testTag("account_action_button")
                                ) {
                                    Icon(
                                        imageVector = if (isCloudSession) {
                                            Icons.AutoMirrored.Filled.Logout
                                        } else {
                                            Icons.Default.Person
                                        },
                                        contentDescription = if (isCloudSession) {
                                            stringResource(R.string.sign_out)
                                        } else {
                                            "Finca y cuenta"
                                        },
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }
                    }
                },
                bottomBar = {
                    if (!useRail) {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 0.dp
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .windowInsetsPadding(WindowInsets.navigationBars)
                                        .height(54.dp)
                                        .padding(horizontal = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    GanadoTab.entries.forEach { tab ->
                                        val selected = currentTab == tab
                                        val label = stringResource(tab.labelRes)
                                        val tint = if (selected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight()
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable { currentTab = tab }
                                                .testTag("nav_${tab.name.lowercase()}"),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .width(42.dp)
                                                    .height(24.dp)
                                                    .clip(RoundedCornerShape(999.dp))
                                                    .background(
                                                        if (selected) MaterialTheme.colorScheme.primaryContainer
                                                        else Color.Transparent
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                val iconRes = tab.customIconRes
                                                if (iconRes != null) {
                                                    Icon(
                                                        painter = painterResource(iconRes),
                                                        contentDescription = label,
                                                        tint = tint,
                                                        modifier = Modifier.size(19.dp)
                                                    )
                                                } else {
                                                    val vector = if (selected) tab.selectedIcon else tab.unselectedIcon
                                                    if (vector != null) {
                                                        Icon(
                                                            imageVector = vector,
                                                            contentDescription = label,
                                                            tint = tint,
                                                            modifier = Modifier.size(19.dp)
                                                        )
                                                    }
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                                color = tint,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Offline / Local-to-Cloud Sync Status Banner
                    if (!isOnline) {
                        Surface(
                            color = StatusWarningBg,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CloudOff,
                                    contentDescription = null,
                                    tint = StatusWarning,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (isCloudSession) {
                                        "Sin conexión • Tus cambios se guardan en el teléfono y se sincronizan al recuperar señal."
                                    } else {
                                        "Modo sin conexión • Todo se guarda localmente en este dispositivo."
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = StatusWarning
                                )
                            }
                        }
                    } else if (isCloudSession && currentUserId != null && localPendingCount > 0) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "$localPendingCount registro(s) guardados sin conexión",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                FilledTonalButton(
                                    onClick = {
                                        if (!isSyncingLocal) {
                                            isSyncingLocal = true
                                            scope.launch {
                                                val cloudRepo = LivestockRepository(
                                                    db = FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id)),
                                                    userId = currentUserId,
                                                    isOnlineProvider = { networkMonitor.isCurrentlyOnline() }
                                                )
                                                val res = localRepo.syncAllToCloud(cloudRepo)
                                                isSyncingLocal = false
                                                res.onSuccess { count ->
                                                    viewModel.showFeedback("$count registros subidos a la nube")
                                                }.onFailure { err ->
                                                    viewModel.showFeedback(err.localizedMessage ?: "No se pudo sincronizar")
                                                }
                                            }
                                        }
                                    },
                                    enabled = !isSyncingLocal,
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .heightIn(min = 44.dp)
                                        .testTag("sync_local_to_cloud_button")
                                ) {
                                    if (isSyncingLocal) {
                                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                    } else {
                                        Text("Subir a la nube", maxLines = 1, softWrap = false)
                                    }
                                }
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .widthIn(max = 840.dp)
                            .fillMaxSize()
                    ) {
                        when (currentTab) {
                            GanadoTab.RESUMEN -> DashboardScreen(
                                rancherName = rancherName,
                                farmName = farmProfile.farmName,
                                ownerName = farmProfile.ownerName,
                                kpis = kpis,
                                animalsState = animalsState,
                                vaccinationsState = vaccinationsState,
                                inseminationsState = inseminationsState,
                                pregnanciesState = pregnanciesState,
                                calvingsState = calvingsState,
                                herdAgendaCount = herdAgendaEvents.size,
                                syncedCalendarKeys = calendarState.syncedKeys,
                                isCalendarConnected = calendarState.isIntegrated,
                                onQuickAddAnimal = { activeModal = ActiveFormModal.AnimalModal() },
                                onQuickAddVaccination = { activeModal = ActiveFormModal.VaccinationModal() },
                                onQuickAddWeight = { activeModal = ActiveFormModal.WeightModal() },
                                onQuickAddInsemination = { activeModal = ActiveFormModal.InseminationModal() },
                                onNavigateToInventory = { currentTab = GanadoTab.INVENTARIO },
                                onNavigateToPregnancy = {
                                    reproSubTab = 1
                                    currentTab = GanadoTab.REPRODUCCION
                                },
                                onNavigateToCalving = {
                                    reproSubTab = 2
                                    currentTab = GanadoTab.REPRODUCCION
                                },
                                onNavigateToVaccinations = {
                                    sanidadSubTab = 0
                                    currentTab = GanadoTab.SANIDAD
                                },
                                onOpenCalendarAgenda = { showCalendarSheet = true }
                            )

                            GanadoTab.INVENTARIO -> InventoryScreen(
                                animalsState = animalsState,
                                vaccinations = vaccinationsList,
                                weights = weightsList,
                                inseminations = inseminationsList,
                                pregnancies = pregnanciesList,
                                calvings = calvingsList,
                                sprayBaths = sprayBathsList,
                                searchQuery = searchQuery,
                                selectedCategory = selectedCategory,
                                displayMode = displayMode,
                                isSaving = isSaving,
                                onSearchChange = viewModel::setSearchQuery,
                                onCategoryChange = viewModel::setCategoryFilter,
                                onDisplayModeChange = handleDisplayModeChange,
                                onOpenAddAnimal = { activeModal = ActiveFormModal.AnimalModal() },
                                onEditAnimal = { animal -> activeModal = ActiveFormModal.AnimalModal(animal) },
                                onDeleteAnimal = { id -> viewModel.deleteAnimal(id) },
                                onQuickAddWeightFor = { animal -> activeModal = ActiveFormModal.WeightModal(listOf(animal)) },
                                onQuickAddVaccinationFor = { animal -> activeModal = ActiveFormModal.VaccinationModal(listOf(animal)) },
                                onQuickAddSprayBathFor = { animal -> activeModal = ActiveFormModal.SprayBathModal(listOf(animal)) },
                                onBatchVaccinate = { group -> activeModal = ActiveFormModal.VaccinationModal(group) },
                                onBatchSprayBath = { group -> activeModal = ActiveFormModal.SprayBathModal(group) },
                                onBatchWeigh = { group -> activeModal = ActiveFormModal.WeightModal(group) },
                                onBatchInseminate = { group -> activeModal = ActiveFormModal.InseminationModal(group) }
                            )

                            GanadoTab.SANIDAD -> SanidadPesoScreen(
                                initialSubTab = sanidadSubTab,
                                animals = animalsList,
                                vaccinationsState = vaccinationsState,
                                weightsState = weightsState,
                                sprayBathsState = sprayBathsState,
                                displayMode = displayMode,
                                isSaving = isSaving,
                                onDisplayModeChange = handleDisplayModeChange,
                                onOpenAddVaccination = { activeModal = ActiveFormModal.VaccinationModal() },
                                onOpenAddWeight = { activeModal = ActiveFormModal.WeightModal(engordeOnly = false) },
                                onOpenAddSprayBath = { activeModal = ActiveFormModal.SprayBathModal() },
                                onOpenAddEngordeAnimal = {
                                    activeModal = ActiveFormModal.AnimalModal(defaultCategory = AnimalCategory.ENGORDE)
                                },
                                onAddEngordeCheckup = { animal, existingCount, wRec, vRec, onDone ->
                                    viewModel.addEngordeCheckup(animal, existingCount, wRec, vRec, onDone)
                                },
                                onUpdateEngordeClassification = viewModel::updateEngordeClassification,
                                onDeleteVaccination = viewModel::deleteVaccination,
                                onDeleteWeight = viewModel::deleteWeightRecord,
                                onDeleteSprayBath = viewModel::deleteSprayBath
                            )

                            GanadoTab.REPRODUCCION -> ReproduccionScreen(
                                initialSubTab = reproSubTab,
                                animals = animalsList,
                                inseminationsState = inseminationsState,
                                pregnanciesState = pregnanciesState,
                                calvingsState = calvingsState,
                                displayMode = displayMode,
                                isSaving = isSaving,
                                onDisplayModeChange = handleDisplayModeChange,
                                onOpenAddInsemination = { cow ->
                                    activeModal = ActiveFormModal.InseminationModal(cow?.let { listOf(it) } ?: emptyList())
                                },
                                onOpenAddPregnancy = { activeModal = ActiveFormModal.PregnancyModal },
                                onOpenAddCalving = { cow, preg ->
                                    activeModal = ActiveFormModal.CalvingModal(cow, preg)
                                },
                                onConfirmInseminationOutcome = { rec, res, fConf, fParto, meses ->
                                    viewModel.confirmInseminationOutcome(rec, res, fConf, fParto, meses)
                                },
                                onUpdatePregnancy = { preg, meses, status, fecha, notas, fInsem, fConf ->
                                    viewModel.updatePregnancy(preg, meses, status, fecha, notas, fInsem, fConf)
                                },
                                onCompleteCalving = { calv, status, tipo, crias, sexo, peso, obs ->
                                    viewModel.completeCalving(calv, status, tipo, crias, sexo, peso, obs)
                                },
                                onDeleteInsemination = viewModel::deleteInsemination,
                                onDeletePregnancy = viewModel::deletePregnancy,
                                onDeleteCalving = viewModel::deleteCalving
                            )
                        }
                    }
                }
            }
        }
    }

    when (val modal = activeModal) {
        is ActiveFormModal.AnimalModal -> AnimalFormSheet(
            initialAnimal = modal.initial,
            defaultCategory = modal.defaultCategory,
            allAnimals = animalsList,
            isSaving = isSaving,
            onDismiss = { activeModal = null },
            onSave = { animal ->
                viewModel.saveAnimal(animal) { activeModal = null }
            }
        )
        is ActiveFormModal.VaccinationModal -> VaccinationFormSheet(
            animals = animalsList,
            preselectedAnimals = modal.preselected,
            isSaving = isSaving,
            onDismiss = { activeModal = null },
            onSaveBatch = { records ->
                viewModel.addVaccinations(records) { activeModal = null }
            }
        )
        is ActiveFormModal.WeightModal -> WeightFormSheet(
            animals = if (modal.engordeOnly) {
                animalsList.filter { it.categoria == AnimalCategory.ENGORDE.name }
            } else {
                animalsList
            },
            preselectedAnimals = modal.preselected,
            isSaving = isSaving,
            onDismiss = { activeModal = null },
            onSaveBatch = { records ->
                viewModel.addWeightRecords(records) { activeModal = null }
            }
        )
        is ActiveFormModal.SprayBathModal -> SprayBathFormSheet(
            animals = animalsList,
            preselectedAnimals = modal.preselected,
            isSaving = isSaving,
            onDismiss = { activeModal = null },
            onSaveBatch = { records ->
                viewModel.addSprayBaths(records) { activeModal = null }
            }
        )
        is ActiveFormModal.InseminationModal -> InseminationFormSheet(
            females = femalesList,
            bulls = bullsList,
            preselectedCows = modal.preselectedCows,
            isSaving = isSaving,
            onDismiss = { activeModal = null },
            onSaveBatch = { records ->
                viewModel.addInseminations(records) { activeModal = null }
            }
        )
        is ActiveFormModal.PregnancyModal -> PregnancyFormSheet(
            females = femalesList,
            bulls = bullsList,
            inseminations = inseminationsList,
            isSaving = isSaving,
            onDismiss = { activeModal = null },
            onSave = { record ->
                viewModel.addPregnancy(record) { activeModal = null }
            }
        )
        is ActiveFormModal.CalvingModal -> CalvingFormSheet(
            females = femalesList,
            preselectedCow = modal.preselectedCow,
            linkedPregnancy = modal.linkedPregnancy,
            isSaving = isSaving,
            onDismiss = { activeModal = null },
            onSave = { record ->
                viewModel.addCalving(record) { activeModal = null }
            }
        )
        null -> Unit
    }

    if (showCalendarSheet) {
        AgendaCalendarSheet(
            herdEvents = herdAgendaEvents,
            calendarState = calendarState,
            signedInEmail = rancherEmail,
            isOnline = isOnline,
            onSelectGoogleAccount = { email ->
                calendarViewModel.selectPreferredGoogleEmail(context, email, herdAgendaEvents)
                driveBackupViewModel.setPreferredGoogleEmail(context, email)
                farmProfile = FarmProfilePrefs.read(context)
            },
            onRefreshDeviceCalendar = {
                calendarViewModel.refreshDeviceCalendarState(context, herdAgendaEvents)
            },
            onSelectDeviceCalendar = { calendarId ->
                calendarViewModel.selectDeviceCalendar(context, calendarId, herdAgendaEvents)
            },
            onToggleAutoSyncDevice = { enabled ->
                calendarViewModel.setAutoSyncDeviceCalendar(context, enabled, herdAgendaEvents)
            },
            onSyncAllToDeviceCalendar = {
                calendarViewModel.syncAllToDeviceCalendar(context, herdAgendaEvents)
            },
            onSyncSingleToDeviceCalendar = { event ->
                calendarViewModel.syncSingleToDeviceCalendar(context, event)
            },
            onSyncAllToGoogleCloud = {
                calendarViewModel.syncAllHerdEvents(context, herdAgendaEvents, isOnline)
            },
            onShowLocalMessage = { msg -> viewModel.showFeedback(msg) },
            onDismiss = {
                calendarViewModel.clearMessages()
                showCalendarSheet = false
            }
        )
    }

    if (showDriveSheet) {
        DriveBackupSheet(
            payload = currentBackupPayload,
            driveState = driveState,
            signedInEmail = rancherEmail,
            isOnline = isOnline,
            onSelectGoogleAccount = { email ->
                driveBackupViewModel.setPreferredGoogleEmail(context, email)
                calendarViewModel.selectPreferredGoogleEmail(context, email, herdAgendaEvents)
                farmProfile = FarmProfilePrefs.read(context)
            },
            onToggleAutoBackup = { enabled ->
                driveBackupViewModel.setAutoBackupEnabled(
                    context = context,
                    enabled = enabled,
                    currentPayload = currentBackupPayload,
                    isOnline = isOnline
                )
            },
            onBackupNow = {
                driveBackupViewModel.backupNow(
                    context = context,
                    payload = currentBackupPayload,
                    isOnline = isOnline
                )
            },
            onCheckRemoteBackup = {
                driveBackupViewModel.checkRemoteBackup(context, isOnline)
            },
            onRestoreFromDrive = {
                driveBackupViewModel.restoreFromDrive(
                    context = context,
                    isOnline = isOnline,
                    onApplyBackup = { payload ->
                        val res = viewModel.restoreBackupRecords(payload)
                        farmProfile = FarmProfilePrefs.read(context)
                        res
                    }
                )
            },
            onLinkAndSaveExcelUri = { uri ->
                driveBackupViewModel.saveLinkedExcelToUri(context, uri, currentBackupPayload)
            },
            onLinkAndSaveJsonUri = { uri ->
                driveBackupViewModel.saveLinkedJsonToUri(context, uri, currentBackupPayload)
            },
            onUpdateLinkedDeviceFilesNow = {
                driveBackupViewModel.updateLinkedDeviceFilesNow(context, currentBackupPayload)
            },
            onRestoreFromDocumentUri = { uri ->
                driveBackupViewModel.restoreFromDocumentUri(
                    context = context,
                    uri = uri,
                    onApplyBackup = { payload ->
                        val res = viewModel.restoreBackupRecords(payload)
                        farmProfile = FarmProfilePrefs.read(context)
                        res
                    }
                )
            },
            onRetryCloudBackup = {
                driveBackupViewModel.retryCloudOAuthAndBackup(
                    context = context,
                    payload = currentBackupPayload,
                    isOnline = isOnline
                )
            },
            onDismiss = {
                driveBackupViewModel.clearMessages()
                showDriveSheet = false
            }
        )
    }

    if (showAccountDialog) {
        AlertDialog(
            onDismissRequest = { showAccountDialog = false },
            title = {
                Text(if (isCloudSession) "Finca y cuenta" else "Finca y modo local")
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Finca: ${farmProfile.farmName.ifBlank { "Sin definir" }}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Propietario: ${farmProfile.ownerName.ifBlank { rancherName }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (isCloudSession) {
                        Text(
                            buildString {
                                if (rancherEmail.isNotBlank()) append("Cuenta: $rancherEmail\n")
                                append(
                                    if (isOnline) {
                                        "Estado: En línea. Tus datos están respaldados en la nube y también disponibles sin conexión."
                                    } else {
                                        "Estado: Sin internet. Puedes seguir trabajando; los cambios se subirán automáticamente al reconectar."
                                    }
                                )
                            }
                        )
                    } else {
                        val canCloudSignIn = remember(context) { isFirebaseConfigured(context) }
                        Text(
                            "Actualmente trabajas en modo local en este dispositivo" +
                                (if (localPendingCount > 0) " ($localPendingCount registros guardados)." else ".") +
                                if (canCloudSignIn) {
                                    "\n\nCuando tengas señal puedes iniciar sesión con Google o usar el respaldo directo en Drive."
                                } else {
                                    "\n\nPuedes respaldar y actualizar tu libro Excel en Google Drive o sincronizar la agenda del teléfono."
                                }
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            showAccountDialog = false
                            showFarmProfileDialog = true
                        },
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("edit_farm_profile_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Editar finca y propietario", maxLines = 1)
                    }
                    FilledTonalButton(
                        onClick = {
                            showAccountDialog = false
                            showDriveSheet = true
                        },
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.drive_backup_title),
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            if (isCheckingUpdate) return@OutlinedButton
                            scope.launch {
                                isCheckingUpdate = true
                                val result = AppUpdateChecker.checkForUpdate()
                                isCheckingUpdate = false
                                when (result) {
                                    is AppUpdateCheckResult.UpdateAvailable -> {
                                        showAccountDialog = false
                                        updateDialogPhase = AppUpdateDialogPhase.Ready
                                        availableUpdate = result.info
                                    }
                                    is AppUpdateCheckResult.UpToDate -> {
                                        viewModel.showFeedback(
                                            "Ya tienes la última versión (${result.currentVersionName})."
                                        )
                                    }
                                    AppUpdateCheckResult.NotConfigured -> {
                                        viewModel.showFeedback(
                                            "La verificación automática se activa en las compilaciones publicadas en GitHub."
                                        )
                                    }
                                    is AppUpdateCheckResult.Error -> {
                                        viewModel.showFeedback(result.message)
                                    }
                                }
                            }
                        },
                        enabled = !isCheckingUpdate,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("check_update_button")
                    ) {
                        if (isCheckingUpdate) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.SystemUpdate,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isCheckingUpdate) "Buscando..." else "Buscar actualizaciones",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = "Versión ${BuildConfig.VERSION_NAME} (compilación ${BuildConfig.VERSION_CODE})",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                val canCloudSignIn = remember(context) { isFirebaseConfigured(context) }
                if (isCloudSession) {
                    Button(
                        onClick = {
                            showAccountDialog = false
                            signOut(credentialManager, scope)
                        },
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                        modifier = Modifier.heightIn(min = 44.dp)
                    ) {
                        Text(stringResource(R.string.sign_out), maxLines = 1)
                    }
                } else if (canCloudSignIn) {
                    Button(
                        onClick = {
                            showAccountDialog = false
                            onGoogleSignInClicked(
                                context = context,
                                credentialManager = credentialManager,
                                onAuthSuccess = { onExitOfflineMode() },
                                onAuthError = { msg -> viewModel.showFeedback(msg) },
                                scope = scope
                            )
                        },
                        enabled = isOnline,
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                        modifier = Modifier.heightIn(min = 44.dp)
                    ) {
                        Text("Conectar Google", maxLines = 1)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showAccountDialog = false }) {
                    Text("Cerrar")
                }
            }
        )
    }

    availableUpdate?.let { update ->
        AppUpdateDialog(
            updateInfo = update,
            currentVersionName = BuildConfig.VERSION_NAME,
            phase = updateDialogPhase,
            onBackupAndDownloadClick = {
                scope.launch {
                    updateDialogPhase = AppUpdateDialogPhase.BackingUp
                    val outcome = driveBackupViewModel.runPreUpdateBackup(
                        context = context,
                        payload = currentBackupPayload,
                        isOnline = isOnline
                    )
                    driveBackupViewModel.clearMessages()
                    if (outcome.cloudOrLinkedSucceeded) {
                        val opened = AppUpdateChecker.openApkDownload(context, update.apkUrl)
                        updateDialogPhase = AppUpdateDialogPhase.BackupDone(
                            outcome = outcome,
                            downloadStarted = opened
                        )
                        viewModel.showFeedback(
                            if (opened) {
                                "${outcome.summaryMessage} Descargando v${update.versionName}."
                            } else {
                                outcome.summaryMessage
                            }
                        )
                    } else {
                        updateDialogPhase = AppUpdateDialogPhase.BackupDone(
                            outcome = outcome,
                            downloadStarted = false
                        )
                        viewModel.showFeedback(outcome.summaryMessage)
                    }
                }
            },
            onDownloadAgainClick = {
                val opened = AppUpdateChecker.openApkDownload(context, update.apkUrl)
                val currentPhase = updateDialogPhase
                if (currentPhase is AppUpdateDialogPhase.BackupDone) {
                    updateDialogPhase = currentPhase.copy(downloadStarted = opened)
                }
                viewModel.showFeedback(
                    if (opened) {
                        "Descargando GanadoPro ${update.versionName}. Instala el APK al terminar."
                    } else {
                        "No se pudo abrir el enlace de descarga."
                    }
                )
            },
            onOpenBackupSheetClick = {
                availableUpdate = null
                updateDialogPhase = AppUpdateDialogPhase.Ready
                showDriveSheet = true
            },
            onDismissLater = {
                val shouldRememberDismiss = updateDialogPhase !is AppUpdateDialogPhase.BackupDone
                if (shouldRememberDismiss) {
                    AppUpdatePrefs.setDismissedVersionCode(context, update.versionCode)
                }
                availableUpdate = null
                updateDialogPhase = AppUpdateDialogPhase.Ready
            }
        )
    }

    if (showFarmProfileDialog) {
        var draftFarm by remember(showFarmProfileDialog) { mutableStateOf(farmProfile.farmName) }
        var draftOwner by remember(showFarmProfileDialog) {
            mutableStateOf(farmProfile.ownerName.ifBlank { if (rancherName != "Ganadero") rancherName else "" })
        }
        AlertDialog(
            onDismissRequest = {
                farmProfile = FarmProfilePrefs.saveFarmAndOwner(
                    context = context,
                    farmName = farmProfile.farmName,
                    ownerName = farmProfile.ownerName,
                    markConfigured = true
                )
                showFarmProfileDialog = false
            },
            title = { Text("Nombre de la finca y propietario") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "El nombre de la finca se mostrará en el título del encabezado principal.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = draftFarm,
                        onValueChange = { draftFarm = it },
                        label = { Text("Nombre de la finca") },
                        placeholder = { Text("Ej. Hacienda El Porvenir") },
                        leadingIcon = { Icon(Icons.Default.Agriculture, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dialog_farm_name_input")
                    )
                    OutlinedTextField(
                        value = draftOwner,
                        onValueChange = { draftOwner = it },
                        label = { Text("Nombre del propietario") },
                        placeholder = { Text("Ej. Carlos Mendoza") },
                        leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dialog_owner_name_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        farmProfile = FarmProfilePrefs.saveFarmAndOwner(
                            context = context,
                            farmName = draftFarm,
                            ownerName = draftOwner,
                            markConfigured = true
                        )
                        showFarmProfileDialog = false
                    },
                    modifier = Modifier.testTag("dialog_save_farm_profile_button")
                ) {
                    Text("Guardar")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        farmProfile = FarmProfilePrefs.saveFarmAndOwner(
                            context = context,
                            farmName = farmProfile.farmName,
                            ownerName = farmProfile.ownerName,
                            markConfigured = true
                        )
                        showFarmProfileDialog = false
                    }
                ) {
                    Text("Omitir")
                }
            }
        )
    }
}

@Composable
private fun ConnectivityStatusChip(
    isCloudSession: Boolean,
    isOnline: Boolean,
    onClick: () -> Unit
) {
    val (label, icon, fg, bg) = when {
        !isCloudSession -> Quadruple("Local", Icons.Default.CloudOff, StatusWarning, StatusWarningBg)
        isOnline -> Quadruple("En línea", Icons.Default.CloudDone, StatusHealthy, StatusHealthyBg)
        else -> Quadruple("Sin red", Icons.Default.CloudOff, StatusWarning, StatusWarningBg)
    }
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.small,
        color = bg,
        border = BorderStroke(1.dp, fg.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = fg, modifier = Modifier.size(13.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                style = MonoCodeStyle,
                color = fg
            )
        }
    }
}

private data class Quadruple<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)
