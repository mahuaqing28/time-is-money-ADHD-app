package com.example.timeismoney.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random
import androidx.compose.ui.draw.shadow

// === 1. 玻璃拟态卡片 ===
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Box(
        modifier = modifier
            // 1. 弥散光晕 (Glow): 使用深紫色作为阴影，模拟发光效果
            .shadow(
                elevation = 16.dp,
                shape = RoundedCornerShape(24.dp),
                spotColor = Color(0xFF7C4DFF).copy(alpha = 0.4f), // 强烈的紫色光晕
                ambientColor = Color(0xFF7C4DFF).copy(alpha = 0.2f)
            )
            .clip(RoundedCornerShape(24.dp))
            // 2. 玻璃背景渐变: 仿照图片的左上白 -> 右下紫
            .background(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0xFFF8FDFF).copy(alpha = 0.85f), // 左上: 极淡的冷白 (高光区)
                        Color(0xFFF3E5F5).copy(alpha = 0.7f),  // 中间: 淡紫过渡
                        Color(0xFFE0C3FC).copy(alpha = 0.6f),  // 右中: 薰衣草紫
                        Color(0xFFD1C4E9).copy(alpha = 0.6f)   // 右下: 深一点的紫
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
                )
            )
            // 3. 晶莹边框: 模拟玻璃边缘的反光
            .border(
                width = 1.5.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.9f),       // 左上: 强烈的白光
                        Color.White.copy(alpha = 0.4f),       // 中间: 渐弱
                        Color(0xFFD1C4E9).copy(alpha = 0.2f)  // 右下: 融入背景的紫
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
                ),
                shape = RoundedCornerShape(24.dp)
            )
    ) {
        // 4. 内容容器
        Column(
            modifier = Modifier.padding(24.dp),
            content = content
        )
    }
}

// === 2. 烟花粒子动画 Checkbox ===
@Composable
fun FireworksCheckbox(
    checked: Boolean,
    onCheckedChange: () -> Unit,
    modifier: Modifier = Modifier
) {
    // 使用 rememberUpdatedState 确保回调是最新的
    val currentOnCheckedChange by rememberUpdatedState(onCheckedChange)

    // 控制动画播放的独立状态
    var triggerAnim by remember { mutableStateOf(false) }

    // 当 checked 变为 true 时，重置并触发动画
    LaunchedEffect(checked) {
        if (checked) {
            triggerAnim = false // 先重置
            delay(10) // 给一点时间让重置生效
            triggerAnim = true // 再触发
        }
    }

    Box(
        modifier = modifier
            .clickable {
                currentOnCheckedChange()
                // 点击时如果变成了 checked，也手动触发一下以防万一
                if (!checked) triggerAnim = true
            }
            .size(48.dp), // 🔥 增加点击区域大小，给烟花留出空间
        contentAlignment = Alignment.Center
    ) {
        // 图标层 (放在中间)
        Icon(
            imageVector = if (checked) Icons.Default.Check else Icons.Outlined.Circle,
            contentDescription = null,
            tint = if (checked) MaterialTheme.colorScheme.primary else Color.Gray,
            modifier = Modifier.size(24.dp)
        )

        // 粒子层 (放在最上面，且不拦截点击)
        if (triggerAnim) {
            ExplosionEffects()
        }
    }
}

@Composable
fun ExplosionEffects() {
    // 增加粒子数量到 20 个
    val particles = remember { List(20) { Particle() } }

    // 使用 Animatable 手动控制动画，比 Transition 更灵活
    val progress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 800, easing = LinearOutSlowInEasing)
        )
    }

    // 如果动画播完了，就不画了
    if (progress.value < 1f) {
        Canvas(modifier = Modifier.fillMaxSize()) { // 填满父容器 (48dp)
            val center = center
            val currentProgress = progress.value

            particles.forEach { particle ->
                // 增加扩散范围
                val distance = currentProgress * 40.dp.toPx() * particle.speed

                val x = (center.x + cos(particle.angle) * distance).toFloat()
                val y = (center.y + sin(particle.angle) * distance).toFloat()

                val radius = 3.dp.toPx() * (1 - currentProgress)

                drawCircle(
                    color = particle.color,
                    radius = radius,
                    center = Offset(x, y),
                    alpha = 1 - currentProgress
                )
            }
        }
    }
}

data class Particle(
    val angle: Double = Random.nextDouble(0.0, 2 * Math.PI),
    val speed: Float = Random.nextDouble(0.5, 1.5).toFloat(),
    val color: Color = listOf(Color.Red, Color.Yellow, Color.Blue, Color.Green, Color.Magenta).random()
)