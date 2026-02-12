package com.example.healthsetu.auth

import com.example.healthsetu.auth.models.User
import com.example.healthsetu.auth.models.UserRole

/**
 * Interface for user profile management operations
 * Handles profile creation, updates, validation, and role-specific data management
 */
interface UserProfileService {
    
    /**
     * Create a new user profile
     * @param user User object containing profile data
     * @return Result indicating success or failure
     */
    suspend fun createUserProfile(user: User): ProfileResult
    
    /**
     * Update an existing user profile
     * @param userId User ID to update
     * @param updates Map of field updates
     * @return Result indicating success or failure
     */
    suspend fun updateUserProfile(userId: String, updates: Map<String, Any>): ProfileResult
    
    /**
     * Get user profile by ID
     * @param userId User ID to retrieve
     * @return User profile or null if not found
     */
    suspend fun getUserProfile(userId: String): User?
    
    /**
     * Validate profile data for a specific user role
     * @param profileData Profile data to validate
     * @param role User role to validate against
     * @return Validation result with any errors
     */
    suspend fun validateProfileData(profileData: Map<String, Any>, role: UserRole): ValidationResult
    
    /**
     * Check if user profile is complete for their role
     * @param userId User ID to check
     * @return true if profile is complete, false otherwise
     */
    suspend fun isProfileComplete(userId: String): Boolean
    
    /**
     * Get required fields for a specific user role
     * @param role User role
     * @return List of required field names
     */
    fun getRequiredFields(role: UserRole): List<String>
    
    /**
     * Update profile completion status
     * @param userId User ID to update
     * @param isComplete Completion status
     * @return true if successful, false otherwise
     */
    suspend fun updateProfileCompletionStatus(userId: String, isComplete: Boolean): Boolean
    
    /**
     * Delete user profile (GDPR compliance)
     * @param userId User ID to delete
     * @return true if successful, false otherwise
     */
    suspend fun deleteUserProfile(userId: String): Boolean
    
    /**
     * Get profile data for specific role requirements
     * @param userId User ID
     * @param role User role to get data for
     * @return Role-specific profile data
     */
    suspend fun getRoleSpecificData(userId: String, role: UserRole): Map<String, Any>
    
    /**
     * Update role-specific profile data
     * @param userId User ID
     * @param role User role
     * @param data Role-specific data to update
     * @return Result indicating success or failure
     */
    suspend fun updateRoleSpecificData(userId: String, role: UserRole, data: Map<String, Any>): ProfileResult
}

/**
 * Result class for profile operations
 */
sealed class ProfileResult {
    object Success : ProfileResult()
    data class Error(val message: String, val exception: Exception? = null) : ProfileResult()
    data class ValidationError(val errors: List<String>) : ProfileResult()
}

/**
 * Result class for profile validation
 */
data class ValidationResult(
    val isValid: Boolean,
    val errors: List<String> = emptyList(),
    val warnings: List<String> = emptyList()
)

/**
 * Data class for villager-specific profile data
 */
data class VillagerProfileData(
    val fullName: String,
    val phoneNumber: String,
    val address: String,
    val dateOfBirth: String? = null,
    val gender: String? = null,
    val bloodGroup: String? = null,
    val emergencyContactName: String? = null,
    val emergencyContactPhone: String? = null,
    val chronicConditions: List<String> = emptyList(),
    val allergies: List<String> = emptyList(),
    val preferredLanguage: String = "en"
)

/**
 * Data class for health worker-specific profile data
 */
data class HealthWorkerProfileData(
    val fullName: String,
    val phoneNumber: String,
    val employeeId: String,
    val facilityId: String? = null,
    val certificationNumber: String? = null,
    val workArea: String? = null,
    val specialization: String? = null,
    val yearsOfExperience: Int? = null,
    val qualifications: List<String> = emptyList(),
    val workingHours: String? = null,
    val supervisorId: String? = null
)

/**
 * Data class for doctor-specific profile data
 */
data class DoctorProfileData(
    val fullName: String,
    val phoneNumber: String,
    val medicalLicenseNumber: String,
    val specialization: String,
    val hospitalAffiliation: String? = null,
    val yearsOfExperience: Int,
    val qualifications: List<String>,
    val consultationHours: String? = null,
    val emergencyAvailable: Boolean = false,
    val telemedicineEnabled: Boolean = false
)

/**
 * Data class for government official-specific profile data
 */
data class GovernmentOfficialProfileData(
    val fullName: String,
    val phoneNumber: String,
    val employeeId: String,
    val department: String,
    val designation: String,
    val jurisdiction: String,
    val officeAddress: String,
    val reportingOfficer: String? = null,
    val accessLevel: String = "district"
)