package com.netomi.chat.utils
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
@Composable
inline fun <T> rememberWithKey(
    key: Any?,
    noinline block: () -> T
): T = remember(key, block)

inline fun <T : Any> T?.orElse(default: T): T = this ?: default

inline fun Boolean.ifTrue(crossinline block: () -> Unit) {
    if (this) block()
}

inline fun Boolean.ifFalse(crossinline block: () -> Unit) {
    if (!this) block()
}

inline fun <T : Any, R> T?.safeLet(crossinline block: (T) -> R): R? = this?.let(block)