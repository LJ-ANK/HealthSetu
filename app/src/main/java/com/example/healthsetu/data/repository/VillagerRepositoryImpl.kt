package com.example.healthsetu.data.repository

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import com.example.healthsetu.data.local.dao.VillagerDao
import com.example.healthsetu.data.local.dao.SyncQueueDao
import com.example.healthsetu.data.local.entities.VillagerEntity
import com.example.healthsetu.data.local.entities.SyncQueueEntity
import javax.inject.Inject
import javax.inject.Singleton
import java.util.UUID

/**
 * Implementation of VillagerRepository providing offline-first data access
 * Handles caching, sync operations, and data expiration
 */
@Singleton
class VillagerRepositoryImpl @Inject constructor(
    private val villagerDao: VillagerDao,
    private val syncQueueDao: SyncQueueDao,
    private val cacheManager: CacheManager
) : VillagerRepository {
    
    override suspend fun insertVillager(villager: VillagerEntity): Result<String> = 
        withContext(Dispatchers.IO) {
            try {
                val timestamp = System.currentTimeMillis()
                val villagerWithTimestamp = villager.copy(
                    createdAt = timestamp,
                    updatedAt = timestamp,
                    needsSync = true
                )
                
                villagerDao.insertVillager(villagerWithTimestamp)
                
                // Add to sync queue
                addToSyncQueue(villager.id, "CREATE")
                
                // Update cache size
                val currentSize = villagerDao.getTotalVillagerCount()
                cacheManager.updateCacheSize(CacheEntityType.VILLAGER, currentSize)
                
                kotlin.Result.success(villager.id)
            } catch (e: Exception) {
                kotlin.Result.failure(e)
            }
        }
    
    override suspend fun updateVillager(villager: VillagerEntity): Result<Unit> = 
        withContext(Dispatchers.IO) {
            try {
                val timestamp = System.currentTimeMillis()
                val updatedVillager = villager.copy(
                    updatedAt = timestamp,
                    needsSync = true
                )
                
                villagerDao.updateVillager(updatedVillager)
                
                // Add to sync queue
                addToSyncQueue(villager.id, "UPDATE")
                
                kotlin.Result.success(Unit)
            } catch (e: Exception) {
                kotlin.Result.failure(e)
            }
        }
    
    override suspend fun deleteVillager(villagerId: String): Result<Unit> = 
        withContext(Dispatchers.IO) {
            try {
                val timestamp = System.currentTimeMillis()
                villagerDao.softDeleteVillager(villagerId, timestamp)
                
                // Add to sync queue
                addToSyncQueue(villagerId, "DELETE")
                
                // Update cache size
                val currentSize = villagerDao.getTotalVillagerCount()
                cacheManager.updateCacheSize(CacheEntityType.VILLAGER, currentSize)
                
                kotlin.Result.success(Unit)
            } catch (e: Exception) {
                kotlin.Result.failure(e)
            }
        }
    
    override suspend fun getVillagerById(villagerId: String): Result<VillagerEntity?> = 
        withContext(Dispatchers.IO) {
            try {
                val villager = villagerDao.getVillagerById(villagerId)
                kotlin.Result.success(villager)
            } catch (e: Exception) {
                kotlin.Result.failure(e)
            }
        }
    
    override fun getVillagerByIdFlow(villagerId: String): Flow<VillagerEntity?> {
        return villagerDao.getVillagerByIdFlow(villagerId)
    }
    
    override fun getAllVillagersFlow(): Flow<List<VillagerEntity>> {
        return villagerDao.getAllVillagersFlow()
    }
    
    override fun getHighRiskVillagersFlow(): Flow<List<VillagerEntity>> {
        return villagerDao.getHighRiskVillagersFlow()
    }
    
    override suspend fun searchVillagers(query: String): Result<List<VillagerEntity>> = 
        withContext(Dispatchers.IO) {
            try {
                val results = if (query.isBlank()) {
                    villagerDao.getAllVillagers()
                } else {
                    villagerDao.searchVillagers(query.trim())
                }
                kotlin.Result.success(results)
            } catch (e: Exception) {
                kotlin.Result.failure(e)
            }
        }
    
    override fun searchVillagersFlow(query: String): Flow<List<VillagerEntity>> {
        return if (query.isBlank()) {
            villagerDao.getAllVillagersFlow()
        } else {
            villagerDao.searchVillagersFlow(query.trim())
        }
    }
    
    override suspend fun getVillagersByAgeRange(minAge: Int, maxAge: Int): Result<List<VillagerEntity>> = 
        withContext(Dispatchers.IO) {
            try {
                val results = villagerDao.getVillagersByAgeRange(minAge, maxAge)
                kotlin.Result.success(results)
            } catch (e: Exception) {
                kotlin.Result.failure(e)
            }
        }
    
    override suspend fun getVillagersByLocation(
        village: String?, 
        district: String?, 
        state: String?
    ): Result<List<VillagerEntity>> = withContext(Dispatchers.IO) {
        try {
            val results = when {
                !village.isNullOrBlank() -> villagerDao.getVillagersByVillage(village)
                !district.isNullOrBlank() -> villagerDao.getVillagersByDistrict(district)
                !state.isNullOrBlank() -> villagerDao.getVillagersByState(state)
                else -> villagerDao.getAllVillagers()
            }
            kotlin.Result.success(results)
        } catch (e: Exception) {
            kotlin.Result.failure(e)
        }
    }
    
    override suspend fun getVillagerByHealthCardId(healthCardId: String): Result<VillagerEntity?> = 
        withContext(Dispatchers.IO) {
            try {
                val villager = villagerDao.getVillagerByHealthCardId(healthCardId)
                kotlin.Result.success(villager)
            } catch (e: Exception) {
                kotlin.Result.failure(e)
            }
        }
    
    override suspend fun getVillagerByPhoneNumber(phoneNumber: String): Result<VillagerEntity?> = 
        withContext(Dispatchers.IO) {
            try {
                val villager = villagerDao.getVillagerByPhoneNumber(phoneNumber)
                kotlin.Result.success(villager)
            } catch (e: Exception) {
                kotlin.Result.failure(e)
            }
        }
    
    override suspend fun getHighRiskVillagers(): Result<List<VillagerEntity>> = 
        withContext(Dispatchers.IO) {
            try {
                val results = villagerDao.getHighRiskVillagers()
                kotlin.Result.success(results)
            } catch (e: Exception) {
                kotlin.Result.failure(e)
            }
        }
    
    override suspend fun updateHighRiskStatus(villagerId: String, isHighRisk: Boolean): Result<Unit> = 
        withContext(Dispatchers.IO) {
            try {
                val timestamp = System.currentTimeMillis()
                villagerDao.updateHighRiskStatus(villagerId, isHighRisk, timestamp)
                
                // Add to sync queue
                addToSyncQueue(villagerId, "UPDATE")
                
                kotlin.Result.success(Unit)
            } catch (e: Exception) {
                kotlin.Result.failure(e)
            }
        }
    
    override suspend fun getTotalVillagerCount(): Result<Int> = 
        withContext(Dispatchers.IO) {
            try {
                val count = villagerDao.getTotalVillagerCount()
                kotlin.Result.success(count)
            } catch (e: Exception) {
                kotlin.Result.failure(e)
            }
        }
    
    override suspend fun getVillagerCountByHealthWorker(healthWorkerId: String): Result<Int> = 
        withContext(Dispatchers.IO) {
            try {
                val count = villagerDao.getVillagerCountByHealthWorker(healthWorkerId)
                kotlin.Result.success(count)
            } catch (e: Exception) {
                kotlin.Result.failure(e)
            }
        }
    
    override suspend fun getVillageDistribution(): Result<Map<String, Int>> = 
        withContext(Dispatchers.IO) {
            try {
                val distribution = villagerDao.getVillageDistribution()
                    .associate { it.village to it.count }
                kotlin.Result.success(distribution)
            } catch (e: Exception) {
                kotlin.Result.failure(e)
            }
        }
    
    override suspend fun getGenderDistribution(): Result<Map<String, Int>> = 
        withContext(Dispatchers.IO) {
            try {
                val distribution = villagerDao.getGenderDistribution()
                    .associate { it.gender to it.count }
                kotlin.Result.success(distribution)
            } catch (e: Exception) {
                kotlin.Result.failure(e)
            }
        }
    
    override suspend fun getVillagersNeedingSync(): Result<List<VillagerEntity>> = 
        withContext(Dispatchers.IO) {
            try {
                val results = villagerDao.getVillagersNeedingSync()
                kotlin.Result.success(results)
            } catch (e: Exception) {
                kotlin.Result.failure(e)
            }
        }
    
    override suspend fun markVillagerSynced(villagerId: String): Result<Unit> = 
        withContext(Dispatchers.IO) {
            try {
                val timestamp = System.currentTimeMillis()
                villagerDao.markVillagerSynced(villagerId, timestamp)
                kotlin.Result.success(Unit)
            } catch (e: Exception) {
                kotlin.Result.failure(e)
            }
        }
    
    override suspend fun markVillagerForSync(villagerId: String): Result<Unit> = 
        withContext(Dispatchers.IO) {
            try {
                val timestamp = System.currentTimeMillis()
                villagerDao.markVillagerForSync(villagerId, timestamp)
                
                // Add to sync queue
                addToSyncQueue(villagerId, "UPDATE")
                
                kotlin.Result.success(Unit)
            } catch (e: Exception) {
                kotlin.Result.failure(e)
            }
        }
    
    override suspend fun refreshCache(): Result<Unit> = 
        withContext(Dispatchers.IO) {
            try {
                // Update cache refresh timestamp
                cacheManager.updateCacheRefreshTimestamp(CacheEntityType.VILLAGER)
                
                // Update cache size
                val currentSize = villagerDao.getTotalVillagerCount()
                cacheManager.updateCacheSize(CacheEntityType.VILLAGER, currentSize)
                
                kotlin.Result.success(Unit)
            } catch (e: Exception) {
                kotlin.Result.failure(e)
            }
        }
    
    override suspend fun clearExpiredCache(): Result<Unit> = 
        withContext(Dispatchers.IO) {
            try {
                val cutoffTimestamp = cacheManager.getCacheExpiryTimestamp(CacheEntityType.VILLAGER)
                val deletedCount = villagerDao.cleanupDeletedVillagers(cutoffTimestamp)
                
                // Update cache size
                val currentSize = villagerDao.getTotalVillagerCount()
                cacheManager.updateCacheSize(CacheEntityType.VILLAGER, currentSize)
                
                kotlin.Result.success(Unit)
            } catch (e: Exception) {
                kotlin.Result.failure(e)
            }
        }
    
    override suspend fun getCacheStatus(): Result<CacheStatus> = 
        withContext(Dispatchers.IO) {
            try {
                val totalCached = villagerDao.getTotalVillagerCount()
                val pendingSync = villagerDao.getVillagersNeedingSync().size
                val cacheStats = cacheManager.getCacheStatistics()
                
                val status = CacheStatus(
                    totalCachedVillagers = totalCached,
                    lastRefreshTimestamp = cacheStats.lastVillagerRefresh,
                    expiredEntries = 0, // Would need additional query to calculate
                    pendingSyncCount = pendingSync
                )
                
                kotlin.Result.success(status)
            } catch (e: Exception) {
                kotlin.Result.failure(e)
            }
        }
    
    /**
     * Helper function to add operations to sync queue
     */
    private suspend fun addToSyncQueue(entityId: String, operation: String) {
        try {
            val priority = when (operation) {
                "DELETE" -> 70
                "UPDATE" -> 60
                "CREATE" -> 50
                else -> 40
            }
            
            val syncOperation = SyncQueueEntity(
                id = UUID.randomUUID().toString(),
                entityType = "VILLAGER",
                entityId = entityId,
                operation = operation,
                priority = priority,
                timestamp = System.currentTimeMillis(),
                requiresNetwork = true,
                retryCount = 0,
                maxRetries = 3,
                data = "{}"
            )
            
            syncQueueDao.insertSyncOperation(syncOperation)
        } catch (e: Exception) {
            // Log error but don't fail the main operation
            // In production, you might want to use a proper logging framework
        }
    }
}