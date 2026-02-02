package com.example.healthsetu

import android.app.Application
import com.example.healthsetu.firebase.FirebaseManager
import dagger.hilt.android.HiltAndroidApp

/**
 * Application class for HealthSetu
 * Annotated with @HiltAndroidApp to enable Hilt dependency injection
 */
@HiltAndroidApp
class HealthSetuApplication : Application() {
    
    override fun onCreate() {
        super.onCreate()
        
        // Initialize Firebase services
        initializeFirebase()
        
        // Initialize any application-level components here
        // For example: logging, crash reporting, etc.
        
        if (BuildConfig.ENABLE_LOGGING) {
            // Enable debug logging in debug builds
            // This can be used for Firebase debugging, network logging, etc.
        }
    }
    
    private fun initializeFirebase() {
        try {
            // Initialize Firebase Manager with all services
            FirebaseManager.getInstance().initialize(this)
            
            // Set up Crashlytics user properties
            FirebaseManager.getInstance().setCustomKey("app_version", BuildConfig.VERSION_NAME)
            FirebaseManager.getInstance().setCustomKey("build_type", BuildConfig.BUILD_TYPE)
            
            // Log application start
            FirebaseManager.getInstance().logAnalyticsEvent(
                this,
                "app_start",
                mapOf(
                    "version" to BuildConfig.VERSION_NAME,
                    "build_type" to BuildConfig.BUILD_TYPE
                )
            )
            
        } catch (e: Exception) {
            // Log initialization error
            FirebaseManager.getInstance().logError(e, "Firebase initialization failed")
        }
    }
}