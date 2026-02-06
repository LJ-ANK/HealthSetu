package com.example.healthsetu.data.repository

import kotlinx.coroutines.flow.Flow
import com.example.healthsetu.data.local.entities.HealthRecordEntity

/**
 * Repository interface for HealthRecord data access
 * Provides offline-first data access with medical data caching and analytics
 */
interface HealthRecordRepository {
    
    // Basic CRUD Operations
    suspend fun insertHealthRecord(record: HealthRecordEntity): Result<String>
    suspend fun updateHealthRecord(record: HealthRecordEntity): Result<Unit>
    suspend fun deleteHealthRecord(recordId: String): Result<Unit>
    suspend fun getHealthRecordById(recordId: String): Result<HealthRecordEntity?>
    
    // Flow-based operations for reactive UI
    fun getHealthRecordByIdFlow(recordId: String): Flow<HealthRecordEntity?>
    fun getHealthRecordsByPatientIdFlow(patientId: String): Flow<List<HealthRecordEntity>>
    fun getRecentHealthRecordsFlow(limit: Int = 50): Flow<List<HealthRecordEntity>>
    fun getHighRiskHealthRecordsFlow(): Flow<List<HealthRecordEntity>>
    
    // Patient-specific queries
    suspend fun getHealthRecordsByPatientId(patientId: String): Result<List<HealthRecordEntity>>
    suspend fun getLatestHealthRecordForPatient(patientId: String): Result<HealthRecordEntity?>
    suspend fun getPatientHealthRecordsByDateRange(
        patientId: String, 
        startDate: Long, 
        endDate: Long
    ): Result<List<HealthRecordEntity>>
    
    // Health worker queries
    suspend fun getHealthRecordsByHealthWorker(healthWorkerId: String): Result<List<HealthRecordEntity>>
    fun getHealthRecordsByHealthWorkerFlow(healthWorkerId: String): Flow<List<HealthRecordEntity>>
    
    // Risk-based queries
    suspend fun getHealthRecordsByRiskLevel(riskLevel: String): Result<List<HealthRecordEntity>>
    suspend fun getHighRiskHealthRecords(): Result<List<HealthRecordEntity>>
    suspend fun getCriticalPatients(): Result<List<HealthRecordEntity>>
    
    // Follow-up management
    suspend fun getRecordsRequiringFollowUp(): Result<List<HealthRecordEntity>>
    fun getRecordsRequiringFollowUpFlow(): Flow<List<HealthRecordEntity>>
    suspend fun getOverdueFollowUps(): Result<List<HealthRecordEntity>>
    
    // Vital signs analysis
    suspend fun getRecordsWithAbnormalVitals(): Result<List<HealthRecordEntity>>
    suspend fun getRecordsWithHighBloodPressure(): Result<List<HealthRecordEntity>>
    suspend fun getRecordsWithHighBloodSugar(): Result<List<HealthRecordEntity>>
    suspend fun getRecordsWithFever(): Result<List<HealthRecordEntity>>
    
    // Symptom-based queries for outbreak detection
    suspend fun getRecordsBySymptom(symptom: String): Result<List<HealthRecordEntity>>
    suspend fun getRecentRecordsBySymptom(symptom: String, daysSince: Int = 7): Result<List<HealthRecordEntity>>
    suspend fun getSymptomClusters(symptoms: List<String>, daysSince: Int = 7): Result<List<SymptomCluster>>
    
    // Date range queries
    suspend fun getHealthRecordsByDateRange(startDate: Long, endDate: Long): Result<List<HealthRecordEntity>>
    suspend fun getRecentHealthRecords(limit: Int = 50): Result<List<HealthRecordEntity>>
    
    // Analytics and statistics
    suspend fun getTotalHealthRecordCount(): Result<Int>
    suspend fun getHealthRecordCountByWorker(healthWorkerId: String): Result<Int>
    suspend fun getHealthRecordCountByPatient(patientId: String): Result<Int>
    suspend fun getRiskLevelDistribution(): Result<Map<String, Int>>
    suspend fun getHealthTrends(daysSince: Int = 30): Result<HealthTrends>
    
    // Search and filtering
    suspend fun searchHealthRecords(query: String): Result<List<HealthRecordEntity>>
    suspend fun filterHealthRecords(filter: HealthRecordFilter): Result<List<HealthRecordEntity>>
    
    // Sync operations
    suspend fun getHealthRecordsNeedingSync(): Result<List<HealthRecordEntity>>
    suspend fun markHealthRecordSynced(recordId: String): Result<Unit>
    suspend fun markHealthRecordForSync(recordId: String): Result<Unit>
    
    // Cache management
    suspend fun refreshPatientCache(patientId: String): Result<Unit>
    suspend fun clearExpiredCache(): Result<Unit>
    suspend fun preloadEssentialRecords(): Result<Unit>
    suspend fun getCacheStatus(): Result<HealthRecordCacheStatus>
}

/**
 * Data class for symptom clustering analysis
 */
data class SymptomCluster(
    val symptom: String,
    val patientCount: Int,
    val recordCount: Int,
    val geographicArea: String,
    val timeRange: Pair<Long, Long>,
    val riskLevel: String
)

/**
 * Data class for health trends analysis
 */
data class HealthTrends(
    val totalRecords: Int,
    val highRiskPercentage: Double,
    val commonSymptoms: List<Pair<String, Int>>,
    val averageVitals: VitalSignsAverage,
    val followUpCompliance: Double,
    val trendPeriod: Pair<Long, Long>
)

/**
 * Data class for vital signs averages
 */
data class VitalSignsAverage(
    val avgSystolicBP: Double?,
    val avgDiastolicBP: Double?,
    val avgHeartRate: Double?,
    val avgTemperature: Double?,
    val avgWeight: Double?,
    val avgBloodSugar: Double?
)

/**
 * Data class for health record filtering
 */
data class HealthRecordFilter(
    val patientId: String? = null,
    val healthWorkerId: String? = null,
    val riskLevels: List<String>? = null,
    val symptoms: List<String>? = null,
    val dateRange: Pair<Long, Long>? = null,
    val followUpRequired: Boolean? = null,
    val hasAbnormalVitals: Boolean? = null
)

/**
 * Data class representing health record cache status
 */
data class HealthRecordCacheStatus(
    val totalCachedRecords: Int,
    val recentRecordsCount: Int,
    val highRiskRecordsCount: Int,
    val lastRefreshTimestamp: Long,
    val expiredEntries: Int,
    val pendingSyncCount: Int
)