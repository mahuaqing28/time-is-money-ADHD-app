package com.example.timeismoney.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Composable
fun EnergySlider(
    currentLevel: Int,
    onLevelChanged: (Int) -> Unit
) {
    // 动画状态：0f 到 1f
    var animationProgress by remember { mutableStateOf(0f) }

    // 监听 currentLevel 的变化
    // 每当 level 改变（滑动停止），重启 3 秒动画
    LaunchedEffect(currentLevel) {
        animationProgress = 0f
        // 使用 animateTo 在 3 秒内平滑变到 1f
        androidx.compose.animation.core.animate(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = androidx.compose.animation.core.tween(durationMillis = 3000)
        ) { value, _ ->
            animationProgress = value
        }
    }

    Column(modifier = Modifier.padding(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Default.ElectricBolt,
                contentDescription = null,
                tint = if (animationProgress < 1f) Color.Cyan else Color(0xFFFFD600),
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = when(currentLevel) {
                    1 -> "🔋 彻底枯竭"
                    2 -> "🪫 低电量"
                    3 -> "😐 平稳"
                    4 -> "⚡ 能量充沛"
                    5 -> "🔥 巅峰状态"
                    else -> "记录能量"
                },
                style = MaterialTheme.typography.labelLarge
            )
        }

        Slider(
            value = currentLevel.toFloat(),
            onValueChange = { onLevelChanged(it.toInt()) },
            valueRange = 1f..5f,
            steps = 3
        )

        // 🔥 确认动画：呼吸进度条
        if (animationProgress > 0f && animationProgress < 1f) {
            LinearProgressIndicator(
                progress = { animationProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .clip(RoundedCornerShape(1.dp)),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
                trackColor = Color.Transparent,
            )
            Text(
                "正在同步感知...",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
                modifier = Modifier.align(Alignment.End)
            )
        } else if (animationProgress == 1f) {
            // 写入成功后的短暂提示
            Text(
                "✅ 已记录状态",
                style = MaterialTheme.typography.labelSmall,
                color = Color.Gray,
                modifier = Modifier.align(Alignment.End)
            )
        }
    }
}