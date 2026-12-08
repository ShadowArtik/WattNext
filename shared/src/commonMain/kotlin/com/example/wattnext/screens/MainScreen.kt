package com.example.wattnext.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.wattnext.data.DaySchedule
import com.example.wattnext.data.OutageSlot
import com.example.wattnext.data.QueueSchedule
import com.example.wattnext.data.ScheduleRepository
import com.example.wattnext.data.UserAddress
import com.example.wattnext.data.dateText
import com.example.wattnext.data.kyivNow
import com.example.wattnext.data.minuteOfDay
import com.example.wattnext.ui.DayTimeline
import com.example.wattnext.ui.formatMinutes
import com.example.wattnext.ui.slotColor
import com.example.wattnext.ui.slotLabel
import kotlinx.coroutines.delay
import kotlin.coroutines.cancellation.CancellationException

// Три можливі стани завантаження графіка
private sealed interface ScheduleState {
    data object Loading : ScheduleState                              // запит виконується
    data class Error(val message: String) : ScheduleState            // запит завершився помилкою
    data class Success(val schedule: QueueSchedule) : ScheduleState  // графік отримано
}

// Головний екран: адреса, поточний стан, графік на сьогодні й завтра, кнопки позначок.
// onScheduleLoaded — повідомити App, що графік отримано (з нього плануються нагадування)
@Composable
fun MainScreen(
    address: UserAddress,
    repository: ScheduleRepository,
    onScheduleLoaded: (QueueSchedule) -> Unit = {},
) {
    var state by remember { mutableStateOf<ScheduleState>(ScheduleState.Loading) }

    // Лічильник для кнопки «Спробувати ще раз»: його зміна перезапускає завантаження
    var reloadKey by remember { mutableStateOf(0) }

    // Завантаження у фоні (корутина). Запускається при відкритті екрана,
    // а також щоразу, коли змінюється адреса або reloadKey
    LaunchedEffect(address, reloadKey) {
        state = ScheduleState.Loading
        state = try {
            val schedule = repository.loadSchedule(address)
            onScheduleLoaded(schedule)
            ScheduleState.Success(schedule)
        } catch (e: CancellationException) {
            throw e  // завантаження скасовано (наприклад, екран закрили) — це не помилка
        } catch (e: Exception) {
            ScheduleState.Error(e.message ?: e.toString())
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("WattNext", style = MaterialTheme.typography.headlineSmall)
        Text(address.label, style = MaterialTheme.typography.bodyMedium)

        when (val current = state) {
            ScheduleState.Loading -> LoadingBlock()
            is ScheduleState.Error -> ErrorBlock(current.message, onRetry = { reloadKey++ })
            is ScheduleState.Success -> ScheduleBlock(current.schedule)
        }

        // Кнопки позначок; надсилання на сервер з'явиться на етапі 7
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(onClick = { }, modifier = Modifier.weight(1f)) {
                Text("Є світло")
            }
            OutlinedButton(onClick = { }, modifier = Modifier.weight(1f)) {
                Text("Немає світла")
            }
        }
    }
}

// Індикатор завантаження
@Composable
private fun LoadingBlock() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        CircularProgressIndicator(modifier = Modifier.size(24.dp))
        Spacer(Modifier.width(12.dp))
        Text("Завантаження графіка…")
    }
}

// Повідомлення про помилку та кнопка повтору
@Composable
private fun ErrorBlock(message: String, onRetry: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("Не вдалося завантажити графік", fontWeight = FontWeight.Bold)
            Text("Перевірте підключення до інтернету.")
            Text(message, style = MaterialTheme.typography.bodySmall)
            Button(onClick = onRetry) {
                Text("Спробувати ще раз")
            }
        }
    }
}

// Отриманий графік: стан «зараз» і картки двох днів
@Composable
private fun ScheduleBlock(schedule: QueueSchedule) {
    // Поточний київський час; оновлюється кожні 30 секунд, поки графік на екрані
    var now by remember { mutableStateOf(kyivNow()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000)
            now = kyivNow()
        }
    }

    // «Зараз» показуємо, лише якщо «сьогодні» в графіку — справді сьогоднішня дата
    // (у збереженому графіку «сьогодні» може виявитися вчорашнім днем)
    val minute = now.minuteOfDay()
    val isActualToday = schedule.today.date == now.dateText()
    val currentSlot = if (isActualToday) {
        schedule.today.slots.firstOrNull { minute >= it.start && minute < it.end }
    } else {
        null
    }

    // Мережа недоступна — попереджаємо, що графік збережений раніше і може бути застарілим
    if (schedule.fromCache) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        ) {
            Text(
                text = "Немає зв'язку з сервером. Показано збережений графік — перевірте дати.",
                modifier = Modifier.padding(12.dp),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }

    if (currentSlot != null) {
        StatusCard(currentSlot, minute)
    }
    DayCard(title = "Сьогодні", day = schedule.today)
    DayCard(title = "Завтра", day = schedule.tomorrow)
}

// Велика картка «Зараз»: колір і текст залежать від поточного відрізка
@Composable
private fun StatusCard(slot: OutageSlot, minute: Int) {
    val color = slotColor(slot.type)
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.12f)),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Зараз · ${formatMinutes(minute)}", color = color)
            Text(
                text = "${slotLabel(slot.type).replaceFirstChar { it.uppercase() }} до ${formatMinutes(slot.end)}",
                color = color,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

// Картка дня: шкала доби та список відрізків; якщо графіка немає — повідомлення
@Composable
private fun DayCard(title: String, day: DaySchedule) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("$title · ${day.date}", style = MaterialTheme.typography.titleMedium)

            if (day.slots.isEmpty()) {
                Text("Графік ще не опубліковано")
            } else {
                DayTimeline(day)
                day.slots.forEach { slot ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .background(slotColor(slot.type), RoundedCornerShape(2.dp)),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("${formatMinutes(slot.start)}–${formatMinutes(slot.end)}  ${slotLabel(slot.type)}")
                    }
                }
            }
        }
    }
}
