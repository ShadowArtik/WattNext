package com.example.wattnext.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.wattnext.data.DaySchedule
import com.example.wattnext.data.OutageSlot
import com.example.wattnext.data.QueueSchedule
import com.example.wattnext.data.ReportRepository
import com.example.wattnext.data.ReportsState
import com.example.wattnext.data.ScheduleRepository
import com.example.wattnext.data.SlotType
import com.example.wattnext.data.UserAddress
import com.example.wattnext.data.dateText
import com.example.wattnext.data.kyivDateTimeText
import com.example.wattnext.data.kyivNow
import com.example.wattnext.data.minuteOfDay
import com.example.wattnext.ui.DayTimeline
import com.example.wattnext.ui.formatMinutes
import com.example.wattnext.ui.slotColor
import com.example.wattnext.ui.slotLabel
import com.example.wattnext.ui.timeLeftText
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.plus
import kotlin.coroutines.cancellation.CancellationException
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import wattnext.shared.generated.resources.Res
import wattnext.shared.generated.resources.ic_power_off
import wattnext.shared.generated.resources.ic_power_on

private sealed interface ScheduleState {
    data object Loading : ScheduleState
    data class Error(val message: String) : ScheduleState
    data class Success(val schedule: QueueSchedule) : ScheduleState
}

// onScheduleLoaded: з отриманого графіка App планує нагадування
@Composable
fun MainScreen(
    address: UserAddress,
    repository: ScheduleRepository,
    reportRepository: ReportRepository,
    onScheduleLoaded: (QueueSchedule) -> Unit = {},
) {
    var state by remember { mutableStateOf<ScheduleState>(ScheduleState.Loading) }

    // null — ще завантажуються
    var reports by remember(address) { mutableStateOf<ReportsState?>(null) }
    var sending by remember { mutableStateOf(false) }  // захист від подвійного натискання

    var reportsTime by remember(address) { mutableStateOf<String?>(null) }

    // Час оновлення запам'ятовуємо лише тоді, коли сервер відповів
    fun showReports(newReports: ReportsState) {
        reports = newReports
        if (newReports.counts != null) {
            reportsTime = formatMinutes(kyivNow().minuteOfDay())
        }
    }

    val scope = rememberCoroutineScope()

    // Беремо з репозиторію: він живе в App, тож обмеження зберігається при переході між екранами
    var cooldownLeft by remember { mutableStateOf(reportRepository.cooldownLeftMillis()) }

    LaunchedEffect(cooldownLeft > 0) {
        while (cooldownLeft > 0) {
            delay(1_000)
            cooldownLeft = reportRepository.cooldownLeftMillis()
        }
    }

    fun sendReport(hasLight: Boolean) {
        scope.launch {
            sending = true
            showReports(reportRepository.report(address, hasLight))
            cooldownLeft = reportRepository.cooldownLeftMillis()
            sending = false
        }
    }

    // Щохвилини: сервер рахує лише останню годину, тож лічильник змінюється й без натискань
    LaunchedEffect(address) {
        while (true) {
            showReports(reportRepository.refresh(address))
            delay(REPORTS_REFRESH_MILLIS)
        }
    }

    // Зміна reloadKey перезапускає завантаження графіка
    var reloadKey by remember { mutableStateOf(0) }

    LaunchedEffect(address, reloadKey) {
        state = ScheduleState.Loading
        state = try {
            val schedule = repository.loadSchedule(address)
            onScheduleLoaded(schedule)
            ScheduleState.Success(schedule)
        } catch (e: CancellationException) {
            throw e  // скасування (екран закрили) — не помилка
        } catch (e: Exception) {
            ScheduleState.Error(e.message ?: e.toString())
        }
    }

    // F-02: поки показано збережений графік, кожні 15 с тихо пробуємо завантажити свіжий
    val showingCache = (state as? ScheduleState.Success)?.schedule?.fromCache == true
    LaunchedEffect(address, showingCache) {
        while (showingCache) {
            delay(15_000)
            val schedule = try {
                repository.loadSchedule(address)  // без мережі знову поверне кеш
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                continue
            }
            if (!schedule.fromCache) {
                onScheduleLoaded(schedule)
                state = ScheduleState.Success(schedule)  // showingCache стане false — цикл завершиться
                showReports(reportRepository.refresh(address))
            }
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
            is ScheduleState.Success -> ScheduleBlock(
                schedule = current.schedule,
                onRefresh = {
                    reloadKey++
                    scope.launch { showReports(reportRepository.refresh(address)) }
                },
            )
        }

        ReportsBlock(
            reports = reports,
            updatedAt = reportsTime,
            cooldownLeft = cooldownLeft,
            onRefresh = { scope.launch { showReports(reportRepository.refresh(address)) } },
        )

        val canReport = !sending && cooldownLeft == 0L
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ReportButton(
                text = "Є світло",
                icon = Res.drawable.ic_power_on,
                color = slotColor(SlotType.ON),
                enabled = canReport,
                onClick = { sendReport(hasLight = true) },
                modifier = Modifier.weight(1f),
            )
            ReportButton(
                text = "Немає світла",
                icon = Res.drawable.ic_power_off,
                color = slotColor(SlotType.OFF),
                enabled = canReport,
                onClick = { sendReport(hasLight = false) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun ReportButton(
    text: String,
    icon: DrawableResource,
    color: Color,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(48.dp),
        colors = ButtonDefaults.buttonColors(containerColor = color, contentColor = Color.White),
    ) {
        Icon(painterResource(icon), contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(text, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

// "4:05"; округлюємо вгору, щоб не показувати 0:00, поки ще треба чекати
private fun formatCountdown(millis: Long): String {
    val totalSeconds = (millis + 999) / 1000
    val seconds = (totalSeconds % 60).toString().padStart(2, '0')
    return "${totalSeconds / 60}:$seconds"
}

@Composable
private fun ReportsBlock(reports: ReportsState?, updatedAt: String?, cooldownLeft: Long, onRefresh: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text("Позначки черги за останню годину", style = MaterialTheme.typography.titleSmall)

            val counts = reports?.counts
            when {
                reports == null -> Text("Завантаження…")
                counts == null -> Text("Немає зв'язку з сервером позначок")
                else -> Text("Є світло: ${counts.withLight} · Немає світла: ${counts.withoutLight}")
            }

            if (counts != null && updatedAt != null) {
                Text(
                    "Оновлено о $updatedAt. Кожна позначка враховується протягом години",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            // Тут, а не під кнопками — видно одразу, без прокручування
            if (cooldownLeft > 0) {
                Text(
                    "Дякуємо за позначку! Наступну можна надіслати через ${formatCountdown(cooldownLeft)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            if (reports != null && reports.pending > 0) {
                Text(
                    "Не надіслано: ${reports.pending}. Надішлемо, щойно з'явиться зв'язок",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            TextButton(onClick = onRefresh, contentPadding = PaddingValues(0.dp)) {
                Text("Оновити")
            }
        }
    }
}

@Composable
private fun LoadingBlock() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        CircularProgressIndicator(modifier = Modifier.size(24.dp))
        Spacer(Modifier.width(12.dp))
        Text("Завантаження графіка…")
    }
}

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

@Composable
private fun ScheduleBlock(schedule: QueueSchedule, onRefresh: () -> Unit) {
    var now by remember { mutableStateOf(kyivNow()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000)
            now = kyivNow()
        }
    }

    // У збереженому графіку «сьогодні» може виявитися вчорашнім днем — тоді «Зараз» не показуємо
    val minute = now.minuteOfDay()
    val isActualToday = schedule.today.date == now.dateText()
    val currentSlot = if (isActualToday) {
        schedule.today.slots.firstOrNull { minute >= it.start && minute < it.end }
    } else {
        null
    }

    if (schedule.fromCache) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        ) {
            // Вимога F-02; для старого кешу час невідомий
            val updated = schedule.updatedAtMillis?.let { "від ${kyivDateTimeText(it)}" } ?: "збережений раніше"
            Column(modifier = Modifier.padding(start = 12.dp, top = 12.dp, end = 12.dp)) {
                Text(
                    text = "Немає зв'язку з сервером. Показано графік $updated. Оновимо, щойно з'явиться інтернет.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                TextButton(onClick = onRefresh, contentPadding = PaddingValues(0.dp)) {
                    Text("Оновити")
                }
            }
        }
    }

    if (currentSlot != null) {
        StatusCard(currentSlot, minute)
    }
    DayCard(
        title = dayTitle(schedule.today.date, now, default = "Сьогодні"),
        day = schedule.today,
        nowMinute = if (isActualToday) minute else null,
    )
    DayCard(title = dayTitle(schedule.tomorrow.date, now, default = "Завтра"), day = schedule.tomorrow)
}

// За датою, а не позицією: у кеші «сьогодні» може бути минулим днем. Порожня дата — ще не опубліковано
private fun dayTitle(date: String, now: LocalDateTime, default: String): String {
    val today = now.date
    return when (date) {
        "" -> default
        today.dateText() -> "Сьогодні · $date"
        today.plus(1, DateTimeUnit.DAY).dateText() -> "Завтра · $date"
        else -> date
    }
}

@Composable
private fun StatusCard(slot: OutageSlot, minute: Int) {
    val color = slotColor(slot.type)
    val icon = if (slot.type == SlotType.ON) Res.drawable.ic_power_on else Res.drawable.ic_power_off
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.12f)),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(color, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(painterResource(icon), contentDescription = null, tint = Color.White, modifier = Modifier.size(28.dp))
            }
            Spacer(Modifier.width(16.dp))
            Column {
                Text("Зараз · ${formatMinutes(minute)}", color = color)
                Text(
                    text = "${slotLabel(slot.type).replaceFirstChar { it.uppercase() }} до ${formatMinutes(slot.end)}",
                    color = color,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                Text(timeLeftText(slot.end - minute), color = color)
            }
        }
    }
}

@Composable
private fun DayCard(title: String, day: DaySchedule, nowMinute: Int? = null) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium)

            if (day.slots.isEmpty()) {
                Text("Графік ще не опубліковано")
            } else {
                DayTimeline(day, nowMinute = nowMinute)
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

private const val REPORTS_REFRESH_MILLIS = 60_000L
