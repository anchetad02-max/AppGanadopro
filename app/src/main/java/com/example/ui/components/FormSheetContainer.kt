package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningBg
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

object GanadoMotion {
    const val FORM_ENTER_MS = 180
    const val FORM_EXIT_MS = 140
}

enum class FormDismissAction {
    IGNORE,
    PROMPT_DISCARD,
    DISMISS
}

fun resolveFormDismissAction(
    hasUnsavedChanges: Boolean,
    isSaving: Boolean
): FormDismissAction = when {
    isSaving -> FormDismissAction.IGNORE
    hasUnsavedChanges -> FormDismissAction.PROMPT_DISCARD
    else -> FormDismissAction.DISMISS
}

/**
 * Full-width protected form modal that replaces draggable ModalBottomSheet for data-entry records.
 * Prevents accidental exits from scroll gestures or stray taps outside, smooths open/close transitions,
 * and asks for confirmation before discarding unsaved changes.
 */
@Composable
fun GuardedFormSheet(
    title: String,
    subtitle: String? = null,
    hasUnsavedChanges: Boolean,
    isSaving: Boolean = false,
    onDismiss: () -> Unit,
    discardTitle: String = "¿Descartar este registro?",
    discardMessage: String = "Tienes cambios sin guardar. Si sales ahora, perderás los datos ingresados.",
    footerCloseLabel: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val scope = rememberCoroutineScope()
    var visible by remember { mutableStateOf(false) }
    var isClosing by remember { mutableStateOf(false) }
    var showDiscardDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        visible = true
    }

    fun animateAndDismiss() {
        if (isClosing) return
        isClosing = true
        showDiscardDialog = false
        visible = false
        scope.launch {
            delay(GanadoMotion.FORM_EXIT_MS.toLong())
            onDismiss()
        }
    }

    fun requestClose() {
        when (resolveFormDismissAction(hasUnsavedChanges = hasUnsavedChanges, isSaving = isSaving)) {
            FormDismissAction.IGNORE -> Unit
            FormDismissAction.PROMPT_DISCARD -> showDiscardDialog = true
            FormDismissAction.DISMISS -> animateAndDismiss()
        }
    }

    Dialog(
        onDismissRequest = { requestClose() },
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.BottomCenter
        ) {
            // Smooth dimmed scrim that intentionally swallows stray touches outside the form
            AnimatedVisibility(
                visible = visible,
                enter = fadeIn(tween(GanadoMotion.FORM_ENTER_MS, easing = FastOutSlowInEasing)),
                exit = fadeOut(tween(GanadoMotion.FORM_EXIT_MS, easing = FastOutSlowInEasing))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.62f))
                        .clickable(
                            indication = null,
                            interactionSource = remember { MutableInteractionSource() },
                            onClick = { /* Intentionally ignore outside taps so users do not lose drafts */ }
                        )
                )
            }

            AnimatedVisibility(
                visible = visible,
                enter = slideInVertically(
                    animationSpec = tween(GanadoMotion.FORM_ENTER_MS, easing = FastOutSlowInEasing),
                    initialOffsetY = { it / 2 }
                ) + fadeIn(tween(GanadoMotion.FORM_ENTER_MS - 40, easing = FastOutSlowInEasing)),
                exit = slideOutVertically(
                    animationSpec = tween(GanadoMotion.FORM_EXIT_MS, easing = FastOutSlowInEasing),
                    targetOffsetY = { it / 2 }
                ) + fadeOut(tween(GanadoMotion.FORM_EXIT_MS - 40, easing = FastOutSlowInEasing))
            ) {
                Surface(
                    shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    tonalElevation = 0.dp,
                    modifier = Modifier
                        .statusBarsPadding()
                        .padding(top = 18.dp)
                        .widthIn(max = 640.dp)
                        .fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .imePadding()
                    ) {
                        // Pinned header bar with explicit close action (no accidental swipe-to-dismiss handle)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 20.dp, end = 8.dp, top = 12.dp, bottom = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (!subtitle.isNullOrBlank()) {
                                    Text(
                                        text = subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (hasUnsavedChanges) {
                                    StatusBadge(
                                        label = "Cambios sin guardar",
                                        textColor = StatusWarning,
                                        backgroundColor = StatusWarningBg,
                                        modifier = Modifier.padding(top = 4.dp)
                                    )
                                }
                            }
                            IconButton(
                                onClick = { requestClose() },
                                enabled = !isSaving,
                                modifier = Modifier.testTag("close_form_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Cerrar formulario",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 20.dp)
                                .padding(top = 14.dp, bottom = 28.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            content()

                            if (footerCloseLabel != null) {
                                Spacer(modifier = Modifier.padding(top = 2.dp))
                                TextButton(
                                    onClick = { requestClose() },
                                    modifier = Modifier
                                        .align(Alignment.End)
                                        .testTag("form_footer_close_button")
                                ) {
                                    Text(footerCloseLabel)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            title = { Text(discardTitle) },
            text = { Text(discardMessage) },
            confirmButton = {
                TextButton(
                    onClick = { animateAndDismiss() },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    ),
                    modifier = Modifier.testTag("discard_form_confirm_button")
                ) {
                    Text("Descartar")
                }
            },
            dismissButton = {
                Button(
                    onClick = { showDiscardDialog = false },
                    modifier = Modifier.testTag("discard_form_cancel_button")
                ) {
                    Text("Seguir editando")
                }
            }
        )
    }
}
