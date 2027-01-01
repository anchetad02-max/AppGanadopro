package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.StatusHealthy
import com.example.ui.theme.StatusHealthyBg
import com.example.ui.theme.StatusUrgent
import com.example.ui.theme.StatusUrgentBg
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningBg

enum class ChangeActionType(
    val defaultTitle: String,
    val badgeLabel: String
) {
    ADD(
        defaultTitle = "Validar nuevo registro",
        badgeLabel = "AÑADIR"
    ),
    UPDATE(
        defaultTitle = "Validar modificación",
        badgeLabel = "MODIFICAR"
    ),
    DELETE(
        defaultTitle = "Validar eliminación",
        badgeLabel = "ELIMINAR"
    )
}

data class PendingChangeRequest(
    val type: ChangeActionType,
    val title: String = type.defaultTitle,
    val summary: String,
    val details: List<String> = emptyList(),
    val confirmLabel: String = "Validar",
    val rejectLabel: String = "Rechazar",
    val onConfirm: () -> Unit,
    val onReject: (() -> Unit)? = null
)

fun formatChangeCountLabel(count: Int, singular: String, plural: String): String =
    if (count == 1) "1 $singular" else "$count $plural"

@Composable
fun ChangeValidationDialog(
    request: PendingChangeRequest,
    onValidate: () -> Unit,
    onReject: () -> Unit
) {
    val accentColor = when (request.type) {
        ChangeActionType.ADD -> StatusHealthy
        ChangeActionType.UPDATE -> StatusWarning
        ChangeActionType.DELETE -> StatusUrgent
    }
    val accentBg = when (request.type) {
        ChangeActionType.ADD -> StatusHealthyBg
        ChangeActionType.UPDATE -> StatusWarningBg
        ChangeActionType.DELETE -> StatusUrgentBg
    }
    val icon = when (request.type) {
        ChangeActionType.ADD -> Icons.Default.AddCircleOutline
        ChangeActionType.UPDATE -> Icons.Default.Edit
        ChangeActionType.DELETE -> Icons.Default.DeleteOutline
    }
    val cleanDetails = request.details.map { it.trim() }.filter { it.isNotEmpty() }

    AlertDialog(
        onDismissRequest = onReject,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = false
        ),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurface,
        icon = {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = accentBg,
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f))
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = request.type.badgeLabel,
                    tint = accentColor,
                    modifier = Modifier
                        .padding(10.dp)
                        .size(26.dp)
                )
            }
        },
        title = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                StatusBadge(
                    label = request.type.badgeLabel,
                    textColor = accentColor,
                    backgroundColor = accentBg
                )
                Text(
                    text = request.title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = request.summary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (cleanDetails.isNotEmpty()) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            cleanDetails.forEach { line ->
                                Row(
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "•",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = accentColor
                                    )
                                    Text(
                                        text = line,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
                Text(
                    text = if (request.type == ChangeActionType.DELETE) {
                        "¿Deseas validar esta eliminación o rechazarla para conservar el registro?"
                    } else {
                        "¿Deseas validar este cambio o rechazarlo?"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onValidate,
                colors = if (request.type == ChangeActionType.DELETE) {
                    ButtonDefaults.buttonColors(
                        containerColor = StatusUrgent,
                        contentColor = Color.White
                    )
                } else {
                    ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("change_validation_confirm_button")
            ) {
                Text(request.confirmLabel, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onReject,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.onSurface
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("change_validation_reject_button")
            ) {
                Text(request.rejectLabel, fontWeight = FontWeight.SemiBold)
            }
        }
    )
}
