package com.example.wattnext

import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import com.example.wattnext.data.DatabaseDriverFactory
import com.example.wattnext.data.SettingsStorage
import com.example.wattnext.reminders.ReminderScheduler

fun main() = application {
    Window(
        onCloseRequest = ::exitApplication,
        title = "WattNext",
    ) {
        // На ПК нічого передавати не треба: файли бази й налаштувань лежать у домашній папці
        App(DatabaseDriverFactory(), SettingsStorage(), ReminderScheduler())
    }
}
