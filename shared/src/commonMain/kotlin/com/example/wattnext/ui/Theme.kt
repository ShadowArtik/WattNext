package com.example.wattnext.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Тема «Спокій»: бірюзова, нейтральна, у світлому й темному варіантах. Усі кольори застосунку зібрані тут.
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

// Темна версія «Спокою»: глибокий синій фон (як нічне небо), світла блакитно-бірюзова для кнопок.
// Ролі ті самі, що у світлій схемі, — змінюються лише значення, тож екрани нічого не знають про тему
private val CalmDarkColors = darkColorScheme(
    primary = Color(0xFF7DD3E0),                // у темній темі основний колір світлий — щоб вирізнявся на темному
    onPrimary = Color(0xFF00363F),
    primaryContainer = Color(0xFF12485A),
    onPrimaryContainer = Color(0xFFBEE8F2),

    secondary = Color(0xFFB3C7D6),
    onSecondary = Color(0xFF1D3140),
    secondaryContainer = Color(0xFF2B3F50),
    onSecondaryContainer = Color(0xFFCFE4F2),

    background = Color(0xFF0E1621),
    onBackground = Color(0xFFDCE3EA),
    surface = Color(0xFF0E1621),
    onSurface = Color(0xFFDCE3EA),
    onSurfaceVariant = Color(0xFFA8B8C8),

    // Картки трохи світліші за фон — так вони видні як окремі блоки
    surfaceVariant = Color(0xFF1E2A38),
    surfaceContainerLowest = Color(0xFF0A111A),
    surfaceContainerLow = Color(0xFF141D29),
    surfaceContainer = Color(0xFF18222F),
    surfaceContainerHigh = Color(0xFF1D2836),
    surfaceContainerHighest = Color(0xFF232F3E),

    outline = Color(0xFF6E8396),
    outlineVariant = Color(0xFF2E3C4C),

    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
)

// Тема застосунку: обгортка над MaterialTheme з нашими кольорами.
// darkTheme — чи вмикати темну схему; за замовчуванням так, як налаштована система (телефон чи Windows)
@Composable
fun WattNextTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val colors = if (darkTheme) CalmDarkColors else CalmColors
    MaterialTheme(colorScheme = colors, content = content)
}
