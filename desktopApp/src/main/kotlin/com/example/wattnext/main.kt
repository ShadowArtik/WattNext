package com.example.wattnext

import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import com.example.wattnext.data.DatabaseDriverFactory

fun main() = application {
    Window(
        onCloseRequest = ::exitApplication,
        title = "WattNext",
    ) {
        // На ПК драйверу нічого не потрібно: файл бази лежить у домашній папці
        App(DatabaseDriverFactory())
    }
}
