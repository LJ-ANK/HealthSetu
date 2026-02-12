package com.example.healthsetu.sync

import kotlinx.coroutines.flow.Flow
import com.example.healthsetu.data.local.entities.SyncQueueEntity

/**
 * SyncManager interface for bidirectional synchronization between local and cloud storage
 * Implements offline-first architecture with conflict resolution and automatic sync triggers
 * Requirements: 8.1, 8.2, 8.3, 8.5
 */
interface SyncManager {
    
    /**
     * Sync all pending health records to cloud storage
     * @return SyncResult indicating success/failure and details
     */
    suspend fun syncHealthRecords(): SyncResult
    
    /**
     * Sync emergency data with high priority
     * @return SyncResult indicating success/failure and details
     */
    suspend fun syncEmergencyData(): SyncResult
    
    /**
     * Sync all pending changes in the sync queue
     * @return SyncResult indicating overall sync status
     */
    suspend fun syncAllPendingChanges(): SyncResult
    
    /**
     * Resolve data conflicts when multiple users modify the same record offline
     * @param conflicts List of data conflicts to resolve
     * @return ConflictResolution indicating resolution strategy and results
     */
    suspend fun resolveConflicts(conflicts: List<DataConflict>): ConflictResolution
    
    /**
     * Queue offline changes for later synchronization
     * @param changes List of data changes to queue
     */
    suspend fun queueOfflineChanges(changes: List<DataChange>)
    
    /**
     * Queue a single offline change for later synchronization
     * @param change Data change to queue
     */
    suspend fun queueOfflineChange(change: DataChange)
    
    /**
     * Get current sync status including pending operations and connectivity
     * @return SyncStatus with current state information
     */
    suspend fun getSyncStatus(): SyncStatus
    
    /**
     * Observe connectivity changes for automatic sync triggers
     * @return Flow of ConnectivityStatus updates
     */
    fun observeConnectivityChanges(): Flow<ConnectivityStatus>
    
    /**
     * Observe sync status changes in real-time
     * @return Flow of SyncStatus updates
     */
    fun observeSyncStatus(): Flow<SyncStatus>
    
    /**
     * Force immediate sync of high-priority operations (emergency data)
     * @return SyncResult for emergency sync operations
     */
    suspend fun forceEmergencySync(): SyncResult
    
    /**
     * Start automatic sync monitoring and triggers
     */
    suspend fun startAutoSync()
    
    /**
     * Stop automatic sync monitoring
     */
    suspend fun stopAutoSync()
    
    /**
     * Retry failed sync operations
     * @return SyncResult for retry operations
     */
    suspend fun retryFailedOperations(): SyncResult
    
    /**
     * Clear all pending sync operations (use with caution)
     */
    suspend fun clearSyncQueue()
    
    /**
     * Get detailed sync statistics for monitoring
     * @return SyncStatistics with operation counts and performance metrics
     */
    suspend fun getSyncStatistics(): SyncStatistics
}

/**
 * Result of a sync operation
 */
data class SyncResult(
    val success: Boolean,
    val syncedOperations: Int,
    val failedOperations: Int,
    val errors: List<SyncError>,
    val duration: Long,
    val timestamp: Long
)

/**
 * Data conflict between local and remote versions
 */
data class DataConflict(
    val entityId: String,
    val entityType: String,
    val localVersion: String, // JSON representation
    val remoteVersion: String, // JSON representation
    val localTimestamp: Long,
    val remoteTimestamp: Long,
    val conflictType: ConflictType
)

/**
 * Types of data conflicts
 */
enum class ConflictType {
    CONCURRENT_MODIFICATION, // Both local and remote modified
    LOCAL_DELETE_REMOTE_MODIFY, // Local deleted, remote modified
    LOCAL_MODIFY_REMOTE_DELETE, // Local modified, remote deleted
    VERSION_MISMATCH // Version numbers don't match
}

/**
 * Result of conflict resolution
 */
data class ConflictResolution(
    val resolvedConflicts: Int,
    val manualResolutionRequired: List<DataConflict>,
    val resolutionStrategy: ResolutionStrategy,
    val errors: List<String>
)

/**
 * Conflict resolution strategies
 */
enum class ResolutionStrategy {
    LAST_WRITE_WINS, // Use most recent timestamp
    MEDICAL_DATA_PRIORITY, // Healthcare provider changes override patient changes
    ADDITIVE_MERGE, // Merge lists and arrays
    MANUAL_RESOLUTION // Require human intervention
}

/**
 * Data change to be synchronized
 */
data class DataChange(
    val entityId: String,
    val entityType: String,
    val operation: SyncOperation,
    val data: String, // JSON representation
    val priority: Int,
    val timestamp: Long,
    val userId: String
)

/**
 * Sync operations
 */
enum class SyncOperation {
    CREATE,
    UPDATE,
    DELETE
}

/**
 * Current sync status
 */
data class SyncStatus(
    val isConnected: Boolean,
    val isSyncing: Boolean,
    val pendingOperations: Int,
    val failedOperations: Int,
    val lastSyncTimestamp: Long,
    val nextSyncScheduled: Long?,
    val autoSyncEnabled: Boolean
)

/**
 * Network connectivity status
 */
data class ConnectivityStatus(
    val isConnected: Boolean,
    val connectionType: ConnectionType,
    val isMetered: Boolean,
    val timestamp: Long
)

/**
 * Types of network connections
 */
enum class ConnectionType {
    WIFI,
    CELLULAR,
    ETHERNET,
    NONE
}

/**
 * Sync error information
 */
data class SyncError(
    val entityId: String,
    val entityType: String,
    val operation: SyncOperation,
    val errorMessage: String,
    val errorCode: String?,
    val retryCount: Int,
    val timestamp: Long
)

/**
 * Sync statistics for monitoring
 */
data class SyncStatistics(
    val totalOperations: Int,
    val successfulOperations: Int,
    val failedOperations: Int,
    val averageRetryCount: Double,
    val averageSyncDuration: Long,
    val operationsByType: Map<String, Int>,
    val operationsByPriority: Map<Int, Int>,
    val lastSyncTimestamp: Long,
    val uptime: Long
)