package com.example.wattnext

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Surface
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
import com.example.wattnext.data.ThemeMode
import com.example.wattnext.data.planReminders
import com.example.wattnext.network.ReportsApi
import com.example.wattnext.network.YasnoApi
import com.example.wattnext.network.createHttpClient
import com.example.wattnext.reminders.ReminderScheduler
import com.example.wattnext.screens.AddressScreen
import com.example.wattnext.screens.MainScreen
import com.example.wattnext.screens.SettingsScreen
import com.example.wattnext.screens.StatsScreen
import com.example.wattnext.ui.WattNextTheme
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import wattnext.shared.generated.resources.Res
import wattnext.shared.generated.resources.ic_home
import wattnext.shared.generated.resources.ic_location
import wattnext.shared.generated.resources.ic_settings
import wattnext.shared.generated.resources.ic_stats

// Чотири екрани застосунку: підпис та іконка в нижній панелі навігації.
// Іконки — векторні файли в composeResources/drawable; Res.drawable.* генерує плагін Compose
enum class Screen(val title: String, val icon: DrawableResource) {
    MAIN("Головна", Res.drawable.ic_home),
    ADDRESS("Адреса", Res.drawable.ic_location),
    STATS("Статистика", Res.drawable.ic_stats),
    SETTINGS("Налаштування", Res.drawable.ic_settings),
}

// driverFactory, settingsStorage і reminderScheduler передає платформа (Android або ПК): лише вона вміє
// створити драйвер бази, знає, де зберігати налаштування, і як ставити нагадування
@Composable
fun App(
    driverFactory: DatabaseDriverFactory,
    settingsStorage: SettingsStorage,
    reminderScheduler: ReminderScheduler,
    onDarkThemeChange: (Boolean) -> Unit = {},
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

    // Обрана тема: теж зі сховища налаштувань. Перетворюємо вибір на «темна чи ні»
    var themeMode by remember { mutableStateOf(settingsStorage.loadThemeMode()) }
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    // Повідомити платформу про зміну теми (Android перефарбовує значки рядка стану)
    LaunchedEffect(darkTheme) { onDarkThemeChange(darkTheme) }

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

    // Наша тема «Спокій» (ui/Theme.kt), світла або темна; Surface заливає весь екран кольором фону теми
    WattNextTheme(darkTheme = darkTheme) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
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
                            themeMode = themeMode,
                            onThemeModeChange = { newMode ->
                                themeMode = newMode
                                settingsStorage.saveThemeMode(newMode)
                            },
                        )
                    }
                }

                // Нижня панель навігації Material 3: іконка + підпис для кожного екрана.
                // windowInsets = 0 — відступ від системних кнопок Android уже дає safeContentPadding вище
                NavigationBar(windowInsets = WindowInsets(0)) {
                    Screen.entries.forEach { screen ->
                        NavigationBarItem(
                            selected = screen == currentScreen,
                            onClick = { currentScreen = screen },
                            icon = { Icon(painterResource(screen.icon), contentDescription = null) },
                            label = { Text(screen.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        )
                    }
                }
            }
        }
    }
}
