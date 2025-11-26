package com.netomi.chat.database
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.netomi.chat.constants.AppConstants
@Database(
    entities = [QueuedMessage::class, ChatMessageEntity::class],
    version = AppConstants.DATABASE_VERSION,
    exportSchema = false
)
abstract class ChatDatabase : RoomDatabase() {
    abstract fun queuedMessageDao(): QueuedMessageDao
    abstract fun chatMessageDao(): ChatMessageDao
    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS chat_messages (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        sentTime TEXT NOT NULL,
                        receivedTime TEXT NOT NULL,
                        message TEXT NOT NULL,
                        senderID TEXT NOT NULL,
                        receiverID TEXT NOT NULL,
                        isSent INTEGER NOT NULL DEFAULT 0,
                        isReceived INTEGER NOT NULL DEFAULT 0,
                        timestamp INTEGER NOT NULL DEFAULT 0
                    )
                """.trimIndent())
            }
        }
    }
}