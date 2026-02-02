package com.example.healthsetu.auth.models

/**
 * Sealed class representing the result of authentication operations
 */
sealed class AuthResult {
    data class Success(
        val user: User,
        val isNewUser: Boolean = false
    ) : AuthResult()
    
    data class Error(
        val exception: Throwable,
        val errorCode: AuthErrorCode = AuthErrorCode.UNKNOWN
    ) : AuthResult()
    
    data class MfaRequired(
        val mfaResolver: Any? = null,
        val availableFactors: List<String> = emptyList()
    ) : AuthResult()
}

/**
 * Enum representing different authentication error codes
 */
enum class AuthErrorCode {
    INVALID_CREDENTIALS,
    USER_NOT_FOUND,
    USER_DISABLED,
    EMAIL_ALREADY_IN_USE,
    WEAK_PASSWORD,
    NETWORK_ERROR,
    MFA_REQUIRED,
    MFA_INVALID_CODE,
    ROLE_NOT_AUTHORIZED,
    ACCOUNT_PENDING_APPROVAL,
    UNKNOWN
}