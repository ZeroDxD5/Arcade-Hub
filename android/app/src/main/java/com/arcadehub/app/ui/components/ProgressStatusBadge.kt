package com.arcadehub.app.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arcadehub.app.data.GameProgressStatus

fun progressStatusColor(status: GameProgressStatus): Color = when (status) {
    GameProgressStatus.NONE -> Color.Transparent
    GameProgressStatus.PLAYING -> Color(0xFF38BDF8)
    GameProgressStatus.COMPLETED -> Color(0xFF10B981)
    GameProgressStatus.BACKLOG -> Color(0xFFF59E0B)
    GameProgressStatus.PAUSED -> Color(0xFFA855F7)
}

@Composable
fun ProgressStatusBadge(
    status: GameProgressStatus,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    if (status == GameProgressStatus.NONE) return
    val badgeColor = progressStatusColor(status)
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = badgeColor.copy(alpha = 0.88f)
    ) {
        Text(
            text = status.shortLabel.uppercase(),
            color = Color.Black,
            fontSize = if (compact) 7.sp else 8.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            modifier = Modifier.padding(
                horizontal = if (compact) 4.dp else 6.dp,
                vertical = if (compact) 1.dp else 2.dp
            )
        )
    }
}
