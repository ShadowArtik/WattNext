package com.example.wattnext.network

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType

// Клієнт нашого сервера позначок «Є / Немає світла» (модуль server).
// Такий самий, як YasnoApi: лише запити, без логіки; той самий HTTP-клієнт Ktor
class ReportsApi(
    private val client: HttpClient = createHttpClient(),
    private val baseUrl: String = serverBaseUrl,
) {
    // POST /reports — надіслати позначку. У відповідь сервер одразу повертає свіжі лічильники черги
    suspend fun send(report: ReportRequestDto): QueueReportsDto =
        client.post("$baseUrl/reports") {
            contentType(ContentType.Application.Json)  // повідомляємо серверу, що тіло — JSON
            setBody(report)                            // ContentNegotiation перетворить об'єкт на JSON
        }.body()

    // GET /reports/KYIV/20.1 — скільки позначок у черги за останню годину
    suspend fun counts(operator: String, queue: String): QueueReportsDto =
        client.get("$baseUrl/reports/$operator/$queue").body()
}
