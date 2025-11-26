package com.netomi.chat.utils
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import java.text.SimpleDateFormat
import java.util.*
@Composable
inline fun <T> StateFlow<T>.collectAsState(): State<T> = collectAsState(initial = value)
@Composable
inline fun LifecycleOwner.observeLifecycle(
    crossinline onEvent: (Lifecycle.Event) -> Unit
) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event -> onEvent(event) }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
}
inline fun String.formatTime(): String = runCatching {
    SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
        .parse(this)
        ?.let { SimpleDateFormat("HH:mm", Locale.getDefault()).format(it) }
        ?: this
}.getOrDefault(this)
inline fun Int.toUnreadBadgeText(): String = when {
    this > com.netomi.chat.constants.AppConstants.MAX_UNREAD_COUNT -> 
        com.netomi.chat.constants.AppConstants.UNREAD_BADGE_MAX_TEXT
    this > 0 -> toString()
    else -> ""
}
inline fun String.isValidMessage(): Boolean = isNotBlank() && isNotEmpty()
inline fun Modifier.conditional(
    condition: Boolean,
    crossinline modifier: Modifier.() -> Modifier
): Modifier = if (condition) then(modifier(Modifier)) else this
@Composable
inline fun <T : Any> T?.letComposable(
    crossinline block: @Composable (T) -> Unit
) {
    if (this != null) {
        block(this)
    }
}
@Composable
inline fun <T> Flow<T>.produceStateFromFlow(
    initial: T,
    crossinline transform: (T) -> T = { it }
): State<T> = produceState(initialValue = initial) {
    collect { value = transform(it) }
}