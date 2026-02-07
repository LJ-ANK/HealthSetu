package com.example.healthsetu.data.local.dao

import androidx.room.*
import kotlinx.coroutines.flow.Flow
import com.example.healthsetu.data.local.entities.HealthRecordEntity

/**
 * Data Access Object for HealthRecord entities
 * Provides methods for CRUD operations and medical queries
 */
@Dao
interface HealthRecordDao {
    
    // Basic CRUD Operations
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHealthRecord(record: HealthRecordEntity): Long
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHealthRecords(records: List<HealthRecordEntity>): List<Long>
    
    @Update
    suspend fun updateHealthRecord(record: HealthRecordEntity): Int
    
    @Delete
    suspend fun deleteHealthRecord(record: HealthRecordEntity): Int
    
    @Query("DELETE FROM health_records WHERE recordId = :recordId")
    suspend fun deleteHealthRecordById(recordId: String): Int
    
    // Soft delete
    @Query("UPDATE health_records SET is_deleted = 1, needs_sync = 1, updated_at = :timestamp WHERE recordId = :recordId")
    suspend fun softDeleteHealthRecord(recordId: String, timestamp: Long): Int
    
    // Query Operations
    @Query("SELECT * FROM health_records WHERE recordId = :recordId AND is_deleted = 0")
    suspend fun getHealthRecordById(recordId: String): HealthRecordEntity?
    
    @Query("SELECT * FROM health_records WHERE recordId = :recordId AND is_deleted = 0")
    fun getHealthRecordByIdFlow(recordId: String): Flow<HealthRecordEntity?>
    
    @Query("SELECT * FROM health_records WHERE patient_id = :patientId AND is_deleted = 0 ORDER BY visit_date DESC")
    suspend fun getHealthRecordsByPatientId(patientId: String): List<HealthRecordEntity>
    
    @Query("SELECT * FROM health_records WHERE patient_id = :patientId AND is_deleted = 0 ORDER BY visit_date DESC LIMIT 1")
    suspend fun getLatestRecordForPatient(patientId: String): HealthRecordEntity?
    
    @Query("SELECT * FROM health_records WHERE patient_id = :patientId AND is_deleted = 0 ORDER BY visit_date DESC")
    fun getHealthRecordsByPatientIdFlow(patientId: String): Flow<List<HealthRecordEntity>>
    
    @Query("SELECT * FROM health_records WHERE health_worker_id = :healthWorkerId AND is_deleted = 0 ORDER BY visit_date DESC")
    suspend fun getHealthRecordsByHealthWorker(healthWorkerId: String): List<HealthRecordEntity>
    
    @Query("SELECT * FROM health_records WHERE health_worker_id = :healthWorkerId AND is_deleted = 0 ORDER BY visit_date DESC")
    fun getHealthRecordsByHealthWorkerFlow(healthWorkerId: String): Flow<List<HealthRecordEntity>>
    
    // Recent records
    @Query("SELECT * FROM health_records WHERE is_deleted = 0 ORDER BY visit_date DESC LIMIT :limit")
    suspend fun getRecentHealthRecords(limit: Int = 50): List<HealthRecordEntity>
    
    @Query("SELECT * FROM health_records WHERE is_deleted = 0 ORDER BY visit_date DESC LIMIT :limit")
    fun getRecentHealthRecordsFlow(limit: Int = 50): Flow<List<HealthRecordEntity>>
    
    // Latest record for each patient
    @Query("""
        SELECT * FROM health_records hr1
        WHERE hr1.visit_date = (
            SELECT MAX(hr2.visit_date) 
            FROM health_records hr2 
            WHERE hr2.patient_id = hr1.patient_id 
            AND hr2.is_deleted = 0
        )
        AND hr1.is_deleted = 0
        ORDER BY hr1.visit_date DESC
    """)
    suspend fun getLatestHealthRecordPerPatient(): List<HealthRecordEntity>
    
    // Risk-based queries
    @Query("SELECT * FROM health_records WHERE risk_level = :riskLevel AND is_deleted = 0 ORDER BY visit_date DESC")
    suspend fun getHealthRecordsByRiskLevel(riskLevel: String): List<HealthRecordEntity>
    
    @Query("SELECT * FROM health_records WHERE risk_level IN ('HIGH', 'CRITICAL') AND is_deleted = 0 ORDER BY visit_date DESC")
    suspend fun getHighRiskHealthRecords(): List<HealthRecordEntity>
    
    @Query("SELECT * FROM health_records WHERE risk_level IN ('HIGH', 'CRITICAL') AND is_deleted = 0 ORDER BY visit_date DESC")
    fun getHighRiskHealthRecordsFlow(): Flow<List<HealthRecordEntity>>
    
    // Follow-up queries
    @Query("SELECT * FROM health_records WHERE follow_up_required = 1 AND is_deleted = 0 ORDER BY follow_up_date ASC")
    suspend fun getRecordsRequiringFollowUp(): List<HealthRecordEntity>
    
    @Query("SELECT * FROM health_records WHERE follow_up_required = 1 AND is_deleted = 0 ORDER BY follow_up_date ASC")
    fun getRecordsRequiringFollowUpFlow(): Flow<List<HealthRecordEntity>>
    
    @Query("""
        SELECT * FROM health_records 
        WHERE follow_up_required = 1 
        AND follow_up_date <= :currentTimestamp 
        AND is_deleted = 0 
        ORDER BY follow_up_date ASC
    """)
    suspend fun getOverdueFollowUps(currentTimestamp: Long): List<HealthRecordEntity>
    
    // Vital signs queries
    @Query("""
        SELECT * FROM health_records 
        WHERE (systolic_bp > :maxSystolic OR diastolic_bp > :maxDiastolic)
        AND is_deleted = 0 
        ORDER BY visit_date DESC
    """)
    suspend fun getRecordsWithHighBloodPressure(maxSystolic: Int = 140, maxDiastolic: Int = 90): List<HealthRecordEntity>
    
    @Query("""
        SELECT * FROM health_records 
        WHERE blood_sugar > :maxBloodSugar 
        AND is_deleted = 0 
        ORDER BY visit_date DESC
    """)
    suspend fun getRecordsWithHighBloodSugar(maxBloodSugar: Double = 140.0): List<HealthRecordEntity>
    
    @Query("""
        SELECT * FROM health_records 
        WHERE temperature > :maxTemperature 
        AND is_deleted = 0 
        ORDER BY visit_date DESC
    """)
    suspend fun getRecordsWithFever(maxTemperature: Double = 100.4): List<HealthRecordEntity>
    
    // Date range queries
    @Query("""
        SELECT * FROM health_records 
        WHERE visit_date BETWEEN :startDate AND :endDate 
        AND is_deleted = 0 
        ORDER BY visit_date DESC
    """)
    suspend fun getHealthRecordsByDateRange(startDate: Long, endDate: Long): List<HealthRecordEntity>
    
    @Query("""
        SELECT * FROM health_records 
        WHERE patient_id = :patientId 
        AND visit_date BETWEEN :startDate AND :endDate 
        AND is_deleted = 0 
        ORDER BY visit_date DESC
    """)
    suspend fun getPatientHealthRecordsByDateRange(patientId: String, startDate: Long, endDate: Long): List<HealthRecordEntity>
    
    // Symptom-based queries
    @Query("""
        SELECT * FROM health_records 
        WHERE symptoms LIKE '%' || :symptom || '%' 
        AND is_deleted = 0 
        ORDER BY visit_date DESC
    """)
    suspend fun getRecordsBySymptom(symptom: String): List<HealthRecordEntity>
    
    @Query("""
        SELECT * FROM health_records 
        WHERE symptoms LIKE '%' || :symptom || '%' 
        AND visit_date >= :sinceTimestamp 
        AND is_deleted = 0 
        ORDER BY visit_date DESC
    """)
    suspend fun getRecentRecordsBySymptom(symptom: String, sinceTimestamp: Long): List<HealthRecordEntity>
    
    // Sync Operations
    @Query("SELECT * FROM health_records WHERE needs_sync = 1 ORDER BY updated_at ASC")
    suspend fun getHealthRecordsNeedingSync(): List<HealthRecordEntity>
    
    @Query("UPDATE health_records SET needs_sync = 0, last_modified = :timestamp WHERE recordId = :recordId")
    suspend fun markHealthRecordSynced(recordId: String, timestamp: Long): Int
    
    @Query("UPDATE health_records SET needs_sync = 1, updated_at = :timestamp WHERE recordId = :recordId")
    suspend fun markHealthRecordForSync(recordId: String, timestamp: Long): Int
    
    @Query("UPDATE health_records SET sync_version = :version WHERE recordId = :recordId")
    suspend fun updateSyncVersion(recordId: String, version: Int): Int
    
    // Statistics and Analytics
    @Query("SELECT COUNT(*) FROM health_records WHERE is_deleted = 0")
    suspend fun getTotalHealthRecordCount(): Int
    
    @Query("SELECT COUNT(*) FROM health_records WHERE health_worker_id = :healthWorkerId AND is_deleted = 0")
    suspend fun getHealthRecordCountByWorker(healthWorkerId: String): Int
    
    @Query("SELECT COUNT(*) FROM health_records WHERE patient_id = :patientId AND is_deleted = 0")
    suspend fun getHealthRecordCountByPatient(patientId: String): Int
    
    @Query("""
        SELECT risk_level, COUNT(*) as count 
        FROM health_records 
        WHERE is_deleted = 0 
        GROUP BY risk_level
    """)
    suspend fun getRiskLevelDistribution(): List<RiskLevelCount>
    
    @Query("""
        SELECT COUNT(*) FROM health_records 
        WHERE visit_date >= :sinceTimestamp 
        AND is_deleted = 0
    """)
    suspend fun getHealthRecordCountSince(sinceTimestamp: Long): Int
    
    // Cleanup operations
    @Query("DELETE FROM health_records WHERE is_deleted = 1 AND updated_at < :cutoffTimestamp")
    suspend fun cleanupDeletedHealthRecords(cutoffTimestamp: Long): Int
}

/**
 * Data class for risk level distribution query results
 */
data class RiskLevelCount(
    val risk_level: String,
    val count: Int
)