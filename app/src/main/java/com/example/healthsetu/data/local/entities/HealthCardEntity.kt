package com.example.healthsetu.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.ColumnInfo
import androidx.room.ForeignKey
import androidx.room.Index

/**
 * Room entity representing a health card in the local database
 * Links to VillagerEntity via villagerId foreign key
 */
@Entity(
    tableName = "health_cards",
    foreignKeys = [
        ForeignKey(
            entity = VillagerEntity::class,
            parentColumns = ["id"],
            childColumns = ["villager_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["villager_id"], unique = true),
        Index(value = ["card_id"], unique = true),
        Index(value = ["blood_group"]),
        Index(value = ["last_updated"])
    ]
)
data class HealthCardEntity(
    @PrimaryKey 
    val cardId: String,
    
    @ColumnInfo(name = "villager_id")
    val villagerId: String,
    
    @ColumnInfo(name = "qr_code_data")
    val qrCodeData: String,
    
    @ColumnInfo(name = "blood_group")
    val bloodGroup: String, // BloodGroup enum as string
    
    @ColumnInfo(name = "allergies")
    val allergies: String, // JSON string of Allergy list
    
    @ColumnInfo(name = "chronic_conditions")
    val chronicConditions: String, // JSON string of ChronicCondition list
    
    @ColumnInfo(name = "current_medications")
    val currentMedications: String, // JSON string of Medication list
    
    @ColumnInfo(name = "vaccination_records")
    val vaccinationRecords: String, // JSON string of VaccinationRecord list
    
    @ColumnInfo(name = "medical_history")
    val medicalHistory: String, // JSON string of MedicalHistoryEntry list
    
    @ColumnInfo(name = "issued_at")
    val issuedAt: Long, // Timestamp
    
    @ColumnInfo(name = "last_updated")
    val lastUpdated: Long, // Timestamp
    
    // Sync and Metadata
    @ColumnInfo(name = "created_at")
    val createdAt: Long,
    
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long,
    
    @ColumnInfo(name = "needs_sync")
    val needsSync: Boolean = false,
    
    @ColumnInfo(name = "last_sync_timestamp")
    val lastSyncTimestamp: Long = 0,
    
    @ColumnInfo(name = "is_deleted")
    val isDeleted: Boolean = false,
    
    @ColumnInfo(name = "sync_version")
    val syncVersion: Int = 1
)