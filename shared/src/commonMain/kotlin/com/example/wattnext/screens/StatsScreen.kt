package com.example.wattnext.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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

    // Дні, за які є дані
    val known = week.mapNotNull { it.hoursOff }
    val today = week.last().hoursOff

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
            // Сьогоднішня доба у вигляді кільця
            TodayCard(today)

            Text("Години без світла за останні 7 днів", style = MaterialTheme.typography.titleSmall)
            WeekChart(week)
            ChartLegend()

            // Факти тижня — лише по днях, за які є дані
            WeekFacts(week)
        }
    }
}

// Картка «Сьогодні»: кільце доби та підписи, скільки годин без світла і скільки без відключень
@Composable
private fun TodayCard(hoursOff: Double?) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TodayRing(hoursOff)
            Spacer(Modifier.width(16.dp))
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Сьогодні", style = MaterialTheme.typography.titleMedium)
                if (hoursOff == null) {
                    Text("Графік на сьогодні ще не отримано", style = MaterialTheme.typography.bodyMedium)
                } else {
                    LegendRow(slotColor(SlotType.OFF), "${formatHours(hoursOff)} год без світла")
                    LegendRow(slotColor(SlotType.ON), "${formatHours(24 - hoursOff)} год без відключень")
                }
            }
        }
    }
}

// Кільце доби: коло — це 24 години. Червона дуга — години без світла, зелена — решта доби.
// Малюємо самі на Canvas — «полотні», де можна рисувати лінії, дуги, фігури
@Composable
private fun TodayRing(hoursOff: Double?) {
    // Кольори беремо тут: усередині Canvas не можна звертатися до MaterialTheme (це не @Composable)
    val offColor = slotColor(SlotType.OFF)
    val onColor = slotColor(SlotType.ON)
    val emptyColor = MaterialTheme.colorScheme.outlineVariant

    Box(modifier = Modifier.size(112.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 14.dp.toPx()                                    // товщина кільця в пікселях
            val topLeft = Offset(stroke / 2, stroke / 2)                 // відступ, щоб лінія не вилазила за край
            val arcSize = Size(size.width - stroke, size.height - stroke)

            if (hoursOff == null) {
                // Даних немає — просто сіре коло
                drawArc(emptyColor, startAngle = 0f, sweepAngle = 360f, useCenter = false,
                    topLeft = topLeft, size = arcSize, style = Stroke(stroke))
            } else {
                // Кути в градусах: 0° — праворуч, тому -90° — це «12 година» вгорі; 24 год = 360°
                val offSweep = (hoursOff / 24 * 360).toFloat()
                drawArc(onColor, startAngle = -90f + offSweep, sweepAngle = 360f - offSweep, useCenter = false,
                    topLeft = topLeft, size = arcSize, style = Stroke(stroke))
                drawArc(offColor, startAngle = -90f, sweepAngle = offSweep, useCenter = false,
                    topLeft = topLeft, size = arcSize, style = Stroke(stroke))
            }
        }

        // Число в центрі кільця
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(hoursOff?.let { formatHours(it) } ?: "—", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text("год", style = MaterialTheme.typography.bodySmall)
        }
    }
}

// Рядок легенди: кольорова крапка та підпис (small — дрібніший, для легенди діаграми)
@Composable
private fun LegendRow(color: Color, text: String, small: Boolean = false) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.size(10.dp).background(color, CircleShape))
        Spacer(Modifier.width(if (small) 4.dp else 8.dp))
        Text(text, style = if (small) MaterialTheme.typography.labelSmall else MaterialTheme.typography.bodyMedium)
    }
}

// Колір стовпчика за «важкістю» дня: до 4 год — зелений, 4–10 год — жовтий, понад 10 — червоний.
// Кольори ті самі, що на шкалі доби, тож зелений скрізь означає «добре», червоний — «погано»
private fun severityColor(hours: Double): Color = when {
    hours < 4 -> slotColor(SlotType.ON)
    hours < 10 -> slotColor(SlotType.MAYBE)
    else -> slotColor(SlotType.OFF)
}

// Стовпчикова діаграма тижня: висота пропорційна годинам без світла (24 год = повна висота).
// Позаду — пунктирні лінії сітки на рівні 12 і 24 годин
@Composable
private fun WeekChart(week: List<DayStat>) {
    val maxBarHeight = 160.dp
    val labelSpace = 18.dp                                    // місце над найвищим стовпчиком для числа
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val ghostColor = MaterialTheme.colorScheme.surfaceVariant

    Column {
        // Область стовпчиків; drawBehind малює лінії сітки під стовпчиками
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(maxBarHeight + labelSpace)
                .drawBehind {
                    val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 8f))
                    val top = labelSpace.toPx()                         // рівень 24 год
                    val middle = top + maxBarHeight.toPx() / 2          // рівень 12 год
                    listOf(top, middle).forEach { y ->
                        drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx(), pathEffect = dash)
                    }
                    // Суцільна лінія основи
                    drawLine(gridColor, Offset(0f, size.height), Offset(size.width, size.height), strokeWidth = 1.dp.toPx())
                },
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            week.forEach { day ->
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    val hours = day.hoursOff
                    if (hours == null) {
                        // Немає даних — блідий сірий стовпчик-«привид», щоб діаграма не виглядала порожньою
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(24.dp)
                                .background(ghostColor, RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp)),
                        )
                    } else {
                        Text(formatHours(hours), style = MaterialTheme.typography.labelSmall)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(maxBarHeight * (hours / 24).toFloat())
                                .background(severityColor(hours), RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp)),
                        )
                    }
                }
            }
        }

        // Підписи днів; останній день — сьогодні, виділяємо його кольором теми
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            week.forEachIndexed { index, day ->
                val isToday = index == week.lastIndex
                Text(
                    text = if (isToday) "сьогодні" else day.label,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                    maxLines = 1,
                )
            }
        }
    }
}

// Легенда кольорів під діаграмою
@Composable
private fun ChartLegend() {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        LegendRow(slotColor(SlotType.ON), "до 4 год", small = true)
        LegendRow(slotColor(SlotType.MAYBE), "4–10 год", small = true)
        LegendRow(slotColor(SlotType.OFF), "понад 10 год", small = true)
        LegendRow(MaterialTheme.colorScheme.surfaceVariant, "немає даних", small = true)
    }
}

// Факти тижня: найважчий день, найлегший і середнє. Рахуємо лише дні з даними
@Composable
private fun WeekFacts(week: List<DayStat>) {
    val known = week.filter { it.hoursOff != null }
    if (known.isEmpty()) return
    val heaviest = known.maxBy { it.hoursOff!! }
    val lightest = known.minBy { it.hoursOff!! }
    val average = known.sumOf { it.hoursOff!! } / known.size

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        FactCard("Найважчий", "${heaviest.label} · ${formatHours(heaviest.hoursOff!!)} год", slotColor(SlotType.OFF), Modifier.weight(1f))
        FactCard("Найлегший", "${lightest.label} · ${formatHours(lightest.hoursOff!!)} год", slotColor(SlotType.ON), Modifier.weight(1f))
        FactCard("У середньому", "${formatHours(average)} год/день", MaterialTheme.colorScheme.primary, Modifier.weight(1f))
    }
    Text(
        "Пораховано за ${known.size} дн. з 7: дні без даних не враховуються",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

// Картка факту: кольорова смужка-позначка, назва й значення
@Composable
private fun FactCard(title: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    Card(modifier = modifier) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Box(modifier = Modifier.size(width = 24.dp, height = 4.dp).background(accent, RoundedCornerShape(2.dp)))
            Text(title, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        }
    }
}

// Години без зайвих нулів: 17.0 -> "17", 10.5 -> "10.5", 11.714 -> "11.7"
private fun formatHours(hours: Double): String {
    val rounded = (hours * 10).roundToInt() / 10.0
    return if (rounded % 1.0 == 0.0) rounded.toInt().toString() else rounded.toString()
}
