package com.example.wattnext.data

import java.io.File
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

// Перевірка сховища налаштувань на тимчасовому файлі (справжній ~/.wattnext/settings.properties не чіпаємо)
class SettingsStorageTest {

    private val file = File(System.getProperty("java.io.tmpdir"), "wattnext-test-settings.properties")

    @AfterTest
    fun cleanUp() {
        file.delete()
    }

    @Test
    fun defaultsWhenNothingSaved() {
        file.delete()
        assertEquals(ReminderSettings(enabled = false, minutesBefore = 30), SettingsStorage(file).loadReminders())
    }

    @Test
    fun savedSettingsSurviveRestart() {
        SettingsStorage(file).saveReminders(ReminderSettings(enabled = true, minutesBefore = 60))

        // Новий об'єкт — ніби застосунок запустили заново
        assertEquals(ReminderSettings(enabled = true, minutesBefore = 60), SettingsStorage(file).loadReminders())
    }

    @Test
    fun themeIsSystemByDefault() {
        file.delete()
        assertEquals(ThemeMode.SYSTEM, SettingsStorage(file).loadThemeMode())
    }

    @Test
    fun themeAndRemindersDoNotOverwriteEachOther() {
        val storage = SettingsStorage(file)
        storage.saveThemeMode(ThemeMode.DARK)
        storage.saveReminders(ReminderSettings(enabled = true, minutesBefore = 15))

        // Після збереження нагадувань тема має лишитися, і навпаки
        val restarted = SettingsStorage(file)
        assertEquals(ThemeMode.DARK, restarted.loadThemeMode())
        assertEquals(ReminderSettings(enabled = true, minutesBefore = 15), restarted.loadReminders())
    }
}
