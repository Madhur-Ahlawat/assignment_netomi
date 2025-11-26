package com.netomi.chat.di
import android.content.Context
import androidx.room.Room
import com.netomi.chat.database.ChatDatabase
import com.netomi.chat.database.ChatMessageDao
import com.netomi.chat.database.QueuedMessageDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun provideChatDatabase(@ApplicationContext context: Context): ChatDatabase {
        return Room.databaseBuilder(
            context.applicationContext,
            ChatDatabase::class.java,
            com.netomi.chat.constants.AppConstants.DATABASE_NAME
        )
        .addMigrations(ChatDatabase.MIGRATION_1_2)
        .fallbackToDestructiveMigration()
        .build()
    }
    @Provides
    fun provideQueuedMessageDao(database: ChatDatabase): QueuedMessageDao {
        return database.queuedMessageDao()
    }
    @Provides
    fun provideChatMessageDao(database: ChatDatabase): ChatMessageDao {
        return database.chatMessageDao()
    }
}