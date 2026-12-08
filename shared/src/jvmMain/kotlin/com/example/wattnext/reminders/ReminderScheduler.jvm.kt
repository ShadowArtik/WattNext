package com.example.wattnext.reminders

import com.example.wattnext.data.Reminder

// ПК: нагадувань немає (за ТЗ вони лише на Android), тому планувальник нічого не робить
actual class ReminderScheduler {
    actual fun replaceAll(reminders: List<Reminder>) = Unit
}
