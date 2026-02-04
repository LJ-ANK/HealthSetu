package com.example.healthsetu

import android.app.Application
import android.util.Log
import com.example.healthsetu.firebase.FirebaseManager
import dagger.hilt.android.HiltAndroidApp

/**
 * Application class for HealthSetu
 * Annotated with @HiltAndroidApp to enable Hilt dependency injection
 */
@HiltAndroidApp
class HealthSetuApplication : Application() {
    
    companion object {
        private const val TAG = "HealthSetuApplication"
    }
    
    override fun onCreate() {
        super.onCreate()
        
        Log.d(TAG, "Application onCreate() started")
        
        try {
            // Initialize Firebase services
            initializeFirebase()
            Log.d(TAG, "Firebase initialization completed successfully")
        } catch (e: Exception) {
            Log.e(TAG, "Error during application initialization", e)
            // Don't crash the app, just log the error
        }
        
        Log.d(TAG, "Application onCreate() completed")
    }
    
    private fun initializeFirebase() {
        try {
            // Initialize Firebase Manager with all services
            FirebaseManager.getInstance().initialize(this)
            Log.d(TAG, "FirebaseManager initialized")
            
            // Set up Crashlytics user properties
            FirebaseManager.getInstance().setCustomKey("app_version", BuildConfig.VERSION_NAME)
            FirebaseManager.getInstance().setCustomKey("build_type", BuildConfig.BUILD_TYPE)
            Log.d(TAG, "Crashlytics properties set")
            
            // Log application start
            FirebaseManager.getInstance().logAnalyticsEvent(
                this,
                "app_start",
                mapOf(
                    "version" to BuildConfig.VERSION_NAME,
                    "build_type" to BuildConfig.BUILD_TYPE
                )
            )
            Log.d(TAG, "Analytics event logged")
            
        } catch (e: Exception) {
            Log.e(TAG, "Firebase initialization failed", e)
            // Try to log the error to Crashlytics if possible
            try {
                FirebaseManager.getInstance().logError(e, "Firebase initialization failed")
            } catch (crashlyticsError: Exception) {
                Log.e(TAG, "Could not log to Crashlytics", crashlyticsError)
            }
        }
    }
}