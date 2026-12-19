package com.example.wattnext.data

import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

data class Reminder(
    val atMillis: Long,     // мс від 01.01.1970 UTC
    val date: String,       // "09.12.2026"
    val outageStart: Int,   // хвилини від 00:00
)

// Лише про початок точного відключення (OFF) і лише ті, що ще не минули
@OptIn(ExperimentalTime::class)
fun planReminders(
    schedule: QueueSchedule,
    settings: ReminderSettings,
    now: Instant = Clock.System.now(),
): List<Reminder> {
    if (!settings.enabled) return emptyList()

    val reminders = mutableListOf<Reminder>()
    var previous: OutageSlot? = null  // через межу днів: 23:00–24:00 і 00:00–02:00 — одне відключення

    for (day in listOf(schedule.today, schedule.tomorrow)) {
        val date = parseDateText(day.date)
        for (slot in day.slots) {
            val startsOutage = slot.type == SlotType.OFF && previous?.type != SlotType.OFF
            previous = slot
            if (!startsOutage || date == null) continue

            val at = date.kyivInstant(slot.start) - settings.minutesBefore.minutes
            if (at > now) {
                reminders += Reminder(atMillis = at.toEpochMilliseconds(), date = day.date, outageStart = slot.start)
            }
        }
    }
    return reminders
}
