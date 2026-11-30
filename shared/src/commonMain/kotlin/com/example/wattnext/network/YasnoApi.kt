package com.example.wattnext.network

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

// Налаштування розбору JSON: поля, яких немає в наших DTO, просто пропускаємо
val yasnoJson = Json { ignoreUnknownKeys = true }

// Створення HTTP-клієнта Ktor з потрібними плагінами
fun createHttpClient(): HttpClient = HttpClient(CIO) {
    // Відповідь з кодом помилки (404, 500 тощо) одразу кидає виняток
    expectSuccess = true

    // Обмеження часу: якщо сервер не відповідає — не чекаємо вічно
    install(HttpTimeout) {
        connectTimeoutMillis = 10_000
        requestTimeoutMillis = 15_000
    }

    // Автоматичне перетворення JSON-відповіді у DTO
    install(ContentNegotiation) {
        json(yasnoJson)
    }
}

// Клієнт API YASNO: лише запити до сервера, без жодної логіки екранів
class YasnoApi(
    private val client: HttpClient = createHttpClient(),
) {
    // Графіки всіх черг регіону. Результат — словник "номер черги" -> графік
    suspend fun loadSchedules(regionId: Int, dsoId: Int): Map<String, GroupScheduleDto> =
        client.get("$BASE_URL/regions/$regionId/dsos/$dsoId/planned-outages").body()

    // ---- Пошук черги за адресою: місто -> вулиця -> будинок -> черга ----
    // cityId потрібен лише для Дніпропетровщини; для Києва передаємо null, і параметр не додається в URL

    // Міста (населені пункти), назва яких містить query
    suspend fun searchCities(regionId: Int, dsoId: Int, query: String): List<AddressItemDto> =
        client.get("$ADDRESS_URL/cities") {
            parameter("regionId", regionId)
            parameter("dsoId", dsoId)
            parameter("query", query)
        }.body()

    // Вулиці, назва яких містить query
    suspend fun searchStreets(regionId: Int, dsoId: Int, cityId: Int?, query: String): List<AddressItemDto> =
        client.get("$ADDRESS_URL/streets") {
            parameter("regionId", regionId)
            parameter("dsoId", dsoId)
            parameter("cityId", cityId)
            parameter("query", query)
        }.body()

    // Будинки на вулиці, номер яких містить query
    suspend fun searchHouses(regionId: Int, dsoId: Int, cityId: Int?, streetId: Int, query: String): List<AddressItemDto> =
        client.get("$ADDRESS_URL/houses") {
            parameter("regionId", regionId)
            parameter("dsoId", dsoId)
            parameter("cityId", cityId)
            parameter("streetId", streetId)
            parameter("query", query)
        }.body()

    // Черга конкретного будинку
    suspend fun findGroup(regionId: Int, dsoId: Int, cityId: Int?, streetId: Int, houseId: Int): GroupDto =
        client.get("$ADDRESS_URL/group") {
            parameter("regionId", regionId)
            parameter("dsoId", dsoId)
            parameter("cityId", cityId)
            parameter("streetId", streetId)
            parameter("houseId", houseId)
        }.body()

    private companion object {
        const val BASE_URL = "https://app.yasno.ua/api/blackout-service/public/shutdowns"
        const val ADDRESS_URL = "$BASE_URL/addresses/v2"
    }
}
