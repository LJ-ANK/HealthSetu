package com.example.healthsetu.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.ColumnInfo
import androidx.room.ForeignKey
import androidx.room.Index

/**
 * Room entity representing emergency alerts in the local database
 * Links to VillagerEntity via patientId foreign key
 */
@Entity(
    tableName = "emergency_alerts",
    foreignKeys = [
        ForeignKey(
            entity = VillagerEntity::class,
            parentColumns = ["id"],
            childColumns = ["patient_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["patient_id"]),
        Index(value = ["emergency_type"]),
        Index(value = ["status"]),
        Index(value = ["triggered_at"])
    ]
)
data class EmergencyAlertEntity(
    @PrimaryKey 
    val alertId: String,
    
    @ColumnInfo(name = "patient_id")
    val patientId: String,
    
    @ColumnInfo(name = "latitude")
    val latitude: Double?,  // Nullable - location is optional
    
    @ColumnInfo(name = "longitude")
    val longitude: Double?,  // Nullable - location is optional
    
    @ColumnInfo(name = "location_accuracy")
    val locationAccuracy: Float?,
    
    @ColumnInfo(name = "emergency_type")
    val emergencyType: String, // MEDICAL, ACCIDENT, CARDIAC, STROKE, etc.
    
    @ColumnInfo(name = "medical_summary")
    val medicalSummary: String, // JSON string with critical medical info
    
    @ColumnInfo(name = "triggered_at")
    val triggeredAt: Long,
    
    @ColumnInfo(name = "status")
    val status: String, // ACTIVE, RESPONDED, RESOLVED, CANCELLED
    
    @ColumnInfo(name = "responder_id")
    val responderId: String?,
    
    @ColumnInfo(name = "response_time")
    val responseTime: Long?, // Time when help arrived
    
    @ColumnInfo(name = "resolution_time")
    val resolutionTime: Long?, // Time when emergency was resolved
    
    @ColumnInfo(name = "notes")
    val notes: String?,
    
    // Sync and Metadata
    @ColumnInfo(name = "needs_sync")
    val needsSync: Boolean = true, // Emergency alerts always need immediate sync
    
    @ColumnInfo(name = "sync_attempts")
    val syncAttempts: Int = 0,
    
    @ColumnInfo(name = "last_sync_attempt")
    val lastSyncAttempt: Long = 0,
    
    @ColumnInfo(name = "is_synced")
    val isSynced: Boolean = false
)

/**
 * Emergency types enum
 */
enum class EmergencyType {
    MEDICAL,
    CARDIAC,
    STROKE,
    ACCIDENT,
    BREATHING,
    UNCONSCIOUS,
    BLEEDING,
    POISONING,
    OTHER
}

/**
 * Emergency status enum
 */
enum class EmergencyStatus {
    ACTIVE,
    RESPONDED,
    RESOLVED,
    CANCELLED
}