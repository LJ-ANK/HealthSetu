package com.example.healthsetu.services

import com.example.healthsetu.models.*
import kotlinx.coroutines.flow.Flow
import com.google.firebase.Timestamp

/**
 * Service interface for health records operations
 * Provides methods for creating, updating, and managing health records with vital signs validation
 * Requirements: 2.2, 2.4, 2.5
 */
interface HealthRecordsService {
    
    /**
     * Creates a new health record for a patient visit
     * Validates vital signs and flags abnormal values
     * Requirements: 2.2, 2.4
     */
    suspend fun createHealthRecord(record: HealthRecord): Result<HealthRecord>
    
    /**
     * Updates an existing health record
     * Re-validates vital signs and updates risk assessment
     * Requirements: 2.2, 2.4
     */
    suspend fun updateHealthRecord(record: HealthRecord): Result<HealthRecord>
    
    /**
     * Gets a health record by ID
     * Requirements: 2.2
     */
    suspend fun getHealthRecord(recordId: String): Result<HealthRecord?>
    
    /**
     * Observes a health record for reactive UI updates
     * Requirements: 2.2
     */
    fun observeHealthRecord(recordId: String): Flow<HealthRecord?>
    
    /**
     * Gets all health records for a specific patient
     * Ordered by visit date (most recent first)
     * Requirements: 2.2, 2.5
     */
    suspend fun getPatientHealthRecords(patientId: String): Result<List<HealthRecord>>
    
    /**
     * Observes patient health records for reactive UI updates
     * Requirements: 2.2, 2.5
     */
    fun observePatientHealthRecords(patientId: String): Flow<List<HealthRecord>>
    
    /**
     * Gets health records by health worker
     * Requirements: 2.2
     */
    suspend fun getHealthWorkerRecords(healthWorkerId: String): Result<List<HealthRecord>>
    
    /**
     * Gets recent health records (last 50 by default)
     * Requirements: 2.2
     */
    suspend fun getRecentHealthRecords(limit: Int = 50): Result<List<HealthRecord>>
    
    /**
     * Updates vital signs for an existing health record
     * Validates ranges and flags abnormal values
     * Requirements: 2.4
     */
    suspend fun updateVitalSigns(patientId: String, vitals: VitalSigns): Result<HealthRecord>
    
    /**
     * Adds medical history entry to patient's record
     * Requirements: 2.5
     */
    suspend fun addMedicalHistory(patientId: String, history: MedicalHistoryEntry): Result<HealthRecord>
    
    /**
     * Gets patient's complete medical history
     * Requirements: 2.5
     */
    suspend fun getPatientHistory(patientId: String): Result<List<HealthRecord>>
    
    /**
     * Flags a patient as high-risk based on health data patterns
     * Requirements: 2.4
     */
    suspend fun flagHighRiskPatient(patientId: String, riskFactors: List<RiskFactor>): Result<HealthRecord>
    
    /**
     * Gets all high-risk patients
     * Requirements: 2.4
     */
    suspend fun getHighRiskPatients(): Result<List<HealthRecord>>
    
    /**
     * Observes high-risk patients for reactive UI updates
     * Requirements: 2.4
     */
    fun observeHighRiskPatients(): Flow<List<HealthRecord>>
    
    /**
     * Gets patients requiring follow-up
     * Requirements: 2.2
     */
    suspend fun getPatientsRequiringFollowUp(): Result<List<HealthRecord>>
    
    /**
     * Gets overdue follow-up appointments
     * Requirements: 2.2
     */
    suspend fun getOverdueFollowUps(): Result<List<HealthRecord>>
    
    /**
     * Searches health records by symptoms, diagnosis, or treatment
     * Requirements: 2.2
     */
    suspend fun searchHealthRecords(query: String): Result<List<HealthRecord>>
    
    /**
     * Gets health records within a date range
     * Requirements: 2.2
     */
    suspend fun getHealthRecordsByDateRange(
        startDate: Timestamp,
        endDate: Timestamp,
        patientId: String? = null
    ): Result<List<HealthRecord>>
    
    /**
     * Gets health records by specific symptoms
     * Requirements: 2.2
     */
    suspend fun getRecordsBySymptom(symptom: String, sinceDate: Timestamp? = null): Result<List<HealthRecord>>
    
    /**
     * Gets patients with abnormal vital signs
     * Requirements: 2.4
     */
    suspend fun getPatientsWithAbnormalVitals(): Result<List<HealthRecord>>
    
    /**
     * Gets patients with high blood pressure
     * Requirements: 2.4
     */
    suspend fun getPatientsWithHighBloodPressure(): Result<List<HealthRecord>>
    
    /**
     * Gets patients with high blood sugar
     * Requirements: 2.4
     */
    suspend fun getPatientsWithHighBloodSugar(): Result<List<HealthRecord>>
    
    /**
     * Gets patients with fever
     * Requirements: 2.4
     */
    suspend fun getPatientsWithFever(): Result<List<HealthRecord>>
    
    /**
     * Validates vital signs against medical normal ranges
     * Returns validation result with flagged abnormal values
     * Requirements: 2.4
     */
    suspend fun validateVitalSigns(vitals: VitalSigns): VitalSignsValidationResult
    
    /**
     * Validates complete health record data
     * Requirements: 2.2, 2.4
     */
    suspend fun validateHealthRecord(record: HealthRecord): ValidationResult
    
    /**
     * Gets emergency medical summary for a patient
     * Requirements: 2.5
     */
    suspend fun getEmergencyMedicalSummary(patientId: String): Result<EmergencyMedicalSummary?>
    
    /**
     * Syncs health record with remote server
     * Requirements: 2.2
     */
    suspend fun syncHealthRecord(recordId: String): Result<HealthRecord>
    
    /**
     * Syncs all pending health record changes
     * Requirements: 2.2
     */
    suspend fun syncAllHealthRecords(): Result<Int>
    
    /**
     * Deletes a health record (soft delete)
     * Requirements: 2.2
     */
    suspend fun deleteHealthRecord(recordId: String): Result<Boolean>
    
    /**
     * Gets health record statistics for analytics
     * Requirements: 2.2
     */
    suspend fun getHealthRecordStatistics(): Result<HealthRecordStatistics>
}

/**
 * Risk factor data class for flagging high-risk patients
 */
data class RiskFactor(
    val type: RiskFactorType,
    val description: String,
    val severity: RiskSeverity,
    val detectedAt: Timestamp = Timestamp.now()
)

/**
 * Vital signs validation result with specific abnormal flags
 */
data class VitalSignsValidationResult(
    val isValid: Boolean,
    val errors: List<String> = emptyList(),
    val abnormalValues: List<AbnormalVitalSign> = emptyList(),
    val criticalValues: List<AbnormalVitalSign> = emptyList(),
    val riskLevel: RiskLevel = RiskLevel.LOW
)

/**
 * Abnormal vital sign information
 */
data class AbnormalVitalSign(
    val vitalType: VitalType,
    val value: String,
    val normalRange: String,
    val severity: AbnormalitySeverity,
    val recommendation: String
)

/**
 * Health record statistics for analytics
 */
data class HealthRecordStatistics(
    val totalRecords: Int,
    val recordsThisMonth: Int,
    val highRiskPatients: Int,
    val pendingFollowUps: Int,
    val riskLevelDistribution: Map<RiskLevel, Int>,
    val commonSymptoms: List<SymptomFrequency>,
    val averageVitals: AverageVitals?
)

/**
 * Symptom frequency for analytics
 */
data class SymptomFrequency(
    val symptom: String,
    val count: Int,
    val percentage: Double
)

/**
 * Average vital signs for analytics
 */
data class AverageVitals(
    val averageBloodPressure: String?,
    val averageHeartRate: Double?,
    val averageTemperature: Double?,
    val averageWeight: Double?,
    val averageBloodSugar: Double?
)

// Enums for health records service

enum class RiskFactorType {
    VITAL_SIGNS_ABNORMAL,
    CHRONIC_CONDITION,
    MEDICATION_INTERACTION,
    SYMPTOM_SEVERITY,
    FAMILY_HISTORY,
    LIFESTYLE_FACTOR,
    AGE_RELATED,
    PREGNANCY_RELATED
}

enum class RiskSeverity {
    LOW,
    MODERATE,
    HIGH,
    CRITICAL
}

enum class VitalType {
    BLOOD_PRESSURE,
    HEART_RATE,
    TEMPERATURE,
    WEIGHT,
    HEIGHT,
    BLOOD_SUGAR,
    OXYGEN_SATURATION,
    RESPIRATORY_RATE
}

enum class AbnormalitySeverity {
    MILD,
    MODERATE,
    SEVERE,
    CRITICAL
}