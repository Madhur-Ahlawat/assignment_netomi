package com.netomi.chat.database
import androidx.room.*
import kotlinx.coroutines.flow.Flow
@Dao
interface ChatMessageDao {
    @Query("SELECT * FROM chat_messages ORDER BY timestamp ASC")
    fun getAllMessages(): Flow<List<ChatMessageEntity>>
    
    @Query("SELECT * FROM chat_messages ORDER BY timestamp ASC")
    suspend fun getAllMessagesList(): List<ChatMessageEntity>
    
    @Query("SELECT * FROM chat_messages WHERE (senderID = :userId AND receiverID = :chatId) OR (senderID = :chatId AND receiverID = :userId) ORDER BY timestamp ASC")
    fun getMessagesForChat(userId: String, chatId: String): Flow<List<ChatMessageEntity>>
    @Query("SELECT * FROM chat_messages WHERE (senderID = :userId AND receiverID = :chatId) OR (senderID = :chatId AND receiverID = :userId) ORDER BY timestamp ASC")
    suspend fun getMessagesForChatList(userId: String, chatId: String): List<ChatMessageEntity>
    @Query("SELECT * FROM chat_messages WHERE senderID = :userId AND isSent = 0 ORDER BY timestamp ASC")
    suspend fun getPendingMessages(userId: String): List<ChatMessageEntity>
    @Query("""
        SELECT DISTINCT 
            CASE 
                WHEN senderID = :userId THEN receiverID 
                ELSE senderID 
            END AS chatId
        FROM chat_messages 
        WHERE senderID = :userId OR receiverID = :userId
    """)
    suspend fun getAllChatIds(userId: String): List<String>
    @Query("""
        SELECT * FROM chat_messages 
        WHERE id IN (
            SELECT MAX(id) 
            FROM chat_messages 
            WHERE (senderID = :userId OR receiverID = :userId)
            GROUP BY 
                CASE 
                    WHEN senderID = :userId THEN receiverID 
                    ELSE senderID 
                END
        )
        ORDER BY timestamp DESC
    """)
    suspend fun getLatestMessagesForAllChats(userId: String): List<ChatMessageEntity>
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: ChatMessageEntity): Long
    @Update
    suspend fun updateMessage(message: ChatMessageEntity)
    @Query("UPDATE chat_messages SET isSent = 1 WHERE id = :messageId")
    suspend fun markAsSent(messageId: String)
    @Query("DELETE FROM chat_messages WHERE senderID = :userId AND receiverID = :chatId")
    suspend fun deleteMessagesForChat(userId: String, chatId: String)
    @Query("DELETE FROM chat_messages")
    suspend fun clearAll()
}