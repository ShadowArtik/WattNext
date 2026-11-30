    package com.example.wattnext.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.wattnext.data.DaySchedule
import com.example.wattnext.data.SlotType

// Колір відрізка шкали залежно від його типу
fun slotColor(type: SlotType): Color = when (type) {
    SlotType.ON -> Color(0xFF2E7D32)     // зелений — світло є
    SlotType.OFF -> Color(0xFFC62828)    // червоний — відключення
    SlotType.MAYBE -> Color(0xFFF9A825)  // жовтий — можливе відключення
}

// Текстовий підпис відрізка
fun slotLabel(type: SlotType): String = when (type) {
    SlotType.ON -> "світло є"
    SlotType.OFF -> "відключення"
    SlotType.MAYBE -> "можливе відключення"
}

// Хвилини від 00:00 у вигляді часу: 540 -> "09:00"
fun formatMinutes(minutes: Int): String {
    val hours = (minutes / 60).toString().padStart(2, '0')
    val mins = (minutes % 60).toString().padStart(2, '0')
    return "$hours:$mins"
}

// Шкала доби: одна смуга на 24 години, ширина кожного відрізка пропорційна його тривалості
@Composable
fun DayTimeline(day: DaySchedule, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(24.dp)
                .clip(RoundedCornerShape(6.dp)),
        ) {
            day.slots.forEach { slot ->
                Box(
                    modifier = Modifier
                        .weight((slot.end - slot.start).toFloat())
                        .fillMaxHeight()
                        .background(slotColor(slot.type)),
                )
            }
        }

        // Підписи годин під шкалою
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            listOf("00", "06", "12", "18", "24").forEach { hour ->
                Text(hour, fontSize = 11.sp)
            }
        }
    }
}
