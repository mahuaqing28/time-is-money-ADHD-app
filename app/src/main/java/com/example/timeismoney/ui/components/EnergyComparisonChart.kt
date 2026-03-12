package com.example.timeismoney.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.example.timeismoney.data.EnergyRecord


fun getXOffset(timestamp: Long, width: Float): Float {
    val calendar = java.util.Calendar.getInstance().apply { timeInMillis = timestamp }
    val hours = calendar.get(java.util.Calendar.HOUR_OF_DAY)
    val minutes = calendar.get(java.util.Calendar.MINUTE)
    // 计算当天已过去的分钟总数 (0 到 1440)
    val totalMinutesInDay = hours * 60 + minutes
    // 映射到 Canvas 宽度 (0f 到 width)
    return (totalMinutesInDay / 1440f) * width
}
@Composable
fun EnergyComparisonChart(
    today: List<EnergyRecord>,
    lastWeek: List<EnergyRecord>,
    onPointClick: (EnergyRecord) -> Unit
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val lastWeekColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
    val todayPointsMap = remember { mutableMapOf<Offset, EnergyRecord>() }

    // 建议增加：使用 TextMeasurer 或保持 nativeCanvas 但确保外部有 padding
    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .padding(bottom = 24.dp, start = 16.dp, end = 16.dp) // 🔥 增加 Padding 确保标签可见
            .pointerInput(today) {
                detectTapGestures { tapOffset ->
                    val hit = todayPointsMap.keys.find { (it - tapOffset).getDistance() < 60f }
                    hit?.let { onPointClick(todayPointsMap[it]!!) }
                }
            }
    ) {
        val width = size.width
        val height = size.height
        todayPointsMap.clear()

        // 1. 绘制背景刻度线
        val timeSteps = listOf(0, 6, 12, 18, 24)
        timeSteps.forEach { hour ->
            val x = (hour / 24f) * width

            drawLine(
                color = Color.Gray.copy(alpha = 0.2f),
                start = Offset(x, 0f),
                end = Offset(x, height),
                strokeWidth = 1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
            )

            // 绘制文字
            drawContext.canvas.nativeCanvas.drawText(
                String.format("%02d:00", hour),
                x, // 移除 -30f，改为在 Paint 中设置 TextAlign.CENTER
                height + 40f,
                android.graphics.Paint().apply {
                    color = android.graphics.Color.GRAY
                    textSize = 28f
                    textAlign = android.graphics.Paint.Align.CENTER // 🔥 这样文字会自动居中
                    alpha = 180
                }
            )
        }

        // 2. 内部逻辑函数
        fun drawEnergyLine(records: List<EnergyRecord>, isDashed: Boolean) {
            if (records.isEmpty()) return
            val path = Path()
            val sortedRecords = records.sortedBy { it.timestamp }

            sortedRecords.forEachIndexed { index, record ->
                val x = getXOffset(record.timestamp, width)
                // 优化：Y 轴留一点边距，不要顶到最上面
                val y = height - ((record.level - 1) / 4f * (height * 0.9f) + (height * 0.05f))
                val currentOffset = Offset(x, y)

                if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)

                if (!isDashed) {
                    todayPointsMap[currentOffset] = record
                    drawCircle(color = primaryColor, radius = 5.dp.toPx(), center = currentOffset)
                }
            }

            drawPath(
                path = path,
                color = if (isDashed) lastWeekColor else primaryColor,
                style = Stroke(
                    width = if (isDashed) 2.dp.toPx() else 4.dp.toPx(),
                    pathEffect = if (isDashed) PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f) else null
                )
            )
        }

        // 3. 执行绘制
        drawEnergyLine(lastWeek, isDashed = true)
        drawEnergyLine(today, isDashed = false)
    }
}