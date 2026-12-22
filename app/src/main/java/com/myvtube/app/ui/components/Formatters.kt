package com.myvtube.app.ui.components

import androidx.compose.ui.graphics.Color
import java.util.concurrent.TimeUnit
import kotlin.math.abs

fun formatDuration(ms: Long): String {
    if (ms <= 0L) return "0:00"
    val totalSeconds = ms / 1000
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) {
        String.format("%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format("%d:%02d", minutes, seconds)
    }
}

fun formatTimeAgo(timestampMs: Long): String {
    if (timestampMs <= 0L) return "Just now"
    val diff = (System.currentTimeMillis() - timestampMs).coerceAtLeast(0L)
    val minutes = TimeUnit.MILLISECONDS.toMinutes(diff)
    val hours = TimeUnit.MILLISECONDS.toHours(diff)
    val days = TimeUnit.MILLISECONDS.toDays(diff)
    return when {
        minutes < 1 -> "Just now"
        minutes < 60 -> "${minutes}m ago"
        hours < 24 -> "${hours}h ago"
        days == 1L -> "Yesterday"
        days < 30 -> "${days}d ago"
        else -> "${days / 30}mo ago"
    }
}

fun avatarColorForDomain(domain: String): Color {
    val palette = listOf(
        Color(0xFFE53935),
        Color(0xFF8E24AA),
        Color(0xFF3949AB),
        Color(0xFF00897B),
        Color(0xFFF4511E),
        Color(0xFF1E88E5),
        Color(0xFFD81B60)
    )
    return palette[abs(domain.hashCode()) % palette.size]
}
