package com.example.wattnext.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.wattnext.data.AddressChoice
import com.example.wattnext.data.AddressRepository
import com.example.wattnext.data.FoundQueue
import com.example.wattnext.data.Operator
import com.example.wattnext.data.UserAddress
import kotlinx.coroutines.delay
import kotlin.coroutines.cancellation.CancellationException

// Регіони, які підтримує застосунок
private val regions = listOf("м. Київ", "Дніпропетровська область")

// Оператори Дніпропетровщини (у Києві оператор один)
private val dniproOperators = listOf(Operator.DNIPRO_DTEK, Operator.DNIPRO_CEK)

// Черги кожного оператора (перевірено за відповідями YASNO)
private fun queuesOf(operator: Operator): List<String> = when (operator) {
    Operator.KYIV -> (1..60).map { "$it.1" }                               // 1.1 … 60.1
    Operator.DNIPRO_DTEK -> (1..18).map { "$it.1" }                        // 1.1 … 18.1
    Operator.DNIPRO_CEK -> (1..6).flatMap { listOf("$it.1", "$it.2") }     // 1.1, 1.2 … 6.2
}

// Екран «Моя адреса»: пошук черги за адресою через API або ручний вибір черги
@Composable
fun AddressScreen(
    repository: AddressRepository,
    onSave: (UserAddress) -> Unit,
) {
    var region by remember { mutableStateOf(regions[0]) }
    var manualMode by remember { mutableStateOf(false) }

    // Пошук за адресою: вибрані місто, вулиця, будинок (null — ще не вибрано)
    var city by remember { mutableStateOf<AddressChoice?>(null) }
    var street by remember { mutableStateOf<AddressChoice?>(null) }
    var house by remember { mutableStateOf<AddressChoice?>(null) }

    // Результат пошуку черги та повідомлення («Шукаємо…» або помилка)
    var found by remember { mutableStateOf<FoundQueue?>(null) }
    var findMessage by remember { mutableStateOf<String?>(null) }

    // Ручний вибір: оператор (лише для Дніпропетровщини) і черга
    var operator by remember { mutableStateOf(dniproOperators[0]) }
    var manualQueue by remember { mutableStateOf(queuesOf(Operator.KYIV).first()) }
    var queueMenuOpen by remember { mutableStateOf(false) }

    val isDnipro = region == regions[1]
    val regionOperators = if (isDnipro) dniproOperators else listOf(Operator.KYIV)
    val manualOperator = if (isDnipro) operator else Operator.KYIV

    // Щойно вибрано будинок — запитуємо його чергу
    LaunchedEffect(house) {
        found = null
        findMessage = null
        val selectedStreet = street ?: return@LaunchedEffect
        val selectedHouse = house ?: return@LaunchedEffect

        findMessage = "Шукаємо чергу…"
        try {
            found = repository.findQueue(city, selectedStreet, selectedHouse)
            findMessage = null
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            findMessage = "Не вдалося знайти чергу: ${e.message}"
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Моя адреса", style = MaterialTheme.typography.titleLarge)

        // Вибір регіону; при зміні регіону скидаємо все вибране раніше
        Text("Регіон", style = MaterialTheme.typography.titleSmall)
        Column(modifier = Modifier.selectableGroup()) {
            regions.forEach { option ->
                RadioOption(text = option, selected = region == option) {
                    region = option
                    city = null
                    street = null
                    house = null
                    val newOperator = if (option == regions[1]) operator else Operator.KYIV
                    manualQueue = queuesOf(newOperator).first()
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
            // key(region): при зміні регіону поля нижче створюються заново — порожніми
            key(region) {
                // Місто — лише для Дніпропетровщини
                if (isDnipro) {
                    AddressField(
                        label = "Місто",
                        minLength = 2,
                        search = { query -> repository.searchCities(regionOperators, query) },
                        onSelect = { choice ->
                            city = choice
                            street = null
                            house = null
                        },
                    )
                }

                // Вулиця — у Києві одразу, на Дніпропетровщині після вибору міста
                if (!isDnipro || city != null) {
                    val selectedCity = city
                    key(selectedCity) {
                        AddressField(
                            label = "Вулиця",
                            minLength = 2,
                            search = { query -> repository.searchStreets(regionOperators, selectedCity, query) },
                            onSelect = { choice ->
                                street = choice
                                house = null
                            },
                        )
                    }
                }

                // Будинок — після вибору вулиці
                val selectedStreet = street
                if (selectedStreet != null) {
                    key(selectedStreet) {
                        AddressField(
                            label = "Будинок",
                            minLength = 1,
                            search = { query -> repository.searchHouses(city, selectedStreet, query) },
                            onSelect = { choice -> house = choice },
                        )
                    }
                }
            }

            // Результат пошуку черги
            findMessage?.let { Text(it) }
            found?.let { result ->
                Text("Ваша черга: ${result.queue}", style = MaterialTheme.typography.titleMedium)
                if (isDnipro) {
                    Text("Оператор: ${result.operator.title}", style = MaterialTheme.typography.bodySmall)
                }
            }
        } else {
            // Ручний вибір: для Дніпропетровщини спершу оператор
            if (isDnipro) {
                Text("Оператор", style = MaterialTheme.typography.titleSmall)
                Text("Вказано у вашому рахунку за електроенергію", style = MaterialTheme.typography.bodySmall)
                Column(modifier = Modifier.selectableGroup()) {
                    dniproOperators.forEach { option ->
                        RadioOption(text = option.title, selected = operator == option) {
                            operator = option
                            manualQueue = queuesOf(option).first()
                        }
                    }
                }
            }

            // Список черг вибраного оператора у випадному меню
            Text("Черга", style = MaterialTheme.typography.titleSmall)
            Box {
                OutlinedButton(onClick = { queueMenuOpen = true }) {
                    Text("Черга $manualQueue")
                }
                DropdownMenu(
                    expanded = queueMenuOpen,
                    onDismissRequest = { queueMenuOpen = false },
                ) {
                    queuesOf(manualOperator).forEach { queue ->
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

        // Збереження: передаємо адресу в App, і він повертає нас на головний екран
        Button(
            onClick = {
                if (manualMode) {
                    val details = if (isDnipro) manualOperator.title else null
                    onSave(UserAddress(operator = manualOperator, queue = manualQueue, details = details))
                } else {
                    found?.let { result ->
                        val details = listOfNotNull(city?.name, street?.name, house?.name).joinToString(", ")
                        onSave(UserAddress(operator = result.operator, queue = result.queue, details = details))
                    }
                }
            },
            enabled = manualMode || found != null,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Зберегти")
        }
    }
}

// Поле введення з підказками: користувач друкує, через паузу йде запит, і з'являється список варіантів
@Composable
private fun AddressField(
    label: String,
    minLength: Int,
    search: suspend (String) -> List<AddressChoice>,
    onSelect: (AddressChoice?) -> Unit,
) {
    var text by remember { mutableStateOf("") }
    var chosen by remember { mutableStateOf(false) }   // true — текст узято з підказки
    var suggestions by remember { mutableStateOf<List<AddressChoice>>(emptyList()) }
    var message by remember { mutableStateOf<String?>(null) }

    // Перезапускається після кожної зміни тексту; попередній запуск при цьому скасовується
    LaunchedEffect(text) {
        suggestions = emptyList()
        message = null
        val query = text.trim()
        if (chosen || query.length < minLength) return@LaunchedEffect

        // Пауза: якщо користувач друкує далі, цей запуск скасується і запит не піде
        delay(400)
        message = "Пошук…"
        try {
            suggestions = search(query).take(8)
            message = if (suggestions.isEmpty()) "Нічого не знайдено" else null
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            message = "Помилка пошуку: ${e.message}"
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        OutlinedTextField(
            value = text,
            onValueChange = {
                text = it
                chosen = false
                onSelect(null)  // текст змінено — попередній вибір більше не дійсний
            },
            label = { Text(label) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        message?.let { Text(it, style = MaterialTheme.typography.bodySmall) }

        if (suggestions.isNotEmpty()) {
            Card(modifier = Modifier.fillMaxWidth()) {
                suggestions.forEach { choice ->
                    Text(
                        text = choice.name,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                chosen = true
                                text = choice.name
                                onSelect(choice)
                            }
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                    )
                }
            }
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
