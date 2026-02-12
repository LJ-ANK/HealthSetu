package com.example.healthsetu.data.repository

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton
import java.util.concurrent.TimeUnit

/**
 * Cache manager for handling data expiration and cleanup policies
 * Manages offline data lifecycle and storage optimization
 */
@Singleton
class CacheManager @Inject constructor(
    private val context: Context
) {
    
    private val prefs: SharedPreferences = context.getSharedPreferences(
        "healthsetu_cache_prefs", 
        Context.MODE_PRIVATE
    )
    
    companion object {
        // Cache expiration times
        private val VILLAGER_CACHE_EXPIRY = TimeUnit.DAYS.toMillis(7) // 7 days
        private val HEALTH_RECORD_CACHE_EXPIRY = TimeUnit.DAYS.toMillis(30) // 30 days
        private val EMERGENCY_RECORD_CACHE_EXPIRY = TimeUnit.DAYS.toMillis(90) // 90 days
        private val VACCINATION_RECORD_CACHE_EXPIRY = TimeUnit.DAYS.toMillis(365) // 1 year
        
        // Cache size limits
        private const val MAX_CACHED_VILLAGERS = 1000
        private const val MAX_CACHED_HEALTH_RECORDS = 5000
        private const val MAX_CACHED_EMERGENCY_RECORDS = 500
        
        // Preference keys
        private const val KEY_LAST_CLEANUP = "last_cleanup_timestamp"
        private const val KEY_LAST_VILLAGER_REFRESH = "last_villager_refresh"
        private const val KEY_LAST_HEALTH_RECORD_REFRESH = "last_health_record_refresh"
        private const val KEY_CACHE_SIZE_VILLAGERS = "cache_size_villagers"
        private const val KEY_CACHE_SIZE_HEALTH_RECORDS = "cache_size_health_records"
    }
    
    /**
     * Check if villager cache is expired
     */
    fun isVillagerCacheExpired(): Boolean {
        val lastRefresh = prefs.getLong(KEY_LAST_VILLAGER_REFRESH, 0)
        return System.currentTimeMillis() - lastRefresh > VILLAGER_CACHE_EXPIRY
    }
    
    /**
     * Check if health record cache is expired
     */
    fun isHealthRecordCacheExpired(): Boolean {
        val lastRefresh = prefs.getLong(KEY_LAST_HEALTH_RECORD_REFRESH, 0)
        return System.currentTimeMillis() - lastRefresh > HEALTH_RECORD_CACHE_EXPIRY
    }
    
    /**
     * Check if specific record is expired based on its timestamp
     */
    fun isRecordExpired(recordTimestamp: Long, entityType: CacheEntityType): Boolean {
        val expiryTime = when (entityType) {
            CacheEntityType.VILLAGER -> VILLAGER_CACHE_EXPIRY
            CacheEntityType.HEALTH_RECORD -> HEALTH_RECORD_CACHE_EXPIRY
            CacheEntityType.EMERGENCY_RECORD -> EMERGENCY_RECORD_CACHE_EXPIRY
            CacheEntityType.VACCINATION_RECORD -> VACCINATION_RECORD_CACHE_EXPIRY
        }
        return System.currentTimeMillis() - recordTimestamp > expiryTime
    }
    
    /**
     * Update cache refresh timestamp
     */
    suspend fun updateCacheRefreshTimestamp(entityType: CacheEntityType) = withContext(Dispatchers.IO) {
        val key = when (entityType) {
            CacheEntityType.VILLAGER -> KEY_LAST_VILLAGER_REFRESH
            CacheEntityType.HEALTH_RECORD -> KEY_LAST_HEALTH_RECORD_REFRESH
            else -> return@withContext
        }
        
        prefs.edit()
            .putLong(key, System.currentTimeMillis())
            .apply()
    }
    
    /**
     * Update cache size tracking
     */
    suspend fun updateCacheSize(entityType: CacheEntityType, size: Int) = withContext(Dispatchers.IO) {
        val key = when (entityType) {
            CacheEntityType.VILLAGER -> KEY_CACHE_SIZE_VILLAGERS
            CacheEntityType.HEALTH_RECORD -> KEY_CACHE_SIZE_HEALTH_RECORDS
            else -> return@withContext
        }
        
        prefs.edit()
            .putInt(key, size)
            .apply()
    }
    
    /**
     * Get cache size for entity type
     */
    fun getCacheSize(entityType: CacheEntityType): Int {
        val key = when (entityType) {
            CacheEntityType.VILLAGER -> KEY_CACHE_SIZE_VILLAGERS
            CacheEntityType.HEALTH_RECORD -> KEY_CACHE_SIZE_HEALTH_RECORDS
            else -> return 0
        }
        return prefs.getInt(key, 0)
    }
    
    /**
     * Check if cache size limit is exceeded
     */
    fun isCacheSizeLimitExceeded(entityType: CacheEntityType): Boolean {
        val currentSize = getCacheSize(entityType)
        val maxSize = when (entityType) {
            CacheEntityType.VILLAGER -> MAX_CACHED_VILLAGERS
            CacheEntityType.HEALTH_RECORD -> MAX_CACHED_HEALTH_RECORDS
            CacheEntityType.EMERGENCY_RECORD -> MAX_CACHED_EMERGENCY_RECORDS
            else -> return false
        }
        return currentSize > maxSize
    }
    
    /**
     * Get cache expiry timestamp for entity type
     */
    fun getCacheExpiryTimestamp(entityType: CacheEntityType): Long {
        val expiryTime = when (entityType) {
            CacheEntityType.VILLAGER -> VILLAGER_CACHE_EXPIRY
            CacheEntityType.HEALTH_RECORD -> HEALTH_RECORD_CACHE_EXPIRY
            CacheEntityType.EMERGENCY_RECORD -> EMERGENCY_RECORD_CACHE_EXPIRY
            CacheEntityType.VACCINATION_RECORD -> VACCINATION_RECORD_CACHE_EXPIRY
        }
        return System.currentTimeMillis() - expiryTime
    }
    
    /**
     * Check if cleanup is needed
     */
    fun isCleanupNeeded(): Boolean {
        val lastCleanup = prefs.getLong(KEY_LAST_CLEANUP, 0)
        val cleanupInterval = TimeUnit.HOURS.toMillis(6) // Cleanup every 6 hours
        return System.currentTimeMillis() - lastCleanup > cleanupInterval
    }
    
    /**
     * Mark cleanup as completed
     */
    suspend fun markCleanupCompleted() = withContext(Dispatchers.IO) {
        prefs.edit()
            .putLong(KEY_LAST_CLEANUP, System.currentTimeMillis())
            .apply()
    }
    
    /**
     * Get cache statistics
     */
    fun getCacheStatistics(): CacheStatistics {
        return CacheStatistics(
            villagerCacheSize = getCacheSize(CacheEntityType.VILLAGER),
            healthRecordCacheSize = getCacheSize(CacheEntityType.HEALTH_RECORD),
            lastVillagerRefresh = prefs.getLong(KEY_LAST_VILLAGER_REFRESH, 0),
            lastHealthRecordRefresh = prefs.getLong(KEY_LAST_HEALTH_RECORD_REFRESH, 0),
            lastCleanup = prefs.getLong(KEY_LAST_CLEANUP, 0),
            villagerCacheExpired = isVillagerCacheExpired(),
            healthRecordCacheExpired = isHealthRecordCacheExpired(),
            cleanupNeeded = isCleanupNeeded()
        )
    }
    
    /**
     * Calculate cache priority for records
     * Higher priority records are kept longer in cache
     */
    fun calculateCachePriority(
        entityType: CacheEntityType,
        isHighRisk: Boolean = false,
        isRecent: Boolean = false,
        accessFrequency: Int = 0
    ): CachePriority {
        var priority = when (entityType) {
            CacheEntityType.VILLAGER -> 50
            CacheEntityType.HEALTH_RECORD -> 60
            CacheEntityType.EMERGENCY_RECORD -> 90
            CacheEntityType.VACCINATION_RECORD -> 40
        }
        
        // Boost priority for high-risk patients
        if (isHighRisk) priority += 30
        
        // Boost priority for recent records
        if (isRecent) priority += 20
        
        // Boost priority based on access frequency
        priority += minOf(accessFrequency * 5, 25)
        
        return when {
            priority >= 90 -> CachePriority.CRITICAL
            priority >= 70 -> CachePriority.HIGH
            priority >= 50 -> CachePriority.MEDIUM
            else -> CachePriority.LOW
        }
    }
}

/**
 * Enum for cache entity types
 */
enum class CacheEntityType {
    VILLAGER,
    HEALTH_RECORD,
    EMERGENCY_RECORD,
    VACCINATION_RECORD
}

/**
 * Enum for cache priority levels
 */
enum class CachePriority(val value: Int) {
    CRITICAL(90),
    HIGH(70),
    MEDIUM(50),
    LOW(30)
}

/**
 * Data class for cache statistics
 */
data class CacheStatistics(
    val villagerCacheSize: Int,
    val healthRecordCacheSize: Int,
    val lastVillagerRefresh: Long,
    val lastHealthRecordRefresh: Long,
    val lastCleanup: Long,
    val villagerCacheExpired: Boolean,
    val healthRecordCacheExpired: Boolean,
    val cleanupNeeded: Boolean
)