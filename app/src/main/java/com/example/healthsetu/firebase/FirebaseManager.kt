package com.example.healthsetu.firebase

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageReference
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.google.firebase.functions.FirebaseFunctions
import com.google.firebase.perf.FirebasePerformance
import android.content.Context

/**
 * Centralized Firebase Manager
 * Provides easy access to all Firebase services with proper initialization
 */
class FirebaseManager private constructor() {
    
    companion object {
        @Volatile
        private var INSTANCE: FirebaseManager? = null
        
        fun getInstance(): FirebaseManager {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: FirebaseManager().also { INSTANCE = it }
            }
        }
    }
    
    // Firebase Authentication instance
    val auth: FirebaseAuth by lazy {
        FirebaseAuth.getInstance()
    }
    
    // Cloud Firestore instance
    val firestore: FirebaseFirestore by lazy {
        FirebaseFirestore.getInstance().apply {
            // Enable offline persistence
            try {
                val settings = FirebaseFirestoreSettings.Builder()
                    .setPersistenceEnabled(true)
                    .setCacheSizeBytes(FirebaseFirestoreSettings.CACHE_SIZE_UNLIMITED)
                    .build()
                firestoreSettings = settings
            } catch (e: Exception) {
                // Settings may already be configured
                logError(e, "Firestore settings already configured")
            }
        }
    }
    
    // Firebase Storage instance
    val storage: FirebaseStorage by lazy {
        FirebaseStorage.getInstance()
    }
    
    // Firebase Cloud Messaging instance
    val messaging: FirebaseMessaging by lazy {
        FirebaseMessaging.getInstance()
    }
    
    // Firebase Analytics instance
    private var analytics: FirebaseAnalytics? = null
    
    fun getAnalytics(context: Context): FirebaseAnalytics {
        return analytics ?: FirebaseAnalytics.getInstance(context).also { analytics = it }
    }
    
    // Firebase Crashlytics instance
    val crashlytics: FirebaseCrashlytics by lazy {
        FirebaseCrashlytics.getInstance()
    }
    
    // Firebase Cloud Functions instance
    val functions: FirebaseFunctions by lazy {
        FirebaseFunctions.getInstance()
    }
    
    // Firebase Performance Monitoring instance
    val performance: FirebasePerformance by lazy {
        FirebasePerformance.getInstance()
    }
    
    /**
     * Initialize Firebase services with proper configuration
     */
    fun initialize(context: Context) {
        // Initialize Analytics
        getAnalytics(context)
        
        // Configure Crashlytics
        crashlytics.setCrashlyticsCollectionEnabled(true)
        
        // Configure Performance Monitoring
        performance.isPerformanceCollectionEnabled = true
        
        // Enable Firestore offline persistence
        firestore.enableNetwork()
    }
    
    /**
     * Check if a user is currently logged in
     * @return true if user is logged in, false otherwise
     */
    fun isUserLoggedIn(): Boolean {
        return auth.currentUser != null
    }
    
    /**
     * Get the currently logged-in user
     * @return FirebaseUser if logged in, null otherwise
     */
    fun getCurrentUser(): FirebaseUser? {
        return auth.currentUser
    }
    
    /**
     * Get the current user's ID
     * @return User ID if logged in, null otherwise
     */
    fun getCurrentUserId(): String? {
        return auth.currentUser?.uid
    }
    
    /**
     * Get the current user's phone number
     * @return Phone number if available, null otherwise
     */
    fun getCurrentUserPhone(): String? {
        return auth.currentUser?.phoneNumber
    }
    
    /**
     * Sign out the current user
     */
    fun signOut() {
        auth.signOut()
    }
    
    // Firestore collection references
    object Collections {
        const val USERS = "users"
        const val VILLAGERS = "villagers"
        const val HEALTH_RECORDS = "healthRecords"
        const val HEALTH_WORKERS = "healthWorkers"
        const val EMERGENCIES = "emergencies"
        const val OUTBREAK_ALERTS = "outbreakAlerts"
        const val VACCINATIONS = "vaccinations"
        const val VILLAGES = "villages"
        const val ANALYTICS = "analytics"
        const val SYNC_QUEUE = "syncQueue"
        const val AUDIT_LOGS = "auditLogs"
        const val NOTIFICATIONS = "notifications"
        const val GOVERNMENT_SCHEMES = "governmentSchemes"
        const val DATA_CONFLICTS = "dataConflicts"
        const val HEALTHCARE_FACILITIES = "healthcareFacilities"
        const val APPOINTMENTS = "appointments"
        
        // Legacy support
        const val REGISTERED_USERS = "users" // Alias for backward compatibility
        const val VISITS = "healthRecords" // Alias for backward compatibility
        const val ALERTS = "outbreakAlerts" // Alias for backward compatibility
    }
    
    // Storage folder references
    object StorageFolders {
        const val PROFILE_PICTURES = "profile_pictures"
        const val HEALTH_DOCUMENTS = "health_documents"
        const val PRESCRIPTIONS = "prescriptions"
        const val LAB_REPORTS = "lab_reports"
        const val QR_CODES = "qr_codes"
        const val VACCINATION_CERTIFICATES = "vaccination_certificates"
        const val EMERGENCY_DOCUMENTS = "emergency_documents"
        const val ANALYTICS_EXPORTS = "analytics_exports"
        const val BACKUPS = "backups"
        const val TEMP_UPLOADS = "temp_uploads"
    }
    
    // Cloud Functions references
    object Functions {
        const val VALIDATE_USER_ROLE = "validateUserRole"
        const val UPDATE_USER_PROFILE = "updateUserProfile"
        const val VALIDATE_VITAL_SIGNS = "validateVitalSigns"
        const val GENERATE_HEALTH_SUMMARY = "generateHealthSummary"
        const val NOTIFY_EMERGENCY_CONTACTS = "notifyEmergencyContacts"
        const val FIND_NEAREST_HEALTHCARE = "findNearestHealthcare"
        const val TRACK_EMERGENCY_RESPONSE = "trackEmergencyResponse"
        const val ANALYZE_SYMPTOM_PATTERNS = "analyzeSymptomPatterns"
        const val DETECT_OUTBREAKS = "detectOutbreaks"
        const val GENERATE_RISK_ASSESSMENT = "generateRiskAssessment"
        const val EXPORT_ANALYTICS_DATA = "exportAnalyticsData"
        const val SEND_HEALTH_CAMP_NOTIFICATIONS = "sendHealthCampNotifications"
        const val RESOLVE_DATA_CONFLICTS = "resolveDataConflicts"
        const val LOG_DATA_ACCESS = "logDataAccess"
        const val LOG_DATA_MODIFICATION = "logDataModification"
        const val GENERATE_AUDIT_REPORT = "generateAuditReport"
    }
    
    /**
     * Get a Firestore collection reference
     * @param collectionName Name of the collection
     * @return CollectionReference
     */
    fun getCollection(collectionName: String) = firestore.collection(collectionName)
    
    /**
     * Get a Storage reference for a specific path
     * @param path Storage path
     * @return StorageReference
     */
    fun getStorageReference(path: String): StorageReference {
        return storage.reference.child(path)
    }
    
    /**
     * Get a Cloud Function reference
     * @param functionName Name of the function
     * @return HttpsCallableReference
     */
    fun getFunction(functionName: String) = functions.getHttpsCallable(functionName)
    
    /**
     * Log custom analytics event
     * @param context Application context
     * @param eventName Name of the event
     * @param parameters Event parameters
     */
    fun logAnalyticsEvent(context: Context, eventName: String, parameters: Map<String, Any>? = null) {
        val bundle = android.os.Bundle()
        parameters?.forEach { (key, value) ->
            when (value) {
                is String -> bundle.putString(key, value)
                is Int -> bundle.putInt(key, value)
                is Long -> bundle.putLong(key, value)
                is Double -> bundle.putDouble(key, value)
                is Boolean -> bundle.putBoolean(key, value)
                else -> bundle.putString(key, value.toString())
            }
        }
        getAnalytics(context).logEvent(eventName, bundle)
    }
    
    /**
     * Log custom error to Crashlytics
     * @param throwable The error to log
     * @param message Custom message
     */
    fun logError(throwable: Throwable, message: String? = null) {
        message?.let { crashlytics.log(it) }
        crashlytics.recordException(throwable)
    }
    
    /**
     * Set user identifier for Crashlytics
     * @param userId User ID
     */
    fun setUserId(userId: String) {
        crashlytics.setUserId(userId)
    }
    
    /**
     * Set custom key-value pair for Crashlytics
     * @param key Custom key
     * @param value Custom value
     */
    fun setCustomKey(key: String, value: String) {
        crashlytics.setCustomKey(key, value)
    }
}
