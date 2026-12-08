package com.example.wattnext.data

import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

// Одне нагадування: коли показати сповіщення і про яке відключення
data class Reminder(
    val atMillis: Long,     // момент показу: мілісекунди від 01.01.1970 UTC (так час рахує Android)
    val date: String,       // дата відключення, наприклад "09.12.2026"
    val outageStart: Int,   // початок відключення, хвилини від 00:00
)

// Розрахувати нагадування за графіком на сьогодні й завтра.
// Нагадуємо лише про початок точного відключення (OFF) і лише ті, час яких ще не минув.
// now за замовчуванням — поточний момент; тест передає свій
@OptIn(ExperimentalTime::class)
fun planReminders(
    schedule: QueueSchedule,
    settings: ReminderSettings,
    now: Instant = Clock.System.now(),
): List<Reminder> {
    if (!settings.enabled) return emptyList()

    val reminders = mutableListOf<Reminder>()
    var previous: OutageSlot? = null  // попередній відрізок (через межу днів теж: 23:00–24:00 і 00:00–02:00 — одне відключення)

    for (day in listOf(schedule.today, schedule.tomorrow)) {
        val date = parseDateText(day.date)
        for (slot in day.slots) {
            // Відключення ПОЧИНАЄТЬСЯ, якщо цей відрізок OFF, а попередній — ні (інакше це продовження вже наявного)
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
