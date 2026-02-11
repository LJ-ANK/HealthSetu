package com.example.healthsetu.auth

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Service for secure storage of user credentials, tokens, and sensitive data
 * Uses Android's EncryptedSharedPreferences for secure local storage
 */
@Singleton
class SecureStorageService @Inject constructor(
    private val context: Context
) {
    
    private val gson = Gson()
    
    companion object {
        private const val PREFS_NAME = "healthsetu_secure_prefs"
        private const val KEY_ACCESS_TOKEN = "access_token"
        private const val KEY_REFRESH_TOKEN = "refresh_token"
        private const val KEY_TOKEN_EXPIRY = "token_expiry"
        private const val KEY_USER_CREDENTIALS = "user_credentials"
        private const val KEY_BIOMETRIC_ENABLED = "biometric_enabled"
        private const val KEY_AUTO_LOGIN_ENABLED = "auto_login_enabled"
        private const val KEY_MFA_BACKUP_CODES = "mfa_backup_codes"
        private const val KEY_LAST_SYNC_TIMESTAMP = "last_sync_timestamp"
        private const val KEY_OFFLINE_USER_DATA = "offline_user_data"
    }
    
    private val masterKey = MasterKey.Builder(context)
        .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
        .build()
    
    private val encryptedPrefs: SharedPreferences by lazy {
        EncryptedSharedPreferences.create(
            context,
            PREFS_NAME,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }
    
    /**
     * Store access token securely
     * @param token Access token to store
     * @param expiryTimeMillis Token expiry time in milliseconds
     */
    fun storeAccessToken(token: String, expiryTimeMillis: Long) {
        encryptedPrefs.edit()
            .putString(KEY_ACCESS_TOKEN, token)
            .putLong(KEY_TOKEN_EXPIRY, expiryTimeMillis)
            .apply()
    }
    
    /**
     * Get stored access token
     * @return Access token or null if not found or expired
     */
    fun getAccessToken(): String? {
        val token = encryptedPrefs.getString(KEY_ACCESS_TOKEN, null)
        val expiry = encryptedPrefs.getLong(KEY_TOKEN_EXPIRY, 0)
        
        return if (token != null && System.currentTimeMillis() < expiry) {
            token
        } else {
            // Token expired, clear it
            clearAccessToken()
            null
        }
    }
    
    /**
     * Store refresh token securely
     * @param refreshToken Refresh token to store
     */
    fun storeRefreshToken(refreshToken: String) {
        encryptedPrefs.edit()
            .putString(KEY_REFRESH_TOKEN, refreshToken)
            .apply()
    }
    
    /**
     * Get stored refresh token
     * @return Refresh token or null if not found
     */
    fun getRefreshToken(): String? {
        return encryptedPrefs.getString(KEY_REFRESH_TOKEN, null)
    }
    
    /**
     * Store user credentials for auto-login (if enabled)
     * @param credentials User credentials to store
     */
    fun storeUserCredentials(credentials: StoredCredentials) {
        val credentialsJson = gson.toJson(credentials)
        encryptedPrefs.edit()
            .putString(KEY_USER_CREDENTIALS, credentialsJson)
            .apply()
    }
    
    /**
     * Get stored user credentials
     * @return Stored credentials or null if not found
     */
    fun getUserCredentials(): StoredCredentials? {
        val credentialsJson = encryptedPrefs.getString(KEY_USER_CREDENTIALS, null)
        return if (credentialsJson != null) {
            try {
                gson.fromJson(credentialsJson, StoredCredentials::class.java)
            } catch (e: Exception) {
                null
            }
        } else {
            null
        }
    }
    
    /**
     * Store MFA backup codes securely
     * @param backupCodes List of backup codes
     */
    fun storeMfaBackupCodes(backupCodes: List<String>) {
        val codesJson = gson.toJson(backupCodes)
        encryptedPrefs.edit()
            .putString(KEY_MFA_BACKUP_CODES, codesJson)
            .apply()
    }
    
    /**
     * Get stored MFA backup codes
     * @return List of backup codes or empty list if not found
     */
    fun getMfaBackupCodes(): List<String> {
        val codesJson = encryptedPrefs.getString(KEY_MFA_BACKUP_CODES, null)
        return if (codesJson != null) {
            try {
                val type = object : TypeToken<List<String>>() {}.type
                gson.fromJson(codesJson, type) ?: emptyList()
            } catch (e: Exception) {
                emptyList()
            }
        } else {
            emptyList()
        }
    }
    
    /**
     * Store offline user data for offline access
     * @param userData User data to store offline
     */
    fun storeOfflineUserData(userData: Map<String, Any>) {
        val userDataJson = gson.toJson(userData)
        encryptedPrefs.edit()
            .putString(KEY_OFFLINE_USER_DATA, userDataJson)
            .apply()
    }
    
    /**
     * Get stored offline user data
     * @return User data map or null if not found
     */
    fun getOfflineUserData(): Map<String, Any>? {
        val userDataJson = encryptedPrefs.getString(KEY_OFFLINE_USER_DATA, null)
        return if (userDataJson != null) {
            try {
                val type = object : TypeToken<Map<String, Any>>() {}.type
                gson.fromJson(userDataJson, type)
            } catch (e: Exception) {
                null
            }
        } else {
            null
        }
    }
    
    /**
     * Check if access token is expired
     * @return true if token is expired or not found
     */
    fun isAccessTokenExpired(): Boolean {
        val expiry = encryptedPrefs.getLong(KEY_TOKEN_EXPIRY, 0)
        return System.currentTimeMillis() >= expiry
    }
    
    /**
     * Get token expiry time
     * @return Token expiry time in milliseconds
     */
    fun getTokenExpiryTime(): Long {
        return encryptedPrefs.getLong(KEY_TOKEN_EXPIRY, 0)
    }
    
    /**
     * Enable or disable biometric authentication
     * @param enabled true to enable biometric auth
     */
    fun setBiometricEnabled(enabled: Boolean) {
        encryptedPrefs.edit()
            .putBoolean(KEY_BIOMETRIC_ENABLED, enabled)
            .apply()
    }
    
    /**
     * Check if biometric authentication is enabled
     * @return true if biometric auth is enabled
     */
    fun isBiometricEnabled(): Boolean {
        return encryptedPrefs.getBoolean(KEY_BIOMETRIC_ENABLED, false)
    }
    
    /**
     * Enable or disable auto-login
     * @param enabled true to enable auto-login
     */
    fun setAutoLoginEnabled(enabled: Boolean) {
        encryptedPrefs.edit()
            .putBoolean(KEY_AUTO_LOGIN_ENABLED, enabled)
            .apply()
    }
    
    /**
     * Check if auto-login is enabled
     * @return true if auto-login is enabled
     */
    fun isAutoLoginEnabled(): Boolean {
        return encryptedPrefs.getBoolean(KEY_AUTO_LOGIN_ENABLED, false)
    }
    
    /**
     * Store last sync timestamp
     * @param timestamp Sync timestamp in milliseconds
     */
    fun storeLastSyncTimestamp(timestamp: Long) {
        encryptedPrefs.edit()
            .putLong(KEY_LAST_SYNC_TIMESTAMP, timestamp)
            .apply()
    }
    
    /**
     * Get last sync timestamp
     * @return Last sync timestamp in milliseconds
     */
    fun getLastSyncTimestamp(): Long {
        return encryptedPrefs.getLong(KEY_LAST_SYNC_TIMESTAMP, 0)
    }
    
    /**
     * Clear access token
     */
    fun clearAccessToken() {
        encryptedPrefs.edit()
            .remove(KEY_ACCESS_TOKEN)
            .remove(KEY_TOKEN_EXPIRY)
            .apply()
    }
    
    /**
     * Clear refresh token
     */
    fun clearRefreshToken() {
        encryptedPrefs.edit()
            .remove(KEY_REFRESH_TOKEN)
            .apply()
    }
    
    /**
     * Clear all stored credentials and tokens
     */
    fun clearAllCredentials() {
        encryptedPrefs.edit()
            .remove(KEY_ACCESS_TOKEN)
            .remove(KEY_REFRESH_TOKEN)
            .remove(KEY_TOKEN_EXPIRY)
            .remove(KEY_USER_CREDENTIALS)
            .remove(KEY_MFA_BACKUP_CODES)
            .remove(KEY_OFFLINE_USER_DATA)
            .apply()
    }
    
    /**
     * Clear all stored data (for logout or account deletion)
     */
    fun clearAllData() {
        encryptedPrefs.edit().clear().apply()
    }
    
    /**
     * Check if any credentials are stored
     * @return true if any credentials are stored
     */
    fun hasStoredCredentials(): Boolean {
        return encryptedPrefs.getString(KEY_USER_CREDENTIALS, null) != null ||
                encryptedPrefs.getString(KEY_ACCESS_TOKEN, null) != null
    }
}

/**
 * Data class for storing user credentials securely
 */
data class StoredCredentials(
    val userId: String,
    val email: String? = null,
    val phoneNumber: String? = null,
    val hashedPassword: String? = null, // Only store hashed passwords
    val biometricEnabled: Boolean = false,
    val lastLoginTimestamp: Long = System.currentTimeMillis()
)

/**
 * Data class for token information
 */
data class TokenInfo(
    val accessToken: String,
    val refreshToken: String? = null,
    val expiryTimeMillis: Long,
    val tokenType: String = "Bearer"
)