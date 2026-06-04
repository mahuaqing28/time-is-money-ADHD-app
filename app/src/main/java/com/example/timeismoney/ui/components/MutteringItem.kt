package com.example.timeismoney.ui.components

import androidx.compose.foundation.clickable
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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.timeismoney.data.Muttering
import com.example.timeismoney.data.MutteringCategory
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class) // M3 Card 可能需要这个注解
@Composable
fun MutteringItem(
    muttering: Muttering,
    onClick: () -> Unit
) {
    val bubbleColor = when (muttering.category) {
        MutteringCategory.BREAKPOINT -> Color(0xFFFFF1EA)
        MutteringCategory.IDEA -> Color(0xFFEAF8EE)
        MutteringCategory.EMOTION -> Color(0xFFFFEEF5)
        MutteringCategory.NOISE -> Color(0xFFF3F4F6)
        MutteringCategory.UNDEFINED -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        shape = RoundedCornerShape(24.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CategoryChip(category = muttering.category)
                Text(
                    text = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(muttering.timestamp)),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 28.dp)
                ) {
                    Surface(
                        color = bubbleColor,
                        shape = RoundedCornerShape(
                            topStart = 22.dp,
                            topEnd = 22.dp,
                            bottomStart = 8.dp,
                            bottomEnd = 22.dp
                        )
                    ) {
                        Text(
                            text = muttering.rawContent,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Spacer(modifier = Modifier.width(4.dp))
                Box(
                    modifier = Modifier
                        .width(10.dp)
                        .height(10.dp)
                ) {
                    Surface(
                        color = bubbleColor,
                        shape = RoundedCornerShape(bottomStart = 10.dp, bottomEnd = 2.dp)
                    ) {}
                }
            }
        }
    }
}

@Composable
fun CategoryChip(category: MutteringCategory) {
    val (color, label) = when (category) {
        MutteringCategory.BREAKPOINT -> Color(0xFFFF5722) to "断点"
        MutteringCategory.IDEA -> Color(0xFF4CAF50) to "想法"
        MutteringCategory.EMOTION -> Color(0xFFE91E63) to "情绪"
        MutteringCategory.NOISE -> Color(0xFF9E9E9E) to "琐事"
        MutteringCategory.UNDEFINED -> Color(0xFF607D8B) to "待处理"
    }

    Surface(
        color = color.copy(alpha = 0.1f),
        shape = RoundedCornerShape(999.dp)
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            color = color,
            style = MaterialTheme.typography.labelMedium
        )
    }
}
