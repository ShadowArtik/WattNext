package com.example.wattnext.network

import kotlinx.serialization.Serializable

// Міста, вулиці й будинки YASNO повертає однаково: [{ "id": 911, "value": "вул. Хрещатик" }, ...]
@Serializable
data class AddressItemDto(
    val id: Int,
    val value: String,
)

// { "group": 20, "subgroup": 1 } -> черга "20.1"
@Serializable
data class GroupDto(
    val group: Int,
    val subgroup: Int,
)
