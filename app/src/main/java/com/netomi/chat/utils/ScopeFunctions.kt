package com.netomi.chat.utils

inline fun <T> T.applyIf(
    condition: Boolean,
    crossinline block: T.() -> Unit
): T = apply { if (condition) block() }

inline fun <T, R> T?.runIfNotNull(crossinline block: T.() -> R): R? = this?.run(block)
inline fun <T, R> T.letOrDefault(
    defaultValue: R,
    crossinline block: (T) -> R
): R = let(block) ?: defaultValue

inline fun <T> T.alsoIf(
    condition: Boolean,
    crossinline block: (T) -> Unit
): T = also { if (condition) block(it) }
inline fun <T, R> withIfNotNull(
    receiver: T?,
    defaultValue: R,
    crossinline block: T.() -> R
): R = receiver?.let { with(it, block) } ?: defaultValue