package com.example.wattnext

import android.Manifest
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import com.example.wattnext.data.DatabaseDriverFactory
import com.example.wattnext.data.SettingsStorage
import com.example.wattnext.reminders.ReminderScheduler
import com.example.wattnext.reminders.ScheduleRefreshWorker

class MainActivity : ComponentActivity() {

    // Системне вікно «Дозволити сповіщення?». Відповідь окремо не обробляємо:
    // без дозволу Android просто не показуватиме нагадування
    private val notificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        // На Android драйверу бази, сховищу налаштувань і планувальнику потрібен Context застосунку
        val driverFactory = DatabaseDriverFactory(applicationContext)
        val settingsStorage = SettingsStorage(applicationContext)
        val reminderScheduler = ReminderScheduler(
            context = applicationContext,
            askPermission = {
                // Дозвіл на сповіщення запитується лише з Android 13; на старіших він є автоматично
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            },
        )

        // Фонове оновлення графіка й нагадувань (раз на 30 хв, навіть коли застосунок закритий)
        ScheduleRefreshWorker.start(applicationContext)

        setContent {
            App(
                driverFactory = driverFactory,
                settingsStorage = settingsStorage,
                reminderScheduler = reminderScheduler,
                // Рядок стану прозорий, тож колір його значків (годинник, батарея) має відповідати темі застосунку,
                // а не системі: у темній темі — світлі значки, у світлій — темні
                onDarkThemeChange = { dark ->
                    val style = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark }
                    enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                },
            )
        }
    }
}
