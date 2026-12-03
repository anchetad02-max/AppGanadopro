package com.example.viewmodel

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.drive.DRIVE_BACKUP_FILE_NAME
import com.example.drive.DriveAuthOutcome
import com.example.drive.DriveBackupFileInfo
import com.example.drive.GanadoDriveBackupPayload
import com.example.drive.GoogleDriveBackupRepository
import com.example.drive.computeBackupHash
import com.google.android.gms.auth.api.identity.Identity
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DriveBackupUiState(
    val isConnected: Boolean = false,
    val isAuthorizedSession: Boolean = false,
    val autoBackupEnabled: Boolean = true,
    val isBackingUp: Boolean = false,
    val isRestoring: Boolean = false,
    val isCheckingRemote: Boolean = false,
    val pendingBackup: Boolean = false,
    val needsReauth: Boolean = false,
    val lastBackupMillis: Long = 0L,
    val lastBackupRecordCount: Int = 0,
    val remoteFileInfo: DriveBackupFileInfo? = null,
    val statusMessage: String? = null,
    val errorMessage: String? = null,
    val pendingResolution: PendingIntent? = null
)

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

    private val prefs: SharedPreferences = appContext.applicationContext
        .getSharedPreferences(PREFS_DRIVE, Context.MODE_PRIVATE)

    private val _uiState = MutableStateFlow(
        DriveBackupUiState(
            isConnected = prefs.getBoolean(KEY_CONNECTED, false),
            autoBackupEnabled = prefs.getBoolean(KEY_AUTO_ENABLED, true),
            pendingBackup = prefs.getBoolean(KEY_PENDING_BACKUP, false),
            lastBackupMillis = prefs.getLong(KEY_LAST_BACKUP_MILLIS, 0L),
            lastBackupRecordCount = prefs.getInt(KEY_LAST_BACKUP_COUNT, 0),
            remoteFileInfo = prefs.getString(KEY_REMOTE_FILE_ID, null)?.takeIf { it.isNotBlank() }?.let { id ->
                DriveBackupFileInfo(
                    id = id,
                    name = prefs.getString(KEY_REMOTE_FILE_NAME, DRIVE_BACKUP_FILE_NAME) ?: DRIVE_BACKUP_FILE_NAME,
                    modifiedTime = prefs.getString(KEY_REMOTE_MODIFIED, "") ?: "",
                    sizeBytes = prefs.getLong(KEY_REMOTE_SIZE, 0L),
                    recordCount = prefs.getInt(KEY_LAST_BACKUP_COUNT, 0)
                )
            }
        )
    )
    val uiState: StateFlow<DriveBackupUiState> = _uiState.asStateFlow()

    private var lastPayloadHash: String = prefs.getString(KEY_LAST_PAYLOAD_HASH, "").orEmpty()
    private var cachedToken: String? = null
    private var pendingOp: PendingDriveOp? = null
    private var autoBackupJob: Job? = null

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
        prefs.edit().putBoolean(KEY_AUTO_ENABLED, enabled).apply()
        _uiState.update { it.copy(autoBackupEnabled = enabled, errorMessage = null) }
        if (enabled) {
            onHerdDataUpdated(context, currentPayload, isOnline)
        }
    }

    fun onHerdDataUpdated(
        context: Context,
        payload: GanadoDriveBackupPayload,
        isOnline: Boolean
    ) {
        val state = _uiState.value
        val currentHash = computeBackupHash(payload)
        val hasRecords = payload.totalRecordCount() > 0
        val hasUnsyncedChanges = (currentHash != lastPayloadHash) && (hasRecords || lastPayloadHash.isNotEmpty())

        if (!state.isConnected || !state.autoBackupEnabled) {
            if (hasUnsyncedChanges && state.isConnected) {
                markPendingBackup(true)
            }
            return
        }

        if (!isOnline) {
            if (hasUnsyncedChanges) {
                markPendingBackup(true)
            }
            autoBackupJob?.cancel()
            return
        }

        val needsUpload = state.pendingBackup || hasUnsyncedChanges
        if (!needsUpload || state.isBackingUp) return

        autoBackupJob?.cancel()
        autoBackupJob = viewModelScope.launch {
            delay(AUTO_SYNC_DEBOUNCE_MS)
            performUpload(
                context = context,
                payload = payload,
                isAutomatic = true,
                allowResolutionPrompt = false
            )
        }
    }

    fun backupNow(
        context: Context,
        payload: GanadoDriveBackupPayload,
        isOnline: Boolean
    ) {
        if (!isOnline) {
            markPendingBackup(true)
            _uiState.update {
                it.copy(
                    errorMessage = "Sin conexión a internet. Tu respaldo quedó pendiente y se guardará en Google Drive automáticamente al reconectar.",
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
            executeCheckRemote(token)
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
            executeRestoreBackup(token, fileId, onApplyBackup)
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
                prefs.edit().putBoolean(KEY_CONNECTED, true).apply()
                _uiState.update {
                    it.copy(
                        isConnected = true,
                        isAuthorizedSession = true,
                        needsReauth = false
                    )
                }
                when (op) {
                    is PendingDriveOp.UploadBackup -> executeUpload(token, op.payload, op.isAutomatic)
                    is PendingDriveOp.CheckRemote -> executeCheckRemote(token)
                    is PendingDriveOp.RestoreBackup -> executeRestoreBackup(token, op.fileId, op.onApply)
                    null -> _uiState.update {
                        it.copy(isBackingUp = false, isRestoring = false, isCheckingRemote = false)
                    }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isBackingUp = false,
                        isRestoring = false,
                        isCheckingRemote = false,
                        errorMessage = e.localizedMessage ?: "Error al autorizar Google Drive."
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
        executeUpload(token, payload, isAutomatic)
    }

    private suspend fun obtainTokenOrPrompt(
        context: Context,
        op: PendingDriveOp,
        allowResolutionPrompt: Boolean
    ): String? {
        cachedToken?.let { return it }
        return when (val outcome = repository.requestDriveToken(context)) {
            is DriveAuthOutcome.Authorized -> {
                cachedToken = outcome.accessToken
                prefs.edit().putBoolean(KEY_CONNECTED, true).apply()
                _uiState.update {
                    it.copy(
                        isConnected = true,
                        isAuthorizedSession = true,
                        needsReauth = false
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
                    markPendingBackup(true)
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
                _uiState.update {
                    it.copy(
                        isBackingUp = false,
                        isRestoring = false,
                        isCheckingRemote = false,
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
        token: String,
        payload: GanadoDriveBackupPayload,
        isAutomatic: Boolean
    ) {
        val result = repository.uploadBackup(token, payload)
        result.onSuccess { fileInfo ->
            val now = System.currentTimeMillis()
            val hash = computeBackupHash(payload)
            val count = payload.totalRecordCount()
            lastPayloadHash = hash
            prefs.edit()
                .putBoolean(KEY_CONNECTED, true)
                .putBoolean(KEY_PENDING_BACKUP, false)
                .putLong(KEY_LAST_BACKUP_MILLIS, now)
                .putInt(KEY_LAST_BACKUP_COUNT, count)
                .putString(KEY_LAST_PAYLOAD_HASH, hash)
                .putString(KEY_REMOTE_FILE_ID, fileInfo.id)
                .putString(KEY_REMOTE_FILE_NAME, fileInfo.name)
                .putString(KEY_REMOTE_MODIFIED, fileInfo.modifiedTime)
                .putLong(KEY_REMOTE_SIZE, fileInfo.sizeBytes)
                .apply()

            _uiState.update {
                it.copy(
                    isConnected = true,
                    isAuthorizedSession = true,
                    isBackingUp = false,
                    pendingBackup = false,
                    needsReauth = false,
                    lastBackupMillis = now,
                    lastBackupRecordCount = count,
                    remoteFileInfo = fileInfo,
                    statusMessage = if (isAutomatic) {
                        "Respaldo automático guardado en Google Drive ($count registros)"
                    } else {
                        "Respaldo guardado en Google Drive ($count registros)"
                    },
                    errorMessage = null
                )
            }
        }.onFailure { err ->
            cachedToken = null
            markPendingBackup(true)
            _uiState.update {
                it.copy(
                    isBackingUp = false,
                    errorMessage = err.localizedMessage ?: "No se pudo guardar el respaldo en Google Drive."
                )
            }
        }
    }

    private suspend fun executeCheckRemote(token: String) {
        repository.findLatestBackup(token).onSuccess { info ->
            if (info != null) {
                prefs.edit()
                    .putString(KEY_REMOTE_FILE_ID, info.id)
                    .putString(KEY_REMOTE_FILE_NAME, info.name)
                    .putString(KEY_REMOTE_MODIFIED, info.modifiedTime)
                    .putLong(KEY_REMOTE_SIZE, info.sizeBytes)
                    .apply()
            }
            _uiState.update {
                it.copy(
                    isCheckingRemote = false,
                    remoteFileInfo = info,
                    statusMessage = if (info == null) {
                        "Aún no hay respaldo guardado en tu Google Drive."
                    } else {
                        "Respaldo encontrado en Drive: ${info.name}"
                    },
                    errorMessage = null
                )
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

        onApplyBackup(payload).onSuccess { restoredCount ->
            val hash = computeBackupHash(payload)
            lastPayloadHash = hash
            prefs.edit()
                .putString(KEY_LAST_PAYLOAD_HASH, hash)
                .putBoolean(KEY_PENDING_BACKUP, false)
                .putString(KEY_REMOTE_FILE_ID, fileInfo.id)
                .putString(KEY_REMOTE_FILE_NAME, fileInfo.name)
                .putString(KEY_REMOTE_MODIFIED, fileInfo.modifiedTime)
                .putLong(KEY_REMOTE_SIZE, fileInfo.sizeBytes)
                .apply()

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

    private fun markPendingBackup(pending: Boolean) {
        prefs.edit().putBoolean(KEY_PENDING_BACKUP, pending).apply()
        _uiState.update { it.copy(pendingBackup = pending) }
    }

    private companion object {
        const val PREFS_DRIVE = "ganadopro_drive_prefs"
        const val KEY_CONNECTED = "drive_connected"
        const val KEY_AUTO_ENABLED = "drive_auto_backup_enabled"
        const val KEY_PENDING_BACKUP = "drive_pending_backup"
        const val KEY_LAST_BACKUP_MILLIS = "drive_last_backup_millis"
        const val KEY_LAST_BACKUP_COUNT = "drive_last_backup_count"
        const val KEY_LAST_PAYLOAD_HASH = "drive_last_payload_hash"
        const val KEY_REMOTE_FILE_ID = "drive_remote_file_id"
        const val KEY_REMOTE_FILE_NAME = "drive_remote_file_name"
        const val KEY_REMOTE_MODIFIED = "drive_remote_modified"
        const val KEY_REMOTE_SIZE = "drive_remote_size"
        const val AUTO_SYNC_DEBOUNCE_MS = 1200L
    }
}
