package com.netomi.chat.constants
import com.netomi.chat.utils.SecureCredentialsManager
import javax.inject.Inject
import javax.inject.Singleton
@Singleton
class AppConstants @Inject constructor(
    private val secureCredentialsManager: SecureCredentialsManager
) {
    companion object {
        const val DEFAULT_PIESOCKET_CLUSTER_ID = "s15473.blr1"
        const val DEFAULT_PIESOCKET_API_KEY = "MblMRVIhzWSPGUDjv4qD6bOANPPjQgK0nCcmqCik"
        const val DEFAULT_PIESOCKET_API_SECRET = "z6dmPnisqnUgq80zu6WQIDE2Dyo5Io0Y"
        const val DEFAULT_PIESOCKET_API_ID = "20119"
        const val DEFAULT_PIESOCKET_CHANNEL = "1"
        const val DATABASE_NAME = "chat_database"
        const val DATABASE_VERSION = 3
        const val USER_ID_PREFIX = "user_"
        const val USER_ID_LENGTH = 8
        const val MAX_UNREAD_COUNT = 99
        const val UNREAD_BADGE_MAX_TEXT = "99+"
    }
    fun initializeCredentialsIfNeeded() {
        if (!secureCredentialsManager.areCredentialsInitialized()) {
            secureCredentialsManager.initializeCredentials(
                clusterId = DEFAULT_PIESOCKET_CLUSTER_ID,
                apiKey = DEFAULT_PIESOCKET_API_KEY,
                apiSecret = DEFAULT_PIESOCKET_API_SECRET,
                apiId = DEFAULT_PIESOCKET_API_ID,
                channel = DEFAULT_PIESOCKET_CHANNEL
            )
        }
    }
    val PIESOCKET_CLUSTER_ID: String
        get() = secureCredentialsManager.getClusterId() ?: DEFAULT_PIESOCKET_CLUSTER_ID
    val PIESOCKET_API_KEY: String
        get() = secureCredentialsManager.getApiKey() ?: DEFAULT_PIESOCKET_API_KEY
    val PIESOCKET_API_SECRET: String
        get() = secureCredentialsManager.getApiSecret() ?: DEFAULT_PIESOCKET_API_SECRET
    val PIESOCKET_API_ID: String
        get() = secureCredentialsManager.getApiId() ?: DEFAULT_PIESOCKET_API_ID
    val PIESOCKET_CHANNEL: String
        get() = secureCredentialsManager.getChannel() ?: DEFAULT_PIESOCKET_CHANNEL
}