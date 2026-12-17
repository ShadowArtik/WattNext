package com.example.wattnext.data

import android.content.Context

// Android: SharedPreferences — стандартне сховище налаштувань (невеликий XML-файл у папці застосунку)
actual class SettingsStorage(context: Context) {

    private val prefs = context.getSharedPreferences("wattnext_settings", Context.MODE_PRIVATE)

    actual fun loadReminders(): ReminderSettings {
        val default = ReminderSettings()
        return ReminderSettings(
            enabled = prefs.getBoolean(KEY_ENABLED, default.enabled),
            minutesBefore = prefs.getInt(KEY_MINUTES, default.minutesBefore),
        )
    }

    actual fun saveReminders(settings: ReminderSettings) {
        prefs.edit()
            .putBoolean(KEY_ENABLED, settings.enabled)
            .putInt(KEY_MINUTES, settings.minutesBefore)
            .apply()  // записує у фоні, не гальмуючи інтерфейс
    }

    // Тему зберігаємо як назву елемента enum: "SYSTEM", "LIGHT" або "DARK"
    actual fun loadThemeMode(): ThemeMode = themeModeFromName(prefs.getString(KEY_THEME, null))

    actual fun saveThemeMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME, mode.name).apply()
    }

    private companion object {
        const val KEY_ENABLED = "reminders_enabled"
        const val KEY_MINUTES = "reminders_minutes_before"
        const val KEY_THEME = "theme_mode"
    }
}
