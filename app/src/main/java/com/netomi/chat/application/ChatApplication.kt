package com.netomi.chat.application
import android.app.Application
import com.netomi.chat.constants.AppConstants
import com.netomi.chat.utils.Logger
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject
@HiltAndroidApp
class ChatApplication : Application() {
    @Inject
    lateinit var appConstants: AppConstants
    override fun onCreate() {
        super.onCreate()
        initializeComponents()
    }
    private fun initializeComponents() {
        Logger.d(TAG, "Application onCreate() called")
        Logger.d(TAG, "Hilt dependency injection initialized")
        Logger.d(TAG, "Room database: Will be initialized on first access via DatabaseModule")
        Logger.d(TAG, "SocketService: Will be initialized via ServiceModule")
        Logger.d(TAG, "ChatRepository: Will be initialized via constructor injection")
        Logger.d(TAG, "ViewModelFactory: Will be initialized via ViewModelFactoryModule")
        Logger.d(TAG, "Database name: ${AppConstants.DATABASE_NAME}")
        Logger.d(TAG, "Database version: ${AppConstants.DATABASE_VERSION}")
        Logger.d(TAG, "Secure credentials: Will be initialized on first access via AppConstants")
    }
    override fun onTerminate() {
        super.onTerminate()
        Logger.d(TAG, "Application terminating - cleanup handled by component lifecycles")
    }
    override fun onLowMemory() {
        super.onLowMemory()
        Logger.w(TAG, "Low memory warning - consider releasing cached resources")
    }
    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        Logger.d(TAG, "Memory trim requested - level: $level")
    }
    companion object {
        private const val TAG = "ChatApplication"
    }
}