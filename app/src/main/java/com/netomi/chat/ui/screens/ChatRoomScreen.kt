package com.netomi.chat.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.netomi.chat.ui.composition.LocalChatViewModel
import com.netomi.chat.ui.theme.AppColors
import com.netomi.chat.ui.Dimensions
import com.netomi.chat.constants.Strings
import com.netomi.chat.model.ChatMessage
import com.netomi.chat.model.MessageStatus
import com.netomi.chat.utils.NetworkType
import com.netomi.chat.utils.produceStateFromFlow
import com.netomi.chat.utils.formatTime
import com.netomi.chat.utils.isValidMessage
import com.netomi.chat.utils.letComposable

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatRoomScreen() {
    val viewModel = LocalChatViewModel.current
    val messagesState by viewModel.messages.produceStateFromFlow(initial = emptyList())
    val isOnlineState by viewModel.isOnline.produceStateFromFlow(initial = false)
    val errorMessageState by viewModel.errorMessage.produceStateFromFlow(initial = null)
    val showErrorState by viewModel.showError.produceStateFromFlow(initial = false)
    val networkAvailable by viewModel.networkAvailable.produceStateFromFlow(initial = true)
    val networkType by viewModel.networkType.produceStateFromFlow(initial = NetworkType.UNKNOWN)
    val currentUserId = viewModel.getCurrentUserId()
    
    val shouldShowError by remember {
        derivedStateOf { showErrorState && errorMessageState != null }
    }
    val connectionStatusText by remember {
        derivedStateOf { if (isOnlineState) Strings.STATUS_ONLINE else Strings.STATUS_OFFLINE }
    }
    val connectionStatusColor = if (isOnlineState) {
        AppColors.getOnlineColor()
    } else {
        AppColors.getOfflineColor()
    }
    
    var messageText by remember { mutableStateOf("") }
    val isSendEnabled by remember {
        derivedStateOf { messageText.isValidMessage() }
    }
    
    val listState = rememberLazyListState()
    var hasScrolledToBottom by remember { mutableStateOf(false) }
    
    LaunchedEffect(messagesState) {
        if (messagesState.isNotEmpty()) {
            if (!hasScrolledToBottom) {
                listState.scrollToItem(messagesState.size - 1)
                hasScrolledToBottom = true
            } else {
                listState.animateScrollToItem(messagesState.size - 1)
            }
        }
    }
    
    Scaffold(
        topBar = {
            ChatTopBar(
                connectionStatusText = connectionStatusText,
                connectionStatusColor = connectionStatusColor,
                onClearDb = { viewModel.clearDatabase() }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            ConnectionStatusBanner(
                isNetworkAvailable = networkAvailable,
                isSocketConnected = isOnlineState,
                networkType = networkType,
                onRetryClick = { viewModel.reconnect() }
            )
            ChatMessagesContent(
                messages = messagesState,
                currentUserId = currentUserId,
                listState = listState,
                onRetryMessage = { messageId -> viewModel.retryFailedMessage(messageId) },
                modifier = Modifier.weight(1f)
            )
            MessageInputSection(
                messageText = messageText,
                isSendEnabled = isSendEnabled,
                onMessageTextChange = { messageText = it },
                onSendMessage = {
                    viewModel.sendMessage(messageText)
                    messageText = ""
                }
            )
        }
        
        errorMessageState.letComposable { error ->
            if (shouldShowError) {
                ErrorDialog(
                    error = error,
                    onDismiss = { viewModel.clearError() }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChatTopBar(
    connectionStatusText: String,
    connectionStatusColor: Color,
    onClearDb: () -> Unit
) {
    TopAppBar(
        title = { Text(Strings.CHAT_ROOM_TITLE) },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.primary,
            titleContentColor = MaterialTheme.colorScheme.onPrimary
        ),
        actions = {
            IconButton(onClick = onClearDb) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Clear Database",
                    tint = MaterialTheme.colorScheme.onPrimary
                )
            }
            val showStatusIndicator = false
            if (showStatusIndicator) {
                Text(
                    text = connectionStatusText,
                    color = connectionStatusColor,
                    fontSize = Dimensions.TextSize12,
                    modifier = Modifier.padding(end = Dimensions.Spacing16)
                )
            }
        }
    )
}

@Composable
private fun ConnectionStatusBanner(
    isNetworkAvailable: Boolean,
    isSocketConnected: Boolean,
    networkType: NetworkType,
    onRetryClick: () -> Unit
) {
    val showBanner = !isNetworkAvailable || !isSocketConnected
    
    if (showBanner) {
        val (backgroundColor, message) = when {
            !isNetworkAvailable -> Pair(
                AppColors.getErrorBackgroundColor(),
                Strings.NO_INTERNET_CONNECTION
            )
            !isSocketConnected -> Pair(
                Color(0xFFFFF3E0),
                "Connecting to server..."
            )
            else -> return
        }
        
        Surface(
            color = backgroundColor,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Dimensions.PaddingMedium, vertical = Dimensions.PaddingSmall),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = message,
                        color = if (!isNetworkAvailable) AppColors.getErrorTextColor() else Color(0xFFE65100),
                        fontSize = Dimensions.TextSize14,
                        fontWeight = FontWeight.Bold
                    )
                    if (isNetworkAvailable && networkType != NetworkType.NONE) {
                        Text(
                            text = "Network: ${networkType.name}",
                            color = Color(0xFFE65100).copy(alpha = 0.7f),
                            fontSize = Dimensions.TextSize12
                        )
                    }
                }
                if (!isNetworkAvailable || !isSocketConnected) {
                    TextButton(onClick = onRetryClick) {
                        Text(
                            text = Strings.BUTTON_RETRY,
                            color = if (!isNetworkAvailable) AppColors.getErrorTextColor() else Color(0xFFE65100),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatMessagesContent(
    messages: List<ChatMessage>,
    currentUserId: String,
    listState: androidx.compose.foundation.lazy.LazyListState,
    onRetryMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (messages.isEmpty()) {
        EmptyChatState(modifier = modifier)
    } else {
        LazyColumn(
            state = listState,
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = Dimensions.ListHorizontalPadding, vertical = Dimensions.ListVerticalPadding),
            verticalArrangement = Arrangement.spacedBy(Dimensions.Spacing8)
        ) {
            items(
                items = messages,
                key = { it.id }
            ) { message ->
                ChatBubble(
                    message = message,
                    isFromCurrentUser = message.senderID == currentUserId,
                    onRetry = { onRetryMessage(message.id) }
                )
            }
        }
    }
}

@Composable
private fun EmptyChatState(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = Strings.NO_MESSAGES_YET,
            fontSize = Dimensions.TextSize16,
            fontWeight = FontWeight.Bold,
            color = AppColors.getSecondaryTextColor()
        )
    }
}

@Composable
private fun ChatBubble(
    message: ChatMessage,
    isFromCurrentUser: Boolean,
    onRetry: () -> Unit
) {
    val isFailed = message.status == MessageStatus.FAILED
    
    val bubbleColor = when {
        isFailed -> Color(0xFFFFEBEE)
        isFromCurrentUser -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.surfaceVariant
    }
    
    val textColor = when {
        isFailed -> Color(0xFFB71C1C)
        isFromCurrentUser -> MaterialTheme.colorScheme.onPrimary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    
    val alignment = if (isFromCurrentUser) Alignment.End else Alignment.Start
    val bubbleShape = if (isFromCurrentUser) {
        RoundedCornerShape(16.dp, 16.dp, 4.dp, 16.dp)
    } else {
        RoundedCornerShape(16.dp, 16.dp, 16.dp, 4.dp)
    }
    
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = alignment
    ) {
        if (!isFromCurrentUser) {
            Text(
                text = message.senderID,
                fontSize = Dimensions.TextSize12,
                color = AppColors.getSecondaryTextColor(),
                modifier = Modifier.padding(start = 4.dp, bottom = 2.dp)
            )
        }
        
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = if (isFromCurrentUser) Arrangement.End else Arrangement.Start,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (isFailed && isFromCurrentUser) {
                RetryButton(onClick = onRetry)
                Spacer(modifier = Modifier.width(8.dp))
            }
            
            Box(
                modifier = Modifier
                    .widthIn(max = 280.dp)
                    .clip(bubbleShape)
                    .background(bubbleColor)
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Column {
                    SelectionContainer {
                        Text(
                            text = message.message,
                            color = textColor,
                            fontSize = Dimensions.TextSize14
                        )
                    }
                    
                    Row(
                        modifier = Modifier.align(Alignment.End),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (isFailed) {
                            Text(
                                text = "Failed to send",
                                fontSize = Dimensions.TextSize10,
                                color = Color(0xFFB71C1C).copy(alpha = 0.8f)
                            )
                        } else {
                            Text(
                                text = message.receivedTime.formatTime(),
                                fontSize = Dimensions.TextSize10,
                                color = textColor.copy(alpha = 0.7f)
                            )
                        }
                        
                        if (isFromCurrentUser) {
                            MessageStatusIndicator(
                                status = message.status,
                                tintColor = if (isFailed) Color(0xFFB71C1C) else textColor.copy(alpha = 0.7f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RetryButton(onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        color = Color(0xFFE53935),
        shape = CircleShape
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxSize()
        ) {
            Icon(
                imageVector = Icons.Default.Refresh,
                contentDescription = "Retry",
                tint = Color.White,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun MessageInputSection(
    messageText: String,
    isSendEnabled: Boolean,
    onMessageTextChange: (String) -> Unit,
    onSendMessage: () -> Unit
) {
    val inputScrollState = rememberScrollState()
    
    val gradientColors = listOf(
        Color(0xFFF8F9FA),
        Color(0xFFFFFFFF)
    )
    
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 8.dp,
                shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                ambientColor = Color.Black.copy(alpha = 0.1f),
                spotColor = Color.Black.copy(alpha = 0.15f)
            ),
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        color = Color.Transparent
    ) {
        Box(
            modifier = Modifier
                .background(
                    brush = Brush.verticalGradient(gradientColors)
                )
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp, max = 140.dp)
                        .shadow(
                            elevation = 4.dp,
                            shape = RoundedCornerShape(24.dp),
                            ambientColor = Color(0xFF075E54).copy(alpha = 0.1f)
                        ),
                    shape = RoundedCornerShape(24.dp),
                    color = Color.White,
                    tonalElevation = 2.dp
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                    ) {
                        BasicTextField(
                            value = messageText,
                            onValueChange = onMessageTextChange,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 40.dp, max = 120.dp)
                                .verticalScroll(inputScrollState)
                                .padding(vertical = 10.dp),
                            textStyle = LocalTextStyle.current.copy(
                                fontSize = Dimensions.TextSize16,
                                color = Color(0xFF1F2937)
                            ),
                            decorationBox = { innerTextField ->
                                Box(
                                    modifier = Modifier.fillMaxWidth(),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    if (messageText.isEmpty()) {
                                        Text(
                                            text = Strings.MESSAGE_PLACEHOLDER,
                                            color = Color(0xFF9CA3AF),
                                            fontSize = Dimensions.TextSize16
                                        )
                                    }
                                    innerTextField()
                                }
                            }
                        )
                    }
                }
                
                val sendButtonColor = if (isSendEnabled) {
                    Brush.linearGradient(
                        colors = listOf(
                            Color(0xFF075E54),
                            Color(0xFF128C7E)
                        )
                    )
                } else {
                    Brush.linearGradient(
                        colors = listOf(
                            Color(0xFFBDBDBD),
                            Color(0xFF9E9E9E)
                        )
                    )
                }
                
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .shadow(
                            elevation = if (isSendEnabled) 6.dp else 2.dp,
                            shape = CircleShape,
                            ambientColor = if (isSendEnabled) Color(0xFF075E54).copy(alpha = 0.3f) else Color.Gray.copy(alpha = 0.2f)
                        )
                        .clip(CircleShape)
                        .background(sendButtonColor),
                    contentAlignment = Alignment.Center
                ) {
                    IconButton(
                        onClick = onSendMessage,
                        enabled = isSendEnabled,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.Send,
                            contentDescription = Strings.SEND_ICON_DESCRIPTION,
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ErrorDialog(
    error: String,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(Strings.ERROR_TITLE) },
        text = { Text(error) },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(Strings.BUTTON_OK)
            }
        }
    )
}

@Composable
private fun MessageStatusIndicator(
    status: MessageStatus,
    tintColor: Color
) {
    val icon = when (status) {
        MessageStatus.PENDING -> Icons.Default.Schedule
        MessageStatus.SENDING -> Icons.Default.Done
        MessageStatus.SENT -> Icons.Default.DoneAll
        MessageStatus.FAILED -> Icons.Default.ErrorOutline
    }
    
    Icon(
        imageVector = icon,
        contentDescription = when (status) {
            MessageStatus.PENDING -> "Pending"
            MessageStatus.SENDING -> "Sending"
            MessageStatus.SENT -> "Sent"
            MessageStatus.FAILED -> "Failed"
        },
        tint = tintColor,
        modifier = Modifier.size(14.dp)
    )
}

