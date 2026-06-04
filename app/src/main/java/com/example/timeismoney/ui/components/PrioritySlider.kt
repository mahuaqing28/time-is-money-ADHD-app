package com.example.timeismoney.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

@Composable
fun PrioritySlider(
    priority: Int,
    onPriorityChange: (Int) -> Unit
) {
    val priorityText = when (priority) {
        1 -> "最低"
        2 -> "较低"
        3 -> "普通"
        4 -> "高"
        5 -> "紧急"
        else -> "未知"
    }

    val themeColor = when (priority) {
        5 -> Color(0xFFFF5252)
        4 -> Color(0xFFFFAB40)
        else -> MaterialTheme.colorScheme.primary
    }

    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("优先级", style = MaterialTheme.typography.labelLarge, color = Color.Gray)
            Text(priorityText, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = themeColor)
        }

        Slider(
            value = priority.toFloat(),
            onValueChange = { onPriorityChange(it.roundToInt()) },
            valueRange = 1f..5f,
            steps = 3,
            colors = SliderDefaults.colors(
                thumbColor = themeColor,
                activeTrackColor = themeColor.copy(alpha = 0.6f),
                inactiveTickColor = Color.LightGray
            )
        )
    }
}