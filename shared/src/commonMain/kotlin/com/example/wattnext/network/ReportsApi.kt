package com.example.wattnext.network

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType

// Клієнт нашого сервера позначок (модуль server)
class ReportsApi(
    private val client: HttpClient = createHttpClient(),
    private val baseUrl: String = serverBaseUrl,
) {
    // У відповідь сервер одразу повертає свіжі лічильники черги
    suspend fun send(report: ReportRequestDto): QueueReportsDto =
        client.post("$baseUrl/reports") {
            contentType(ContentType.Application.Json)
            setBody(report)
        }.body()

    suspend fun counts(operator: String, queue: String): QueueReportsDto =
        client.get("$baseUrl/reports/$operator/$queue").body()
}
