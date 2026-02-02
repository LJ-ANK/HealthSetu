package com.example.healthsetu.auth.models

/**
 * Enum representing different user roles in the HealthSetu system
 * Each role has different permissions and access levels
 */
enum class UserRole(val displayName: String, val priority: Int) {
    VILLAGER("Villager", 1),
    HEALTH_WORKER("Health Worker", 2),
    ASHA("ASHA", 2),
    ANM("ANM", 2),
    DOCTOR("Doctor", 3),
    GOVERNMENT_OFFICIAL("Government Official", 4);
    
    companion object {
        fun fromString(role: String): UserRole? {
            return values().find { it.name.equals(role, ignoreCase = true) }
        }
        
        fun getHealthWorkerRoles(): List<UserRole> {
            return listOf(HEALTH_WORKER, ASHA, ANM)
        }
        
        fun getMedicalProfessionalRoles(): List<UserRole> {
            return listOf(DOCTOR, HEALTH_WORKER, ASHA, ANM)
        }
    }
}