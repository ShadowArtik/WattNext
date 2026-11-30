package com.example.wattnext.network

import kotlinx.serialization.Serializable

// DTO для пошуку черги за адресою.
//
// Міста, вулиці та будинки YASNO повертає однаково — списком пар «номер + назва»:
//   [ { "id": 911, "value": "вул. Хрещатик" }, ... ]
// Тому для всіх трьох списків достатньо одного класу.
@Serializable
data class AddressItemDto(
    val id: Int,
    val value: String,
)

// Відповідь на запит черги для будинку: { "group": 20, "subgroup": 1 }  ->  черга "20.1"
@Serializable
data class GroupDto(
    val group: Int,
    val subgroup: Int,
)
