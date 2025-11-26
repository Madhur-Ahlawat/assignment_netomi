package com.netomi.chat.service
import com.netomi.chat.model.ChatMessage
interface ISocketService {
    fun connect(userId: String)
    fun sendMessage(chatMessage: ChatMessage): Boolean
    fun setMessageListener(listener: (ChatMessage) -> Unit)
    fun setConnectionListener(listener: (Boolean) -> Unit)
    fun disconnect()
    fun isSocketConnected(): Boolean
}