package com.example.healthsetu.data.local.dao

import androidx.room.*
import kotlinx.coroutines.flow.Flow
import com.example.healthsetu.data.local.entities.MedicalHistoryEntity

/**
 * Data Access Object for MedicalHistory entities
 * Provides methods for CRUD operations and medical history queries
 */
@Dao
interface MedicalHistoryDao {
    
    // Basic CRUD Operations
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMedicalHistory(entry: MedicalHistoryEntity): Long
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMedicalHistories(entries: List<MedicalHistoryEntity>): List<Long>
    
    @Update
    suspend fun updateMedicalHistory(entry: MedicalHistoryEntity): Int
    
    @Delete
    suspend fun deleteMedicalHistory(entry: MedicalHistoryEntity): Int
    
    @Query("DELETE FROM medical_history WHERE entryId = :entryId")
    suspend fun deleteMedicalHistoryById(entryId: String): Int
    
    // Soft delete
    @Query("UPDATE medical_history SET is_deleted = 1, needs_sync = 1, updated_at = :timestamp WHERE entryId = :entryId")
    suspend fun softDeleteMedicalHistory(entryId: String, timestamp: Long): Int
    
    // Query Operations
    @Query("SELECT * FROM medical_history WHERE entryId = :entryId AND is_deleted = 0")
    suspend fun getMedicalHistoryById(entryId: String): MedicalHistoryEntity?
    
    @Query("SELECT * FROM medical_history WHERE entryId = :entryId AND is_deleted = 0")
    fun getMedicalHistoryByIdFlow(entryId: String): Flow<MedicalHistoryEntity?>
    
    @Query("SELECT * FROM medical_history WHERE patient_id = :patientId AND is_deleted = 0 ORDER BY entry_date DESC")
    suspend fun getMedicalHistoryByPatientId(patientId: String): List<MedicalHistoryEntity>
    
    @Query("SELECT * FROM medical_history WHERE patient_id = :patientId AND is_deleted = 0 ORDER BY entry_date DESC")
    fun getMedicalHistoryByPatientIdFlow(patientId: String): Flow<List<MedicalHistoryEntity>>
    
    // Condition-based queries
    @Query("SELECT * FROM medical_history WHERE condition LIKE '%' || :condition || '%' AND is_deleted = 0 ORDER BY entry_date DESC")
    suspend fun getMedicalHistoryByCondition(condition: String): List<MedicalHistoryEntity>
    
    @Query("SELECT * FROM medical_history WHERE is_chronic_condition = 1 AND is_deleted = 0 ORDER BY entry_date DESC")
    suspend fun getChronicConditions(): List<MedicalHistoryEntity>
    
    @Query("SELECT * FROM medical_history WHERE is_chronic_condition = 1 AND is_deleted = 0 ORDER BY entry_date DESC")
    fun getChronicConditionsFlow(): Flow<List<MedicalHistoryEntity>>
    
    @Query("SELECT * FROM medical_history WHERE patient_id = :patientId AND is_chronic_condition = 1 AND is_deleted = 0 ORDER BY entry_date DESC")
    suspend fun getPatientChronicConditions(patientId: String): List<MedicalHistoryEntity>
    
    // Outcome-based queries
    @Query("SELECT * FROM medical_history WHERE outcome = :outcome AND is_deleted = 0 ORDER BY entry_date DESC")
    suspend fun getMedicalHistoryByOutcome(outcome: String): List<MedicalHistoryEntity>
    
    @Query("SELECT * FROM medical_history WHERE outcome IN ('ONGOING', 'WORSENED') AND is_deleted = 0 ORDER BY entry_date DESC")
    suspend fun getActiveMedicalConditions(): List<MedicalHistoryEntity>
    
    @Query("SELECT * FROM medical_history WHERE outcome IN ('ONGOING', 'WORSENED') AND is_deleted = 0 ORDER BY entry_date DESC")
    fun getActiveMedicalConditionsFlow(): Flow<List<MedicalHistoryEntity>>
    
    // Date range queries
    @Query("""
        SELECT * FROM medical_history 
        WHERE entry_date BETWEEN :startDate AND :endDate 
        AND is_deleted = 0 
        ORDER BY entry_date DESC
    """)
    suspend fun getMedicalHistoryByDateRange(startDate: Long, endDate: Long): List<MedicalHistoryEntity>
    
    @Query("""
        SELECT * FROM medical_history 
        WHERE patient_id = :patientId 
        AND entry_date BETWEEN :startDate AND :endDate 
        AND is_deleted = 0 
        ORDER BY entry_date DESC
    """)
    suspend fun getPatientMedicalHistoryByDateRange(patientId: String, startDate: Long, endDate: Long): List<MedicalHistoryEntity>
    
    // Recent entries
    @Query("SELECT * FROM medical_history WHERE is_deleted = 0 ORDER BY entry_date DESC LIMIT :limit")
    suspend fun getRecentMedicalHistory(limit: Int = 50): List<MedicalHistoryEntity>
    
    @Query("SELECT * FROM medical_history WHERE is_deleted = 0 ORDER BY entry_date DESC LIMIT :limit")
    fun getRecentMedicalHistoryFlow(limit: Int = 50): Flow<List<MedicalHistoryEntity>>
    
    // Doctor and hospital queries
    @Query("SELECT * FROM medical_history WHERE doctor LIKE '%' || :doctorName || '%' AND is_deleted = 0 ORDER BY entry_date DESC")
    suspend fun getMedicalHistoryByDoctor(doctorName: String): List<MedicalHistoryEntity>
    
    @Query("SELECT * FROM medical_history WHERE hospital LIKE '%' || :hospitalName || '%' AND is_deleted = 0 ORDER BY entry_date DESC")
    suspend fun getMedicalHistoryByHospital(hospitalName: String): List<MedicalHistoryEntity>
    
    // Search queries
    @Query("""
        SELECT * FROM medical_history 
        WHERE (condition LIKE '%' || :searchTerm || '%' 
        OR treatment LIKE '%' || :searchTerm || '%' 
        OR doctor LIKE '%' || :searchTerm || '%' 
        OR hospital LIKE '%' || :searchTerm || '%' 
        OR notes LIKE '%' || :searchTerm || '%') 
        AND is_deleted = 0 
        ORDER BY entry_date DESC
    """)
    suspend fun searchMedicalHistory(searchTerm: String): List<MedicalHistoryEntity>
    
    // Sync Operations
    @Query("SELECT * FROM medical_history WHERE needs_sync = 1 ORDER BY updated_at ASC")
    suspend fun getMedicalHistoryNeedingSync(): List<MedicalHistoryEntity>
    
    @Query("UPDATE medical_history SET needs_sync = 0, last_modified = :timestamp WHERE entryId = :entryId")
    suspend fun markMedicalHistorySynced(entryId: String, timestamp: Long): Int
    
    @Query("UPDATE medical_history SET needs_sync = 1, updated_at = :timestamp WHERE entryId = :entryId")
    suspend fun markMedicalHistoryForSync(entryId: String, timestamp: Long): Int
    
    @Query("UPDATE medical_history SET sync_version = :version WHERE entryId = :entryId")
    suspend fun updateSyncVersion(entryId: String, version: Int): Int
    
    // Statistics and Analytics
    @Query("SELECT COUNT(*) FROM medical_history WHERE is_deleted = 0")
    suspend fun getTotalMedicalHistoryCount(): Int
    
    @Query("SELECT COUNT(*) FROM medical_history WHERE patient_id = :patientId AND is_deleted = 0")
    suspend fun getMedicalHistoryCountByPatient(patientId: String): Int
    
    @Query("SELECT COUNT(*) FROM medical_history WHERE is_chronic_condition = 1 AND is_deleted = 0")
    suspend fun getChronicConditionCount(): Int
    
    @Query("""
        SELECT outcome, COUNT(*) as count 
        FROM medical_history 
        WHERE is_deleted = 0 
        GROUP BY outcome
    """)
    suspend fun getOutcomeDistribution(): List<OutcomeCount>
    
    @Query("""
        SELECT COUNT(*) FROM medical_history 
        WHERE entry_date >= :sinceTimestamp 
        AND is_deleted = 0
    """)
    suspend fun getMedicalHistoryCountSince(sinceTimestamp: Long): Int
    
    // Cleanup operations
    @Query("DELETE FROM medical_history WHERE is_deleted = 1 AND updated_at < :cutoffTimestamp")
    suspend fun cleanupDeletedMedicalHistory(cutoffTimestamp: Long): Int
}

/**
 * Data class for outcome distribution query results
 */
data class OutcomeCount(
    val outcome: String,
    val count: Int
)