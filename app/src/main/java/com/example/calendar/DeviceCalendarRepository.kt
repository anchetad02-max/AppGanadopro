package com.example.calendar

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

private const val GANADO_KEY_MARKER_PREFIX = "[GanadoPro:"
private const val GANADO_KEY_MARKER_SUFFIX = "]"
private const val GANADO_CUSTOM_URI_PREFIX = "ganadopro://agenda/"

data class DeviceCalendarAccount(
    val id: Long,
    val displayName: String,
    val accountName: String,
    val accountType: String,
    val isPrimary: Boolean,
    val isGoogleAccount: Boolean
) {
    val label: String
        get() = when {
            accountName.isNotBlank() && !displayName.equals(accountName, ignoreCase = true) ->
                "$displayName ($accountName)"
            displayName.isNotBlank() -> displayName
            accountName.isNotBlank() -> accountName
            else -> "Calendario #$id"
        }
}

data class DeviceCalendarSyncSummary(
    val created: Int,
    val updated: Int,
    val unchanged: Int,
    val totalHerdEvents: Int,
    val upcomingEvents: List<CalendarEventUi>,
    val syncedKeys: Set<String>
)

fun appendGanadoProMarker(description: String, syncKey: String): String {
    val cleaned = description.replace(Regex("""\s*\[GanadoPro:[^\]]+\]"""), "").trim()
    val marker = "$GANADO_KEY_MARKER_PREFIX$syncKey$GANADO_KEY_MARKER_SUFFIX"
    return if (cleaned.isBlank()) marker else "$cleaned\n$marker"
}

fun extractGanadoProKeyFromMetadata(description: String?, customAppUri: String?): String? {
    if (!customAppUri.isNullOrBlank() && customAppUri.startsWith(GANADO_CUSTOM_URI_PREFIX)) {
        val key = customAppUri.removePrefix(GANADO_CUSTOM_URI_PREFIX).trim()
        if (key.isNotBlank()) return key
    }
    if (!description.isNullOrBlank()) {
        val match = Regex("""\[GanadoPro:([^\]]+)\]""").find(description)
        val key = match?.groupValues?.getOrNull(1)?.trim()
        if (!key.isNullOrBlank()) return key
    }
    return null
}

fun isoDateToUtcMidnightMillis(isoDate: String): Long? {
    return runCatching {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            isLenient = false
            timeZone = TimeZone.getTimeZone("UTC")
        }
        sdf.parse(isoDate.trim())?.time
    }.getOrNull()
}

fun millisToIsoDate(millis: Long, isAllDay: Boolean): String {
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
        timeZone = if (isAllDay) TimeZone.getTimeZone("UTC") else TimeZone.getDefault()
    }
    return sdf.format(Date(millis))
}

fun millisToTimeLabel(millis: Long, isAllDay: Boolean): String {
    if (isAllDay) return "Todo el día"
    val sdf = SimpleDateFormat("HH:mm", Locale.getDefault())
    return sdf.format(Date(millis))
}

fun resolvePreferredDeviceCalendar(
    calendars: List<DeviceCalendarAccount>,
    preferredEmail: String,
    savedCalendarId: Long
): DeviceCalendarAccount? {
    if (calendars.isEmpty()) return null
    if (savedCalendarId > 0L) {
        calendars.firstOrNull { it.id == savedCalendarId }?.let { return it }
    }
    if (preferredEmail.isNotBlank()) {
        calendars.firstOrNull {
            it.accountName.equals(preferredEmail.trim(), ignoreCase = true) && it.isPrimary
        }?.let { return it }
        calendars.firstOrNull {
            it.accountName.equals(preferredEmail.trim(), ignoreCase = true)
        }?.let { return it }
    }
    return calendars.firstOrNull { it.isGoogleAccount && it.isPrimary }
        ?: calendars.firstOrNull { it.isGoogleAccount }
        ?: calendars.firstOrNull { it.isPrimary }
        ?: calendars.firstOrNull()
}

class DeviceCalendarRepository {
    fun hasCalendarPermissions(context: Context): Boolean {
        val readGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CALENDAR
        ) == PackageManager.PERMISSION_GRANTED
        val writeGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.WRITE_CALENDAR
        ) == PackageManager.PERMISSION_GRANTED
        return readGranted && writeGranted
    }

    suspend fun loadWritableCalendars(context: Context): Result<List<DeviceCalendarAccount>> =
        withContext(Dispatchers.IO) {
            runCatching {
                if (!hasCalendarPermissions(context)) {
                    throw SecurityException("Falta permiso de Calendario.")
                }
                val projection = arrayOf(
                    CalendarContract.Calendars._ID,
                    CalendarContract.Calendars.CALENDAR_DISPLAY_NAME,
                    CalendarContract.Calendars.ACCOUNT_NAME,
                    CalendarContract.Calendars.ACCOUNT_TYPE,
                    CalendarContract.Calendars.IS_PRIMARY,
                    CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL,
                    CalendarContract.Calendars.VISIBLE
                )
                val selection = "${CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL} >= ? AND " +
                    "(${CalendarContract.Calendars.DELETED} = 0 OR ${CalendarContract.Calendars.DELETED} IS NULL)"
                val selectionArgs = arrayOf(CalendarContract.Calendars.CAL_ACCESS_CONTRIBUTOR.toString())
                val list = mutableListOf<DeviceCalendarAccount>()
                context.contentResolver.query(
                    CalendarContract.Calendars.CONTENT_URI,
                    projection,
                    selection,
                    selectionArgs,
                    null
                )?.use { cursor ->
                    val idCol = cursor.getColumnIndexOrThrow(CalendarContract.Calendars._ID)
                    val dispCol = cursor.getColumnIndexOrThrow(CalendarContract.Calendars.CALENDAR_DISPLAY_NAME)
                    val accNameCol = cursor.getColumnIndexOrThrow(CalendarContract.Calendars.ACCOUNT_NAME)
                    val accTypeCol = cursor.getColumnIndexOrThrow(CalendarContract.Calendars.ACCOUNT_TYPE)
                    val primaryCol = cursor.getColumnIndexOrThrow(CalendarContract.Calendars.IS_PRIMARY)
                    while (cursor.moveToNext()) {
                        val id = cursor.getLong(idCol)
                        val displayName = cursor.getString(dispCol).orEmpty()
                        val accountName = cursor.getString(accNameCol).orEmpty()
                        val accountType = cursor.getString(accTypeCol).orEmpty()
                        val isPrimary = cursor.getInt(primaryCol) == 1
                        val isGoogle = accountType.contains("google", ignoreCase = true) ||
                            accountName.contains("@gmail.", ignoreCase = true) ||
                            accountName.contains("@googlemail.", ignoreCase = true)
                        list.add(
                            DeviceCalendarAccount(
                                id = id,
                                displayName = displayName,
                                accountName = accountName,
                                accountType = accountType,
                                isPrimary = isPrimary,
                                isGoogleAccount = isGoogle
                            )
                        )
                    }
                }
                list.sortedWith(
                    compareByDescending<DeviceCalendarAccount> { it.isGoogleAccount }
                        .thenByDescending { it.isPrimary }
                        .thenBy { it.displayName.lowercase(Locale.getDefault()) }
                )
            }
        }

    suspend fun loadUpcomingEvents(
        context: Context,
        calendarId: Long? = null,
        daysAhead: Int = 90
    ): Result<List<CalendarEventUi>> = withContext(Dispatchers.IO) {
        runCatching {
            if (!hasCalendarPermissions(context)) {
                throw SecurityException("Falta permiso de Calendario.")
            }
            val startOfToday = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
            val endMillis = startOfToday + TimeUnit.DAYS.toMillis(daysAhead.toLong())

            val builder = CalendarContract.Instances.CONTENT_URI.buildUpon()
            ContentUris.appendId(builder, startOfToday)
            ContentUris.appendId(builder, endMillis)

            val projection = arrayOf(
                CalendarContract.Instances.EVENT_ID,
                CalendarContract.Instances.CALENDAR_ID,
                CalendarContract.Instances.TITLE,
                CalendarContract.Instances.DESCRIPTION,
                CalendarContract.Instances.BEGIN,
                CalendarContract.Instances.ALL_DAY,
                CalendarContract.Instances.CALENDAR_DISPLAY_NAME,
                CalendarContract.Instances.OWNER_ACCOUNT,
                CalendarContract.Instances.CUSTOM_APP_URI
            )

            val selection = if (calendarId != null && calendarId > 0L) {
                "${CalendarContract.Instances.CALENDAR_ID} = ? AND ${CalendarContract.Instances.VISIBLE} = 1"
            } else {
                "${CalendarContract.Instances.VISIBLE} = 1"
            }
            val selectionArgs = if (calendarId != null && calendarId > 0L) {
                arrayOf(calendarId.toString())
            } else {
                null
            }

            val events = mutableListOf<CalendarEventUi>()
            val seenIds = mutableSetOf<String>()
            context.contentResolver.query(
                builder.build(),
                projection,
                selection,
                selectionArgs,
                "${CalendarContract.Instances.BEGIN} ASC"
            )?.use { cursor ->
                val eventIdCol = cursor.getColumnIndexOrThrow(CalendarContract.Instances.EVENT_ID)
                val titleCol = cursor.getColumnIndexOrThrow(CalendarContract.Instances.TITLE)
                val descCol = cursor.getColumnIndexOrThrow(CalendarContract.Instances.DESCRIPTION)
                val beginCol = cursor.getColumnIndexOrThrow(CalendarContract.Instances.BEGIN)
                val allDayCol = cursor.getColumnIndexOrThrow(CalendarContract.Instances.ALL_DAY)
                val calNameCol = cursor.getColumnIndexOrThrow(CalendarContract.Instances.CALENDAR_DISPLAY_NAME)
                val accNameCol = cursor.getColumnIndexOrThrow(CalendarContract.Instances.OWNER_ACCOUNT)
                val customUriCol = cursor.getColumnIndexOrThrow(CalendarContract.Instances.CUSTOM_APP_URI)

                while (cursor.moveToNext() && events.size < 60) {
                    val eventId = cursor.getLong(eventIdCol)
                    val begin = cursor.getLong(beginCol)
                    val dedupeKey = "${eventId}_$begin"
                    if (!seenIds.add(dedupeKey)) continue

                    val title = cursor.getString(titleCol).orEmpty().ifBlank { "(Sin título)" }
                    val description = cursor.getString(descCol).orEmpty()
                    val isAllDay = cursor.getInt(allDayCol) == 1
                    val calName = cursor.getString(calNameCol).orEmpty()
                    val accName = cursor.getString(accNameCol).orEmpty()
                    val customUri = cursor.getString(customUriCol)
                    val ganadoKey = extractGanadoProKeyFromMetadata(description, customUri)
                    val source = calName.ifBlank { accName }.ifBlank { "Teléfono" }

                    events.add(
                        CalendarEventUi(
                            id = "dev_$dedupeKey",
                            title = title,
                            dateIso = millisToIsoDate(begin, isAllDay),
                            dateTimeLabel = millisToTimeLabel(begin, isAllDay),
                            isAllDay = isAllDay,
                            description = description.replace(Regex("""\s*\[GanadoPro:[^\]]+\]"""), "").trim(),
                            isFromGanadoPro = ganadoKey != null,
                            ganadoProKey = ganadoKey,
                            sourceLabel = source
                        )
                    )
                }
            }
            events
        }
    }

    suspend fun syncHerdEvents(
        context: Context,
        calendarId: Long,
        herdEvents: List<HerdAgendaEvent>
    ): Result<DeviceCalendarSyncSummary> = withContext(Dispatchers.IO) {
        runCatching {
            if (!hasCalendarPermissions(context)) {
                throw SecurityException("Falta permiso de Calendario.")
            }
            if (calendarId <= 0L) {
                throw IllegalStateException("Selecciona un calendario válido del dispositivo.")
            }

            val existingByKey = loadExistingGanadoEventsMap(context, calendarId)
            var created = 0
            var updated = 0
            var unchanged = 0

            for (herdEvent in herdEvents) {
                val startMillis = isoDateToUtcMidnightMillis(herdEvent.isoDate) ?: continue
                val endMillis = startMillis + TimeUnit.DAYS.toMillis(1)
                val fullDesc = appendGanadoProMarker(herdEvent.description, herdEvent.syncKey)
                val customUri = "$GANADO_CUSTOM_URI_PREFIX${herdEvent.syncKey}"

                val existing = existingByKey[herdEvent.syncKey]
                if (existing == null) {
                    val values = ContentValues().apply {
                        put(CalendarContract.Events.CALENDAR_ID, calendarId)
                        put(CalendarContract.Events.TITLE, herdEvent.title)
                        put(CalendarContract.Events.DESCRIPTION, fullDesc)
                        put(CalendarContract.Events.DTSTART, startMillis)
                        put(CalendarContract.Events.DTEND, endMillis)
                        put(CalendarContract.Events.ALL_DAY, 1)
                        put(CalendarContract.Events.EVENT_TIMEZONE, "UTC")
                        put(CalendarContract.Events.AVAILABILITY, CalendarContract.Events.AVAILABILITY_FREE)
                        put(CalendarContract.Events.CUSTOM_APP_PACKAGE, context.packageName)
                        put(CalendarContract.Events.CUSTOM_APP_URI, customUri)
                    }
                    val insertedUri = context.contentResolver.insert(CalendarContract.Events.CONTENT_URI, values)
                    val newEventId = insertedUri?.lastPathSegment?.toLongOrNull()
                    if (newEventId != null) {
                        ensureOneDayReminder(context, newEventId)
                    }
                    created++
                } else if (
                    existing.title != herdEvent.title ||
                    existing.description != fullDesc ||
                    existing.dtStart != startMillis
                ) {
                    val values = ContentValues().apply {
                        put(CalendarContract.Events.TITLE, herdEvent.title)
                        put(CalendarContract.Events.DESCRIPTION, fullDesc)
                        put(CalendarContract.Events.DTSTART, startMillis)
                        put(CalendarContract.Events.DTEND, endMillis)
                        put(CalendarContract.Events.ALL_DAY, 1)
                        put(CalendarContract.Events.EVENT_TIMEZONE, "UTC")
                        put(CalendarContract.Events.CUSTOM_APP_PACKAGE, context.packageName)
                        put(CalendarContract.Events.CUSTOM_APP_URI, customUri)
                    }
                    val updateUri = ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, existing.eventId)
                    context.contentResolver.update(updateUri, values, null, null)
                    ensureOneDayReminder(context, existing.eventId)
                    updated++
                } else {
                    unchanged++
                }
            }

            val upcoming = loadUpcomingEvents(context, calendarId).getOrDefault(emptyList())
            val syncedKeys = existingByKey.keys + herdEvents.map { it.syncKey }
            DeviceCalendarSyncSummary(
                created = created,
                updated = updated,
                unchanged = unchanged,
                totalHerdEvents = herdEvents.size,
                upcomingEvents = upcoming,
                syncedKeys = syncedKeys
            )
        }
    }

    suspend fun syncSingleEvent(
        context: Context,
        calendarId: Long,
        herdEvent: HerdAgendaEvent
    ): Result<DeviceCalendarSyncSummary> = syncHerdEvents(
        context = context,
        calendarId = calendarId,
        herdEvents = listOf(herdEvent)
    )

    private data class ExistingDeviceEvent(
        val eventId: Long,
        val title: String,
        val description: String,
        val dtStart: Long
    )

    private fun loadExistingGanadoEventsMap(
        context: Context,
        calendarId: Long
    ): Map<String, ExistingDeviceEvent> {
        val map = mutableMapOf<String, ExistingDeviceEvent>()
        val projection = arrayOf(
            CalendarContract.Events._ID,
            CalendarContract.Events.TITLE,
            CalendarContract.Events.DESCRIPTION,
            CalendarContract.Events.DTSTART,
            CalendarContract.Events.CUSTOM_APP_URI
        )
        val selection = "${CalendarContract.Events.CALENDAR_ID} = ? AND " +
            "(${CalendarContract.Events.DELETED} = 0 OR ${CalendarContract.Events.DELETED} IS NULL) AND " +
            "(${CalendarContract.Events.DESCRIPTION} LIKE ? OR ${CalendarContract.Events.CUSTOM_APP_PACKAGE} = ?)"
        val selectionArgs = arrayOf(
            calendarId.toString(),
            "%$GANADO_KEY_MARKER_PREFIX%",
            context.packageName
        )
        context.contentResolver.query(
            CalendarContract.Events.CONTENT_URI,
            projection,
            selection,
            selectionArgs,
            null
        )?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(CalendarContract.Events._ID)
            val titleCol = cursor.getColumnIndexOrThrow(CalendarContract.Events.TITLE)
            val descCol = cursor.getColumnIndexOrThrow(CalendarContract.Events.DESCRIPTION)
            val startCol = cursor.getColumnIndexOrThrow(CalendarContract.Events.DTSTART)
            val uriCol = cursor.getColumnIndexOrThrow(CalendarContract.Events.CUSTOM_APP_URI)
            while (cursor.moveToNext()) {
                val eventId = cursor.getLong(idCol)
                val title = cursor.getString(titleCol).orEmpty()
                val desc = cursor.getString(descCol).orEmpty()
                val dtStart = cursor.getLong(startCol)
                val uri = cursor.getString(uriCol)
                val key = extractGanadoProKeyFromMetadata(desc, uri)
                if (!key.isNullOrBlank()) {
                    map[key] = ExistingDeviceEvent(
                        eventId = eventId,
                        title = title,
                        description = desc,
                        dtStart = dtStart
                    )
                }
            }
        }
        return map
    }

    private fun ensureOneDayReminder(context: Context, eventId: Long) {
        val projection = arrayOf(CalendarContract.Reminders._ID)
        val hasReminder = context.contentResolver.query(
            CalendarContract.Reminders.CONTENT_URI,
            projection,
            "${CalendarContract.Reminders.EVENT_ID} = ?",
            arrayOf(eventId.toString()),
            null
        )?.use { it.count > 0 } ?: false

        if (!hasReminder) {
            val values = ContentValues().apply {
                put(CalendarContract.Reminders.EVENT_ID, eventId)
                put(CalendarContract.Reminders.MINUTES, 1440)
                put(CalendarContract.Reminders.METHOD, CalendarContract.Reminders.METHOD_ALERT)
            }
            runCatching {
                context.contentResolver.insert(CalendarContract.Reminders.CONTENT_URI, values)
            }
        }
    }
}

fun openDeviceCalendarAppIntent(context: Context): Boolean {
    return try {
        val builder = CalendarContract.CONTENT_URI.buildUpon().appendPath("time")
        ContentUris.appendId(builder, System.currentTimeMillis())
        val intent = Intent(Intent.ACTION_VIEW).setData(builder.build())
        context.startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: Exception) {
        false
    }
}
