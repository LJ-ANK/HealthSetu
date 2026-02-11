package com.example.healthsetu.auth

import com.example.healthsetu.auth.models.UserRole
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Utility class for role-based access control operations
 * Provides centralized permission checking logic
 */
@Singleton
class RoleBasedAccessControl @Inject constructor(
    private val authService: AuthenticationService
) {
    
    /**
     * Check if current user can access patient data
     */
    suspend fun canAccessPatientData(patientId: String? = null): Boolean {
        val currentUser = authService.getCurrentUser() ?: return false
        
        return when (currentUser.role) {
            UserRole.VILLAGER -> {
                // Villagers can only access their own data
                patientId == null || patientId == currentUser.uid
            }
            UserRole.HEALTH_WORKER, UserRole.ASHA, UserRole.ANM, UserRole.DOCTOR -> {
                // Medical professionals can access all patient data
                true
            }
            UserRole.GOVERNMENT_OFFICIAL -> {
                // Government officials can access aggregated data but not individual records
                false
            }
        }
    }
    
    /**
     * Check if current user can modify patient data
     */
    suspend fun canModifyPatientData(patientId: String? = null): Boolean {
        val currentUser = authService.getCurrentUser() ?: return false
        
        return when (currentUser.role) {
            UserRole.VILLAGER -> {
                // Villagers can only modify their own basic profile data
                patientId == null || patientId == currentUser.uid
            }
            UserRole.HEALTH_WORKER, UserRole.ASHA, UserRole.ANM, UserRole.DOCTOR -> {
                // Medical professionals can modify patient data
                true
            }
            UserRole.GOVERNMENT_OFFICIAL -> {
                // Government officials cannot modify patient data
                false
            }
        }
    }
    
    /**
     * Check if current user can access analytics and reports
     */
    suspend fun canAccessAnalytics(): Boolean {
        val currentUser = authService.getCurrentUser() ?: return false
        
        return when (currentUser.role) {
            UserRole.DOCTOR, UserRole.GOVERNMENT_OFFICIAL -> true
            else -> false
        }
    }
    
    /**
     * Check if current user can manage other users
     */
    suspend fun canManageUsers(): Boolean {
        val currentUser = authService.getCurrentUser() ?: return false
        return currentUser.role == UserRole.GOVERNMENT_OFFICIAL
    }
    
    /**
     * Check if current user can trigger emergency alerts
     */
    suspend fun canTriggerEmergencyAlerts(): Boolean {
        val currentUser = authService.getCurrentUser() ?: return false
        
        return when (currentUser.role) {
            UserRole.VILLAGER -> true // Villagers can trigger their own emergencies
            UserRole.HEALTH_WORKER, UserRole.ASHA, UserRole.ANM, UserRole.DOCTOR -> true
            UserRole.GOVERNMENT_OFFICIAL -> false
        }
    }
    
    /**
     * Check if current user can respond to emergency alerts
     */
    suspend fun canRespondToEmergencies(): Boolean {
        val currentUser = authService.getCurrentUser() ?: return false
        
        return when (currentUser.role) {
            UserRole.HEALTH_WORKER, UserRole.ASHA, UserRole.ANM, UserRole.DOCTOR -> true
            else -> false
        }
    }
    
    /**
     * Check if current user can access outbreak detection features
     */
    suspend fun canAccessOutbreakDetection(): Boolean {
        val currentUser = authService.getCurrentUser() ?: return false
        
        return when (currentUser.role) {
            UserRole.DOCTOR, UserRole.GOVERNMENT_OFFICIAL -> true
            UserRole.HEALTH_WORKER, UserRole.ASHA, UserRole.ANM -> true // Can view alerts
            else -> false
        }
    }
    
    /**
     * Check if current user can manage vaccination records
     */
    suspend fun canManageVaccinations(): Boolean {
        val currentUser = authService.getCurrentUser() ?: return false
        
        return when (currentUser.role) {
            UserRole.HEALTH_WORKER, UserRole.ASHA, UserRole.ANM, UserRole.DOCTOR -> true
            else -> false
        }
    }
    
    /**
     * Check if current user can access government scheme information
     */
    suspend fun canAccessGovernmentSchemes(): Boolean {
        val currentUser = authService.getCurrentUser() ?: return false
        
        return when (currentUser.role) {
            UserRole.VILLAGER -> true // Can view their own eligibility
            UserRole.HEALTH_WORKER, UserRole.ASHA, UserRole.ANM -> true // Can help villagers
            UserRole.DOCTOR, UserRole.GOVERNMENT_OFFICIAL -> true
        }
    }
    
    /**
     * Check if current user requires multi-factor authentication
     */
    suspend fun requiresMFA(): Boolean {
        val currentUser = authService.getCurrentUser() ?: return false
        
        return when (currentUser.role) {
            UserRole.DOCTOR, UserRole.GOVERNMENT_OFFICIAL -> true
            UserRole.HEALTH_WORKER, UserRole.ASHA, UserRole.ANM -> true
            UserRole.VILLAGER -> false
        }
    }
    
    /**
     * Get maximum data access level for current user
     */
    suspend fun getDataAccessLevel(): DataAccessLevel {
        val currentUser = authService.getCurrentUser() ?: return DataAccessLevel.NONE
        
        return when (currentUser.role) {
            UserRole.VILLAGER -> DataAccessLevel.PERSONAL
            UserRole.HEALTH_WORKER, UserRole.ASHA, UserRole.ANM -> DataAccessLevel.PATIENT_CARE
            UserRole.DOCTOR -> DataAccessLevel.MEDICAL_FULL
            UserRole.GOVERNMENT_OFFICIAL -> DataAccessLevel.ADMINISTRATIVE
        }
    }
    
    /**
     * Enum representing different levels of data access
     */
    enum class DataAccessLevel {
        NONE,           // No access
        PERSONAL,       // Own data only
        PATIENT_CARE,   // Patient care data
        MEDICAL_FULL,   // Full medical data access
        ADMINISTRATIVE  // Administrative and analytics data
    }
}