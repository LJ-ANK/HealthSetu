package com.example.healthsetu.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.ColumnInfo
import androidx.room.ForeignKey
import androidx.room.Index

/**
 * Room entity representing medical history entries in the local database
 * Links to VillagerEntity via patientId foreign key
 */
@Entity(
    tableName = "medical_history",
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
        Index(value = ["entry_date"]),
        Index(value = ["condition"]),
        Index(value = ["is_chronic_condition"]),
        Index(value = ["outcome"])
    ]
)
data class MedicalHistoryEntity(
    @PrimaryKey 
    val entryId: String,
    
    @ColumnInfo(name = "patient_id")
    val patientId: String,
    
    @ColumnInfo(name = "entry_date")
    val entryDate: Long, // Timestamp
    
    @ColumnInfo(name = "condition")
    val condition: String,
    
    @ColumnInfo(name = "treatment")
    val treatment: String,
    
    @ColumnInfo(name = "doctor")
    val doctor: String,
    
    @ColumnInfo(name = "hospital")
    val hospital: String,
    
    @ColumnInfo(name = "outcome")
    val outcome: String, // TreatmentOutcome enum as string
    
    @ColumnInfo(name = "notes")
    val notes: String,
    
    @ColumnInfo(name = "documents")
    val documents: String, // JSON string of document URLs
    
    @ColumnInfo(name = "is_chronic_condition")
    val isChronicCondition: Boolean = false,
    
    // Sync and Metadata
    @ColumnInfo(name = "created_at")
    val createdAt: Long,
    
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long,
    
    @ColumnInfo(name = "needs_sync")
    val needsSync: Boolean = false,
    
    @ColumnInfo(name = "last_modified")
    val lastModified: Long,
    
    @ColumnInfo(name = "is_deleted")
    val isDeleted: Boolean = false,
    
    @ColumnInfo(name = "sync_version")
    val syncVersion: Int = 1
)