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

// host 127.0.0.1 — доступ лише з цього комп'ютера (емулятор Android бачить його як 10.0.2.2)
fun main() {
    // UTC: інакше JDBC передає базі пояс Windows "Europe/Kiev", який PostgreSQL 18 не приймає
    TimeZone.setDefault(TimeZone.getTimeZone("UTC"))

    val database = Database()
    try {
        database.createTables()
        log.info("PostgreSQL підключено (${database.url}), таблиця reports готова")
    } catch (e: SQLException) {
        // SQLSTATE класу "08" — помилки з'єднання: база не запущена або недоступна
        if (e.sqlState?.startsWith("08") == true) {
            log.error("PostgreSQL недоступний (${database.url}). Запустіть базу: docker compose up -d")
        } else {
            log.error("Помилка PostgreSQL: ${e.message}")
        }
        return
    }

    val storage = PostgresReportStorage(database)
    embeddedServer(Netty, port = 8080, host = "127.0.0.1") { module(storage) }
        .start(wait = true)
}

// storage — параметр, щоб тест міг підставити сховище в пам'яті замість PostgreSQL
fun Application.module(storage: ReportStorage) {
    install(ContentNegotiation) {
        json()
    }

    routing {
        get("/") {
            call.respondText("WattNext server працює")
        }

        // У відповідь — свіжі лічильники черги, щоб застосунок одразу їх показав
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
