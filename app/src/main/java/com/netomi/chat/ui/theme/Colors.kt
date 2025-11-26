package com.netomi.chat.ui.theme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
object AppColors {
    val Blue = Color(0xFF2196F3)
    val Red = Color(0xFFF44336)
    val Green = Color(0xFF4CAF50)
    val ErrorBackgroundAlpha = 0.1f
    val TextSecondaryAlpha = 0.6f
    @Composable
    fun getOnlineColor(): Color {
        return Color.White
    }
    @Composable
    fun getOfflineColor(): Color {
        return Red
    }
    @Composable
    fun getUnreadBadgeColor(): Color {
        return MaterialTheme.colorScheme.primary
    }
    @Composable
    fun getBadgeTextColor(): Color {
        return MaterialTheme.colorScheme.onPrimary
    }
    @Composable
    fun getErrorBackgroundColor(): Color {
        return MaterialTheme.colorScheme.errorContainer.copy(alpha = ErrorBackgroundAlpha)
    }
    @Composable
    fun getErrorTextColor(): Color {
        return MaterialTheme.colorScheme.onErrorContainer
    }
    @Composable
    fun getSecondaryTextColor(): Color {
        return MaterialTheme.colorScheme.onSurfaceVariant
    }
}