package com.callsign.desk.data

import android.content.ContentUris
import android.content.Context
import android.provider.CalendarContract
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class CalendarEvent(
    val title: String,
    val startMillis: Long,
    val endMillis: Long,
    val calendarName: String,
    val isAllDay: Boolean
)

data class CalendarSnapshot(
    val activeEvent: CalendarEvent? = null,
    val nextEvent: CalendarEvent? = null,
    val lastUpdatedMillis: Long = System.currentTimeMillis()
)

class CalendarRepository(private val context: Context) {

    suspend fun fetchSnapshot(ignoreAllDay: Boolean = true): CalendarSnapshot =
        withContext(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            val windowStart = now - 60_000L
            val windowEnd = now + 24L * 60L * 60L * 1000L

            val builder = CalendarContract.Instances.CONTENT_URI.buildUpon()
            ContentUris.appendId(builder, windowStart)
            ContentUris.appendId(builder, windowEnd)

            val projection = arrayOf(
                CalendarContract.Instances.TITLE,
                CalendarContract.Instances.BEGIN,
                CalendarContract.Instances.END,
                CalendarContract.Instances.ALL_DAY,
                CalendarContract.Instances.AVAILABILITY,
                CalendarContract.Instances.SELF_ATTENDEE_STATUS,
                CalendarContract.Instances.CALENDAR_DISPLAY_NAME
            )

            val events = mutableListOf<CalendarEvent>()

            try {
                context.contentResolver.query(
                    builder.build(),
                    projection,
                    null,
                    null,
                    "${CalendarContract.Instances.BEGIN} ASC"
                )?.use { cursor ->
                    val idxTitle = cursor.getColumnIndex(CalendarContract.Instances.TITLE)
                    val idxBegin = cursor.getColumnIndex(CalendarContract.Instances.BEGIN)
                    val idxEnd = cursor.getColumnIndex(CalendarContract.Instances.END)
                    val idxAllDay = cursor.getColumnIndex(CalendarContract.Instances.ALL_DAY)
                    val idxAvail = cursor.getColumnIndex(CalendarContract.Instances.AVAILABILITY)
                    val idxStatus = cursor.getColumnIndex(CalendarContract.Instances.SELF_ATTENDEE_STATUS)
                    val idxCalName = cursor.getColumnIndex(CalendarContract.Instances.CALENDAR_DISPLAY_NAME)

                    while (cursor.moveToNext()) {
                        val isAllDay = idxAllDay >= 0 && cursor.getInt(idxAllDay) == 1
                        if (ignoreAllDay && isAllDay) continue

                        val availability = if (idxAvail >= 0) cursor.getInt(idxAvail) else CalendarContract.Events.AVAILABILITY_BUSY
                        if (availability == CalendarContract.Events.AVAILABILITY_FREE) continue

                        val attendeeStatus = if (idxStatus >= 0) cursor.getInt(idxStatus) else 0
                        if (attendeeStatus == CalendarContract.Attendees.ATTENDEE_STATUS_DECLINED) continue

                        val begin = if (idxBegin >= 0) cursor.getLong(idxBegin) else continue
                        val end = if (idxEnd >= 0) cursor.getLong(idxEnd) else continue
                        if (end <= now) continue

                        val title = (if (idxTitle >= 0) cursor.getString(idxTitle) else null)
                            ?.takeIf { it.isNotBlank() } ?: "Reunión"
                        val calName = (if (idxCalName >= 0) cursor.getString(idxCalName) else null) ?: ""

                        events.add(
                            CalendarEvent(
                                title = title,
                                startMillis = begin,
                                endMillis = end,
                                calendarName = calName,
                                isAllDay = isAllDay
                            )
                        )
                    }
                }
            } catch (_: SecurityException) {
                return@withContext CalendarSnapshot(lastUpdatedMillis = now)
            } catch (_: Exception) {
                return@withContext CalendarSnapshot(lastUpdatedMillis = now)
            }

            val active = events
                .filter { it.startMillis <= now && it.endMillis > now }
                .maxByOrNull { it.endMillis }

            val next = events
                .filter { it.startMillis > now }
                .minByOrNull { it.startMillis }

            CalendarSnapshot(
                activeEvent = active,
                nextEvent = next,
                lastUpdatedMillis = now
            )
        }
}
