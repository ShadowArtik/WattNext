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

val yasnoJson = Json { ignoreUnknownKeys = true }

fun createHttpClient(): HttpClient = HttpClient(CIO) {
    // Відповідь 4xx/5xx одразу кидає виняток
    expectSuccess = true

    install(HttpTimeout) {
        connectTimeoutMillis = 10_000
        requestTimeoutMillis = 15_000
    }

    install(ContentNegotiation) {
        json(yasnoJson)
    }
}

class YasnoApi(
    private val client: HttpClient = createHttpClient(),
) {
    // Ключ — номер черги, наприклад "20.1"
    suspend fun loadSchedules(regionId: Int, dsoId: Int): Map<String, GroupScheduleDto> =
        client.get("$BASE_URL/regions/$regionId/dsos/$dsoId/planned-outages").body()

    // Пошук: місто -> вулиця -> будинок -> черга. cityId = null (Київ) у URL не додається
    suspend fun searchCities(regionId: Int, dsoId: Int, query: String): List<AddressItemDto> =
        client.get("$ADDRESS_URL/cities") {
            parameter("regionId", regionId)
            parameter("dsoId", dsoId)
            parameter("query", query)
        }.body()

    suspend fun searchStreets(regionId: Int, dsoId: Int, cityId: Int?, query: String): List<AddressItemDto> =
        client.get("$ADDRESS_URL/streets") {
            parameter("regionId", regionId)
            parameter("dsoId", dsoId)
            parameter("cityId", cityId)
            parameter("query", query)
        }.body()

    suspend fun searchHouses(regionId: Int, dsoId: Int, cityId: Int?, streetId: Int, query: String): List<AddressItemDto> =
        client.get("$ADDRESS_URL/houses") {
            parameter("regionId", regionId)
            parameter("dsoId", dsoId)
            parameter("cityId", cityId)
            parameter("streetId", streetId)
            parameter("query", query)
        }.body()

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
