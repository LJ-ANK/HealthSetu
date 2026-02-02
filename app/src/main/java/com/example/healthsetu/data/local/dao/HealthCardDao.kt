package com.example.healthsetu.data.local.dao

import androidx.room.*
import com.example.healthsetu.data.local.entities.HealthCardEntity
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object for HealthCard operations
 * Provides methods for CRUD operations on health cards with offline sync support
 */
@Dao
interface HealthCardDao {
    
    /**
     * Insert a new health card
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHealthCard(healthCard: HealthCardEntity)
    
    /**
     * Insert multiple health cards
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHealthCards(healthCards: List<HealthCardEntity>)
    
    /**
     * Update an existing health card
     */
    @Update
    suspend fun updateHealthCard(healthCard: HealthCardEntity)
    
    /**
     * Delete a health card
     */
    @Delete
    suspend fun deleteHealthCard(healthCard: HealthCardEntity)
    
    /**
     * Get health card by card ID
     */
    @Query("SELECT * FROM health_cards WHERE card_id = :cardId AND is_deleted = 0")
    suspend fun getHealthCardById(cardId: String): HealthCardEntity?
    
    /**
     * Get health card by villager ID
     */
    @Query("SELECT * FROM health_cards WHERE villager_id = :villagerId AND is_deleted = 0")
    suspend fun getHealthCardByVillagerId(villagerId: String): HealthCardEntity?
    
    /**
     * Observe health card by villager ID (for reactive UI updates)
     */
    @Query("SELECT * FROM health_cards WHERE villager_id = :villagerId AND is_deleted = 0")
    fun observeHealthCardByVillagerId(villagerId: String): Flow<HealthCardEntity?>
    
    /**
     * Get all health cards
     */
    @Query("SELECT * FROM health_cards WHERE is_deleted = 0 ORDER BY last_updated DESC")
    suspend fun getAllHealthCards(): List<HealthCardEntity>
    
    /**
     * Observe all health cards (for reactive UI updates)
     */
    @Query("SELECT * FROM health_cards WHERE is_deleted = 0 ORDER BY last_updated DESC")
    fun observeAllHealthCards(): Flow<List<HealthCardEntity>>
    
    /**
     * Get health cards by blood group (for emergency matching)
     */
    @Query("SELECT * FROM health_cards WHERE blood_group = :bloodGroup AND is_deleted = 0")
    suspend fun getHealthCardsByBloodGroup(bloodGroup: String): List<HealthCardEntity>
    
    /**
     * Search health cards by QR code data
     */
    @Query("SELECT * FROM health_cards WHERE qr_code_data LIKE '%' || :searchTerm || '%' AND is_deleted = 0")
    suspend fun searchHealthCardsByQRData(searchTerm: String): List<HealthCardEntity>
    
    /**
     * Get health cards that need sync
     */
    @Query("SELECT * FROM health_cards WHERE needs_sync = 1 AND is_deleted = 0")
    suspend fun getHealthCardsNeedingSync(): List<HealthCardEntity>
    
    /**
     * Mark health card as needing sync
     */
    @Query("UPDATE health_cards SET needs_sync = 1, updated_at = :timestamp WHERE card_id = :cardId")
    suspend fun markHealthCardForSync(cardId: String, timestamp: Long = System.currentTimeMillis())
    
    /**
     * Mark health card as synced
     */
    @Query("""
        UPDATE health_cards 
        SET needs_sync = 0, 
            last_sync_timestamp = :syncTimestamp,
            sync_version = :syncVersion
        WHERE card_id = :cardId
    """)
    suspend fun markHealthCardAsSynced(cardId: String, syncTimestamp: Long, syncVersion: Int)
    
    /**
     * Soft delete health card (mark as deleted instead of removing)
     */
    @Query("""
        UPDATE health_cards 
        SET is_deleted = 1, 
            needs_sync = 1, 
            updated_at = :timestamp 
        WHERE card_id = :cardId
    """)
    suspend fun softDeleteHealthCard(cardId: String, timestamp: Long = System.currentTimeMillis())
    
    /**
     * Restore soft deleted health card
     */
    @Query("""
        UPDATE health_cards 
        SET is_deleted = 0, 
            needs_sync = 1, 
            updated_at = :timestamp 
        WHERE card_id = :cardId
    """)
    suspend fun restoreHealthCard(cardId: String, timestamp: Long = System.currentTimeMillis())
    
    /**
     * Get count of health cards
     */
    @Query("SELECT COUNT(*) FROM health_cards WHERE is_deleted = 0")
    suspend fun getHealthCardCount(): Int
    
    /**
     * Get count of health cards by blood group
     */
    @Query("SELECT COUNT(*) FROM health_cards WHERE blood_group = :bloodGroup AND is_deleted = 0")
    suspend fun getHealthCardCountByBloodGroup(bloodGroup: String): Int
    
    /**
     * Get health cards updated after a specific timestamp
     */
    @Query("SELECT * FROM health_cards WHERE updated_at > :timestamp AND is_deleted = 0")
    suspend fun getHealthCardsUpdatedAfter(timestamp: Long): List<HealthCardEntity>
    
    /**
     * Update QR code data for a health card
     */
    @Query("""
        UPDATE health_cards 
        SET qr_code_data = :qrCodeData, 
            needs_sync = 1, 
            updated_at = :timestamp 
        WHERE card_id = :cardId
    """)
    suspend fun updateQRCodeData(
        cardId: String, 
        qrCodeData: String, 
        timestamp: Long = System.currentTimeMillis()
    )
    
    /**
     * Batch update sync status for multiple health cards
     */
    @Query("""
        UPDATE health_cards 
        SET needs_sync = 0, 
            last_sync_timestamp = :syncTimestamp 
        WHERE card_id IN (:cardIds)
    """)
    suspend fun batchMarkAsSynced(cardIds: List<String>, syncTimestamp: Long)
    
    /**
     * Get health cards with specific allergies (for emergency alerts)
     */
    @Query("SELECT * FROM health_cards WHERE allergies LIKE '%' || :allergyName || '%' AND is_deleted = 0")
    suspend fun getHealthCardsWithAllergy(allergyName: String): List<HealthCardEntity>
    
    /**
     * Get health cards with specific chronic conditions
     */
    @Query("SELECT * FROM health_cards WHERE chronic_conditions LIKE '%' || :conditionName || '%' AND is_deleted = 0")
    suspend fun getHealthCardsWithCondition(conditionName: String): List<HealthCardEntity>
    
    /**
     * Get health cards with emergency medications
     */
    @Query("SELECT * FROM health_cards WHERE current_medications LIKE '%\"isEmergencyMedication\":true%' AND is_deleted = 0")
    suspend fun getHealthCardsWithEmergencyMedications(): List<HealthCardEntity>
    
    /**
     * Clear all health cards (for testing or data reset)
     */
    @Query("DELETE FROM health_cards")
    suspend fun clearAllHealthCards()
}