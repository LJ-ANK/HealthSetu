package com.example.healthsetu.auth

import android.content.Context
import com.example.healthsetu.auth.models.User
import com.example.healthsetu.auth.models.UserRole
import com.example.healthsetu.firebase.FirebaseManager
import com.google.firebase.firestore.FieldValue
import com.google.firebase.Timestamp
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Firebase implementation of UserProfileService
 * Handles user profile management with Firestore backend and local secure storage
 */
@Singleton
class FirebaseUserProfileService @Inject constructor(
    private val context: Context,
    private val secureStorageService: SecureStorageService
) : UserProfileService {
    
    private val firebaseManager = FirebaseManager.getInstance()
    private val firestore = firebaseManager.firestore
    
    override suspend fun createUserProfile(user: User): ProfileResult {
        return try {
            // Validate profile data before creation
            val profileData = user.profileData
            val validationResult = validateProfileData(profileData, user.role)
            
            if (!validationResult.isValid) {
                return ProfileResult.ValidationError(validationResult.errors)
            }
            
            // Create user profile document in Firestore
            val userDocument = mapOf(
                "uid" to user.uid,
                "email" to user.email,
                "phoneNumber" to user.phoneNumber,
                "displayName" to user.displayName,
                "role" to user.role.name,
                "isEmailVerified" to user.isEmailVerified,
                "isPhoneVerified" to user.isPhoneVerified,
                "isMfaEnabled" to user.isMfaEnabled,
                "profileComplete" to user.profileComplete,
                "accountStatus" to user.accountStatus.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
                "profileData" to profileData
            )
            
            firestore.collection(FirebaseManager.Collections.USERS)
                .document(user.uid)
                .set(userDocument)
                .await()
            
            // Store offline copy for offline access
            secureStorageService.storeOfflineUserData(
                userDocument.mapValues { it.value ?: "" }
            )
            
            // Log analytics event
            firebaseManager.logAnalyticsEvent(
                context,
                "user_profile_created",
                mapOf(
                    "user_role" to user.role.name,
                    "profile_complete" to user.profileComplete
                )
            )
            
            ProfileResult.Success
        } catch (e: Exception) {
            firebaseManager.logError(e, "Create user profile failed")
            ProfileResult.Error("Failed to create user profile: ${e.message}", e)
        }
    }
    
    override suspend fun updateUserProfile(userId: String, updates: Map<String, Any>): ProfileResult {
        return try {
            // Get current user to validate role-specific updates
            val currentUser = getUserProfile(userId)
            if (currentUser == null) {
                return ProfileResult.Error("User profile not found")
            }
            
            // Validate updates for the user's role
            val validationResult = validateProfileData(updates, currentUser.role)
            if (!validationResult.isValid) {
                return ProfileResult.ValidationError(validationResult.errors)
            }
            
            // Add update timestamp
            val updatesWithTimestamp = updates.toMutableMap()
            updatesWithTimestamp["updatedAt"] = FieldValue.serverTimestamp()
            
            // Update profile in Firestore
            firestore.collection(FirebaseManager.Collections.USERS)
                .document(userId)
                .update(updatesWithTimestamp)
                .await()
            
            // Update offline copy
            val offlineData = secureStorageService.getOfflineUserData()?.toMutableMap() ?: mutableMapOf()
            offlineData.putAll(updates)
            secureStorageService.storeOfflineUserData(offlineData)
            
            // Check if profile is now complete
            val isComplete = isProfileComplete(userId)
            if (isComplete && !currentUser.profileComplete) {
                updateProfileCompletionStatus(userId, true)
            }
            
            // Log analytics event
            firebaseManager.logAnalyticsEvent(
                context,
                "user_profile_updated",
                mapOf(
                    "user_id" to userId,
                    "user_role" to currentUser.role.name,
                    "fields_updated" to updates.keys.joinToString(",")
                )
            )
            
            ProfileResult.Success
        } catch (e: Exception) {
            firebaseManager.logError(e, "Update user profile failed")
            ProfileResult.Error("Failed to update user profile: ${e.message}", e)
        }
    }
    
    override suspend fun getUserProfile(userId: String): User? {
        return try {
            // Try to get from Firestore first
            val document = firestore.collection(FirebaseManager.Collections.USERS)
                .document(userId)
                .get()
                .await()
            
            if (document.exists()) {
                val data = document.data ?: return null
                
                val user = User(
                    uid = data["uid"] as? String ?: userId,
                    email = data["email"] as? String,
                    phoneNumber = data["phoneNumber"] as? String,
                    displayName = data["displayName"] as? String,
                    role = UserRole.fromString(data["role"] as? String ?: "") ?: UserRole.VILLAGER,
                    isEmailVerified = data["isEmailVerified"] as? Boolean ?: false,
                    isPhoneVerified = data["isPhoneVerified"] as? Boolean ?: false,
                    isMfaEnabled = data["isMfaEnabled"] as? Boolean ?: false,
                    profileComplete = data["profileComplete"] as? Boolean ?: false,
                    accountStatus = com.example.healthsetu.auth.models.AccountStatus.valueOf(
                        data["accountStatus"] as? String ?: com.example.healthsetu.auth.models.AccountStatus.ACTIVE.name
                    ),
                    createdAt = data["createdAt"] as? Timestamp,
                    lastLoginAt = data["lastLoginAt"] as? Timestamp,
                    profileData = (data["profileData"] as? Map<*, *>)?.mapKeys { it.key.toString() }?.mapValues { it.value ?: "" } ?: emptyMap()
                )
                
                // Update offline copy
                secureStorageService.storeOfflineUserData(data)
                
                user
            } else {
                // Try to get from offline storage
                val offlineData = secureStorageService.getOfflineUserData()
                if (offlineData != null && offlineData["uid"] == userId) {
                    User(
                        uid = offlineData["uid"] as? String ?: userId,
                        email = offlineData["email"] as? String,
                        phoneNumber = offlineData["phoneNumber"] as? String,
                        displayName = offlineData["displayName"] as? String,
                        role = UserRole.fromString(offlineData["role"] as? String ?: "") ?: UserRole.VILLAGER,
                        isEmailVerified = offlineData["isEmailVerified"] as? Boolean ?: false,
                        isPhoneVerified = offlineData["isPhoneVerified"] as? Boolean ?: false,
                        isMfaEnabled = offlineData["isMfaEnabled"] as? Boolean ?: false,
                        profileComplete = offlineData["profileComplete"] as? Boolean ?: false,
                        accountStatus = com.example.healthsetu.auth.models.AccountStatus.valueOf(
                            offlineData["accountStatus"] as? String ?: com.example.healthsetu.auth.models.AccountStatus.ACTIVE.name
                        ),
                        createdAt = offlineData["createdAt"] as? Timestamp,
                        lastLoginAt = offlineData["lastLoginAt"] as? Timestamp,
                        profileData = (offlineData["profileData"] as? Map<*, *>)?.mapKeys { it.key.toString() }?.mapValues { it.value ?: "" } ?: emptyMap()
                    )
                } else {
                    null
                }
            }
        } catch (e: Exception) {
            firebaseManager.logError(e, "Get user profile failed")
            
            // Fallback to offline data
            val offlineData = secureStorageService.getOfflineUserData()
            if (offlineData != null && offlineData["uid"] == userId) {
                User(
                    uid = offlineData["uid"] as? String ?: userId,
                    email = offlineData["email"] as? String,
                    phoneNumber = offlineData["phoneNumber"] as? String,
                    displayName = offlineData["displayName"] as? String,
                    role = UserRole.fromString(offlineData["role"] as? String ?: "") ?: UserRole.VILLAGER,
                    isEmailVerified = offlineData["isEmailVerified"] as? Boolean ?: false,
                    isPhoneVerified = offlineData["isPhoneVerified"] as? Boolean ?: false,
                    isMfaEnabled = offlineData["isMfaEnabled"] as? Boolean ?: false,
                    profileComplete = offlineData["profileComplete"] as? Boolean ?: false,
                    accountStatus = com.example.healthsetu.auth.models.AccountStatus.valueOf(
                        offlineData["accountStatus"] as? String ?: com.example.healthsetu.auth.models.AccountStatus.ACTIVE.name
                    ),
                    createdAt = offlineData["createdAt"] as? Timestamp,
                    lastLoginAt = offlineData["lastLoginAt"] as? Timestamp,
                    profileData = (offlineData["profileData"] as? Map<*, *>)?.mapKeys { it.key.toString() }?.mapValues { it.value ?: "" } ?: emptyMap()
                )
            } else {
                null
            }
        }
    }
    
    override suspend fun validateProfileData(profileData: Map<String, Any>, role: UserRole): ValidationResult {
        val errors = mutableListOf<String>()
        val warnings = mutableListOf<String>()
        
        // Get required fields for the role
        val requiredFields = getRequiredFields(role)
        
        // Check for missing required fields
        for (field in requiredFields) {
            if (!profileData.containsKey(field) || profileData[field]?.toString()?.isBlank() == true) {
                errors.add("Required field '$field' is missing or empty")
            }
        }
        
        // Role-specific validation
        when (role) {
            UserRole.VILLAGER -> validateVillagerProfile(profileData, errors, warnings)
            UserRole.HEALTH_WORKER, UserRole.ASHA, UserRole.ANM -> validateHealthWorkerProfile(profileData, errors, warnings)
            UserRole.DOCTOR -> validateDoctorProfile(profileData, errors, warnings)
            UserRole.GOVERNMENT_OFFICIAL -> validateGovernmentOfficialProfile(profileData, errors, warnings)
        }
        
        return ValidationResult(
            isValid = errors.isEmpty(),
            errors = errors,
            warnings = warnings
        )
    }
    
    override suspend fun isProfileComplete(userId: String): Boolean {
        return try {
            val user = getUserProfile(userId) ?: return false
            val requiredFields = getRequiredFields(user.role)
            
            // Check if all required fields are present and not empty
            requiredFields.all { field ->
                val value = user.profileData[field]?.toString()
                !value.isNullOrBlank()
            }
        } catch (e: Exception) {
            firebaseManager.logError(e, "Check profile complete failed")
            false
        }
    }
    
    override fun getRequiredFields(role: UserRole): List<String> {
        return when (role) {
            UserRole.VILLAGER -> listOf(
                "fullName", "phoneNumber", "address"
            )
            UserRole.HEALTH_WORKER, UserRole.ASHA, UserRole.ANM -> listOf(
                "fullName", "phoneNumber", "employeeId", "workArea"
            )
            UserRole.DOCTOR -> listOf(
                "fullName", "phoneNumber", "medicalLicenseNumber", "specialization", "yearsOfExperience"
            )
            UserRole.GOVERNMENT_OFFICIAL -> listOf(
                "fullName", "phoneNumber", "employeeId", "department", "designation", "jurisdiction"
            )
        }
    }
    
    override suspend fun updateProfileCompletionStatus(userId: String, isComplete: Boolean): Boolean {
        return try {
            firestore.collection(FirebaseManager.Collections.USERS)
                .document(userId)
                .update(
                    mapOf(
                        "profileComplete" to isComplete,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            
            // Update offline copy
            val offlineData = secureStorageService.getOfflineUserData()?.toMutableMap()
            if (offlineData != null) {
                offlineData["profileComplete"] = isComplete
                secureStorageService.storeOfflineUserData(offlineData)
            }
            
            true
        } catch (e: Exception) {
            firebaseManager.logError(e, "Update profile completion status failed")
            false
        }
    }
    
    override suspend fun deleteUserProfile(userId: String): Boolean {
        return try {
            // Delete from Firestore
            firestore.collection(FirebaseManager.Collections.USERS)
                .document(userId)
                .delete()
                .await()
            
            // Clear offline data
            secureStorageService.clearAllData()
            
            // Log analytics event
            firebaseManager.logAnalyticsEvent(
                context,
                "user_profile_deleted",
                mapOf("user_id" to userId)
            )
            
            true
        } catch (e: Exception) {
            firebaseManager.logError(e, "Delete user profile failed")
            false
        }
    }
    
    override suspend fun getRoleSpecificData(userId: String, role: UserRole): Map<String, Any> {
        return try {
            val user = getUserProfile(userId)
            user?.profileData ?: emptyMap()
        } catch (e: Exception) {
            firebaseManager.logError(e, "Get role specific data failed")
            emptyMap()
        }
    }
    
    override suspend fun updateRoleSpecificData(userId: String, role: UserRole, data: Map<String, Any>): ProfileResult {
        return try {
            // Validate the role-specific data
            val validationResult = validateProfileData(data, role)
            if (!validationResult.isValid) {
                return ProfileResult.ValidationError(validationResult.errors)
            }
            
            // Update the profileData field
            val updates = mapOf(
                "profileData" to data,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            
            updateUserProfile(userId, updates)
        } catch (e: Exception) {
            firebaseManager.logError(e, "Update role specific data failed")
            ProfileResult.Error("Failed to update role-specific data: ${e.message}", e)
        }
    }
    
    // Private validation methods for each role
    
    private fun validateVillagerProfile(profileData: Map<String, Any>, errors: MutableList<String>, warnings: MutableList<String>) {
        // Validate phone number format
        val phoneNumber = profileData["phoneNumber"]?.toString()
        if (phoneNumber != null && !isValidPhoneNumber(phoneNumber)) {
            errors.add("Invalid phone number format")
        }
        
        // Validate blood group if provided
        val bloodGroup = profileData["bloodGroup"]?.toString()
        if (bloodGroup != null && !isValidBloodGroup(bloodGroup)) {
            errors.add("Invalid blood group")
        }
        
        // Warn if emergency contact is missing
        val emergencyContactPhone = profileData["emergencyContactPhone"]?.toString()
        if (emergencyContactPhone.isNullOrBlank()) {
            warnings.add("Emergency contact information is recommended")
        }
    }
    
    private fun validateHealthWorkerProfile(profileData: Map<String, Any>, errors: MutableList<String>, warnings: MutableList<String>) {
        // Validate phone number format
        val phoneNumber = profileData["phoneNumber"]?.toString()
        if (phoneNumber != null && !isValidPhoneNumber(phoneNumber)) {
            errors.add("Invalid phone number format")
        }
        
        // Validate employee ID format
        val employeeId = profileData["employeeId"]?.toString()
        if (employeeId != null && employeeId.length < 3) {
            errors.add("Employee ID must be at least 3 characters long")
        }
        
        // Warn if certification number is missing
        val certificationNumber = profileData["certificationNumber"]?.toString()
        if (certificationNumber.isNullOrBlank()) {
            warnings.add("Certification number is recommended for verification")
        }
    }
    
    private fun validateDoctorProfile(profileData: Map<String, Any>, errors: MutableList<String>, warnings: MutableList<String>) {
        // Validate phone number format
        val phoneNumber = profileData["phoneNumber"]?.toString()
        if (phoneNumber != null && !isValidPhoneNumber(phoneNumber)) {
            errors.add("Invalid phone number format")
        }
        
        // Validate medical license number
        val licenseNumber = profileData["medicalLicenseNumber"]?.toString()
        if (licenseNumber != null && licenseNumber.length < 5) {
            errors.add("Medical license number must be at least 5 characters long")
        }
        
        // Validate years of experience
        val experience = profileData["yearsOfExperience"]
        if (experience != null) {
            val experienceInt = when (experience) {
                is Number -> experience.toInt()
                is String -> experience.toIntOrNull()
                else -> null
            }
            if (experienceInt == null || experienceInt < 0 || experienceInt > 50) {
                errors.add("Years of experience must be a valid number between 0 and 50")
            }
        }
    }
    
    private fun validateGovernmentOfficialProfile(profileData: Map<String, Any>, errors: MutableList<String>, warnings: MutableList<String>) {
        // Validate phone number format
        val phoneNumber = profileData["phoneNumber"]?.toString()
        if (phoneNumber != null && !isValidPhoneNumber(phoneNumber)) {
            errors.add("Invalid phone number format")
        }
        
        // Validate employee ID format
        val employeeId = profileData["employeeId"]?.toString()
        if (employeeId != null && employeeId.length < 5) {
            errors.add("Government employee ID must be at least 5 characters long")
        }
        
        // Validate jurisdiction
        val jurisdiction = profileData["jurisdiction"]?.toString()
        if (jurisdiction != null && jurisdiction.length < 3) {
            errors.add("Jurisdiction must be at least 3 characters long")
        }
    }
    
    // Helper validation methods
    
    private fun isValidPhoneNumber(phoneNumber: String): Boolean {
        // Indian phone number validation (10 digits, optionally with +91)
        val cleanNumber = phoneNumber.replace("+91", "").replace("-", "").replace(" ", "")
        return cleanNumber.matches(Regex("^[6-9]\\d{9}$"))
    }
    
    private fun isValidBloodGroup(bloodGroup: String): Boolean {
        val validBloodGroups = listOf("A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-")
        return bloodGroup.uppercase() in validBloodGroups
    }
}