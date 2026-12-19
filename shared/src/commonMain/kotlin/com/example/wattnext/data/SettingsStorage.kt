package com.example.wattnext.data

// За ТЗ налаштування зберігаються не в базі: Android — SharedPreferences, ПК — settings.properties
expect class SettingsStorage {
    fun loadReminders(): ReminderSettings

    fun saveReminders(settings: ReminderSettings)

    fun loadThemeMode(): ThemeMode

    fun saveThemeMode(mode: ThemeMode)
}

// Невідоме або порожнє значення — «як у системі»
internal fun themeModeFromName(name: String?): ThemeMode =
    ThemeMode.entries.find { it.name == name } ?: ThemeMode.SYSTEM
