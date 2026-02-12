package com.example.healthsetu.sync

import android.content.Context
import com.example.healthsetu.data.local.dao.*
import com.example.healthsetu.data.local.entities.*
import com.example.healthsetu.firebase.FirebaseManager
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.gson.Gson
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.tasks.await
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Implementation of SyncManager for bidirectional synchronization
 * Handles offline-first architecture with conflict resolution and automatic sync triggers
 * Requirements: 8.1, 8.2, 8.3, 8.5
 */
@Singleton
class SyncManagerImpl @Inject constructor(
    private val context: Context,
    private val syncQueueDao: SyncQueueDao,
    private val healthRecordDao: HealthRecordDao,
    private val villagerDao: VillagerDao,
    private val emergencyAlertDao: EmergencyAlertDao,
    private val vaccinationRecordDao: VaccinationRecordDao,
    private val connectivityMonitor: ConnectivityMonitor,
    private val conflictResolver: ConflictResolver,
    private val firebaseManager: FirebaseManager,
    private val gson: Gson
) : SyncManager {
    
    private val firestore: FirebaseFirestore = firebaseManager.firestore
    private val syncScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    
    private var autoSyncJob: Job? = null
    private var isAutoSyncEnabled = false
    
    // Sync status state
    private val _syncStatus = MutableStateFlow(
        SyncStatus(
            isConnected = false,
            isSyncing = false,
            pendingOperations = 0,
            failedOperations = 0,
            lastSyncTimestamp = 0,
            nextSyncScheduled = null,
            autoSyncEnabled = false
        )
    )
    
    override suspend fun syncHealthRecords(): SyncResult {
        return withContext(Dispatchers.IO) {
            val startTime = System.currentTimeMillis()
            updateSyncStatus { it.copy(isSyncing = true) }
            
            try {
                val healthRecordOperations = syncQueueDao.getSyncOperationsByEntityType(EntityType.HEALTH_RECORD.name)
                val result = syncOperations(healthRecordOperations)
                
                val pendingCount = syncQueueDao.getTotalSyncOperationCount()
                updateSyncStatus { 
                    it.copy(
                        isSyncing = false,
                        lastSyncTimestamp = System.currentTimeMillis(),
                        pendingOperations = pendingCount
                    )
                }
                
                result
            } catch (e: Exception) {
                updateSyncStatus { it.copy(isSyncing = false) }
                SyncResult(
                    success = false,
                    syncedOperations = 0,
                    failedOperations = 1,
                    errors = listOf(SyncError("", "HEALTH_RECORD", SyncOperation.UPDATE, e.message ?: "Unknown error", null, 0, System.currentTimeMillis())),
                    duration = System.currentTimeMillis() - startTime,
                    timestamp = System.currentTimeMillis()
                )
            }
        }
    }
    
    override suspend fun syncEmergencyData(): SyncResult {
        return withContext(Dispatchers.IO) {
            val startTime = System.currentTimeMillis()
            updateSyncStatus { it.copy(isSyncing = true) }
            
            try {
                val emergencyOperations = syncQueueDao.getEmergencySyncOperations()
                val result = syncOperations(emergencyOperations, isEmergency = true)
                
                val pendingCount = syncQueueDao.getTotalSyncOperationCount()
                updateSyncStatus { 
                    it.copy(
                        isSyncing = false,
                        lastSyncTimestamp = System.currentTimeMillis(),
                        pendingOperations = pendingCount
                    )
                }
                
                result
            } catch (e: Exception) {
                updateSyncStatus { it.copy(isSyncing = false) }
                SyncResult(
                    success = false,
                    syncedOperations = 0,
                    failedOperations = 1,
                    errors = listOf(SyncError("", "EMERGENCY_ALERT", SyncOperation.CREATE, e.message ?: "Unknown error", null, 0, System.currentTimeMillis())),
                    duration = System.currentTimeMillis() - startTime,
                    timestamp = System.currentTimeMillis()
                )
            }
        }
    }
    
    override suspend fun syncAllPendingChanges(): SyncResult {
        return withContext(Dispatchers.IO) {
            val startTime = System.currentTimeMillis()
            
            // Check connectivity first
            val isConnected = try {
                connectivityMonitor.isConnected()
            } catch (e: Exception) {
                android.util.Log.e("SyncManagerImpl", "Error checking connectivity", e)
                false
            }
            
            if (!isConnected) {
                android.util.Log.w("SyncManagerImpl", "Cannot sync: device is offline")
                return@withContext SyncResult(
                    success = false,
                    syncedOperations = 0,
                    failedOperations = 0,
                    errors = listOf(SyncError("", "ALL", SyncOperation.UPDATE, "Device is offline", null, 0, System.currentTimeMillis())),
                    duration = System.currentTimeMillis() - startTime,
                    timestamp = System.currentTimeMillis()
                )
            }
            
            updateSyncStatus { it.copy(isSyncing = true) }
            
            try {
                // Sync emergency operations first
                val emergencyResult = syncEmergencyData()
                
                // Then sync other operations by priority
                val allOperations = syncQueueDao.getSyncOperationsForRetry()
                val nonEmergencyOperations = allOperations.filter { it.priority < SyncPriority.EMERGENCY }
                
                val regularResult = syncOperations(nonEmergencyOperations)
                
                val combinedResult = SyncResult(
                    success = emergencyResult.success && regularResult.success,
                    syncedOperations = emergencyResult.syncedOperations + regularResult.syncedOperations,
                    failedOperations = emergencyResult.failedOperations + regularResult.failedOperations,
                    errors = emergencyResult.errors + regularResult.errors,
                    duration = System.currentTimeMillis() - startTime,
                    timestamp = System.currentTimeMillis()
                )
                
                val pendingCount = syncQueueDao.getTotalSyncOperationCount()
                val failedCount = syncQueueDao.getFailedSyncOperationCount()
                updateSyncStatus { 
                    it.copy(
                        isSyncing = false,
                        lastSyncTimestamp = System.currentTimeMillis(),
                        pendingOperations = pendingCount,
                        failedOperations = failedCount
                    )
                }
                
                combinedResult
            } catch (e: Exception) {
                android.util.Log.e("SyncManagerImpl", "Error during sync", e)
                updateSyncStatus { it.copy(isSyncing = false) }
                SyncResult(
                    success = false,
                    syncedOperations = 0,
                    failedOperations = 1,
                    errors = listOf(SyncError("", "ALL", SyncOperation.UPDATE, e.message ?: "Unknown error", null, 0, System.currentTimeMillis())),
                    duration = System.currentTimeMillis() - startTime,
                    timestamp = System.currentTimeMillis()
                )
            }
        }
    }
    
    override suspend fun resolveConflicts(conflicts: List<DataConflict>): ConflictResolution {
        return conflictResolver.resolveConflicts(conflicts)
    }
    
    override suspend fun queueOfflineChanges(changes: List<DataChange>) {
        withContext(Dispatchers.IO) {
            val syncOperations = changes.map { change ->
                SyncQueueEntity(
                    id = UUID.randomUUID().toString(),
                    entityType = change.entityType,
                    entityId = change.entityId,
                    operation = change.operation.name,
                    data = change.data,
                    timestamp = change.timestamp,
                    priority = change.priority,
                    requiresNetwork = true
                )
            }
            
            syncQueueDao.insertSyncOperations(syncOperations)
            updatePendingOperationsCount()
        }
    }
    
    override suspend fun queueOfflineChange(change: DataChange) {
        queueOfflineChanges(listOf(change))
    }
    
    override suspend fun getSyncStatus(): SyncStatus {
        return try {
            val pendingCount = syncQueueDao.getTotalSyncOperationCount()
            val failedCount = syncQueueDao.getFailedSyncOperationCount()
            val isConnected = try {
                connectivityMonitor.isConnected()
            } catch (e: Exception) {
                android.util.Log.e("SyncManagerImpl", "Error checking connectivity", e)
                false
            }
            
            _syncStatus.value.copy(
                isConnected = isConnected,
                pendingOperations = pendingCount,
                failedOperations = failedCount
            )
        } catch (e: Exception) {
            android.util.Log.e("SyncManagerImpl", "Error getting sync status from database", e)
            // Return current status without database updates
            val isConnected = try {
                connectivityMonitor.isConnected()
            } catch (ex: Exception) {
                android.util.Log.e("SyncManagerImpl", "Error checking connectivity in fallback", ex)
                false
            }
            
            _syncStatus.value.copy(isConnected = isConnected)
        }
    }
    
    override fun observeConnectivityChanges(): Flow<ConnectivityStatus> {
        return connectivityMonitor.observeConnectivity()
    }
    
    override fun observeSyncStatus(): Flow<SyncStatus> {
        return _syncStatus.asStateFlow()
    }
    
    override suspend fun forceEmergencySync(): SyncResult {
        return syncEmergencyData()
    }
    
    override suspend fun startAutoSync() {
        if (isAutoSyncEnabled) return
        
        isAutoSyncEnabled = true
        updateSyncStatus { it.copy(autoSyncEnabled = true) }
        
        autoSyncJob = syncScope.launch {
            // Monitor connectivity changes and trigger sync
            connectivityMonitor.observeConnectivity()
                .filter { it.isConnected }
                .collect { connectivityStatus ->
                    updateSyncStatus { it.copy(isConnected = connectivityStatus.isConnected) }
                    
                    // Trigger sync when connectivity is restored
                    if (connectivityStatus.isConnected) {
                        delay(2000) // Wait 2 seconds for connection to stabilize
                        
                        try {
                            // Prioritize emergency sync
                            val emergencyCount = syncQueueDao.getEmergencySyncOperationCount()
                            if (emergencyCount > 0) {
                                forceEmergencySync()
                            }
                            
                            // Then sync other pending operations
                            val pendingCount = syncQueueDao.getTotalSyncOperationCount()
                            if (pendingCount > 0) {
                                syncAllPendingChanges()
                            }
                        } catch (e: Exception) {
                            // Log error but continue monitoring
                            firebaseManager.logError(e, "Auto-sync failed")
                        }
                    }
                }
        }
        
        // Also start periodic sync for non-emergency operations
        syncScope.launch {
            while (isAutoSyncEnabled) {
                delay(300_000) // 5 minutes
                
                if (connectivityMonitor.isConnected()) {
                    try {
                        val pendingCount = syncQueueDao.getTotalSyncOperationCount()
                        if (pendingCount > 0) {
                            syncAllPendingChanges()
                        }
                    } catch (e: Exception) {
                        firebaseManager.logError(e, "Periodic sync failed")
                    }
                }
            }
        }
    }
    
    override suspend fun stopAutoSync() {
        isAutoSyncEnabled = false
        autoSyncJob?.cancel()
        autoSyncJob = null
        updateSyncStatus { it.copy(autoSyncEnabled = false) }
    }
    
    override suspend fun retryFailedOperations(): SyncResult {
        return withContext(Dispatchers.IO) {
            val retryTimestamp = System.currentTimeMillis() - 300_000 // 5 minutes ago
            
            val operationsToRetry = syncQueueDao.getSyncOperationsReadyForRetry(retryTimestamp)
            syncOperations(operationsToRetry)
        }
    }
    
    override suspend fun clearSyncQueue() {
        withContext(Dispatchers.IO) {
            syncQueueDao.clearAllSyncOperations()
            updatePendingOperationsCount()
        }
    }
    
    override suspend fun getSyncStatistics(): SyncStatistics {
        return withContext(Dispatchers.IO) {
            val totalOperations = syncQueueDao.getTotalSyncOperationCount()
            val failedOperations = syncQueueDao.getFailedSyncOperationCount()
            val successfulOperations = totalOperations - failedOperations
            
            val operationsByType = syncQueueDao.getSyncOperationCountByEntityType()
                .associate { it.entity_type to it.count }
            
            val operationsByPriority = syncQueueDao.getSyncOperationCountByPriority()
                .associate { it.priority to it.count }
            
            val averageRetryCount = syncQueueDao.getAverageRetryCount() ?: 0.0
            
            SyncStatistics(
                totalOperations = totalOperations,
                successfulOperations = successfulOperations,
                failedOperations = failedOperations,
                averageRetryCount = averageRetryCount,
                averageSyncDuration = 0, // Would need to track this separately
                operationsByType = operationsByType,
                operationsByPriority = operationsByPriority,
                lastSyncTimestamp = _syncStatus.value.lastSyncTimestamp,
                uptime = System.currentTimeMillis() // Simplified
            )
        }
    }
    
    /**
     * Sync a list of operations to Firebase
     */
    private suspend fun syncOperations(operations: List<SyncQueueEntity>, isEmergency: Boolean = false): SyncResult {
        val startTime = System.currentTimeMillis()
        var syncedCount = 0
        var failedCount = 0
        val errors = mutableListOf<SyncError>()
        
        for (operation in operations) {
            try {
                val success = syncSingleOperation(operation)
                if (success) {
                    syncedCount++
                    syncQueueDao.deleteSyncOperationById(operation.id)
                } else {
                    failedCount++
                    syncQueueDao.recordFailedAttempt(
                        operation.id,
                        "Sync operation failed",
                        System.currentTimeMillis()
                    )
                }
            } catch (e: Exception) {
                failedCount++
                val syncOp = try {
                    com.example.healthsetu.data.local.entities.SyncOperation.valueOf(operation.operation)
                } catch (ex: Exception) {
                    com.example.healthsetu.data.local.entities.SyncOperation.UPDATE
                }
                
                val error = SyncError(
                    entityId = operation.entityId,
                    entityType = operation.entityType,
                    operation = when (syncOp) {
                        com.example.healthsetu.data.local.entities.SyncOperation.CREATE -> SyncOperation.CREATE
                        com.example.healthsetu.data.local.entities.SyncOperation.UPDATE -> SyncOperation.UPDATE
                        com.example.healthsetu.data.local.entities.SyncOperation.DELETE -> SyncOperation.DELETE
                    },
                    errorMessage = e.message ?: "Unknown error",
                    errorCode = null,
                    retryCount = operation.retryCount,
                    timestamp = System.currentTimeMillis()
                )
                errors.add(error)
                
                syncQueueDao.recordFailedAttempt(
                    operation.id,
                    e.message ?: "Unknown error",
                    System.currentTimeMillis()
                )
            }
        }
        
        return SyncResult(
            success = failedCount == 0,
            syncedOperations = syncedCount,
            failedOperations = failedCount,
            errors = errors,
            duration = System.currentTimeMillis() - startTime,
            timestamp = System.currentTimeMillis()
        )
    }
    
    /**
     * Sync a single operation to Firebase
     */
    private suspend fun syncSingleOperation(operation: SyncQueueEntity): Boolean {
        return try {
            val collection = getFirestoreCollection(operation.entityType)
            val documentRef = collection.document(operation.entityId)
            
            val syncOp = com.example.healthsetu.data.local.entities.SyncOperation.valueOf(operation.operation)
            when (syncOp) {
                com.example.healthsetu.data.local.entities.SyncOperation.CREATE, 
                com.example.healthsetu.data.local.entities.SyncOperation.UPDATE -> {
                    @Suppress("UNCHECKED_CAST")
                    val data = gson.fromJson(operation.data, Map::class.java) as Map<String, Any>
                    documentRef.set(data, SetOptions.merge()).await()
                }
                com.example.healthsetu.data.local.entities.SyncOperation.DELETE -> {
                    documentRef.delete().await()
                }
            }
            true
        } catch (e: Exception) {
            firebaseManager.logError(e, "Failed to sync operation: ${operation.id}")
            false
        }
    }
    
    /**
     * Get Firestore collection for entity type
     */
    private fun getFirestoreCollection(entityType: String) = when (entityType) {
        EntityType.VILLAGER.name -> firestore.collection(FirebaseManager.Collections.VILLAGERS)
        EntityType.HEALTH_RECORD.name -> firestore.collection(FirebaseManager.Collections.HEALTH_RECORDS)
        EntityType.EMERGENCY_ALERT.name -> firestore.collection(FirebaseManager.Collections.EMERGENCIES)
        EntityType.VACCINATION_RECORD.name -> firestore.collection(FirebaseManager.Collections.VACCINATIONS)
        else -> firestore.collection("unknown")
    }
    
    /**
     * Update sync status
     */
    private fun updateSyncStatus(update: (SyncStatus) -> SyncStatus) {
        _syncStatus.value = update(_syncStatus.value)
    }
    
    /**
     * Update pending operations count in sync status
     */
    private suspend fun updatePendingOperationsCount() {
        val pendingCount = syncQueueDao.getTotalSyncOperationCount()
        val failedCount = syncQueueDao.getFailedSyncOperationCount()
        updateSyncStatus { 
            it.copy(
                pendingOperations = pendingCount,
                failedOperations = failedCount
            )
        }
    }
}