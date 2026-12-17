package com.example.wattnext.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.painter.Painter
import org.jetbrains.compose.resources.painterResource
import wattnext.shared.generated.resources.Res
import wattnext.shared.generated.resources.ic_app

// Іконка застосунку для вікна на ПК. Ресурси (Res) доступні лише всередині модуля shared,
// тому desktopApp отримує іконку через цю функцію
@Composable
fun appIcon(): Painter = painterResource(Res.drawable.ic_app)
