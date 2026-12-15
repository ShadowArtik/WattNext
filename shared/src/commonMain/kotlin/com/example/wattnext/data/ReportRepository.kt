package com.example.wattnext.data

import com.example.wattnext.network.QueueReportsDto
import com.example.wattnext.network.ReportRequestDto
import com.example.wattnext.network.ReportsApi
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

// Скільки людей черги за останню годину повідомили «Є світло» і «Немає світла»
data class QueueReports(
    val withLight: Int,
    val withoutLight: Int,
)

// Що показати на екрані: лічильники (null — сервер зараз недоступний) і скільки позначок ще чекає на надсилання
data class ReportsState(
    val counts: QueueReports?,
    val pending: Int,
)

// Репозиторій позначок «Є / Немає світла»: поєднує локальну чергу (ReportQueue) і наш сервер (ReportsApi).
// Правило: позначка спершу зберігається локально, потім надсилається — тож без інтернету вона не губиться
class ReportRepository(
    private val api: ReportsApi,
    private val queue: ReportQueue,
) {
    // Коли користувач востаннє надіслав позначку (у цьому запуску застосунку); null — ще не надсилав
    private var lastReportMillis: Long? = null

    // Скільки ще чекати до наступної позначки; 0 — можна надсилати.
    // Обмеження: не частіше ніж раз на COOLDOWN_MILLIS, щоб одна людина не «накручувала» лічильники
    fun cooldownLeftMillis(nowMillis: Long = currentMillis()): Long {
        val last = lastReportMillis ?: return 0
        return (last + COOLDOWN_MILLIS - nowMillis).coerceAtLeast(0)
    }

    // Користувач натиснув кнопку: кладемо позначку в чергу, потім пробуємо надіслати все, що чекає.
    // Якщо обмеження ще діє — нову позначку не додаємо, лише оновлюємо дані
    suspend fun report(address: UserAddress, hasLight: Boolean, nowMillis: Long = currentMillis()): ReportsState {
        if (cooldownLeftMillis(nowMillis) == 0L) {
            queue.add(address, hasLight, nowMillis)
            lastReportMillis = nowMillis
        }
        return refresh(address, nowMillis)
    }

    // Дослати чергу й отримати свіжі лічильники черги користувача (відкриття екрана, кнопка «Оновити»)
    suspend fun refresh(address: UserAddress, nowMillis: Long = currentMillis()): ReportsState {
        val serverReachable = sendPending(nowMillis)
        val counts = if (serverReachable) loadCounts(address) else null
        return ReportsState(counts = counts, pending = queue.all().size)
    }

    // Надіслати позначки з черги, від найстарішої. Повертає false, якщо сервер недоступний (решта чекає наступної спроби).
    // Викликає й фонове завдання, тож позначки доходять, навіть якщо застосунок більше не відкривали
    suspend fun sendPending(nowMillis: Long = currentMillis()): Boolean {
        // Позначки старші за годину вже не описують поточний стан: сервер вважав би їх свіжими — викидаємо
        queue.removeOlderThan(nowMillis - MAX_AGE_MILLIS)

        for (report in queue.all()) {
            try {
                api.send(ReportRequestDto(report.operator.name, report.queue, report.hasLight))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                return false  // немає мережі або сервер вимкнено — зупиняємось, позначки лишаються в черзі
            }
            queue.remove(report.id)  // видаляємо лише після успішного надсилання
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
        private const val MAX_AGE_MILLIS = 60 * 60 * 1000L  // 1 година — те саме вікно, що рахує сервер
        const val COOLDOWN_MILLIS = 5 * 60 * 1000L          // 5 хвилин між позначками
    }
}

internal fun QueueReportsDto.toModel() = QueueReports(withLight = withLight, withoutLight = withoutLight)

@OptIn(ExperimentalTime::class)
private fun currentMillis(): Long = Clock.System.now().toEpochMilliseconds()
