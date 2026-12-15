package com.example.wattnext.network

import kotlinx.serialization.Serializable

// Формат JSON нашого сервера (модуль server, файл Reports.kt): поля мають збігатися з обох боків

// Позначка, яку застосунок надсилає: {"operator":"KYIV","queue":"20.1","hasLight":false}
@Serializable
data class ReportRequestDto(
    val operator: String,
    val queue: String,
    val hasLight: Boolean,
)

// Відповідь сервера: скільки позначок «Є світло» і «Немає світла» у черги за останню годину
@Serializable
data class QueueReportsDto(
    val withLight: Int,
    val withoutLight: Int,
)
