package com.example.calendar

import android.accounts.Account
import android.app.PendingIntent
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.provider.CalendarContract
import com.example.BuildConfig
import com.example.model.CalvingRecord
import com.example.model.CalvingStatus
import com.example.model.InseminationRecord
import com.example.model.InseminationResult
import com.example.model.PregnancyRecord
import com.example.model.PregnancyStatus
import com.example.model.VaccinationRecord
import com.example.model.formatAnimalLabel
import com.example.ui.components.addDaysIso
import com.example.ui.components.todayIsoDate
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

const val GOOGLE_CALENDAR_EVENTS_SCOPE = "https://www.googleapis.com/auth/calendar.events"
private const val SOURCE_KEY = "ganadoProSource"
private const val SOURCE_VALUE = "ganadopro"
private const val EVENT_KEY = "ganadoProKey"

enum class HerdAgendaType(val label: String) {
    PARTO_ACTIVO("Labor de parto"),
    PARTO_PROBABLE("Parto probable"),
    CHEQUEO_PRENEZ("Próximo celo"),
    VACUNA_REFUERZO("Refuerzo de vacuna")
}

data class HerdAgendaEvent(
    val syncKey: String,
    val type: HerdAgendaType,
    val isoDate: String,
    val title: String,
    val description: String,
    val animalLabel: String
)

data class CalendarEventUi(
    val id: String,
    val title: String,
    val dateIso: String,
    val dateTimeLabel: String,
    val isAllDay: Boolean,
    val description: String,
    val isFromGanadoPro: Boolean,
    val ganadoProKey: String?,
    val sourceLabel: String = "Google Calendar"
)

data class CalendarSyncSummary(
    val created: Int,
    val updated: Int,
    val unchanged: Int,
    val totalHerdEvents: Int,
    val upcomingEvents: List<CalendarEventUi>
)

sealed interface CalendarAuthOutcome {
    data class Authorized(val accessToken: String) : CalendarAuthOutcome
    data class NeedsResolution(val pendingIntent: PendingIntent) : CalendarAuthOutcome
    data class Failed(
        val message: String,
        val isApiConsoleUnregistered: Boolean = false
    ) : CalendarAuthOutcome
}

@JsonClass(generateAdapter = true)
data class GoogleCalendarEventsResponse(
    val items: List<GoogleCalendarEventDto>? = null
)

@JsonClass(generateAdapter = true)
data class GoogleCalendarEventDto(
    val id: String? = null,
    val summary: String? = null,
    val description: String? = null,
    val start: GoogleEventDateTimeDto? = null,
    val end: GoogleEventDateTimeDto? = null,
    val extendedProperties: GoogleExtendedPropertiesDto? = null
)

@JsonClass(generateAdapter = true)
data class GoogleCalendarEventRequest(
    val summary: String,
    val description: String,
    val start: GoogleEventDateTimeDto,
    val end: GoogleEventDateTimeDto,
    val extendedProperties: GoogleExtendedPropertiesDto,
    val reminders: GoogleRemindersDto
)

@JsonClass(generateAdapter = true)
data class GoogleEventDateTimeDto(
    val date: String? = null,
    val dateTime: String? = null,
    val timeZone: String? = null
)

@JsonClass(generateAdapter = true)
data class GoogleExtendedPropertiesDto(
    val private: Map<String, String>? = null
)

@JsonClass(generateAdapter = true)
data class GoogleRemindersDto(
    val useDefault: Boolean = false,
    val overrides: List<GoogleReminderOverrideDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class GoogleReminderOverrideDto(
    val method: String = "popup",
    val minutes: Int = 1440
)

interface GoogleCalendarApi {
    @GET("calendar/v3/calendars/primary/events")
    suspend fun listEvents(
        @Header("Authorization") bearer: String,
        @Query("timeMin") timeMin: String? = null,
        @Query("singleEvents") singleEvents: Boolean? = null,
        @Query("orderBy") orderBy: String? = null,
        @Query("maxResults") maxResults: Int = 50,
        @Query("privateExtendedProperty") privateExtendedProperty: String? = null
    ): GoogleCalendarEventsResponse

    @POST("calendar/v3/calendars/primary/events")
    suspend fun createEvent(
        @Header("Authorization") bearer: String,
        @Body body: GoogleCalendarEventRequest
    ): GoogleCalendarEventDto

    @PATCH("calendar/v3/calendars/primary/events/{eventId}")
    suspend fun patchEvent(
        @Header("Authorization") bearer: String,
        @Path("eventId") eventId: String,
        @Body body: GoogleCalendarEventRequest
    ): GoogleCalendarEventDto

    @DELETE("calendar/v3/calendars/primary/events/{eventId}")
    suspend fun deleteEvent(
        @Header("Authorization") bearer: String,
        @Path("eventId") eventId: String
    )
}

fun buildHerdAgendaEvents(
    pregnancies: List<PregnancyRecord>,
    inseminations: List<InseminationRecord>,
    vaccinations: List<VaccinationRecord>,
    calvings: List<CalvingRecord>
): List<HerdAgendaEvent> {
    val isoRegex = Regex("""^\d{4}-\d{2}-\d{2}$""")
    val events = mutableListOf<HerdAgendaEvent>()

    calvings
        .filter { it.estadoParto == CalvingStatus.EN_PROCESO.name && isoRegex.matches(it.fechaParto.trim()) }
        .forEach { calv ->
            val cowLabel = formatAnimalLabel(calv.vacaArete, calv.vacaNombre)
            events.add(
                HerdAgendaEvent(
                    syncKey = "calv_${calv.id}",
                    type = HerdAgendaType.PARTO_ACTIVO,
                    isoDate = calv.fechaParto.trim(),
                    title = "Parto en curso: $cowLabel",
                    description = "Atención de parto en GanadoPro para $cowLabel. ${calv.observaciones}".trim(),
                    animalLabel = cowLabel
                )
            )
        }

    pregnancies
        .filter {
            (it.estado == PregnancyStatus.ACTIVA.name || it.estado == PregnancyStatus.PROXIMA_PARTO.name) &&
                isoRegex.matches(it.fechaProbableParto.trim())
        }
        .forEach { preg ->
            val cowLabel = formatAnimalLabel(preg.vacaArete, preg.vacaNombre)
            val gestMonths = com.example.model.resolvePregnancyGestationMonths(preg, inseminations)
            val sireLabel = com.example.model.resolveBullDisplayWithPurity(preg.toroPadre, preg.toroPureza)
            val sireInfo = if (sireLabel.isNotBlank()) " Padre/Toro: $sireLabel." else ""
            events.add(
                HerdAgendaEvent(
                    syncKey = "preg_${preg.id}",
                    type = HerdAgendaType.PARTO_PROBABLE,
                    isoDate = preg.fechaProbableParto.trim(),
                    title = "Parto probable: $cowLabel",
                    description = "Fecha estimada de parto ($gestMonths meses de gestación).$sireInfo ${preg.notas}".trim(),
                    animalLabel = cowLabel
                )
            )
        }

    inseminations
        .filter { it.resultado == InseminationResult.PENDIENTE.name }
        .forEach { insem ->
            val celoDate = insem.fechaChequeoPrenez.trim().ifBlank {
                if (isoRegex.matches(insem.fechaInseminacion.trim())) {
                    addDaysIso(insem.fechaInseminacion.trim(), 26)
                } else ""
            }
            if (isoRegex.matches(celoDate)) {
                val cowLabel = formatAnimalLabel(insem.vacaArete, insem.vacaNombre)
                val bullLabel = com.example.model.resolveBullDisplayWithPurity(insem.toroRaza, insem.toroPureza)
                events.add(
                    HerdAgendaEvent(
                        syncKey = "insem_${insem.id}",
                        type = HerdAgendaType.CHEQUEO_PRENEZ,
                        isoDate = celoDate,
                        title = "Próximo celo: $cowLabel",
                        description = "Revisar posible retorno a celo (+26 días desde inseminación del ${insem.fechaInseminacion}, toro: $bullLabel).".trim(),
                        animalLabel = cowLabel
                    )
                )
            }
        }

    vaccinations
        .filter { isoRegex.matches(it.proximaDosis.trim()) }
        .forEach { vacc ->
            val animalLabel = formatAnimalLabel(vacc.animalArete, vacc.animalNombre)
            events.add(
                HerdAgendaEvent(
                    syncKey = "vacc_${vacc.id}",
                    type = HerdAgendaType.VACUNA_REFUERZO,
                    isoDate = vacc.proximaDosis.trim(),
                    title = "Refuerzo ${vacc.vacuna}: $animalLabel",
                    description = "Próxima dosis de ${vacc.vacuna} (${vacc.dosis}) aplicada anteriormente el ${vacc.fechaAplicacion}. ${vacc.observaciones}".trim(),
                    animalLabel = animalLabel
                )
            )
        }

    return events.sortedBy { it.isoDate }
}

internal const val CALENDAR_UNREGISTERED_APK_MESSAGE =
    "La firma de este APK no coincide con el certificado SHA-1 de Google Cloud. Usa la opción \"Conectar agenda del teléfono\" arriba, que funciona directo con la cuenta del dispositivo sin necesidad de SHA-1."

internal fun isCalendarPlayServicesUnregisteredError(error: Throwable): Boolean {
    val raw = "${error.localizedMessage.orEmpty()} ${error.message.orEmpty()}"
    if (raw.contains("UNREGISTERED_ON_API_CONSOLE", ignoreCase = true) ||
        raw.contains("DEVELOPER_ERROR", ignoreCase = true)
    ) {
        return true
    }
    return error is com.google.android.gms.common.api.ApiException && error.statusCode == 10
}

class GoogleCalendarRepository(
    private val api: GoogleCalendarApi = defaultCalendarApi()
) {
    suspend fun requestCalendarToken(
        context: Context,
        preferredEmail: String = ""
    ): CalendarAuthOutcome {
        return try {
            val builder = AuthorizationRequest.builder()
                .setRequestedScopes(listOf(Scope(GOOGLE_CALENDAR_EVENTS_SCOPE)))
            if (preferredEmail.isNotBlank()) {
                builder.setAccount(Account(preferredEmail.trim(), "com.google"))
            }
            val result = Identity.getAuthorizationClient(context)
                .authorize(builder.build())
                .await()
            val pending = result.pendingIntent
            if (result.hasResolution() && pending != null) {
                CalendarAuthOutcome.NeedsResolution(pending)
            } else {
                val token = result.accessToken
                if (token.isNullOrBlank()) {
                    CalendarAuthOutcome.Failed("No se recibió token de acceso para Google Calendar.")
                } else {
                    CalendarAuthOutcome.Authorized(token)
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val unregistered = isCalendarPlayServicesUnregisteredError(e)
            val raw = e.localizedMessage.orEmpty()
            val friendly = if (unregistered) {
                CALENDAR_UNREGISTERED_APK_MESSAGE
            } else {
                raw.ifBlank { "No se pudo autorizar el acceso a Google Calendar." }
            }
            CalendarAuthOutcome.Failed(
                message = friendly,
                isApiConsoleUnregistered = unregistered
            )
        }
    }

    suspend fun fetchUpcomingEvents(accessToken: String): Result<List<CalendarEventUi>> = runSafely {
        withContext(Dispatchers.IO) {
            val bearer = "Bearer $accessToken"
            val timeMin = "${todayIsoDate()}T00:00:00Z"
            val response = api.listEvents(
                bearer = bearer,
                timeMin = timeMin,
                singleEvents = true,
                orderBy = "startTime",
                maxResults = 35
            )
            response.items.orEmpty().map { it.toUi() }
        }
    }

    suspend fun syncAgendaAndLoadEvents(
        accessToken: String,
        herdEvents: List<HerdAgendaEvent>
    ): Result<CalendarSyncSummary> = runSafely {
        withContext(Dispatchers.IO) {
            val bearer = "Bearer $accessToken"

            val existingResponse = api.listEvents(
                bearer = bearer,
                singleEvents = false,
                orderBy = null,
                maxResults = 250,
                privateExtendedProperty = "$SOURCE_KEY=$SOURCE_VALUE"
            )
            val existingByKey = existingResponse.items.orEmpty()
                .mapNotNull { dto ->
                    val key = dto.extendedProperties?.private?.get(EVENT_KEY)
                    if (!key.isNullOrBlank() && !dto.id.isNullOrBlank()) key to dto else null
                }
                .toMap()

            var created = 0
            var updated = 0
            var unchanged = 0

            for (herdEvent in herdEvents) {
                val requestBody = GoogleCalendarEventRequest(
                    summary = herdEvent.title,
                    description = herdEvent.description,
                    start = GoogleEventDateTimeDto(date = herdEvent.isoDate),
                    end = GoogleEventDateTimeDto(date = addDaysIso(herdEvent.isoDate, 1)),
                    extendedProperties = GoogleExtendedPropertiesDto(
                        private = mapOf(
                            SOURCE_KEY to SOURCE_VALUE,
                            EVENT_KEY to herdEvent.syncKey
                        )
                    ),
                    reminders = GoogleRemindersDto(
                        useDefault = false,
                        overrides = listOf(GoogleReminderOverrideDto(method = "popup", minutes = 1440))
                    )
                )

                val existing = existingByKey[herdEvent.syncKey]
                if (existing == null) {
                    api.createEvent(bearer = bearer, body = requestBody)
                    created++
                } else if (
                    existing.summary != requestBody.summary ||
                    existing.description != requestBody.description ||
                    existing.start?.date != requestBody.start.date
                ) {
                    val eventId = existing.id
                    if (!eventId.isNullOrBlank()) {
                        api.patchEvent(bearer = bearer, eventId = eventId, body = requestBody)
                        updated++
                    }
                } else {
                    unchanged++
                }
            }

            val upcoming = api.listEvents(
                bearer = bearer,
                timeMin = "${todayIsoDate()}T00:00:00Z",
                singleEvents = true,
                orderBy = "startTime",
                maxResults = 35
            ).items.orEmpty().map { it.toUi() }

            CalendarSyncSummary(
                created = created,
                updated = updated,
                unchanged = unchanged,
                totalHerdEvents = herdEvents.size,
                upcomingEvents = upcoming
            )
        }
    }

    suspend fun syncSingleEvent(
        accessToken: String,
        herdEvent: HerdAgendaEvent
    ): Result<CalendarEventUi> = runSafely {
        withContext(Dispatchers.IO) {
            val bearer = "Bearer $accessToken"
            val existingResponse = api.listEvents(
                bearer = bearer,
                singleEvents = false,
                orderBy = null,
                maxResults = 10,
                privateExtendedProperty = "$EVENT_KEY=${herdEvent.syncKey}"
            )
            val requestBody = GoogleCalendarEventRequest(
                summary = herdEvent.title,
                description = herdEvent.description,
                start = GoogleEventDateTimeDto(date = herdEvent.isoDate),
                end = GoogleEventDateTimeDto(date = addDaysIso(herdEvent.isoDate, 1)),
                extendedProperties = GoogleExtendedPropertiesDto(
                    private = mapOf(
                        SOURCE_KEY to SOURCE_VALUE,
                        EVENT_KEY to herdEvent.syncKey
                    )
                ),
                reminders = GoogleRemindersDto(
                    useDefault = false,
                    overrides = listOf(GoogleReminderOverrideDto(method = "popup", minutes = 1440))
                )
            )
            val existing = existingResponse.items.orEmpty().firstOrNull { !it.id.isNullOrBlank() }
            val savedDto = if (existing?.id != null) {
                api.patchEvent(bearer = bearer, eventId = existing.id, body = requestBody)
            } else {
                api.createEvent(bearer = bearer, body = requestBody)
            }
            savedDto.toUi()
        }
    }

    private inline fun <T> runSafely(block: () -> T): Result<T> = try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: HttpException) {
        val msg = when (e.code()) {
            401, 403 -> "Tu sesión de Google Calendar expiró o requiere permisos. Toca nuevamente para autorizar."
            else -> "Error de Google Calendar (${e.code()})."
        }
        Result.failure(IllegalStateException(msg, e))
    } catch (e: Exception) {
        Result.failure(e)
    }

    companion object {
        private fun defaultCalendarApi(): GoogleCalendarApi {
            val moshi = Moshi.Builder()
                .addLast(KotlinJsonAdapterFactory())
                .build()
            val logging = HttpLoggingInterceptor().apply {
                level = if (BuildConfig.DEBUG) {
                    HttpLoggingInterceptor.Level.BASIC
                } else {
                    HttpLoggingInterceptor.Level.NONE
                }
            }
            val client = OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(20, TimeUnit.SECONDS)
                .addInterceptor(logging)
                .build()
            return Retrofit.Builder()
                .baseUrl("https://www.googleapis.com/")
                .client(client)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
                .create(GoogleCalendarApi::class.java)
        }
    }
}

private fun GoogleCalendarEventDto.toUi(): CalendarEventUi {
    val allDayDate = start?.date
    val dateTime = start?.dateTime
    val dateIso = when {
        !allDayDate.isNullOrBlank() -> allDayDate.take(10)
        !dateTime.isNullOrBlank() -> dateTime.take(10)
        else -> ""
    }
    val timeLabel = if (!dateTime.isNullOrBlank() && dateTime.length >= 16) {
        dateTime.substring(11, 16)
    } else {
        "Todo el día"
    }
    val priv = extendedProperties?.private
    return CalendarEventUi(
        id = id.orEmpty(),
        title = summary?.ifBlank { "(Sin título)" } ?: "(Sin título)",
        dateIso = dateIso,
        dateTimeLabel = timeLabel,
        isAllDay = !allDayDate.isNullOrBlank(),
        description = description.orEmpty(),
        isFromGanadoPro = priv?.get(SOURCE_KEY) == SOURCE_VALUE,
        ganadoProKey = priv?.get(EVENT_KEY)
    )
}

fun openDeviceCalendarInsertIntent(
    context: Context,
    event: HerdAgendaEvent
): Boolean {
    return try {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val startMillis = sdf.parse(event.isoDate)?.time ?: System.currentTimeMillis()
        val endMillis = startMillis + TimeUnit.DAYS.toMillis(1)
        val intent = Intent(Intent.ACTION_INSERT)
            .setData(CalendarContract.Events.CONTENT_URI)
            .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, startMillis)
            .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, endMillis)
            .putExtra(CalendarContract.EXTRA_EVENT_ALL_DAY, true)
            .putExtra(CalendarContract.Events.TITLE, event.title)
            .putExtra(CalendarContract.Events.DESCRIPTION, event.description)
            .putExtra(CalendarContract.Events.AVAILABILITY, CalendarContract.Events.AVAILABILITY_FREE)
        context.startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: Exception) {
        false
    }
}
