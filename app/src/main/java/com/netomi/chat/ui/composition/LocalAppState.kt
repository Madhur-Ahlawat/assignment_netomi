package com.netomi.chat.ui.composition
import androidx.compose.runtime.compositionLocalOf
import com.netomi.chat.viewmodel.ChatViewModel
val LocalChatViewModel = compositionLocalOf<ChatViewModel> {
    error("No ChatviewModel provided!")
}