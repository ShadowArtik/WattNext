package com.example.wattnext.network

import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertTrue

// Справжні запити до YASNO (потрібен інтернет): проходимо весь ланцюжок «адреса -> черга»
class YasnoAddressLiveTest {

    private val api = YasnoApi()

    @Test
    fun findsQueueForKyivAddress() = runBlocking {
        // Київ: регіон 25, оператор 902, місто не потрібне (cityId = null)
        val street = api.searchStreets(regionId = 25, dsoId = 902, cityId = null, query = "Хрещатик")
            .first { it.value == "вул. Хрещатик" }
        val house = api.searchHouses(regionId = 25, dsoId = 902, cityId = null, streetId = street.id, query = "12")
            .first { it.value == "12" }
        val group = api.findGroup(regionId = 25, dsoId = 902, cityId = null, streetId = street.id, houseId = house.id)

        println("Київ, ${street.value}, ${house.value} -> черга ${group.group}.${group.subgroup}")
        assertTrue(group.group > 0)
    }

    @Test
    fun findsQueueForDniproAddress() = runBlocking {
        // Дніпропетровщина: регіон 3, оператор ДТЕК 301; тут спершу треба знайти місто
        val city = api.searchCities(regionId = 3, dsoId = 301, query = "Дніпро")
            .first { it.value == "м. Дніпро" }
        val street = api.searchStreets(regionId = 3, dsoId = 301, cityId = city.id, query = "Дмитра Яворницького")
            .first { it.value == "вул. Дмитра Яворницького" }
        val house = api.searchHouses(regionId = 3, dsoId = 301, cityId = city.id, streetId = street.id, query = "2/63")
            .first { it.value == "2/63" }
        val group = api.findGroup(regionId = 3, dsoId = 301, cityId = city.id, streetId = street.id, houseId = house.id)

        println("${city.value}, ${street.value}, ${house.value} -> черга ${group.group}.${group.subgroup}")
        assertTrue(group.group > 0)
    }
}
