package com.example.wattnext.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.wattnext.data.DaySchedule
import com.example.wattnext.data.SlotType

fun slotColor(type: SlotType): Color = when (type) {
    SlotType.ON -> Color(0xFF23885A)     // м'якший зелений під тему «Спокій»
    SlotType.OFF -> Color(0xFFC9433F)
    SlotType.MAYBE -> Color(0xFFE0A100)
}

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

// Скільки залишилось до зміни стану: 125 -> "ще 2 год 05 хв", 35 -> "ще 35 хв", 120 -> "ще 2 год"
fun timeLeftText(minutes: Int): String {
    val hours = minutes / 60
    val mins = minutes % 60
    return when {
        hours == 0 -> "ще $mins хв"
        mins == 0 -> "ще $hours год"
        else -> "ще $hours год ${mins.toString().padStart(2, '0')} хв"
    }
}

// Смуга на 24 години; nowMinute — риска «зараз» (null — без риски, наприклад для завтра)
@Composable
fun DayTimeline(day: DaySchedule, modifier: Modifier = Modifier, nowMinute: Int? = null) {
    Column(modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(24.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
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

            if (nowMinute != null) {
                // Риска біля правого краю блоку завширшки «частка доби» — без вимірювання ширини в пікселях
                val passed = (nowMinute / 1440f).coerceIn(0.01f, 1f)
                Box(
                    modifier = Modifier
                        .fillMaxWidth(passed)
                        .fillMaxHeight(),
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .width(3.dp)
                            .fillMaxHeight()
                            .background(MaterialTheme.colorScheme.onSurface, RoundedCornerShape(2.dp)),
                    )
                }
            }
        }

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
