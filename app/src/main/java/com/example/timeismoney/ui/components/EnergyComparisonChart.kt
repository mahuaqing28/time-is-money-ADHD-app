package com.example.timeismoney.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.timeismoney.data.EnergyRecord

@Composable
fun EnergyComparisonChart(today: List<EnergyRecord>, lastWeek: List<EnergyRecord>) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val lastWeekColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)

    Canvas(modifier = Modifier.fillMaxSize()) {
        val width = size.width
        val height = size.height

        // 绘制逻辑函数：根据数据绘制路径
        fun drawEnergyLine(records: List<EnergyRecord>, isDashed: Boolean) {
            if (records.size < 2) return

            val path = Path()
            val spacing = width / (records.size - 1)

            records.forEachIndexed { index, record ->
                val x = index * spacing
                val y = height - ((record.level - 1) / 4f * height)
                if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }

            drawPath(
                path = path,
                color = if (isDashed) lastWeekColor else primaryColor,
                style = Stroke(
                    width = if (isDashed) 2.dp.toPx() else 4.dp.toPx(),
                    // 如果是上周，使用虚线效果
                    pathEffect = if (isDashed) PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f) else null
                )
            )
        }

        // 先画上周的虚线
        drawEnergyLine(lastWeek, isDashed = true)
        // 后画今天的实线（压在上面）
        drawEnergyLine(today, isDashed = false)
    }
}