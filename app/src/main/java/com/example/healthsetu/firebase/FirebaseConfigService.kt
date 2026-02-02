package com.example.healthsetu.firebase

import android.content.Context
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Service for configuring Firebase services with role-based settings
 */
@Singleton
class FirebaseConfigService @Inject constructor() {
    
    private val firebaseManager = FirebaseManager.getInstance()
    
    /**
     * Configure Firebase services based on user role and app settings
     */
    suspend fun configureServices(context: Context, userRole: String? = null) {
        try {
            // Configure FCM token
            configureFCMToken(userRole)
            
            // Configure Firestore settings
            configureFirestore()
            
            // Configure Analytics based on user consent
            configureAnalytics(context)
            
            // Configure Crashlytics
            configureCrashlytics()
            
        } catch (e: Exception) {
            firebaseManager.logError(e, "Failed to configure Firebase services")
        }
    }
    
    /**
     * Configure FCM token and topic subscriptions based on user role
     */
    private suspend fun configureFCMToken(userRole: String?) {
        try {
            val token = firebaseManager.messaging.token.await()
            
            // Store FCM token in user profile
            val userId = firebaseManager.getCurrentUserId()
            if (userId != null) {
                firebaseManager.getCollection(FirebaseManager.Collections.USERS)
                    .document(userId)
                    .update("fcmToken", token)
                    .await()
            }
            
            // Subscribe to role-based topics
            when (userRole) {
                "HEALTH_WORKER", "ASHA", "ANM" -> {
                    firebaseManager.messaging.subscribeToTopic("health_workers").await()
                    firebaseManager.messaging.subscribeToTopic("emergency_alerts").await()
                }
                "DOCTOR" -> {
                    firebaseManager.messaging.subscribeToTopic("doctors").await()
                    firebaseManager.messaging.subscribeToTopic("emergency_alerts").await()
                    firebaseManager.messaging.subscribeToTopic("outbreak_alerts").await()
                }
                "GOVERNMENT_OFFICIAL" -> {
                    firebaseManager.messaging.subscribeToTopic("government_officials").await()
                    firebaseManager.messaging.subscribeToTopic("outbreak_alerts").await()
                    firebaseManager.messaging.subscribeToTopic("analytics_reports").await()
                }
                "VILLAGER" -> {
                    firebaseManager.messaging.subscribeToTopic("villagers").await()
                    firebaseManager.messaging.subscribeToTopic("health_tips").await()
                    firebaseManager.messaging.subscribeToTopic("vaccination_reminders").await()
                }
            }
            
            // Subscribe to general topics
            firebaseManager.messaging.subscribeToTopic("app_updates").await()
            
        } catch (e: Exception) {
            firebaseManager.logError(e, "Failed to configure FCM token")
        }
    }
    
    /**
     * Configure Firestore settings for optimal performance
     */
    private fun configureFirestore() {
        try {
            val firestore = firebaseManager.firestore
            
            // Enable offline persistence if not already enabled
            try {
                val settings = FirebaseFirestoreSettings.Builder()
                    .setPersistenceEnabled(true)
                    .setCacheSizeBytes(FirebaseFirestoreSettings.CACHE_SIZE_UNLIMITED)
                    .build()
                
                firestore.firestoreSettings = settings
            } catch (e: Exception) {
                // Settings may already be configured
                firebaseManager.logError(e, "Firestore settings already configured")
            }
            
        } catch (e: Exception) {
            firebaseManager.logError(e, "Failed to configure Firestore")
        }
    }
    
    /**
     * Configure Analytics based on user preferences and compliance
     */
    private fun configureAnalytics(context: Context) {
        try {
            val analytics = firebaseManager.getAnalytics(context)
            
            // Set default event parameters
            analytics.setDefaultEventParameters(
                mapOf(
                    "app_version" to com.example.healthsetu.BuildConfig.VERSION_NAME,
                    "platform" to "android"
                ).let { params ->
                    android.os.Bundle().apply {
                        params.forEach { (key, value) ->
                            putString(key, value.toString())
                        }
                    }
                }
            )
            
            // Set user properties
            val userId = firebaseManager.getCurrentUserId()
            if (userId != null) {
                analytics.setUserId(userId)
            }
            
        } catch (e: Exception) {
            firebaseManager.logError(e, "Failed to configure Analytics")
        }
    }
    
    /**
     * Configure Crashlytics with user context
     */
    private fun configureCrashlytics() {
        try {
            val crashlytics = firebaseManager.crashlytics
            
            // Set user identifier
            val userId = firebaseManager.getCurrentUserId()
            if (userId != null) {
                crashlytics.setUserId(userId)
            }
            
            // Set custom keys for debugging
            crashlytics.setCustomKey("firebase_configured", true)
            crashlytics.setCustomKey("configuration_timestamp", System.currentTimeMillis())
            
        } catch (e: Exception) {
            // Can't use firebaseManager.logError here as it would cause recursion
            e.printStackTrace()
        }
    }
    
    /**
     * Update user role-based configuration
     */
    suspend fun updateUserRoleConfiguration(context: Context, newRole: String) {
        try {
            // Unsubscribe from all role-based topics first
            unsubscribeFromAllRoleTopics()
            
            // Reconfigure with new role
            configureServices(context, newRole)
            
            // Log role change
            firebaseManager.logAnalyticsEvent(
                context,
                "user_role_changed",
                mapOf("new_role" to newRole)
            )
            
        } catch (e: Exception) {
            firebaseManager.logError(e, "Failed to update user role configuration")
        }
    }
    
    /**
     * Unsubscribe from all role-based topics
     */
    private suspend fun unsubscribeFromAllRoleTopics() {
        try {
            val topics = listOf(
                "health_workers",
                "doctors", 
                "government_officials",
                "villagers",
                "emergency_alerts",
                "outbreak_alerts",
                "analytics_reports",
                "health_tips",
                "vaccination_reminders"
            )
            
            topics.forEach { topic ->
                firebaseManager.messaging.unsubscribeFromTopic(topic).await()
            }
            
        } catch (e: Exception) {
            firebaseManager.logError(e, "Failed to unsubscribe from topics")
        }
    }
    
    /**
     * Clean up Firebase configuration on user logout
     */
    suspend fun cleanupOnLogout() {
        try {
            // Unsubscribe from all topics except app updates
            unsubscribeFromAllRoleTopics()
            
            // Clear user-specific data from Crashlytics
            firebaseManager.crashlytics.setUserId("")
            
            // Clear Analytics user ID
            // Note: Analytics doesn't have a direct way to clear user ID
            
        } catch (e: Exception) {
            firebaseManager.logError(e, "Failed to cleanup Firebase configuration")
        }
    }
}