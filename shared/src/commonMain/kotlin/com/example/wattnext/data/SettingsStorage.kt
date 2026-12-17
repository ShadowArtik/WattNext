package com.example.wattnext.data

// Сховище налаштувань «ключ — значення» (за ТЗ налаштування нагадувань зберігаються не в базі, а тут).
// Кожна платформа зберігає по-своєму: Android — SharedPreferences, ПК — файл settings.properties
expect class SettingsStorage {
    // Прочитати налаштування нагадувань; якщо ще не зберігали — значення за замовчуванням
    fun loadReminders(): ReminderSettings

    // Зберегти налаштування нагадувань
    fun saveReminders(settings: ReminderSettings)

    // Прочитати обрану тему; якщо ще не обирали — «як у системі»
    fun loadThemeMode(): ThemeMode

    // Зберегти обрану тему
    fun saveThemeMode(mode: ThemeMode)
}

// Перетворити збережений рядок назад на ThemeMode. Невідоме або порожнє значення — «як у системі»
internal fun themeModeFromName(name: String?): ThemeMode =
    ThemeMode.entries.find { it.name == name } ?: ThemeMode.SYSTEM
