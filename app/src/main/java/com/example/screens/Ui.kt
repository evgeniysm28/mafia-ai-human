package com.example.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Строка кнопок/чипов, которая не ломает текст по одной букве.
 *
 * Если кнопки не влезают в ширину экрана, Compose сжимает их до нулевой ширины,
 * и подпись превращается в вертикальную «капсулу» на всю высоту. Здесь дети
 * измеряются без ограничения по ширине, а сама строка прокручивается по горизонтали.
 *
 * Внимание: внутрь нельзя класть детей с Modifier.weight() — в прокручиваемой
 * строке вес не работает. Для пар «поле + поле» используйте обычный Row.
 */
@Composable
fun BtnRow(
    modifier: Modifier = Modifier,
    spacing: Dp = 8.dp,
    content: @Composable RowScope.() -> Unit
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(spacing),
        verticalAlignment = Alignment.CenterVertically,
        content = content
    )
}
