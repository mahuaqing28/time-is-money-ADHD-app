package com.example.timeismoney.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import java.util.Calendar

private val AppGreen = Color(0xFF0F766E)
private val AppGreenLight = Color(0xFFCCFBF1)
private val AppGreenContainer = Color(0xFF0D9488)

/**
 * Material 3 风格的日期+时间选择器
 * 分两步：先选日期，再选时间
 *
 * @param initialTimeMillis 初始时间（毫秒）
 * @param onDismiss         取消回调
 * @param onConfirm         确认回调，返回选定的毫秒时间戳
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MaterialDateTimePicker(
    initialTimeMillis: Long,
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit
) {
    // 步骤控制：0 = 选日期，1 = 选时间
    var step by remember { mutableStateOf(0) }

    val initialCal = remember(initialTimeMillis) {
        Calendar.getInstance().apply { timeInMillis = initialTimeMillis }
    }

    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = run {
            // 将初始时间归零到当天 UTC 零点（DatePicker 使用 UTC 日期毫秒）
            val cal = Calendar.getInstance().apply { timeInMillis = initialTimeMillis }
            Calendar.getInstance().apply {
                set(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH), 0, 0, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
        }
    )

    val timePickerState = rememberTimePickerState(
        initialHour = initialCal.get(Calendar.HOUR_OF_DAY),
        initialMinute = initialCal.get(Calendar.MINUTE),
        is24Hour = true
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = Color.White,
            shadowElevation = 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
        ) {
            Column(
                modifier = Modifier.padding(top = 24.dp, start = 24.dp, end = 24.dp, bottom = 16.dp)
            ) {
                // 顶部步骤指示器
                StepIndicator(currentStep = step)

                Spacer(modifier = Modifier.height(16.dp))

                if (step == 0) {
                    // ── 日期选择页 ─────────────────────────────────────────
                    Text(
                        text = "选择日期",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF111827)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    DatePicker(
                        state = datePickerState,
                        showModeToggle = false,
                        colors = DatePickerDefaults.colors(
                            selectedDayContainerColor = AppGreen,
                            todayDateBorderColor = AppGreen,
                            todayContentColor = AppGreen,
                            selectedDayContentColor = Color.White,
                            headlineContentColor = AppGreen,
                            navigationContentColor = AppGreen,
                        )
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = onDismiss) {
                            Text("取消", color = Color(0xFF6B7280), fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = { step = 1 },
                            enabled = datePickerState.selectedDateMillis != null,
                            colors = ButtonDefaults.buttonColors(containerColor = AppGreen)
                        ) {
                            Text("下一步：选时间", fontWeight = FontWeight.Bold)
                        }
                    }
                } else {
                    // ── 时间选择页 ─────────────────────────────────────────
                    Text(
                        text = "选择时间",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF111827)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color(0xFFF0FDFA))
                            .padding(vertical = 16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        TimePicker(
                            state = timePickerState,
                            colors = TimePickerDefaults.colors(
                                clockDialColor = Color.White,
                                selectorColor = AppGreen,
                                containerColor = Color(0xFFF0FDFA),
                                periodSelectorBorderColor = AppGreen,
                                timeSelectorSelectedContainerColor = AppGreenLight,
                                timeSelectorSelectedContentColor = AppGreen,
                                timeSelectorUnselectedContentColor = Color(0xFF4B5563),
                                clockDialSelectedContentColor = Color.White,
                                clockDialUnselectedContentColor = Color(0xFF374151),
                            )
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { step = 0 }) {
                            Text("← 返回", color = Color(0xFF6B7280), fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                val selectedDateMillis = datePickerState.selectedDateMillis ?: return@Button
                                // 将 UTC 日期毫秒 + 本地时区的时分 组合
                                val dateCal = Calendar.getInstance().apply {
                                    timeInMillis = selectedDateMillis
                                    // DatePicker 返回的是 UTC 零点，需要加时区偏移转成本地日期
                                    add(Calendar.MILLISECOND, timeZone.getOffset(timeInMillis))
                                }
                                val resultCal = Calendar.getInstance().apply {
                                    set(Calendar.YEAR, dateCal.get(Calendar.YEAR))
                                    set(Calendar.MONTH, dateCal.get(Calendar.MONTH))
                                    set(Calendar.DAY_OF_MONTH, dateCal.get(Calendar.DAY_OF_MONTH))
                                    set(Calendar.HOUR_OF_DAY, timePickerState.hour)
                                    set(Calendar.MINUTE, timePickerState.minute)
                                    set(Calendar.SECOND, 0)
                                    set(Calendar.MILLISECOND, 0)
                                }
                                onConfirm(resultCal.timeInMillis)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = AppGreen)
                        ) {
                            Text("确认", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StepIndicator(currentStep: Int) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        StepDot(label = "日期", isActive = currentStep == 0, isDone = currentStep > 0)
        Box(
            modifier = Modifier
                .width(32.dp)
                .height(2.dp)
                .background(
                    if (currentStep > 0) AppGreen else Color(0xFFE5E7EB),
                    RoundedCornerShape(1.dp)
                )
        )
        StepDot(label = "时间", isActive = currentStep == 1, isDone = false)
    }
}

@Composable
private fun StepDot(label: String, isActive: Boolean, isDone: Boolean) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .width(28.dp)
                .height(28.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(
                    when {
                        isActive -> AppGreen
                        isDone   -> AppGreenLight
                        else     -> Color(0xFFF3F4F6)
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (isDone) "✓" else if (label == "日期") "1" else "2",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = when {
                    isActive -> Color.White
                    isDone   -> AppGreen
                    else     -> Color(0xFF9CA3AF)
                }
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            fontSize = 10.sp,
            color = if (isActive || isDone) AppGreen else Color(0xFF9CA3AF),
            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal
        )
    }
}

/**
 * 仅时间选择器（日期固定为今天）
 * 专供「今日页新建日程」使用，省去选日期步骤
 *
 * @param initialTimeMillis 初始时间（毫秒），用于预填小时/分钟
 * @param onDismiss         取消回调
 * @param onConfirm         确认回调，返回「今日 + 选定时分」的毫秒时间戳
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MaterialTimePicker(
    initialTimeMillis: Long,
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit
) {
    val initialCal = remember(initialTimeMillis) {
        Calendar.getInstance().apply { timeInMillis = initialTimeMillis }
    }

    val timePickerState = rememberTimePickerState(
        initialHour = initialCal.get(Calendar.HOUR_OF_DAY),
        initialMinute = initialCal.get(Calendar.MINUTE),
        is24Hour = true
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = Color.White,
            shadowElevation = 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
        ) {
            Column(
                modifier = Modifier.padding(top = 24.dp, start = 24.dp, end = 24.dp, bottom = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // 标题行：「选择时间」+ 「今天」标签
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "选择时间",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF111827)
                    )
                    Box(
                        modifier = Modifier
                            .background(AppGreenLight, RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "今天",
                            style = MaterialTheme.typography.labelSmall,
                            color = AppGreen,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // 时间选择盘
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(0xFFF0FDFA))
                        .padding(vertical = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    TimePicker(
                        state = timePickerState,
                        colors = TimePickerDefaults.colors(
                            clockDialColor = Color.White,
                            selectorColor = AppGreen,
                            containerColor = Color(0xFFF0FDFA),
                            periodSelectorBorderColor = AppGreen,
                            timeSelectorSelectedContainerColor = AppGreenLight,
                            timeSelectorSelectedContentColor = AppGreen,
                            timeSelectorUnselectedContentColor = Color(0xFF4B5563),
                            clockDialSelectedContentColor = Color.White,
                            clockDialUnselectedContentColor = Color(0xFF374151),
                        )
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("取消", color = Color(0xFF6B7280), fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            // 日期固定为今天，只替换小时和分钟
                            val resultCal = Calendar.getInstance().apply {
                                set(Calendar.HOUR_OF_DAY, timePickerState.hour)
                                set(Calendar.MINUTE, timePickerState.minute)
                                set(Calendar.SECOND, 0)
                                set(Calendar.MILLISECOND, 0)
                            }
                            onConfirm(resultCal.timeInMillis)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = AppGreen)
                    ) {
                        Text("确认", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
