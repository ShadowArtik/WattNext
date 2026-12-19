package com.example.wattnext.reminders

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log

// Показує сповіщення, коли спрацьовує будильник (навіть якщо застосунок закритий)
class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val text = intent.getStringExtra(EXTRA_TEXT) ?: return
        val id = intent.getIntExtra(EXTRA_ID, 0)
        val manager = context.getSystemService(NotificationManager::class.java)

        // Канал обов'язковий з Android 8; повторне створення нічого не змінює
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "Нагадування про відключення", NotificationManager.IMPORTANCE_HIGH)
        )

        val openApp = context.packageManager.getLaunchIntentForPackage(context.packageName)?.let { launch ->
            PendingIntent.getActivity(context, 0, launch, PendingIntent.FLAG_IMMUTABLE)
        }

        val notification = Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle("Скоро відключення світла")
            .setContentText(text)
            .setContentIntent(openApp)
            .setAutoCancel(true)
            .build()

        // Без дозволу на сповіщення Android мовчки нічого не покаже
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
