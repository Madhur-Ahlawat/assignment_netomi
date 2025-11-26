package com.netomi.chat.utils
import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton
@Singleton
class DataStoreManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        private const val DATA_STORE_NAME = "encrypted_preferences"
        private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(DATA_STORE_NAME)
        private val KEY_USER_ID = stringPreferencesKey("user_id")
        private val KEY_IS_FIRST_LAUNCH = booleanPreferencesKey("is_first_launch")
        private val KEY_ENCRYPTION_ENABLED = booleanPreferencesKey("encryption_enabled")
    }
    private val dataStore: DataStore<Preferences> = context.dataStore
    val userId: Flow<String?> = dataStore.data.map { preferences ->
        preferences[KEY_USER_ID]
    }
    suspend fun saveUserId(userId: String) {
        dataStore.edit { preferences ->
            preferences[KEY_USER_ID] = userId
        }
        Logger.d("DataStoreManager", "User ID saved to DataStore")
    }
    val isFirstLaunch: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[KEY_IS_FIRST_LAUNCH] ?: true
    }
    suspend fun setFirstLaunchComplete() {
        dataStore.edit { preferences ->
            preferences[KEY_IS_FIRST_LAUNCH] = false
        }
        Logger.d("DataStoreManager", "First launch flag set to false")
    }
    val isEncryptionEnabled: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[KEY_ENCRYPTION_ENABLED] ?: true
    }
    suspend fun setEncryptionEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[KEY_ENCRYPTION_ENABLED] = enabled
        }
        Logger.d("DataStoreManager", "Encryption enabled set to: $enabled")
    }
}