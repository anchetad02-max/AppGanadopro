package com.example.ui.screens

import android.Manifest
import android.accounts.AccountManager
import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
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
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Vaccines
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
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
    val activeAccountLabel = calendarState.preferredGoogleEmail.ifBlank { signedInEmail }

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

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Agenda integrada y Calendario",
                            style = MaterialTheme.typography.headlineSmall
                        )
                        Text(
                            text = "${herdEvents.size} fecha(s) del hato • ${calendarState.upcomingEvents.size} evento(s) del calendario",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (calendarState.isIntegrated) {
                        StatusBadge(
                            label = "Integrado",
                            textColor = StatusHealthy,
                            backgroundColor = StatusHealthyBg
                        )
                    }
                }
            }

            // Device Calendar Integration Card (Works on ANY phone and ANY registered account)
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                    ),
                    shape = MaterialTheme.shapes.large
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.PhoneAndroid,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Agenda del teléfono y cuenta registrada",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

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
                                text = "Conecta el calendario de este dispositivo para ver tus citas del teléfono dentro de GanadoPro y guardar automáticamente partos, celos y vacunas en la cuenta Google o agenda del teléfono.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (permissionDeniedNotice) {
                                Surface(
                                    color = StatusWarningBg,
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Permiso de calendario denegado. Puedes otorgarlo arriba o usar el botón en cada fecha para agregarla manualmente.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = StatusWarning,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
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
                                    text = "Calendario vinculado (cuenta del dispositivo):",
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
                                calendarState.selectedCalendar?.let { selectedCal ->
                                    if (selectedCal.isGoogleAccount) {
                                        Text(
                                            text = "Sincronización activa con Google Calendar (${selectedCal.accountName.ifBlank { selectedCal.displayName }}).",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = StatusHealthy
                                        )
                                    }
                                }
                            } else {
                                Text(
                                    text = "No se detectaron calendarios editables en este teléfono. Abre la app Calendario una vez o verifica tu cuenta Google.",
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
                                        text = "Sincronización automática con el teléfono",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "Envía nuevas fechas con recordatorio 1 día antes.",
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

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(
                                    onClick = onSyncAllToDeviceCalendar,
                                    enabled = !calendarState.isSyncing && calendarState.selectedCalendarId > 0L,
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("sync_device_calendar_button")
                                ) {
                                    if (calendarState.isSyncing) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp,
                                            color = MaterialTheme.colorScheme.onPrimary
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Sincronizando...", maxLines = 1)
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.Sync,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Sincronizar con teléfono",
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                OutlinedButton(
                                    onClick = onRefreshDeviceCalendar,
                                    enabled = !calendarState.isLoadingEvents && !calendarState.isSyncing,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                        .testTag("refresh_device_calendar_button")
                                ) {
                                    if (calendarState.isLoadingEvents) {
                                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.Refresh,
                                            contentDescription = "Actualizar agenda del teléfono",
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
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

                        calendarState.statusMessage?.let { msg ->
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.labelLarge,
                                color = StatusHealthy
                            )
                        }
                        calendarState.errorMessage?.let { err ->
                            Text(
                                text = err,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }

            // Section 1: Herd Agenda Dates
            item {
                Text(
                    text = "Fechas de agenda ganadera",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            if (herdEvents.isEmpty()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                        ),
                        shape = MaterialTheme.shapes.medium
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

            // Section 2: Phone & Google Calendar Upcoming Events integrated into the app agenda
            if (calendarState.upcomingEvents.isNotEmpty() || calendarState.isIntegrated) {
                item {
                    Spacer(modifier = Modifier.height(4.dp))
                    HorizontalDivider()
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
        days < 0 -> " • Hace ${-days} d"
        days == 0L -> " • Hoy"
        else -> " • En $days d"
    }

    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        ),
        shape = MaterialTheme.shapes.medium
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
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = event.title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "${formatDisplayDate(event.isoDate)}$daysLabel",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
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
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        shape = MaterialTheme.shapes.medium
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
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "${formatDisplayDate(event.dateIso)} • ${event.dateTimeLabel}",
                    style = MaterialTheme.typography.bodyMedium,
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
