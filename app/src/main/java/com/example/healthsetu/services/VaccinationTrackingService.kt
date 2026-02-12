package com.example.healthsetu.services

import com.example.healthsetu.models.*
import com.google.firebase.Timestamp
import kotlinx.coroutines.flow.Flow

/**
 * Service interface for vaccination tracking operations
 * Provides methods for managing vaccination schedules, reminders, and coverage reporting
 * Requirements: 9.2, 9.4, 9.5
 */
interface VaccinationTrackingService {
    
    // Schedule Management
    
    /**
     * Generates a complete immunization schedule for a patient based on age and Indian guidelines
     * Requirement: 9.1
     */
    suspend fun generateImmunizationSchedule(
        patientId: String,
        patientName: String,
        dateOfBirth: Timestamp
    ): Result<ImmunizationSchedule>
    
    /**
     * Gets the immunization schedule for a patient
     * Requirement: 9.1
     */
    suspend fun getImmunizationSchedule(patientId: String): Result<ImmunizationSchedule?>
    
    /**
     * Updates a vaccination record (e.g., marking as given, missed, or rescheduled)
     * Requirement: 9.2
     */
    suspend fun updateVaccinationRecord(record: VaccinationRecord): Result<VaccinationRecord>
    
    /**
     * Records a vaccination as administered
     * Requirement: 9.2
     */
    suspend fun recordVaccinationGiven(
        recordId: String,
        administeredDate: Timestamp,
        administeredBy: String,
        administeredByName: String,
        healthFacility: String,
        batchNumber: String,
        manufacturer: String,
        siteOfInjection: InjectionSite,
        notes: String = ""
    ): Result<VaccinationRecord>
    
    /**
     * Marks a vaccination as missed
     * Requirement: 9.2
     */
    suspend fun markVaccinationMissed(
        recordId: String,
        reason: String = ""
    ): Result<VaccinationRecord>
    
    /**
     * Gets all vaccination records for a patient
     * Requirement: 9.2
     */
    suspend fun getVaccinationRecordsForPatient(patientId: String): Result<List<VaccinationRecord>>
    
    /**
     * Observes vaccination records for a patient (reactive updates)
     * Requirement: 9.2
     */
    fun observeVaccinationRecordsForPatient(patientId: String): Flow<List<VaccinationRecord>>
    
    // Automated Reminder System
    
    /**
     * Sends vaccination reminders to patients/guardians
     * Sends reminders 7 days and 1 day before due date
     * Requirement: 9.2
     */
    suspend fun sendVaccinationReminders(): Result<Int>
    
    /**
     * Sends a reminder for a specific vaccination
     * Requirement: 9.2
     */
    suspend fun sendVaccinationReminder(recordId: String): Result<Boolean>
    
    /**
     * Gets vaccinations that need reminders sent
     * Requirement: 9.2
     */
    suspend fun getVaccinationsNeedingReminders(): Result<List<VaccinationRecord>>
    
    /**
     * Schedules automated reminders for upcoming vaccinations
     * Requirement: 9.2
     */
    suspend fun scheduleAutomatedReminders(patientId: String): Result<Int>
    
    // Batch Vaccination Processing
    
    /**
     * Processes batch vaccinations for vaccination drives
     * Requirement: 9.5
     */
    suspend fun processBatchVaccinations(
        vaccinations: List<VaccinationRecord>
    ): Result<BatchVaccinationResult>
    
    /**
     * Records multiple vaccinations from a vaccination drive
     * Requirement: 9.5
     */
    suspend fun recordVaccinationDrive(
        driveName: String,
        driveDate: Timestamp,
        location: String,
        vaccinations: List<VaccinationRecord>
    ): Result<VaccinationDriveResult>
    
    /**
     * Gets vaccination records for a specific batch number
     * Requirement: 9.5
     */
    suspend fun getVaccinationsByBatch(batchNumber: String): Result<List<VaccinationRecord>>
    
    // Coverage Rate Calculation and Reporting
    
    /**
     * Calculates vaccination coverage rate for a specific vaccine
     * Requirement: 9.4
     */
    suspend fun calculateVaccinationCoverage(vaccineName: String): Result<VaccinationCoverageReport>
    
    /**
     * Calculates overall vaccination coverage across all vaccines
     * Requirement: 9.4
     */
    suspend fun calculateOverallVaccinationCoverage(): Result<OverallCoverageReport>
    
    /**
     * Gets vaccination coverage by age group
     * Requirement: 9.4
     */
    suspend fun getVaccinationCoverageByAgeGroup(
        minAge: Int,
        maxAge: Int
    ): Result<AgeGroupCoverageReport>
    
    /**
     * Identifies children with missed or delayed vaccinations
     * Requirement: 9.4
     */
    suspend fun identifyChildrenWithMissedVaccinations(): Result<List<MissedVaccinationReport>>
    
    /**
     * Generates a comprehensive vaccination report
     * Requirement: 9.4
     */
    suspend fun generateVaccinationReport(
        startDate: Timestamp,
        endDate: Timestamp
    ): Result<ComprehensiveVaccinationReport>
    
    // Additional Tracking Features
    
    /**
     * Gets overdue vaccinations across all patients
     * Requirement: 9.2
     */
    suspend fun getOverdueVaccinations(): Result<List<VaccinationRecord>>
    
    /**
     * Gets upcoming vaccinations within specified days
     * Requirement: 9.2
     */
    suspend fun getUpcomingVaccinations(withinDays: Int): Result<List<VaccinationRecord>>
    
    /**
     * Records adverse events following immunization (AEFI)
     * Requirement: 9.2
     */
    suspend fun recordAdverseEvent(
        recordId: String,
        adverseEvent: AdverseEvent
    ): Result<VaccinationRecord>
    
    /**
     * Gets vaccination records with adverse events
     * Requirement: 9.2
     */
    suspend fun getVaccinationsWithAdverseEvents(): Result<List<VaccinationRecord>>
    
    /**
     * Generates vaccination certificate for a patient
     * Requirement: 9.3
     */
    suspend fun generateVaccinationCertificate(
        patientId: String,
        issuedBy: String,
        issuedByName: String,
        healthFacility: String
    ): Result<VaccinationCertificate>
    
    /**
     * Syncs vaccination records with remote server
     * Requirement: 9.2
     */
    suspend fun syncVaccinationRecords(): Result<Int>
}

/**
 * Result of batch vaccination processing
 */
data class BatchVaccinationResult(
    val totalProcessed: Int,
    val successCount: Int,
    val failureCount: Int,
    val errors: List<String> = emptyList()
)

/**
 * Result of vaccination drive recording
 */
data class VaccinationDriveResult(
    val driveId: String,
    val driveName: String,
    val driveDate: Timestamp,
    val location: String,
    val totalVaccinations: Int,
    val successfulVaccinations: Int,
    val failedVaccinations: Int,
    val errors: List<String> = emptyList()
)

/**
 * Vaccination coverage report for a specific vaccine
 */
data class VaccinationCoverageReport(
    val vaccineName: String,
    val totalScheduled: Int,
    val totalGiven: Int,
    val totalMissed: Int,
    val coveragePercentage: Double,
    val generatedAt: Timestamp = Timestamp.now()
)

/**
 * Overall vaccination coverage report
 */
data class OverallCoverageReport(
    val totalVaccines: Int,
    val totalScheduled: Int,
    val totalGiven: Int,
    val totalMissed: Int,
    val overallCoveragePercentage: Double,
    val coverageByVaccine: List<VaccinationCoverageReport>,
    val generatedAt: Timestamp = Timestamp.now()
)

/**
 * Age group vaccination coverage report
 */
data class AgeGroupCoverageReport(
    val ageGroupName: String,
    val minAge: Int,
    val maxAge: Int,
    val totalChildren: Int,
    val fullyVaccinated: Int,
    val partiallyVaccinated: Int,
    val notVaccinated: Int,
    val coveragePercentage: Double,
    val generatedAt: Timestamp = Timestamp.now()
)

/**
 * Missed vaccination report for a patient
 */
data class MissedVaccinationReport(
    val patientId: String,
    val patientName: String,
    val age: Int,
    val missedVaccinations: List<VaccinationRecord>,
    val overdueVaccinations: List<VaccinationRecord>,
    val totalMissed: Int,
    val priority: RecommendationPriority
)

/**
 * Comprehensive vaccination report
 */
data class ComprehensiveVaccinationReport(
    val reportId: String,
    val startDate: Timestamp,
    val endDate: Timestamp,
    val totalVaccinationsGiven: Int,
    val totalPatients: Int,
    val coverageByVaccine: List<VaccinationCoverageReport>,
    val ageGroupCoverage: List<AgeGroupCoverageReport>,
    val missedVaccinationsSummary: MissedVaccinationsSummary,
    val adverseEventsSummary: AdverseEventsSummary,
    val generatedAt: Timestamp = Timestamp.now()
)

/**
 * Summary of missed vaccinations
 */
data class MissedVaccinationsSummary(
    val totalMissed: Int,
    val totalOverdue: Int,
    val childrenWithMissedVaccinations: Int,
    val topMissedVaccines: List<Pair<String, Int>>
)

/**
 * Summary of adverse events
 */
data class AdverseEventsSummary(
    val totalAdverseEvents: Int,
    val mildEvents: Int,
    val moderateEvents: Int,
    val severeEvents: Int,
    val eventsByVaccine: List<Pair<String, Int>>
)
