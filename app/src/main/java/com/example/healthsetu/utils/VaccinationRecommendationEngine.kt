package com.example.healthsetu.utils

import com.example.healthsetu.models.*
import com.google.firebase.Timestamp
import java.util.*
import java.util.concurrent.TimeUnit

/**
 * Engine for generating age-based vaccination recommendations
 * Follows Indian immunization guidelines and identifies overdue vaccinations
 */
object VaccinationRecommendationEngine {
    
    /**
     * Generates vaccination recommendations for a patient based on age
     */
    fun generateRecommendations(
        patientId: String,
        dateOfBirth: Timestamp,
        completedVaccinations: List<VaccinationRecord>
    ): VaccinationRecommendation {
        val ageInMonths = calculateAgeInMonths(dateOfBirth)
        val allGuidelines = IndianImmunizationGuidelines.getAllGuidelines()
        
        val recommendedVaccines = mutableListOf<String>()
        val overdueVaccines = mutableListOf<String>()
        val upcomingVaccines = mutableListOf<String>()
        
        // Get completed vaccine names
        val completedVaccineNames = completedVaccinations
            .filter { it.status == VaccinationStatus.GIVEN }
            .map { it.vaccineName }
            .toSet()
        
        // Analyze each guideline
        allGuidelines.forEach { guideline ->
            val schedules = guideline.ageAtDose + guideline.boosterDoses
            
            schedules.forEachIndexed { index, ageSchedule ->
                val doseAgeInMonths = convertToMonths(ageSchedule)
                val vaccineDoseName = if (index < guideline.totalDoses) {
                    "${guideline.vaccineName} (Dose ${index + 1})"
                } else {
                    "${guideline.vaccineName} (Booster ${index - guideline.totalDoses + 1})"
                }
                
                // Check if this dose is completed
                if (vaccineDoseName in completedVaccineNames || 
                    guideline.vaccineName in completedVaccineNames) {
                    // Already completed
                    return@forEachIndexed
                }
                
                when {
                    // Overdue: patient age is past due age + grace period
                    ageInMonths > doseAgeInMonths + getGracePeriod(doseAgeInMonths) -> {
                        overdueVaccines.add(vaccineDoseName)
                        recommendedVaccines.add(vaccineDoseName)
                    }
                    // Due now: within grace period
                    ageInMonths >= doseAgeInMonths -> {
                        recommendedVaccines.add(vaccineDoseName)
                    }
                    // Upcoming: within next 3 months
                    ageInMonths >= doseAgeInMonths - 3 -> {
                        upcomingVaccines.add(vaccineDoseName)
                    }
                }
            }
        }
        
        // Determine priority
        val priority = when {
            overdueVaccines.isNotEmpty() -> RecommendationPriority.URGENT
            recommendedVaccines.isNotEmpty() -> RecommendationPriority.HIGH
            upcomingVaccines.isNotEmpty() -> RecommendationPriority.ROUTINE
            else -> RecommendationPriority.OPTIONAL
        }
        
        // Generate reason
        val reason = generateRecommendationReason(
            ageInMonths,
            overdueVaccines.size,
            recommendedVaccines.size,
            upcomingVaccines.size
        )
        
        return VaccinationRecommendation(
            patientId = patientId,
            patientAge = ageInMonths,
            recommendedVaccines = recommendedVaccines,
            overdueVaccines = overdueVaccines,
            upcomingVaccines = upcomingVaccines,
            priority = priority,
            reason = reason,
            generatedDate = Timestamp.now()
        )
    }
    
    /**
     * Generates a complete immunization schedule for a patient
     */
    fun generateImmunizationSchedule(
        patientId: String,
        patientName: String,
        dateOfBirth: Timestamp,
        existingVaccinations: List<VaccinationRecord> = emptyList()
    ): ImmunizationSchedule {
        val allGuidelines = IndianImmunizationGuidelines.getAllGuidelines()
        val scheduledVaccinations = mutableListOf<VaccinationRecord>()
        
        // Generate schedule from all guidelines
        allGuidelines.forEach { guideline ->
            val records = guideline.generateScheduleForPatient(
                patientId,
                dateOfBirth.toDate()
            )
            scheduledVaccinations.addAll(records)
        }
        
        // Merge with existing vaccinations
        val existingVaccineMap = existingVaccinations.associateBy { 
            "${it.vaccineName}-${it.doseNumber}" 
        }
        
        val mergedSchedule = scheduledVaccinations.map { scheduled ->
            val key = "${scheduled.vaccineName}-${scheduled.doseNumber}"
            existingVaccineMap[key] ?: scheduled
        }
        
        // Categorize vaccinations
        val completed = mergedSchedule.filter { it.status == VaccinationStatus.GIVEN }
        val missed = mergedSchedule.filter { it.status == VaccinationStatus.MISSED }
        val scheduled = mergedSchedule.filter { it.status == VaccinationStatus.SCHEDULED }
        val upcoming = scheduled.filter { 
            it.isDueWithinDays(30) && !it.isOverdue() 
        }
        
        return ImmunizationSchedule(
            patientId = patientId,
            patientName = patientName,
            dateOfBirth = dateOfBirth,
            scheduledVaccinations = scheduled,
            completedVaccinations = completed,
            missedVaccinations = missed,
            upcomingVaccinations = upcoming,
            createdAt = Timestamp.now(),
            updatedAt = Timestamp.now()
        )
    }
    
    /**
     * Calculates patient age in months
     */
    private fun calculateAgeInMonths(dateOfBirth: Timestamp): Int {
        val birthDate = dateOfBirth.toDate()
        val now = Date()
        val diffInMillis = now.time - birthDate.time
        val diffInDays = TimeUnit.MILLISECONDS.toDays(diffInMillis)
        return (diffInDays / 30).toInt() // Approximate months
    }
    
    /**
     * Converts VaccineAgeSchedule to months
     */
    private fun convertToMonths(ageSchedule: VaccineAgeSchedule): Int {
        return when (ageSchedule.unit) {
            AgeUnit.BIRTH -> 0
            AgeUnit.WEEKS -> ageSchedule.value / 4
            AgeUnit.MONTHS -> ageSchedule.value
            AgeUnit.YEARS -> ageSchedule.value * 12
        }
    }
    
    /**
     * Gets grace period in months for a vaccination
     * Allows some flexibility in vaccination timing
     */
    private fun getGracePeriod(doseAgeInMonths: Int): Int {
        return when {
            doseAgeInMonths <= 6 -> 1  // 1 month grace for infant vaccines
            doseAgeInMonths <= 24 -> 2 // 2 months grace for toddler vaccines
            else -> 3                   // 3 months grace for older children
        }
    }
    
    /**
     * Generates a human-readable recommendation reason
     */
    private fun generateRecommendationReason(
        ageInMonths: Int,
        overdueCount: Int,
        recommendedCount: Int,
        upcomingCount: Int
    ): String {
        val ageYears = ageInMonths / 12
        val remainingMonths = ageInMonths % 12
        
        val ageString = when {
            ageYears > 0 && remainingMonths > 0 -> "$ageYears year(s) $remainingMonths month(s)"
            ageYears > 0 -> "$ageYears year(s)"
            else -> "$ageInMonths month(s)"
        }
        
        return when {
            overdueCount > 0 -> {
                "Patient is $ageString old with $overdueCount overdue vaccination(s). " +
                "Immediate action required to catch up on missed vaccines."
            }
            recommendedCount > 0 -> {
                "Patient is $ageString old with $recommendedCount vaccination(s) due now. " +
                "Schedule appointment for timely immunization."
            }
            upcomingCount > 0 -> {
                "Patient is $ageString old with $upcomingCount upcoming vaccination(s). " +
                "Plan ahead for scheduled immunizations."
            }
            else -> {
                "Patient is $ageString old and up to date with vaccinations. " +
                "Continue routine immunization schedule."
            }
        }
    }
    
    /**
     * Identifies catch-up vaccinations needed for older children
     */
    fun generateCatchUpSchedule(
        patientId: String,
        dateOfBirth: Timestamp,
        completedVaccinations: List<VaccinationRecord>
    ): List<VaccinationRecord> {
        val ageInMonths = calculateAgeInMonths(dateOfBirth)
        val allGuidelines = IndianImmunizationGuidelines.getAllGuidelines()
        val catchUpVaccinations = mutableListOf<VaccinationRecord>()
        
        val completedVaccineNames = completedVaccinations
            .filter { it.status == VaccinationStatus.GIVEN }
            .map { it.vaccineName }
            .toSet()
        
        allGuidelines.forEach { guideline ->
            // Check if any doses are overdue
            guideline.ageAtDose.forEachIndexed { index, ageSchedule ->
                val doseAgeInMonths = convertToMonths(ageSchedule)
                
                if (ageInMonths > doseAgeInMonths && 
                    guideline.vaccineName !in completedVaccineNames) {
                    // Create catch-up vaccination record
                    catchUpVaccinations.add(
                        VaccinationRecord(
                            patientId = patientId,
                            vaccineName = guideline.vaccineName,
                            vaccineType = VaccineCategory.CATCH_UP,
                            doseNumber = index + 1,
                            totalDoses = guideline.totalDoses,
                            dueDate = Timestamp.now(), // Due immediately
                            status = VaccinationStatus.SCHEDULED
                        )
                    )
                }
            }
        }
        
        return catchUpVaccinations
    }
}
