package com.example.wattnext.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

// Регіони, які підтримує застосунок
private val regions = listOf("м. Київ", "Дніпропетровська область")

// Оператори Дніпропетровщини (у Києві оператор один)
private val dniproOperators = listOf("ДТЕК Дніпровські електромережі", "ЦЕК")

// Черги: у Києві групи 1.1–60.1, на Дніпропетровщині 1.1–6.2
private val kyivQueues = (1..60).map { "$it.1" }
private val dniproQueues = (1..6).flatMap { listOf("$it.1", "$it.2") }

// Екран «Моя адреса»: пошук черги за адресою або ручний вибір черги
@Composable
fun AddressScreen(onSave: (String) -> Unit) {
    var region by remember { mutableStateOf(regions[0]) }
    var city by remember { mutableStateOf("") }
    var street by remember { mutableStateOf("") }
    var house by remember { mutableStateOf("") }
    var foundQueue by remember { mutableStateOf<String?>(null) }

    var manualMode by remember { mutableStateOf(false) }
    var operator by remember { mutableStateOf(dniproOperators[0]) }
    var manualQueue by remember { mutableStateOf(kyivQueues[0]) }
    var queueMenuOpen by remember { mutableStateOf(false) }

    val isDnipro = region == regions[1]
    val queues = if (isDnipro) dniproQueues else kyivQueues

    // Кнопку пошуку можна натиснути, лише коли заповнені потрібні поля
    val addressFilled = street.isNotBlank() && house.isNotBlank() && (!isDnipro || city.isNotBlank())

    // Черга, яку збережемо: знайдена за адресою або вибрана вручну
    val resultQueue = if (manualMode) manualQueue else foundQueue

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Моя адреса", style = MaterialTheme.typography.titleLarge)

        // Вибір регіону
        Text("Регіон", style = MaterialTheme.typography.titleSmall)
        Column(modifier = Modifier.selectableGroup()) {
            regions.forEach { option ->
                RadioOption(text = option, selected = region == option) {
                    region = option
                    foundQueue = null
                    manualQueue = if (option == regions[1]) dniproQueues[0] else kyivQueues[0]
                }
            }
        }

        // Перемикач режиму: за адресою або вручну
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Обрати чергу вручну")
            Switch(checked = manualMode, onCheckedChange = { manualMode = it })
        }

        if (!manualMode) {
            // Пошук за адресою; місто потрібне лише для Дніпропетровщини
            if (isDnipro) {
                OutlinedTextField(
                    value = city,
                    onValueChange = { city = it; foundQueue = null },
                    label = { Text("Місто") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            OutlinedTextField(
                value = street,
                onValueChange = { street = it; foundQueue = null },
                label = { Text("Вулиця") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = house,
                onValueChange = { house = it; foundQueue = null },
                label = { Text("Будинок") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                onClick = {
                    // Тестовий результат; на етапі 2 тут буде запит до API YASNO
                    foundQueue = if (isDnipro) "5.1" else "20.1"
                },
                enabled = addressFilled,
            ) {
                Text("Знайти чергу")
            }
            foundQueue?.let { queue ->
                Text("Ваша черга: $queue", style = MaterialTheme.typography.titleMedium)
            }
        } else {
            // Ручний вибір: для Дніпропетровщини спершу оператор
            if (isDnipro) {
                Text("Оператор", style = MaterialTheme.typography.titleSmall)
                Text("Вказано у вашому рахунку за електроенергію", style = MaterialTheme.typography.bodySmall)
                Column(modifier = Modifier.selectableGroup()) {
                    dniproOperators.forEach { option ->
                        RadioOption(text = option, selected = operator == option) { operator = option }
                    }
                }
            }

            // Список черг у випадному меню
            Text("Черга", style = MaterialTheme.typography.titleSmall)
            Box {
                OutlinedButton(onClick = { queueMenuOpen = true }) {
                    Text("Черга $manualQueue")
                }
                DropdownMenu(
                    expanded = queueMenuOpen,
                    onDismissRequest = { queueMenuOpen = false },
                ) {
                    queues.forEach { queue ->
                        DropdownMenuItem(
                            text = { Text(queue) },
                            onClick = {
                                manualQueue = queue
                                queueMenuOpen = false
                            },
                        )
                    }
                }
            }
        }

        // Збереження: формуємо підпис для головного екрана й повертаємося на нього
        Button(
            onClick = {
                val place = if (isDnipro) "Дніпропетровська обл." else "Київ"
                val details = when {
                    manualMode && isDnipro -> operator
                    manualMode -> null
                    isDnipro -> "$city, $street, $house"
                    else -> "$street, $house"
                }
                val parts = listOfNotNull(place, details, "черга $resultQueue")
                onSave(parts.joinToString(" · "))
            },
            enabled = resultQueue != null,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Зберегти")
        }
    }
}

// Рядок із радіокнопкою: натискання на весь рядок вибирає варіант
@Composable
private fun RadioOption(text: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected = selected, onClick = onClick, role = Role.RadioButton),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null)
        Text(text)
    }
}
