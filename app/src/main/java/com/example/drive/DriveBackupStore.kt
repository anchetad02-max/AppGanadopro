package com.example.drive

import android.content.Context
import android.content.SharedPreferences
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class StoredDriveState(
    val isConnected: Boolean = false,
    val autoBackupEnabled: Boolean = true,
    val pendingBackup: Boolean = false,
    val needsReauth: Boolean = false,
    val lastBackupMillis: Long = 0L,
    val lastBackupDate: String = "",
    val lastBackupRecordCount: Int = 0,
    val lastPayloadHash: String = "",
    val folderId: String = "",
    val remoteJsonFile: DriveBackupFileInfo? = null,
    val remoteExcelFile: DriveBackupFileInfo? = null,
    val linkedExcelDocUri: String = "",
    val linkedJsonDocUri: String = "",
    val cloudOAuthBlocked: Boolean = false
) {
    val hasLinkedDeviceFile: Boolean
        get() = linkedExcelDocUri.isNotBlank() || linkedJsonDocUri.isNotBlank()
}

fun todayLocalIsoDate(nowMillis: Long = System.currentTimeMillis()): String {
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    return sdf.format(Date(nowMillis))
}

fun shouldRunDailyAutoBackup(
    todayIso: String,
    lastBackupDate: String,
    pendingBackup: Boolean,
    hasRecordsOrHistory: Boolean,
    isConnected: Boolean,
    autoBackupEnabled: Boolean,
    isOnline: Boolean
): Boolean {
    if (!isConnected || !autoBackupEnabled || !isOnline) return false
    if (!hasRecordsOrHistory) return false
    return pendingBackup || lastBackupDate != todayIso
}

fun shouldRunAutoBackupOnChangeOrConnect(
    todayIso: String,
    lastBackupDate: String,
    pendingBackup: Boolean,
    currentPayloadHash: String,
    lastPayloadHash: String,
    hasRecordsOrHistory: Boolean,
    isConnected: Boolean,
    autoBackupEnabled: Boolean,
    isOnline: Boolean
): Boolean {
    if (!isConnected || !autoBackupEnabled || !isOnline) return false
    if (!hasRecordsOrHistory) return false
    val dataChanged = currentPayloadHash.isNotBlank() && currentPayloadHash != lastPayloadHash
    return pendingBackup || dataChanged || lastBackupDate != todayIso
}

object DriveBackupStore {
    private const val PREFS_DRIVE = "ganadopro_drive_prefs"
    private const val SNAPSHOT_FILE_NAME = "ganado_drive_latest_snapshot.json"

    private const val KEY_CONNECTED = "drive_connected"
    private const val KEY_AUTO_ENABLED = "drive_auto_backup_enabled"
    private const val KEY_PENDING_BACKUP = "drive_pending_backup"
    private const val KEY_NEEDS_REAUTH = "drive_needs_reauth"
    private const val KEY_LAST_BACKUP_MILLIS = "drive_last_backup_millis"
    private const val KEY_LAST_BACKUP_DATE = "drive_last_backup_date"
    private const val KEY_LAST_BACKUP_COUNT = "drive_last_backup_count"
    private const val KEY_LAST_PAYLOAD_HASH = "drive_last_payload_hash"
    private const val KEY_FOLDER_ID = "drive_folder_id"

    private const val KEY_REMOTE_FILE_ID = "drive_remote_file_id"
    private const val KEY_REMOTE_FILE_NAME = "drive_remote_file_name"
    private const val KEY_REMOTE_MODIFIED = "drive_remote_modified"
    private const val KEY_REMOTE_SIZE = "drive_remote_size"
    private const val KEY_REMOTE_WEB_LINK = "drive_remote_web_link"

    private const val KEY_EXCEL_FILE_ID = "drive_excel_file_id"
    private const val KEY_EXCEL_FILE_NAME = "drive_excel_file_name"
    private const val KEY_EXCEL_MODIFIED = "drive_excel_modified"
    private const val KEY_EXCEL_SIZE = "drive_excel_size"
    private const val KEY_EXCEL_WEB_LINK = "drive_excel_web_link"

    private const val KEY_LINKED_EXCEL_DOC_URI = "drive_linked_excel_doc_uri"
    private const val KEY_LINKED_JSON_DOC_URI = "drive_linked_json_doc_uri"
    private const val KEY_CLOUD_OAUTH_BLOCKED = "drive_cloud_oauth_blocked"

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_DRIVE, Context.MODE_PRIVATE)

    fun readState(context: Context): StoredDriveState {
        val p = prefs(context)
        val count = p.getInt(KEY_LAST_BACKUP_COUNT, 0)
        val jsonInfo = p.getString(KEY_REMOTE_FILE_ID, null)?.takeIf { it.isNotBlank() }?.let { id ->
            DriveBackupFileInfo(
                id = id,
                name = p.getString(KEY_REMOTE_FILE_NAME, DRIVE_BACKUP_FILE_NAME) ?: DRIVE_BACKUP_FILE_NAME,
                modifiedTime = p.getString(KEY_REMOTE_MODIFIED, "") ?: "",
                sizeBytes = p.getLong(KEY_REMOTE_SIZE, 0L),
                recordCount = count,
                webViewLink = p.getString(KEY_REMOTE_WEB_LINK, "") ?: ""
            )
        }
        val excelInfo = p.getString(KEY_EXCEL_FILE_ID, null)?.takeIf { it.isNotBlank() }?.let { id ->
            DriveBackupFileInfo(
                id = id,
                name = p.getString(KEY_EXCEL_FILE_NAME, DRIVE_EXCEL_FILE_NAME) ?: DRIVE_EXCEL_FILE_NAME,
                modifiedTime = p.getString(KEY_EXCEL_MODIFIED, "") ?: "",
                sizeBytes = p.getLong(KEY_EXCEL_SIZE, 0L),
                recordCount = count,
                webViewLink = p.getString(KEY_EXCEL_WEB_LINK, "") ?: ""
            )
        }
        return StoredDriveState(
            isConnected = p.getBoolean(KEY_CONNECTED, false),
            autoBackupEnabled = p.getBoolean(KEY_AUTO_ENABLED, true),
            pendingBackup = p.getBoolean(KEY_PENDING_BACKUP, false),
            needsReauth = p.getBoolean(KEY_NEEDS_REAUTH, false),
            lastBackupMillis = p.getLong(KEY_LAST_BACKUP_MILLIS, 0L),
            lastBackupDate = p.getString(KEY_LAST_BACKUP_DATE, "").orEmpty(),
            lastBackupRecordCount = count,
            lastPayloadHash = p.getString(KEY_LAST_PAYLOAD_HASH, "").orEmpty(),
            folderId = p.getString(KEY_FOLDER_ID, "").orEmpty(),
            remoteJsonFile = jsonInfo,
            remoteExcelFile = excelInfo,
            linkedExcelDocUri = p.getString(KEY_LINKED_EXCEL_DOC_URI, "").orEmpty(),
            linkedJsonDocUri = p.getString(KEY_LINKED_JSON_DOC_URI, "").orEmpty(),
            cloudOAuthBlocked = p.getBoolean(KEY_CLOUD_OAUTH_BLOCKED, false)
        )
    }

    fun setConnected(context: Context, connected: Boolean) {
        prefs(context).edit()
            .putBoolean(KEY_CONNECTED, connected)
            .apply()
    }

    fun setAutoBackupEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit()
            .putBoolean(KEY_AUTO_ENABLED, enabled)
            .apply()
    }

    fun setPendingBackup(context: Context, pending: Boolean) {
        prefs(context).edit()
            .putBoolean(KEY_PENDING_BACKUP, pending)
            .apply()
    }

    fun setNeedsReauth(context: Context, needsReauth: Boolean) {
        prefs(context).edit()
            .putBoolean(KEY_NEEDS_REAUTH, needsReauth)
            .apply()
    }

    fun setLinkedExcelDocUri(context: Context, uriString: String) {
        prefs(context).edit()
            .putString(KEY_LINKED_EXCEL_DOC_URI, uriString)
            .apply()
    }

    fun setLinkedJsonDocUri(context: Context, uriString: String) {
        prefs(context).edit()
            .putString(KEY_LINKED_JSON_DOC_URI, uriString)
            .apply()
    }

    fun setCloudOAuthBlocked(context: Context, blocked: Boolean) {
        prefs(context).edit()
            .putBoolean(KEY_CLOUD_OAUTH_BLOCKED, blocked)
            .apply()
    }

    fun recordLinkedDocumentBackupSuccess(
        context: Context,
        payload: GanadoDriveBackupPayload,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        val count = payload.totalRecordCount()
        val hash = computeBackupHash(payload)
        val today = todayLocalIsoDate(nowMillis)
        prefs(context).edit()
            .putBoolean(KEY_CONNECTED, true)
            .putBoolean(KEY_PENDING_BACKUP, false)
            .putLong(KEY_LAST_BACKUP_MILLIS, nowMillis)
            .putString(KEY_LAST_BACKUP_DATE, today)
            .putInt(KEY_LAST_BACKUP_COUNT, count)
            .putString(KEY_LAST_PAYLOAD_HASH, hash)
            .apply()
    }

    fun recordBackupSuccess(
        context: Context,
        payload: GanadoDriveBackupPayload,
        result: DriveFullBackupResult,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        val count = payload.totalRecordCount()
        val hash = computeBackupHash(payload)
        val today = todayLocalIsoDate(nowMillis)
        prefs(context).edit()
            .putBoolean(KEY_CONNECTED, true)
            .putBoolean(KEY_PENDING_BACKUP, false)
            .putBoolean(KEY_NEEDS_REAUTH, false)
            .putBoolean(KEY_CLOUD_OAUTH_BLOCKED, false)
            .putLong(KEY_LAST_BACKUP_MILLIS, nowMillis)
            .putString(KEY_LAST_BACKUP_DATE, today)
            .putInt(KEY_LAST_BACKUP_COUNT, count)
            .putString(KEY_LAST_PAYLOAD_HASH, hash)
            .putString(KEY_FOLDER_ID, result.folderId)
            .putString(KEY_REMOTE_FILE_ID, result.jsonFile.id)
            .putString(KEY_REMOTE_FILE_NAME, result.jsonFile.name)
            .putString(KEY_REMOTE_MODIFIED, result.jsonFile.modifiedTime)
            .putLong(KEY_REMOTE_SIZE, result.jsonFile.sizeBytes)
            .putString(KEY_REMOTE_WEB_LINK, result.jsonFile.webViewLink)
            .putString(KEY_EXCEL_FILE_ID, result.excelFile.id)
            .putString(KEY_EXCEL_FILE_NAME, result.excelFile.name)
            .putString(KEY_EXCEL_MODIFIED, result.excelFile.modifiedTime)
            .putLong(KEY_EXCEL_SIZE, result.excelFile.sizeBytes)
            .putString(KEY_EXCEL_WEB_LINK, result.excelFile.webViewLink)
            .apply()
    }

    fun updateRemoteFiles(
        context: Context,
        jsonInfo: DriveBackupFileInfo?,
        excelInfo: DriveBackupFileInfo?
    ) {
        val editor = prefs(context).edit()
        if (jsonInfo != null) {
            editor
                .putString(KEY_REMOTE_FILE_ID, jsonInfo.id)
                .putString(KEY_REMOTE_FILE_NAME, jsonInfo.name)
                .putString(KEY_REMOTE_MODIFIED, jsonInfo.modifiedTime)
                .putLong(KEY_REMOTE_SIZE, jsonInfo.sizeBytes)
                .putString(KEY_REMOTE_WEB_LINK, jsonInfo.webViewLink)
        }
        if (excelInfo != null) {
            editor
                .putString(KEY_EXCEL_FILE_ID, excelInfo.id)
                .putString(KEY_EXCEL_FILE_NAME, excelInfo.name)
                .putString(KEY_EXCEL_MODIFIED, excelInfo.modifiedTime)
                .putLong(KEY_EXCEL_SIZE, excelInfo.sizeBytes)
                .putString(KEY_EXCEL_WEB_LINK, excelInfo.webViewLink)
        }
        editor.apply()
    }

    fun recordRestoreSuccess(
        context: Context,
        payload: GanadoDriveBackupPayload,
        jsonInfo: DriveBackupFileInfo
    ) {
        val hash = computeBackupHash(payload)
        prefs(context).edit()
            .putString(KEY_LAST_PAYLOAD_HASH, hash)
            .putBoolean(KEY_PENDING_BACKUP, false)
            .putString(KEY_REMOTE_FILE_ID, jsonInfo.id)
            .putString(KEY_REMOTE_FILE_NAME, jsonInfo.name)
            .putString(KEY_REMOTE_MODIFIED, jsonInfo.modifiedTime)
            .putLong(KEY_REMOTE_SIZE, jsonInfo.sizeBytes)
            .putString(KEY_REMOTE_WEB_LINK, jsonInfo.webViewLink)
            .apply()
    }

    fun saveLatestSnapshot(context: Context, payload: GanadoDriveBackupPayload) {
        runCatching {
            val file = File(context.applicationContext.filesDir, SNAPSHOT_FILE_NAME)
            file.writeText(serializeBackupPayload(payload), Charsets.UTF_8)
        }
    }

    fun loadLatestSnapshot(context: Context): GanadoDriveBackupPayload? {
        return runCatching {
            val file = File(context.applicationContext.filesDir, SNAPSHOT_FILE_NAME)
            if (!file.exists()) return null
            parseBackupPayload(file.readText(Charsets.UTF_8))
        }.getOrNull()
    }

    fun clearAll(context: Context) {
        prefs(context).edit().clear().apply()
        runCatching {
            val file = File(context.applicationContext.filesDir, SNAPSHOT_FILE_NAME)
            if (file.exists()) file.delete()
        }
    }
}
