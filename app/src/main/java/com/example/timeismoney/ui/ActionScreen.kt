package com.example.timeismoney.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.background
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.timeismoney.data.Muttering
import com.example.timeismoney.data.MutteringCategory
import com.example.timeismoney.ui.components.MutteringInputSection
import com.example.timeismoney.ui.components.MutteringItem
import com.example.timeismoney.ui.viewmodel.ActionViewModel
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActionScreen(
    viewModel: ActionViewModel,
    onNavigateToDetail: (Long) -> Unit
) {
    val mutteringList by viewModel.mutteringList.collectAsState(initial = emptyList())
    val isProcessing by viewModel.isProcessing.collectAsState()
    val emotionSummary by viewModel.emotionSummary.collectAsState()
    val emotionSummaryDate by viewModel.emotionSummaryDate.collectAsState()
    val pendingCount = remember(mutteringList) {
        mutteringList.count { it.category == MutteringCategory.UNDEFINED }
    }

    LaunchedEffect(pendingCount) {
        viewModel.refreshLatestDigest()
        if (pendingCount > 0) {
            viewModel.runAutoProcess()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                androidx.compose.ui.graphics.Brush.verticalGradient(
                    listOf(Color(0xFFF4F8FF), Color(0xFFF9FBF7))
                )
            )
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    title = { Text("大脑缓冲区", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, color = Color(0xFF111827)) },
                    colors = androidx.compose.material3.TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
                )
            }
        ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
        ) {
            MutteringInputSection(
                text = viewModel.currentMutteringText,
                onTextChange = { viewModel.onMutteringChange(it) },
                onSave = { viewModel.saveMuttering() }
            )

            CategoryOverview(
                mutteringList = mutteringList,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )

            Divider(modifier = Modifier.padding(vertical = 8.dp), thickness = 0.5.dp)

            if (isProcessing) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                )
            }

            AnimatedVisibility(visible = !emotionSummary.isNullOrBlank()) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer
                    )
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = emotionSummaryDate?.let { "$it 回顾" } ?: "最近一次回顾",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.72f)
                        )
                        Text(
                            text = emotionSummary.orEmpty(),
                            modifier = Modifier.padding(top = 6.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(
                    items = mutteringList,
                    key = { it.id }
                ) { muttering ->
                    SwipeToDeleteMutteringItem(
                        muttering = muttering,
                        onClick = { onNavigateToDetail(muttering.id) },
                        onDelete = { viewModel.deleteMuttering(muttering) }
                    )
                }
            }
        }
    }
}
}

@Composable
private fun SwipeToDeleteMutteringItem(
    muttering: Muttering,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val revealWidth = 96.dp
    val revealWidthPx = with(LocalDensity.current) { revealWidth.toPx() }
    var isRevealed by rememberSaveable(muttering.id) { mutableStateOf(false) }
    var dragDeltaPx by remember(muttering.id) { mutableFloatStateOf(0f) }

    val settledOffsetPx = if (isRevealed) -revealWidthPx else 0f
    val animatedOffsetPx by animateFloatAsState(
        targetValue = settledOffsetPx + dragDeltaPx,
        animationSpec = tween(durationMillis = 180),
        label = "mutteringOffset"
    )

    Box(modifier = Modifier.fillMaxWidth()) {
        DeleteBackground(
            isVisible = isRevealed || animatedOffsetPx < -8f,
            revealWidth = revealWidth,
            onDelete = onDelete
        )

        Box(
            modifier = Modifier
                .offset { IntOffset(animatedOffsetPx.roundToInt(), 0) }
                .pointerInput(muttering.id, isRevealed) {
                    detectHorizontalDragGestures(
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            dragDeltaPx = (dragDeltaPx + dragAmount).coerceIn(
                                minimumValue = if (isRevealed) 0f else -revealWidthPx,
                                maximumValue = if (isRevealed) revealWidthPx else 0f
                            )
                        },
                        onDragEnd = {
                            val finalOffsetPx = settledOffsetPx + dragDeltaPx
                            isRevealed = finalOffsetPx <= -revealWidthPx * 0.5f
                            dragDeltaPx = 0f
                        },
                        onDragCancel = {
                            dragDeltaPx = 0f
                        }
                    )
                }
        ) {
            MutteringItem(
                muttering = muttering,
                onClick = {
                    if (isRevealed) {
                        isRevealed = false
                    } else {
                        onClick()
                    }
                }
            )
        }
    }
}

@Composable
private fun DeleteBackground(
    isVisible: Boolean,
    revealWidth: androidx.compose.ui.unit.Dp,
    onDelete: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(96.dp)
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.CenterEnd
    ) {
        AnimatedVisibility(visible = isVisible) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Button(
                    onClick = onDelete,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD32F2F)),
                    modifier = Modifier.width(revealWidth)
                ) {
                    Icon(Icons.Default.Delete, contentDescription = null)
                    Text("删除", modifier = Modifier.padding(start = 6.dp))
                }
            }
        }
    }
}

@Composable
private fun CategoryOverview(
    mutteringList: List<Muttering>,
    modifier: Modifier = Modifier
) {
    if (mutteringList.isEmpty()) return

    val pendingCount = mutteringList.count { it.category == MutteringCategory.UNDEFINED }
    val ideaCount = mutteringList.count { it.category == MutteringCategory.IDEA }
    val breakpointCount = mutteringList.count { it.category == MutteringCategory.BREAKPOINT }
    val emotionCount = mutteringList.count { it.category == MutteringCategory.EMOTION }

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        SummaryPill(
            label = "待整理",
            value = pendingCount,
            containerColor = Color(0xFFF3F4F6),
            contentColor = Color(0xFF4B5563),
            modifier = Modifier.weight(1f)
        )
        SummaryPill(
            label = "想法",
            value = ideaCount,
            containerColor = Color(0xFFECFDF5),
            contentColor = Color(0xFF047857),
            modifier = Modifier.weight(1f)
        )
        SummaryPill(
            label = "断点",
            value = breakpointCount,
            containerColor = Color(0xFFFFF7ED),
            contentColor = Color(0xFFC2410C),
            modifier = Modifier.weight(1f)
        )
        SummaryPill(
            label = "情绪",
            value = emotionCount,
            containerColor = Color(0xFFFDF2F8),
            contentColor = Color(0xFFBE185D),
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun SummaryPill(
    label: String,
    value: Int,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = containerColor,
        shape = androidx.compose.foundation.shape.RoundedCornerShape(20.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value.toString(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = contentColor
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = contentColor.copy(alpha = 0.8f)
            )
        }
    }
}
