package com.example.healthsetu.data.local.dao

import androidx.room.*
import kotlinx.coroutines.flow.Flow
import com.example.healthsetu.data.local.entities.SyncQueueEntity

/**
 * Data Access Object for SyncQueue entities
 * Manages offline sync operations and retry logic
 */
@Dao
interface SyncQueueDao {
    
    // Basic CRUD Operations
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSyncOperation(syncOperation: SyncQueueEntity): Long
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSyncOperations(syncOperations: List<SyncQueueEntity>): List<Long>
    
    @Update
    suspend fun updateSyncOperation(syncOperation: SyncQueueEntity): Int
    
    @Delete
    suspend fun deleteSyncOperation(syncOperation: SyncQueueEntity): Int
    
    @Query("DELETE FROM sync_queue WHERE id = :syncId")
    suspend fun deleteSyncOperationById(syncId: String): Int
    
    // Query Operations
    @Query("SELECT * FROM sync_queue WHERE id = :syncId")
    suspend fun getSyncOperationById(syncId: String): SyncQueueEntity?
    
    @Query("SELECT * FROM sync_queue ORDER BY priority DESC, timestamp ASC")
    suspend fun getAllSyncOperations(): List<SyncQueueEntity>
    
    @Query("SELECT * FROM sync_queue ORDER BY priority DESC, timestamp ASC")
    fun getAllSyncOperationsFlow(): Flow<List<SyncQueueEntity>>
    
    // Priority-based queries
    @Query("SELECT * FROM sync_queue WHERE priority >= :minPriority ORDER BY priority DESC, timestamp ASC")
    suspend fun getSyncOperationsByPriority(minPriority: Int): List<SyncQueueEntity>
    
    @Query("SELECT * FROM sync_queue WHERE priority = :priority ORDER BY timestamp ASC")
    suspend fun getSyncOperationsByExactPriority(priority: Int): List<SyncQueueEntity>
    
    // Emergency operations (highest priority)
    @Query("SELECT * FROM sync_queue WHERE priority >= 100 ORDER BY timestamp ASC")
    suspend fun getEmergencySyncOperations(): List<SyncQueueEntity>
    
    @Query("SELECT * FROM sync_queue WHERE priority >= 100 ORDER BY timestamp ASC")
    fun getEmergencySyncOperationsFlow(): Flow<List<SyncQueueEntity>>
    
    // Entity-based queries
    @Query("SELECT * FROM sync_queue WHERE entity_type = :entityType ORDER BY priority DESC, timestamp ASC")
    suspend fun getSyncOperationsByEntityType(entityType: String): List<SyncQueueEntity>
    
    @Query("SELECT * FROM sync_queue WHERE entity_id = :entityId ORDER BY timestamp DESC")
    suspend fun getSyncOperationsByEntityId(entityId: String): List<SyncQueueEntity>
    
    @Query("SELECT * FROM sync_queue WHERE entity_type = :entityType AND entity_id = :entityId ORDER BY timestamp DESC")
    suspend fun getSyncOperationsByEntity(entityType: String, entityId: String): List<SyncQueueEntity>
    
    // Operation-based queries
    @Query("SELECT * FROM sync_queue WHERE operation = :operation ORDER BY priority DESC, timestamp ASC")
    suspend fun getSyncOperationsByOperation(operation: String): List<SyncQueueEntity>
    
    // Retry logic queries
    @Query("SELECT * FROM sync_queue WHERE retry_count < max_retries ORDER BY priority DESC, timestamp ASC")
    suspend fun getSyncOperationsForRetry(): List<SyncQueueEntity>
    
    @Query("SELECT * FROM sync_queue WHERE retry_count >= max_retries ORDER BY timestamp ASC")
    suspend fun getFailedSyncOperations(): List<SyncQueueEntity>
    
    @Query("""
        SELECT * FROM sync_queue 
        WHERE retry_count < max_retries 
        AND (last_retry_timestamp = 0 OR last_retry_timestamp < :retryAfterTimestamp)
        ORDER BY priority DESC, timestamp ASC
    """)
    suspend fun getSyncOperationsReadyForRetry(retryAfterTimestamp: Long): List<SyncQueueEntity>
    
    // Network-dependent operations
    @Query("SELECT * FROM sync_queue WHERE requires_network = 1 ORDER BY priority DESC, timestamp ASC")
    suspend fun getNetworkDependentOperations(): List<SyncQueueEntity>
    
    @Query("SELECT * FROM sync_queue WHERE requires_network = 0 ORDER BY priority DESC, timestamp ASC")
    suspend fun getOfflineOperations(): List<SyncQueueEntity>
    
    // Update operations
    @Query("UPDATE sync_queue SET retry_count = retry_count + 1, last_retry_timestamp = :timestamp WHERE id = :syncId")
    suspend fun incrementRetryCount(syncId: String, timestamp: Long): Int
    
    @Query("UPDATE sync_queue SET error_message = :errorMessage, last_retry_timestamp = :timestamp WHERE id = :syncId")
    suspend fun updateErrorMessage(syncId: String, errorMessage: String, timestamp: Long): Int
    
    @Query("UPDATE sync_queue SET retry_count = retry_count + 1, error_message = :errorMessage, last_retry_timestamp = :timestamp WHERE id = :syncId")
    suspend fun recordFailedAttempt(syncId: String, errorMessage: String, timestamp: Long): Int
    
    // Batch operations
    @Query("DELETE FROM sync_queue WHERE entity_type = :entityType AND entity_id = :entityId")
    suspend fun clearSyncOperationsForEntity(entityType: String, entityId: String): Int
    
    @Query("DELETE FROM sync_queue WHERE operation = :operation AND entity_type = :entityType")
    suspend fun clearSyncOperationsByType(operation: String, entityType: String): Int
    
    // Statistics and monitoring
    @Query("SELECT COUNT(*) FROM sync_queue")
    suspend fun getTotalSyncOperationCount(): Int
    
    @Query("SELECT COUNT(*) FROM sync_queue WHERE retry_count >= max_retries")
    suspend fun getFailedSyncOperationCount(): Int
    
    @Query("SELECT COUNT(*) FROM sync_queue WHERE priority >= 100")
    suspend fun getEmergencySyncOperationCount(): Int
    
    @Query("SELECT COUNT(*) FROM sync_queue WHERE entity_type = :entityType")
    suspend fun getSyncOperationCountByEntityType(entityType: String): Int
    
    @Query("""
        SELECT entity_type, COUNT(*) as count 
        FROM sync_queue 
        GROUP BY entity_type
    """)
    suspend fun getSyncOperationCountByEntityType(): List<EntityTypeCount>
    
    @Query("""
        SELECT operation, COUNT(*) as count 
        FROM sync_queue 
        GROUP BY operation
    """)
    suspend fun getSyncOperationCountByOperation(): List<OperationCount>
    
    @Query("""
        SELECT priority, COUNT(*) as count 
        FROM sync_queue 
        GROUP BY priority 
        ORDER BY priority DESC
    """)
    suspend fun getSyncOperationCountByPriority(): List<PriorityCount>
    
    // Time-based queries
    @Query("SELECT * FROM sync_queue WHERE timestamp >= :sinceTimestamp ORDER BY priority DESC, timestamp ASC")
    suspend fun getSyncOperationsSince(sinceTimestamp: Long): List<SyncQueueEntity>
    
    @Query("SELECT * FROM sync_queue WHERE timestamp <= :beforeTimestamp ORDER BY timestamp ASC")
    suspend fun getSyncOperationsBefore(beforeTimestamp: Long): List<SyncQueueEntity>
    
    // Cleanup operations
    @Query("DELETE FROM sync_queue WHERE retry_count >= max_retries AND timestamp < :cutoffTimestamp")
    suspend fun cleanupFailedOperations(cutoffTimestamp: Long): Int
    
    @Query("DELETE FROM sync_queue WHERE timestamp < :cutoffTimestamp")
    suspend fun cleanupOldOperations(cutoffTimestamp: Long): Int
    
    @Query("DELETE FROM sync_queue")
    suspend fun clearAllSyncOperations(): Int
    
    // Monitoring and debugging
    @Query("SELECT * FROM sync_queue WHERE error_message IS NOT NULL ORDER BY last_retry_timestamp DESC")
    suspend fun getSyncOperationsWithErrors(): List<SyncQueueEntity>
    
    @Query("SELECT DISTINCT error_message FROM sync_queue WHERE error_message IS NOT NULL")
    suspend fun getUniqueErrorMessages(): List<String>
    
    @Query("""
        SELECT AVG(retry_count) as avg_retries 
        FROM sync_queue 
        WHERE retry_count > 0
    """)
    suspend fun getAverageRetryCount(): Double?
}

/**
 * Data class for entity type count query results
 */
data class EntityTypeCount(
    val entity_type: String,
    val count: Int
)

/**
 * Data class for operation count query results
 */
data class OperationCount(
    val operation: String,
    val count: Int
)

/**
 * Data class for priority count query results
 */
data class PriorityCount(
    val priority: Int,
    val count: Int
)