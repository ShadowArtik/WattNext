package com.example.wattnext.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.example.wattnext.db.WattNextDatabase
import com.example.wattnext.network.ReportsApi
import com.example.wattnext.network.yasnoJson
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.runBlocking
import java.io.IOException
import java.util.Properties
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

// Перевірка репозиторію позначок: справжня SQLite у пам'яті + «несправжній сервер» MockEngine замість мережі
class ReportRepositoryTest {

    private val database = WattNextDatabase(
        JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, Properties(), WattNextDatabase.Schema)
    )
    private val queue = ReportQueue(database)

    private val kyiv = UserAddress(operator = Operator.KYIV, queue = "20.1")

    // Що «бачив» несправжній сервер і чи він зараз «увімкнений»
    private var serverUp = true
    private val received = mutableListOf<String>()

    private val mockEngine = MockEngine { request ->
        if (!serverUp) throw IOException("Сервер недоступний")
        received += "${request.method.value} ${request.url.encodedPath} ${(request.body as? TextContent)?.text.orEmpty()}".trim()
        respond(
            content = """{"withLight":1,"withoutLight":2}""",
            status = HttpStatusCode.OK,
            headers = headersOf(HttpHeaders.ContentType, "application/json"),
        )
    }

    // Клієнт з тими ж налаштуваннями, що createHttpClient(), але з MockEngine замість справжньої мережі
    private val client = HttpClient(mockEngine) {
        expectSuccess = true
        install(ContentNegotiation) { json(yasnoJson) }
    }
    private val repository = ReportRepository(ReportsApi(client, baseUrl = "http://server"), queue)

    private val hour = 60 * 60 * 1000L

    @Test
    fun reportIsSentAndCountsReturned() = runBlocking {
        val state = repository.report(kyiv, hasLight = false, nowMillis = 10 * hour)

        assertEquals(ReportsState(counts = QueueReports(1, 2), pending = 0), state)
        assertEquals(
            listOf(
                """POST /reports {"operator":"KYIV","queue":"20.1","hasLight":false}""",
                "GET /reports/KYIV/20.1",
            ),
            received,
        )
    }

    @Test
    fun withoutServerReportWaitsAndIsSentLater() = runBlocking {
        serverUp = false
        val offline = repository.report(kyiv, hasLight = false, nowMillis = 10 * hour)

        // Позначка не загубилась: лежить у черзі, лічильників немає
        assertEquals(ReportsState(counts = null, pending = 1), offline)

        serverUp = true
        val online = repository.refresh(kyiv, nowMillis = 10 * hour + 60_000)

        // Сервер з'явився — позначку дослано, черга порожня
        assertEquals(ReportsState(counts = QueueReports(1, 2), pending = 0), online)
        assertEquals(1, received.count { it.startsWith("POST") })
    }

    @Test
    fun reportsOlderThanHourAreDropped() = runBlocking {
        serverUp = false
        repository.report(kyiv, hasLight = false, nowMillis = 10 * hour)

        serverUp = true
        val state = repository.refresh(kyiv, nowMillis = 12 * hour)  // минуло 2 години

        // Стара позначка не надіслана, а викинута
        assertEquals(0, state.pending)
        assertEquals(0, received.count { it.startsWith("POST") })
    }

    @Test
    fun secondReportWithinCooldownIsIgnored() = runBlocking {
        val start = 10 * hour
        repository.report(kyiv, hasLight = false, nowMillis = start)

        // Через хвилину: ще діє обмеження — повторна позначка не надсилається
        assertEquals(4 * 60_000L, repository.cooldownLeftMillis(nowMillis = start + 60_000))
        repository.report(kyiv, hasLight = true, nowMillis = start + 60_000)
        assertEquals(1, received.count { it.startsWith("POST") })

        // Через 5 хвилин — знову можна
        assertEquals(0L, repository.cooldownLeftMillis(nowMillis = start + ReportRepository.COOLDOWN_MILLIS))
        repository.report(kyiv, hasLight = true, nowMillis = start + ReportRepository.COOLDOWN_MILLIS)
        assertEquals(2, received.count { it.startsWith("POST") })
    }

    @Test
    fun countsAreNullWhenServerIsDown() = runBlocking {
        serverUp = false
        assertNull(repository.refresh(kyiv, nowMillis = 10 * hour).counts)
    }
}
