package com.example.viewmodel

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.calendar.CalendarAuthOutcome
import com.example.calendar.CalendarEventUi
import com.example.calendar.GoogleCalendarRepository
import com.example.calendar.HerdAgendaEvent
import com.example.calendar.openDeviceCalendarInsertIntent
import com.google.android.gms.auth.api.identity.Identity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CalendarUiState(
    val isAuthorized: Boolean = false,
    val isSyncing: Boolean = false,
    val isLoadingEvents: Boolean = false,
    val upcomingEvents: List<CalendarEventUi> = emptyList(),
    val syncedKeys: Set<String> = emptySet(),
    val statusMessage: String? = null,
    val errorMessage: String? = null,
    val pendingResolution: PendingIntent? = null
)

private sealed interface PendingCalendarOp {
    data class SyncAll(val events: List<HerdAgendaEvent>) : PendingCalendarOp
    data class SyncSingle(val event: HerdAgendaEvent) : PendingCalendarOp
    data object LoadUpcoming : PendingCalendarOp
}

class CalendarViewModel(
    private val repository: GoogleCalendarRepository = GoogleCalendarRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(CalendarUiState())
    val uiState: StateFlow<CalendarUiState> = _uiState.asStateFlow()

    private var cachedToken: String? = null
    private var pendingOp: PendingCalendarOp? = null

    fun clearPendingResolution() {
        _uiState.update { it.copy(pendingResolution = null) }
    }

    fun clearMessages() {
        _uiState.update { it.copy(statusMessage = null, errorMessage = null) }
    }

    fun syncAllHerdEvents(
        context: Context,
        herdEvents: List<HerdAgendaEvent>,
        isOnline: Boolean
    ) {
        if (!isOnline) {
            _uiState.update {
                it.copy(
                    errorMessage = "Necesitas conexión a internet para sincronizar con Google Calendar. Puedes guardar fechas individuales en el calendario del teléfono.",
                    statusMessage = null
                )
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSyncing = true, errorMessage = null, statusMessage = null) }
            val token = obtainTokenOrPrompt(context, PendingCalendarOp.SyncAll(herdEvents))
                ?: return@launch
            executeSyncAll(token, herdEvents)
        }
    }

    fun syncSingleHerdEvent(
        context: Context,
        event: HerdAgendaEvent,
        isOnline: Boolean
    ) {
        if (!isOnline) {
            val opened = openDeviceCalendarInsertIntent(context, event)
            if (!opened) {
                _uiState.update {
                    it.copy(errorMessage = "No se encontró una aplicación de calendario en el dispositivo.")
                }
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSyncing = true, errorMessage = null, statusMessage = null) }
            val token = obtainTokenOrPrompt(context, PendingCalendarOp.SyncSingle(event))
                ?: return@launch
            executeSyncSingle(token, event)
        }
    }

    fun loadUpcomingCalendarEvents(
        context: Context,
        isOnline: Boolean
    ) {
        if (!isOnline) {
            _uiState.update {
                it.copy(errorMessage = "Sin conexión para consultar eventos de Google Calendar.")
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingEvents = true, errorMessage = null) }
            val token = obtainTokenOrPrompt(context, PendingCalendarOp.LoadUpcoming)
                ?: return@launch
            executeLoadUpcoming(token)
        }
    }

    fun handleAuthorizationResult(context: Context, data: Intent?) {
        _uiState.update { it.copy(pendingResolution = null) }
        val op = pendingOp
        pendingOp = null
        if (data == null) {
            _uiState.update {
                it.copy(
                    isSyncing = false,
                    isLoadingEvents = false,
                    errorMessage = "Autorización de Google Calendar cancelada."
                )
            }
            return
        }
        viewModelScope.launch {
            try {
                val authResult = Identity.getAuthorizationClient(context)
                    .getAuthorizationResultFromIntent(data)
                val token = authResult.accessToken
                if (token.isNullOrBlank()) {
                    _uiState.update {
                        it.copy(
                            isSyncing = false,
                            isLoadingEvents = false,
                            errorMessage = "No se obtuvo autorización para Google Calendar."
                        )
                    }
                    return@launch
                }
                cachedToken = token
                _uiState.update { it.copy(isAuthorized = true) }
                when (op) {
                    is PendingCalendarOp.SyncAll -> executeSyncAll(token, op.events)
                    is PendingCalendarOp.SyncSingle -> executeSyncSingle(token, op.event)
                    is PendingCalendarOp.LoadUpcoming -> executeLoadUpcoming(token)
                    null -> _uiState.update { it.copy(isSyncing = false, isLoadingEvents = false) }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isSyncing = false,
                        isLoadingEvents = false,
                        errorMessage = e.localizedMessage ?: "Error al autorizar Google Calendar."
                    )
                }
            }
        }
    }

    private suspend fun obtainTokenOrPrompt(
        context: Context,
        op: PendingCalendarOp
    ): String? {
        cachedToken?.let { return it }
        return when (val outcome = repository.requestCalendarToken(context)) {
            is CalendarAuthOutcome.Authorized -> {
                cachedToken = outcome.accessToken
                _uiState.update { it.copy(isAuthorized = true) }
                outcome.accessToken
            }
            is CalendarAuthOutcome.NeedsResolution -> {
                pendingOp = op
                _uiState.update {
                    it.copy(
                        isSyncing = false,
                        isLoadingEvents = false,
                        pendingResolution = outcome.pendingIntent
                    )
                }
                null
            }
            is CalendarAuthOutcome.Failed -> {
                _uiState.update {
                    it.copy(
                        isSyncing = false,
                        isLoadingEvents = false,
                        errorMessage = outcome.message
                    )
                }
                null
            }
        }
    }

    private suspend fun executeSyncAll(token: String, herdEvents: List<HerdAgendaEvent>) {
        val result = repository.syncAgendaAndLoadEvents(token, herdEvents)
        result.onSuccess { summary ->
            val syncedFromUpcoming = summary.upcomingEvents.mapNotNull { it.ganadoProKey }.toSet()
            val allSynced = _uiState.value.syncedKeys + syncedFromUpcoming + herdEvents.map { it.syncKey }
            val msg = if (summary.totalHerdEvents == 0) {
                "Google Calendar conectado (${summary.upcomingEvents.size} eventos próximos)."
            } else {
                "Sincronizado con Google Calendar: ${summary.created} nuevo(s), ${summary.updated} actualizado(s)."
            }
            _uiState.update {
                it.copy(
                    isAuthorized = true,
                    isSyncing = false,
                    upcomingEvents = summary.upcomingEvents,
                    syncedKeys = allSynced,
                    statusMessage = msg,
                    errorMessage = null
                )
            }
        }.onFailure { err ->
            cachedToken = null
            _uiState.update {
                it.copy(
                    isSyncing = false,
                    errorMessage = err.localizedMessage ?: "No se pudo sincronizar con Google Calendar."
                )
            }
        }
    }

    private suspend fun executeSyncSingle(token: String, event: HerdAgendaEvent) {
        val result = repository.syncSingleEvent(token, event)
        result.onSuccess { saved ->
            val refreshed = repository.fetchUpcomingEvents(token).getOrNull()
            _uiState.update { current ->
                current.copy(
                    isAuthorized = true,
                    isSyncing = false,
                    upcomingEvents = refreshed ?: (listOf(saved) + current.upcomingEvents.filterNot { it.id == saved.id }),
                    syncedKeys = current.syncedKeys + event.syncKey,
                    statusMessage = "Evento guardado en Google Calendar: ${event.title}",
                    errorMessage = null
                )
            }
        }.onFailure { err ->
            cachedToken = null
            _uiState.update {
                it.copy(
                    isSyncing = false,
                    errorMessage = err.localizedMessage ?: "No se pudo guardar en Google Calendar."
                )
            }
        }
    }

    private suspend fun executeLoadUpcoming(token: String) {
        repository.fetchUpcomingEvents(token).onSuccess { events ->
            val keys = events.mapNotNull { it.ganadoProKey }.toSet()
            _uiState.update {
                it.copy(
                    isAuthorized = true,
                    isLoadingEvents = false,
                    upcomingEvents = events,
                    syncedKeys = it.syncedKeys + keys,
                    errorMessage = null
                )
            }
        }.onFailure { err ->
            cachedToken = null
            _uiState.update {
                it.copy(
                    isLoadingEvents = false,
                    errorMessage = err.localizedMessage ?: "No se pudieron cargar eventos de Google Calendar."
                )
            }
        }
    }
}
