package com.example.wattnext.data

// Сховище налаштувань «ключ — значення» (за ТЗ налаштування нагадувань зберігаються не в базі, а тут).
// Кожна платформа зберігає по-своєму: Android — SharedPreferences, ПК — файл settings.properties
expect class SettingsStorage {
    // Прочитати налаштування нагадувань; якщо ще не зберігали — значення за замовчуванням
    fun loadReminders(): ReminderSettings

    // Зберегти налаштування нагадувань
    fun saveReminders(settings: ReminderSettings)
}
