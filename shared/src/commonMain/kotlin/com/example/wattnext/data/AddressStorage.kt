package com.example.wattnext.data

import com.example.wattnext.db.WattNextDatabase

// Збереження адреси користувача в локальній базі.
// Перетворює рядок таблиці savedAddress <-> модель UserAddress, тож решта застосунку про SQL не знає
class AddressStorage(database: WattNextDatabase) {

    // Згенеровані SQLDelight функції запитів із файлу SavedAddress.sq
    private val queries = database.savedAddressQueries

    // Прочитати збережену адресу; null — адресу ще ні разу не зберігали
    fun load(): UserAddress? {
        val row = queries.selectAddress().executeAsOneOrNull() ?: return null
        val operator = Operator.entries.firstOrNull { it.name == row.operatorName } ?: return null
        return UserAddress(operator = operator, queue = row.queue, details = row.details)
    }

    // Зберегти адресу (попередня замінюється)
    fun save(address: UserAddress) {
        queries.saveAddress(
            operatorName = address.operator.name,
            queue = address.queue,
            details = address.details,
        )
    }
}
