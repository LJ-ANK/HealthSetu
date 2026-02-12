package com.example.healthsetu.data.local.dao

import androidx.room.*
import kotlinx.coroutines.flow.Flow
import com.example.healthsetu.data.local.entities.VaccinationRecordEntity

/**
 * Data Access Object for VaccinationRecord entities
 * Manages vaccination schedules, records, and reminders
 */
@Dao
interface VaccinationRecordDao {
    
    // Basic CRUD Operations
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVaccinationRecord(record: VaccinationRecordEntity): Long
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVaccinationRecords(records: List<VaccinationRecordEntity>): List<Long>
    
    @Update
    suspend fun updateVaccinationRecord(record: VaccinationRecordEntity): Int
    
    @Delete
    suspend fun deleteVaccinationRecord(record: VaccinationRecordEntity): Int
    
    @Query("DELETE FROM vaccination_records WHERE recordId = :recordId")
    suspend fun deleteVaccinationRecordById(recordId: String): Int
    
    // Soft delete
    @Query("UPDATE vaccination_records SET is_deleted = 1, needs_sync = 1, updated_at = :timestamp WHERE recordId = :recordId")
    suspend fun softDeleteVaccinationRecord(recordId: String, timestamp: Long): Int
    
    // Query Operations
    @Query("SELECT * FROM vaccination_records WHERE recordId = :recordId AND is_deleted = 0")
    suspend fun getVaccinationRecordById(recordId: String): VaccinationRecordEntity?
    
    @Query("SELECT * FROM vaccination_records WHERE recordId = :recordId AND is_deleted = 0")
    fun getVaccinationRecordByIdFlow(recordId: String): Flow<VaccinationRecordEntity?>
    
    @Query("SELECT * FROM vaccination_records WHERE patient_id = :patientId AND is_deleted = 0 ORDER BY due_date ASC")
    suspend fun getVaccinationRecordsByPatientId(patientId: String): List<VaccinationRecordEntity>
    
    @Query("SELECT * FROM vaccination_records WHERE patient_id = :patientId AND is_deleted = 0 ORDER BY due_date ASC")
    fun getVaccinationRecordsByPatientIdFlow(patientId: String): Flow<List<VaccinationRecordEntity>>
    
    @Query("SELECT * FROM vaccination_records WHERE is_deleted = 0 ORDER BY due_date ASC")
    suspend fun getAllVaccinationRecords(): List<VaccinationRecordEntity>
    
    @Query("SELECT * FROM vaccination_records WHERE administered_by = :healthWorkerId AND is_deleted = 0 ORDER BY vaccination_date DESC")
    suspend fun getVaccinationRecordsByHealthWorker(healthWorkerId: String): List<VaccinationRecordEntity>
    
    // Vaccine-specific queries
    @Query("SELECT * FROM vaccination_records WHERE vaccine_name = :vaccineName AND is_deleted = 0 ORDER BY due_date ASC")
    suspend fun getVaccinationRecordsByVaccine(vaccineName: String): List<VaccinationRecordEntity>
    
    @Query("""
        SELECT * FROM vaccination_records 
        WHERE patient_id = :patientId 
        AND vaccine_name = :vaccineName 
        AND is_deleted = 0 
        ORDER BY dose_number ASC
    """)
    suspend fun getVaccinationRecordsByPatientAndVaccine(patientId: String, vaccineName: String): List<VaccinationRecordEntity>
    
    @Query("""
        SELECT * FROM vaccination_records 
        WHERE patient_id = :patientId 
        AND vaccine_name = :vaccineName 
        AND dose_number = :doseNumber 
        AND is_deleted = 0
    """)
    suspend fun getSpecificVaccinationRecord(patientId: String, vaccineName: String, doseNumber: Int): VaccinationRecordEntity?
    
    // Status-based queries
    @Query("SELECT * FROM vaccination_records WHERE status = :status AND is_deleted = 0 ORDER BY due_date ASC")
    suspend fun getVaccinationRecordsByStatus(status: String): List<VaccinationRecordEntity>
    
    @Query("SELECT * FROM vaccination_records WHERE status = :status AND is_deleted = 0 ORDER BY due_date ASC")
    fun getVaccinationRecordsByStatusFlow(status: String): Flow<List<VaccinationRecordEntity>>
    
    @Query("SELECT * FROM vaccination_records WHERE status = 'SCHEDULED' AND is_deleted = 0 ORDER BY due_date ASC")
    suspend fun getScheduledVaccinations(): List<VaccinationRecordEntity>
    
    @Query("SELECT * FROM vaccination_records WHERE status = 'SCHEDULED' AND is_deleted = 0 ORDER BY due_date ASC")
    fun getScheduledVaccinationsFlow(): Flow<List<VaccinationRecordEntity>>
    
    @Query("SELECT * FROM vaccination_records WHERE status = 'GIVEN' AND is_deleted = 0 ORDER BY vaccination_date DESC")
    suspend fun getCompletedVaccinations(): List<VaccinationRecordEntity>
    
    @Query("SELECT * FROM vaccination_records WHERE status = 'MISSED' AND is_deleted = 0 ORDER BY due_date ASC")
    suspend fun getMissedVaccinations(): List<VaccinationRecordEntity>
    
    // Due date queries
    @Query("""
        SELECT * FROM vaccination_records 
        WHERE status = 'SCHEDULED' 
        AND due_date <= :currentTimestamp 
        AND is_deleted = 0 
        ORDER BY due_date ASC
    """)
    suspend fun getOverdueVaccinations(currentTimestamp: Long): List<VaccinationRecordEntity>
    
    @Query("""
        SELECT * FROM vaccination_records 
        WHERE status = 'SCHEDULED' 
        AND due_date <= :currentTimestamp 
        AND is_deleted = 0 
        ORDER BY due_date ASC
    """)
    fun getOverdueVaccinationsFlow(currentTimestamp: Long): Flow<List<VaccinationRecordEntity>>
    
    @Query("""
        SELECT * FROM vaccination_records 
        WHERE status = 'SCHEDULED' 
        AND due_date BETWEEN :startDate AND :endDate 
        AND is_deleted = 0 
        ORDER BY due_date ASC
    """)
    suspend fun getVaccinationsDueInRange(startDate: Long, endDate: Long): List<VaccinationRecordEntity>
    
    @Query("""
        SELECT * FROM vaccination_records 
        WHERE patient_id = :patientId 
        AND status = 'SCHEDULED' 
        AND due_date <= :withinDays 
        AND is_deleted = 0 
        ORDER BY due_date ASC
    """)
    suspend fun getUpcomingVaccinationsForPatient(patientId: String, withinDays: Long): List<VaccinationRecordEntity>
    
    // Reminder queries
    @Query("""
        SELECT * FROM vaccination_records 
        WHERE status = 'SCHEDULED' 
        AND reminder_sent = 0 
        AND due_date <= :reminderThreshold 
        AND is_deleted = 0 
        ORDER BY due_date ASC
    """)
    suspend fun getVaccinationsNeedingReminders(reminderThreshold: Long): List<VaccinationRecordEntity>
    
    @Query("UPDATE vaccination_records SET reminder_sent = 1, reminder_date = :reminderDate WHERE recordId = :recordId")
    suspend fun markReminderSent(recordId: String, reminderDate: Long): Int
    
    // Vaccination administration
    @Query("""
        UPDATE vaccination_records 
        SET status = 'GIVEN', 
            vaccination_date = :vaccinationDate, 
            administered_by = :healthWorkerId,
            batch_number = :batchNumber,
            manufacturer = :manufacturer,
            site_of_injection = :siteOfInjection,
            notes = :notes,
            needs_sync = 1,
            updated_at = :timestamp
        WHERE recordId = :recordId
    """)
    suspend fun recordVaccinationGiven(
        recordId: String,
        vaccinationDate: Long,
        healthWorkerId: String,
        batchNumber: String?,
        manufacturer: String?,
        siteOfInjection: String?,
        notes: String?,
        timestamp: Long
    ): Int
    
    @Query("""
        UPDATE vaccination_records 
        SET status = 'MISSED', 
            notes = :notes,
            needs_sync = 1,
            updated_at = :timestamp
        WHERE recordId = :recordId
    """)
    suspend fun markVaccinationMissed(recordId: String, notes: String?, timestamp: Long): Int
    
    // Coverage and statistics queries
    @Query("""
        SELECT COUNT(*) FROM vaccination_records 
        WHERE vaccine_name = :vaccineName 
        AND status = 'GIVEN' 
        AND is_deleted = 0
    """)
    suspend fun getVaccinationCoverageCount(vaccineName: String): Int
    
    @Query("""
        SELECT COUNT(*) FROM vaccination_records 
        WHERE vaccine_name = :vaccineName 
        AND is_deleted = 0
    """)
    suspend fun getTotalVaccinationScheduleCount(vaccineName: String): Int
    
    @Query("""
        SELECT vaccine_name, 
               COUNT(CASE WHEN status = 'GIVEN' THEN 1 END) as given_count,
               COUNT(*) as total_count
        FROM vaccination_records 
        WHERE is_deleted = 0 
        GROUP BY vaccine_name
    """)
    suspend fun getVaccinationCoverageByVaccine(): List<VaccinationCoverage>
    
    @Query("""
        SELECT COUNT(*) FROM vaccination_records 
        WHERE patient_id = :patientId 
        AND status = 'GIVEN' 
        AND is_deleted = 0
    """)
    suspend fun getCompletedVaccinationCountForPatient(patientId: String): Int
    
    @Query("""
        SELECT COUNT(*) FROM vaccination_records 
        WHERE patient_id = :patientId 
        AND status = 'MISSED' 
        AND is_deleted = 0
    """)
    suspend fun getMissedVaccinationCountForPatient(patientId: String): Int
    
    // Age-based vaccination queries
    @Query("""
        SELECT vr.* FROM vaccination_records vr
        INNER JOIN villagers v ON vr.patient_id = v.id
        WHERE v.age BETWEEN :minAge AND :maxAge
        AND vr.is_deleted = 0
        ORDER BY vr.due_date ASC
    """)
    suspend fun getVaccinationRecordsByAgeGroup(minAge: Int, maxAge: Int): List<VaccinationRecordEntity>
    
    // Batch and campaign queries
    @Query("SELECT * FROM vaccination_records WHERE vaccine_type = :vaccineType AND is_deleted = 0 ORDER BY due_date ASC")
    suspend fun getVaccinationRecordsByType(vaccineType: String): List<VaccinationRecordEntity>
    
    @Query("SELECT * FROM vaccination_records WHERE batch_number = :batchNumber AND is_deleted = 0 ORDER BY vaccination_date DESC")
    suspend fun getVaccinationRecordsByBatch(batchNumber: String): List<VaccinationRecordEntity>
    
    // Adverse events tracking
    @Query("SELECT * FROM vaccination_records WHERE adverse_events IS NOT NULL AND is_deleted = 0 ORDER BY vaccination_date DESC")
    suspend fun getVaccinationRecordsWithAdverseEvents(): List<VaccinationRecordEntity>
    
    @Query("UPDATE vaccination_records SET adverse_events = :adverseEvents, needs_sync = 1, updated_at = :timestamp WHERE recordId = :recordId")
    suspend fun recordAdverseEvents(recordId: String, adverseEvents: String, timestamp: Long): Int
    
    // Sync Operations
    @Query("SELECT * FROM vaccination_records WHERE needs_sync = 1 ORDER BY updated_at ASC")
    suspend fun getVaccinationRecordsNeedingSync(): List<VaccinationRecordEntity>
    
    @Query("UPDATE vaccination_records SET needs_sync = 0 WHERE recordId = :recordId")
    suspend fun markVaccinationRecordSynced(recordId: String): Int
    
    @Query("UPDATE vaccination_records SET needs_sync = 1, updated_at = :timestamp WHERE recordId = :recordId")
    suspend fun markVaccinationRecordForSync(recordId: String, timestamp: Long): Int
    
    @Query("UPDATE vaccination_records SET sync_version = :version WHERE recordId = :recordId")
    suspend fun updateSyncVersion(recordId: String, version: Int): Int
    
    // Cleanup operations
    @Query("DELETE FROM vaccination_records WHERE is_deleted = 1 AND updated_at < :cutoffTimestamp")
    suspend fun cleanupDeletedVaccinationRecords(cutoffTimestamp: Long): Int
}

/**
 * Data class for vaccination coverage query results
 */
data class VaccinationCoverage(
    val vaccine_name: String,
    val given_count: Int,
    val total_count: Int
)