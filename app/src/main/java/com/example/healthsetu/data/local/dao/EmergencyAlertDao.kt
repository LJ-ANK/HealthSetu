package com.example.healthsetu.data.local.dao

import androidx.room.*
import kotlinx.coroutines.flow.Flow
import com.example.healthsetu.data.local.entities.EmergencyAlertEntity

/**
 * Data Access Object for EmergencyAlert entities
 * Manages emergency alerts and response tracking
 */
@Dao
interface EmergencyAlertDao {
    
    // Basic CRUD Operations
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEmergencyAlert(alert: EmergencyAlertEntity): Long
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(alert: EmergencyAlertEntity): Long = insertEmergencyAlert(alert)
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEmergencyAlerts(alerts: List<EmergencyAlertEntity>): List<Long>
    
    @Update
    suspend fun updateEmergencyAlert(alert: EmergencyAlertEntity): Int
    
    @Update
    suspend fun update(alert: EmergencyAlertEntity): Int = updateEmergencyAlert(alert)
    
    @Delete
    suspend fun deleteEmergencyAlert(alert: EmergencyAlertEntity): Int
    
    @Query("DELETE FROM emergency_alerts WHERE alertId = :alertId")
    suspend fun deleteEmergencyAlertById(alertId: String): Int
    
    // Query Operations
    @Query("SELECT * FROM emergency_alerts WHERE alertId = :alertId")
    suspend fun getEmergencyAlertById(alertId: String): EmergencyAlertEntity?
    
    @Query("SELECT * FROM emergency_alerts WHERE alertId = :alertId")
    suspend fun getById(alertId: String): EmergencyAlertEntity? = getEmergencyAlertById(alertId)
    
    @Query("SELECT * FROM emergency_alerts WHERE alertId = :alertId")
    fun getEmergencyAlertByIdFlow(alertId: String): Flow<EmergencyAlertEntity?>
    
    @Query("SELECT * FROM emergency_alerts ORDER BY triggered_at DESC")
    suspend fun getAllEmergencyAlerts(): List<EmergencyAlertEntity>
    
    @Query("SELECT * FROM emergency_alerts ORDER BY triggered_at DESC")
    fun getAllEmergencyAlertsFlow(): Flow<List<EmergencyAlertEntity>>
    
    @Query("SELECT * FROM emergency_alerts WHERE patient_id = :patientId ORDER BY triggered_at DESC LIMIT :limit")
    suspend fun getByPatientId(patientId: String, limit: Int): List<EmergencyAlertEntity>
    
    @Query("SELECT * FROM emergency_alerts WHERE patient_id = :patientId ORDER BY triggered_at DESC")
    suspend fun getEmergencyAlertsByPatientId(patientId: String): List<EmergencyAlertEntity>
    
    @Query("SELECT * FROM emergency_alerts WHERE patient_id = :patientId ORDER BY triggered_at DESC")
    fun getEmergencyAlertsByPatientIdFlow(patientId: String): Flow<List<EmergencyAlertEntity>>
    
    @Query("SELECT * FROM emergency_alerts WHERE patient_id = :patientId ORDER BY triggered_at DESC")
    fun observeByPatientId(patientId: String): Flow<List<EmergencyAlertEntity>> = getEmergencyAlertsByPatientIdFlow(patientId)
    
    // Status-based queries
    @Query("SELECT * FROM emergency_alerts WHERE status = :status ORDER BY triggered_at DESC")
    suspend fun getEmergencyAlertsByStatus(status: String): List<EmergencyAlertEntity>
    
    @Query("SELECT * FROM emergency_alerts WHERE status = :status ORDER BY triggered_at DESC")
    fun getEmergencyAlertsByStatusFlow(status: String): Flow<List<EmergencyAlertEntity>>
    
    @Query("SELECT * FROM emergency_alerts WHERE status = 'ACTIVE' ORDER BY triggered_at ASC")
    suspend fun getActiveEmergencyAlerts(): List<EmergencyAlertEntity>
    
    @Query("SELECT * FROM emergency_alerts WHERE status = 'ACTIVE' ORDER BY triggered_at ASC")
    suspend fun getActiveAlerts(): List<EmergencyAlertEntity> = getActiveEmergencyAlerts()
    
    @Query("SELECT * FROM emergency_alerts WHERE status = 'ACTIVE' ORDER BY triggered_at ASC")
    fun getActiveEmergencyAlertsFlow(): Flow<List<EmergencyAlertEntity>>
    
    @Query("SELECT * FROM emergency_alerts WHERE status IN ('ACTIVE', 'RESPONDED') ORDER BY triggered_at ASC")
    suspend fun getOngoingEmergencyAlerts(): List<EmergencyAlertEntity>
    
    @Query("SELECT * FROM emergency_alerts WHERE status IN ('ACTIVE', 'RESPONDED') ORDER BY triggered_at ASC")
    fun getOngoingEmergencyAlertsFlow(): Flow<List<EmergencyAlertEntity>>
    
    // Emergency type queries
    @Query("SELECT * FROM emergency_alerts WHERE emergency_type = :emergencyType ORDER BY triggered_at DESC")
    suspend fun getEmergencyAlertsByType(emergencyType: String): List<EmergencyAlertEntity>
    
    @Query("SELECT * FROM emergency_alerts WHERE emergency_type IN ('CARDIAC', 'STROKE', 'BREATHING') ORDER BY triggered_at DESC")
    suspend fun getCriticalEmergencyAlerts(): List<EmergencyAlertEntity>
    
    // Responder queries
    @Query("SELECT * FROM emergency_alerts WHERE responder_id = :responderId ORDER BY triggered_at DESC")
    suspend fun getEmergencyAlertsByResponder(responderId: String): List<EmergencyAlertEntity>
    
    @Query("SELECT * FROM emergency_alerts WHERE responder_id IS NULL AND status = 'ACTIVE' ORDER BY triggered_at ASC")
    suspend fun getUnassignedActiveAlerts(): List<EmergencyAlertEntity>
    
    // Location-based queries
    @Query("""
        SELECT * FROM emergency_alerts 
        WHERE latitude BETWEEN :minLat AND :maxLat 
        AND longitude BETWEEN :minLng AND :maxLng 
        ORDER BY triggered_at DESC
    """)
    suspend fun getEmergencyAlertsInArea(minLat: Double, maxLat: Double, minLng: Double, maxLng: Double): List<EmergencyAlertEntity>
    
    // Time-based queries
    @Query("SELECT * FROM emergency_alerts WHERE triggered_at >= :sinceTimestamp ORDER BY triggered_at DESC")
    suspend fun getEmergencyAlertsSince(sinceTimestamp: Long): List<EmergencyAlertEntity>
    
    @Query("SELECT * FROM emergency_alerts WHERE triggered_at BETWEEN :startTime AND :endTime ORDER BY triggered_at DESC")
    suspend fun getEmergencyAlertsByTimeRange(startTime: Long, endTime: Long): List<EmergencyAlertEntity>
    
    @Query("""
        SELECT * FROM emergency_alerts 
        WHERE triggered_at >= :sinceTimestamp 
        AND status = 'ACTIVE' 
        ORDER BY triggered_at ASC
    """)
    suspend fun getRecentActiveAlerts(sinceTimestamp: Long): List<EmergencyAlertEntity>
    
    // Response time queries
    @Query("SELECT * FROM emergency_alerts WHERE response_time IS NOT NULL ORDER BY response_time ASC")
    suspend fun getRespondedEmergencyAlerts(): List<EmergencyAlertEntity>
    
    @Query("""
        SELECT AVG(response_time - triggered_at) as avg_response_time 
        FROM emergency_alerts 
        WHERE response_time IS NOT NULL
    """)
    suspend fun getAverageResponseTime(): Long?
    
    @Query("""
        SELECT * FROM emergency_alerts 
        WHERE status = 'ACTIVE' 
        AND triggered_at < :timeoutTimestamp 
        ORDER BY triggered_at ASC
    """)
    suspend fun getTimedOutEmergencyAlerts(timeoutTimestamp: Long): List<EmergencyAlertEntity>
    
    // Update operations
    @Query("UPDATE emergency_alerts SET status = :status WHERE alertId = :alertId")
    suspend fun updateEmergencyAlertStatus(alertId: String, status: String): Int
    
    @Query("UPDATE emergency_alerts SET responder_id = :responderId, status = 'RESPONDED', response_time = :responseTime WHERE alertId = :alertId")
    suspend fun assignResponder(alertId: String, responderId: String, responseTime: Long): Int
    
    @Query("UPDATE emergency_alerts SET status = 'RESOLVED', resolution_time = :resolutionTime, notes = :notes WHERE alertId = :alertId")
    suspend fun resolveEmergencyAlert(alertId: String, resolutionTime: Long, notes: String?): Int
    
    @Query("UPDATE emergency_alerts SET status = 'CANCELLED', notes = :notes WHERE alertId = :alertId")
    suspend fun cancelEmergencyAlert(alertId: String, notes: String?): Int
    
    // Sync operations
    @Query("SELECT * FROM emergency_alerts WHERE needs_sync = 1 ORDER BY triggered_at ASC")
    suspend fun getEmergencyAlertsNeedingSync(): List<EmergencyAlertEntity>
    
    @Query("UPDATE emergency_alerts SET needs_sync = 0, is_synced = 1 WHERE alertId = :alertId")
    suspend fun markEmergencyAlertSynced(alertId: String): Int
    
    @Query("UPDATE emergency_alerts SET needs_sync = 1 WHERE alertId = :alertId")
    suspend fun markEmergencyAlertForSync(alertId: String): Int
    
    @Query("UPDATE emergency_alerts SET sync_attempts = sync_attempts + 1, last_sync_attempt = :timestamp WHERE alertId = :alertId")
    suspend fun incrementSyncAttempts(alertId: String, timestamp: Long): Int
    
    // Statistics and Analytics
    @Query("SELECT COUNT(*) FROM emergency_alerts")
    suspend fun getTotalEmergencyAlertCount(): Int
    
    @Query("SELECT COUNT(*) FROM emergency_alerts WHERE status = 'ACTIVE'")
    suspend fun getActiveEmergencyAlertCount(): Int
    
    @Query("SELECT COUNT(*) FROM emergency_alerts WHERE patient_id = :patientId")
    suspend fun getEmergencyAlertCountByPatient(patientId: String): Int
    
    @Query("SELECT COUNT(*) FROM emergency_alerts WHERE responder_id = :responderId")
    suspend fun getEmergencyAlertCountByResponder(responderId: String): Int
    
    @Query("""
        SELECT emergency_type, COUNT(*) as count 
        FROM emergency_alerts 
        GROUP BY emergency_type 
        ORDER BY count DESC
    """)
    suspend fun getEmergencyTypeDistribution(): List<EmergencyTypeCount>
    
    @Query("""
        SELECT status, COUNT(*) as count 
        FROM emergency_alerts 
        GROUP BY status
    """)
    suspend fun getEmergencyStatusDistribution(): List<EmergencyStatusCount>
    
    @Query("""
        SELECT COUNT(*) FROM emergency_alerts 
        WHERE triggered_at >= :sinceTimestamp
    """)
    suspend fun getEmergencyAlertCountSince(sinceTimestamp: Long): Int
    
    // Performance metrics
    @Query("""
        SELECT COUNT(*) FROM emergency_alerts 
        WHERE response_time IS NOT NULL 
        AND (response_time - triggered_at) <= :maxResponseTime
    """)
    suspend fun getEmergencyAlertsWithinResponseTime(maxResponseTime: Long): Int
    
    @Query("""
        SELECT MIN(response_time - triggered_at) as min_response_time,
               MAX(response_time - triggered_at) as max_response_time,
               AVG(response_time - triggered_at) as avg_response_time
        FROM emergency_alerts 
        WHERE response_time IS NOT NULL
    """)
    suspend fun getResponseTimeStatistics(): ResponseTimeStats
    
    // Cleanup operations
    @Query("DELETE FROM emergency_alerts WHERE status IN ('RESOLVED', 'CANCELLED') AND resolution_time < :cutoffTimestamp")
    suspend fun cleanupResolvedEmergencyAlerts(cutoffTimestamp: Long): Int
}

/**
 * Data class for emergency type distribution query results
 */
data class EmergencyTypeCount(
    val emergency_type: String,
    val count: Int
)

/**
 * Data class for emergency status distribution query results
 */
data class EmergencyStatusCount(
    val status: String,
    val count: Int
)

/**
 * Data class for response time statistics query results
 */
data class ResponseTimeStats(
    val min_response_time: Long,
    val max_response_time: Long,
    val avg_response_time: Long
)