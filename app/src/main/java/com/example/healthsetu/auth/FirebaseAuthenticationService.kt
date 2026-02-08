package com.example.healthsetu.auth

import android.content.Context
import com.example.healthsetu.auth.models.AuthResult as HealthSetuAuthResult
import com.example.healthsetu.auth.models.*
import com.example.healthsetu.firebase.FirebaseManager
import com.google.firebase.auth.*
import com.google.firebase.firestore.FieldValue
import com.google.firebase.Timestamp
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Firebase implementation of AuthenticationService
 * Handles user authentication, registration, and role-based access control
 */
@Singleton
class FirebaseAuthenticationService @Inject constructor(
    private val context: Context
) : AuthenticationService {
    
    private val firebaseManager = FirebaseManager.getInstance()
    private val auth = firebaseManager.auth
    private val firestore = firebaseManager.firestore
    
    override suspend fun signInWithEmailPassword(email: String, password: String): HealthSetuAuthResult {
        return try {
            val authResult = auth.signInWithEmailAndPassword(email, password).await()
            val firebaseUser = authResult.user
            
            if (firebaseUser == null) {
                HealthSetuAuthResult.Error(
                    Exception("Authentication failed - no user returned"),
                    AuthErrorCode.INVALID_CREDENTIALS
                )
            } else {
                // Check if user account is disabled
                if (!firebaseUser.isEmailVerified && isEmailVerificationRequired(firebaseUser.email)) {
                    HealthSetuAuthResult.Error(
                        Exception("Email verification required"),
                        AuthErrorCode.USER_DISABLED
                    )
                } else {
                    // Get user profile from Firestore
                    val user = getUserProfile(firebaseUser.uid)
                    if (user != null) {
                        // Update last login timestamp
                        updateLastLoginTimestamp(firebaseUser.uid)
                        
                        // Log analytics event
                        firebaseManager.logAnalyticsEvent(
                            context,
                            "user_login",
                            mapOf(
                                "user_role" to user.role.name,
                                "login_method" to "email_password"
                            )
                        )
                        
                        HealthSetuAuthResult.Success(user)
                    } else {
                        HealthSetuAuthResult.Error(
                            Exception("User profile not found"),
                            AuthErrorCode.USER_NOT_FOUND
                        )
                    }
                }
            }
        } catch (e: FirebaseAuthInvalidCredentialsException) {
            HealthSetuAuthResult.Error(e, AuthErrorCode.INVALID_CREDENTIALS)
        } catch (e: FirebaseAuthInvalidUserException) {
            HealthSetuAuthResult.Error(e, AuthErrorCode.USER_NOT_FOUND)
        } catch (e: FirebaseAuthUserCollisionException) {
            HealthSetuAuthResult.Error(e, AuthErrorCode.EMAIL_ALREADY_IN_USE)
        } catch (e: FirebaseAuthMultiFactorException) {
            HealthSetuAuthResult.MfaRequired(
                mfaResolver = e.resolver,
                availableFactors = e.resolver.hints.map { it.factorId }
            )
        } catch (e: Exception) {
            firebaseManager.logError(e, "Sign in failed")
            HealthSetuAuthResult.Error(e, AuthErrorCode.NETWORK_ERROR)
        }
    }
    
    override suspend fun signUpHealthWorker(credentials: HealthWorkerCredentials): HealthSetuAuthResult {
        return try {
            // Validate role is appropriate for health worker registration
            if (!UserRole.getHealthWorkerRoles().contains(credentials.role) && credentials.role != UserRole.DOCTOR) {
                return HealthSetuAuthResult.Error(
                    Exception("Invalid role for health worker registration"),
                    AuthErrorCode.ROLE_NOT_AUTHORIZED
                )
            }
            
            // Create Firebase Auth user
            val authResult = auth.createUserWithEmailAndPassword(credentials.email, credentials.password).await()
            val firebaseUser = authResult.user
            
            if (firebaseUser == null) {
                HealthSetuAuthResult.Error(
                    Exception("User creation failed"),
                    AuthErrorCode.UNKNOWN
                )
            } else {
                // Create user profile in Firestore
                val userProfile = mapOf(
                    "uid" to firebaseUser.uid,
                    "email" to credentials.email,
                    "phoneNumber" to credentials.phoneNumber,
                    "displayName" to credentials.fullName,
                    "role" to credentials.role.name,
                    "isEmailVerified" to false,
                    "isPhoneVerified" to false,
                    "isMfaEnabled" to false,
                    "profileComplete" to false,
                    "accountStatus" to AccountStatus.PENDING_APPROVAL.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "lastLoginAt" to FieldValue.serverTimestamp(),
                    "profileData" to mapOf(
                        "employeeId" to credentials.employeeId,
                        "facilityId" to credentials.facilityId,
                        "certificationNumber" to credentials.certificationNumber,
                        "workArea" to credentials.workArea
                    )
                )
                
                firestore.collection(FirebaseManager.Collections.USERS)
                    .document(firebaseUser.uid)
                    .set(userProfile)
                    .await()
                
                // Send email verification
                firebaseUser.sendEmailVerification().await()
                
                // Log analytics event
                firebaseManager.logAnalyticsEvent(
                    context,
                    "health_worker_registration",
                    mapOf(
                        "user_role" to credentials.role.name,
                        "registration_method" to "email_password"
                    )
                )
                
                val user = User(
                    uid = firebaseUser.uid,
                    email = credentials.email,
                    phoneNumber = credentials.phoneNumber,
                    displayName = credentials.fullName,
                    role = credentials.role,
                    isEmailVerified = false,
                    isPhoneVerified = false,
                    isMfaEnabled = false,
                    profileComplete = false,
                    accountStatus = AccountStatus.PENDING_APPROVAL,
                    createdAt = Timestamp.now(),
                    lastLoginAt = Timestamp.now()
                )
                
                HealthSetuAuthResult.Success(user, isNewUser = true)
            }
        } catch (e: FirebaseAuthWeakPasswordException) {
            HealthSetuAuthResult.Error(e, AuthErrorCode.WEAK_PASSWORD)
        } catch (e: FirebaseAuthInvalidCredentialsException) {
            HealthSetuAuthResult.Error(e, AuthErrorCode.INVALID_CREDENTIALS)
        } catch (e: FirebaseAuthUserCollisionException) {
            HealthSetuAuthResult.Error(e, AuthErrorCode.EMAIL_ALREADY_IN_USE)
        } catch (e: Exception) {
            firebaseManager.logError(e, "Health worker registration failed")
            HealthSetuAuthResult.Error(e, AuthErrorCode.NETWORK_ERROR)
        }
    }
    
    override suspend fun enableMultiFactorAuth(userId: String): MFAResult {
        return try {
            val currentUser = auth.currentUser
            if (currentUser == null || currentUser.uid != userId) {
                return MFAResult(false, "User not authenticated or unauthorized")
            }
            
            // For now, we'll implement TOTP-based MFA
            // In a real implementation, you would use Firebase Auth's MFA APIs
            // This is a simplified version for demonstration
            
            // Update user profile to indicate MFA is enabled
            firestore.collection(FirebaseManager.Collections.USERS)
                .document(userId)
                .update("isMfaEnabled", true)
                .await()
            
            // Log analytics event
            firebaseManager.logAnalyticsEvent(
                context,
                "mfa_enabled",
                mapOf("user_id" to userId)
            )
            
            MFAResult(
                success = true,
                qrCodeUrl = "https://example.com/qr-code", // Placeholder
                backupCodes = listOf("123456", "789012", "345678") // Placeholder
            )
        } catch (e: Exception) {
            firebaseManager.logError(e, "MFA enable failed")
            MFAResult(false, "Failed to enable MFA: ${e.message}")
        }
    }
    
    override suspend fun disableMultiFactorAuth(userId: String): MFAResult {
        return try {
            val currentUser = auth.currentUser
            if (currentUser == null || currentUser.uid != userId) {
                return MFAResult(false, "User not authenticated or unauthorized")
            }
            
            // Update user profile to indicate MFA is disabled
            firestore.collection(FirebaseManager.Collections.USERS)
                .document(userId)
                .update("isMfaEnabled", false)
                .await()
            
            // Log analytics event
            firebaseManager.logAnalyticsEvent(
                context,
                "mfa_disabled",
                mapOf("user_id" to userId)
            )
            
            MFAResult(success = true)
        } catch (e: Exception) {
            firebaseManager.logError(e, "MFA disable failed")
            MFAResult(false, "Failed to disable MFA: ${e.message}")
        }
    }
    
    override suspend fun verifyMfaCode(code: String, mfaResolver: Any?): HealthSetuAuthResult {
        return try {
            // In a real implementation, you would use Firebase Auth's MFA verification
            // This is a simplified version for demonstration
            if (mfaResolver is MultiFactorResolver) {
                // Placeholder implementation
                // val credential = PhoneAuthProvider.getCredential(verificationId, code)
                // val multiFactorAssertion = PhoneMultiFactorGenerator.getAssertion(credential)
                // val authResult = mfaResolver.resolveSignIn(multiFactorAssertion).await()
                
                // For now, just return success
                val user = getCurrentUser()
                if (user != null) {
                    HealthSetuAuthResult.Success(user)
                } else {
                    HealthSetuAuthResult.Error(Exception("MFA verification failed"), AuthErrorCode.MFA_INVALID_CODE)
                }
            } else {
                HealthSetuAuthResult.Error(Exception("Invalid MFA resolver"), AuthErrorCode.MFA_INVALID_CODE)
            }
        } catch (e: Exception) {
            firebaseManager.logError(e, "MFA verification failed")
            HealthSetuAuthResult.Error(e, AuthErrorCode.MFA_INVALID_CODE)
        }
    }
    
    override suspend fun getCurrentUser(): User? {
        return try {
            val firebaseUser = auth.currentUser
            if (firebaseUser != null) {
                getUserProfile(firebaseUser.uid)
            } else {
                null
            }
        } catch (e: Exception) {
            firebaseManager.logError(e, "Get current user failed")
            null
        }
    }
    
    override suspend fun hasRole(userId: String, role: UserRole): Boolean {
        return try {
            val user = getUserProfile(userId)
            user?.role == role
        } catch (e: Exception) {
            firebaseManager.logError(e, "Role check failed")
            false
        }
    }
    
    override suspend fun hasAnyRole(userId: String, roles: List<UserRole>): Boolean {
        return try {
            val user = getUserProfile(userId)
            user?.role in roles
        } catch (e: Exception) {
            firebaseManager.logError(e, "Role check failed")
            false
        }
    }
    
    override suspend fun updateUserRole(userId: String, newRole: UserRole): Boolean {
        return try {
            // Only allow role updates by government officials or system admins
            val currentUser = getCurrentUser()
            if (currentUser?.role != UserRole.GOVERNMENT_OFFICIAL) {
                return false
            }
            
            firestore.collection(FirebaseManager.Collections.USERS)
                .document(userId)
                .update("role", newRole.name)
                .await()
            
            // Log analytics event
            firebaseManager.logAnalyticsEvent(
                context,
                "user_role_updated",
                mapOf(
                    "target_user_id" to userId,
                    "new_role" to newRole.name,
                    "updated_by" to currentUser.uid
                )
            )
            
            true
        } catch (e: Exception) {
            firebaseManager.logError(e, "Role update failed")
            false
        }
    }
    
    override suspend fun signOut() {
        try {
            val currentUser = getCurrentUser()
            
            // Log analytics event before signing out
            if (currentUser != null) {
                firebaseManager.logAnalyticsEvent(
                    context,
                    "user_logout",
                    mapOf("user_role" to currentUser.role.name)
                )
            }
            
            auth.signOut()
        } catch (e: Exception) {
            firebaseManager.logError(e, "Sign out failed")
        }
    }
    
    override suspend fun sendPasswordResetEmail(email: String): Boolean {
        return try {
            auth.sendPasswordResetEmail(email).await()
            true
        } catch (e: Exception) {
            firebaseManager.logError(e, "Password reset email failed")
            false
        }
    }
    
    override suspend fun updatePassword(currentPassword: String, newPassword: String): Boolean {
        return try {
            val user = auth.currentUser
            val userEmail = user?.email
            if (user != null && userEmail != null) {
                // Re-authenticate user before password change
                val credential = EmailAuthProvider.getCredential(userEmail, currentPassword)
                user.reauthenticate(credential).await()
                
                // Update password
                user.updatePassword(newPassword).await()
                true
            } else {
                false
            }
        } catch (e: Exception) {
            firebaseManager.logError(e, "Password update failed")
            false
        }
    }
    
    override suspend fun sendEmailVerification(): Boolean {
        return try {
            val user = auth.currentUser
            user?.sendEmailVerification()?.await()
            true
        } catch (e: Exception) {
            firebaseManager.logError(e, "Email verification failed")
            false
        }
    }
    
    override suspend fun isEmailVerified(): Boolean {
        return auth.currentUser?.isEmailVerified ?: false
    }
    
    override suspend fun registerVillager(phoneNumber: String, password: String, fullName: String): HealthSetuAuthResult {
        return try {
            // Create email from phone number for Firebase Auth
            val email = "$phoneNumber@healthsetu.app"
            
            val authResult = auth.createUserWithEmailAndPassword(email, password).await()
            val firebaseUser = authResult.user
            
            if (firebaseUser == null) {
                HealthSetuAuthResult.Error(
                    Exception("User creation failed"),
                    AuthErrorCode.UNKNOWN
                )
            } else {
                // Create user profile in Firestore
                val userProfile = mapOf(
                    "uid" to firebaseUser.uid,
                    "email" to email,
                    "phoneNumber" to phoneNumber,
                    "displayName" to fullName,
                    "role" to UserRole.VILLAGER.name,
                    "isEmailVerified" to true, // Auto-verify for villagers
                    "isPhoneVerified" to false,
                    "isMfaEnabled" to false,
                    "profileComplete" to false,
                    "accountStatus" to AccountStatus.ACTIVE.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "lastLoginAt" to FieldValue.serverTimestamp(),
                    "profileData" to emptyMap<String, Any>()
                )
                
                firestore.collection(FirebaseManager.Collections.USERS)
                    .document(firebaseUser.uid)
                    .set(userProfile)
                    .await()
                
                // Log analytics event
                firebaseManager.logAnalyticsEvent(
                    context,
                    "villager_registration",
                    mapOf(
                        "registration_method" to "phone_password"
                    )
                )
                
                val user = User(
                    uid = firebaseUser.uid,
                    email = email,
                    phoneNumber = phoneNumber,
                    displayName = fullName,
                    role = UserRole.VILLAGER,
                    isEmailVerified = true,
                    isPhoneVerified = false,
                    isMfaEnabled = false,
                    profileComplete = false,
                    accountStatus = AccountStatus.ACTIVE,
                    createdAt = Timestamp.now(),
                    lastLoginAt = Timestamp.now()
                )
                
                HealthSetuAuthResult.Success(user, isNewUser = true)
            }
        } catch (e: FirebaseAuthWeakPasswordException) {
            HealthSetuAuthResult.Error(e, AuthErrorCode.WEAK_PASSWORD)
        } catch (e: FirebaseAuthUserCollisionException) {
            HealthSetuAuthResult.Error(e, AuthErrorCode.EMAIL_ALREADY_IN_USE)
        } catch (e: Exception) {
            firebaseManager.logError(e, "Villager registration failed")
            HealthSetuAuthResult.Error(e, AuthErrorCode.NETWORK_ERROR)
        }
    }
    
    override suspend fun validatePermission(operation: String, targetUserId: String?): Boolean {
        return try {
            val currentUser = getCurrentUser() ?: return false
            
            when (operation) {
                "view_patient_data" -> {
                    // Health workers, doctors can view patient data
                    UserRole.getMedicalProfessionalRoles().contains(currentUser.role)
                }
                "modify_patient_data" -> {
                    // Only health workers and doctors can modify patient data
                    UserRole.getMedicalProfessionalRoles().contains(currentUser.role)
                }
                "view_analytics" -> {
                    // Doctors and government officials can view analytics
                    currentUser.role in listOf(UserRole.DOCTOR, UserRole.GOVERNMENT_OFFICIAL)
                }
                "manage_users" -> {
                    // Only government officials can manage users
                    currentUser.role == UserRole.GOVERNMENT_OFFICIAL
                }
                "emergency_access" -> {
                    // All medical professionals have emergency access
                    UserRole.getMedicalProfessionalRoles().contains(currentUser.role)
                }
                else -> false
            }
        } catch (e: Exception) {
            firebaseManager.logError(e, "Permission validation failed")
            false
        }
    }
    
    // Private helper methods
    
    private suspend fun getUserProfile(userId: String): User? {
        return try {
            val document = firestore.collection(FirebaseManager.Collections.USERS)
                .document(userId)
                .get()
                .await()
            
            if (document.exists()) {
                val data = document.data ?: return null
                
                User(
                    uid = data["uid"] as? String ?: userId,
                    email = data["email"] as? String,
                    phoneNumber = data["phoneNumber"] as? String,
                    displayName = data["displayName"] as? String,
                    role = UserRole.fromString(data["role"] as? String ?: "") ?: UserRole.VILLAGER,
                    isEmailVerified = data["isEmailVerified"] as? Boolean ?: false,
                    isPhoneVerified = data["isPhoneVerified"] as? Boolean ?: false,
                    isMfaEnabled = data["isMfaEnabled"] as? Boolean ?: false,
                    profileComplete = data["profileComplete"] as? Boolean ?: false,
                    accountStatus = AccountStatus.valueOf(
                        data["accountStatus"] as? String ?: AccountStatus.ACTIVE.name
                    ),
                    createdAt = data["createdAt"] as? Timestamp,
                    lastLoginAt = data["lastLoginAt"] as? Timestamp,
                    profileData = (data["profileData"] as? Map<*, *>)?.mapKeys { it.key.toString() }?.mapValues { it.value ?: "" } ?: emptyMap()
                )
            } else {
                null
            }
        } catch (e: Exception) {
            firebaseManager.logError(e, "Get user profile failed")
            null
        }
    }
    
    private suspend fun updateLastLoginTimestamp(userId: String) {
        try {
            firestore.collection(FirebaseManager.Collections.USERS)
                .document(userId)
                .update("lastLoginAt", FieldValue.serverTimestamp())
                .await()
        } catch (e: Exception) {
            firebaseManager.logError(e, "Update last login failed")
        }
    }
    
    private fun isEmailVerificationRequired(email: String?): Boolean {
        // Email verification is required for health workers and medical professionals
        // Villagers use phone-based accounts and don't need email verification
        return email != null && !email.endsWith("@healthsetu.app")
    }
}