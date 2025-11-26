package com.netomi.chat.service

import android.os.Handler
import android.os.Looper
import com.netomi.chat.constants.AppConstants
import com.netomi.chat.model.ChatMessage
import com.netomi.chat.utils.Logger
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONObject
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SocketService @Inject constructor(
    private val appConstants: AppConstants
) : ISocketService {
    
    private var webSocket: WebSocket? = null
    private var isConnected = false
    private var messageListener: ((ChatMessage) -> Unit)? = null
    private var connectionListener: ((Boolean) -> Unit)? = null
    private var currentUserId: String = ""
    private val mainHandler = Handler(Looper.getMainLooper())
    
    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(0, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .pingInterval(20, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }
    
    companion object {
        private const val TAG = "SocketService"
    }
    
    override fun connect(userId: String) {
        try {
            disconnect()
            currentUserId = userId
            appConstants.initializeCredentialsIfNeeded()
            
            val wsUrl = buildWebSocketUrl()
            Logger.d(TAG, "Connecting to WebSocket: $wsUrl")
            Logger.d(TAG, "User ID: $userId")
            Logger.d(TAG, "API Key: ${appConstants.PIESOCKET_API_KEY}")
            Logger.d(TAG, "Cluster: ${appConstants.PIESOCKET_CLUSTER_ID}")
            Logger.d(TAG, "Channel: ${appConstants.PIESOCKET_CHANNEL}")
            
            val request = Request.Builder()
                .url(wsUrl)
                .build()
            
            webSocket = client.newWebSocket(request, createWebSocketListener())
            
            Logger.d(TAG, "WebSocket connection initiated, waiting for callback...")
        } catch (e: Exception) {
            Logger.e(TAG, "Error connecting to WebSocket", e)
            isConnected = false
            notifyConnectionStatus(false)
        }
    }
    
    private fun buildWebSocketUrl(): String {
        return "wss://s15473.blr1.piesocket.com/v3/1?api_key=MblMRVIhzWSPGUDjv4qD6bOANPPjQgK0nCcmqCik&notify_self=0"
    }
    
    private fun notifyConnectionStatus(connected: Boolean) {
        mainHandler.post {
            connectionListener?.invoke(connected)
        }
    }
    
    private fun notifyMessageReceived(message: ChatMessage) {
        mainHandler.post {
            messageListener?.invoke(message)
        }
    }
    
    private fun createWebSocketListener(): WebSocketListener {
        return object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                Logger.d(TAG, "WebSocket onOpen called")
                Logger.d(TAG, "Response code: ${response.code}")
                Logger.d(TAG, "Response message: ${response.message}")
                isConnected = true
                notifyConnectionStatus(true)
            }
            
            override fun onMessage(webSocket: WebSocket, text: String) {
                Logger.d(TAG, "WebSocket message received: $text")
                try {
                    handleIncomingMessage(text)
                } catch (e: Exception) {
                    Logger.e(TAG, "Error handling incoming message", e)
                }
            }
            
            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                Logger.d(TAG, "WebSocket onClosing - Code: $code, Reason: $reason")
                webSocket.close(1000, null)
            }
            
            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                Logger.d(TAG, "WebSocket onClosed - Code: $code, Reason: $reason")
                isConnected = false
                notifyConnectionStatus(false)
            }
            
            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                Logger.e(TAG, "WebSocket onFailure called")
                Logger.e(TAG, "Error: ${t.message}", t)
                Logger.e(TAG, "Response code: ${response?.code}")
                Logger.e(TAG, "Response message: ${response?.message}")
                isConnected = false
                notifyConnectionStatus(false)
            }
        }
    }
    
    private fun handleIncomingMessage(text: String) {
        Logger.d(TAG, "Processing message: $text")
        
        val unwrappedData = unwrapMessage(text)
        val message = parseMessage(unwrappedData)
        
        if (message.message.isBlank()) {
            Logger.w(TAG, "Received message with empty content, ignoring")
            return
        }
        
        val finalMessage = if (message.senderID.isBlank() || message.senderID == "external") {
            message.copy(senderID = "external_user")
        } else {
            message
        }
        
        Logger.d(TAG, "Message parsed - Sender: ${finalMessage.senderID}, Message: ${finalMessage.message}")
        notifyMessageReceived(finalMessage)
    }
    
    private fun unwrapMessage(text: String): String {
        return try {
            val json = JSONObject(text)
            if (json.has("event") && json.has("data")) {
                val data = json.get("data")
                if (data is String) data else data.toString()
            } else {
                text
            }
        } catch (e: Exception) {
            text
        }
    }
    
    private fun parseMessage(data: String): ChatMessage {
        val currentTime = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.getDefault())
            .format(java.util.Date())
        
        return try {
            val json = JSONObject(data)
            val messageContent = when {
                json.has("message") && json.optString("message", "").isNotBlank() ->
                    json.optString("message", "")
                json.has("text") && json.optString("text", "").isNotBlank() ->
                    json.optString("text", "")
                json.has("content") && json.optString("content", "").isNotBlank() ->
                    json.optString("content", "")
                json.has("data") && json.optString("data", "").isNotBlank() ->
                    json.optString("data", "")
                else -> data
            }
            
            ChatMessage(
                sentTime = json.optString("sentTime", currentTime),
                receivedTime = json.optString("receivedTime", currentTime),
                message = messageContent,
                senderID = json.optString("senderID", json.optString("sender", json.optString("from", "external"))),
                receiverID = json.optString("receiverID", json.optString("receiver", json.optString("to", "chatroom")))
            )
        } catch (e: Exception) {
            Logger.d(TAG, "Data is plain text: $data")
            ChatMessage(
                sentTime = currentTime,
                receivedTime = currentTime,
                message = data,
                senderID = "external",
                receiverID = "chatroom"
            )
        }
    }
    
    override fun sendMessage(chatMessage: ChatMessage): Boolean {
        return if (isConnected && webSocket != null) {
            try {
                val json = JSONObject().apply {
                    put("sentTime", chatMessage.sentTime)
                    put("receivedTime", chatMessage.receivedTime)
                    put("message", chatMessage.message)
                    put("senderID", chatMessage.senderID)
                    put("receiverID", chatMessage.receiverID)
                }
                
                val success = webSocket?.send(json.toString()) ?: false
                
                if (success) {
                    Logger.d(TAG, "Message sent - Sender: ${chatMessage.senderID}, Message: ${chatMessage.message}")
                } else {
                    Logger.w(TAG, "Failed to send message")
                }
                
                success
            } catch (e: Exception) {
                Logger.e(TAG, "Error sending message", e)
                false
            }
        } else {
            Logger.w(TAG, "Cannot send - WebSocket not connected. isConnected: $isConnected")
            false
        }
    }
    
    override fun setMessageListener(listener: (ChatMessage) -> Unit) {
        messageListener = listener
    }
    
    override fun setConnectionListener(listener: (Boolean) -> Unit) {
        connectionListener = listener
    }
    
    override fun disconnect() {
        try {
            webSocket?.close(1000, "User disconnected")
            webSocket = null
            isConnected = false
            currentUserId = ""
            Logger.d(TAG, "WebSocket disconnected")
        } catch (e: Exception) {
            Logger.e(TAG, "Error during disconnect", e)
        }
    }
    
    fun fullCleanup() {
        disconnect()
        messageListener = null
        connectionListener = null
        Logger.d(TAG, "Full cleanup completed")
    }
    
    override fun isSocketConnected(): Boolean = isConnected
}
