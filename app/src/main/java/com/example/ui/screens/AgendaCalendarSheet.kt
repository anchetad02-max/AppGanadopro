package com.example.ui.screens

import android.Manifest
import android.accounts.AccountManager
import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Vaccines
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.calendar.CalendarEventUi
import com.example.calendar.HerdAgendaEvent
import com.example.calendar.HerdAgendaType
import com.example.calendar.openDeviceCalendarAppIntent
import com.example.calendar.openDeviceCalendarInsertIntent
import com.example.ui.components.StatusBadge
import com.example.ui.components.daysUntilIso
import com.example.ui.components.formatDisplayDate
import com.example.ui.theme.MonoCodeStyle
import com.example.ui.theme.StatusCalving
import com.example.ui.theme.StatusCalvingBg
import com.example.ui.theme.StatusHealthy
import com.example.ui.theme.StatusHealthyBg
import com.example.ui.theme.StatusInseminated
import com.example.ui.theme.StatusInseminatedBg
import com.example.ui.theme.StatusPregnancy
import com.example.ui.theme.StatusPregnancyBg
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningBg
import com.example.viewmodel.CalendarUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AgendaCalendarSheet(
    herdEvents: List<HerdAgendaEvent>,
    calendarState: CalendarUiState,
    signedInEmail: String = "",
    isOnline: Boolean,
    onSelectGoogleAccount: (String) -> Unit = {},
    onRefreshDeviceCalendar: () -> Unit,
    onSelectDeviceCalendar: (Long) -> Unit,
    onToggleAutoSyncDevice: (Boolean) -> Unit,
    onSyncAllToDeviceCalendar: () -> Unit,
    onSyncSingleToDeviceCalendar: (HerdAgendaEvent) -> Unit,
    onSyncAllToGoogleCloud: () -> Unit,
    onShowLocalMessage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var permissionDeniedNotice by remember { mutableStateOf(false) }
    var showCalendarSettings by remember { mutableStateOf(false) }
    val activeAccountLabel = calendarState.preferredGoogleEmail.ifBlank { signedInEmail }
    val isRefreshing = calendarState.isLoadingEvents || calendarState.isSyncing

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

    val calendarPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val granted = result[Manifest.permission.READ_CALENDAR] == true &&
            result[Manifest.permission.WRITE_CALENDAR] == true
        permissionDeniedNotice = !granted
        if (granted) {
            onRefreshDeviceCalendar()
        }
    }

    LaunchedEffect(Unit) {
        onRefreshDeviceCalendar()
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
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .modalSheetSafeBottomPadding(hostBottomInset)
                .padding(horizontal = 20.dp),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Compact Header with Single Update Button
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Agenda integrada y Calendario",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = "${herdEvents.size} fecha(s) del hato • ${calendarState.upcomingEvents.size} del calendario",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    FilledTonalButton(
                        onClick = {
                            if (!calendarState.hasCalendarPermission) {
                                calendarPermissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.READ_CALENDAR,
                                        Manifest.permission.WRITE_CALENDAR
                                    )
                                )
                            } else if (calendarState.selectedCalendarId > 0L) {
                                onSyncAllToDeviceCalendar()
                            } else {
                                onRefreshDeviceCalendar()
                            }
                        },
                        enabled = !isRefreshing,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier
                            .heightIn(min = 44.dp)
                            .testTag("refresh_device_calendar_button")
                    ) {
                        if (isRefreshing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Actualizando", maxLines = 1, softWrap = false)
                        } else {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Actualizar", maxLines = 1, softWrap = false)
                        }
                    }
                }
            }

            // Transient Status / Error Feedback (only shown when relevant)
            if (permissionDeniedNotice || calendarState.statusMessage != null || calendarState.errorMessage != null) {
                item {
                    val isError = permissionDeniedNotice || calendarState.errorMessage != null
                    val messageText = when {
                        permissionDeniedNotice -> "Permiso de calendario denegado. Puedes usar el botón en cada fecha o activar el permiso en Ajustes."
                        calendarState.errorMessage != null -> calendarState.errorMessage
                        else -> calendarState.statusMessage.orEmpty()
                    }
                    Surface(
                        color = if (isError) StatusWarningBg else StatusHealthyBg,
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(
                            1.dp,
                            (if (isError) StatusWarning else StatusHealthy).copy(alpha = 0.35f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = messageText,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isError) StatusWarning else StatusHealthy,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }
                }
            }

            // Section 1: Herd Agenda Dates (Primary Content Immediately Visible)
            item {
                Text(
                    text = "Fechas de agenda ganadera",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            if (herdEvents.isEmpty()) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "No tienes partos probables, próximos celos ni refuerzos pendientes registrados.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            } else {
                items(herdEvents, key = { it.syncKey }) { event ->
                    val isSynced = event.syncKey in calendarState.syncedKeys
                    HerdAgendaItemCard(
                        event = event,
                        isSynced = isSynced,
                        canDirectSync = calendarState.hasCalendarPermission && calendarState.selectedCalendarId > 0L,
                        onDirectSync = { onSyncSingleToDeviceCalendar(event) },
                        onOpenDeviceCalendar = {
                            val ok = openDeviceCalendarInsertIntent(context, event)
                            if (!ok) {
                                onShowLocalMessage("No se encontró app de Calendario en este teléfono.")
                            }
                        }
                    )
                }
            }

            // Section 2: Phone & Google Calendar Upcoming Events
            if (calendarState.upcomingEvents.isNotEmpty() || calendarState.isIntegrated) {
                item {
                    Spacer(modifier = Modifier.height(4.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Eventos próximos de tu calendario del teléfono",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (calendarState.upcomingEvents.isEmpty()) {
                    item {
                        Text(
                            text = "No hay eventos próximos en el calendario seleccionado.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    items(calendarState.upcomingEvents, key = { it.id.ifBlank { it.title + it.dateIso } }) { gEvent ->
                        GoogleCalendarEventCard(event = gEvent)
                    }
                }
            }

            // Section 3: Hidden-by-default Phone & Account Calendar Configuration (Collapsed at Bottom)
            item {
                Spacer(modifier = Modifier.height(4.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    onClick = { showCalendarSettings = !showCalendarSettings },
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("toggle_calendar_settings_button")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PhoneAndroid,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Configuración de cuenta y calendario",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = activeAccountLabel.ifBlank {
                                    calendarState.selectedCalendar?.label ?: "Cuenta y calendario del dispositivo"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = if (showCalendarSettings) {
                                Icons.Default.KeyboardArrowUp
                            } else {
                                Icons.Default.KeyboardArrowDown
                            },
                            contentDescription = if (showCalendarSettings) "Ocultar configuración" else "Mostrar configuración",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                AnimatedVisibility(visible = showCalendarSettings) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = MaterialTheme.shapes.large,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AccountCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Cuenta Google preferida",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = activeAccountLabel.ifBlank { "Cualquier cuenta registrada en este teléfono" },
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
                                            onShowLocalMessage("No hay cuentas Google disponibles en Ajustes de este teléfono.")
                                        }
                                    },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .heightIn(min = 44.dp)
                                        .testTag("calendar_choose_account_button")
                                ) {
                                    Text(
                                        text = if (activeAccountLabel.isBlank()) "Elegir" else "Cambiar",
                                        maxLines = 1
                                    )
                                }
                            }

                            if (!calendarState.hasCalendarPermission) {
                                Text(
                                    text = "Conecta el calendario del dispositivo para sincronizar automáticamente partos, celos y vacunas.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(
                                    onClick = {
                                        calendarPermissionLauncher.launch(
                                            arrayOf(
                                                Manifest.permission.READ_CALENDAR,
                                                Manifest.permission.WRITE_CALENDAR
                                            )
                                        )
                                    },
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("grant_device_calendar_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CalendarMonth,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Conectar agenda del teléfono")
                                }
                            } else {
                                if (calendarState.deviceCalendars.isNotEmpty()) {
                                    Text(
                                        text = "Calendario vinculado:",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        calendarState.deviceCalendars.forEach { cal ->
                                            val selected = cal.id == calendarState.selectedCalendarId
                                            FilterChip(
                                                selected = selected,
                                                onClick = { onSelectDeviceCalendar(cal.id) },
                                                label = {
                                                    Text(
                                                        text = cal.label,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                },
                                                leadingIcon = if (selected) {
                                                    {
                                                        Icon(
                                                            imageVector = Icons.Default.Check,
                                                            contentDescription = null,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    }
                                                } else null
                                            )
                                        }
                                    }
                                } else {
                                    Text(
                                        text = "No se detectaron calendarios editables en este teléfono.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    OutlinedButton(
                                        onClick = {
                                            if (!openDeviceCalendarAppIntent(context)) {
                                                onShowLocalMessage("No se encontró app de Calendario instalada en este teléfono.")
                                            }
                                        },
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                        modifier = Modifier.heightIn(min = 44.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Abrir app Calendario")
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Sincronización automática",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "Recordatorio automático 1 día antes.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Switch(
                                        checked = calendarState.autoSyncDeviceCalendar,
                                        onCheckedChange = onToggleAutoSyncDevice,
                                        modifier = Modifier.testTag("device_calendar_auto_sync_switch")
                                    )
                                }
                            }

                            if (isOnline &&
                                !calendarState.isCloudOAuthUnregistered &&
                                calendarState.selectedCalendar?.isGoogleAccount != true
                            ) {
                                TextButton(
                                    onClick = onSyncAllToGoogleCloud,
                                    enabled = !calendarState.isSyncing,
                                    modifier = Modifier.align(Alignment.End)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CloudSync,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Respaldar también en API Google Calendar")
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun HerdAgendaItemCard(
    event: HerdAgendaEvent,
    isSynced: Boolean,
    canDirectSync: Boolean,
    onDirectSync: () -> Unit,
    onOpenDeviceCalendar: () -> Unit
) {
    val (tint, bg) = when (event.type) {
        HerdAgendaType.PARTO_ACTIVO -> StatusCalving to StatusCalvingBg
        HerdAgendaType.PARTO_PROBABLE -> StatusPregnancy to StatusPregnancyBg
        HerdAgendaType.CHEQUEO_PRENEZ -> StatusWarning to StatusWarningBg
        HerdAgendaType.VACUNA_REFUERZO -> StatusHealthy to StatusHealthyBg
    }
    val days = daysUntilIso(event.isoDate)
    val daysLabel = when {
        days == null -> ""
        days < 0 -> "Hace ${-days} d"
        days == 0L -> "Hoy"
        else -> "En $days d"
    }

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = bg,
                border = BorderStroke(1.dp, tint.copy(alpha = 0.35f)),
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    when (event.type) {
                        HerdAgendaType.PARTO_ACTIVO -> Icon(
                            painter = painterResource(R.drawable.ic_cow_calving),
                            contentDescription = null,
                            tint = tint,
                            modifier = Modifier.size(22.dp)
                        )
                        HerdAgendaType.PARTO_PROBABLE -> Icon(
                            painter = painterResource(R.drawable.ic_cow_pregnant),
                            contentDescription = null,
                            tint = tint,
                            modifier = Modifier.size(22.dp)
                        )
                        HerdAgendaType.CHEQUEO_PRENEZ -> Icon(
                            imageVector = Icons.Default.Science,
                            contentDescription = null,
                            tint = tint,
                            modifier = Modifier.size(20.dp)
                        )
                        HerdAgendaType.VACUNA_REFUERZO -> Icon(
                            imageVector = Icons.Default.Vaccines,
                            contentDescription = null,
                            tint = tint,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = event.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = formatDisplayDate(event.isoDate),
                        style = MonoCodeStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (daysLabel.isNotBlank()) {
                        Surface(
                            shape = MaterialTheme.shapes.extraSmall,
                            color = bg
                        ) {
                            Text(
                                text = daysLabel,
                                style = MonoCodeStyle,
                                color = tint,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                if (isSynced) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = StatusHealthy,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "En tu agenda del teléfono",
                            style = MaterialTheme.typography.labelMedium,
                            color = StatusHealthy
                        )
                    }
                }
            }
            if (canDirectSync) {
                IconButton(onClick = onDirectSync) {
                    Icon(
                        imageVector = Icons.Default.EventAvailable,
                        contentDescription = "Guardar en agenda del teléfono",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
            IconButton(onClick = onOpenDeviceCalendar) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                    contentDescription = stringResource(R.string.calendar_open_device),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun GoogleCalendarEventCard(event: CalendarEventUi) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = event.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${formatDisplayDate(event.dateIso)} • ${event.dateTimeLabel}",
                    style = MonoCodeStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            StatusBadge(
                label = if (event.isFromGanadoPro) "GanadoPro" else event.sourceLabel.take(18),
                textColor = if (event.isFromGanadoPro) StatusHealthy else StatusInseminated,
                backgroundColor = if (event.isFromGanadoPro) StatusHealthyBg else StatusInseminatedBg
            )
        }
    }
}
