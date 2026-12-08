package com.example.wattnext.data

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

// Часовий пояс Києва: графіки YASNO складено за київським часом, незалежно від того, де стоїть пристрій.
// "Europe/Kyiv" — нова офіційна назва; у старих базах часових поясів її може не бути, тоді беремо стару "Europe/Kiev"
private val kyivZone: TimeZone =
    runCatching { TimeZone.of("Europe/Kyiv") }.getOrElse { TimeZone.of("Europe/Kiev") }

// Поточні дата й час у Києві
@OptIn(ExperimentalTime::class)
fun kyivNow(): LocalDateTime = Clock.System.now().toLocalDateTime(kyivZone)

// Хвилина доби, як у відрізках графіка: 07:30 -> 450
fun LocalDateTime.minuteOfDay(): Int = hour * 60 + minute

// Дата у форматі графіка: "08.12.2026"
fun LocalDate.dateText(): String = formatDate(toString())
fun LocalDateTime.dateText(): String = date.dateText()

// Скорочена назва дня тижня: "Пн", "Вт" … "Нд" (у DayOfWeek понеділок перший)
private val weekdayNames = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Нд")
fun LocalDate.weekdayShort(): String = weekdayNames[dayOfWeek.ordinal]
