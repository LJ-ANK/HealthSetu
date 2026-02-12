package com.example.healthsetu.auth

import android.content.Context
import com.example.healthsetu.firebase.FirebaseManager
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Service for automatic token refresh and session management
 * Handles Firebase Auth token refresh and maintains secure token storage
 */
@Singleton
class TokenRefreshService @Inject constructor(
    private val context: Context,
    private val secureStorageService: SecureStorageService
) {
    
    private val firebaseAuth = FirebaseAuth.getInstance()
    private val firebaseManager = FirebaseManager.getInstance()
    
    private val _tokenRefreshState = MutableStateFlow<TokenRefreshState>(TokenRefreshState.Idle)
    val tokenRefreshState: StateFlow<TokenRefreshState> = _tokenRefreshState
    
    private var refreshJob: Job? = null
    private val refreshScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    
    companion object {
        private const val TOKEN_REFRESH_THRESHOLD_MINUTES = 5 // Refresh token 5 minutes before expiry
        private const val TOKEN_REFRESH_INTERVAL_MINUTES = 30 // Check every 30 minutes
        private const val MAX_RETRY_ATTEMPTS = 3
        private const val RETRY_DELAY_MS = 5000L // 5 seconds
    }
    
    /**
     * Start automatic token refresh monitoring
     */
    fun startTokenRefreshMonitoring() {
        stopTokenRefreshMonitoring() // Stop any existing monitoring
        
        refreshJob = refreshScope.launch {
            while (isActive) {
                try {
                    checkAndRefreshToken()
                    delay(TOKEN_REFRESH_INTERVAL_MINUTES * 60 * 1000L) // Convert to milliseconds
                } catch (e: Exception) {
                    firebaseManager.logError(e, "Token refresh monitoring error")
                    delay(RETRY_DELAY_MS)
                }
            }
        }
    }
    
    /**
     * Stop automatic token refresh monitoring
     */
    fun stopTokenRefreshMonitoring() {
        refreshJob?.cancel()
        refreshJob = null
    }
    
    /**
     * Manually refresh the current user's token
     * @return true if refresh was successful, false otherwise
     */
    suspend fun refreshToken(): Boolean {
        return withContext(Dispatchers.IO) {
            try {
                _tokenRefreshState.value = TokenRefreshState.Refreshing
                
                val currentUser = firebaseAuth.currentUser
                if (currentUser == null) {
                    _tokenRefreshState.value = TokenRefreshState.Error("No authenticated user")
                    return@withContext false
                }
                
                // Force refresh the Firebase Auth token
                val tokenResult = currentUser.getIdToken(true).await()
                val token = tokenResult.token
                
                if (token != null) {
                    // Calculate expiry time (Firebase tokens typically expire in 1 hour)
                    val expiryTime = System.currentTimeMillis() + (60 * 60 * 1000) // 1 hour
                    
                    // Store the new token securely
                    secureStorageService.storeAccessToken(token, expiryTime)
                    
                    // Log analytics event
                    firebaseManager.logAnalyticsEvent(
                        context,
                        "token_refreshed",
                        mapOf(
                            "user_id" to currentUser.uid,
                            "refresh_timestamp" to System.currentTimeMillis()
                        )
                    )
                    
                    _tokenRefreshState.value = TokenRefreshState.Success
                    true
                } else {
                    _tokenRefreshState.value = TokenRefreshState.Error("Failed to get new token")
                    false
                }
            } catch (e: Exception) {
                firebaseManager.logError(e, "Token refresh failed")
                _tokenRefreshState.value = TokenRefreshState.Error(e.message ?: "Unknown error")
                false
            }
        }
    }
    
    /**
     * Get current valid access token
     * @return Valid access token or null if not available
     */
    suspend fun getCurrentAccessToken(): String? {
        return withContext(Dispatchers.IO) {
            try {
                // First check if we have a valid stored token
                val storedToken = secureStorageService.getAccessToken()
                if (storedToken != null && !secureStorageService.isAccessTokenExpired()) {
                    return@withContext storedToken
                }
                
                // If no valid stored token, try to refresh
                val refreshSuccess = refreshToken()
                if (refreshSuccess) {
                    secureStorageService.getAccessToken()
                } else {
                    null
                }
            } catch (e: Exception) {
                firebaseManager.logError(e, "Get current access token failed")
                null
            }
        }
    }
    
    /**
     * Check if current token needs refresh and refresh if necessary
     */
    private suspend fun checkAndRefreshToken() {
        try {
            val currentUser = firebaseAuth.currentUser ?: return
            
            // Check if token is close to expiry
            val tokenExpiryTime = secureStorageService.getTokenExpiryTime()
            val currentTime = System.currentTimeMillis()
            val thresholdTime = TOKEN_REFRESH_THRESHOLD_MINUTES * 60 * 1000L
            
            if (tokenExpiryTime - currentTime <= thresholdTime) {
                // Token is close to expiry or already expired, refresh it
                refreshTokenWithRetry()
            }
        } catch (e: Exception) {
            firebaseManager.logError(e, "Check and refresh token failed")
        }
    }
    
    /**
     * Refresh token with retry logic
     */
    private suspend fun refreshTokenWithRetry() {
        var attempts = 0
        var success = false
        
        while (attempts < MAX_RETRY_ATTEMPTS && !success) {
            attempts++
            
            try {
                success = refreshToken()
                if (!success && attempts < MAX_RETRY_ATTEMPTS) {
                    delay(RETRY_DELAY_MS * attempts) // Exponential backoff
                }
            } catch (e: Exception) {
                firebaseManager.logError(e, "Token refresh attempt $attempts failed")
                if (attempts < MAX_RETRY_ATTEMPTS) {
                    delay(RETRY_DELAY_MS * attempts)
                }
            }
        }
        
        if (!success) {
            // All retry attempts failed, user needs to re-authenticate
            _tokenRefreshState.value = TokenRefreshState.AuthenticationRequired
            
            // Clear stored credentials as they're no longer valid
            secureStorageService.clearAllCredentials()
            
            // Log analytics event for failed refresh
            firebaseManager.logAnalyticsEvent(
                context,
                "token_refresh_failed",
                mapOf(
                    "retry_attempts" to attempts,
                    "timestamp" to System.currentTimeMillis()
                )
            )
        }
    }
    
    /**
     * Handle user authentication state changes
     * @param isAuthenticated true if user is authenticated
     */
    fun onAuthenticationStateChanged(isAuthenticated: Boolean) {
        if (isAuthenticated) {
            startTokenRefreshMonitoring()
        } else {
            stopTokenRefreshMonitoring()
            _tokenRefreshState.value = TokenRefreshState.Idle
        }
    }
    
    /**
     * Get time until token expires
     * @return Time in milliseconds until token expires, or 0 if expired
     */
    fun getTimeUntilTokenExpiry(): Long {
        val expiryTime = secureStorageService.getTokenExpiryTime()
        val currentTime = System.currentTimeMillis()
        return maxOf(0, expiryTime - currentTime)
    }
    
    /**
     * Check if token refresh is needed
     * @return true if token needs refresh
     */
    fun isTokenRefreshNeeded(): Boolean {
        val timeUntilExpiry = getTimeUntilTokenExpiry()
        val thresholdTime = TOKEN_REFRESH_THRESHOLD_MINUTES * 60 * 1000L
        return timeUntilExpiry <= thresholdTime
    }
    
    /**
     * Force token refresh for specific scenarios (e.g., before critical operations)
     * @return true if refresh was successful
     */
    suspend fun forceTokenRefresh(): Boolean {
        return refreshToken()
    }
    
    /**
     * Clean up resources when service is destroyed
     */
    fun cleanup() {
        stopTokenRefreshMonitoring()
        refreshScope.cancel()
    }
}

/**
 * Sealed class representing token refresh states
 */
sealed class TokenRefreshState {
    object Idle : TokenRefreshState()
    object Refreshing : TokenRefreshState()
    object Success : TokenRefreshState()
    data class Error(val message: String) : TokenRefreshState()
    object AuthenticationRequired : TokenRefreshState()
}