    package com.example.wattnext.data

import android.content.Context
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import com.example.wattnext.db.WattNextDatabase

// Android: базу відкриває вбудований у систему SQLite.
// Context потрібен, щоб Android знав, у якій папці застосунку зберігати файл бази
actual class DatabaseDriverFactory(private val context: Context) {
    actual fun createDriver(): SqlDriver =
        AndroidSqliteDriver(WattNextDatabase.Schema, context, "wattnext.db")
}
