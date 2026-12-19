package com.example.wattnext.data

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.example.wattnext.db.WattNextDatabase
import java.io.File
import java.util.Properties

// ПК: база — файл C:\Users\<ім'я>\.wattnext\wattnext.db
actual class DatabaseDriverFactory {
    actual fun createDriver(): SqlDriver {
        val folder = File(System.getProperty("user.home"), ".wattnext")
        folder.mkdirs()
        val file = File(folder, "wattnext.db")

        // Для нового файлу драйвер сам створить таблиці за Schema
        return JdbcSqliteDriver("jdbc:sqlite:${file.absolutePath}", Properties(), WattNextDatabase.Schema)
    }
}
