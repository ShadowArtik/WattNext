package com.example.wattnext.data

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

// Часовий пояс Києва: графіки YASNO складено за київським часом, незалежно від того, де стоїть пристрій.
// "Europe/Kyiv" — нова офіційна назва; у старих базах часових поясів її може не бути, тоді беремо стару "Europe/Kiev"
private val kyivZone: TimeZone =
    runCatching { TimeZone.of("Europe/Kyiv") }.getOrElse { TimeZone.of("Europe/Kiev") }

// Поточні дата й час у Києві
@OptIn(ExperimentalTime::class)
fun kyivNow(): LocalDateTime = Clock.System.now().toLocalDateTime(kyivZone)

// Поточний момент у мілісекундах (так час зберігається в базі)
@OptIn(ExperimentalTime::class)
fun currentMillis(): Long = Clock.System.now().toEpochMilliseconds()

// Хвилина доби, як у відрізках графіка: 07:30 -> 450
fun LocalDateTime.minuteOfDay(): Int = hour * 60 + minute

// Дата у форматі графіка: "08.12.2026"
fun LocalDate.dateText(): String = formatDate(toString())
fun LocalDateTime.dateText(): String = date.dateText()

// Скорочена назва дня тижня: "Пн", "Вт" … "Нд" (у DayOfWeek понеділок перший)
private val weekdayNames = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Нд")
fun LocalDate.weekdayShort(): String = weekdayNames[dayOfWeek.ordinal]

// Зворотне до dateText: "09.12.2026" -> LocalDate; null, якщо рядок не в такому форматі
fun parseDateText(text: String): LocalDate? {
    val parts = text.split(".").mapNotNull { it.toIntOrNull() }
    if (parts.size != 3) return null
    return runCatching { LocalDate(parts[2], parts[1], parts[0]) }.getOrNull()  // 31.02 тощо -> null
}

// Точний момент часу для дати й хвилини доби за київським часом.
// Instant — це «мітка на шкалі часу», однакова для всіх поясів; саме такий час потрібен будильнику Android
@OptIn(ExperimentalTime::class)
fun LocalDate.kyivInstant(minuteOfDay: Int): Instant =
    LocalDateTime(this, LocalTime(minuteOfDay / 60, minuteOfDay % 60)).toInstant(kyivZone)

// Момент часу в мілісекундах як текст за київським часом: "09.12.2026 19:30" (для журналу)
@OptIn(ExperimentalTime::class)
fun kyivDateTimeText(epochMillis: Long): String {
    val time = Instant.fromEpochMilliseconds(epochMillis).toLocalDateTime(kyivZone)
    val hours = time.hour.toString().padStart(2, '0')
    val minutes = time.minute.toString().padStart(2, '0')
    return "${time.dateText()} $hours:$minutes"
}
