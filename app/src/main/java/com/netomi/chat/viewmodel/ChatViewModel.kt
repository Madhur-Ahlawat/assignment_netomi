package com.netomi.chat.viewmodel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.netomi.chat.constants.AppConstants
import com.netomi.chat.constants.Strings
import com.netomi.chat.model.ChatMessage
import com.netomi.chat.model.MessageStatus
import com.netomi.chat.repository.ChatRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*
import javax.inject.Inject
class ChatViewModel @Inject constructor(
    private val repository: ChatRepository
) : ViewModel() {
    val messages = repository.messages
    val isOnline = repository.isOnline
    val connectionError = repository.connectionError
    val networkAvailable = repository.networkAvailable
    val networkType = repository.networkType
    
    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()
    private val _showError = MutableStateFlow(false)
    val showError: StateFlow<Boolean> = _showError.asStateFlow()
    private val userId = "${AppConstants.USER_ID_PREFIX}${UUID.randomUUID().toString().substring(0, AppConstants.USER_ID_LENGTH)}"
    
    init {
        connect()
        observeConnectionError()
        observeNetworkChanges()
    }
    
    private fun observeConnectionError() {
        viewModelScope.launch {
            connectionError.collect { error ->
                if (error != null) {
                    showError(error)
                }
            }
        }
    }
    
    private fun observeNetworkChanges() {
        viewModelScope.launch {
            networkAvailable.collect { isAvailable ->
                if (isAvailable) {
                    clearError()
                }
            }
        }
    }
    
    fun connect() {
        repository.connect(userId)
    }
    
    fun reconnect() {
        repository.clearConnectionError()
        clearError()
        repository.connect(userId)
    }
    fun getCurrentUserId(): String = userId
    
    fun syncMessagesFromDatabase() {
        viewModelScope.launch {
            repository.syncMessagesFromDatabase()
        }
    }
    fun sendMessage(messageText: String) {
        if (messageText.isBlank()) {
            showError(Strings.MESSAGE_CANNOT_BE_EMPTY)
            return
        }
        val currentTime = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())
        val message = ChatMessage(
            sentTime = currentTime,
            receivedTime = currentTime,
            message = messageText,
            senderID = userId,
            receiverID = ChatRepository.CHAT_ROOM_ID,
            status = MessageStatus.PENDING
        )
        viewModelScope.launch {
            val success = repository.sendMessage(message)
            if (!success) {
                if (!repository.isNetworkAvailable()) {
                    showError(Strings.NO_INTERNET_MESSAGE_QUEUED)
                } else {
                    showError(Strings.FAILED_TO_SEND_MESSAGE)
                }
            }
        }
    }
    fun retryQueuedMessages() {
        viewModelScope.launch {
            try {
                repository.retryQueuedMessages()
            } catch (e: Exception) {
                showError(String.format(Strings.ERROR_RETRYING_MESSAGES, e.message))
            }
        }
    }
    
    fun retryFailedMessage(messageId: String) {
        viewModelScope.launch {
            val success = repository.retryFailedMessage(messageId)
            if (!success && !repository.isNetworkAvailable()) {
                showError(Strings.NO_INTERNET_MESSAGE_QUEUED)
            }
        }
    }
    fun clearError() {
        _errorMessage.value = null
        _showError.value = false
    }
    private fun showError(message: String) {
        _errorMessage.value = message
        _showError.value = true
    }
    fun clearMessages() {
        repository.clearAllMessages()
    }
    
    fun clearDatabase() {
        viewModelScope.launch {
            repository.clearDatabase()
        }
    }
    
    override fun onCleared() {
        super.onCleared()
        repository.cleanup()
        _errorMessage.value = null
        _showError.value = false
    }
}