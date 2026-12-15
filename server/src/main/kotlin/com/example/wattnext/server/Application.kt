package com.example.wattnext.server

import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.Application
import io.ktor.server.application.install
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.response.respondText
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.routing
import org.slf4j.LoggerFactory
import java.sql.SQLException
import java.util.TimeZone

private val log = LoggerFactory.getLogger("WattNext")

// Точка входу сервера: підключається до бази, потім запускає HTTP-сервер на порту 8080.
// host = "127.0.0.1" — доступ лише з цього комп'ютера (емулятор Android теж бачить його за адресою 10.0.2.2)
fun main() {
    // Сервер працює в UTC — єдиний час незалежно від налаштувань комп'ютера.
    // Інакше JDBC передає базі пояс Windows зі старою назвою "Europe/Kiev", яку PostgreSQL 18 не приймає
    TimeZone.setDefault(TimeZone.getTimeZone("UTC"))

    val database = Database()
    try {
        database.createTables()
        log.info("PostgreSQL підключено (${database.url}), таблиця reports готова")
    } catch (e: SQLException) {
        // Без бази сервер не має сенсу: пояснюємо причину й не запускаємось.
        // Коди SQLSTATE класу "08" — помилки з'єднання: база не запущена або недоступна
        if (e.sqlState?.startsWith("08") == true) {
            log.error("PostgreSQL недоступний (${database.url}). Запустіть базу: docker compose up -d")
        } else {
            log.error("Помилка PostgreSQL: ${e.message}")
        }
        return
    }

    val storage = PostgresReportStorage(database)
    embeddedServer(Netty, port = 8080, host = "127.0.0.1") { module(storage) }
        .start(wait = true)  // wait = true — програма працює, доки сервер не зупинять
}

// Налаштування сервера: формат JSON і маршрути.
// storage передається параметром, щоб тест міг підставити сховище в пам'яті замість PostgreSQL
fun Application.module(storage: ReportStorage) {
    // ContentNegotiation: тіло запиту JSON -> об'єкт (receive) і об'єкт -> JSON у відповіді (respond)
    install(ContentNegotiation) {
        json()
    }

    routing {
        // GET http://127.0.0.1:8080/ — перевірка, що сервер працює
        get("/") {
            call.respondText("WattNext server працює")
        }

        // POST /reports — прийняти позначку «Є / Немає світла».
        // У відповідь — свіжа кількість позначок цієї черги, щоб застосунок одразу її показав
        post("/reports") {
            val report = call.receive<ReportRequest>()  // некоректний JSON -> Ktor сам відповість 400
            if (!report.isValid()) {
                call.respond(HttpStatusCode.BadRequest, "Некоректний оператор або черга")
                return@post
            }
            storage.add(report)
            log.info("Позначка: ${report.operator} ${report.queue} — ${if (report.hasLight) "є світло" else "немає світла"}")
            call.respond(HttpStatusCode.Created, storage.lastHour(report.operator, report.queue))
        }

        // GET /reports/KYIV/20.1 — скільки позначок у черги за останню годину
        get("/reports/{operator}/{queue}") {
            val operator = call.parameters["operator"].orEmpty()
            val queue = call.parameters["queue"].orEmpty()
            if (!ReportRequest(operator, queue, hasLight = true).isValid()) {
                call.respond(HttpStatusCode.BadRequest, "Некоректний оператор або черга")
                return@get
            }
            call.respond(storage.lastHour(operator, queue))
        }
    }
}
