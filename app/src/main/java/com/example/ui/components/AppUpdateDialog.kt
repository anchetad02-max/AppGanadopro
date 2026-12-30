package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.StatusHealthy
import com.example.ui.theme.StatusHealthyBg
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningBg
import com.example.update.AppUpdateInfo
import com.example.viewmodel.PreUpdateBackupOutcome

sealed interface AppUpdateDialogPhase {
    data object Ready : AppUpdateDialogPhase
    data object BackingUp : AppUpdateDialogPhase
    data class BackupDone(
        val outcome: PreUpdateBackupOutcome,
        val downloadStarted: Boolean
    ) : AppUpdateDialogPhase
}

@Composable
fun AppUpdateDialog(
    updateInfo: AppUpdateInfo,
    currentVersionName: String,
    phase: AppUpdateDialogPhase,
    onBackupAndDownloadClick: () -> Unit,
    onDownloadAgainClick: () -> Unit,
    onOpenBackupSheetClick: () -> Unit,
    onDismissLater: () -> Unit
) {
    AlertDialog(
        onDismissRequest = {
            if (phase !is AppUpdateDialogPhase.BackingUp) {
                onDismissLater()
            }
        },
        icon = {
            when (phase) {
                AppUpdateDialogPhase.Ready,
                AppUpdateDialogPhase.BackingUp -> Icon(
                    imageVector = Icons.Default.SystemUpdate,
                    contentDescription = "Actualización disponible",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(30.dp)
                )
                is AppUpdateDialogPhase.BackupDone -> if (phase.outcome.cloudOrLinkedSucceeded) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "Respaldo completado",
                        tint = StatusHealthy,
                        modifier = Modifier.size(30.dp)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = "Atención con el respaldo",
                        tint = StatusWarning,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }
        },
        title = {
            val titleText = when (phase) {
                AppUpdateDialogPhase.Ready -> "Nueva versión disponible"
                AppUpdateDialogPhase.BackingUp -> "Respaldando información..."
                is AppUpdateDialogPhase.BackupDone -> if (phase.outcome.cloudOrLinkedSucceeded) {
                    "Respaldo listo"
                } else {
                    "Respaldo parcial"
                }
            }
            Text(
                text = titleText,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (phase) {
                    AppUpdateDialogPhase.Ready -> {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "Versión ${updateInfo.versionName} (compilación ${updateInfo.versionCode})",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = "Instalada: v$currentVersionName",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                )
                            }
                        }
                        if (updateInfo.notes.isNotBlank()) {
                            Text(
                                text = updateInfo.notes,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "Antes de descargar, GanadoPro hará un respaldo automático de tus datos y te avisará cuando esté listo.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    AppUpdateDialogPhase.BackingUp -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                strokeWidth = 2.5.dp
                            )
                            Text(
                                text = "Guardando tu copia de seguridad antes de iniciar la descarga...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    is AppUpdateDialogPhase.BackupDone -> {
                        val isOk = phase.outcome.cloudOrLinkedSucceeded
                        Surface(
                            color = if (isOk) StatusHealthyBg else StatusWarningBg,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = phase.outcome.summaryMessage,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (isOk) StatusHealthy else StatusWarning,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                        Text(
                            text = when {
                                phase.downloadStarted -> "Se inició la descarga de GanadoPro ${updateInfo.versionName}. Instala el APK al terminar."
                                isOk -> "Ya puedes descargar GanadoPro ${updateInfo.versionName} e instalarlo encima de la app actual."
                                else -> "Puedes abrir Respaldo para subir tus datos a Google Drive o descargar la actualización bajo tu criterio."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        },
        confirmButton = {
            when (phase) {
                AppUpdateDialogPhase.Ready -> Button(
                    onClick = onBackupAndDownloadClick,
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("download_update_button")
                ) {
                    Text("Respaldar y descargar", maxLines = 1)
                }
                AppUpdateDialogPhase.BackingUp -> Unit
                is AppUpdateDialogPhase.BackupDone -> if (phase.downloadStarted) {
                    Button(
                        onClick = onDismissLater,
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("close_update_done_button")
                    ) {
                        Text("Cerrar", maxLines = 1)
                    }
                } else {
                    Button(
                        onClick = onDownloadAgainClick,
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("download_update_button")
                    ) {
                        Text(
                            text = if (phase.outcome.cloudOrLinkedSucceeded) "Descargar" else "Descargar igual",
                            maxLines = 1
                        )
                    }
                }
            }
        },
        dismissButton = {
            when (phase) {
                AppUpdateDialogPhase.Ready -> TextButton(
                    onClick = onDismissLater,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("dismiss_update_button")
                ) {
                    Text("Más tarde", maxLines = 1)
                }
                AppUpdateDialogPhase.BackingUp -> Unit
                is AppUpdateDialogPhase.BackupDone -> if (phase.downloadStarted) {
                    TextButton(
                        onClick = onDownloadAgainClick,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("retry_download_update_button")
                    ) {
                        Text("Descargar de nuevo", maxLines = 1)
                    }
                } else if (!phase.outcome.cloudOrLinkedSucceeded) {
                    TextButton(
                        onClick = onOpenBackupSheetClick,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("open_backup_before_update_button")
                    ) {
                        Text("Ir a Respaldo", maxLines = 1)
                    }
                } else {
                    TextButton(
                        onClick = onDismissLater,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("dismiss_update_button")
                    ) {
                        Text("Cerrar", maxLines = 1)
                    }
                }
            }
        }
    )
}
