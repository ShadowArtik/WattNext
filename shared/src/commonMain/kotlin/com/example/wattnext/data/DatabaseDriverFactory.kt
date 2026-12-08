package com.example.wattnext.data

import app.cash.sqldelight.db.SqlDriver
import com.example.wattnext.db.WattNextDatabase

// Фабрика драйвера бази даних.
// expect — «обіцянка»: у спільному коді лише оголошуємо, що такий клас буде.
// Справжню реалізацію (actual) кожна платформа пише сама: Android — в androidMain, ПК — у jvmMain.
expect class DatabaseDriverFactory {
    fun createDriver(): SqlDriver
}

// Створення бази з драйвера — однаково для всіх платформ
fun createDatabase(factory: DatabaseDriverFactory): WattNextDatabase =
    WattNextDatabase(factory.createDriver())
