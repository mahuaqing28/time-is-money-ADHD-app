package com.example.timeismoney.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

@Composable
fun EnergySlider(
    onLevelChanged: (Int) -> Unit,
    lastRecordTimestamp: Long
) {
    // 内部滑块的即时位置（0f 代表初始位置，1-5 代表能量等级）
    var sliderValue by remember { mutableStateOf(0f) }
    var noteText by remember { mutableStateOf("") }
    var lastUserActionTime by remember { mutableStateOf(0L) }
    var animationProgress by remember { mutableStateOf(1f) }

    // 动画逻辑：仅在 lastUserActionTime 变化时触发
    LaunchedEffect(lastUserActionTime) {
        if (lastUserActionTime == 0L) return@LaunchedEffect
        animationProgress = 0f
        androidx.compose.animation.core.animate(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = androidx.compose.animation.core.tween(durationMillis = 3000)
        ) { value, _ -> animationProgress = value }
    }

    Column(modifier = Modifier.padding(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Default.ElectricBolt,
                contentDescription = null,
                tint = if (animationProgress < 1f) Color.Cyan else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = when (sliderValue.toInt()) {
                    0 -> "⬅️ 拖动滑块记录当前能量"
                    1 -> "🔋 彻底枯竭"
                    2 -> "🪫 低电量"
                    3 -> "😐 平稳"
                    4 -> "⚡ 能量充沛"
                    5 -> "🔥 巅峰状态"
                    else -> ""
                },
                style = MaterialTheme.typography.labelLarge,
                color = if (sliderValue == 0f) Color.Gray else MaterialTheme.colorScheme.onSurface
            )
        }

        // 使用交互式 Slider
        Slider(
            value = sliderValue,
            onValueChange = { sliderValue = it },
            // 当用户松开滑块时触发
            onValueChangeFinished = {
                val selectedLevel = sliderValue.toInt()
                val now = System.currentTimeMillis()
                if (selectedLevel > 0) {
                    // 1. 触发记录逻辑
                    onLevelChanged(selectedLevel)
                    // 2. 触发确认动画信号
                    if (now - lastRecordTimestamp >= 5 * 60 * 1000) {
                        // 1. 只有满足冷却时间，才更新这个信号，从而触发 LaunchedEffect 动画
                        lastUserActionTime = now
                    }
                }
                // 🔥 3. 自动回弹：松手后滑块归零
                sliderValue = 0f
            },
            valueRange = 0f..5f,
            steps = 4, // 0, 1, 2, 3, 4, 5
            colors = SliderDefaults.colors(
                thumbColor = if (sliderValue == 0f) Color.LightGray else MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
            )
        )

        // 确认动画 UI
        Box(modifier = Modifier.fillMaxWidth().height(24.dp)) {
            if (animationProgress < 1f) {
                Column {
                    LinearProgressIndicator(
                        progress = { animationProgress },
                        modifier = Modifier.fillMaxWidth().height(2.dp).clip(RoundedCornerShape(1.dp)),
                        color = Color.Cyan
                    )
                    Text("感知已发送，3秒内可再次滑动覆盖...",
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.align(Alignment.End))
                }
            } else if (lastUserActionTime > 0L) {
                Text("✅ 状态已入库",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.Gray,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.End)
            }
        }
    }
}