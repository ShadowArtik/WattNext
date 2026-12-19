package com.example.wattnext.data

import app.cash.sqldelight.db.SqlDriver
import com.example.wattnext.db.WattNextDatabase

// actual-реалізації: androidMain (Android) та jvmMain (ПК)
expect class DatabaseDriverFactory {
    fun createDriver(): SqlDriver
}

fun createDatabase(factory: DatabaseDriverFactory): WattNextDatabase =
    WattNextDatabase(factory.createDriver())
