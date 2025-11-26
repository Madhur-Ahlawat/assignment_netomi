package com.netomi.chat.model
import java.util.UUID
enum class MessageStatus {
    PENDING,
    SENDING,
    SENT,
    FAILED
}
data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    var sentTime: String,
    var receivedTime: String,
    var message: String,
    var senderID: String,
    var receiverID: String,
    var status: MessageStatus = MessageStatus.PENDING,
    var retryCount: Int = 0
)