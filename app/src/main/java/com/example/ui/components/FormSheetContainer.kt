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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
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
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.systemBars.union(WindowInsets.displayCutout))
                .imePadding()
        ) {
            val isWide = maxWidth >= 600.dp
            val isCompactHeight = maxHeight < 520.dp
            val sheetMaxHeight = (maxHeight * if (isWide) 0.90f else 0.94f).coerceAtLeast(240.dp)
            val horizontalOuterPadding = if (isWide) 24.dp else 0.dp
            val sheetShape = if (isWide) {
                RoundedCornerShape(24.dp)
            } else {
                RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
            }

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
                ) + fadeOut(tween(GanadoMotion.FORM_EXIT_MS - 40, easing = FastOutSlowInEasing)),
                modifier = Modifier
                    .align(if (isWide) Alignment.Center else Alignment.BottomCenter)
                    .padding(horizontal = horizontalOuterPadding, vertical = if (isWide) 12.dp else 0.dp)
            ) {
                Surface(
                    shape = sheetShape,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    tonalElevation = 0.dp,
                    modifier = Modifier
                        .widthIn(max = 640.dp)
                        .heightIn(max = sheetMaxHeight)
                        .fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        // Pinned header bar with explicit close action (no accidental swipe-to-dismiss handle)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    start = if (isCompactHeight) 16.dp else 20.dp,
                                    end = 8.dp,
                                    top = if (isCompactHeight) 8.dp else 12.dp,
                                    bottom = if (isCompactHeight) 6.dp else 10.dp
                                ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = title,
                                    style = if (isCompactHeight) {
                                        MaterialTheme.typography.titleMedium
                                    } else {
                                        MaterialTheme.typography.titleLarge
                                    },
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
                                .weight(1f, fill = false)
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = if (isCompactHeight) 16.dp else 20.dp)
                                .padding(
                                    top = if (isCompactHeight) 10.dp else 14.dp,
                                    bottom = if (isCompactHeight) 18.dp else 28.dp
                                ),
                            verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 10.dp else 12.dp)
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
            text = {
                Text(
                    text = discardMessage,
                    modifier = Modifier.verticalScroll(rememberScrollState())
                )
            },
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
