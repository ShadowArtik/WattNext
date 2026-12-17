package com.example.wattnext.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.wattnext.data.ReminderSettings
import com.example.wattnext.data.ThemeMode

// Варіанти часу попередження, хвилини
private val reminderOptions = listOf(15, 30, 60)

// Варіанти теми та їхні підписи
private val themeOptions = listOf(
    ThemeMode.SYSTEM to "Як у системі",
    ThemeMode.LIGHT to "Світла",
    ThemeMode.DARK to "Темна",
)

// Екран налаштувань: нагадування (увімкнення й час попередження) та тема оформлення
@Composable
fun SettingsScreen(
    settings: ReminderSettings,
    onSettingsChange: (ReminderSettings) -> Unit,
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Налаштування", style = MaterialTheme.typography.titleLarge)

        // Перемикач нагадувань
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Нагадування про відключення")
            Switch(
                checked = settings.enabled,
                onCheckedChange = { onSettingsChange(settings.copy(enabled = it)) },
            )
        }

        // Час попередження показуємо, лише коли нагадування увімкнені
        if (settings.enabled) {
            Text("Попереджати за", style = MaterialTheme.typography.titleSmall)
            Column(modifier = Modifier.selectableGroup()) {
                reminderOptions.forEach { minutes ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(
                                selected = settings.minutesBefore == minutes,
                                onClick = { onSettingsChange(settings.copy(minutesBefore = minutes)) },
                                role = Role.RadioButton,
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = settings.minutesBefore == minutes, onClick = null)
                        Text("$minutes хв")
                    }
                }
            }
            Text(
                "Сповіщення надходитиме за ${settings.minutesBefore} хв до початку відключення (на Android).",
                style = MaterialTheme.typography.bodySmall,
            )
        }

        // Вибір теми: той самий прийом із RadioButton, що й для часу попередження
        Text("Тема оформлення", style = MaterialTheme.typography.titleSmall)
        Column(modifier = Modifier.selectableGroup()) {
            themeOptions.forEach { (mode, title) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .selectable(
                            selected = themeMode == mode,
                            onClick = { onThemeModeChange(mode) },
                            role = Role.RadioButton,
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(selected = themeMode == mode, onClick = null)
                    Text(title)
                }
            }
        }
    }
}
