package com.example.healthsetu.data.local.dao

import androidx.room.*
import kotlinx.coroutines.flow.Flow
import com.example.healthsetu.data.local.entities.VillagerEntity

/**
 * Data Access Object for Villager entities
 * Provides methods for CRUD operations and queries
 */
@Dao
interface VillagerDao {
    
    // Basic CRUD Operations
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVillager(villager: VillagerEntity): Long
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVillagers(villagers: List<VillagerEntity>): List<Long>
    
    @Update
    suspend fun updateVillager(villager: VillagerEntity): Int
    
    @Delete
    suspend fun deleteVillager(villager: VillagerEntity): Int
    
    @Query("DELETE FROM villagers WHERE id = :villagerId")
    suspend fun deleteVillagerById(villagerId: String): Int
    
    // Soft delete (mark as deleted)
    @Query("UPDATE villagers SET is_deleted = 1, needs_sync = 1, updated_at = :timestamp WHERE id = :villagerId")
    suspend fun softDeleteVillager(villagerId: String, timestamp: Long): Int
    
    // Query Operations
    @Query("SELECT * FROM villagers WHERE id = :villagerId AND is_deleted = 0")
    suspend fun getVillagerById(villagerId: String): VillagerEntity?
    
    @Query("SELECT * FROM villagers WHERE id = :villagerId AND is_deleted = 0")
    fun getVillagerByIdFlow(villagerId: String): Flow<VillagerEntity?>
    
    @Query("SELECT * FROM villagers WHERE is_deleted = 0 ORDER BY name ASC")
    suspend fun getAllVillagers(): List<VillagerEntity>
    
    @Query("SELECT * FROM villagers WHERE is_deleted = 0 ORDER BY name ASC")
    fun getAllVillagersFlow(): Flow<List<VillagerEntity>>
    
    @Query("SELECT * FROM villagers WHERE health_card_id = :healthCardId AND is_deleted = 0")
    suspend fun getVillagerByHealthCardId(healthCardId: String): VillagerEntity?
    
    @Query("SELECT * FROM villagers WHERE phone_number = :phoneNumber AND is_deleted = 0")
    suspend fun getVillagerByPhoneNumber(phoneNumber: String): VillagerEntity?
    
    // Search Operations
    @Query("""
        SELECT * FROM villagers 
        WHERE (name LIKE '%' || :searchQuery || '%' 
               OR phone_number LIKE '%' || :searchQuery || '%'
               OR health_card_id LIKE '%' || :searchQuery || '%')
        AND is_deleted = 0
        ORDER BY name ASC
    """)
    suspend fun searchVillagers(searchQuery: String): List<VillagerEntity>
    
    @Query("""
        SELECT * FROM villagers 
        WHERE (name LIKE '%' || :searchQuery || '%' 
               OR phone_number LIKE '%' || :searchQuery || '%'
               OR health_card_id LIKE '%' || :searchQuery || '%')
        AND is_deleted = 0
        ORDER BY name ASC
    """)
    fun searchVillagersFlow(searchQuery: String): Flow<List<VillagerEntity>>
    
    // High Risk Patients
    @Query("SELECT * FROM villagers WHERE is_high_risk = 1 AND is_deleted = 0 ORDER BY updated_at DESC")
    suspend fun getHighRiskVillagers(): List<VillagerEntity>
    
    @Query("SELECT * FROM villagers WHERE is_high_risk = 1 AND is_deleted = 0 ORDER BY updated_at DESC")
    fun getHighRiskVillagersFlow(): Flow<List<VillagerEntity>>
    
    @Query("UPDATE villagers SET is_high_risk = :isHighRisk, needs_sync = 1, updated_at = :timestamp WHERE id = :villagerId")
    suspend fun updateHighRiskStatus(villagerId: String, isHighRisk: Boolean, timestamp: Long): Int
    
    // Sync Operations
    @Query("SELECT * FROM villagers WHERE needs_sync = 1 ORDER BY updated_at ASC")
    suspend fun getVillagersNeedingSync(): List<VillagerEntity>
    
    @Query("UPDATE villagers SET needs_sync = 0, last_sync_timestamp = :timestamp WHERE id = :villagerId")
    suspend fun markVillagerSynced(villagerId: String, timestamp: Long): Int
    
    @Query("UPDATE villagers SET needs_sync = 1, updated_at = :timestamp WHERE id = :villagerId")
    suspend fun markVillagerForSync(villagerId: String, timestamp: Long): Int
    
    @Query("UPDATE villagers SET sync_version = :version WHERE id = :villagerId")
    suspend fun updateSyncVersion(villagerId: String, version: Int): Int
    
    // Statistics and Analytics
    @Query("SELECT COUNT(*) FROM villagers WHERE is_deleted = 0")
    suspend fun getTotalVillagerCount(): Int
    
    @Query("SELECT COUNT(*) FROM villagers WHERE is_high_risk = 1 AND is_deleted = 0")
    suspend fun getHighRiskVillagerCount(): Int
    
    @Query("SELECT COUNT(*) FROM villagers WHERE created_by = :healthWorkerId AND is_deleted = 0")
    suspend fun getVillagerCountByHealthWorker(healthWorkerId: String): Int
    
    @Query("""
        SELECT v.village, COUNT(*) as count 
        FROM villagers v
        WHERE v.is_deleted = 0 
        GROUP BY v.village
    """)
    suspend fun getVillageDistribution(): List<VillageCount>
    
    @Query("""
        SELECT gender, COUNT(*) as count 
        FROM villagers 
        WHERE is_deleted = 0 
        GROUP BY gender
    """)
    suspend fun getGenderDistribution(): List<GenderCount>
    
    // Age-based queries
    @Query("""
        SELECT * FROM villagers 
        WHERE age BETWEEN :minAge AND :maxAge 
        AND is_deleted = 0 
        ORDER BY age ASC
    """)
    suspend fun getVillagersByAgeRange(minAge: Int, maxAge: Int): List<VillagerEntity>
    
    // Recent additions
    @Query("""
        SELECT * FROM villagers 
        WHERE created_at >= :sinceTimestamp 
        AND is_deleted = 0 
        ORDER BY created_at DESC
    """)
    suspend fun getRecentlyAddedVillagers(sinceTimestamp: Long): List<VillagerEntity>
    
    // Location-based queries
    @Query("SELECT * FROM villagers WHERE village = :village AND is_deleted = 0 ORDER BY name ASC")
    suspend fun getVillagersByVillage(village: String): List<VillagerEntity>
    
    @Query("SELECT * FROM villagers WHERE district = :district AND is_deleted = 0 ORDER BY village ASC, name ASC")
    suspend fun getVillagersByDistrict(district: String): List<VillagerEntity>
    
    @Query("SELECT * FROM villagers WHERE state = :state AND is_deleted = 0 ORDER BY district ASC, village ASC, name ASC")
    suspend fun getVillagersByState(state: String): List<VillagerEntity>
    
    @Query("SELECT DISTINCT village FROM villagers WHERE district = :district AND is_deleted = 0 ORDER BY village ASC")
    suspend fun getVillagesInDistrict(district: String): List<String>
    
    @Query("SELECT DISTINCT district FROM villagers WHERE state = :state AND is_deleted = 0 ORDER BY district ASC")
    suspend fun getDistrictsInState(state: String): List<String>
    
    // Cleanup operations
    @Query("DELETE FROM villagers WHERE is_deleted = 1 AND updated_at < :cutoffTimestamp")
    suspend fun cleanupDeletedVillagers(cutoffTimestamp: Long): Int
}

/**
 * Data class for village distribution query results
 */
data class VillageCount(
    val village: String,
    val count: Int
)

/**
 * Data class for gender distribution query results
 */
data class GenderCount(
    val gender: String,
    val count: Int
)