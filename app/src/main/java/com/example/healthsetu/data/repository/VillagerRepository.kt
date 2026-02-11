package com.example.healthsetu.data.repository

import kotlinx.coroutines.flow.Flow
import com.example.healthsetu.data.local.entities.VillagerEntity

/**
 * Repository interface for Villager data access
 * Provides offline-first data access with caching and sync capabilities
 */
interface VillagerRepository {
    
    // Basic CRUD Operations
    suspend fun insertVillager(villager: VillagerEntity): Result<String>
    suspend fun updateVillager(villager: VillagerEntity): Result<Unit>
    suspend fun deleteVillager(villagerId: String): Result<Unit>
    suspend fun getVillagerById(villagerId: String): Result<VillagerEntity?>
    
    // Flow-based operations for reactive UI
    fun getVillagerByIdFlow(villagerId: String): Flow<VillagerEntity?>
    fun getAllVillagersFlow(): Flow<List<VillagerEntity>>
    fun getHighRiskVillagersFlow(): Flow<List<VillagerEntity>>
    
    // Search and filtering
    suspend fun searchVillagers(query: String): Result<List<VillagerEntity>>
    fun searchVillagersFlow(query: String): Flow<List<VillagerEntity>>
    suspend fun getVillagersByAgeRange(minAge: Int, maxAge: Int): Result<List<VillagerEntity>>
    suspend fun getVillagersByLocation(village: String?, district: String?, state: String?): Result<List<VillagerEntity>>
    
    // Health card operations
    suspend fun getVillagerByHealthCardId(healthCardId: String): Result<VillagerEntity?>
    suspend fun getVillagerByPhoneNumber(phoneNumber: String): Result<VillagerEntity?>
    
    // Risk assessment
    suspend fun getHighRiskVillagers(): Result<List<VillagerEntity>>
    suspend fun updateHighRiskStatus(villagerId: String, isHighRisk: Boolean): Result<Unit>
    
    // Analytics and statistics
    suspend fun getTotalVillagerCount(): Result<Int>
    suspend fun getVillagerCountByHealthWorker(healthWorkerId: String): Result<Int>
    suspend fun getVillageDistribution(): Result<Map<String, Int>>
    suspend fun getGenderDistribution(): Result<Map<String, Int>>
    
    // Sync operations
    suspend fun getVillagersNeedingSync(): Result<List<VillagerEntity>>
    suspend fun markVillagerSynced(villagerId: String): Result<Unit>
    suspend fun markVillagerForSync(villagerId: String): Result<Unit>
    
    // Cache management
    suspend fun refreshCache(): Result<Unit>
    suspend fun clearExpiredCache(): Result<Unit>
    suspend fun getCacheStatus(): Result<CacheStatus>
}

/**
 * Data class representing cache status
 */
data class CacheStatus(
    val totalCachedVillagers: Int,
    val lastRefreshTimestamp: Long,
    val expiredEntries: Int,
    val pendingSyncCount: Int
)