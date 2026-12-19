package com.example.wattnext.data

import com.example.wattnext.db.WattNextDatabase

class AddressStorage(database: WattNextDatabase) {

    private val queries = database.savedAddressQueries

    fun load(): UserAddress? {
        val row = queries.selectAddress().executeAsOneOrNull() ?: return null
        val operator = Operator.entries.firstOrNull { it.name == row.operatorName } ?: return null
        return UserAddress(operator = operator, queue = row.queue, details = row.details)
    }

    // Попередня адреса замінюється
    fun save(address: UserAddress) {
        queries.saveAddress(
            operatorName = address.operator.name,
            queue = address.queue,
            details = address.details,
        )
    }
}
