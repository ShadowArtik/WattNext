package com.example.wattnext.data

import com.example.wattnext.network.AddressItemDto
import com.example.wattnext.network.YasnoApi

// Пункт у списку підказок: місто, вулиця або будинок.
// Той самий пункт може бути в обох операторів Дніпропетровщини, і в кожного свій id,
// тому зберігаємо словник «оператор -> id».
data class AddressChoice(
    val name: String,
    val ids: Map<Operator, Int>,
)

// Результат пошуку: оператор, у якого знайшовся будинок, і черга цього будинку
data class FoundQueue(
    val operator: Operator,
    val queue: String,
)

// Репозиторій пошуку черги за адресою.
// Оператора користувач не обирає: шукаємо в усіх операторів регіону, і той, у кого знайшлася адреса, — його.
class AddressRepository(
    private val api: YasnoApi = YasnoApi(),
) {
    // Міста (потрібні лише для Дніпропетровщини)
    suspend fun searchCities(operators: List<Operator>, query: String): List<AddressChoice> {
        val found = operators.flatMap { op ->
            api.searchCities(op.regionId, op.dsoId, query).map { item -> op to item }
        }
        return mergeByName(found)
    }

    // Вулиці. Для Києва city = null — шукаємо в переданих операторів.
    // Для Дніпропетровщини — лише в тих операторів, у яких знайшлося вибране місто
    suspend fun searchStreets(operators: List<Operator>, city: AddressChoice?, query: String): List<AddressChoice> {
        val searchIn = city?.ids?.keys ?: operators
        val found = searchIn.flatMap { op ->
            api.searchStreets(op.regionId, op.dsoId, city?.ids?.get(op), query).map { item -> op to item }
        }
        return mergeByName(found)
    }

    // Будинки — лише в тих операторів, у яких знайшлася вибрана вулиця
    suspend fun searchHouses(city: AddressChoice?, street: AddressChoice, query: String): List<AddressChoice> {
        val found = street.ids.flatMap { (op, streetId) ->
            api.searchHouses(op.regionId, op.dsoId, city?.ids?.get(op), streetId, query).map { item -> op to item }
        }
        return mergeByName(found)
    }

    // Черга будинку. Оператор користувача — той, у якого знайшовся будинок
    suspend fun findQueue(city: AddressChoice?, street: AddressChoice, house: AddressChoice): FoundQueue {
        val (op, houseId) = house.ids.entries.first()
        val group = api.findGroup(op.regionId, op.dsoId, city?.ids?.get(op), street.ids.getValue(op), houseId)
        return FoundQueue(operator = op, queue = "${group.group}.${group.subgroup}")
    }
}

// Об'єднує однакові назви від різних операторів в один пункт списку.
// Назви порівнюємо без "м. " і без різниці між великими й малими літерами:
// у ДТЕК місто називається "м. Дніпро", а в ЦЕК — просто "Дніпро".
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
