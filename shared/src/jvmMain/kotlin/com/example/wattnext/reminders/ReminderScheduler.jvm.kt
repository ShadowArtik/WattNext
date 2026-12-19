package com.example.wattnext.reminders

import com.example.wattnext.data.Reminder

// ПК: за ТЗ нагадування лише на Android
actual class ReminderScheduler {
    actual fun replaceAll(reminders: List<Reminder>) = Unit
}
