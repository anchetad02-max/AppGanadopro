package com.example.viewmodel

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.FarmProfilePrefs
import com.example.drive.DRIVE_UNREGISTERED_APK_MESSAGE
import com.example.drive.DriveAuthOutcome
import com.example.drive.DriveBackupFileInfo
import com.example.drive.DriveBackupScheduler
import com.example.drive.DriveBackupStore
import com.example.drive.GanadoDriveBackupPayload
import com.example.drive.GoogleDriveBackupRepository
import com.example.drive.buildGanadoExcelWorkbook
import com.example.drive.computeBackupHash
import com.example.drive.isPlayServicesUnregisteredError
import com.example.drive.parseBackupPayload
import com.example.drive.serializeBackupPayload
import com.example.drive.shouldRunAutoBackupOnChangeOrConnect
import com.example.drive.todayLocalIsoDate
import com.google.android.gms.auth.api.identity.Identity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class DriveBackupUiState(
    val isConnected: Boolean = false,
    val isAuthorizedSession: Boolean = false,
    val autoBackupEnabled: Boolean = true,
    val isBackingUp: Boolean = false,
    val isRestoring: Boolean = false,
    val isCheckingRemote: Boolean = false,
    val pendingBackup: Boolean = false,
    val needsReauth: Boolean = false,
    val isApiConsoleUnregistered: Boolean = false,
    val preferredGoogleEmail: String = "",
    val linkedExcelDocUri: String = "",
    val linkedJsonDocUri: String = "",
    val lastBackupMillis: Long = 0L,
    val lastBackupDate: String = "",
    val lastBackupRecordCount: Int = 0,
    val remoteFileInfo: DriveBackupFileInfo? = null,
    val excelFileInfo: DriveBackupFileInfo? = null,
    val statusMessage: String? = null,
    val errorMessage: String? = null,
    val pendingResolution: PendingIntent? = null
) {
    val isBackedUpToday: Boolean
        get() = lastBackupDate.isNotBlank() && lastBackupDate == todayLocalIsoDate()

    val hasLinkedDeviceFile: Boolean
        get() = linkedExcelDocUri.isNotBlank() || linkedJsonDocUri.isNotBlank()
}

data class PreUpdateBackupOutcome(
    val cloudOrLinkedSucceeded: Boolean,
    val localSnapshotSaved: Boolean,
    val destinationLabel: String,
    val recordCount: Int,
    val summaryMessage: String
)

internal fun resolvePreUpdateBackupOutcome(
    recordCount: Int,
    driveUploaded: Boolean,
    linkedSynced: Boolean,
    localSnapshotSaved: Boolean,
    attemptedDrive: Boolean,
    driveErrorMessage: String? = null
): PreUpdateBackupOutcome {
    return when {
        driveUploaded && linkedSynced -> PreUpdateBackupOutcome(
            cloudOrLinkedSucceeded = true,
            localSnapshotSaved = localSnapshotSaved,
            destinationLabel = "Google Drive y archivo vinculado",
            recordCount = recordCount,
            summaryMessage = "Respaldo completado en Google Drive y archivo vinculado ($recordCount registros)."
        )
        driveUploaded -> PreUpdateBackupOutcome(
            cloudOrLinkedSucceeded = true,
            localSnapshotSaved = localSnapshotSaved,
            destinationLabel = "Google Drive",
            recordCount = recordCount,
            summaryMessage = "Respaldo completado en Google Drive ($recordCount registros)."
        )
        linkedSynced -> PreUpdateBackupOutcome(
            cloudOrLinkedSucceeded = true,
            localSnapshotSaved = localSnapshotSaved,
            destinationLabel = "Archivo vinculado",
            recordCount = recordCount,
            summaryMessage = "Respaldo completado en tu archivo vinculado ($recordCount registros)."
        )
        attemptedDrive -> {
            val detail = driveErrorMessage?.takeIf { it.isNotBlank() }
                ?.let { " ($it)" }
                .orEmpty()
            PreUpdateBackupOutcome(
                cloudOrLinkedSucceeded = false,
                localSnapshotSaved = localSnapshotSaved,
                destinationLabel = "Copia local",
                recordCount = recordCount,
                summaryMessage = "Se guardó una copia local ($recordCount registros), pero no se pudo subir a Google Drive$detail."
            )
        }
        recordCount == 0 -> PreUpdateBackupOutcome(
            cloudOrLinkedSucceeded = true,
            localSnapshotSaved = false,
            destinationLabel = "Sin registros",
            recordCount = 0,
            summaryMessage = "No había registros nuevos para respaldar."
        )
        else -> PreUpdateBackupOutcome(
            cloudOrLinkedSucceeded = localSnapshotSaved,
            localSnapshotSaved = localSnapshotSaved,
            destinationLabel = "Copia local",
            recordCount = recordCount,
            summaryMessage = if (localSnapshotSaved) {
                "Respaldo local guardado en el teléfono ($recordCount registros)."
            } else {
                "No se pudo guardar el respaldo previo. Verifica el almacenamiento antes de actualizar."
            }
        )
    }
}

private sealed interface PendingDriveOp {
    data class UploadBackup(val payload: GanadoDriveBackupPayload, val isAutomatic: Boolean) : PendingDriveOp
    data object CheckRemote : PendingDriveOp
    data class RestoreBackup(
        val fileId: String?,
        val onApply: suspend (GanadoDriveBackupPayload) -> Result<Int>
    ) : PendingDriveOp
}

class DriveBackupViewModel(
    appContext: Context,
    private val repository: GoogleDriveBackupRepository = GoogleDriveBackupRepository()
) : ViewModel() {

    private val appCtx = appContext.applicationContext

    private val _uiState = MutableStateFlow(buildInitialState(appCtx))
    val uiState: StateFlow<DriveBackupUiState> = _uiState.asStateFlow()

    private var lastPayloadHash: String = DriveBackupStore.readState(appCtx).lastPayloadHash
    private var cachedToken: String? = null
    private var pendingOp: PendingDriveOp? = null
    private var autoBackupJob: Job? = null

    init {
        val stored = DriveBackupStore.readState(appCtx)
        DriveBackupScheduler.syncDailySchedule(
            context = appCtx,
            isConnected = stored.isConnected,
            autoBackupEnabled = stored.autoBackupEnabled
        )
    }

    fun refreshFromStore() {
        val stored = DriveBackupStore.readState(appCtx)
        val profile = FarmProfilePrefs.read(appCtx)
        lastPayloadHash = stored.lastPayloadHash
        _uiState.update { current ->
            current.copy(
                isConnected = stored.isConnected,
                autoBackupEnabled = stored.autoBackupEnabled,
                pendingBackup = stored.pendingBackup,
                needsReauth = stored.needsReauth,
                preferredGoogleEmail = profile.preferredGoogleEmail,
                linkedExcelDocUri = stored.linkedExcelDocUri,
                linkedJsonDocUri = stored.linkedJsonDocUri,
                lastBackupMillis = stored.lastBackupMillis,
                lastBackupDate = stored.lastBackupDate,
                lastBackupRecordCount = stored.lastBackupRecordCount,
                remoteFileInfo = stored.remoteJsonFile,
                excelFileInfo = stored.remoteExcelFile,
                isApiConsoleUnregistered = stored.cloudOAuthBlocked
            )
        }
    }

    fun setPreferredGoogleEmail(context: Context, email: String) {
        FarmProfilePrefs.savePreferredGoogleEmail(context, email)
        cachedToken = null
        _uiState.update {
            it.copy(
                preferredGoogleEmail = email.trim(),
                isAuthorizedSession = false,
                errorMessage = null,
                statusMessage = if (email.isNotBlank()) {
                    "Cuenta Google seleccionada: ${email.trim()}"
                } else null
            )
        }
    }

    fun clearPendingResolution() {
        _uiState.update { it.copy(pendingResolution = null) }
    }

    fun clearMessages() {
        _uiState.update { it.copy(statusMessage = null, errorMessage = null) }
    }

    fun setAutoBackupEnabled(
        context: Context,
        enabled: Boolean,
        currentPayload: GanadoDriveBackupPayload,
        isOnline: Boolean
    ) {
        DriveBackupStore.setAutoBackupEnabled(context, enabled)
        _uiState.update { it.copy(autoBackupEnabled = enabled, errorMessage = null) }
        DriveBackupScheduler.syncDailySchedule(
            context = context,
            isConnected = _uiState.value.isConnected,
            autoBackupEnabled = enabled
        )
        if (enabled) {
            onHerdDataUpdated(context, currentPayload, isOnline)
        }
    }

    fun onHerdDataUpdated(
        context: Context,
        payload: GanadoDriveBackupPayload,
        isOnline: Boolean
    ) {
        refreshFromStore()

        val hasRecords = payload.totalRecordCount() > 0
        if (hasRecords) {
            DriveBackupStore.saveLatestSnapshot(context, payload)
        }

        val state = _uiState.value
        DriveBackupScheduler.syncDailySchedule(
            context = context,
            isConnected = state.isConnected,
            autoBackupEnabled = state.autoBackupEnabled
        )

        val today = todayLocalIsoDate()
        val hasRecordsOrHistory = hasRecords || lastPayloadHash.isNotEmpty()
        val currentHash = if (hasRecordsOrHistory) computeBackupHash(payload) else ""
        val dataChanged = currentHash.isNotBlank() && currentHash != lastPayloadHash

        if (!state.isConnected || !state.autoBackupEnabled) {
            return
        }

        val needsSync = state.pendingBackup || dataChanged || (hasRecordsOrHistory && state.lastBackupDate != today)

        if (!isOnline) {
            autoBackupJob?.cancel()
            if (needsSync) {
                if (state.hasLinkedDeviceFile) {
                    viewModelScope.launch {
                        syncLinkedDeviceDocuments(context, payload, silent = true)
                    }
                } else {
                    markPendingBackup(context, true)
                    DriveBackupScheduler.scheduleWhenOnlineBackup(context)
                }
            }
            return
        }

        val shouldRun = shouldRunAutoBackupOnChangeOrConnect(
            todayIso = today,
            lastBackupDate = state.lastBackupDate,
            pendingBackup = state.pendingBackup,
            currentPayloadHash = currentHash,
            lastPayloadHash = lastPayloadHash,
            hasRecordsOrHistory = hasRecordsOrHistory,
            isConnected = state.isConnected,
            autoBackupEnabled = state.autoBackupEnabled,
            isOnline = true
        )
        if (!shouldRun || state.isBackingUp) return

        autoBackupJob?.cancel()
        autoBackupJob = viewModelScope.launch {
            delay(AUTO_SYNC_DEBOUNCE_MS)
            if (state.isApiConsoleUnregistered && state.hasLinkedDeviceFile) {
                syncLinkedDeviceDocuments(context, payload, silent = true)
            } else {
                performUpload(
                    context = context,
                    payload = payload,
                    isAutomatic = true,
                    allowResolutionPrompt = false
                )
            }
        }
    }

    fun backupNow(
        context: Context,
        payload: GanadoDriveBackupPayload,
        isOnline: Boolean
    ) {
        if (payload.totalRecordCount() > 0) {
            DriveBackupStore.saveLatestSnapshot(context, payload)
        }
        val state = _uiState.value
        if (state.isApiConsoleUnregistered && state.hasLinkedDeviceFile) {
            autoBackupJob?.cancel()
            viewModelScope.launch {
                syncLinkedDeviceDocuments(context, payload, silent = false)
            }
            return
        }
        if (!isOnline) {
            if (state.hasLinkedDeviceFile) {
                viewModelScope.launch {
                    syncLinkedDeviceDocuments(context, payload, silent = false)
                }
                return
            }
            markPendingBackup(context, true)
            DriveBackupScheduler.scheduleWhenOnlineBackup(context)
            _uiState.update {
                it.copy(
                    errorMessage = "Sin conexión a internet. Tu libro de Excel y copia de respaldo quedaron pendientes y se subirán a Google Drive automáticamente al conectarte.",
                    statusMessage = null
                )
            }
            return
        }
        autoBackupJob?.cancel()
        viewModelScope.launch {
            performUpload(
                context = context,
                payload = payload,
                isAutomatic = false,
                allowResolutionPrompt = true
            )
        }
    }

    suspend fun runPreUpdateBackup(
        context: Context,
        payload: GanadoDriveBackupPayload,
        isOnline: Boolean
    ): PreUpdateBackupOutcome {
        autoBackupJob?.cancel()
        val count = payload.totalRecordCount()
        val localSnapshotSaved = if (count > 0) {
            runCatching {
                DriveBackupStore.saveLatestSnapshot(context, payload)
            }.isSuccess
        } else {
            false
        }

        val state = _uiState.value
        var linkedSynced = false
        var driveUploaded = false
        var attemptedDrive = false
        var driveErrorMessage: String? = null

        _uiState.update { it.copy(isBackingUp = true, errorMessage = null) }

        if (state.hasLinkedDeviceFile) {
            linkedSynced = syncLinkedDeviceDocuments(context, payload, silent = true)
        }

        val shouldTryDrive = isOnline && !state.isApiConsoleUnregistered && count > 0
        if (shouldTryDrive) {
            val token = cachedToken ?: run {
                val preferredEmail = FarmProfilePrefs.read(context).preferredGoogleEmail
                when (val outcome = repository.requestDriveToken(context, preferredEmail)) {
                    is DriveAuthOutcome.Authorized -> {
                        cachedToken = outcome.accessToken
                        DriveBackupStore.setConnected(context, true)
                        DriveBackupStore.setNeedsReauth(context, false)
                        DriveBackupStore.setCloudOAuthBlocked(context, false)
                        outcome.accessToken
                    }
                    else -> {
                        if (state.isConnected) {
                            attemptedDrive = true
                            driveErrorMessage = "se requiere autorizar Google Drive"
                        }
                        null
                    }
                }
            }
            if (token != null) {
                attemptedDrive = true
                driveUploaded = executeUpload(context, token, payload, isAutomatic = true)
                if (!driveUploaded) {
                    driveErrorMessage = _uiState.value.errorMessage
                }
            }
        } else if (!isOnline && state.isConnected && count > 0) {
            attemptedDrive = true
            driveErrorMessage = "sin conexión a internet"
        }

        val outcome = resolvePreUpdateBackupOutcome(
            recordCount = count,
            driveUploaded = driveUploaded,
            linkedSynced = linkedSynced,
            localSnapshotSaved = localSnapshotSaved,
            attemptedDrive = attemptedDrive,
            driveErrorMessage = driveErrorMessage
        )

        _uiState.update {
            it.copy(
                isBackingUp = false,
                statusMessage = if (outcome.cloudOrLinkedSucceeded) outcome.summaryMessage else null,
                errorMessage = if (!outcome.cloudOrLinkedSucceeded) outcome.summaryMessage else null
            )
        }
        return outcome
    }

    fun retryCloudOAuthAndBackup(
        context: Context,
        payload: GanadoDriveBackupPayload,
        isOnline: Boolean
    ) {
        DriveBackupStore.setCloudOAuthBlocked(context, false)
        cachedToken = null
        _uiState.update {
            it.copy(
                isApiConsoleUnregistered = false,
                errorMessage = null,
                statusMessage = null
            )
        }
        backupNow(context, payload, isOnline)
    }

    fun saveLinkedExcelToUri(
        context: Context,
        uri: Uri,
        payload: GanadoDriveBackupPayload
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBackingUp = true, errorMessage = null, statusMessage = null) }
            runCatching {
                runCatching {
                    context.contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                    )
                }
                val bytes = withContext(Dispatchers.IO) { buildGanadoExcelWorkbook(payload) }
                writeBytesToUri(context, uri, bytes)
            }.onSuccess {
                DriveBackupStore.setLinkedExcelDocUri(context, uri.toString())
                val now = System.currentTimeMillis()
                DriveBackupStore.recordLinkedDocumentBackupSuccess(context, payload, now)
                DriveBackupStore.saveLatestSnapshot(context, payload)
                lastPayloadHash = computeBackupHash(payload)
                _uiState.update {
                    it.copy(
                        isConnected = true,
                        isBackingUp = false,
                        pendingBackup = false,
                        linkedExcelDocUri = uri.toString(),
                        lastBackupMillis = now,
                        lastBackupDate = todayLocalIsoDate(now),
                        lastBackupRecordCount = payload.totalRecordCount(),
                        statusMessage = "Libro Excel vinculado y actualizado (${payload.totalRecordCount()} registros).",
                        errorMessage = null
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isBackingUp = false,
                        errorMessage = err.localizedMessage ?: "No se pudo guardar el libro Excel en el destino seleccionado."
                    )
                }
            }
        }
    }

    fun saveLinkedJsonToUri(
        context: Context,
        uri: Uri,
        payload: GanadoDriveBackupPayload
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBackingUp = true, errorMessage = null, statusMessage = null) }
            runCatching {
                runCatching {
                    context.contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                    )
                }
                val jsonBytes = serializeBackupPayload(payload).toByteArray(Charsets.UTF_8)
                writeBytesToUri(context, uri, jsonBytes)
            }.onSuccess {
                DriveBackupStore.setLinkedJsonDocUri(context, uri.toString())
                val now = System.currentTimeMillis()
                DriveBackupStore.recordLinkedDocumentBackupSuccess(context, payload, now)
                DriveBackupStore.saveLatestSnapshot(context, payload)
                lastPayloadHash = computeBackupHash(payload)
                _uiState.update {
                    it.copy(
                        isConnected = true,
                        isBackingUp = false,
                        pendingBackup = false,
                        linkedJsonDocUri = uri.toString(),
                        lastBackupMillis = now,
                        lastBackupDate = todayLocalIsoDate(now),
                        lastBackupRecordCount = payload.totalRecordCount(),
                        statusMessage = "Copia de respaldo .json guardada y vinculada (${payload.totalRecordCount()} registros).",
                        errorMessage = null
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isBackingUp = false,
                        errorMessage = err.localizedMessage ?: "No se pudo guardar el respaldo en el destino seleccionado."
                    )
                }
            }
        }
    }

    fun restoreFromDocumentUri(
        context: Context,
        uri: Uri,
        onApplyBackup: suspend (GanadoDriveBackupPayload) -> Result<Int>
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isRestoring = true, errorMessage = null, statusMessage = null) }
            val payload = runCatching {
                withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                        parseBackupPayload(it.readText())
                    } ?: throw IllegalStateException("No se pudo leer el archivo seleccionado.")
                }
            }.getOrElse { err ->
                _uiState.update {
                    it.copy(
                        isRestoring = false,
                        errorMessage = err.localizedMessage ?: "El archivo seleccionado no es un respaldo válido de GanadoPro."
                    )
                }
                return@launch
            }

            applyRestoredFarmProfileIfNeeded(context, payload)
            onApplyBackup(payload).onSuccess { restoredCount ->
                lastPayloadHash = computeBackupHash(payload)
                DriveBackupStore.saveLatestSnapshot(context, payload)
                _uiState.update {
                    it.copy(
                        isRestoring = false,
                        pendingBackup = false,
                        statusMessage = "Respaldo restaurado desde archivo/Drive ($restoredCount registros)",
                        errorMessage = null
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isRestoring = false,
                        errorMessage = err.localizedMessage ?: "No se pudieron importar los registros."
                    )
                }
            }
        }
    }

    fun updateLinkedDeviceFilesNow(
        context: Context,
        payload: GanadoDriveBackupPayload
    ) {
        viewModelScope.launch {
            syncLinkedDeviceDocuments(context, payload, silent = false)
        }
    }

    private suspend fun syncLinkedDeviceDocuments(
        context: Context,
        payload: GanadoDriveBackupPayload,
        silent: Boolean
    ): Boolean {
        val stored = DriveBackupStore.readState(context)
        val excelUriStr = stored.linkedExcelDocUri
        val jsonUriStr = stored.linkedJsonDocUri
        if (excelUriStr.isBlank() && jsonUriStr.isBlank()) return false

        if (!silent) {
            _uiState.update { it.copy(isBackingUp = true, errorMessage = null) }
        }
        var updatedCount = 0
        var lastError: Throwable? = null

        if (excelUriStr.isNotBlank()) {
            runCatching {
                val excelBytes = withContext(Dispatchers.IO) { buildGanadoExcelWorkbook(payload) }
                writeBytesToUri(context, Uri.parse(excelUriStr), excelBytes)
            }.onSuccess { updatedCount++ }
                .onFailure { lastError = it }
        }
        if (jsonUriStr.isNotBlank()) {
            runCatching {
                val jsonBytes = serializeBackupPayload(payload).toByteArray(Charsets.UTF_8)
                writeBytesToUri(context, Uri.parse(jsonUriStr), jsonBytes)
            }.onSuccess { updatedCount++ }
                .onFailure { lastError = it }
        }

        return if (updatedCount > 0) {
            val now = System.currentTimeMillis()
            DriveBackupStore.recordLinkedDocumentBackupSuccess(context, payload, now)
            DriveBackupStore.saveLatestSnapshot(context, payload)
            lastPayloadHash = computeBackupHash(payload)
            _uiState.update {
                it.copy(
                    isConnected = true,
                    isBackingUp = false,
                    pendingBackup = false,
                    lastBackupMillis = now,
                    lastBackupDate = todayLocalIsoDate(now),
                    lastBackupRecordCount = payload.totalRecordCount(),
                    statusMessage = if (silent) {
                        "Archivo vinculado actualizado (${payload.totalRecordCount()} registros)"
                    } else {
                        "Libro/respaldo vinculado actualizado sobre el mismo archivo (${payload.totalRecordCount()} registros)"
                    },
                    errorMessage = null
                )
            }
            true
        } else {
            val friendlyErr = if (lastError is SecurityException) {
                "El permiso sobre el archivo en Google Drive expiró. Toca \"Vincular Excel en Google Drive\" para seleccionarlo nuevamente."
            } else {
                lastError?.localizedMessage
                    ?: "No se pudo actualizar el archivo vinculado. Vuelve a vincularlo en Drive o almacenamiento del teléfono."
            }
            _uiState.update {
                it.copy(
                    isBackingUp = false,
                    errorMessage = if (silent) null else friendlyErr
                )
            }
            false
        }
    }

    private suspend fun writeBytesToUri(context: Context, uri: Uri, bytes: ByteArray) {
        withContext(Dispatchers.IO) {
            var lastSecurityErr: SecurityException? = null
            val stream = listOf("wt", "rwt", "w").firstNotNullOfOrNull { mode ->
                try {
                    context.contentResolver.openOutputStream(uri, mode)
                } catch (sec: SecurityException) {
                    lastSecurityErr = sec
                    null
                } catch (_: Exception) {
                    null
                }
            } ?: lastSecurityErr?.let { throw it }
                ?: throw IllegalStateException("No se tiene permiso de escritura sobre el archivo vinculado.")
            stream.use { out ->
                out.write(bytes)
                out.flush()
            }
        }
    }

    fun checkRemoteBackup(context: Context, isOnline: Boolean) {
        if (!isOnline) {
            _uiState.update {
                it.copy(errorMessage = "Necesitas conexión a internet para consultar tu Google Drive.")
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isCheckingRemote = true, errorMessage = null) }
            val token = obtainTokenOrPrompt(
                context = context,
                op = PendingDriveOp.CheckRemote,
                allowResolutionPrompt = true
            ) ?: return@launch
            executeCheckRemote(context, token)
        }
    }

    fun restoreFromDrive(
        context: Context,
        isOnline: Boolean,
        onApplyBackup: suspend (GanadoDriveBackupPayload) -> Result<Int>
    ) {
        if (!isOnline) {
            _uiState.update {
                it.copy(errorMessage = "Necesitas conexión a internet para restaurar desde Google Drive.")
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isRestoring = true, errorMessage = null, statusMessage = null) }
            val fileId = _uiState.value.remoteFileInfo?.id
            val token = obtainTokenOrPrompt(
                context = context,
                op = PendingDriveOp.RestoreBackup(fileId, onApplyBackup),
                allowResolutionPrompt = true
            ) ?: return@launch
            executeRestoreBackup(context, token, fileId, onApplyBackup)
        }
    }

    fun handleAuthorizationResult(context: Context, data: Intent?) {
        _uiState.update { it.copy(pendingResolution = null) }
        val op = pendingOp
        pendingOp = null
        if (data == null) {
            _uiState.update {
                it.copy(
                    isBackingUp = false,
                    isRestoring = false,
                    isCheckingRemote = false,
                    errorMessage = "Autorización de Google Drive cancelada."
                )
            }
            return
        }
        viewModelScope.launch {
            try {
                val authResult = Identity.getAuthorizationClient(context)
                    .getAuthorizationResultFromIntent(data)
                val token = authResult.accessToken
                if (token.isNullOrBlank()) {
                    _uiState.update {
                        it.copy(
                            isBackingUp = false,
                            isRestoring = false,
                            isCheckingRemote = false,
                            errorMessage = "No se obtuvo autorización para Google Drive."
                        )
                    }
                    return@launch
                }
                cachedToken = token
                DriveBackupStore.setConnected(context, true)
                DriveBackupStore.setNeedsReauth(context, false)
                DriveBackupStore.setCloudOAuthBlocked(context, false)
                _uiState.update {
                    it.copy(
                        isConnected = true,
                        isAuthorizedSession = true,
                        needsReauth = false,
                        isApiConsoleUnregistered = false
                    )
                }
                DriveBackupScheduler.syncDailySchedule(
                    context = context,
                    isConnected = true,
                    autoBackupEnabled = _uiState.value.autoBackupEnabled
                )
                when (op) {
                    is PendingDriveOp.UploadBackup -> executeUpload(context, token, op.payload, op.isAutomatic)
                    is PendingDriveOp.CheckRemote -> executeCheckRemote(context, token)
                    is PendingDriveOp.RestoreBackup -> executeRestoreBackup(context, token, op.fileId, op.onApply)
                    null -> _uiState.update {
                        it.copy(isBackingUp = false, isRestoring = false, isCheckingRemote = false)
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val unregistered = isPlayServicesUnregisteredError(e)
                if (unregistered) {
                    DriveBackupStore.setCloudOAuthBlocked(context, true)
                }
                if (unregistered &&
                    op is PendingDriveOp.UploadBackup &&
                    _uiState.value.hasLinkedDeviceFile
                ) {
                    val linkedSuccess = syncLinkedDeviceDocuments(
                        context = context,
                        payload = op.payload,
                        silent = op.isAutomatic
                    )
                    if (linkedSuccess) {
                        _uiState.update { it.copy(isApiConsoleUnregistered = true) }
                        return@launch
                    }
                }
                _uiState.update {
                    it.copy(
                        isBackingUp = false,
                        isRestoring = false,
                        isCheckingRemote = false,
                        isApiConsoleUnregistered = unregistered,
                        errorMessage = if (unregistered) {
                            DRIVE_UNREGISTERED_APK_MESSAGE
                        } else {
                            e.localizedMessage ?: "Error al autorizar Google Drive."
                        }
                    )
                }
            }
        }
    }

    private suspend fun performUpload(
        context: Context,
        payload: GanadoDriveBackupPayload,
        isAutomatic: Boolean,
        allowResolutionPrompt: Boolean
    ) {
        _uiState.update { it.copy(isBackingUp = true, errorMessage = null) }
        val token = obtainTokenOrPrompt(
            context = context,
            op = PendingDriveOp.UploadBackup(payload, isAutomatic),
            allowResolutionPrompt = allowResolutionPrompt
        ) ?: return
        executeUpload(context, token, payload, isAutomatic)
    }

    private suspend fun obtainTokenOrPrompt(
        context: Context,
        op: PendingDriveOp,
        allowResolutionPrompt: Boolean
    ): String? {
        cachedToken?.let { return it }
        val preferredEmail = FarmProfilePrefs.read(context).preferredGoogleEmail
        return when (val outcome = repository.requestDriveToken(context, preferredEmail)) {
            is DriveAuthOutcome.Authorized -> {
                cachedToken = outcome.accessToken
                DriveBackupStore.setConnected(context, true)
                DriveBackupStore.setNeedsReauth(context, false)
                DriveBackupStore.setCloudOAuthBlocked(context, false)
                _uiState.update {
                    it.copy(
                        isConnected = true,
                        isAuthorizedSession = true,
                        needsReauth = false,
                        isApiConsoleUnregistered = false
                    )
                }
                outcome.accessToken
            }
            is DriveAuthOutcome.NeedsResolution -> {
                if (allowResolutionPrompt) {
                    pendingOp = op
                    _uiState.update {
                        it.copy(
                            isBackingUp = false,
                            isRestoring = false,
                            isCheckingRemote = false,
                            pendingResolution = outcome.pendingIntent
                        )
                    }
                } else {
                    markPendingBackup(context, true)
                    DriveBackupStore.setNeedsReauth(context, true)
                    _uiState.update {
                        it.copy(
                            isBackingUp = false,
                            isRestoring = false,
                            isCheckingRemote = false,
                            needsReauth = true
                        )
                    }
                }
                null
            }
            is DriveAuthOutcome.Failed -> {
                if (outcome.isApiConsoleUnregistered) {
                    DriveBackupStore.setCloudOAuthBlocked(context, true)
                }
                if (outcome.isApiConsoleUnregistered &&
                    op is PendingDriveOp.UploadBackup &&
                    _uiState.value.hasLinkedDeviceFile
                ) {
                    val linkedSuccess = syncLinkedDeviceDocuments(
                        context = context,
                        payload = op.payload,
                        silent = op.isAutomatic
                    )
                    if (linkedSuccess) {
                        _uiState.update { it.copy(isApiConsoleUnregistered = true) }
                        return null
                    }
                }
                _uiState.update {
                    it.copy(
                        isBackingUp = false,
                        isRestoring = false,
                        isCheckingRemote = false,
                        isApiConsoleUnregistered = outcome.isApiConsoleUnregistered,
                        errorMessage = if (op is PendingDriveOp.UploadBackup && op.isAutomatic) {
                            null
                        } else {
                            outcome.message
                        }
                    )
                }
                null
            }
        }
    }

    private suspend fun executeUpload(
        context: Context,
        token: String,
        payload: GanadoDriveBackupPayload,
        isAutomatic: Boolean
    ): Boolean {
        val stored = DriveBackupStore.readState(context)
        val result = repository.uploadFullBackup(
            accessToken = token,
            payload = payload,
            knownFolderId = stored.folderId,
            knownJsonFileId = stored.remoteJsonFile?.id.orEmpty(),
            knownExcelFileId = stored.remoteExcelFile?.id.orEmpty()
        )
        result.onSuccess { fullResult ->
            val now = System.currentTimeMillis()
            val today = todayLocalIsoDate(now)
            val count = payload.totalRecordCount()
            lastPayloadHash = computeBackupHash(payload)
            DriveBackupStore.recordBackupSuccess(context, payload, fullResult, now)
            DriveBackupStore.saveLatestSnapshot(context, payload)
            DriveBackupScheduler.syncDailySchedule(
                context = context,
                isConnected = true,
                autoBackupEnabled = _uiState.value.autoBackupEnabled
            )

            _uiState.update {
                it.copy(
                    isConnected = true,
                    isAuthorizedSession = true,
                    isBackingUp = false,
                    pendingBackup = false,
                    needsReauth = false,
                    lastBackupMillis = now,
                    lastBackupDate = today,
                    lastBackupRecordCount = count,
                    remoteFileInfo = fullResult.jsonFile,
                    excelFileInfo = fullResult.excelFile,
                    statusMessage = if (isAutomatic) {
                        "Respaldo y libro único de Excel actualizados al conectar ($count registros)"
                    } else {
                        "Libro único de Excel actualizado en Google Drive ($count registros)"
                    },
                    errorMessage = null
                )
            }
        }.onFailure { err ->
            cachedToken = null
            markPendingBackup(context, true)
            DriveBackupScheduler.scheduleWhenOnlineBackup(context)
            _uiState.update {
                it.copy(
                    isBackingUp = false,
                    errorMessage = err.localizedMessage ?: "No se pudo guardar el respaldo en Google Drive."
                )
            }
        }
        return result.isSuccess
    }

    private suspend fun executeCheckRemote(context: Context, token: String) {
        repository.findRemoteBackupStatus(token).onSuccess { status ->
            DriveBackupStore.updateRemoteFiles(context, status.jsonFile, status.excelFile)
            val foundAny = status.jsonFile != null || status.excelFile != null
            val msg = when {
                status.excelFile != null && status.jsonFile != null ->
                    "Libro Excel (${status.excelFile.name}) y respaldo detectados en Drive."
                status.excelFile != null ->
                    "Libro Excel detectado en Drive: ${status.excelFile.name}"
                status.jsonFile != null ->
                    "Respaldo detectado en Drive: ${status.jsonFile.name}"
                else ->
                    "Aún no hay respaldo ni libro Excel guardado en tu Google Drive."
            }
            _uiState.update {
                it.copy(
                    isCheckingRemote = false,
                    remoteFileInfo = status.jsonFile,
                    excelFileInfo = status.excelFile,
                    statusMessage = msg,
                    errorMessage = null
                )
            }
            if (foundAny) {
                DriveBackupStore.setConnected(context, true)
            }
        }.onFailure { err ->
            cachedToken = null
            _uiState.update {
                it.copy(
                    isCheckingRemote = false,
                    errorMessage = err.localizedMessage ?: "No se pudo consultar Google Drive."
                )
            }
        }
    }

    private suspend fun executeRestoreBackup(
        context: Context,
        token: String,
        knownFileId: String?,
        onApplyBackup: suspend (GanadoDriveBackupPayload) -> Result<Int>
    ) {
        val fileInfo = if (!knownFileId.isNullOrBlank()) {
            _uiState.value.remoteFileInfo
        } else {
            repository.findLatestBackup(token).getOrElse { err ->
                cachedToken = null
                _uiState.update {
                    it.copy(
                        isRestoring = false,
                        errorMessage = err.localizedMessage ?: "Error al buscar respaldo en Drive."
                    )
                }
                return
            }
        }

        if (fileInfo == null || fileInfo.id.isBlank()) {
            _uiState.update {
                it.copy(
                    isRestoring = false,
                    remoteFileInfo = null,
                    errorMessage = "No se encontró ningún archivo de respaldo en tu Google Drive."
                )
            }
            return
        }

        val payload = repository.downloadBackup(token, fileInfo.id).getOrElse { err ->
            cachedToken = null
            _uiState.update {
                it.copy(
                    isRestoring = false,
                    errorMessage = err.localizedMessage ?: "No se pudo descargar el respaldo de Drive."
                )
            }
            return
        }

        applyRestoredFarmProfileIfNeeded(context, payload)
        onApplyBackup(payload).onSuccess { restoredCount ->
            lastPayloadHash = computeBackupHash(payload)
            DriveBackupStore.recordRestoreSuccess(context, payload, fileInfo)
            DriveBackupStore.saveLatestSnapshot(context, payload)

            _uiState.update {
                it.copy(
                    isRestoring = false,
                    pendingBackup = false,
                    remoteFileInfo = fileInfo.copy(recordCount = restoredCount),
                    statusMessage = "Respaldo restaurado ($restoredCount registros)",
                    errorMessage = null
                )
            }
        }.onFailure { err ->
            _uiState.update {
                it.copy(
                    isRestoring = false,
                    errorMessage = err.localizedMessage ?: "No se pudieron importar los registros."
                )
            }
        }
    }

    private fun applyRestoredFarmProfileIfNeeded(context: Context, payload: GanadoDriveBackupPayload) {
        if (payload.farmName.isBlank() && payload.ownerName.isBlank()) return
        val current = FarmProfilePrefs.read(context)
        val mergedFarm = current.farmName.ifBlank { payload.farmName }
        val mergedOwner = current.ownerName.ifBlank { payload.ownerName }
        FarmProfilePrefs.saveFarmAndOwner(
            context = context,
            farmName = mergedFarm,
            ownerName = mergedOwner,
            markConfigured = mergedFarm.isNotBlank() || mergedOwner.isNotBlank()
        )
    }

    private fun markPendingBackup(context: Context, pending: Boolean) {
        DriveBackupStore.setPendingBackup(context, pending)
        _uiState.update { it.copy(pendingBackup = pending) }
    }

    private companion object {
        const val AUTO_SYNC_DEBOUNCE_MS = 1200L

        fun buildInitialState(context: Context): DriveBackupUiState {
            val stored = DriveBackupStore.readState(context)
            val profile = FarmProfilePrefs.read(context)
            return DriveBackupUiState(
                isConnected = stored.isConnected,
                autoBackupEnabled = stored.autoBackupEnabled,
                pendingBackup = stored.pendingBackup,
                needsReauth = stored.needsReauth,
                isApiConsoleUnregistered = stored.cloudOAuthBlocked,
                preferredGoogleEmail = profile.preferredGoogleEmail,
                linkedExcelDocUri = stored.linkedExcelDocUri,
                linkedJsonDocUri = stored.linkedJsonDocUri,
                lastBackupMillis = stored.lastBackupMillis,
                lastBackupDate = stored.lastBackupDate,
                lastBackupRecordCount = stored.lastBackupRecordCount,
                remoteFileInfo = stored.remoteJsonFile,
                excelFileInfo = stored.remoteExcelFile
            )
        }
    }
}
