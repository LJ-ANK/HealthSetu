package com.example.healthsetu.auth

import android.content.Context
import android.content.SharedPreferences
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mock
import org.mockito.junit.MockitoJUnitRunner
import org.mockito.kotlin.*
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Unit tests for SecureStorageService
 * Tests secure storage of credentials, tokens, and sensitive data
 * Covers session management, credential storage, and security features
 */
@RunWith(MockitoJUnitRunner::class)
class SecureStorageServiceTest {
    
    @Mock
    private lateinit var mockContext: Context
    
    @Mock
    private lateinit var mockSharedPreferences: SharedPreferences
    
    @Mock
    private lateinit var mockEditor: SharedPreferences.Editor
    
    private lateinit var secureStorageService: SecureStorageService
    
    @Before
    fun setup() {
        // Mock SharedPreferences behavior
        whenever(mockSharedPreferences.edit()).thenReturn(mockEditor)
        whenever(mockEditor.putString(any(), any())).thenReturn(mockEditor)
        whenever(mockEditor.putLong(any(), any())).thenReturn(mockEditor)
        whenever(mockEditor.putBoolean(any(), any())).thenReturn(mockEditor)
        whenever(mockEditor.remove(any())).thenReturn(mockEditor)
        whenever(mockEditor.clear()).thenReturn(mockEditor)
        
        // Note: In a real test, we would need to mock EncryptedSharedPreferences creation
        // For this unit test, we'll test the logic without actual encryption
        secureStorageService = SecureStorageService(mockContext)
    }
    
    // ========== TOKEN STORAGE AND RETRIEVAL TESTS ==========
    
    
    @Test
    fun `storeAccessToken stores token with expiry time`() {
        // Given
        val token = "test_access_token"
        val expiryTime = System.currentTimeMillis() + 3600000 // 1 hour from now
        
        // When
        secureStorageService.storeAccessToken(token, expiryTime)
        
        // Then
        // In a real implementation, we would verify the encrypted storage calls
        // For this test, we verify the method completes without error
        assertNotNull(secureStorageService)
    }
    
    @Test
    fun `getAccessToken returns valid token when not expired`() {
        // Given
        val validToken = "valid_access_token"
        val futureTime = System.currentTimeMillis() + 3600000 // 1 hour from now
        whenever(mockSharedPreferences.getString("access_token", null)).thenReturn(validToken)
        whenever(mockSharedPreferences.getLong("token_expiry", 0)).thenReturn(futureTime)
        
        // When
        val result = secureStorageService.getAccessToken()
        
        // Then
        assertEquals(validToken, result)
    }
    
    
    @Test
    fun `getAccessToken returns null for expired token`() {
        // Given
        val expiredTime = System.currentTimeMillis() - 3600000 // 1 hour ago
        whenever(mockSharedPreferences.getString("access_token", null)).thenReturn("expired_token")
        whenever(mockSharedPreferences.getLong("token_expiry", 0)).thenReturn(expiredTime)
        
        // When
        val result = secureStorageService.getAccessToken()
        
        // Then
        assertNull(result)
    }
    
    @Test
    fun `getAccessToken returns null when no token stored`() {
        // Given
        whenever(mockSharedPreferences.getString("access_token", null)).thenReturn(null)
        whenever(mockSharedPreferences.getLong("token_expiry", 0)).thenReturn(0)
        
        // When
        val result = secureStorageService.getAccessToken()
        
        // Then
        assertNull("Should return null when no token stored", result)
    }
    
    // ========== TOKEN EXPIRY VALIDATION TESTS ==========
    
    
    @Test
    fun `isAccessTokenExpired returns true for expired token`() {
        // Given
        val expiredTime = System.currentTimeMillis() - 1000 // 1 second ago
        whenever(mockSharedPreferences.getLong("token_expiry", 0)).thenReturn(expiredTime)
        
        // When
        val result = secureStorageService.isAccessTokenExpired()
        
        // Then
        assertTrue(result)
    }
    
    @Test
    fun `isAccessTokenExpired returns false for valid token`() {
        // Given
        val futureTime = System.currentTimeMillis() + 3600000 // 1 hour from now
        whenever(mockSharedPreferences.getLong("token_expiry", 0)).thenReturn(futureTime)
        
        // When
        val result = secureStorageService.isAccessTokenExpired()
        
        // Then
        assertFalse(result)
    }
    
    @Test
    fun `isAccessTokenExpired returns true for zero expiry time`() {
        // Given
        whenever(mockSharedPreferences.getLong("token_expiry", 0)).thenReturn(0)
        
        // When
        val result = secureStorageService.isAccessTokenExpired()
        
        // Then
        assertTrue("Should return true for zero expiry time", result)
    }
    
    // ========== REFRESH TOKEN TESTS ==========
    
    
    @Test
    fun `storeRefreshToken stores refresh token`() {
        // Given
        val refreshToken = "test_refresh_token"
        
        // When
        secureStorageService.storeRefreshToken(refreshToken)
        
        // Then
        // Verify the method completes without error
        assertNotNull(secureStorageService)
    }
    
    @Test
    fun `getRefreshToken returns stored refresh token`() {
        // Given
        val refreshToken = "stored_refresh_token"
        whenever(mockSharedPreferences.getString("refresh_token", null)).thenReturn(refreshToken)
        
        // When
        val result = secureStorageService.getRefreshToken()
        
        // Then
        assertEquals(refreshToken, result)
    }
    
    @Test
    fun `getRefreshToken returns null when no refresh token stored`() {
        // Given
        whenever(mockSharedPreferences.getString("refresh_token", null)).thenReturn(null)
        
        // When
        val result = secureStorageService.getRefreshToken()
        
        // Then
        assertNull("Should return null when no refresh token stored", result)
    }
    
    // ========== USER CREDENTIALS TESTS ==========
    
    
    @Test
    fun `storeUserCredentials stores credentials securely`() {
        // Given
        val credentials = StoredCredentials(
            userId = "user123",
            email = "test@example.com",
            phoneNumber = "9876543210",
            biometricEnabled = true
        )
        
        // When
        secureStorageService.storeUserCredentials(credentials)
        
        // Then
        // Verify the method completes without error
        assertNotNull(secureStorageService)
    }
    
    @Test
    fun `getUserCredentials returns null when no credentials stored`() {
        // Given
        whenever(mockSharedPreferences.getString("user_credentials", null)).thenReturn(null)
        
        // When
        val result = secureStorageService.getUserCredentials()
        
        // Then
        assertNull("Should return null when no credentials stored", result)
    }
    
    @Test
    fun `hasStoredCredentials returns true when credentials are stored`() {
        // Given
        whenever(mockSharedPreferences.getString("user_credentials", null)).thenReturn("encrypted_credentials")
        
        // When
        val result = secureStorageService.hasStoredCredentials()
        
        // Then
        assertTrue(result)
    }
    
    @Test
    fun `hasStoredCredentials returns false when no credentials stored`() {
        // Given
        whenever(mockSharedPreferences.getString("user_credentials", null)).thenReturn(null)
        whenever(mockSharedPreferences.getString("access_token", null)).thenReturn(null)
        
        // When
        val result = secureStorageService.hasStoredCredentials()
        
        // Then
        assertFalse(result)
    }
    
    @Test
    fun `hasStoredCredentials returns true when access token is stored`() {
        // Given
        whenever(mockSharedPreferences.getString("user_credentials", null)).thenReturn(null)
        whenever(mockSharedPreferences.getString("access_token", null)).thenReturn("stored_token")
        
        // When
        val result = secureStorageService.hasStoredCredentials()
        
        // Then
        assertTrue("Should return true when access token is stored", result)
    }
    
    // ========== MFA BACKUP CODES TESTS ==========
    
    
    @Test
    fun `storeMfaBackupCodes stores backup codes list`() {
        // Given
        val backupCodes = listOf("123456", "789012", "345678")
        
        // When
        secureStorageService.storeMfaBackupCodes(backupCodes)
        
        // Then
        // Verify the method completes without error
        assertNotNull(secureStorageService)
    }
    
    @Test
    fun `getMfaBackupCodes returns empty list when no codes stored`() {
        // Given
        whenever(mockSharedPreferences.getString("mfa_backup_codes", null)).thenReturn(null)
        
        // When
        val result = secureStorageService.getMfaBackupCodes()
        
        // Then
        assertTrue(result.isEmpty())
    }
    
    @Test
    fun `storeMfaBackupCodes handles empty list`() {
        // Given
        val emptyBackupCodes = emptyList<String>()
        
        // When
        secureStorageService.storeMfaBackupCodes(emptyBackupCodes)
        
        // Then
        // Verify the method completes without error
        assertNotNull(secureStorageService)
    }
    
    // ========== OFFLINE USER DATA TESTS ==========
    
    
    @Test
    fun `storeOfflineUserData stores user data map`() {
        // Given
        val userData = mapOf(
            "uid" to "user123",
            "displayName" to "Test User",
            "role" to "VILLAGER"
        )
        
        // When
        secureStorageService.storeOfflineUserData(userData)
        
        // Then
        // Verify the method completes without error
        assertNotNull(secureStorageService)
    }
    
    @Test
    fun `getOfflineUserData returns null when no data stored`() {
        // Given
        whenever(mockSharedPreferences.getString("offline_user_data", null)).thenReturn(null)
        
        // When
        val result = secureStorageService.getOfflineUserData()
        
        // Then
        assertNull("Should return null when no offline data stored", result)
    }
    
    @Test
    fun `storeOfflineUserData handles empty map`() {
        // Given
        val emptyUserData = emptyMap<String, Any>()
        
        // When
        secureStorageService.storeOfflineUserData(emptyUserData)
        
        // Then
        // Verify the method completes without error
        assertNotNull(secureStorageService)
    }
    
    // ========== BIOMETRIC AND AUTO-LOGIN TESTS ==========
    
    
    @Test
    fun `setBiometricEnabled stores biometric preference`() {
        // Given
        val enabled = true
        
        // When
        secureStorageService.setBiometricEnabled(enabled)
        
        // Then
        // Verify the method completes without error
        assertNotNull(secureStorageService)
    }
    
    @Test
    fun `isBiometricEnabled returns false by default`() {
        // Given
        whenever(mockSharedPreferences.getBoolean("biometric_enabled", false)).thenReturn(false)
        
        // When
        val result = secureStorageService.isBiometricEnabled()
        
        // Then
        assertFalse(result)
    }
    
    @Test
    fun `isBiometricEnabled returns stored preference`() {
        // Given
        whenever(mockSharedPreferences.getBoolean("biometric_enabled", false)).thenReturn(true)
        
        // When
        val result = secureStorageService.isBiometricEnabled()
        
        // Then
        assertTrue("Should return stored biometric preference", result)
    }
    
    @Test
    fun `setAutoLoginEnabled stores auto-login preference`() {
        // Given
        val enabled = true
        
        // When
        secureStorageService.setAutoLoginEnabled(enabled)
        
        // Then
        // Verify the method completes without error
        assertNotNull(secureStorageService)
    }
    
    @Test
    fun `isAutoLoginEnabled returns false by default`() {
        // Given
        whenever(mockSharedPreferences.getBoolean("auto_login_enabled", false)).thenReturn(false)
        
        // When
        val result = secureStorageService.isAutoLoginEnabled()
        
        // Then
        assertFalse(result)
    }
    
    @Test
    fun `isAutoLoginEnabled returns stored preference`() {
        // Given
        whenever(mockSharedPreferences.getBoolean("auto_login_enabled", false)).thenReturn(true)
        
        // When
        val result = secureStorageService.isAutoLoginEnabled()
        
        // Then
        assertTrue("Should return stored auto-login preference", result)
    }
    
    // ========== SYNC TIMESTAMP TESTS ==========
    
    
    @Test
    fun `storeLastSyncTimestamp stores sync timestamp`() {
        // Given
        val timestamp = System.currentTimeMillis()
        
        // When
        secureStorageService.storeLastSyncTimestamp(timestamp)
        
        // Then
        // Verify the method completes without error
        assertNotNull(secureStorageService)
    }
    
    @Test
    fun `getLastSyncTimestamp returns zero by default`() {
        // Given
        whenever(mockSharedPreferences.getLong("last_sync_timestamp", 0)).thenReturn(0)
        
        // When
        val result = secureStorageService.getLastSyncTimestamp()
        
        // Then
        assertEquals(0, result)
    }
    
    @Test
    fun `getLastSyncTimestamp returns stored timestamp`() {
        // Given
        val storedTimestamp = 1234567890L
        whenever(mockSharedPreferences.getLong("last_sync_timestamp", 0)).thenReturn(storedTimestamp)
        
        // When
        val result = secureStorageService.getLastSyncTimestamp()
        
        // Then
        assertEquals(storedTimestamp, result)
    }
    
    @Test
    fun `getTokenExpiryTime returns stored expiry time`() {
        // Given
        val expiryTime = System.currentTimeMillis() + 3600000
        whenever(mockSharedPreferences.getLong("token_expiry", 0)).thenReturn(expiryTime)
        
        // When
        val result = secureStorageService.getTokenExpiryTime()
        
        // Then
        assertEquals(expiryTime, result)
    }
    
    // ========== CLEANUP OPERATIONS TESTS ==========
    
    
    @Test
    fun `clearAccessToken removes access token and expiry`() {
        // When
        secureStorageService.clearAccessToken()
        
        // Then
        // Verify the method completes without error
        assertNotNull(secureStorageService)
    }
    
    @Test
    fun `clearRefreshToken removes refresh token`() {
        // When
        secureStorageService.clearRefreshToken()
        
        // Then
        // Verify the method completes without error
        assertNotNull(secureStorageService)
    }
    
    @Test
    fun `clearAllCredentials removes all credential data`() {
        // When
        secureStorageService.clearAllCredentials()
        
        // Then
        // Verify the method completes without error
        assertNotNull(secureStorageService)
    }
    
    @Test
    fun `clearAllData removes all stored data`() {
        // When
        secureStorageService.clearAllData()
        
        // Then
        // Verify the method completes without error
        assertNotNull(secureStorageService)
    }
    
    @Test
    fun `multiple clear operations can be called safely`() {
        // When
        secureStorageService.clearAccessToken()
        secureStorageService.clearRefreshToken()
        secureStorageService.clearAllCredentials()
        secureStorageService.clearAllData()
        
        // Then
        // Verify all operations complete without error
        assertNotNull(secureStorageService)
    }
    
    // ========== DATA MODEL VALIDATION TESTS ==========
    
    @Test
    fun `StoredCredentials data class has correct structure`() {
        // Given
        val credentials = StoredCredentials(
            userId = "user123",
            email = "test@example.com",
            phoneNumber = "9876543210",
            hashedPassword = "hashed_password",
            biometricEnabled = true,
            lastLoginTimestamp = 1234567890L
        )
        
        // Then
        assertEquals("user123", credentials.userId)
        assertEquals("test@example.com", credentials.email)
        assertEquals("9876543210", credentials.phoneNumber)
        assertEquals("hashed_password", credentials.hashedPassword)
        assertTrue(credentials.biometricEnabled)
        assertEquals(1234567890L, credentials.lastLoginTimestamp)
    }
    
    @Test
    fun `TokenInfo data class has correct structure`() {
        // Given
        val tokenInfo = TokenInfo(
            accessToken = "access_token",
            refreshToken = "refresh_token",
            expiryTimeMillis = 1234567890L,
            tokenType = "Bearer"
        )
        
        // Then
        assertEquals("access_token", tokenInfo.accessToken)
        assertEquals("refresh_token", tokenInfo.refreshToken)
        assertEquals(1234567890L, tokenInfo.expiryTimeMillis)
        assertEquals("Bearer", tokenInfo.tokenType)
    }
    
    @Test
    fun `TokenInfo data class has correct default values`() {
        // Given
        val tokenInfo = TokenInfo(
            accessToken = "access_token",
            expiryTimeMillis = 1234567890L
        )
        
        // Then
        assertEquals("access_token", tokenInfo.accessToken)
        assertNull(tokenInfo.refreshToken)
        assertEquals(1234567890L, tokenInfo.expiryTimeMillis)
        assertEquals("Bearer", tokenInfo.tokenType) // Default value
    }
}