package com.netomi.chat.repository

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.netomi.chat.database.ChatMessageDao
import com.netomi.chat.database.ChatMessageEntity
import com.netomi.chat.database.QueuedMessage
import com.netomi.chat.database.QueuedMessageDao
import com.netomi.chat.model.ChatMessage
import com.netomi.chat.model.MessageStatus
import com.netomi.chat.service.ISocketService
import com.netomi.chat.utils.Logger
import com.netomi.chat.utils.NetworkMonitor
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.ConcurrentHashMap
import com.netomi.chat.di.IoDispatcher
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ChatRepository @Inject constructor(
    private val queuedMessageDao: QueuedMessageDao,
    private val chatMessageDao: ChatMessageDao,
    private val socketService: ISocketService,
    private val networkMonitor: NetworkMonitor,
    @ApplicationContext private val context: Context,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher
) {
    private val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    
    companion object {
        private const val TAG = "ChatRepository"
        const val CHAT_ROOM_ID = "chatroom"
        const val MAX_RETRY_COUNT = 3
        val RETRY_INTERVALS = listOf(3000L, 6000L, 12000L)
    }

    private val _messages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val messages: StateFlow<List<ChatMessage>> = _messages.asStateFlow()

    private val _isOnline = MutableStateFlow(false)
    val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()
    
    private val _connectionError = MutableStateFlow<String?>(null)
    val connectionError: StateFlow<String?> = _connectionError.asStateFlow()
    
    val networkAvailable: StateFlow<Boolean> = networkMonitor.isNetworkAvailable
    val networkType = networkMonitor.networkType

    private var currentUserId: String = ""

    private var wasConnected = false
    private var isConnecting = false
    private var wasNetworkAvailable = false
    
    private val retryJobs = ConcurrentHashMap<String, Job>()
    private val repositoryScope = CoroutineScope(ioDispatcher)
    private var networkMonitorJob: Job? = null
    
    init {
        socketService.setMessageListener { message ->
            repositoryScope.launch {
                handleReceivedMessage(message)
            }
        }
        socketService.setConnectionListener { connected ->
            _isOnline.value = connected
            if (connected) {
                _connectionError.value = null
                wasConnected = true
                isConnecting = false
                Logger.d(TAG, "Socket connected successfully")
                retryFailedAndPendingMessages()
            } else {
                if (wasConnected) {
                    _connectionError.value = "Connection lost. Please check your network and try again."
                    Logger.e(TAG, "Socket disconnected unexpectedly")
                } else if (isConnecting) {
                    _connectionError.value = "Failed to connect to chat server. Please try again."
                    Logger.e(TAG, "Socket connection failed")
                }
                isConnecting = false
            }
        }
        
        startNetworkMonitoring()
    }
    
    private fun startNetworkMonitoring() {
        networkMonitorJob?.cancel()
        networkMonitorJob = repositoryScope.launch {
            networkMonitor.isNetworkAvailable.collect { isAvailable ->
                Logger.d(TAG, "Network status changed: $isAvailable (type: ${networkMonitor.networkType.value})")
                
                if (isAvailable && !wasNetworkAvailable) {
                    Logger.d(TAG, "Network restored - attempting reconnection and retry")
                    _connectionError.value = null
                    
                    if (currentUserId.isNotEmpty() && !socketService.isSocketConnected()) {
                        delay(1000)
                        reconnectSocket()
                    }
                } else if (!isAvailable && wasNetworkAvailable) {
                    Logger.d(TAG, "Network lost")
                    _connectionError.value = "No internet connection"
                }
                
                wasNetworkAvailable = isAvailable
            }
        }
    }
    
    private fun reconnectSocket() {
        if (currentUserId.isNotEmpty() && isNetworkAvailable()) {
            Logger.d(TAG, "Reconnecting socket after network restore")
            isConnecting = true
            socketService.connect(currentUserId)
        }
    }
    
    private fun retryFailedAndPendingMessages() {
        repositoryScope.launch {
            delay(500)
            val currentMessages = _messages.value
            val failedMessages = currentMessages.filter { 
                it.status == MessageStatus.FAILED && it.senderID == currentUserId
            }
            val pendingMessages = currentMessages.filter {
                it.status == MessageStatus.PENDING && it.senderID == currentUserId
            }
            
            Logger.d(TAG, "Auto-retrying ${failedMessages.size} failed and ${pendingMessages.size} pending messages")
            
            failedMessages.forEach { message ->
                retryFailedMessage(message.id)
                delay(200)
            }
            
            pendingMessages.forEach { message ->
                val resetMessage = message.copy(status = MessageStatus.SENDING)
                updateMessageStatus(resetMessage, MessageStatus.SENDING)
                trySendMessage(resetMessage)
                delay(200)
            }
        }
    }

    fun connect(userId: String) {
        currentUserId = userId
        _connectionError.value = null
        
        kotlinx.coroutines.CoroutineScope(ioDispatcher).launch {
            loadMessagesFromDatabase()
        }
        
        if (!isNetworkAvailable()) {
            _isOnline.value = false
            _connectionError.value = "No internet connection. Please check your network."
            Logger.e(TAG, "Cannot connect - No internet connection")
            return
        }
        
        try {
            Logger.d(TAG, "Initiating WebSocket connection for user: $userId")
            isConnecting = true
            socketService.connect(userId)
        } catch (e: Exception) {
            isConnecting = false
            _isOnline.value = false
            _connectionError.value = "Connection error: ${e.message}"
            Logger.e(TAG, "Error connecting to socket", e)
        }
    }
    
    fun clearConnectionError() {
        _connectionError.value = null
    }
    
    fun getCurrentUserId(): String = currentUserId
    
    private suspend fun loadMessagesFromDatabase() = withContext(ioDispatcher) {
        try {
            Logger.d(TAG, "Loading all messages from database")
            val allMessages = chatMessageDao.getAllMessagesList()
            Logger.d(TAG, "DB QUERY - Found ${allMessages.size} messages in database")
            if (allMessages.isEmpty()) {
                Logger.d(TAG, "No messages found in database")
                _messages.value = emptyList()
                return@withContext
            }
            val chatMessages = allMessages.map { messageEntity ->
                ChatMessage(
                    id = messageEntity.id,
                    sentTime = messageEntity.sentTime,
                    receivedTime = messageEntity.receivedTime,
                    message = messageEntity.message,
                    senderID = messageEntity.senderID,
                    receiverID = messageEntity.receiverID,
                    status = if (messageEntity.isSent) MessageStatus.SENT else MessageStatus.PENDING
                )
            }
            _messages.value = chatMessages
            Logger.d(TAG, "DB sync success - Loaded ${chatMessages.size} messages from database")
        } catch (e: Exception) {
            Logger.e(TAG, "Error loading messages from database", e)
            _messages.value = emptyList()
        }
    }

    suspend fun sendMessage(chatMessage: ChatMessage): Boolean = withContext(ioDispatcher) {
        val currentTime = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())
        val messageId = chatMessage.id
        val messageWithTime = chatMessage.copy(
            sentTime = currentTime,
            receivedTime = currentTime,
            status = MessageStatus.SENDING,
            retryCount = 0
        )

        Logger.d(TAG, "Attempting to send message - " +
                "Sender: ${messageWithTime.senderID}, " +
                "Message: ${messageWithTime.message}")

        val messageEntity = ChatMessageEntity(
            id = messageId,
            sentTime = messageWithTime.sentTime,
            receivedTime = messageWithTime.receivedTime,
            message = messageWithTime.message,
            senderID = messageWithTime.senderID,
            receiverID = CHAT_ROOM_ID,
            isSent = false,
            isReceived = false,
            timestamp = System.currentTimeMillis()
        )
        chatMessageDao.insertMessage(messageEntity)
        Logger.d(TAG, "DB INSERT - ChatMessage stored with ID: $messageId, Status: SENDING")
        
        addMessageToList(messageWithTime)

        return@withContext trySendMessage(messageWithTime)
    }
    
    private suspend fun trySendMessage(message: ChatMessage): Boolean = withContext(ioDispatcher) {
        if (!isNetworkAvailable() || !socketService.isSocketConnected()) {
            Logger.w(TAG, "Cannot send - Network: ${isNetworkAvailable()}, Socket: ${socketService.isSocketConnected()}")
            startRetryJob(message)
            return@withContext false
        }

        val success = socketService.sendMessage(message)
        if (success) {
            chatMessageDao.markAsSent(message.id)
            Logger.d(TAG, "DB UPDATE - ChatMessage marked as SENT, ID: ${message.id}")
            updateMessageStatus(message, MessageStatus.SENT)
            cancelRetryJob(message.id)
            Logger.d(TAG, "Message sent successfully")
        } else {
            Logger.w(TAG, "Message send failed via socket, starting retry")
            startRetryJob(message)
        }
        return@withContext success
    }
    
    private fun startRetryJob(message: ChatMessage) {
        cancelRetryJob(message.id)
        
        val job = repositoryScope.launch {
            var currentRetry = message.retryCount
            
            while (currentRetry < MAX_RETRY_COUNT) {
                val delayTime = RETRY_INTERVALS.getOrElse(currentRetry) { RETRY_INTERVALS.last() }
                Logger.d(TAG, "Retry ${currentRetry + 1}/$MAX_RETRY_COUNT for message ${message.id} in ${delayTime}ms")
                
                updateMessageWithRetryCount(message.id, currentRetry + 1)
                
                delay(delayTime)
                
                if (!isNetworkAvailable() || !socketService.isSocketConnected()) {
                    Logger.w(TAG, "Retry ${currentRetry + 1} skipped - not connected")
                    currentRetry++
                    continue
                }
                
                val updatedMessage = getMessageById(message.id) ?: message.copy(retryCount = currentRetry + 1)
                val success = socketService.sendMessage(updatedMessage)
                
                if (success) {
                    chatMessageDao.markAsSent(message.id)
                    updateMessageStatus(updatedMessage, MessageStatus.SENT)
                    Logger.d(TAG, "Retry ${currentRetry + 1} successful for message ${message.id}")
                    retryJobs.remove(message.id)
                    return@launch
                }
                
                currentRetry++
            }
            
            Logger.e(TAG, "All retries exhausted for message ${message.id}, marking as FAILED")
            updateMessageStatus(message, MessageStatus.FAILED)
            retryJobs.remove(message.id)
        }
        
        retryJobs[message.id] = job
    }
    
    private fun cancelRetryJob(messageId: String) {
        retryJobs[messageId]?.cancel()
        retryJobs.remove(messageId)
        Logger.d(TAG, "Cancelled retry job for message $messageId")
    }
    
    fun cancelAllRetryJobs() {
        retryJobs.values.forEach { it.cancel() }
        retryJobs.clear()
        Logger.d(TAG, "Cancelled all retry jobs")
    }
    
    private fun getMessageById(messageId: String): ChatMessage? {
        return _messages.value.find { it.id == messageId }
    }
    
    private fun updateMessageWithRetryCount(messageId: String, retryCount: Int) {
        val currentMessages = _messages.value.toMutableList()
        val index = currentMessages.indexOfFirst { it.id == messageId }
        if (index >= 0) {
            currentMessages[index] = currentMessages[index].copy(retryCount = retryCount)
            _messages.value = currentMessages
        }
    }
    
    suspend fun retryFailedMessage(messageId: String): Boolean = withContext(ioDispatcher) {
        val message = getMessageById(messageId)
        if (message == null) {
            Logger.w(TAG, "Cannot retry - message not found: $messageId")
            return@withContext false
        }
        
        Logger.d(TAG, "Manual retry for message: $messageId")
        val resetMessage = message.copy(status = MessageStatus.SENDING, retryCount = 0)
        updateMessageStatus(resetMessage, MessageStatus.SENDING)
        updateMessageWithRetryCount(messageId, 0)
        
        return@withContext trySendMessage(resetMessage)
    }

    private suspend fun handleReceivedMessage(message: ChatMessage) = withContext(ioDispatcher) {
        Logger.d(TAG, "Handling received message - " +
                "Sender: ${message.senderID}, " +
                "Message: ${message.message}, " +
                "ReceivedTime: ${message.receivedTime}")
        
        val messageEntity = ChatMessageEntity(
            id = message.id,
            sentTime = message.sentTime,
            receivedTime = message.receivedTime,
            message = message.message,
            senderID = message.senderID,
            receiverID = CHAT_ROOM_ID,
            isSent = false,
            isReceived = true,
            timestamp = System.currentTimeMillis()
        )
        chatMessageDao.insertMessage(messageEntity)
        Logger.d(TAG, "DB INSERT - Received ChatMessage stored with ID: ${message.id}")
        
        addMessageToList(message.copy(status = MessageStatus.SENT))
    }

    private fun addMessageToList(message: ChatMessage) {
        val currentMessages = _messages.value.toMutableList()
        currentMessages.add(message)
        _messages.value = currentMessages
        Logger.d(TAG, "Message added to list - Total messages: ${currentMessages.size}")
    }
    
    private fun updateMessageStatus(message: ChatMessage, status: MessageStatus) {
        val currentMessages = _messages.value.toMutableList()
        val index = currentMessages.indexOfFirst { it.id == message.id }
        if (index >= 0) {
            currentMessages[index] = currentMessages[index].copy(status = status)
            _messages.value = currentMessages
            Logger.d(TAG, "Message status updated to $status")
        }
    }

    suspend fun retryQueuedMessages() = withContext(ioDispatcher) {
        Logger.d(TAG, "Starting retry of queued messages")
        if (!isNetworkAvailable() || !socketService.isSocketConnected()) {
            Logger.w(TAG, "Cannot retry messages - " +
                    "NetworkAvailable: ${isNetworkAvailable()}, " +
                    "SocketConnected: ${socketService.isSocketConnected()}")
            return@withContext
        }
        
        Logger.d(TAG, "DB QUERY - Getting all queued messages")
        val queuedMessages = queuedMessageDao.getAllQueuedMessagesList()
        Logger.d(TAG, "DB QUERY SUCCESS - Found ${queuedMessages.size} queued messages")

        queuedMessages.forEachIndexed { index, queuedMessage ->
            Logger.d(TAG, "Retrying message ${index + 1}/${queuedMessages.size} - " +
                    "Sender: ${queuedMessage.senderID}, " +
                    "Message: ${queuedMessage.message}")
            val chatMessage = ChatMessage(
                sentTime = queuedMessage.sentTime,
                receivedTime = queuedMessage.receivedTime,
                message = queuedMessage.message,
                senderID = queuedMessage.senderID,
                receiverID = CHAT_ROOM_ID,
                status = MessageStatus.PENDING
            )
            
            val pendingMessages = chatMessageDao.getPendingMessages(currentUserId)
            val dbMessage = pendingMessages.find { 
                it.message == queuedMessage.message && 
                it.senderID == queuedMessage.senderID
            }
            
            val success = socketService.sendMessage(chatMessage)
            if (success) {
                if (dbMessage != null) {
                    chatMessageDao.markAsSent(dbMessage.id)
                    Logger.d(TAG, "DB UPDATE - ChatMessage marked as SENT, ID: ${dbMessage.id}")
                }
                
                Logger.d(TAG, "Retry successful, deleting from queue - " +
                        "Message ID: ${queuedMessage.id}, " +
                        "Sender: ${queuedMessage.senderID}")
                queuedMessageDao.deleteMessage(queuedMessage)
                Logger.d(TAG, "DB DELETE SUCCESS - QueuedMessage deleted")
                updateMessageStatus(chatMessage, MessageStatus.SENT)
            } else {
                Logger.w(TAG, "Retry failed for message - " +
                        "Sender: ${queuedMessage.senderID}, " +
                        "Will retry later")
            }
        }
        Logger.d(TAG, "Finished retrying queued messages")
    }

    fun getAllQueuedMessages(): Flow<List<QueuedMessage>> {
        Logger.d(TAG, "DB QUERY - Getting all queued messages (Flow)")
        return queuedMessageDao.getAllQueuedMessages()
    }

    suspend fun syncMessagesFromDatabase() = withContext(ioDispatcher) {
        loadMessagesFromDatabase()
    }
    
    fun clearAllMessages() {
        _messages.value = emptyList()
    }
    
    suspend fun clearDatabase() = withContext(ioDispatcher) {
        Logger.d(TAG, "Clearing all data from database")
        try {
            chatMessageDao.clearAll()
            queuedMessageDao.clearAll()
            _messages.value = emptyList()
            Logger.d(TAG, "Database cleared successfully")
        } catch (e: Exception) {
            Logger.e(TAG, "Error clearing database", e)
        }
    }

    fun isNetworkAvailable(): Boolean {
        val network = connectivityManager.activeNetwork ?: return false
        val capabilities = connectivityManager.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    fun disconnect() {
        socketService.disconnect()
        socketService.setMessageListener { }
        socketService.setConnectionListener { }
    }
    
    fun cleanup() {
        networkMonitorJob?.cancel()
        networkMonitorJob = null
        cancelAllRetryJobs()
        disconnect()
        _messages.value = emptyList()
        _isOnline.value = false
    }
}
