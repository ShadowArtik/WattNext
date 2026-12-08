package com.example.wattnext.reminders

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log

// Приймач сигналу від будильника: система викликає onReceive у потрібний час
// (навіть якщо застосунок закритий), а ми показуємо сповіщення
class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val text = intent.getStringExtra(EXTRA_TEXT) ?: return
        val id = intent.getIntExtra(EXTRA_ID, 0)
        val manager = context.getSystemService(NotificationManager::class.java)

        // Канал сповіщень (обов'язковий з Android 8). Користувач бачить його в налаштуваннях застосунку
        // і може вимкнути окремо. Повторне створення нічого не змінює
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "Нагадування про відключення", NotificationManager.IMPORTANCE_HIGH)
        )

        // Натискання на сповіщення відкриває застосунок
        val openApp = context.packageManager.getLaunchIntentForPackage(context.packageName)?.let { launch ->
            PendingIntent.getActivity(context, 0, launch, PendingIntent.FLAG_IMMUTABLE)
        }

        val notification = Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle("Скоро відключення світла")
            .setContentText(text)
            .setContentIntent(openApp)
            .setAutoCancel(true)  // сповіщення зникає після натискання
            .build()

        // Якщо дозволу на сповіщення немає, Android просто нічого не покаже
        manager.notify(id, notification)
        Log.d(TAG, "Будильник спрацював, показано сповіщення: $text")
    }

    companion object {
        const val EXTRA_TEXT = "text"
        const val EXTRA_ID = "id"
        private const val CHANNEL_ID = "reminders"
        private const val TAG = "WattNext"
    }
}
