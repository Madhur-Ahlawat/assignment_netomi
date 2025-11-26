package com.netomi.chat.database
import androidx.room.*
import kotlinx.coroutines.flow.Flow
@Dao
interface QueuedMessageDao {
    @Query("SELECT * FROM queued_messages ORDER BY id ASC")
    fun getAllQueuedMessages(): Flow<List<QueuedMessage>>
    @Query("SELECT * FROM queued_messages ORDER BY id ASC")
    suspend fun getAllQueuedMessagesList(): List<QueuedMessage>
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: QueuedMessage): Long
    @Delete
    suspend fun deleteMessage(message: QueuedMessage)
    @Query("DELETE FROM queued_messages")
    suspend fun clearAll()
}