package com.example.wattnext.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.wattnext.data.DayStat
import com.example.wattnext.data.HistoryStorage
import com.example.wattnext.data.SlotType
import com.example.wattnext.data.UserAddress
import com.example.wattnext.data.kyivNow
import com.example.wattnext.ui.slotColor
import kotlin.math.roundToInt

// Екран статистики: підсумкові картки та діаграма годин без світла за тиждень (з історії в базі)
@Composable
fun StatsScreen(address: UserAddress, history: HistoryStorage) {
    // Читаємо базу один раз при відкритті екрана (і заново, якщо змінилася адреса)
    val week = remember(address) { history.lastWeek(address, kyivNow().date) }

    // Дні, за які є дані; підсумки рахуємо лише по них
    val known = week.mapNotNull { it.hoursOff }
    val today = week.last().hoursOff
    val total = known.sum()
    val average = if (known.isEmpty()) null else total / known.size

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Статистика", style = MaterialTheme.typography.titleLarge)
        Text("Черга ${address.queue} · за графіком відключень", style = MaterialTheme.typography.bodyMedium)

        if (known.isEmpty()) {
            Text("Ще немає даних. Статистика збирається щодня, коли застосунок отримує графік з інтернету.")
        } else {
            // Три картки з підсумками в один ряд
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                StatCard("Сьогодні без світла", hoursText(today), Modifier.weight(1f))
                StatCard("За ${known.size} дн.", hoursText(total), Modifier.weight(1f))
                StatCard("У середньому", "${hoursText(average)}/день", Modifier.weight(1f))
            }

            Text("Години без світла за останні 7 днів", style = MaterialTheme.typography.titleSmall)
            WeekChart(week)
            Text("«—» — немає даних: того дня застосунок не отримував графік.", style = MaterialTheme.typography.bodySmall)
        }
    }
}

// Картка з назвою показника та його значенням
@Composable
private fun StatCard(title: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier = modifier) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(title, style = MaterialTheme.typography.bodySmall)
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
    }
}

// Стовпчикова діаграма: висота стовпчика пропорційна годинам без світла (24 год = повна висота)
@Composable
private fun WeekChart(week: List<DayStat>) {
    val maxBarHeight = 160.dp

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        week.forEach { day ->
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Немає даних — стовпчика немає (висота 0), над ним «—»
                val hours = day.hoursOff ?: 0.0
                Text(day.hoursOff?.let { formatHours(it) } ?: "—", style = MaterialTheme.typography.labelSmall)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(maxBarHeight * (hours / 24).toFloat())
                        .background(
                            color = slotColor(SlotType.OFF),
                            shape = RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp),
                        ),
                )
                Text(day.label, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

// Значення для картки: "13 год" або "—", якщо даних немає
private fun hoursText(hours: Double?): String =
    if (hours == null) "—" else "${formatHours(hours)} год"

// Години без зайвих нулів: 17.0 -> "17", 10.5 -> "10.5", 11.714 -> "11.7"
private fun formatHours(hours: Double): String {
    val rounded = (hours * 10).roundToInt() / 10.0
    return if (rounded % 1.0 == 0.0) rounded.toInt().toString() else rounded.toString()
}
