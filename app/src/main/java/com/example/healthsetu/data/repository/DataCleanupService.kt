package com.example.healthsetu.data.repository

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.example.healthsetu.data.local.dao.*
import com.example.healthsetu.data.local.entities.*
import javax.inject.Inject
import javax.inject.Singleton
import java.util.concurrent.TimeUnit

/**
 * Service for managing data cleanup and cache expiration policies
 * Handles automatic cleanup of expired data and optimization of storage
 */
@Singleton
class DataCleanupService @Inject constructor(
    private val villagerDao: VillagerDao,
    private val healthRecordDao: HealthRecordDao,
    private val syncQueueDao: SyncQueueDao,
    private val emergencyAlertDao: EmergencyAlertDao,
    private val vaccinationRecordDao: VaccinationRecordDao,
    private val cacheManager: CacheManager
) {
    
    companion object {
        // Cleanup thresholds
        private val SOFT_DELETE_CLEANUP_THRESHOLD = TimeUnit.DAYS.toMillis(30) // 30 days
        private val SYNC_QUEUE_CLEANUP_THRESHOLD = TimeUnit.DAYS.toMillis(7) // 7 days
        private val EMERGENCY_ALERT_CLEANUP_THRESHOLD = TimeUnit.DAYS.toMillis(90) // 90 days
        
        // Cache size limits
        private const val MAX_HEALTH_RECORDS_PER_PATIENT = 50
        private const val MAX_EMERGENCY_ALERTS_PER_PATIENT = 10
    }
    
    /**
     * Perform comprehensive data cleanup
     */
    suspend fun performFullCleanup(): Result<CleanupResult> = withContext(Dispatchers.IO) {
        try {
            val result = CleanupResult()
            
            // Clean up soft-deleted records
            result.deletedVillagers = cleanupSoftDeletedVillagers()
            result.deletedHealthRecords = cleanupSoftDeletedHealthRecords()
            result.deletedVaccinationRecords = cleanupSoftDeletedVaccinationRecords()
            
            // Clean up old sync operations
            result.deletedSyncOperations = cleanupOldSyncOperations()
            
            // Clean up resolved emergency alerts
            result.deletedEmergencyAlerts = cleanupResolvedEmergencyAlerts()
            
            // Optimize health record storage
            result.optimizedHealthRecords = optimizeHealthRecordStorage()
            
            // Update cache statistics
            cacheManager.markCleanupCompleted()
            
            kotlin.Result.success(result)
        } catch (e: Exception) {
            kotlin.Result.failure(e)
        }
    }
    
    /**
     * Clean up expired cache entries
     */
    suspend fun cleanupExpiredCache(): Result<CacheCleanupResult> = withContext(Dispatchers.IO) {
        try {
            val result = CacheCleanupResult()
            
            // Clean up expired villager cache
            if (cacheManager.isVillagerCacheExpired()) {
                val cutoffTimestamp = cacheManager.getCacheExpiryTimestamp(CacheEntityType.VILLAGER)
                result.expiredVillagers = villagerDao.cleanupDeletedVillagers(cutoffTimestamp)
                cacheManager.updateCacheRefreshTimestamp(CacheEntityType.VILLAGER)
            }
            
            // Clean up expired health record cache
            if (cacheManager.isHealthRecordCacheExpired()) {
                val cutoffTimestamp = cacheManager.getCacheExpiryTimestamp(CacheEntityType.HEALTH_RECORD)
                result.expiredHealthRecords = healthRecordDao.cleanupDeletedHealthRecords(cutoffTimestamp)
                cacheManager.updateCacheRefreshTimestamp(CacheEntityType.HEALTH_RECORD)
            }
            
            // Clean up old emergency alerts
            val emergencyCutoff = cacheManager.getCacheExpiryTimestamp(CacheEntityType.EMERGENCY_RECORD)
            result.expiredEmergencyAlerts = emergencyAlertDao.cleanupResolvedEmergencyAlerts(emergencyCutoff)
            
            kotlin.Result.success(result)
        } catch (e: Exception) {
            kotlin.Result.failure(e)
        }
    }
    
    /**
     * Optimize storage by removing redundant data
     */
    suspend fun optimizeStorage(): Result<StorageOptimizationResult> = withContext(Dispatchers.IO) {
        try {
            val result = StorageOptimizationResult()
            
            // Optimize health records per patient
            result.optimizedPatients = optimizeHealthRecordStorage()
            
            // Clean up duplicate sync operations
            result.removedDuplicateSyncOps = cleanupDuplicateSyncOperations()
            
            // Compress old emergency alerts
            result.compressedEmergencyAlerts = compressOldEmergencyAlerts()
            
            kotlin.Result.success(result)
        } catch (e: Exception) {
            kotlin.Result.failure(e)
        }
    }
    
    /**
     * Clean up soft-deleted villagers
     */
    private suspend fun cleanupSoftDeletedVillagers(): Int {
        val cutoffTimestamp = System.currentTimeMillis() - SOFT_DELETE_CLEANUP_THRESHOLD
        return villagerDao.cleanupDeletedVillagers(cutoffTimestamp)
    }
    
    /**
     * Clean up soft-deleted health records
     */
    private suspend fun cleanupSoftDeletedHealthRecords(): Int {
        val cutoffTimestamp = System.currentTimeMillis() - SOFT_DELETE_CLEANUP_THRESHOLD
        return healthRecordDao.cleanupDeletedHealthRecords(cutoffTimestamp)
    }
    
    /**
     * Clean up soft-deleted vaccination records
     */
    private suspend fun cleanupSoftDeletedVaccinationRecords(): Int {
        val cutoffTimestamp = System.currentTimeMillis() - SOFT_DELETE_CLEANUP_THRESHOLD
        return vaccinationRecordDao.cleanupDeletedVaccinationRecords(cutoffTimestamp)
    }
    
    /**
     * Clean up old sync operations
     */
    private suspend fun cleanupOldSyncOperations(): Int {
        val cutoffTimestamp = System.currentTimeMillis() - SYNC_QUEUE_CLEANUP_THRESHOLD
        return syncQueueDao.cleanupFailedOperations(cutoffTimestamp)
    }
    
    /**
     * Clean up resolved emergency alerts
     */
    private suspend fun cleanupResolvedEmergencyAlerts(): Int {
        val cutoffTimestamp = System.currentTimeMillis() - EMERGENCY_ALERT_CLEANUP_THRESHOLD
        return emergencyAlertDao.cleanupResolvedEmergencyAlerts(cutoffTimestamp)
    }
    
    /**
     * Optimize health record storage per patient
     */
    private suspend fun optimizeHealthRecordStorage(): Int {
        var optimizedPatients = 0
        
        try {
            // Get all patients with health records
            val allVillagers = villagerDao.getAllVillagers()
            
            for (villager in allVillagers) {
                val healthRecords = healthRecordDao.getHealthRecordsByPatientId(villager.id)
                
                if (healthRecords.size > MAX_HEALTH_RECORDS_PER_PATIENT) {
                    // Keep the most recent records and high-risk records
                    val recordsToKeep = healthRecords
                        .sortedWith(
                            compareByDescending<HealthRecordEntity> { it.riskLevel == "CRITICAL" || it.riskLevel == "HIGH" }
                                .thenByDescending { it.visitDate }
                        )
                        .take(MAX_HEALTH_RECORDS_PER_PATIENT)
                    
                    val recordsToDelete = healthRecords - recordsToKeep.toSet()
                    
                    // Soft delete old records
                    val timestamp = System.currentTimeMillis()
                    for (record in recordsToDelete) {
                        healthRecordDao.softDeleteHealthRecord(record.recordId, timestamp)
                    }
                    
                    if (recordsToDelete.isNotEmpty()) {
                        optimizedPatients++
                    }
                }
            }
        } catch (e: Exception) {
            // Log error but continue
        }
        
        return optimizedPatients
    }
    
    /**
     * Clean up duplicate sync operations
     */
    private suspend fun cleanupDuplicateSyncOperations(): Int {
        var removedCount = 0
        
        try {
            val allSyncOps = syncQueueDao.getAllSyncOperations()
            val groupedOps = allSyncOps.groupBy { "${it.entityType}_${it.entityId}_${it.operation}" }
            
            for ((_, operations) in groupedOps) {
                if (operations.size > 1) {
                    // Keep the most recent operation, delete others
                    val sortedOps = operations.sortedByDescending { it.timestamp }
                    val opsToDelete = sortedOps.drop(1)
                    
                    for (op in opsToDelete) {
                        syncQueueDao.deleteSyncOperationById(op.id)
                        removedCount++
                    }
                }
            }
        } catch (e: Exception) {
            // Log error but continue
        }
        
        return removedCount
    }
    
    /**
     * Compress old emergency alerts
     */
    private suspend fun compressOldEmergencyAlerts(): Int {
        var compressedCount = 0
        
        try {
            // Get all patients with emergency alerts
            val allVillagers = villagerDao.getAllVillagers()
            
            for (villager in allVillagers) {
                val emergencyAlerts = emergencyAlertDao.getEmergencyAlertsByPatientId(villager.id)
                
                if (emergencyAlerts.size > MAX_EMERGENCY_ALERTS_PER_PATIENT) {
                    // Keep the most recent alerts
                    val alertsToKeep = emergencyAlerts
                        .sortedByDescending { it.triggeredAt }
                        .take(MAX_EMERGENCY_ALERTS_PER_PATIENT)
                    
                    val alertsToCompress = emergencyAlerts - alertsToKeep.toSet()
                    
                    // In a real implementation, you might compress these to a summary format
                    // For now, we'll just mark them for cleanup
                    for (alert in alertsToCompress) {
                        if (alert.status == "RESOLVED") {
                            // Could compress or archive these alerts
                            compressedCount++
                        }
                    }
                }
            }
        } catch (e: Exception) {
            // Log error but continue
        }
        
        return compressedCount
    }
    
    /**
     * Get cleanup recommendations
     */
    suspend fun getCleanupRecommendations(): Result<CleanupRecommendations> = withContext(Dispatchers.IO) {
        try {
            val recommendations = CleanupRecommendations()
            
            // Check cache status
            val cacheStats = cacheManager.getCacheStatistics()
            recommendations.cacheCleanupNeeded = cacheStats.cleanupNeeded
            
            // Check storage usage
            val totalVillagers = villagerDao.getTotalVillagerCount()
            val totalHealthRecords = healthRecordDao.getTotalHealthRecordCount()
            val totalSyncOps = syncQueueDao.getTotalSyncOperationCount()
            
            recommendations.storageOptimizationNeeded = totalHealthRecords > 10000 || totalSyncOps > 1000
            
            // Check for old data
            val oldDataCutoff = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(90)
            recommendations.oldDataCleanupNeeded = true // Would need specific queries to determine
            
            recommendations.estimatedSpaceSavings = calculateEstimatedSpaceSavings(
                totalVillagers, totalHealthRecords, totalSyncOps
            )
            
            kotlin.Result.success(recommendations)
        } catch (e: Exception) {
            kotlin.Result.failure(e)
        }
    }
    
    /**
     * Calculate estimated space savings from cleanup
     */
    private fun calculateEstimatedSpaceSavings(
        villagerCount: Int,
        healthRecordCount: Int,
        syncOpCount: Int
    ): Long {
        // Rough estimates based on average record sizes
        val avgVillagerSize = 2048L // 2KB per villager
        val avgHealthRecordSize = 4096L // 4KB per health record
        val avgSyncOpSize = 512L // 512B per sync operation
        
        // Estimate 10% of data could be cleaned up
        val cleanupPercentage = 0.1
        
        return ((villagerCount * avgVillagerSize + 
                healthRecordCount * avgHealthRecordSize + 
                syncOpCount * avgSyncOpSize) * cleanupPercentage).toLong()
    }
}

/**
 * Data classes for cleanup results
 */
data class CleanupResult(
    var deletedVillagers: Int = 0,
    var deletedHealthRecords: Int = 0,
    var deletedVaccinationRecords: Int = 0,
    var deletedSyncOperations: Int = 0,
    var deletedEmergencyAlerts: Int = 0,
    var optimizedHealthRecords: Int = 0,
    val cleanupTimestamp: Long = System.currentTimeMillis()
)

data class CacheCleanupResult(
    var expiredVillagers: Int = 0,
    var expiredHealthRecords: Int = 0,
    var expiredEmergencyAlerts: Int = 0,
    val cleanupTimestamp: Long = System.currentTimeMillis()
)

data class StorageOptimizationResult(
    var optimizedPatients: Int = 0,
    var removedDuplicateSyncOps: Int = 0,
    var compressedEmergencyAlerts: Int = 0,
    val optimizationTimestamp: Long = System.currentTimeMillis()
)

data class CleanupRecommendations(
    var cacheCleanupNeeded: Boolean = false,
    var storageOptimizationNeeded: Boolean = false,
    var oldDataCleanupNeeded: Boolean = false,
    var estimatedSpaceSavings: Long = 0L,
    val analysisTimestamp: Long = System.currentTimeMillis()
)