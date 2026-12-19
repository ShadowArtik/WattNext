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

// Нагадування — будильники AlarmManager: живуть у системі, тож спрацюють без застосунку й без інтернету.
// askPermission передає MainActivity: запитати дозвіл на сповіщення може лише Activity
actual class ReminderScheduler(
    private val context: Context,
    private val askPermission: () -> Unit = {},
) {
    private val alarmManager = context.getSystemService(AlarmManager::class.java)

    actual fun replaceAll(reminders: List<Reminder>) {
        repeat(MAX_REMINDERS) { index -> alarmManager.cancel(alarmIntent(index, text = null)) }

        if (reminders.isNotEmpty() && !hasNotificationPermission()) askPermission()

        Log.d(TAG, "Заплановано нагадувань: ${reminders.size}")
        reminders.take(MAX_REMINDERS).forEachIndexed { index, reminder ->
            val text = "Відключення за графіком о ${formatMinutes(reminder.outageStart)}"
            setAlarm(reminder.atMillis, alarmIntent(index, text))
            Log.d(TAG, "Нагадування: ${kyivDateTimeText(reminder.atMillis)} — $text")
        }
    }

    // Точний будильник потребує дозволу (Android 12+); без нього — звичайний, Android може його трохи затримати
    private fun setAlarm(atMillis: Long, intent: PendingIntent) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMillis, intent)
        } else {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMillis, intent)
        }
    }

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
        // Межа, щоб знати, скільки старих будильників скасовувати (за два дні відключень значно менше)
        const val MAX_REMINDERS = 20
        const val TAG = "WattNext"
    }
}
