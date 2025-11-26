package com.netomi.chat.database
import androidx.room.Entity
import androidx.room.PrimaryKey
@Entity(tableName = "queued_messages")
data class QueuedMessage(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val sentTime: String,
    val receivedTime: String,
    val message: String,
    val senderID: String,
    val receiverID: String,
    val retryCount: Int = 0
)