package com.example.healthsetu.auth.models

import com.google.firebase.Timestamp

/**
 * Data class representing a user in the HealthSetu system
 */
data class User(
    val uid: String,
    val email: String?,
    val phoneNumber: String?,
    val displayName: String?,
    val role: UserRole,
    val isEmailVerified: Boolean = false,
    val isPhoneVerified: Boolean = false,
    val isMfaEnabled: Boolean = false,
    val profileComplete: Boolean = false,
    val accountStatus: AccountStatus = AccountStatus.ACTIVE,
    val createdAt: Timestamp? = null,
    val lastLoginAt: Timestamp? = null,
    val profileData: Map<String, Any> = emptyMap()
)

/**
 * Enum representing account status
 */
enum class AccountStatus {
    ACTIVE,
    PENDING_APPROVAL,
    SUSPENDED,
    DISABLED
}

/**
 * Data class for health worker credentials during registration
 */
data class HealthWorkerCredentials(
    val email: String,
    val password: String,
    val phoneNumber: String,
    val fullName: String,
    val role: UserRole,
    val employeeId: String? = null,
    val facilityId: String? = null,
    val certificationNumber: String? = null,
    val workArea: String? = null
)

/**
 * Data class for MFA result
 */
data class MFAResult(
    val success: Boolean,
    val errorMessage: String? = null,
    val qrCodeUrl: String? = null,
    val backupCodes: List<String> = emptyList()
)