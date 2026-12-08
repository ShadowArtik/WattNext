package com.example.wattnext.reminders

import android.Manifest
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import com.example.wattnext.data.Reminder
import com.example.wattnext.data.kyivDateTimeText
import com.example.wattnext.ui.formatMinutes

// Android: кожне нагадування — це «будильник» у системному AlarmManager.
// Будильник живе в системі, тому спрацює, навіть якщо застосунок закритий і немає інтернету.
// askPermission — як попросити дозвіл на сповіщення (це вміє лише Activity, тому функцію передає MainActivity)
actual class ReminderScheduler(
    private val context: Context,
    private val askPermission: () -> Unit = {},
) {
    private val alarmManager = context.getSystemService(AlarmManager::class.java)

    actual fun replaceAll(reminders: List<Reminder>) {
        // 1. Скасовуємо всі старі будильники: графік або налаштування могли змінитися
        repeat(MAX_REMINDERS) { index -> alarmManager.cancel(alarmIntent(index, text = null)) }

        // 2. Без дозволу (Android 13+) сповіщення не з'являться — просимо його
        if (reminders.isNotEmpty() && !hasNotificationPermission()) askPermission()

        // 3. Ставимо нові будильники; номер (index) потрібен, щоб наступного разу їх скасувати
        Log.d(TAG, "Заплановано нагадувань: ${reminders.size}")
        reminders.take(MAX_REMINDERS).forEachIndexed { index, reminder ->
            val text = "Відключення за графіком о ${formatMinutes(reminder.outageStart)}"
            setAlarm(reminder.atMillis, alarmIntent(index, text))
            Log.d(TAG, "Нагадування: ${kyivDateTimeText(reminder.atMillis)} — $text")  // видно в Logcat
        }
    }

    // Точний будильник потребує окремого дозволу (Android 12+). Якщо його немає — ставимо звичайний:
    // Android може трохи затримати його заради економії батареї
    private fun setAlarm(atMillis: Long, intent: PendingIntent) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMillis, intent)
        } else {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMillis, intent)
        }
    }

    // PendingIntent — «відкладена дія», яку система виконає замість нас: надіслати сигнал у ReminderReceiver.
    // Будильники розрізняються номером index (requestCode)
    private fun alarmIntent(index: Int, text: String?): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java)
            .putExtra(ReminderReceiver.EXTRA_TEXT, text)
            .putExtra(ReminderReceiver.EXTRA_ID, index)
        return PendingIntent.getBroadcast(
            context,
            index,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun hasNotificationPermission(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    private companion object {
        // За два дні відключень набагато менше; обмеження потрібне, щоб знати, скільки будильників скасовувати
        const val MAX_REMINDERS = 20
        const val TAG = "WattNext"  // мітка записів у журналі (фільтр у Logcat)
    }
}
