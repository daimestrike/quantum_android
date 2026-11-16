package ru.wbsurf.club.data

import android.Manifest
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.CalendarContract.Calendars
import android.provider.CalendarContract.Events
import android.provider.CalendarContract.Reminders
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Instant
import java.util.TimeZone

/**
 * Мероприятия, на которые записан резидент, — в календаре телефона.
 *
 * Приложение заводит на устройстве свой календарь «Квантум» (локальный,
 * без аккаунта Google) и держит его в согласии с записями: записался —
 * встреча появилась, перенесли — сдвинулась, отменили запись — исчезла.
 * Календарь виден во всех календарных приложениях телефона, а выключение
 * синхронизации или выход из аккаунта удаляют его целиком, не трогая
 * личные события человека.
 */
class CalendarSync(private val context: Context) {
    private val prefs = context.getSharedPreferences("calendar", Context.MODE_PRIVATE)

    var enabled: Boolean
        get() = prefs.getBoolean("on", false)
        set(v) = prefs.edit { putBoolean("on", v) }

    fun hasPermission() = PERMISSIONS.all { ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED }

    /** Привести календарь к списку записей. Возвращает число встреч в нём */
    suspend fun sync(events: List<MyEvent>): Int = withContext(Dispatchers.IO) {
        if (!hasPermission()) return@withContext 0
        val calendarId = ensureCalendar()
        val cr = context.contentResolver

        // Что уже лежит в нашем календаре: id мероприятия клуба → id события на телефоне
        val existing = mutableMapOf<String, Long>()
        cr.query(Events.CONTENT_URI, arrayOf(Events._ID, Events.SYNC_DATA1), "${Events.CALENDAR_ID} = ?", arrayOf(calendarId.toString()), null)?.use { c ->
            while (c.moveToNext()) c.getString(1)?.let { existing[it] = c.getLong(0) }
        }

        var count = 0
        for (e in events) {
            val start = runCatching { Instant.parse(e.start).toEpochMilli() }.getOrNull() ?: continue
            val values = ContentValues().apply {
                put(Events.CALENDAR_ID, calendarId)
                put(Events.TITLE, if (e.confirmed) e.title else "${e.title} (ждёт оплаты)")
                put(Events.DESCRIPTION, e.description.take(4000))
                put(Events.EVENT_LOCATION, e.location)
                put(Events.DTSTART, start)
                put(Events.DTEND, start + e.durationMinutes * 60_000L)
                put(Events.EVENT_TIMEZONE, TimeZone.getDefault().id)
                put(Events.HAS_ALARM, 1)
                put(Events.SYNC_DATA1, e.id)
            }
            val known = existing.remove(e.id)
            if (known != null) {
                cr.update(asSyncAdapter(ContentUris.withAppendedId(Events.CONTENT_URI, known)), values, null, null)
            } else {
                val uri = cr.insert(asSyncAdapter(Events.CONTENT_URI), values) ?: continue
                // Напоминание за час — сверх того, что пришлёт клуб
                cr.insert(Reminders.CONTENT_URI, ContentValues().apply {
                    put(Reminders.EVENT_ID, ContentUris.parseId(uri))
                    put(Reminders.MINUTES, 60)
                    put(Reminders.METHOD, Reminders.METHOD_ALERT)
                })
            }
            count++
        }
        // Запись отменена или мероприятие убрали — встречу из календаря тоже
        existing.values.forEach { cr.delete(asSyncAdapter(ContentUris.withAppendedId(Events.CONTENT_URI, it)), null, null) }
        count
    }

    /** Убрать календарь «Квантум» с телефона вместе со встречами */
    suspend fun remove() = withContext(Dispatchers.IO) {
        if (!hasPermission()) return@withContext
        findCalendar()?.let { context.contentResolver.delete(asSyncAdapter(ContentUris.withAppendedId(Calendars.CONTENT_URI, it)), null, null) }
    }

    private fun findCalendar(): Long? = context.contentResolver.query(
        Calendars.CONTENT_URI, arrayOf(Calendars._ID),
        "${Calendars.ACCOUNT_NAME} = ? AND ${Calendars.ACCOUNT_TYPE} = ?", arrayOf(ACCOUNT, ACCOUNT_TYPE), null,
    )?.use { if (it.moveToFirst()) it.getLong(0) else null }

    private fun ensureCalendar(): Long = findCalendar() ?: run {
        val values = ContentValues().apply {
            put(Calendars.ACCOUNT_NAME, ACCOUNT)
            put(Calendars.ACCOUNT_TYPE, ACCOUNT_TYPE)
            put(Calendars.NAME, "quantum_club")
            put(Calendars.CALENDAR_DISPLAY_NAME, "Квантум")
            put(Calendars.CALENDAR_COLOR, 0xFFEE8A5B.toInt())
            put(Calendars.CALENDAR_ACCESS_LEVEL, Calendars.CAL_ACCESS_READ)
            put(Calendars.OWNER_ACCOUNT, ACCOUNT)
            put(Calendars.VISIBLE, 1)
            put(Calendars.SYNC_EVENTS, 1)
            put(Calendars.CALENDAR_TIME_ZONE, TimeZone.getDefault().id)
        }
        val uri = context.contentResolver.insert(asSyncAdapter(Calendars.CONTENT_URI), values)
            ?: error("Календарь телефона недоступен")
        ContentUris.parseId(uri)
    }

    private fun asSyncAdapter(uri: Uri): Uri = uri.buildUpon()
        .appendQueryParameter(android.provider.CalendarContract.CALLER_IS_SYNCADAPTER, "true")
        .appendQueryParameter(Calendars.ACCOUNT_NAME, ACCOUNT)
        .appendQueryParameter(Calendars.ACCOUNT_TYPE, ACCOUNT_TYPE)
        .build()

    companion object {
        val PERMISSIONS = arrayOf(Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR)
        private const val ACCOUNT = "Квантум"
        private val ACCOUNT_TYPE = android.provider.CalendarContract.ACCOUNT_TYPE_LOCAL
    }
}
