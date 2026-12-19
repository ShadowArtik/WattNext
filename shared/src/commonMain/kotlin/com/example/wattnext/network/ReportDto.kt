package com.example.wattnext.network

import kotlinx.serialization.Serializable

// Поля мають збігатися з сервером (модуль server, Reports.kt)

@Serializable
data class ReportRequestDto(
    val operator: String,
    val queue: String,
    val hasLight: Boolean,
)

// Позначки черги за останню годину
@Serializable
data class QueueReportsDto(
    val withLight: Int,
    val withoutLight: Int,
)
