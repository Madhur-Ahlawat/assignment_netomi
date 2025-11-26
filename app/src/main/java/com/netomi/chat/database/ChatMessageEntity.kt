package com.netomi.chat.database
import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID
@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val sentTime: String,
    val receivedTime: String,
    val message: String,
    val senderID: String,
    val receiverID: String,
    val isSent: Boolean = false,
    val isReceived: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)