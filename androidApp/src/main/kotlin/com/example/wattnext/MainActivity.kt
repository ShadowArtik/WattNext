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

    // Відповідь не обробляємо: без дозволу Android просто не показуватиме нагадування
    private val notificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        val driverFactory = DatabaseDriverFactory(applicationContext)
        val settingsStorage = SettingsStorage(applicationContext)
        val reminderScheduler = ReminderScheduler(
            context = applicationContext,
            askPermission = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            },
        )

        // Фонове оновлення графіка й нагадувань, навіть коли застосунок закритий
        ScheduleRefreshWorker.start(applicationContext)

        setContent {
            App(
                driverFactory = driverFactory,
                settingsStorage = settingsStorage,
                reminderScheduler = reminderScheduler,
                // Рядок стану прозорий: колір його значків має йти за темою застосунку, а не системи
                onDarkThemeChange = { dark ->
                    val style = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark }
                    enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                },
            )
        }
    }
}
