package com.example.viewmodel

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.calendar.CalendarAuthOutcome
import com.example.calendar.CalendarEventUi
import com.example.calendar.DeviceCalendarAccount
import com.example.calendar.DeviceCalendarRepository
import com.example.calendar.GoogleCalendarRepository
import com.example.calendar.HerdAgendaEvent
import com.example.calendar.openDeviceCalendarInsertIntent
import com.example.calendar.resolvePreferredDeviceCalendar
import com.example.data.FarmProfilePrefs
import com.google.android.gms.auth.api.identity.Identity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CalendarUiState(
    val hasCalendarPermission: Boolean = false,
    val deviceCalendars: List<DeviceCalendarAccount> = emptyList(),
    val selectedCalendarId: Long = -1L,
    val preferredGoogleEmail: String = "",
    val autoSyncDeviceCalendar: Boolean = true,
    val isAuthorized: Boolean = false,
    val isCloudOAuthUnregistered: Boolean = false,
    val isSyncing: Boolean = false,
    val isLoadingEvents: Boolean = false,
    val upcomingEvents: List<CalendarEventUi> = emptyList(),
    val syncedKeys: Set<String> = emptySet(),
    val statusMessage: String? = null,
    val errorMessage: String? = null,
    val pendingResolution: PendingIntent? = null
) {
    val selectedCalendar: DeviceCalendarAccount?
        get() = deviceCalendars.firstOrNull { it.id == selectedCalendarId }

    val isIntegrated: Boolean
        get() = (hasCalendarPermission && selectedCalendarId > 0L) || isAuthorized
}

private sealed interface PendingCalendarOp {
    data class SyncAll(val events: List<HerdAgendaEvent>) : PendingCalendarOp
    data class SyncSingle(val event: HerdAgendaEvent) : PendingCalendarOp
    data object LoadUpcoming : PendingCalendarOp
}

class CalendarViewModel(
    private val repository: GoogleCalendarRepository = GoogleCalendarRepository(),
    private val deviceRepository: DeviceCalendarRepository = DeviceCalendarRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(CalendarUiState())
    val uiState: StateFlow<CalendarUiState> = _uiState.asStateFlow()

    private var cachedToken: String? = null
    private var pendingOp: PendingCalendarOp? = null
    private var lastAutoSyncedSignature: String? = null

    fun clearPendingResolution() {
        _uiState.update { it.copy(pendingResolution = null) }
    }

    fun clearMessages() {
        _uiState.update { it.copy(statusMessage = null, errorMessage = null) }
    }

    fun selectPreferredGoogleEmail(
        context: Context,
        email: String,
        herdEvents: List<HerdAgendaEvent>
    ) {
        FarmProfilePrefs.savePreferredGoogleEmail(context, email)
        cachedToken = null
        lastAutoSyncedSignature = null
        _uiState.update {
            it.copy(
                preferredGoogleEmail = email.trim(),
                isAuthorized = false,
                errorMessage = null,
                statusMessage = if (email.isNotBlank()) {
                    "Cuenta seleccionada para agenda: ${email.trim()}"
                } else null
            )
        }
        refreshDeviceCalendarState(context, herdEvents)
    }

    fun refreshDeviceCalendarState(
        context: Context,
        herdEvents: List<HerdAgendaEvent> = emptyList()
    ) {
        val granted = deviceRepository.hasCalendarPermissions(context)
        val profile = FarmProfilePrefs.read(context)
        _uiState.update {
            it.copy(
                hasCalendarPermission = granted,
                preferredGoogleEmail = profile.preferredGoogleEmail,
                autoSyncDeviceCalendar = profile.autoSyncDeviceCalendar
            )
        }
        if (!granted) return

        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingEvents = true) }
            val calendars = deviceRepository.loadWritableCalendars(context).getOrElse { err ->
                _uiState.update {
                    it.copy(
                        isLoadingEvents = false,
                        errorMessage = err.localizedMessage ?: "No se pudieron leer los calendarios del teléfono."
                    )
                }
                return@launch
            }
            val chosen = resolvePreferredDeviceCalendar(
                calendars = calendars,
                preferredEmail = profile.preferredGoogleEmail,
                savedCalendarId = profile.selectedDeviceCalendarId
            )
            val chosenId = chosen?.id ?: -1L
            if (chosenId > 0L && chosenId != profile.selectedDeviceCalendarId) {
                FarmProfilePrefs.saveSelectedDeviceCalendarId(context, chosenId)
            }

            val upcoming = if (chosenId > 0L) {
                deviceRepository.loadUpcomingEvents(context, chosenId).getOrDefault(emptyList())
            } else {
                deviceRepository.loadUpcomingEvents(context, null).getOrDefault(emptyList())
            }
            val keysFromEvents = upcoming.mapNotNull { it.ganadoProKey }.toSet()

            _uiState.update { current ->
                current.copy(
                    hasCalendarPermission = true,
                    deviceCalendars = calendars,
                    selectedCalendarId = chosenId,
                    isLoadingEvents = false,
                    upcomingEvents = upcoming,
                    syncedKeys = current.syncedKeys + keysFromEvents
                )
            }

            if (profile.autoSyncDeviceCalendar && chosenId > 0L && herdEvents.isNotEmpty()) {
                autoSyncDeviceIfNeeded(context, chosenId, herdEvents)
            }
        }
    }

    fun selectDeviceCalendar(
        context: Context,
        calendarId: Long,
        herdEvents: List<HerdAgendaEvent>
    ) {
        FarmProfilePrefs.saveSelectedDeviceCalendarId(context, calendarId)
        lastAutoSyncedSignature = null
        _uiState.update { it.copy(selectedCalendarId = calendarId, errorMessage = null) }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingEvents = true) }
            val upcoming = deviceRepository.loadUpcomingEvents(context, calendarId).getOrDefault(emptyList())
            val keys = upcoming.mapNotNull { it.ganadoProKey }.toSet()
            _uiState.update { current ->
                current.copy(
                    isLoadingEvents = false,
                    upcomingEvents = upcoming,
                    syncedKeys = keys
                )
            }
            if (_uiState.value.autoSyncDeviceCalendar && herdEvents.isNotEmpty()) {
                autoSyncDeviceIfNeeded(context, calendarId, herdEvents)
            }
        }
    }

    fun setAutoSyncDeviceCalendar(
        context: Context,
        enabled: Boolean,
        herdEvents: List<HerdAgendaEvent>
    ) {
        FarmProfilePrefs.saveAutoSyncDeviceCalendar(context, enabled)
        _uiState.update { it.copy(autoSyncDeviceCalendar = enabled) }
        val calId = _uiState.value.selectedCalendarId
        if (enabled && _uiState.value.hasCalendarPermission && calId > 0L && herdEvents.isNotEmpty()) {
            viewModelScope.launch {
                autoSyncDeviceIfNeeded(context, calId, herdEvents)
            }
        }
    }

    fun onHerdDataUpdated(context: Context, herdEvents: List<HerdAgendaEvent>) {
        if (!deviceRepository.hasCalendarPermissions(context)) return
        val profile = FarmProfilePrefs.read(context)
        if (!profile.autoSyncDeviceCalendar) return
        viewModelScope.launch {
            var calId = _uiState.value.selectedCalendarId
            if (calId <= 0L) {
                val calendars = deviceRepository.loadWritableCalendars(context).getOrDefault(emptyList())
                val chosen = resolvePreferredDeviceCalendar(
                    calendars = calendars,
                    preferredEmail = profile.preferredGoogleEmail,
                    savedCalendarId = profile.selectedDeviceCalendarId
                )
                calId = chosen?.id ?: -1L
                if (calId > 0L) {
                    FarmProfilePrefs.saveSelectedDeviceCalendarId(context, calId)
                }
                _uiState.update {
                    it.copy(
                        hasCalendarPermission = true,
                        deviceCalendars = calendars,
                        selectedCalendarId = calId
                    )
                }
            }
            if (calId > 0L) {
                autoSyncDeviceIfNeeded(context, calId, herdEvents)
            }
        }
    }

    private suspend fun autoSyncDeviceIfNeeded(
        context: Context,
        calendarId: Long,
        herdEvents: List<HerdAgendaEvent>
    ) {
        val signature = "$calendarId|" + herdEvents.joinToString(";") { "${it.syncKey}:${it.isoDate}:${it.title}" }
        if (signature == lastAutoSyncedSignature) return
        deviceRepository.syncHerdEvents(context, calendarId, herdEvents).onSuccess { summary ->
            lastAutoSyncedSignature = signature
            _uiState.update { current ->
                current.copy(
                    upcomingEvents = summary.upcomingEvents,
                    syncedKeys = current.syncedKeys + summary.syncedKeys
                )
            }
        }
    }

    fun syncAllToDeviceCalendar(
        context: Context,
        herdEvents: List<HerdAgendaEvent>
    ) {
        if (!deviceRepository.hasCalendarPermissions(context)) {
            _uiState.update {
                it.copy(errorMessage = "Concede el permiso de Calendario para sincronizar con la agenda del teléfono.")
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSyncing = true, errorMessage = null, statusMessage = null) }
            val profile = FarmProfilePrefs.read(context)
            var calId = _uiState.value.selectedCalendarId
            var calendars = _uiState.value.deviceCalendars
            if (calId <= 0L || calendars.isEmpty()) {
                calendars = deviceRepository.loadWritableCalendars(context).getOrDefault(emptyList())
                calId = resolvePreferredDeviceCalendar(
                    calendars = calendars,
                    preferredEmail = profile.preferredGoogleEmail,
                    savedCalendarId = profile.selectedDeviceCalendarId
                )?.id ?: -1L
                _uiState.update { it.copy(deviceCalendars = calendars, selectedCalendarId = calId) }
            }
            if (calId <= 0L) {
                _uiState.update {
                    it.copy(
                        isSyncing = false,
                        errorMessage = "No se encontró un calendario editable en este dispositivo. Agrega una cuenta en Ajustes del teléfono."
                    )
                }
                return@launch
            }
            deviceRepository.syncHerdEvents(context, calId, herdEvents)
                .onSuccess { summary ->
                    val signature = "$calId|" + herdEvents.joinToString(";") { "${it.syncKey}:${it.isoDate}:${it.title}" }
                    lastAutoSyncedSignature = signature
                    val calLabel = calendars.firstOrNull { it.id == calId }?.label ?: "Calendario"
                    val msg = if (summary.totalHerdEvents == 0) {
                        "Agenda conectada a $calLabel (${summary.upcomingEvents.size} eventos próximos)."
                    } else {
                        "Sincronizado en $calLabel: ${summary.created} nuevo(s), ${summary.updated} actualizado(s)."
                    }
                    _uiState.update { current ->
                        current.copy(
                            isSyncing = false,
                            upcomingEvents = summary.upcomingEvents,
                            syncedKeys = current.syncedKeys + summary.syncedKeys,
                            statusMessage = msg,
                            errorMessage = null
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isSyncing = false,
                            errorMessage = err.localizedMessage ?: "No se pudo sincronizar con la agenda del teléfono."
                        )
                    }
                }
        }
    }

    fun syncSingleToDeviceCalendar(
        context: Context,
        event: HerdAgendaEvent
    ) {
        val calId = _uiState.value.selectedCalendarId
        if (!deviceRepository.hasCalendarPermissions(context) || calId <= 0L) {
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
            deviceRepository.syncSingleEvent(context, calId, event)
                .onSuccess { summary ->
                    _uiState.update { current ->
                        current.copy(
                            isSyncing = false,
                            upcomingEvents = summary.upcomingEvents,
                            syncedKeys = current.syncedKeys + event.syncKey,
                            statusMessage = "Guardado en la agenda del teléfono: ${event.title}",
                            errorMessage = null
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isSyncing = false,
                            errorMessage = err.localizedMessage ?: "No se pudo guardar en el calendario."
                        )
                    }
                }
        }
    }

    fun syncAllHerdEvents(
        context: Context,
        herdEvents: List<HerdAgendaEvent>,
        isOnline: Boolean
    ) {
        if (deviceRepository.hasCalendarPermissions(context) && _uiState.value.selectedCalendarId > 0L) {
            syncAllToDeviceCalendar(context, herdEvents)
            return
        }
        if (!isOnline) {
            _uiState.update {
                it.copy(
                    errorMessage = "Sin internet: autoriza el calendario del teléfono para sincronizar sin conexión.",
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
        if (deviceRepository.hasCalendarPermissions(context) && _uiState.value.selectedCalendarId > 0L) {
            syncSingleToDeviceCalendar(context, event)
            return
        }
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
        if (deviceRepository.hasCalendarPermissions(context)) {
            refreshDeviceCalendarState(context)
            return
        }
        if (!isOnline) {
            _uiState.update {
                it.copy(errorMessage = "Sin conexión. Concede permiso de calendario para leer eventos locales.")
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
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                val unregistered = com.example.calendar.isCalendarPlayServicesUnregisteredError(e)
                val friendly = if (unregistered) {
                    com.example.calendar.CALENDAR_UNREGISTERED_APK_MESSAGE
                } else {
                    e.localizedMessage ?: "Error al autorizar Google Calendar."
                }
                _uiState.update {
                    it.copy(
                        isSyncing = false,
                        isLoadingEvents = false,
                        isCloudOAuthUnregistered = unregistered,
                        errorMessage = friendly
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
        val preferredEmail = FarmProfilePrefs.read(context).preferredGoogleEmail
        return when (val outcome = repository.requestCalendarToken(context, preferredEmail)) {
            is CalendarAuthOutcome.Authorized -> {
                cachedToken = outcome.accessToken
                _uiState.update {
                    it.copy(
                        isAuthorized = true,
                        isCloudOAuthUnregistered = false
                    )
                }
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
                        isCloudOAuthUnregistered = outcome.isApiConsoleUnregistered,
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
