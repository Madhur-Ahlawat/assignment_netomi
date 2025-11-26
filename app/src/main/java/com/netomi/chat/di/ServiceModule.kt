package com.netomi.chat.di
import com.netomi.chat.service.ISocketService
import com.netomi.chat.service.SocketService
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
@Module
@InstallIn(SingletonComponent::class)
abstract class ServiceModule {
    @Binds
    @Singleton
    abstract fun bindSocketService(socketService: SocketService): ISocketService
}