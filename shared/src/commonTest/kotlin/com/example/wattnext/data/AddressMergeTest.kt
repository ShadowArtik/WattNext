package com.example.wattnext.data

import com.example.wattnext.network.AddressItemDto
import kotlin.test.Test
import kotlin.test.assertEquals

// Перевірка об'єднання підказок від двох операторів
class AddressMergeTest {

    @Test
    fun sameCityFromTwoOperatorsBecomesOneChoice() {
        val found = listOf(
            Operator.DNIPRO_DTEK to AddressItemDto(id = 6, value = "м. Дніпро"),
            Operator.DNIPRO_CEK to AddressItemDto(id = 6, value = "Дніпро"),
            Operator.DNIPRO_DTEK to AddressItemDto(id = 15, value = "м. Павлоград"),
        )

        val result = mergeByName(found)

        assertEquals(2, result.size)
        assertEquals("м. Дніпро", result[0].name)
        assertEquals(mapOf(Operator.DNIPRO_DTEK to 6, Operator.DNIPRO_CEK to 6), result[0].ids)
        assertEquals(mapOf(Operator.DNIPRO_DTEK to 15), result[1].ids)
    }
}
