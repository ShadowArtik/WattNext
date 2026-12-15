package com.example.wattnext.reminders

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.wattnext.data.AddressStorage
import com.example.wattnext.data.DatabaseDriverFactory
import com.example.wattnext.data.FakeData
import com.example.wattnext.data.HistoryStorage
import com.example.wattnext.data.ReportQueue
import com.example.wattnext.data.ReportRepository
import com.example.wattnext.data.ScheduleCache
import com.example.wattnext.data.ScheduleRepository
import com.example.wattnext.data.SettingsStorage
import com.example.wattnext.data.planReminders
import com.example.wattnext.db.WattNextDatabase
import com.example.wattnext.network.ReportsApi
import com.example.wattnext.network.YasnoApi
import com.example.wattnext.network.createHttpClient
import java.util.concurrent.TimeUnit
import kotlin.coroutines.cancellation.CancellationException

// Фонове завдання: періодично (навіть коли застосунок закритий) оновлює графік і перепланує нагадування.
// Так нагадування з'являються для нових відключень і відновлюються після перезавантаження телефона
class ScheduleRefreshWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        // Застосунок може бути закритий, тож усе потрібне створюємо тут самі, а в кінці закриваємо
        val driver = DatabaseDriverFactory(applicationContext).createDriver()
        val httpClient = createHttpClient()
        try {
            val database = WattNextDatabase(driver)
            val address = AddressStorage(database).load() ?: FakeData.address  // як у App
            val settings = SettingsStorage(applicationContext).loadReminders()
            val repository = ScheduleRepository(YasnoApi(httpClient), ScheduleCache(database), HistoryStorage(database))

            // Як на головному екрані: спершу мережа, без інтернету — графік із кешу
            val schedule = repository.loadSchedule(address)
            val reminders = planReminders(schedule, settings)
            ReminderScheduler(applicationContext).replaceAll(reminders)

            Log.d(TAG, "Графік оновлено (з кешу: ${schedule.fromCache}), нагадувань заплановано: ${reminders.size}")

            // Заодно дослати позначки «Є / Немає світла», які не пішли без інтернету (навіть якщо застосунок не відкривали)
            val reportQueue = ReportQueue(database)
            val sent = ReportRepository(ReportsApi(httpClient), reportQueue).sendPending()
            Log.d(TAG, "Позначки: ${if (sent) "черга надіслана" else "сервер недоступний"}, чекають: ${reportQueue.all().size}")
        } catch (e: CancellationException) {
            throw e  // систему попросили зупинити завдання — це не помилка
        } catch (e: Exception) {
            // Ні мережі, ні кешу — нічого не міняємо, спробуємо в наступний запуск
            Log.d(TAG, "Не вдалося оновити графік: ${e.message}")
        } finally {
            httpClient.close()
            driver.close()
        }
        return Result.success()
    }

    companion object {
        private const val TAG = "WattNext"
        private const val WORK_NAME = "schedule_refresh"

        // Зареєструвати періодичне завдання (кожні 30 хв). KEEP — якщо воно вже є, не створювати повторно
        fun start(context: Context) {
            val request = PeriodicWorkRequestBuilder<ScheduleRefreshWorker>(30, TimeUnit.MINUTES).build()
            WorkManager.getInstance(context)
                .enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
        }
    }
}
