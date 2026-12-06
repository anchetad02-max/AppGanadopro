package com.example.drive

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.R
import com.example.auth.isFirebaseConfigured
import com.example.data.FarmProfilePrefs
import com.example.data.LocalLivestockRepository
import com.example.model.Animal
import com.example.model.CalvingRecord
import com.example.model.InseminationRecord
import com.example.model.PregnancyRecord
import com.example.model.VaccinationRecord
import com.example.model.WeightRecord
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

class DailyDriveBackupWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val state = DriveBackupStore.readState(applicationContext)
        if (!state.isConnected || !state.autoBackupEnabled) {
            return Result.success()
        }

        val payload = loadCurrentBackupPayload(applicationContext)
            ?: return Result.success()

        if (payload.totalRecordCount() == 0 && state.lastPayloadHash.isEmpty()) {
            return Result.success()
        }

        val today = todayLocalIsoDate()
        val currentHash = computeBackupHash(payload)
        if (!shouldRunAutoBackupOnChangeOrConnect(
                todayIso = today,
                lastBackupDate = state.lastBackupDate,
                pendingBackup = state.pendingBackup,
                currentPayloadHash = currentHash,
                lastPayloadHash = state.lastPayloadHash,
                hasRecordsOrHistory = payload.totalRecordCount() > 0 || state.lastPayloadHash.isNotEmpty(),
                isConnected = state.isConnected,
                autoBackupEnabled = state.autoBackupEnabled,
                isOnline = true
            )
        ) {
            return Result.success()
        }

        if (state.cloudOAuthBlocked) {
            if (state.hasLinkedDeviceFile) {
                syncLinkedDeviceDocumentsInWorker(state, payload)
            }
            return Result.success()
        }

        val profile = FarmProfilePrefs.read(applicationContext)
        val repository = GoogleDriveBackupRepository()
        val token = when (val auth = repository.requestDriveToken(applicationContext, profile.preferredGoogleEmail)) {
            is DriveAuthOutcome.Authorized -> auth.accessToken
            is DriveAuthOutcome.NeedsResolution -> {
                if (syncLinkedDeviceDocumentsInWorker(state, payload)) {
                    return Result.success()
                }
                DriveBackupStore.setNeedsReauth(applicationContext, true)
                DriveBackupStore.setPendingBackup(applicationContext, true)
                return Result.success()
            }
            is DriveAuthOutcome.Failed -> {
                Log.w(TAG, "Drive auth failed in worker: ${auth.message}")
                if (auth.isApiConsoleUnregistered) {
                    DriveBackupStore.setCloudOAuthBlocked(applicationContext, true)
                }
                if (syncLinkedDeviceDocumentsInWorker(state, payload)) {
                    return Result.success()
                }
                if (auth.isApiConsoleUnregistered) {
                    return Result.success()
                }
                return if (runAttemptCount < MAX_RETRIES) Result.retry() else Result.failure()
            }
        }

        return repository.uploadFullBackup(
            accessToken = token,
            payload = payload,
            knownFolderId = state.folderId,
            knownJsonFileId = state.remoteJsonFile?.id.orEmpty(),
            knownExcelFileId = state.remoteExcelFile?.id.orEmpty()
        ).fold(
            onSuccess = { fullResult ->
                DriveBackupStore.recordBackupSuccess(applicationContext, payload, fullResult)
                DriveBackupStore.saveLatestSnapshot(applicationContext, payload)
                Result.success()
            },
            onFailure = { err ->
                Log.w(TAG, "Background Drive backup failed", err)
                DriveBackupStore.setPendingBackup(applicationContext, true)
                if (runAttemptCount < MAX_RETRIES) Result.retry() else Result.failure()
            }
        )
    }

    private suspend fun syncLinkedDeviceDocumentsInWorker(
        state: StoredDriveState,
        payload: GanadoDriveBackupPayload
    ): Boolean {
        if (state.linkedExcelDocUri.isBlank() && state.linkedJsonDocUri.isBlank()) {
            return false
        }
        var updated = 0
        if (state.linkedExcelDocUri.isNotBlank()) {
            runCatching {
                val excelBytes = withContext(Dispatchers.IO) { buildGanadoExcelWorkbook(payload) }
                writeBytesToLinkedUri(Uri.parse(state.linkedExcelDocUri), excelBytes)
            }.onSuccess { updated++ }
        }
        if (state.linkedJsonDocUri.isNotBlank()) {
            runCatching {
                val jsonBytes = serializeBackupPayload(payload).toByteArray(Charsets.UTF_8)
                writeBytesToLinkedUri(Uri.parse(state.linkedJsonDocUri), jsonBytes)
            }.onSuccess { updated++ }
        }
        if (updated > 0) {
            DriveBackupStore.recordLinkedDocumentBackupSuccess(applicationContext, payload)
            DriveBackupStore.saveLatestSnapshot(applicationContext, payload)
            return true
        }
        return false
    }

    private suspend fun writeBytesToLinkedUri(uri: Uri, bytes: ByteArray) {
        withContext(Dispatchers.IO) {
            var lastSecurityErr: SecurityException? = null
            val stream = listOf("wt", "rwt", "w").firstNotNullOfOrNull { mode ->
                try {
                    applicationContext.contentResolver.openOutputStream(uri, mode)
                } catch (sec: SecurityException) {
                    lastSecurityErr = sec
                    null
                } catch (_: Exception) {
                    null
                }
            } ?: lastSecurityErr?.let { throw it }
                ?: throw IllegalStateException("No write permission for linked URI")
            stream.use { out ->
                out.write(bytes)
                out.flush()
            }
        }
    }

    private suspend fun loadCurrentBackupPayload(context: Context): GanadoDriveBackupPayload? {
        val firebaseAvailable = runCatching { isFirebaseConfigured(context) }.getOrDefault(false)
        val user = if (firebaseAvailable) runCatching { Firebase.auth.currentUser }.getOrNull() else null
        val profile = FarmProfilePrefs.read(context)

        if (user != null) {
            val cloudPayload = runCatching {
                val db = FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))
                val userDoc = db.collection("users").document(user.uid)
                val animals = userDoc.collection("animals").get().await()
                    .toObjects(Animal::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                val vaccinations = userDoc.collection("vaccinations").get().await()
                    .toObjects(VaccinationRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                val weights = userDoc.collection("weights").get().await()
                    .toObjects(WeightRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                val inseminations = userDoc.collection("inseminations").get().await()
                    .toObjects(InseminationRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                val pregnancies = userDoc.collection("pregnancies").get().await()
                    .toObjects(PregnancyRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                val calvings = userDoc.collection("calvings").get().await()
                    .toObjects(CalvingRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                buildDriveBackupPayload(
                    animals = animals,
                    vaccinations = vaccinations,
                    weights = weights,
                    inseminations = inseminations,
                    pregnancies = pregnancies,
                    calvings = calvings,
                    sourceMode = "cloud",
                    farmName = profile.farmName,
                    ownerName = profile.ownerName
                )
            }.onFailure { err ->
                if (err is CancellationException) throw err
                Log.w(TAG, "Failed reading Firestore in background worker, falling back to snapshot", err)
            }.getOrNull()

            if (cloudPayload != null && cloudPayload.totalRecordCount() > 0) {
                return cloudPayload
            }
        } else {
            val localPayload = runCatching {
                val repo = LocalLivestockRepository(context)
                buildDriveBackupPayload(
                    animals = repo.observeAnimals().first(),
                    vaccinations = repo.observeVaccinations().first(),
                    weights = repo.observeWeights().first(),
                    inseminations = repo.observeInseminations().first(),
                    pregnancies = repo.observePregnancies().first(),
                    calvings = repo.observeCalvings().first(),
                    sourceMode = "local",
                    farmName = profile.farmName,
                    ownerName = profile.ownerName
                )
            }.onFailure { err ->
                if (err is CancellationException) throw err
            }.getOrNull()

            if (localPayload != null && localPayload.totalRecordCount() > 0) {
                return localPayload
            }
        }

        return DriveBackupStore.loadLatestSnapshot(context)
    }

    private companion object {
        const val TAG = "DailyDriveWorker"
        const val MAX_RETRIES = 3
    }
}

object DriveBackupScheduler {
    private const val DAILY_WORK_NAME = "ganadopro_daily_drive_backup"
    private const val RECONNECT_WORK_NAME = "ganadopro_reconnect_drive_backup"

    private val connectedConstraints: Constraints = Constraints.Builder()
        .setRequiredNetworkType(NetworkType.CONNECTED)
        .build()

    fun syncDailySchedule(
        context: Context,
        isConnected: Boolean,
        autoBackupEnabled: Boolean
    ) {
        val wm = WorkManager.getInstance(context.applicationContext)
        if (isConnected && autoBackupEnabled) {
            val periodicRequest = PeriodicWorkRequestBuilder<DailyDriveBackupWorker>(
                24,
                TimeUnit.HOURS
            )
                .setConstraints(connectedConstraints)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.MINUTES)
                .build()
            wm.enqueueUniquePeriodicWork(
                DAILY_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                periodicRequest
            )
        } else {
            wm.cancelUniqueWork(DAILY_WORK_NAME)
            wm.cancelUniqueWork(RECONNECT_WORK_NAME)
        }
    }

    fun scheduleWhenOnlineBackup(context: Context) {
        val wm = WorkManager.getInstance(context.applicationContext)
        val oneTimeRequest = OneTimeWorkRequestBuilder<DailyDriveBackupWorker>()
            .setConstraints(connectedConstraints)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 10, TimeUnit.MINUTES)
            .build()
        wm.enqueueUniqueWork(
            RECONNECT_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            oneTimeRequest
        )
    }
}
