package com.example.wattnext.data

import com.example.wattnext.network.AddressItemDto
import com.example.wattnext.network.YasnoApi

// Пункт підказки (місто/вулиця/будинок): у двох операторів Дніпропетровщини в нього різні id
data class AddressChoice(
    val name: String,
    val ids: Map<Operator, Int>,
)

data class FoundQueue(
    val operator: Operator,
    val queue: String,
)

// Оператора користувач не обирає: шукаємо в усіх операторів регіону
class AddressRepository(
    private val api: YasnoApi = YasnoApi(),
) {
    // Міста потрібні лише для Дніпропетровщини
    suspend fun searchCities(operators: List<Operator>, query: String): List<AddressChoice> {
        val found = operators.flatMap { op ->
            api.searchCities(op.regionId, op.dsoId, query).map { item -> op to item }
        }
        return mergeByName(found)
    }

    // city = null для Києва; інакше шукаємо лише в операторів, де знайшлося місто
    suspend fun searchStreets(operators: List<Operator>, city: AddressChoice?, query: String): List<AddressChoice> {
        val searchIn = city?.ids?.keys ?: operators
        val found = searchIn.flatMap { op ->
            api.searchStreets(op.regionId, op.dsoId, city?.ids?.get(op), query).map { item -> op to item }
        }
        return mergeByName(found)
    }

    suspend fun searchHouses(city: AddressChoice?, street: AddressChoice, query: String): List<AddressChoice> {
        val found = street.ids.flatMap { (op, streetId) ->
            api.searchHouses(op.regionId, op.dsoId, city?.ids?.get(op), streetId, query).map { item -> op to item }
        }
        return mergeByName(found)
    }

    // Оператор користувача — той, у якого знайшовся будинок
    suspend fun findQueue(city: AddressChoice?, street: AddressChoice, house: AddressChoice): FoundQueue {
        val (op, houseId) = house.ids.entries.first()
        val group = api.findGroup(op.regionId, op.dsoId, city?.ids?.get(op), street.ids.getValue(op), houseId)
        return FoundQueue(operator = op, queue = "${group.group}.${group.subgroup}")
    }
}

// У ДТЕК місто "м. Дніпро", а в ЦЕК — "Дніпро", тому порівнюємо без префікса й регістру
internal fun mergeByName(found: List<Pair<Operator, AddressItemDto>>): List<AddressChoice> =
    found
        .groupBy { (_, item) -> item.value.removePrefix("м. ").lowercase() }
        .values
        .map { sameName ->
            AddressChoice(
                name = sameName.first().second.value,
                ids = sameName.associate { (op, item) -> op to item.id },
            )
        }
