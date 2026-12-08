package com.example.wattnext.data

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.example.wattnext.db.WattNextDatabase
import java.io.File
import java.util.Properties

// ПК: база — звичайний файл у домашній папці користувача, наприклад C:\Users\<ім'я>\.wattnext\wattnext.db
actual class DatabaseDriverFactory {
    actual fun createDriver(): SqlDriver {
        val folder = File(System.getProperty("user.home"), ".wattnext")
        folder.mkdirs()  // створити папку, якщо її ще немає
        val file = File(folder, "wattnext.db")

        // Передаємо Schema: якщо файл новий, драйвер сам створить у ньому таблиці
        return JdbcSqliteDriver("jdbc:sqlite:${file.absolutePath}", Properties(), WattNextDatabase.Schema)
    }
}
