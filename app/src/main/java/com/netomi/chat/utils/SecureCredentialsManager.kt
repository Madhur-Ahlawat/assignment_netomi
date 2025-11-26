package com.netomi.chat.utils
import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
@Singleton
class SecureCredentialsManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        private const val PREFS_FILE_NAME = "secure_credentials"
        private const val KEY_PIESOCKET_CLUSTER_ID = "piesocket_cluster_id"
        private const val KEY_PIESOCKET_API_KEY = "piesocket_api_key"
        private const val KEY_PIESOCKET_API_SECRET = "piesocket_api_secret"
        private const val KEY_PIESOCKET_API_ID = "piesocket_api_id"
        private const val KEY_PIESOCKET_CHANNEL = "piesocket_channel"
        private const val KEY_CREDENTIALS_INITIALIZED = "credentials_initialized"
    }
    private val masterKey: MasterKey by lazy {
        MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
    }
    private val encryptedPrefs: SharedPreferences by lazy {
        EncryptedSharedPreferences.create(
            context,
            PREFS_FILE_NAME,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }
    fun areCredentialsInitialized(): Boolean {
        return encryptedPrefs.getBoolean(KEY_CREDENTIALS_INITIALIZED, false)
    }
    fun initializeCredentials(
        clusterId: String,
        apiKey: String,
        apiSecret: String,
        apiId: String,
        channel: String
    ) {
        encryptedPrefs.edit().apply {
            putString(KEY_PIESOCKET_CLUSTER_ID, clusterId)
            putString(KEY_PIESOCKET_API_KEY, apiKey)
            putString(KEY_PIESOCKET_API_SECRET, apiSecret)
            putString(KEY_PIESOCKET_API_ID, apiId)
            putString(KEY_PIESOCKET_CHANNEL, channel)
            putBoolean(KEY_CREDENTIALS_INITIALIZED, true)
            apply()
        }
        Logger.d("SecureCredentialsManager", "PieSocket credentials initialized securely")
    }
    fun getClusterId(): String? {
        return encryptedPrefs.getString(KEY_PIESOCKET_CLUSTER_ID, null)
    }
    fun getApiKey(): String? {
        return encryptedPrefs.getString(KEY_PIESOCKET_API_KEY, null)
    }
    fun getApiSecret(): String? {
        return encryptedPrefs.getString(KEY_PIESOCKET_API_SECRET, null)
    }
    fun getApiId(): String? {
        return encryptedPrefs.getString(KEY_PIESOCKET_API_ID, null)
    }
    fun getChannel(): String? {
        return encryptedPrefs.getString(KEY_PIESOCKET_CHANNEL, null)
    }
    fun updateClusterId(clusterId: String) {
        encryptedPrefs.edit().putString(KEY_PIESOCKET_CLUSTER_ID, clusterId).apply()
    }
    fun updateApiKey(apiKey: String) {
        encryptedPrefs.edit().putString(KEY_PIESOCKET_API_KEY, apiKey).apply()
    }
    fun updateApiSecret(apiSecret: String) {
        encryptedPrefs.edit().putString(KEY_PIESOCKET_API_SECRET, apiSecret).apply()
    }
    fun updateApiId(apiId: String) {
        encryptedPrefs.edit().putString(KEY_PIESOCKET_API_ID, apiId).apply()
    }
    fun updateChannel(channel: String) {
        encryptedPrefs.edit().putString(KEY_PIESOCKET_CHANNEL, channel).apply()
    }
    fun clearCredentials() {
        encryptedPrefs.edit().clear().apply()
        Logger.d("SecureCredentialsManager", "All credentials cleared")
    }
}