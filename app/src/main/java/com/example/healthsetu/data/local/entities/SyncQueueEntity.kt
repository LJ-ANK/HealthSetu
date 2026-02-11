package com.example.healthsetu.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.ColumnInfo
import androidx.room.Index

/**
 * Room entity representing sync queue for offline changes
 * Tracks all pending operations that need to be synchronized with Firebase
 */
@Entity(
    tableName = "sync_queue",
    indices = [
        Index(value = ["entity_type"]),
        Index(value = ["operation"]),
        Index(value = ["timestamp"]),
        Index(value = ["retry_count"])
    ]
)
data class SyncQueueEntity(
    @PrimaryKey 
    val id: String,
    
    @ColumnInfo(name = "entity_type")
    val entityType: String, // VILLAGER, HEALTH_RECORD, EMERGENCY_ALERT, etc.
    
    @ColumnInfo(name = "entity_id")
    val entityId: String, // ID of the entity being synced
    
    @ColumnInfo(name = "operation")
    val operation: String, // CREATE, UPDATE, DELETE
    
    @ColumnInfo(name = "data")
    val data: String, // JSON payload of the entity data
    
    @ColumnInfo(name = "timestamp")
    val timestamp: Long, // When the operation was queued
    
    @ColumnInfo(name = "retry_count")
    val retryCount: Int = 0,
    
    @ColumnInfo(name = "last_retry_timestamp")
    val lastRetryTimestamp: Long = 0,
    
    @ColumnInfo(name = "error_message")
    val errorMessage: String? = null,
    
    @ColumnInfo(name = "priority")
    val priority: Int = 0, // Higher number = higher priority (emergency = 100)
    
    @ColumnInfo(name = "requires_network")
    val requiresNetwork: Boolean = true,
    
    @ColumnInfo(name = "max_retries")
    val maxRetries: Int = 3
)

/**
 * Enum class for sync operations
 */
enum class SyncOperation {
    CREATE,
    UPDATE,
    DELETE
}

/**
 * Enum class for entity types
 */
enum class EntityType {
    VILLAGER,
    HEALTH_RECORD,
    EMERGENCY_ALERT,
    VACCINATION_RECORD,
    OUTBREAK_ALERT
}

/**
 * Priority levels for sync operations
 */
object SyncPriority {
    const val LOW = 0
    const val NORMAL = 10
    const val HIGH = 50
    const val EMERGENCY = 100
}