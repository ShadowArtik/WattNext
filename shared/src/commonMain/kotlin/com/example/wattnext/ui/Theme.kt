package com.example.wattnext.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Тема «Спокій»: бірюзова, нейтральна. Усі кольори застосунку зібрані тут, в одному місці.
// Екрани беруть кольори з MaterialTheme.colorScheme, тож зміна тут перефарбовує весь застосунок
private val CalmColors = lightColorScheme(
    // Основний колір: активні кнопки, перемикачі, посилання «Оновити»
    primary = Color(0xFF0F6E66),
    onPrimary = Color.White,                    // текст на основному кольорі
    primaryContainer = Color(0xFFB9E3DD),       // світла бірюза для виділених елементів
    onPrimaryContainer = Color(0xFF0B3B36),

    // Другорядний колір: плашка «Немає зв'язку», підказки
    secondary = Color(0xFF4E6E6B),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD3E8E5),
    onSecondaryContainer = Color(0xFF10302E),

    // Фон екрана і текст на ньому
    background = Color(0xFFF4F8F8),
    onBackground = Color(0xFF10302E),
    surface = Color(0xFFF4F8F8),
    onSurface = Color(0xFF10302E),
    onSurfaceVariant = Color(0xFF4E6E6B),       // приглушений текст (підписи, адреса)

    // Картки (Card за замовчуванням бере surfaceContainerHighest) та інші поверхні
    surfaceVariant = Color(0xFFE4EEEE),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF0F6F6),
    surfaceContainer = Color(0xFFEBF3F3),
    surfaceContainerHigh = Color(0xFFE7F0F0),
    surfaceContainerHighest = Color(0xFFE4EEEE),

    // Рамки (OutlinedButton) і роздільники
    outline = Color(0xFF8AA5A2),
    outlineVariant = Color(0xFFD5E3E2),

    // Помилки: «Не надіслано», картка «Не вдалося завантажити графік»
    error = Color(0xFFBA2F2B),
    onError = Color.White,
    errorContainer = Color(0xFFFADBD8),
    onErrorContainer = Color(0xFF5C1210),
)

// Тема застосунку: обгортка над MaterialTheme з нашими кольорами
@Composable
fun WattNextTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = CalmColors, content = content)
}
