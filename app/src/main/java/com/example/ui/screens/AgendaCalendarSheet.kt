package com.example.ui.screens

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Vaccines
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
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
    isOnline: Boolean,
    onSyncAllToGoogleCalendar: () -> Unit,
    onRefreshGoogleCalendar: () -> Unit,
    onSyncSingleToGoogleCalendar: (HerdAgendaEvent) -> Unit,
    onShowLocalMessage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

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
                            text = stringResource(R.string.calendar_title),
                            style = MaterialTheme.typography.headlineSmall
                        )
                        Text(
                            text = "${herdEvents.size} fecha(s) programada(s) del hato",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (calendarState.isAuthorized) {
                        StatusBadge(
                            label = "Conectado",
                            textColor = StatusHealthy,
                            backgroundColor = StatusHealthyBg
                        )
                    }
                }
            }

            // Google Calendar Sync Card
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
                                imageVector = Icons.Default.CalendarMonth,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Sincronización con Google Calendar",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Text(
                            text = "Envía partos probables, próximos celos y refuerzos de vacunación a tu calendario con recordatorio un día antes.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        if (!isOnline) {
                            Surface(
                                color = StatusWarningBg,
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CloudOff,
                                        contentDescription = null,
                                        tint = StatusWarning,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Sin internet: usa el botón de calendario en cada fecha para guardarla en la app de Calendario del teléfono.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = StatusWarning
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = onSyncAllToGoogleCalendar,
                                enabled = isOnline && !calendarState.isSyncing,
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("sync_google_calendar_button")
                            ) {
                                if (calendarState.isSyncing) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Sincronizando...",
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.Sync,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Sincronizar ahora",
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            OutlinedButton(
                                onClick = onRefreshGoogleCalendar,
                                enabled = isOnline && !calendarState.isLoadingEvents && !calendarState.isSyncing,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                    .testTag("refresh_google_calendar_button")
                            ) {
                                if (calendarState.isLoadingEvents) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.Refresh,
                                        contentDescription = "Cargar eventos de Google Calendar",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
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
                        isOnline = isOnline,
                        onSyncGoogle = { onSyncSingleToGoogleCalendar(event) },
                        onOpenDeviceCalendar = {
                            val ok = openDeviceCalendarInsertIntent(context, event)
                            if (!ok) {
                                onShowLocalMessage("No se encontró app de Calendario en este teléfono.")
                            }
                        }
                    )
                }
            }

            // Section 2: Google Calendar Upcoming Events
            if (calendarState.upcomingEvents.isNotEmpty() || calendarState.isAuthorized) {
                item {
                    Spacer(modifier = Modifier.height(4.dp))
                    HorizontalDivider()
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Próximos eventos en tu Google Calendar",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (calendarState.upcomingEvents.isEmpty()) {
                    item {
                        Text(
                            text = "No hay eventos próximos en tu calendario principal.",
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
    isOnline: Boolean,
    onSyncGoogle: () -> Unit,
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
                            text = "En Google Calendar",
                            style = MaterialTheme.typography.labelMedium,
                            color = StatusHealthy
                        )
                    }
                }
            }
            if (isOnline) {
                IconButton(onClick = onSyncGoogle) {
                    Icon(
                        imageVector = Icons.Default.EventAvailable,
                        contentDescription = "Enviar a Google Calendar",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
            IconButton(onClick = onOpenDeviceCalendar) {
                Icon(
                    imageVector = Icons.Default.OpenInNew,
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
                label = if (event.isFromGanadoPro) "GanadoPro" else "Calendar",
                textColor = if (event.isFromGanadoPro) StatusHealthy else StatusInseminated,
                backgroundColor = if (event.isFromGanadoPro) StatusHealthyBg else StatusInseminatedBg
            )
        }
    }
}
