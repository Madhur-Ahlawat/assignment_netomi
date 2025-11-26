package com.netomi.chat.activities
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModelProvider
import com.netomi.chat.ui.composition.LocalChatViewModel
import com.netomi.chat.ui.screens.ChatRoomScreen
import com.netomi.chat.ui.theme.NetomiChatTheme
import com.netomi.chat.viewmodel.ChatViewModel
import com.netomi.chat.viewmodel.ViewModelFactoryProvider
import dagger.hilt.android.AndroidEntryPoint
import dagger.hilt.android.EntryPointAccessors
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val viewModel: ChatViewModel by viewModels {
        val factoryProvider = EntryPointAccessors.fromActivity(
            this,
            ViewModelFactoryProvider::class.java
        )
        factoryProvider.viewModelFactory()
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            NetomiChatTheme {
                CompositionLocalProvider(LocalChatViewModel provides viewModel) {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background
                    ) {
                        LaunchedEffect(viewModel) {
                            viewModel.isOnline.collect { online ->
                                if (online) {
                                    viewModel.retryQueuedMessages()
                                }
                            }
                        }
                        ChatRoomScreen()
                    }
                }
            }
        }
    }
    override fun onResume() {
        super.onResume()
        viewModel.syncMessagesFromDatabase()
    }
    override fun onDestroy() {
        super.onDestroy()
        viewModel.clearMessages()
    }
}