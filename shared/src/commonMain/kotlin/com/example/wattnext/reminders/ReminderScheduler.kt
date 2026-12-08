package com.example.wattnext.reminders

import com.example.wattnext.data.Reminder

// Планувальник нагадувань. Реалізація своя на кожній платформі:
// Android — системний будильник AlarmManager + сповіщення; ПК — нічого (за ТЗ нагадування лише на Android)
expect class ReminderScheduler {
    // Замінити всі заплановані нагадування новим списком (порожній список — скасувати всі)
    fun replaceAll(reminders: List<Reminder>)
}
