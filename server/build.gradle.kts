// Сервер WattNext — звичайна JVM-програма на Ktor. Від модуля shared не залежить
plugins {
    alias(libs.plugins.kotlinJvm)
    alias(libs.plugins.kotlinSerialization)  // @Serializable для JSON-позначок, як у застосунку
    application  // дає завдання run: запуск сервера через Gradle
}

application {
    // Клас із функцією main: файл Application.kt компілюється в клас ApplicationKt
    mainClass.set("com.example.wattnext.server.ApplicationKt")
}

dependencies {
    // Ktor Server: ядро (маршрути, запити, відповіді) і рушій Netty, що приймає HTTP-з'єднання
    implementation(libs.ktor.server.core)
    implementation(libs.ktor.server.netty)

    // JSON: Ktor сам перетворює тіло запиту на об'єкт і об'єкт на відповідь (та сама kotlinx.serialization)
    implementation(libs.ktor.server.contentNegotiation)
    implementation(libs.ktor.serialization.kotlinxJson)

    // JDBC-драйвер PostgreSQL: через нього сервер надсилає SQL-запити до бази в Docker
    implementation(libs.postgresql)

    // Журнал сервера (Ktor пише в нього через SLF4J): запуск, помилки
    implementation(libs.logback)

    // Тести: «сервер у пам'яті» без справжнього порту
    testImplementation(libs.ktor.server.testHost)
    testImplementation(libs.kotlin.testJunit)
}
