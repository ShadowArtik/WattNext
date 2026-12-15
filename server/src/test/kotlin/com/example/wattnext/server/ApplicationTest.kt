package com.example.wattnext.server

import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.server.testing.testApplication
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

// Сховище в пам'яті замість PostgreSQL: тести маршрутів не залежать від Docker
private class FakeReportStorage : ReportStorage {
    val reports = mutableListOf<ReportRequest>()

    override suspend fun add(report: ReportRequest) {
        reports += report
    }

    override suspend fun lastHour(operator: String, queue: String): QueueReports {
        val ofQueue = reports.filter { it.operator == operator && it.queue == queue }
        return QueueReports(withLight = ofQueue.count { it.hasLight }, withoutLight = ofQueue.count { !it.hasLight })
    }
}

// Перевірка сервера «у пам'яті»: testApplication запускає module() без справжнього порту й мережі
class ApplicationTest {

    private val storage = FakeReportStorage()

    @Test
    fun rootSaysServerWorks() = testApplication {
        application { module(storage) }

        val response = client.get("/")

        assertEquals(HttpStatusCode.OK, response.status)
        assertEquals("WattNext server працює", response.bodyAsText())
    }

    @Test
    fun unknownPathIsNotFound() = testApplication {
        application { module(storage) }
        assertEquals(HttpStatusCode.NotFound, client.get("/nothing").status)
    }

    @Test
    fun postedReportIsSavedAndCounted() = testApplication {
        application { module(storage) }
        storage.add(ReportRequest("KYIV", "20.1", hasLight = true))

        val response = client.post("/reports") {
            contentType(ContentType.Application.Json)
            setBody("""{"operator":"KYIV","queue":"20.1","hasLight":false}""")
        }

        assertEquals(HttpStatusCode.Created, response.status)
        assertEquals(QueueReports(withLight = 1, withoutLight = 1), Json.decodeFromString<QueueReports>(response.bodyAsText()))
        assertEquals(2, storage.reports.size)
    }

    @Test
    fun countsAreReturnedForQueue() = testApplication {
        application { module(storage) }
        storage.add(ReportRequest("KYIV", "20.1", hasLight = false))
        storage.add(ReportRequest("KYIV", "21.1", hasLight = false))  // інша черга — не рахується

        val response = client.get("/reports/KYIV/20.1")

        assertEquals(HttpStatusCode.OK, response.status)
        assertEquals(QueueReports(withLight = 0, withoutLight = 1), Json.decodeFromString<QueueReports>(response.bodyAsText()))
    }

    @Test
    fun invalidQueueIsRejected() = testApplication {
        application { module(storage) }

        val response = client.post("/reports") {
            contentType(ContentType.Application.Json)
            setBody("""{"operator":"KYIV","queue":"'; DROP TABLE reports; --","hasLight":true}""")
        }

        assertEquals(HttpStatusCode.BadRequest, response.status)
        assertEquals(0, storage.reports.size)
    }

    @Test
    fun brokenJsonIsRejected() = testApplication {
        application { module(storage) }

        val response = client.post("/reports") {
            contentType(ContentType.Application.Json)
            setBody("""{"operator":"KYIV"}""")  // немає queue і hasLight
        }

        assertEquals(HttpStatusCode.BadRequest, response.status)
    }
}
