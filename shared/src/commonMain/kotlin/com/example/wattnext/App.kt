package com.example.wattnext

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.wattnext.data.AddressRepository
import com.example.wattnext.data.AddressStorage
import com.example.wattnext.data.DatabaseDriverFactory
import com.example.wattnext.data.FakeData
import com.example.wattnext.data.HistoryStorage
import com.example.wattnext.data.createDatabase
import com.example.wattnext.data.QueueSchedule
import com.example.wattnext.data.ReportQueue
import com.example.wattnext.data.ReportRepository
import com.example.wattnext.data.ScheduleCache
import com.example.wattnext.data.ScheduleRepository
import com.example.wattnext.data.SettingsStorage
import com.example.wattnext.data.planReminders
import com.example.wattnext.network.ReportsApi
import com.example.wattnext.network.YasnoApi
import com.example.wattnext.network.createHttpClient
import com.example.wattnext.reminders.ReminderScheduler
import com.example.wattnext.screens.AddressScreen
import com.example.wattnext.screens.MainScreen
import com.example.wattnext.screens.SettingsScreen
import com.example.wattnext.screens.StatsScreen

// Чотири екрани застосунку та їхні підписи на кнопках
enum class Screen(val title: String) {
    MAIN("Головна"),
    ADDRESS("Адреса"),
    STATS("Статистика"),
    SETTINGS("Налаштування"),
}

// driverFactory, settingsStorage і reminderScheduler передає платформа (Android або ПК): лише вона вміє
// створити драйвер бази, знає, де зберігати налаштування, і як ставити нагадування
@Composable
fun App(
    driverFactory: DatabaseDriverFactory,
    settingsStorage: SettingsStorage,
    reminderScheduler: ReminderScheduler,
) {
    // Який екран зараз відкритий
    var currentScreen by remember { mutableStateOf(Screen.MAIN) }

    // Локальна база відкривається один раз; через неї працюють сховище адреси й кеш графіка
    val database = remember { createDatabase(driverFactory) }
    val addressStorage = remember { AddressStorage(database) }
    val scheduleCache = remember { ScheduleCache(database) }
    val historyStorage = remember { HistoryStorage(database) }

    // Адреса користувача: при запуску читаємо з бази; якщо там порожньо (перший запуск) — адреса за замовчуванням.
    // Живе тут, щоб її бачили і головний екран, і екран адреси
    var address by remember { mutableStateOf(addressStorage.load() ?: FakeData.address) }

    // Налаштування нагадувань: при запуску читаємо зі сховища налаштувань.
    // Живуть тут, щоб не губилися при переходах між екранами
    var reminderSettings by remember { mutableStateOf(settingsStorage.loadReminders()) }

    // Останній отриманий графік (з мережі або з кешу); null — ще не завантажено
    var lastSchedule by remember { mutableStateOf<QueueSchedule?>(null) }

    // Перепланувати нагадування щоразу, коли отримано графік або змінилися налаштування
    LaunchedEffect(lastSchedule, reminderSettings) {
        val schedule = lastSchedule ?: return@LaunchedEffect
        reminderScheduler.replaceAll(planReminders(schedule, reminderSettings))
    }

    // Один HTTP-клієнт на весь застосунок: через нього ходять і запити до YASNO, і до нашого сервера позначок
    val httpClient = remember { createHttpClient() }
    val yasnoApi = remember { YasnoApi(httpClient) }
    val scheduleRepository = remember { ScheduleRepository(yasnoApi, scheduleCache, historyStorage) }
    val addressRepository = remember { AddressRepository(yasnoApi) }

    // Позначки «Є / Немає світла»: локальна черга + наш сервер
    val reportRepository = remember { ReportRepository(ReportsApi(httpClient), ReportQueue(database)) }

    MaterialTheme {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeContentPadding(),
        ) {
            // Область екрана займає весь вільний простір над кнопками
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(16.dp),
                contentAlignment = Alignment.Center,
            ) {
                when (currentScreen) {
                    Screen.MAIN -> MainScreen(
                        address = address,
                        repository = scheduleRepository,
                        reportRepository = reportRepository,
                        onScheduleLoaded = { lastSchedule = it },
                    )
                    Screen.ADDRESS -> AddressScreen(
                        repository = addressRepository,
                        onSave = { newAddress ->
                            address = newAddress
                            addressStorage.save(newAddress)  // запам'ятовуємо в базі до наступного запуску
                            currentScreen = Screen.MAIN
                        },
                    )
                    Screen.STATS -> StatsScreen(address = address, history = historyStorage)
                    Screen.SETTINGS -> SettingsScreen(
                        settings = reminderSettings,
                        onSettingsChange = { newSettings ->
                            reminderSettings = newSettings
                            settingsStorage.saveReminders(newSettings)  // запам'ятовуємо до наступного запуску
                        },
                    )
                }
            }

            HorizontalDivider()

            // Нижня панель навігації: по одній кнопці на кожен екран
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Screen.entries.forEach { screen ->
                    ScreenButton(
                        text = screen.title,
                        active = screen == currentScreen,
                        modifier = Modifier.weight(1f),
                        onClick = { currentScreen = screen },
                    )
                }
            }
        }
    }
}

// Кнопка навігації: активна — заповнена, інші — з рамкою
@Composable
private fun ScreenButton(
    text: String,
    active: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val padding = PaddingValues(horizontal = 4.dp, vertical = 8.dp)
    if (active) {
        Button(onClick = onClick, modifier = modifier, contentPadding = padding) {
            ButtonLabel(text)
        }
    } else {
        OutlinedButton(onClick = onClick, modifier = modifier, contentPadding = padding) {
            ButtonLabel(text)
        }
    }
}

@Composable
private fun ButtonLabel(text: String) {
    Text(text, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
}
