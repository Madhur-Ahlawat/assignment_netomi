package com.netomi.chat.di
import com.netomi.chat.viewmodel.ChatViewModelFactory
import com.netomi.chat.viewmodel.IViewModelFactory
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ActivityComponent
import androidx.lifecycle.ViewModelProvider
@Module
@InstallIn(ActivityComponent::class)
abstract class ViewModelFactoryModule {
    @Binds
    abstract fun bindViewModelFactory(
        factory: ChatViewModelFactory
    ): ViewModelProvider.Factory
    @Binds
    abstract fun bindIViewModelFactory(
        factory: ChatViewModelFactory
    ): IViewModelFactory
}