package com.example.healthsetu.auth

import com.example.healthsetu.auth.models.*
import com.example.healthsetu.auth.models.AuthResult as HealthSetuAuthResult

/**
 * Interface for authentication operations in the HealthSetu system
 * Provides methods for user authentication, registration, and role-based access control
 */
interface AuthenticationService {
    
    /**
     * Sign in with email and password
     * @param email User's email address
     * @param password User's password
     * @return AuthResult containing success/failure information
     */
    suspend fun signInWithEmailPassword(email: String, password: String): HealthSetuAuthResult
    
    /**
     * Sign up a new health worker with credentials
     * @param credentials Health worker registration credentials
     * @return AuthResult containing success/failure information
     */
    suspend fun signUpHealthWorker(credentials: HealthWorkerCredentials): HealthSetuAuthResult
    
    /**
     * Enable multi-factor authentication for a user
     * @param userId User ID to enable MFA for
     * @return MFAResult containing setup information
     */
    suspend fun enableMultiFactorAuth(userId: String): MFAResult
    
    /**
     * Disable multi-factor authentication for a user
     * @param userId User ID to disable MFA for
     * @return MFAResult containing operation result
     */
    suspend fun disableMultiFactorAuth(userId: String): MFAResult
    
    /**
     * Verify MFA code during authentication
     * @param code MFA verification code
     * @param mfaResolver MFA resolver from previous auth attempt
     * @return AuthResult containing verification result
     */
    suspend fun verifyMfaCode(code: String, mfaResolver: Any?): HealthSetuAuthResult
    
    /**
     * Get the currently authenticated user
     * @return User object if authenticated, null otherwise
     */
    suspend fun getCurrentUser(): User?
    
    /**
     * Check if a user has a specific role
     * @param userId User ID to check
     * @param role Role to verify
     * @return true if user has the role, false otherwise
     */
    suspend fun hasRole(userId: String, role: UserRole): Boolean
    
    /**
     * Check if a user has any of the specified roles
     * @param userId User ID to check
     * @param roles List of roles to verify
     * @return true if user has any of the roles, false otherwise
     */
    suspend fun hasAnyRole(userId: String, roles: List<UserRole>): Boolean
    
    /**
     * Update user role (admin operation)
     * @param userId User ID to update
     * @param newRole New role to assign
     * @return true if successful, false otherwise
     */
    suspend fun updateUserRole(userId: String, newRole: UserRole): Boolean
    
    /**
     * Sign out the current user
     */
    suspend fun signOut()
    
    /**
     * Send password reset email
     * @param email Email address to send reset link to
     * @return true if successful, false otherwise
     */
    suspend fun sendPasswordResetEmail(email: String): Boolean
    
    /**
     * Update user password
     * @param currentPassword Current password for verification
     * @param newPassword New password to set
     * @return true if successful, false otherwise
     */
    suspend fun updatePassword(currentPassword: String, newPassword: String): Boolean
    
    /**
     * Verify user's email address
     * @return true if verification email sent successfully, false otherwise
     */
    suspend fun sendEmailVerification(): Boolean
    
    /**
     * Check if current user's email is verified
     * @return true if verified, false otherwise
     */
    suspend fun isEmailVerified(): Boolean
    
    /**
     * Register a new villager account
     * @param phoneNumber Phone number for the villager
     * @param password Password for the account
     * @param fullName Full name of the villager
     * @return AuthResult containing registration result
     */
    suspend fun registerVillager(phoneNumber: String, password: String, fullName: String): HealthSetuAuthResult
    
    /**
     * Validate user permissions for a specific operation
     * @param operation Operation to validate
     * @param targetUserId Target user ID (for operations on other users)
     * @return true if user has permission, false otherwise
     */
    suspend fun validatePermission(operation: String, targetUserId: String? = null): Boolean
}