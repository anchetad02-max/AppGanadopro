package com.example.ui.screens

import android.accounts.AccountManager
import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DriveFileMove
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import com.example.ui.components.modalSheetSafeBottomPadding
import com.example.ui.components.rememberHostNavigationBarBottomInset
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.drive.DRIVE_BACKUP_FILE_NAME
import com.example.drive.DRIVE_BACKUP_FOLDER_NAME
import com.example.drive.DRIVE_EXCEL_FILE_NAME
import com.example.drive.DRIVE_EXCEL_MIME
import com.example.drive.GanadoDriveBackupPayload
import com.example.drive.createShareExcelIntent
import com.example.ui.components.StatusBadge
import com.example.ui.theme.StatusHealthy
import com.example.ui.theme.StatusHealthyBg
import com.example.ui.theme.StatusInseminated
import com.example.ui.theme.StatusInseminatedBg
import com.example.ui.theme.StatusUrgent
import com.example.ui.theme.StatusUrgentBg
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningBg
import com.example.viewmodel.DriveBackupUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DriveBackupSheet(
    payload: GanadoDriveBackupPayload,
    driveState: DriveBackupUiState,
    signedInEmail: String,
    isOnline: Boolean,
    onSelectGoogleAccount: (String) -> Unit,
    onToggleAutoBackup: (Boolean) -> Unit,
    onBackupNow: () -> Unit,
    onCheckRemoteBackup: () -> Unit,
    onRestoreFromDrive: () -> Unit,
    onLinkAndSaveExcelUri: (Uri) -> Unit,
    onLinkAndSaveJsonUri: (Uri) -> Unit,
    onUpdateLinkedDeviceFilesNow: () -> Unit,
    onRestoreFromDocumentUri: (Uri) -> Unit,
    onRetryCloudBackup: () -> Unit = onBackupNow,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showRestoreConfirm by remember { mutableStateOf(false) }
    var localShareError by remember { mutableStateOf<String?>(null) }
    val isBusy = driveState.isBackingUp || driveState.isRestoring || driveState.isCheckingRemote
    val activeAccountLabel = driveState.preferredGoogleEmail.ifBlank { signedInEmail }

    val accountChooserLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val email = result.data?.getStringExtra(AccountManager.KEY_ACCOUNT_NAME).orEmpty()
            if (email.isNotBlank()) {
                onSelectGoogleAccount(email)
            }
        }
    }

    val createExcelDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(DRIVE_EXCEL_MIME)
    ) { uri ->
        if (uri != null) {
            onLinkAndSaveExcelUri(uri)
        }
    }

    val createJsonDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            onLinkAndSaveJsonUri(uri)
        }
    }

    val openJsonDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onRestoreFromDocumentUri(uri)
        }
    }

    val hostBottomInset = rememberHostNavigationBarBottomInset()
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        sheetMaxWidth = 640.dp,
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface,
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .modalSheetSafeBottomPadding(hostBottomInset)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Libro Excel y Respaldo Drive",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        text = "${payload.totalRecordCount()} registro(s) en tu hato actual",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                when {
                    driveState.pendingBackup -> StatusBadge(
                        label = "Pendiente",
                        textColor = StatusWarning,
                        backgroundColor = StatusWarningBg
                    )
                    driveState.isBackedUpToday -> StatusBadge(
                        label = "Respaldado hoy",
                        textColor = StatusHealthy,
                        backgroundColor = StatusHealthyBg
                    )
                    driveState.isConnected -> StatusBadge(
                        label = "Conectado",
                        textColor = StatusHealthy,
                        backgroundColor = StatusHealthyBg
                    )
                    else -> StatusBadge(
                        label = "Sin conectar",
                        textColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        backgroundColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                }
            }

            // Registered Google Account on This Device Card
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    contentColor = MaterialTheme.colorScheme.onSurface
                ),
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AccountCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Cuenta Google del dispositivo",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = activeAccountLabel.ifBlank { "Selecciona una cuenta Google registrada en este teléfono" },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                val intent = AccountManager.newChooseAccountIntent(
                                    null,
                                    null,
                                    arrayOf("com.google"),
                                    null,
                                    null,
                                    null,
                                    null
                                )
                                accountChooserLauncher.launch(intent)
                            }.onFailure {
                                localShareError = "No hay cuentas Google disponibles en Ajustes de este dispositivo."
                            }
                        },
                        enabled = !isBusy,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .heightIn(min = 44.dp)
                            .testTag("drive_choose_account_button")
                    ) {
                        Text(
                            text = if (activeAccountLabel.isBlank()) "Elegir" else "Cambiar",
                            maxLines = 1
                        )
                    }
                }
            }

            if (!isOnline) {
                Surface(
                    color = StatusWarningBg,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.CloudOff,
                            contentDescription = null,
                            tint = StatusWarning,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Sin conexión a internet. Tu libro de Excel y copia de respaldo se actualizarán automáticamente en el mismo archivo al conectarte.",
                            style = MaterialTheme.typography.bodySmall,
                            color = StatusWarning
                        )
                    }
                }
            }

            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ),
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = "Actualización automática al conectar",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Cada vez que te conectas a internet con cambios (o manualmente), actualiza el mismo archivo de respaldo y libro Excel (.xlsx) sin crear copias nuevas.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = driveState.autoBackupEnabled,
                        onCheckedChange = onToggleAutoBackup,
                        modifier = Modifier.testTag("drive_auto_backup_switch")
                    )
                }
            }

            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                ),
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.FolderOpen,
                            contentDescription = null,
                            tint = StatusInseminated,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Carpeta en Drive: $DRIVE_BACKUP_FOLDER_NAME",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.TableChart,
                            contentDescription = null,
                            tint = StatusHealthy,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "$DRIVE_EXCEL_FILE_NAME (libro único)",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "7 hojas: Resumen, Inventario, Engorde y Pesajes, Vacunas, Inseminaciones, Preñez y Partos",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        val excelLink = driveState.excelFileInfo?.webViewLink.orEmpty()
                        if (excelLink.isNotBlank()) {
                            TextButton(
                                onClick = {
                                    runCatching {
                                        val intent = Intent(
                                            Intent.ACTION_VIEW,
                                            Uri.parse(excelLink)
                                        )
                                        context.startActivity(intent)
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                    contentDescription = "Abrir Excel en Drive",
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Abrir", maxLines = 1)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CloudDone,
                            contentDescription = null,
                            tint = StatusInseminated,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = DRIVE_BACKUP_FILE_NAME,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Copia de seguridad completa para restaurar en cualquier teléfono",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    if (driveState.hasLinkedDeviceFile) {
                        Text(
                            text = buildString {
                                append("Vinculado en Drive/dispositivo: ")
                                val parts = mutableListOf<String>()
                                if (driveState.linkedExcelDocUri.isNotBlank()) parts.add("Libro Excel (.xlsx)")
                                if (driveState.linkedJsonDocUri.isNotBlank()) parts.add("Copia (.json)")
                                append(parts.joinToString(" + "))
                            },
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = StatusHealthy
                        )
                    }

                    if (driveState.lastBackupMillis > 0L) {
                        Text(
                            text = "Último respaldo: ${formatTimestampMillis(driveState.lastBackupMillis)} (${driveState.lastBackupRecordCount} registros)" +
                                if (driveState.isBackedUpToday) " • Al día hoy" else " • Pendiente hoy",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (driveState.isBackedUpToday) StatusHealthy else StatusWarning
                        )
                    } else if (driveState.excelFileInfo != null || driveState.remoteFileInfo != null) {
                        Text(
                            text = "Archivos detectados en tu Google Drive listos para actualizar o restaurar.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = StatusInseminated
                        )
                    } else {
                        Text(
                            text = "Aún no se ha guardado ningún libro Excel ni respaldo.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CountPill("${payload.animals.size} animales")
                        CountPill("${payload.vaccinations.size} vacunas")
                        CountPill("${payload.weights.size} pesajes")
                        CountPill("${payload.inseminations.size} inseminaciones")
                        CountPill("${payload.pregnancies.size} preñeces")
                        CountPill("${payload.calvings.size} partos")
                    }
                }
            }

            if (driveState.needsReauth) {
                Surface(
                    color = StatusInseminatedBg,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Toca \"Actualizar libro único y respaldo\" para confirmar el permiso de Google Drive y activar la actualización automática al conectar.",
                        style = MaterialTheme.typography.bodySmall,
                        color = StatusInseminated,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            driveState.statusMessage?.let { msg ->
                Surface(
                    color = StatusHealthyBg,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.CloudDone,
                            contentDescription = null,
                            tint = StatusHealthy,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = StatusHealthy
                        )
                    }
                }
            }

            (driveState.errorMessage ?: localShareError)?.let { err ->
                Surface(
                    color = if (driveState.isApiConsoleUnregistered) StatusWarningBg else StatusUrgentBg,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = err,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (driveState.isApiConsoleUnregistered) StatusWarning else StatusUrgent
                        )
                        if (driveState.isApiConsoleUnregistered) {
                            FilledTonalButton(
                                onClick = { createExcelDocLauncher.launch(DRIVE_EXCEL_FILE_NAME) },
                                enabled = !isBusy,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("drive_unregistered_fallback_button")
                            ) {
                                Text(
                                    text = "Vincular y guardar Excel en Drive del teléfono",
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }

            Button(
                onClick = {
                    if (driveState.isApiConsoleUnregistered) {
                        if (driveState.hasLinkedDeviceFile) {
                            onUpdateLinkedDeviceFilesNow()
                        } else {
                            createExcelDocLauncher.launch(DRIVE_EXCEL_FILE_NAME)
                        }
                    } else {
                        onBackupNow()
                    }
                },
                enabled = !isBusy,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("drive_backup_now_button")
            ) {
                if (driveState.isBackingUp) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Guardando Excel y respaldo en Drive...", textAlign = TextAlign.Center)
                } else {
                    Icon(
                        imageVector = Icons.Default.CloudUpload,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = when {
                            driveState.isApiConsoleUnregistered && driveState.hasLinkedDeviceFile ->
                                "Actualizar Excel en Drive del teléfono"
                            driveState.isApiConsoleUnregistered ->
                                "Vincular Excel en Google Drive del teléfono"
                            driveState.isConnected ->
                                "Actualizar libro único y respaldo"
                            else ->
                                "Conectar y subir a Google Drive"
                        },
                        textAlign = TextAlign.Center
                    )
                }
            }

            // Universal Device Google Drive / Files Card (works on ANY device regardless of APK SHA-1)
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (driveState.isApiConsoleUnregistered) {
                        MaterialTheme.colorScheme.surfaceContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLowest
                    },
                    contentColor = MaterialTheme.colorScheme.onSurface
                ),
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.DriveFileMove,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Guardar directo en Drive del dispositivo",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Text(
                        text = "Funciona en cualquier teléfono usando la app de Google Drive de tu cuenta registrada, sin depender de certificados SHA-1.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (driveState.hasLinkedDeviceFile) {
                        FilledTonalButton(
                            onClick = onUpdateLinkedDeviceFilesNow,
                            enabled = !isBusy,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("drive_update_linked_file_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Save,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Actualizar archivo vinculado ahora", maxLines = 1)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(
                            onClick = { createExcelDocLauncher.launch(DRIVE_EXCEL_FILE_NAME) },
                            enabled = !isBusy,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("drive_saf_save_excel_button")
                        ) {
                            Text(
                                text = "Guardar Excel",
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                        OutlinedButton(
                            onClick = { createJsonDocLauncher.launch(DRIVE_BACKUP_FILE_NAME) },
                            enabled = !isBusy,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("drive_saf_save_json_button")
                        ) {
                            Text(
                                text = "Guardar copia",
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = { openJsonDocLauncher.launch(arrayOf("application/json", "*/*")) },
                        enabled = !isBusy,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("drive_saf_restore_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.CloudDownload,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Importar respaldo desde Drive",
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            FilledTonalButton(
                onClick = {
                    localShareError = null
                    createShareExcelIntent(context, payload)
                        .onSuccess { chooser -> context.startActivity(chooser) }
                        .onFailure { err ->
                            localShareError = err.localizedMessage ?: "No se pudo generar el archivo Excel."
                        }
                },
                enabled = !isBusy,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("drive_share_excel_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Share,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Compartir libro Excel (.xlsx)",
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (driveState.isApiConsoleUnregistered) {
                TextButton(
                    onClick = onRetryCloudBackup,
                    enabled = isOnline && !isBusy,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .testTag("drive_retry_cloud_api_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Reintentar API Nube de Google")
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onCheckRemoteBackup,
                        enabled = isOnline && !isBusy,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("drive_check_remote_button")
                    ) {
                        if (driveState.isCheckingRemote) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Verificar nube",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    OutlinedButton(
                        onClick = { showRestoreConfirm = true },
                        enabled = isOnline && !isBusy,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("drive_restore_button")
                    ) {
                        if (driveState.isRestoring) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(
                                imageVector = Icons.Default.CloudDownload,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Restaurar nube",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }

    if (showRestoreConfirm) {
        AlertDialog(
            onDismissRequest = { showRestoreConfirm = false },
            title = { Text("Restaurar desde Google Drive") },
            text = {
                Text(
                    text = "Se descargará el archivo $DRIVE_BACKUP_FILE_NAME de tu cuenta de Drive y se importarán todos tus animales, vacunas, pesajes, inseminaciones, preñeces y partos.",
                    modifier = Modifier.verticalScroll(rememberScrollState())
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showRestoreConfirm = false
                        onRestoreFromDrive()
                    }
                ) {
                    Text("Restaurar datos")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRestoreConfirm = false }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
private fun CountPill(label: String) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = MaterialTheme.shapes.small
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

private fun formatTimestampMillis(millis: Long): String {
    val sdf = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
    return sdf.format(Date(millis))
}
