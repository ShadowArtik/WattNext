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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.wattnext.data.DaySchedule
import com.example.wattnext.data.FakeData
import com.example.wattnext.data.OutageSlot
import com.example.wattnext.ui.DayTimeline
import com.example.wattnext.ui.formatMinutes
import com.example.wattnext.ui.slotColor
import com.example.wattnext.ui.slotLabel

// Головний екран: адреса, поточний стан, графік на сьогодні й завтра, кнопки позначок
@Composable
fun MainScreen(address: String) {
    val today = FakeData.today
    val tomorrow = FakeData.tomorrow

    // Відрізок, у який потрапляє поточний час
    val now = FakeData.nowMinute
    val currentSlot = today.slots.firstOrNull { now >= it.start && now < it.end }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("WattNext", style = MaterialTheme.typography.headlineSmall)
        Text(address, style = MaterialTheme.typography.bodyMedium)

        if (currentSlot != null) {
            StatusCard(currentSlot)
        }

        DayCard(title = "Сьогодні", day = today)
        DayCard(title = "Завтра", day = tomorrow)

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

// Велика картка «Зараз»: колір і текст залежать від поточного відрізка
@Composable
private fun StatusCard(slot: OutageSlot) {
    val color = slotColor(slot.type)
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.12f)),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Зараз", color = color)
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
