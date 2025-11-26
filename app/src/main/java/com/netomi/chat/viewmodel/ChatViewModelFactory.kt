package com.netomi.chat.viewmodel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.netomi.chat.repository.ChatRepository
import javax.inject.Inject
import javax.inject.Provider
interface IViewModelFactory {
    fun <T : ViewModel> create(modelClass: Class<T>): T
}
class ChatViewModelFactory @Inject constructor(
    private val repositoryProvider: Provider<ChatRepository>
) : ViewModelProvider.Factory, IViewModelFactory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when {
            modelClass.isAssignableFrom(ChatViewModel::class.java) -> {
                ChatViewModel(repositoryProvider.get()) as T
            }
            else -> throw IllegalArgumentException(
                "Unknown ViewModel class: ${modelClass.name}"
            )
        }
    }
}