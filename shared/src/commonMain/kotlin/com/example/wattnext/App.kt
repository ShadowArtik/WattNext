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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.wattnext.data.AddressRepository
import com.example.wattnext.data.FakeData
import com.example.wattnext.data.ReminderSettings
import com.example.wattnext.data.ScheduleRepository
import com.example.wattnext.network.YasnoApi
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

@Composable
@Preview
fun App() {
    // Який екран зараз відкритий
    var currentScreen by remember { mutableStateOf(Screen.MAIN) }

    // Збережена адреса користувача; живе тут, щоб її бачили і головний екран, і екран адреси
    var address by remember { mutableStateOf(FakeData.address) }

    // Налаштування нагадувань; теж зберігаються в App, щоб не губилися при переходах між екранами
    var reminderSettings by remember { mutableStateOf(ReminderSettings()) }

    // Один клієнт API (усередині — один HTTP-клієнт) на весь застосунок; обидва репозиторії працюють через нього
    val yasnoApi = remember { YasnoApi() }
    val scheduleRepository = remember { ScheduleRepository(yasnoApi) }
    val addressRepository = remember { AddressRepository(yasnoApi) }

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
                    Screen.MAIN -> MainScreen(address = address, repository = scheduleRepository)
                    Screen.ADDRESS -> AddressScreen(
                        repository = addressRepository,
                        onSave = { newAddress ->
                            address = newAddress
                            currentScreen = Screen.MAIN
                        },
                    )
                    Screen.STATS -> StatsScreen()
                    Screen.SETTINGS -> SettingsScreen(
                        settings = reminderSettings,
                        onSettingsChange = { reminderSettings = it },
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
