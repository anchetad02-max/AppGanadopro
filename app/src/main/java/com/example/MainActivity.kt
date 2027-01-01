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
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Agriculture
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Vaccines
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Pets
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.Vaccines
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.example.auth.clearAllDeviceData
import com.example.auth.deleteCloudAccountAndData
import com.example.auth.isFirebaseConfigured
import com.example.auth.onGoogleSignInClicked
import com.example.auth.signOut
import com.example.calendar.buildHerdAgendaEvents
import com.example.data.BullPhotoStorage
import com.example.data.FarmProfilePrefs
import com.example.data.LivestockRepository
import com.example.data.LocalLivestockRepository
import com.example.data.NetworkMonitor
import com.example.data.StrawCatalogStore
import com.example.data.buildHeaderDisplayTitle
import com.example.data.buildHeaderSubtitle
import com.example.drive.buildDriveBackupPayload
import com.example.model.Animal
import com.example.model.AnimalCategory
import com.example.model.AnimalSex
import com.example.model.EngordeClassification
import com.example.model.InseminationRecord
import com.example.model.InseminationResult
import com.example.model.LotRecord
import com.example.model.PregnancyRecord
import com.example.model.SprayBathRecord
import com.example.model.StrawRegistryEntry
import com.example.model.VaccinationRecord
import com.example.model.WeightRecord
import com.example.model.buildStrawRegistry
import com.example.model.formatAnimalLabel
import com.example.model.normalizeStrawCode
import com.example.ui.components.AppUpdateDialog
import com.example.ui.components.AppUpdateDialogPhase
import com.example.ui.components.ChangeActionType
import com.example.ui.components.ChangeValidationDialog
import com.example.ui.components.OnboardingGuideSheet
import com.example.ui.components.PendingChangeRequest
import com.example.ui.components.PrivacyPolicySheet
import com.example.ui.components.formatChangeCountLabel
import com.example.ui.components.formatDisplayDate
import com.example.ui.components.todayIsoDate
import com.example.ui.screens.AgendaCalendarSheet
import com.example.ui.screens.AnimalFormSheet
import com.example.ui.screens.BancoDeSemenScreen
import com.example.ui.screens.CalvingFormSheet
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DistribucionScreen
import com.example.ui.screens.DriveBackupSheet
import com.example.ui.screens.InseminationFormSheet
import com.example.ui.screens.InventoryScreen
import com.example.ui.screens.LotFormSheet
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
import com.example.ui.theme.AzureBlue
import com.example.ui.theme.LocalThemeController
import com.example.ui.theme.MonoCodeStyle
import com.example.ui.theme.PastureEmerald
import com.example.ui.theme.RanchGold
import com.example.ui.theme.SlateCyan
import com.example.ui.theme.StatusCalving
import com.example.ui.theme.StatusHealthy
import com.example.ui.theme.StatusHealthyBg
import com.example.ui.theme.StatusPregnancy
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningBg
import com.example.ui.theme.ThemePrefs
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
    REPRODUCCION(R.string.nav_reproduccion, customIconRes = R.drawable.ic_cow_pregnant),
    DISTRIBUCION(R.string.nav_distribucion, Icons.Filled.Layers, Icons.Outlined.Layers),
    BANCO_SEMEN(R.string.nav_banco_semen, Icons.Filled.Science, Icons.Outlined.Science)
}

private sealed interface ActiveFormModal {
    data class AnimalModal(
        val initial: Animal? = null,
        val defaultCategory: AnimalCategory = AnimalCategory.VACA
    ) : ActiveFormModal
    data class VaccinationModal(
        val preselected: List<Animal> = emptyList(),
        val initial: VaccinationRecord? = null
    ) : ActiveFormModal
    data class WeightModal(
        val preselected: List<Animal> = emptyList(),
        val engordeOnly: Boolean = false,
        val initial: WeightRecord? = null
    ) : ActiveFormModal
    data class SprayBathModal(
        val preselected: List<Animal> = emptyList(),
        val initial: SprayBathRecord? = null
    ) : ActiveFormModal
    data class InseminationModal(
        val preselectedCows: List<Animal> = emptyList(),
        val prefillStraw: StrawRegistryEntry? = null,
        val initial: InseminationRecord? = null
    ) : ActiveFormModal
    data object PregnancyModal : ActiveFormModal
    data class CalvingModal(val preselectedCow: Animal? = null, val linkedPregnancy: PregnancyRecord? = null) : ActiveFormModal
    data class LotModal(val initial: LotRecord? = null) : ActiveFormModal
}

private const val PREFS_NAME = "ganado_prefs"
private const val KEY_OFFLINE_LOCAL_MODE = "offline_local_mode"
private const val KEY_RECORD_DISPLAY_MODE = "record_display_mode"
private const val KEY_ONBOARDING_COMPLETED = "onboarding_completed"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        isFirebaseConfigured(applicationContext)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            var isDarkTheme by rememberSaveable {
                mutableStateOf(ThemePrefs.isDarkTheme(applicationContext))
            }
            DisposableEffect(isDarkTheme) {
                val barStyle = if (isDarkTheme) {
                    SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(
                        android.graphics.Color.TRANSPARENT,
                        android.graphics.Color.TRANSPARENT
                    )
                }
                enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
                onDispose { }
            }
            GanadoProTheme(
                darkTheme = isDarkTheme,
                onToggleTheme = {
                    val next = !isDarkTheme
                    isDarkTheme = next
                    ThemePrefs.setDarkTheme(applicationContext, next)
                }
            ) {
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
    val lotsState by viewModel.lotsState.collectAsStateWithLifecycle()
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
    val lotsList = (lotsState as? UiState.Success)?.data.orEmpty()
    var strawCatalog by remember(context) { mutableStateOf(StrawCatalogStore.readAll(context)) }
    val strawRegistry = remember(inseminationsList, strawCatalog) {
        buildStrawRegistry(inseminationsList, strawCatalog)
    }
    val totalAvailableStraws = remember(strawRegistry) {
        strawRegistry.sumOf { it.cantidadDisponible.coerceAtLeast(0) }
    }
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
        calvingsState is UiState.Success &&
        lotsState is UiState.Success

    val currentBackupPayload = remember(
        animalsList,
        vaccinationsList,
        weightsList,
        sprayBathsList,
        inseminationsList,
        pregnanciesList,
        calvingsList,
        lotsList,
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
            sprayBaths = sprayBathsList,
            lots = lotsList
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

    var currentTab by rememberSaveable { mutableStateOf(GanadoTab.RESUMEN) }
    var sanidadSubTab by rememberSaveable { mutableIntStateOf(0) }
    var reproSubTab by rememberSaveable { mutableIntStateOf(0) }
    var activeModal by remember { mutableStateOf<ActiveFormModal?>(null) }
    var pendingChange by remember { mutableStateOf<PendingChangeRequest?>(null) }
    var showAccountDialog by rememberSaveable { mutableStateOf(false) }
    var showPrivacyPolicy by rememberSaveable { mutableStateOf(false) }
    var showDeleteAccountDialog by rememberSaveable { mutableStateOf(false) }
    var deleteConfirmText by rememberSaveable { mutableStateOf("") }
    var isDeletingAccount by remember { mutableStateOf(false) }
    var deleteAccountError by remember { mutableStateOf<String?>(null) }
    var showOnboardingGuide by rememberSaveable {
        mutableStateOf(!prefs.getBoolean(KEY_ONBOARDING_COMPLETED, false))
    }
    var showFarmProfileDialog by rememberSaveable(sessionKey) {
        mutableStateOf(
            prefs.getBoolean(KEY_ONBOARDING_COMPLETED, false) &&
                !farmProfile.profileConfigured &&
                farmProfile.farmName.isBlank()
        )
    }
    var showCalendarSheet by rememberSaveable { mutableStateOf(false) }
    var showDriveSheet by rememberSaveable { mutableStateOf(false) }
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

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)

    val activeSectionMeta = when (currentTab) {
        GanadoTab.RESUMEN -> ActiveSectionMeta(
            title = stringResource(R.string.nav_resumen),
            group = "",
            accent = PastureEmerald,
            icon = Icons.Filled.Dashboard
        )
        GanadoTab.INVENTARIO -> ActiveSectionMeta(
            title = stringResource(R.string.nav_inventario),
            group = "Principal",
            accent = PastureEmerald,
            icon = Icons.Filled.Pets
        )
        GanadoTab.DISTRIBUCION -> ActiveSectionMeta(
            title = stringResource(R.string.nav_distribucion),
            group = "Principal",
            accent = AzureBlue,
            icon = Icons.Filled.Layers
        )
        GanadoTab.BANCO_SEMEN -> ActiveSectionMeta(
            title = stringResource(R.string.nav_banco_semen),
            group = "Principal",
            accent = SlateCyan,
            icon = Icons.Filled.Science
        )
        GanadoTab.SANIDAD -> when (sanidadSubTab) {
            0 -> ActiveSectionMeta(
                title = "Vacunación",
                group = "Sanidad y Peso",
                accent = StatusHealthy,
                icon = Icons.Filled.Vaccines
            )
            1 -> ActiveSectionMeta(
                title = "Pesaje",
                group = "Sanidad y Peso",
                accent = RanchGold,
                icon = Icons.Filled.MonitorWeight
            )
            else -> ActiveSectionMeta(
                title = "Aspersión",
                group = "Sanidad y Peso",
                accent = SlateCyan,
                icon = Icons.Filled.WaterDrop
            )
        }
        GanadoTab.REPRODUCCION -> when (reproSubTab) {
            0 -> ActiveSectionMeta(
                title = "Servicio",
                group = "Reproducción",
                accent = StatusPregnancy,
                icon = Icons.Filled.Science
            )
            1 -> ActiveSectionMeta(
                title = "Preñez",
                group = "Reproducción",
                accent = StatusPregnancy,
                customIconRes = R.drawable.ic_cow_pregnant
            )
            else -> ActiveSectionMeta(
                title = "Partos",
                group = "Reproducción",
                accent = StatusCalving,
                customIconRes = R.drawable.ic_cow_calving
            )
        }
    }
    val farmHeaderName = buildHeaderDisplayTitle(
        farmName = farmProfile.farmName,
        fallbackAppName = stringResource(R.string.app_name)
    )
    val sectionBreadcrumb = if (activeSectionMeta.group.isNotBlank()) {
        "${activeSectionMeta.group} • $farmHeaderName"
    } else {
        farmProfile.ownerName.trim().takeIf { it.isNotBlank() }?.let { "$farmHeaderName • $it" } ?: farmHeaderName
    }

    val navigateTo: (GanadoTab, Int?, Int?) -> Unit = { tab, sanidadSub, reproSub ->
        if (sanidadSub != null) sanidadSubTab = sanidadSub
        if (reproSub != null) reproSubTab = reproSub
        currentTab = tab
        scope.launch { drawerState.close() }
    }

    if (drawerState.isOpen) {
        BackHandler {
            scope.launch { drawerState.close() }
        }
    } else if (currentTab != GanadoTab.RESUMEN) {
        BackHandler {
            currentTab = GanadoTab.RESUMEN
        }
    }

    val drawerItemColors = NavigationDrawerItemDefaults.colors(
        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
        selectedIconColor = MaterialTheme.colorScheme.primary,
        selectedTextColor = MaterialTheme.colorScheme.primary,
        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
        unselectedTextColor = MaterialTheme.colorScheme.onSurface,
        selectedBadgeColor = MaterialTheme.colorScheme.primary,
        unselectedBadgeColor = MaterialTheme.colorScheme.onSurfaceVariant
    )

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = true,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                drawerContentColor = MaterialTheme.colorScheme.onSurface,
                drawerTonalElevation = 0.dp,
                modifier = Modifier.widthIn(max = 310.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(horizontal = 12.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = buildHeaderDisplayTitle(
                                farmName = farmProfile.farmName,
                                fallbackAppName = stringResource(R.string.app_name)
                            ),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = farmProfile.ownerName.ifBlank { rancherName },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )

                    Text(
                        text = "PRINCIPAL",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                    )
                    NavigationDrawerItem(
                        label = { Text(stringResource(R.string.nav_resumen)) },
                        icon = {
                            Icon(
                                imageVector = if (currentTab == GanadoTab.RESUMEN) Icons.Filled.Dashboard else Icons.Outlined.Dashboard,
                                contentDescription = null
                            )
                        },
                        selected = currentTab == GanadoTab.RESUMEN,
                        onClick = { navigateTo(GanadoTab.RESUMEN, null, null) },
                        colors = drawerItemColors,
                        modifier = Modifier.testTag("nav_resumen")
                    )
                    NavigationDrawerItem(
                        label = { Text(stringResource(R.string.nav_inventario)) },
                        icon = {
                            Icon(
                                imageVector = if (currentTab == GanadoTab.INVENTARIO) Icons.Filled.Pets else Icons.Outlined.Pets,
                                contentDescription = null
                            )
                        },
                        badge = if (animalsList.isNotEmpty()) {
                            { Text("${animalsList.size}", style = MaterialTheme.typography.labelSmall) }
                        } else null,
                        selected = currentTab == GanadoTab.INVENTARIO,
                        onClick = { navigateTo(GanadoTab.INVENTARIO, null, null) },
                        colors = drawerItemColors,
                        modifier = Modifier.testTag("nav_inventario")
                    )
                    NavigationDrawerItem(
                        label = { Text(stringResource(R.string.nav_distribucion)) },
                        icon = {
                            Icon(
                                imageVector = if (currentTab == GanadoTab.DISTRIBUCION) Icons.Filled.Layers else Icons.Outlined.Layers,
                                contentDescription = null
                            )
                        },
                        badge = if (lotsList.isNotEmpty()) {
                            { Text("${lotsList.size}", style = MaterialTheme.typography.labelSmall) }
                        } else null,
                        selected = currentTab == GanadoTab.DISTRIBUCION,
                        onClick = { navigateTo(GanadoTab.DISTRIBUCION, null, null) },
                        colors = drawerItemColors,
                        modifier = Modifier.testTag("nav_distribucion")
                    )
                    NavigationDrawerItem(
                        label = { Text(stringResource(R.string.nav_banco_semen)) },
                        icon = {
                            Icon(
                                imageVector = if (currentTab == GanadoTab.BANCO_SEMEN) Icons.Filled.Science else Icons.Outlined.Science,
                                contentDescription = null
                            )
                        },
                        badge = if (totalAvailableStraws > 0) {
                            { Text("$totalAvailableStraws", style = MaterialTheme.typography.labelSmall) }
                        } else null,
                        selected = currentTab == GanadoTab.BANCO_SEMEN,
                        onClick = { navigateTo(GanadoTab.BANCO_SEMEN, null, null) },
                        colors = drawerItemColors,
                        modifier = Modifier.testTag("nav_banco_semen")
                    )

                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )

                    Text(
                        text = "SANIDAD Y PESO",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                    )
                    NavigationDrawerItem(
                        label = { Text("Vacunación") },
                        icon = { Icon(Icons.Default.Vaccines, contentDescription = null) },
                        selected = currentTab == GanadoTab.SANIDAD && sanidadSubTab == 0,
                        onClick = { navigateTo(GanadoTab.SANIDAD, 0, null) },
                        colors = drawerItemColors,
                        modifier = Modifier.testTag("nav_sanidad_vacunacion")
                    )
                    NavigationDrawerItem(
                        label = { Text("Pesaje") },
                        icon = { Icon(Icons.Default.MonitorWeight, contentDescription = null) },
                        selected = currentTab == GanadoTab.SANIDAD && sanidadSubTab == 1,
                        onClick = { navigateTo(GanadoTab.SANIDAD, 1, null) },
                        colors = drawerItemColors,
                        modifier = Modifier.testTag("nav_sanidad_pesaje")
                    )
                    NavigationDrawerItem(
                        label = { Text("Aspersión") },
                        icon = { Icon(Icons.Default.WaterDrop, contentDescription = null) },
                        selected = currentTab == GanadoTab.SANIDAD && sanidadSubTab == 2,
                        onClick = { navigateTo(GanadoTab.SANIDAD, 2, null) },
                        colors = drawerItemColors,
                        modifier = Modifier.testTag("nav_sanidad_aspersion")
                    )

                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )

                    Text(
                        text = "REPRODUCCIÓN",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                    )
                    NavigationDrawerItem(
                        label = { Text("Servicio") },
                        icon = { Icon(Icons.Default.Science, contentDescription = null) },
                        selected = currentTab == GanadoTab.REPRODUCCION && reproSubTab == 0,
                        onClick = { navigateTo(GanadoTab.REPRODUCCION, null, 0) },
                        colors = drawerItemColors,
                        modifier = Modifier.testTag("nav_repro_inseminacion")
                    )
                    NavigationDrawerItem(
                        label = { Text("Preñez") },
                        icon = {
                            Icon(
                                painter = painterResource(R.drawable.ic_cow_pregnant),
                                contentDescription = null,
                                modifier = Modifier.size(22.dp)
                            )
                        },
                        selected = currentTab == GanadoTab.REPRODUCCION && reproSubTab == 1,
                        onClick = { navigateTo(GanadoTab.REPRODUCCION, null, 1) },
                        colors = drawerItemColors,
                        modifier = Modifier.testTag("nav_repro_prenez")
                    )
                    NavigationDrawerItem(
                        label = { Text("Partos") },
                        icon = {
                            Icon(
                                painter = painterResource(R.drawable.ic_cow_calving),
                                contentDescription = null,
                                modifier = Modifier.size(22.dp)
                            )
                        },
                        selected = currentTab == GanadoTab.REPRODUCCION && reproSubTab == 2,
                        onClick = { navigateTo(GanadoTab.REPRODUCCION, null, 2) },
                        colors = drawerItemColors,
                        modifier = Modifier.testTag("nav_repro_partos")
                    )

                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )

                    var toolsExpanded by rememberSaveable { mutableStateOf(false) }
                    Surface(
                        color = Color.Transparent,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { toolsExpanded = !toolsExpanded }
                            .heightIn(min = 48.dp)
                            .testTag("drawer_tools_toggle")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "HERRAMIENTAS",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Icon(
                                imageVector = if (toolsExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = if (toolsExpanded) "Ocultar herramientas" else "Mostrar herramientas",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    AnimatedVisibility(
                        visible = toolsExpanded,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            NavigationDrawerItem(
                                label = { Text(stringResource(R.string.calendar_title)) },
                                icon = { Icon(Icons.Default.CalendarMonth, contentDescription = null) },
                                selected = false,
                                onClick = {
                                    scope.launch { drawerState.close() }
                                    showCalendarSheet = true
                                },
                                colors = drawerItemColors,
                                modifier = Modifier.testTag("drawer_calendar_item")
                            )
                            NavigationDrawerItem(
                                label = { Text(stringResource(R.string.drive_backup_title)) },
                                icon = { Icon(Icons.Default.Backup, contentDescription = null) },
                                selected = false,
                                onClick = {
                                    scope.launch { drawerState.close() }
                                    showDriveSheet = true
                                },
                                colors = drawerItemColors,
                                modifier = Modifier.testTag("drawer_drive_item")
                            )
                            NavigationDrawerItem(
                                label = { Text("Finca y cuenta") },
                                icon = { Icon(Icons.Default.Person, contentDescription = null) },
                                selected = false,
                                onClick = {
                                    scope.launch { drawerState.close() }
                                    showAccountDialog = true
                                },
                                colors = drawerItemColors,
                                modifier = Modifier.testTag("drawer_account_item")
                            )
                            NavigationDrawerItem(
                                label = { Text("Guía de uso") },
                                icon = { Icon(Icons.Default.School, contentDescription = null) },
                                selected = false,
                                onClick = {
                                    scope.launch { drawerState.close() }
                                    showOnboardingGuide = true
                                },
                                colors = drawerItemColors,
                                modifier = Modifier.testTag("drawer_onboarding_guide_item")
                            )
                            val themeController = LocalThemeController.current
                            NavigationDrawerItem(
                                label = {
                                    Text(if (themeController.isDarkTheme) "Cambiar a modo claro" else "Cambiar a modo oscuro")
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (themeController.isDarkTheme) Icons.Default.LightMode else Icons.Default.DarkMode,
                                        contentDescription = null
                                    )
                                },
                                selected = false,
                                onClick = {
                                    themeController.onToggleTheme()
                                },
                                colors = drawerItemColors,
                                modifier = Modifier.testTag("drawer_theme_toggle_item")
                            )
                        }
                    }
                }
            }
        }
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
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
                                .heightIn(min = 56.dp)
                                .padding(start = 4.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = { scope.launch { drawerState.open() } },
                                modifier = Modifier.testTag("open_navigation_drawer_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Menu,
                                    contentDescription = "Abrir menú",
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = activeSectionMeta.accent.copy(alpha = 0.14f),
                                modifier = Modifier.size(32.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    when {
                                        activeSectionMeta.customIconRes != null -> Icon(
                                            painter = painterResource(activeSectionMeta.customIconRes),
                                            contentDescription = null,
                                            tint = activeSectionMeta.accent,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        activeSectionMeta.icon != null -> Icon(
                                            imageVector = activeSectionMeta.icon,
                                            contentDescription = null,
                                            tint = activeSectionMeta.accent,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(0.dp)
                            ) {
                                Text(
                                    text = activeSectionMeta.title,
                                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp),
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.testTag("top_bar_section_title")
                                )
                                Text(
                                    text = sectionBreadcrumb,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.testTag("top_bar_farm_title")
                                )
                            }
                            IconButton(
                                onClick = { showDriveSheet = true },
                                modifier = Modifier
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
                            IconButton(
                                onClick = { showAccountDialog = true },
                                modifier = Modifier
                                    .testTag("account_action_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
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
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .size(8.dp)
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(
                                                if (isCloudSession && isOnline) StatusHealthy else StatusWarning
                                            )
                                    )
                                }
                            }
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(activeSectionMeta.accent.copy(alpha = 0.55f))
                        )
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
                                weights = weightsList,
                                sprayBaths = sprayBathsList,
                                lots = lotsList,
                                strawRegistry = strawRegistry,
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
                                onNavigateToWeights = {
                                    sanidadSubTab = 1
                                    currentTab = GanadoTab.SANIDAD
                                },
                                onNavigateToServices = {
                                    reproSubTab = 0
                                    currentTab = GanadoTab.REPRODUCCION
                                },
                                onNavigateToDistribution = {
                                    currentTab = GanadoTab.DISTRIBUCION
                                },
                                onNavigateToStraws = {
                                    currentTab = GanadoTab.BANCO_SEMEN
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
                                onDeleteAnimal = { id ->
                                    val target = animalsList.firstOrNull { it.id == id }
                                    val label = target?.let { formatAnimalLabel(it.arete, it.nombre) } ?: "este animal"
                                    pendingChange = PendingChangeRequest(
                                        type = ChangeActionType.DELETE,
                                        title = "Eliminar animal",
                                        summary = "Se eliminará $label del inventario.",
                                        details = listOfNotNull(
                                            target?.raza?.takeIf { it.isNotBlank() }?.let { "Raza: $it" },
                                            target?.categoria?.takeIf { it.isNotBlank() }?.let {
                                                "Categoría: ${AnimalCategory.fromRaw(it).label}"
                                            }
                                        ),
                                        onConfirm = { viewModel.deleteAnimal(id) }
                                    )
                                },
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
                                onEditVaccination = { rec -> activeModal = ActiveFormModal.VaccinationModal(initial = rec) },
                                onEditWeight = { rec -> activeModal = ActiveFormModal.WeightModal(initial = rec) },
                                onEditSprayBath = { rec -> activeModal = ActiveFormModal.SprayBathModal(initial = rec) },
                                onOpenAddEngordeAnimal = {
                                    activeModal = ActiveFormModal.AnimalModal(defaultCategory = AnimalCategory.ENGORDE)
                                },
                                onAddEngordeCheckup = { animal, existingCount, wRec, vRec, onDone ->
                                    val animalLabel = formatAnimalLabel(animal.arete, animal.nombre)
                                    val details = buildList {
                                        wRec?.let { add("Peso: ${it.pesoKg} kg (${formatDisplayDate(it.fechaPesaje)})") }
                                        vRec?.let { add("Vacuna: ${it.vacuna} (${formatDisplayDate(it.fechaAplicacion)})") }
                                    }
                                    pendingChange = PendingChangeRequest(
                                        type = ChangeActionType.ADD,
                                        title = "Añadir control de engorde",
                                        summary = "Se registrará un nuevo control para $animalLabel.",
                                        details = details,
                                        onConfirm = {
                                            viewModel.addEngordeCheckup(animal, existingCount, wRec, vRec, onDone)
                                        }
                                    )
                                },
                                onUpdateEngordeClassification = { animal, classification ->
                                    val current = EngordeClassification.fromRaw(animal.clasificacionEngorde)
                                    if (current == classification && animal.clasificacionEngorde == classification.name) {
                                        return@SanidadPesoScreen
                                    }
                                    val animalLabel = formatAnimalLabel(animal.arete, animal.nombre)
                                    pendingChange = PendingChangeRequest(
                                        type = ChangeActionType.UPDATE,
                                        title = "Modificar clasificación",
                                        summary = "Se cambiará la clasificación de engorde de $animalLabel.",
                                        details = listOf(
                                            "Anterior: ${current.label}",
                                            "Nueva: ${classification.label}"
                                        ),
                                        onConfirm = {
                                            viewModel.updateEngordeClassification(animal, classification)
                                        }
                                    )
                                },
                                onDeleteVaccination = { id ->
                                    val target = vaccinationsList.firstOrNull { it.id == id }
                                    pendingChange = PendingChangeRequest(
                                        type = ChangeActionType.DELETE,
                                        title = "Eliminar vacunación",
                                        summary = if (target != null) {
                                            "Se eliminará la vacuna ${target.vacuna} de ${formatAnimalLabel(target.animalArete, target.animalNombre)}."
                                        } else {
                                            "Se eliminará este registro de vacunación."
                                        },
                                        details = listOfNotNull(
                                            target?.fechaAplicacion?.takeIf { it.isNotBlank() }?.let {
                                                "Fecha: ${formatDisplayDate(it)}"
                                            }
                                        ),
                                        onConfirm = { viewModel.deleteVaccination(id) }
                                    )
                                },
                                onDeleteWeight = { id ->
                                    val target = weightsList.firstOrNull { it.id == id }
                                    pendingChange = PendingChangeRequest(
                                        type = ChangeActionType.DELETE,
                                        title = "Eliminar pesaje",
                                        summary = if (target != null) {
                                            "Se eliminará el pesaje de ${target.pesoKg} kg de ${formatAnimalLabel(target.animalArete, target.animalNombre)}."
                                        } else {
                                            "Se eliminará este registro de pesaje."
                                        },
                                        details = listOfNotNull(
                                            target?.fechaPesaje?.takeIf { it.isNotBlank() }?.let {
                                                "Fecha: ${formatDisplayDate(it)}"
                                            }
                                        ),
                                        onConfirm = { viewModel.deleteWeightRecord(id) }
                                    )
                                },
                                onDeleteSprayBath = { id ->
                                    val target = sprayBathsList.firstOrNull { it.id == id }
                                    pendingChange = PendingChangeRequest(
                                        type = ChangeActionType.DELETE,
                                        title = "Eliminar baño de aspersión",
                                        summary = if (target != null) {
                                            "Se eliminará el baño con ${target.componente} de ${formatAnimalLabel(target.animalArete, target.animalNombre)}."
                                        } else {
                                            "Se eliminará este registro de baño de aspersión."
                                        },
                                        details = listOfNotNull(
                                            target?.fechaAplicacion?.takeIf { it.isNotBlank() }?.let {
                                                "Fecha: ${formatDisplayDate(it)}"
                                            }
                                        ),
                                        onConfirm = { viewModel.deleteSprayBath(id) }
                                    )
                                }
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
                                onEditInsemination = { rec ->
                                    activeModal = ActiveFormModal.InseminationModal(initial = rec)
                                },
                                onOpenAddPregnancy = { activeModal = ActiveFormModal.PregnancyModal },
                                onOpenAddCalving = { cow, preg ->
                                    activeModal = ActiveFormModal.CalvingModal(cow, preg)
                                },
                                onConfirmInseminationOutcome = { rec, res, fConf, fParto, meses ->
                                    val cowLabel = formatAnimalLabel(rec.vacaArete, rec.vacaNombre)
                                    pendingChange = PendingChangeRequest(
                                        type = ChangeActionType.UPDATE,
                                        title = "Modificar resultado de servicio",
                                        summary = if (res == InseminationResult.POSITIVA) {
                                            "Se marcará el servicio de $cowLabel como preñez confirmada."
                                        } else {
                                            "Se marcará el servicio de $cowLabel como fallido."
                                        },
                                        details = buildList {
                                            add("Servicio: ${formatDisplayDate(rec.fechaInseminacion)}")
                                            if (fConf.isNotBlank()) add("Confirmación: ${formatDisplayDate(fConf)}")
                                            if (res == InseminationResult.POSITIVA && fParto.isNotBlank()) {
                                                add("Parto probable: ${formatDisplayDate(fParto)}")
                                            }
                                        },
                                        onConfirm = {
                                            viewModel.confirmInseminationOutcome(rec, res, fConf, fParto, meses)
                                        }
                                    )
                                },
                                onUpdatePregnancy = { preg, meses, status, fecha, notas, fInsem, fConf, toro, pureza, tipoServ ->
                                    val cowLabel = formatAnimalLabel(preg.vacaArete, preg.vacaNombre)
                                    pendingChange = PendingChangeRequest(
                                        type = ChangeActionType.UPDATE,
                                        title = "Modificar seguimiento de preñez",
                                        summary = "Se actualizará la preñez de $cowLabel.",
                                        details = buildList {
                                            add("Estado: ${status.label}")
                                            add("Gestación: $meses mes(es)")
                                            if (toro.isNotBlank()) add("Toro / padre: $toro")
                                            if (fecha.isNotBlank()) add("Parto probable: ${formatDisplayDate(fecha)}")
                                        },
                                        onConfirm = {
                                            viewModel.updatePregnancy(
                                                pregnancy = preg,
                                                newMonths = meses,
                                                newStatus = status,
                                                newExpectedDate = fecha,
                                                newNotes = notas,
                                                newServiceDate = fInsem,
                                                newConfirmationDate = fConf,
                                                newBull = toro,
                                                newBullPurity = pureza,
                                                newServiceType = tipoServ
                                            )
                                        }
                                    )
                                },
                                onCompleteCalving = { calv, fechaParto, status, tipo, crias, sexo, peso, obs ->
                                    val cowLabel = formatAnimalLabel(calv.vacaArete, calv.vacaNombre)
                                    pendingChange = PendingChangeRequest(
                                        type = ChangeActionType.UPDATE,
                                        title = "Modificar registro de parto",
                                        summary = "Se actualizará el parto de $cowLabel.",
                                        details = buildList {
                                            if (fechaParto.isNotBlank()) add("Fecha: ${formatDisplayDate(fechaParto)}")
                                            add("Estado: ${status.label}")
                                            add("Tipo: ${tipo.label}")
                                            add("Crías vivas: $crias (${sexo.label})")
                                            if (peso > 0.0) add("Peso cría: $peso kg")
                                        },
                                        onConfirm = {
                                            viewModel.completeCalving(
                                                calving = calv,
                                                newStatus = status,
                                                tipoParto = tipo,
                                                criasVivas = crias,
                                                sexoCria = sexo,
                                                pesoCriaKg = peso,
                                                observaciones = obs,
                                                newDate = fechaParto
                                            )
                                        }
                                    )
                                },
                                onDeleteInsemination = { id ->
                                    val target = inseminationsList.firstOrNull { it.id == id }
                                    val code = target?.codigoPajilla.orEmpty()
                                    pendingChange = PendingChangeRequest(
                                        type = ChangeActionType.DELETE,
                                        title = "Eliminar servicio",
                                        summary = if (target != null) {
                                            "Se eliminará el servicio de ${formatAnimalLabel(target.vacaArete, target.vacaNombre)}."
                                        } else {
                                            "Se eliminará este registro de servicio."
                                        },
                                        details = buildList {
                                            target?.fechaInseminacion?.takeIf { it.isNotBlank() }?.let {
                                                add("Fecha: ${formatDisplayDate(it)}")
                                            }
                                            if (code.isNotBlank()) {
                                                add("Pajuela $code: se devolverá 1 unidad al Banco de Semen")
                                            }
                                        },
                                        onConfirm = {
                                            viewModel.deleteInsemination(id) {
                                                if (code.isNotBlank()) {
                                                    strawCatalog = StrawCatalogStore.restore(context, code, 1)
                                                }
                                            }
                                        }
                                    )
                                },
                                onDeletePregnancy = { id ->
                                    val target = pregnanciesList.firstOrNull { it.id == id }
                                    pendingChange = PendingChangeRequest(
                                        type = ChangeActionType.DELETE,
                                        title = "Eliminar preñez",
                                        summary = if (target != null) {
                                            "Se eliminará el seguimiento de preñez de ${formatAnimalLabel(target.vacaArete, target.vacaNombre)}."
                                        } else {
                                            "Se eliminará este registro de preñez."
                                        },
                                        details = listOfNotNull(
                                            target?.fechaProbableParto?.takeIf { it.isNotBlank() }?.let {
                                                "Parto probable: ${formatDisplayDate(it)}"
                                            }
                                        ),
                                        onConfirm = { viewModel.deletePregnancy(id) }
                                    )
                                },
                                onDeleteCalving = { id ->
                                    val target = calvingsList.firstOrNull { it.id == id }
                                    pendingChange = PendingChangeRequest(
                                        type = ChangeActionType.DELETE,
                                        title = "Eliminar parto",
                                        summary = if (target != null) {
                                            "Se eliminará el parto de ${formatAnimalLabel(target.vacaArete, target.vacaNombre)}."
                                        } else {
                                            "Se eliminará este registro de parto."
                                        },
                                        details = listOfNotNull(
                                            target?.fechaParto?.takeIf { it.isNotBlank() }?.let {
                                                "Fecha: ${formatDisplayDate(it)}"
                                            }
                                        ),
                                        onConfirm = { viewModel.deleteCalving(id) }
                                    )
                                }
                            )

                            GanadoTab.DISTRIBUCION -> DistribucionScreen(
                                lotsState = lotsState,
                                animals = animalsList,
                                displayMode = displayMode,
                                isSaving = isSaving,
                                onDisplayModeChange = handleDisplayModeChange,
                                onOpenAddLot = { activeModal = ActiveFormModal.LotModal() },
                                onEditLot = { lot -> activeModal = ActiveFormModal.LotModal(lot) },
                                onDeleteLot = { id ->
                                    val target = lotsList.firstOrNull { it.id == id }
                                    pendingChange = PendingChangeRequest(
                                        type = ChangeActionType.DELETE,
                                        title = "Eliminar lote",
                                        summary = if (target != null) {
                                            "Se eliminará el lote \"${target.nombre}\". Los animales no se eliminarán del inventario."
                                        } else {
                                            "Se eliminará este lote."
                                        },
                                        details = buildList {
                                            target?.ubicacion?.takeIf { it.isNotBlank() }?.let { add("Ubicación: $it") }
                                            target?.let {
                                                add("Animales: ${formatChangeCountLabel(it.animalIds.size, "animal", "animales")}")
                                            }
                                        },
                                        onConfirm = { viewModel.deleteLot(id) }
                                    )
                                }
                            )

                            GanadoTab.BANCO_SEMEN -> BancoDeSemenScreen(
                                entries = strawRegistry,
                                displayMode = displayMode,
                                onDisplayModeChange = handleDisplayModeChange,
                                onUseStraw = { straw ->
                                    activeModal = ActiveFormModal.InseminationModal(prefillStraw = straw)
                                },
                                onSaveStraw = { item, addToExisting, clearImageIfBlank ->
                                    val normalizedItem = item.copy(
                                        fechaRegistro = item.fechaRegistro.ifBlank { todayIsoDate() }
                                    )
                                    val existingEntry = strawCatalog.firstOrNull {
                                        normalizeStrawCode(it.codigo) == normalizeStrawCode(normalizedItem.codigo)
                                    }
                                    val newPhotoPath = normalizedItem.imageUrl.trim()
                                    val isNewTempPhoto = newPhotoPath.isNotEmpty() &&
                                        newPhotoPath != existingEntry?.imageUrl.orEmpty()
                                    val details = buildList {
                                        add("Código: ${normalizedItem.codigo}")
                                        if (normalizedItem.nombre.isNotBlank()) add("Nombre: ${normalizedItem.nombre}")
                                        if (normalizedItem.raza.isNotBlank()) add("Raza: ${normalizedItem.raza}")
                                        if (normalizedItem.fechaRegistro.isNotBlank()) {
                                            add("Fecha de registro: ${formatDisplayDate(normalizedItem.fechaRegistro)}")
                                        }
                                        add(
                                            if (addToExisting) "Cantidad a sumar: +${normalizedItem.cantidad}"
                                            else "Nueva cantidad disponible: ${normalizedItem.cantidad}"
                                        )
                                        if (isNewTempPhoto) {
                                            val sizeBytes = BullPhotoStorage.getPhotoFileSize(context, newPhotoPath)
                                            if (sizeBytes > 0L) {
                                                add("Foto optimizada: ${BullPhotoStorage.formatFileSize(sizeBytes)}")
                                            } else {
                                                add("Foto: adjunta")
                                            }
                                        } else if (clearImageIfBlank && !existingEntry?.imageUrl.isNullOrBlank()) {
                                            add("Foto: se quitará")
                                        }
                                    }
                                    pendingChange = PendingChangeRequest(
                                        type = if (addToExisting) ChangeActionType.ADD else ChangeActionType.UPDATE,
                                        title = if (addToExisting) "Añadir pajuela" else "Modificar pajuela",
                                        summary = if (addToExisting) {
                                            "Se añadirá la pajuela ${normalizedItem.codigo} al Banco de Semen."
                                        } else {
                                            "Se actualizarán los datos de la pajuela ${normalizedItem.codigo} en el Banco de Semen."
                                        },
                                        details = details,
                                        onConfirm = {
                                            strawCatalog = StrawCatalogStore.addOrUpdate(
                                                context = context,
                                                item = normalizedItem,
                                                addToExistingQuantity = addToExisting,
                                                clearImageIfBlank = clearImageIfBlank
                                            )
                                            val msg = if (addToExisting) {
                                                "Pajuela ${normalizedItem.codigo} (+${normalizedItem.cantidad}) guardada en Banco de Semen"
                                            } else {
                                                "Pajuela ${normalizedItem.codigo} actualizada (${normalizedItem.cantidad} disp.)"
                                            }
                                            viewModel.showFeedback(msg)
                                        },
                                        onReject = if (isNewTempPhoto) {
                                            { BullPhotoStorage.deletePhoto(context, newPhotoPath) }
                                        } else null
                                    )
                                },
                                onRemoveUnusedStraw = { code ->
                                    val target = strawRegistry.firstOrNull {
                                        normalizeStrawCode(it.codigo) == normalizeStrawCode(code)
                                    }
                                    pendingChange = PendingChangeRequest(
                                        type = ChangeActionType.DELETE,
                                        title = "Eliminar pajuela",
                                        summary = "Se quitará la pajuela $code del Banco de Semen.",
                                        details = buildList {
                                            target?.displayName?.takeIf { it.isNotBlank() }?.let { add("Nombre: $it") }
                                            target?.displayBreed?.takeIf { it.isNotBlank() }?.let { add("Raza: $it") }
                                            target?.fechaRegistro?.takeIf { it.isNotBlank() }?.let {
                                                add("Fecha de registro: ${formatDisplayDate(it)}")
                                            }
                                            target?.let { add("Cantidad actual: ${it.cantidadDisponible}") }
                                        },
                                        onConfirm = {
                                            strawCatalog = StrawCatalogStore.remove(context, code)
                                            viewModel.showFeedback("Pajuela $code quitada del Banco de Semen")
                                        }
                                    )
                                }
                            )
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
                val isNew = animal.id.isBlank()
                val label = formatAnimalLabel(animal.arete, animal.nombre)
                pendingChange = PendingChangeRequest(
                    type = if (isNew) ChangeActionType.ADD else ChangeActionType.UPDATE,
                    title = if (isNew) "Añadir animal" else "Modificar animal",
                    summary = if (isNew) {
                        "Se registrará $label en el inventario."
                    } else {
                        "Se guardarán las modificaciones de $label."
                    },
                    details = buildList {
                        add("Categoría: ${AnimalCategory.fromRaw(animal.categoria).label}")
                        if (animal.raza.isNotBlank()) add("Raza: ${animal.raza}")
                        if (animal.pesoActualKg > 0.0) add("Peso: ${animal.pesoActualKg} kg")
                        if (animal.categoria == AnimalCategory.VACA.name && animal.sexo == AnimalSex.HEMBRA.name) {
                            add("Número de partos: ${animal.numeroPartos}")
                            if (animal.promedioLecheKgDia > 0.0) {
                                add(String.format(java.util.Locale.US, "Leche prom.: %.1f kg/día", animal.promedioLecheKgDia))
                            }
                        }
                    },
                    onConfirm = { viewModel.saveAnimal(animal) { activeModal = null } }
                )
            }
        )
        is ActiveFormModal.VaccinationModal -> VaccinationFormSheet(
            animals = animalsList,
            preselectedAnimals = modal.preselected,
            initialRecord = modal.initial,
            isSaving = isSaving,
            onDismiss = { activeModal = null },
            onSaveBatch = { records ->
                val first = records.firstOrNull()
                val editing = modal.initial
                if (editing != null && first != null) {
                    val updated = first.copy(id = editing.id)
                    pendingChange = PendingChangeRequest(
                        type = ChangeActionType.UPDATE,
                        title = "Modificar vacunación",
                        summary = "Se actualizará la vacunación de ${formatAnimalLabel(updated.animalArete, updated.animalNombre)}.",
                        details = buildList {
                            updated.vacuna.takeIf { it.isNotBlank() }?.let { add("Vacuna: $it") }
                            updated.fechaAplicacion.takeIf { it.isNotBlank() }?.let {
                                add("Fecha: ${formatDisplayDate(it)}")
                            }
                            updated.dosis.takeIf { it.isNotBlank() }?.let { add("Dosis: $it") }
                        },
                        onConfirm = { viewModel.updateVaccination(updated) { activeModal = null } }
                    )
                } else {
                    pendingChange = PendingChangeRequest(
                        type = ChangeActionType.ADD,
                        title = "Añadir vacunación",
                        summary = "Se registrará vacunación para ${formatChangeCountLabel(records.size, "animal", "animales")}.",
                        details = buildList {
                            first?.vacuna?.takeIf { it.isNotBlank() }?.let { add("Vacuna: $it") }
                            first?.fechaAplicacion?.takeIf { it.isNotBlank() }?.let {
                                add("Fecha: ${formatDisplayDate(it)}")
                            }
                            if (records.size == 1 && first != null) {
                                add("Animal: ${formatAnimalLabel(first.animalArete, first.animalNombre)}")
                            }
                        },
                        onConfirm = { viewModel.addVaccinations(records) { activeModal = null } }
                    )
                }
            }
        )
        is ActiveFormModal.WeightModal -> WeightFormSheet(
            animals = if (modal.engordeOnly) {
                animalsList.filter { it.categoria == AnimalCategory.ENGORDE.name }
            } else {
                animalsList
            },
            preselectedAnimals = modal.preselected,
            initialRecord = modal.initial,
            isSaving = isSaving,
            onDismiss = { activeModal = null },
            onSaveBatch = { records ->
                val first = records.firstOrNull()
                val editing = modal.initial
                if (editing != null && first != null) {
                    val updated = first.copy(id = editing.id)
                    pendingChange = PendingChangeRequest(
                        type = ChangeActionType.UPDATE,
                        title = "Modificar pesaje",
                        summary = "Se actualizará el pesaje de ${formatAnimalLabel(updated.animalArete, updated.animalNombre)}.",
                        details = buildList {
                            add("Peso: ${updated.pesoKg} kg")
                            updated.fechaPesaje.takeIf { it.isNotBlank() }?.let {
                                add("Fecha: ${formatDisplayDate(it)}")
                            }
                        },
                        onConfirm = { viewModel.updateWeightRecord(updated) { activeModal = null } }
                    )
                } else {
                    pendingChange = PendingChangeRequest(
                        type = ChangeActionType.ADD,
                        title = "Añadir pesaje",
                        summary = "Se registrará pesaje para ${formatChangeCountLabel(records.size, "animal", "animales")}.",
                        details = buildList {
                            if (records.size == 1 && first != null) {
                                add("Animal: ${formatAnimalLabel(first.animalArete, first.animalNombre)}")
                                add("Peso: ${first.pesoKg} kg")
                            }
                            first?.fechaPesaje?.takeIf { it.isNotBlank() }?.let {
                                add("Fecha: ${formatDisplayDate(it)}")
                            }
                        },
                        onConfirm = { viewModel.addWeightRecords(records) { activeModal = null } }
                    )
                }
            }
        )
        is ActiveFormModal.SprayBathModal -> SprayBathFormSheet(
            animals = animalsList,
            preselectedAnimals = modal.preselected,
            initialRecord = modal.initial,
            isSaving = isSaving,
            onDismiss = { activeModal = null },
            onSaveBatch = { records ->
                val first = records.firstOrNull()
                val editing = modal.initial
                if (editing != null && first != null) {
                    val updated = first.copy(id = editing.id)
                    pendingChange = PendingChangeRequest(
                        type = ChangeActionType.UPDATE,
                        title = "Modificar baño de aspersión",
                        summary = "Se actualizará el baño de ${formatAnimalLabel(updated.animalArete, updated.animalNombre)}.",
                        details = buildList {
                            updated.componente.takeIf { it.isNotBlank() }?.let { add("Componente: $it") }
                            updated.fechaAplicacion.takeIf { it.isNotBlank() }?.let {
                                add("Fecha: ${formatDisplayDate(it)}")
                            }
                        },
                        onConfirm = { viewModel.updateSprayBath(updated) { activeModal = null } }
                    )
                } else {
                    pendingChange = PendingChangeRequest(
                        type = ChangeActionType.ADD,
                        title = "Añadir baño de aspersión",
                        summary = "Se registrará baño de aspersión para ${formatChangeCountLabel(records.size, "animal", "animales")}.",
                        details = buildList {
                            first?.componente?.takeIf { it.isNotBlank() }?.let { add("Componente: $it") }
                            first?.fechaAplicacion?.takeIf { it.isNotBlank() }?.let {
                                add("Fecha: ${formatDisplayDate(it)}")
                            }
                            if (records.size == 1 && first != null) {
                                add("Animal: ${formatAnimalLabel(first.animalArete, first.animalNombre)}")
                            }
                        },
                        onConfirm = { viewModel.addSprayBaths(records) { activeModal = null } }
                    )
                }
            }
        )
        is ActiveFormModal.InseminationModal -> InseminationFormSheet(
            females = femalesList,
            bulls = bullsList,
            preselectedCows = modal.preselectedCows,
            existingStraws = strawRegistry,
            initialStraw = modal.prefillStraw,
            initialRecord = modal.initial,
            onAddStrawCatalogItem = { item ->
                val normalizedItem = item.copy(
                    fechaRegistro = item.fechaRegistro.ifBlank { todayIsoDate() }
                )
                pendingChange = PendingChangeRequest(
                    type = ChangeActionType.ADD,
                    title = "Añadir pajuela",
                    summary = "Se añadirá la pajuela ${normalizedItem.codigo} al Banco de Semen.",
                    details = buildList {
                        if (normalizedItem.nombre.isNotBlank()) add("Nombre: ${normalizedItem.nombre}")
                        if (normalizedItem.raza.isNotBlank()) add("Raza: ${normalizedItem.raza}")
                        add("Fecha de registro: ${formatDisplayDate(normalizedItem.fechaRegistro)}")
                        add("Cantidad a añadir: +${normalizedItem.cantidad}")
                    },
                    onConfirm = {
                        strawCatalog = StrawCatalogStore.addOrUpdate(
                            context = context,
                            item = normalizedItem,
                            addToExistingQuantity = true
                        )
                        viewModel.showFeedback("Pajuela ${normalizedItem.codigo} añadida al Banco de Semen")
                    }
                )
            },
            isSaving = isSaving,
            onDismiss = { activeModal = null },
            onSaveBatch = { records ->
                val first = records.firstOrNull()
                val editing = modal.initial
                if (editing != null && first != null) {
                    val updated = first.copy(id = editing.id)
                    val oldCode = editing.codigoPajilla.trim().takeIf { it.isNotBlank() }?.let(::normalizeStrawCode)
                    val newCode = updated.codigoPajilla.trim().takeIf { it.isNotBlank() }?.let(::normalizeStrawCode)
                    val strawChanged = oldCode != newCode
                    pendingChange = PendingChangeRequest(
                        type = ChangeActionType.UPDATE,
                        title = "Modificar servicio",
                        summary = "Se actualizará el servicio de ${formatAnimalLabel(updated.vacaArete, updated.vacaNombre)}.",
                        details = buildList {
                            updated.toroRaza.takeIf { it.isNotBlank() }?.let { add("Toro / raza: $it") }
                            updated.fechaInseminacion.takeIf { it.isNotBlank() }?.let {
                                add("Fecha: ${formatDisplayDate(it)}")
                            }
                            add("Resultado: ${InseminationResult.fromRaw(updated.resultado).label}")
                            if (strawChanged) {
                                if (oldCode != null) add("Pajuela anterior $oldCode: se devolverá 1 unidad")
                                if (newCode != null) add("Pajuela nueva $newCode: se descontará 1 unidad")
                            }
                        },
                        onConfirm = {
                            viewModel.updateInsemination(updated) {
                                if (strawChanged) {
                                    if (oldCode != null) {
                                        strawCatalog = StrawCatalogStore.restore(context, oldCode, 1)
                                    }
                                    if (newCode != null) {
                                        strawCatalog = StrawCatalogStore.consumeBatch(context, mapOf(newCode to 1))
                                    }
                                }
                                activeModal = null
                            }
                        }
                    )
                } else {
                    val consumedByCode = records
                        .filter { it.codigoPajilla.isNotBlank() }
                        .groupingBy { normalizeStrawCode(it.codigoPajilla) }
                        .eachCount()
                    pendingChange = PendingChangeRequest(
                        type = ChangeActionType.ADD,
                        title = "Añadir servicio",
                        summary = "Se registrará servicio para ${formatChangeCountLabel(records.size, "hembra", "hembras")}.",
                        details = buildList {
                            first?.toroRaza?.takeIf { it.isNotBlank() }?.let { add("Toro / raza: $it") }
                            first?.fechaInseminacion?.takeIf { it.isNotBlank() }?.let {
                                add("Fecha: ${formatDisplayDate(it)}")
                            }
                            consumedByCode.forEach { (code, count) ->
                                add("Pajuela $code: se descontará ${formatChangeCountLabel(count, "unidad", "unidades")}")
                            }
                        },
                        onConfirm = {
                            viewModel.addInseminations(records) {
                                if (consumedByCode.isNotEmpty()) {
                                    strawCatalog = StrawCatalogStore.consumeBatch(context, consumedByCode)
                                }
                                activeModal = null
                            }
                        }
                    )
                }
            }
        )
        is ActiveFormModal.PregnancyModal -> PregnancyFormSheet(
            females = femalesList,
            bulls = bullsList,
            inseminations = inseminationsList,
            isSaving = isSaving,
            onDismiss = { activeModal = null },
            onSave = { record ->
                pendingChange = PendingChangeRequest(
                    type = ChangeActionType.ADD,
                    title = "Añadir preñez",
                    summary = "Se registrará la preñez de ${formatAnimalLabel(record.vacaArete, record.vacaNombre)}.",
                    details = buildList {
                        add("Gestación: ${record.mesesGestacion} mes(es)")
                        if (record.fechaProbableParto.isNotBlank()) {
                            add("Parto probable: ${formatDisplayDate(record.fechaProbableParto)}")
                        }
                    },
                    onConfirm = { viewModel.addPregnancy(record) { activeModal = null } }
                )
            }
        )
        is ActiveFormModal.CalvingModal -> CalvingFormSheet(
            females = femalesList,
            preselectedCow = modal.preselectedCow,
            linkedPregnancy = modal.linkedPregnancy,
            isSaving = isSaving,
            onDismiss = { activeModal = null },
            onSave = { record ->
                pendingChange = PendingChangeRequest(
                    type = ChangeActionType.ADD,
                    title = "Añadir parto",
                    summary = "Se registrará el parto de ${formatAnimalLabel(record.vacaArete, record.vacaNombre)}.",
                    details = buildList {
                        if (record.fechaParto.isNotBlank()) add("Fecha: ${formatDisplayDate(record.fechaParto)}")
                        add("Crías vivas: ${record.criasVivas}")
                    },
                    onConfirm = { viewModel.addCalving(record) { activeModal = null } }
                )
            }
        )
        is ActiveFormModal.LotModal -> LotFormSheet(
            initialLot = modal.initial,
            allAnimals = animalsList,
            existingLots = lotsList,
            isSaving = isSaving,
            onDismiss = { activeModal = null },
            onSave = { lot ->
                val isNew = lot.id.isBlank()
                pendingChange = PendingChangeRequest(
                    type = if (isNew) ChangeActionType.ADD else ChangeActionType.UPDATE,
                    title = if (isNew) "Añadir lote" else "Modificar lote",
                    summary = if (isNew) {
                        "Se creará el lote \"${lot.nombre}\"."
                    } else {
                        "Se guardarán los cambios del lote \"${lot.nombre}\"."
                    },
                    details = buildList {
                        add("Animales: ${formatChangeCountLabel(lot.animalIds.size, "animal", "animales")}")
                        if (lot.ubicacion.isNotBlank()) add("Ubicación: ${lot.ubicacion}")
                        if (lot.fecha.isNotBlank()) add("Fecha: ${formatDisplayDate(lot.fecha)}")
                    },
                    onConfirm = { viewModel.saveLot(lot) { activeModal = null } }
                )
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
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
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
                    if (BuildConfig.UPDATE_MANIFEST_URL.isNotBlank()) {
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
                                        AppUpdateCheckResult.NotConfigured -> Unit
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
                    }
                    val accountThemeController = LocalThemeController.current
                    OutlinedButton(
                        onClick = accountThemeController.onToggleTheme,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("account_theme_toggle_button")
                    ) {
                        Icon(
                            imageVector = if (accountThemeController.isDarkTheme) Icons.Default.LightMode else Icons.Default.DarkMode,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (accountThemeController.isDarkTheme) "Modo claro" else "Modo oscuro",
                            maxLines = 1
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            showAccountDialog = false
                            showOnboardingGuide = true
                        },
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("account_onboarding_guide_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.School,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Ver guía rápida", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = {
                            showAccountDialog = false
                            showPrivacyPolicy = true
                        },
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("account_privacy_policy_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Shield,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Política de privacidad", maxLines = 1)
                    }
                    TextButton(
                        onClick = {
                            showAccountDialog = false
                            deleteConfirmText = ""
                            deleteAccountError = null
                            showDeleteAccountDialog = true
                        },
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("delete_account_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteForever,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isCloudSession) "Eliminar cuenta y datos" else "Eliminar todos los datos locales",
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

    if (showOnboardingGuide) {
        OnboardingGuideSheet(
            onFinish = {
                val wasCompleted = prefs.getBoolean(KEY_ONBOARDING_COMPLETED, false)
                prefs.edit().putBoolean(KEY_ONBOARDING_COMPLETED, true).apply()
                showOnboardingGuide = false
                if (!wasCompleted && !farmProfile.profileConfigured && farmProfile.farmName.isBlank()) {
                    showFarmProfileDialog = true
                }
            }
        )
    }

    if (showPrivacyPolicy) {
        PrivacyPolicySheet(onDismiss = { showPrivacyPolicy = false })
    }

    if (showDeleteAccountDialog) {
        val isConfirmed = deleteConfirmText.trim().equals("ELIMINAR", ignoreCase = true)
        AlertDialog(
            onDismissRequest = {
                if (!isDeletingAccount) {
                    showDeleteAccountDialog = false
                    deleteAccountError = null
                }
            },
            title = {
                Text(
                    text = if (isCloudSession) "Eliminar cuenta y datos" else "Eliminar datos locales"
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (isCloudSession) {
                            "Esta acción eliminará permanentemente tu cuenta de GanadoPro y todos tus registros (animales, lotes, vacunas, baños, pesajes, servicios, preñeces, partos y Banco de Semen) tanto en la nube como en este teléfono. No se puede deshacer.\n\nEscribe ELIMINAR para confirmar. Al continuar, Google te pedirá verificar tu cuenta."
                        } else {
                            "Esta acción eliminará permanentemente todos los registros guardados en este dispositivo (animales, lotes, vacunas, baños, pesajes, servicios, preñeces, partos, Banco de Semen y perfil de finca). No se puede deshacer.\n\nEscribe ELIMINAR para confirmar."
                        },
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = deleteConfirmText,
                        onValueChange = {
                            deleteConfirmText = it
                            deleteAccountError = null
                        },
                        label = { Text("Escribe ELIMINAR") },
                        singleLine = true,
                        enabled = !isDeletingAccount,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("delete_account_confirm_input")
                    )
                    if (!deleteAccountError.isNullOrBlank()) {
                        Text(
                            text = deleteAccountError.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (!isConfirmed || isDeletingAccount) return@Button
                        isDeletingAccount = true
                        deleteAccountError = null
                        if (isCloudSession) {
                            deleteCloudAccountAndData(
                                context = context,
                                credentialManager = credentialManager,
                                scope = scope,
                                onSuccess = {
                                    isDeletingAccount = false
                                    showDeleteAccountDialog = false
                                    deleteConfirmText = ""
                                },
                                onError = { msg ->
                                    isDeletingAccount = false
                                    deleteAccountError = msg
                                },
                                onCancelled = {
                                    isDeletingAccount = false
                                }
                            )
                        } else {
                            scope.launch {
                                clearAllDeviceData(context)
                                isDeletingAccount = false
                                showDeleteAccountDialog = false
                                deleteConfirmText = ""
                                onExitOfflineMode()
                            }
                        }
                    },
                    enabled = isConfirmed && !isDeletingAccount,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("confirm_delete_account_button")
                ) {
                    if (isDeletingAccount) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onError
                        )
                    } else {
                        Text("Eliminar definitivamente", maxLines = 1)
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showDeleteAccountDialog = false
                        deleteAccountError = null
                    },
                    enabled = !isDeletingAccount
                ) {
                    Text("Cancelar")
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
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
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
                        val cleanFarm = draftFarm.trim()
                        val cleanOwner = draftOwner.trim()
                        val changed = cleanFarm != farmProfile.farmName.trim() ||
                            cleanOwner != farmProfile.ownerName.trim()
                        if (changed) {
                            pendingChange = PendingChangeRequest(
                                type = ChangeActionType.UPDATE,
                                title = "Modificar datos de finca",
                                summary = "Se actualizará el nombre de la finca y/o propietario.",
                                details = buildList {
                                    if (cleanFarm.isNotBlank()) add("Finca: $cleanFarm")
                                    if (cleanOwner.isNotBlank()) add("Propietario: $cleanOwner")
                                },
                                onConfirm = {
                                    farmProfile = FarmProfilePrefs.saveFarmAndOwner(
                                        context = context,
                                        farmName = cleanFarm,
                                        ownerName = cleanOwner,
                                        markConfigured = true
                                    )
                                    showFarmProfileDialog = false
                                    viewModel.showFeedback("Datos de la finca actualizados")
                                }
                            )
                        } else {
                            farmProfile = FarmProfilePrefs.saveFarmAndOwner(
                                context = context,
                                farmName = cleanFarm,
                                ownerName = cleanOwner,
                                markConfigured = true
                            )
                            showFarmProfileDialog = false
                        }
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

    pendingChange?.let { request ->
        ChangeValidationDialog(
            request = request,
            onValidate = {
                val action = request.onConfirm
                pendingChange = null
                action()
            },
            onReject = {
                val rejectAction = request.onReject
                pendingChange = null
                rejectAction?.invoke()
                viewModel.showFeedback("Cambio rechazado")
            }
        )
    }
}

private data class ActiveSectionMeta(
    val title: String,
    val group: String,
    val accent: Color,
    val icon: ImageVector? = null,
    @DrawableRes val customIconRes: Int? = null
)
