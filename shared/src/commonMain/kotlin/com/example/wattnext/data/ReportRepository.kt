package com.example.wattnext.data

import com.example.wattnext.network.QueueReportsDto
import com.example.wattnext.network.ReportRequestDto
import com.example.wattnext.network.ReportsApi
import kotlin.coroutines.cancellation.CancellationException

// Кількість позначок черги за останню годину
data class QueueReports(
    val withLight: Int,
    val withoutLight: Int,
)

// counts = null — сервер недоступний; pending — позначки, що чекають на надсилання
data class ReportsState(
    val counts: QueueReports?,
    val pending: Int,
)

// Позначки «Є / Немає світла»: спершу зберігаються в локальній черзі, потім надсилаються на сервер,
// тож без інтернету не губляться
class ReportRepository(
    private val api: ReportsApi,
    private val queue: ReportQueue,
) {
    private var lastReportMillis: Long? = null

    // Захист від накручування: одна позначка на COOLDOWN_MILLIS (лише в межах запуску застосунку)
    fun cooldownLeftMillis(nowMillis: Long = currentMillis()): Long {
        val last = lastReportMillis ?: return 0
        return (last + COOLDOWN_MILLIS - nowMillis).coerceAtLeast(0)
    }

    suspend fun report(address: UserAddress, hasLight: Boolean, nowMillis: Long = currentMillis()): ReportsState {
        if (cooldownLeftMillis(nowMillis) == 0L) {
            queue.add(address, hasLight, nowMillis)
            lastReportMillis = nowMillis
        }
        return refresh(address, nowMillis)
    }

    suspend fun refresh(address: UserAddress, nowMillis: Long = currentMillis()): ReportsState {
        val serverReachable = sendPending(nowMillis)
        val counts = if (serverReachable) loadCounts(address) else null
        return ReportsState(counts = counts, pending = queue.all().size)
    }

    // Від найстарішої до найновішої; false — сервер недоступний. Викликається також із фонового завдання
    suspend fun sendPending(nowMillis: Long = currentMillis()): Boolean {
        // Стара позначка вже не описує поточний стан, а сервер записав би її як свіжу
        queue.removeOlderThan(nowMillis - MAX_AGE_MILLIS)

        for (report in queue.all()) {
            try {
                api.send(ReportRequestDto(report.operator.name, report.queue, report.hasLight))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                return false
            }
            queue.remove(report.id)  // лише після успішного надсилання
        }
        return true
    }

    private suspend fun loadCounts(address: UserAddress): QueueReports? =
        try {
            api.counts(address.operator.name, address.queue).toModel()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }

    companion object {
        private const val MAX_AGE_MILLIS = 60 * 60 * 1000L  // те саме вікно, що рахує сервер
        const val COOLDOWN_MILLIS = 5 * 60 * 1000L
    }
}

internal fun QueueReportsDto.toModel() = QueueReports(withLight = withLight, withoutLight = withoutLight)
