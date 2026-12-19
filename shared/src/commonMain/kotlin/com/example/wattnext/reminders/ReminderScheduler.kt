package com.example.wattnext.reminders

import com.example.wattnext.data.Reminder

// Android — AlarmManager + сповіщення; ПК — нічого (за ТЗ нагадування лише на Android)
expect class ReminderScheduler {
    // Порожній список скасовує всі нагадування
    fun replaceAll(reminders: List<Reminder>)
}
