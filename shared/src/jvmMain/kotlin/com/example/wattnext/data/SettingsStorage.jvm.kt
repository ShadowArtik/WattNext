package com.example.wattnext.data

import java.io.File
import java.util.Properties

// ПК: файл .wattnext\settings.properties; тест передає свій file, щоб не чіпати справжні налаштування
actual class SettingsStorage(
    private val file: File = File(System.getProperty("user.home"), ".wattnext/settings.properties"),
) {

    actual fun loadReminders(): ReminderSettings {
        val default = ReminderSettings()
        val properties = readProperties()
        return ReminderSettings(
            enabled = properties.getProperty(KEY_ENABLED)?.toBoolean() ?: default.enabled,
            minutesBefore = properties.getProperty(KEY_MINUTES)?.toIntOrNull() ?: default.minutesBefore,
        )
    }

    actual fun saveReminders(settings: ReminderSettings) {
        // Читаємо весь файл, щоб не стерти інші ключі (наприклад, тему)
        val properties = readProperties()
        properties.setProperty(KEY_ENABLED, settings.enabled.toString())
        properties.setProperty(KEY_MINUTES, settings.minutesBefore.toString())
        writeProperties(properties)
    }

    actual fun loadThemeMode(): ThemeMode = themeModeFromName(readProperties().getProperty(KEY_THEME))

    actual fun saveThemeMode(mode: ThemeMode) {
        val properties = readProperties()
        properties.setProperty(KEY_THEME, mode.name)
        writeProperties(properties)
    }

    private fun readProperties(): Properties {
        val properties = Properties()
        if (file.exists()) {
            file.inputStream().use { properties.load(it) }
        }
        return properties
    }

    private fun writeProperties(properties: Properties) {
        file.parentFile?.mkdirs()
        file.outputStream().use { properties.store(it, "WattNext settings") }
    }

    private companion object {
        const val KEY_ENABLED = "reminders_enabled"
        const val KEY_MINUTES = "reminders_minutes_before"
        const val KEY_THEME = "theme_mode"
    }
}
