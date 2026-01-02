package com.example.healthsetu.firebase

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageReference

/**
 * Centralized Firebase Manager
 * Provides easy access to all Firebase services
 */
object FirebaseManager {
    
    // Firebase Authentication instance
    val auth: FirebaseAuth by lazy {
        FirebaseAuth.getInstance()
    }
    
    // Cloud Firestore instance
    val firestore: FirebaseFirestore by lazy {
        FirebaseFirestore.getInstance()
    }
    
    // Firebase Storage instance
    val storage: FirebaseStorage by lazy {
        FirebaseStorage.getInstance()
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
        const val REGISTERED_USERS = "Registered_users"
        const val USERS = "Registered_users" // Alias for backward compatibility
        const val HEALTH_RECORDS = "healthRecords"
        const val HEALTH_WORKERS = "healthWorkers"
        const val VISITS = "visits"
        const val ALERTS = "alerts"
        const val EMERGENCIES = "emergencies"
        const val VILLAGES = "villages"
        const val VACCINATIONS = "vaccinations"
    }
    
    // Storage folder references
    object StorageFolders {
        const val PROFILE_PICTURES = "profile_pictures"
        const val HEALTH_DOCUMENTS = "health_documents"
        const val PRESCRIPTIONS = "prescriptions"
        const val LAB_REPORTS = "lab_reports"
        const val QR_CODES = "qr_codes"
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
}
