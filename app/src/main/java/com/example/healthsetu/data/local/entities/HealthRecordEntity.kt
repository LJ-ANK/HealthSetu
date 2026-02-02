package com.example.healthsetu.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.ColumnInfo
import androidx.room.ForeignKey
import androidx.room.Index

/**
 * Room entity representing a health record/visit in the local database
 * Links to VillagerEntity via patientId foreign key
 */
@Entity(
    tableName = "health_records",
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
        Index(value = ["health_worker_id"]),
        Index(value = ["visit_date"]),
        Index(value = ["risk_level"])
    ]
)
data class HealthRecordEntity(
    @PrimaryKey 
    val recordId: String,
    
    @ColumnInfo(name = "patient_id")
    val patientId: String,
    
    @ColumnInfo(name = "visit_date")
    val visitDate: Long, // Timestamp
    
    @ColumnInfo(name = "health_worker_id")
    val healthWorkerId: String,
    
    // Vital Signs
    @ColumnInfo(name = "systolic_bp")
    val systolicBP: Int?,
    
    @ColumnInfo(name = "diastolic_bp")
    val diastolicBP: Int?,
    
    @ColumnInfo(name = "heart_rate")
    val heartRate: Int?,
    
    @ColumnInfo(name = "temperature")
    val temperature: Double?,
    
    @ColumnInfo(name = "weight")
    val weight: Double?,
    
    @ColumnInfo(name = "blood_sugar")
    val bloodSugar: Double?,
    
    @ColumnInfo(name = "oxygen_saturation")
    val oxygenSaturation: Int?,
    
    // Clinical Data
    @ColumnInfo(name = "symptoms")
    val symptoms: String, // JSON string of symptoms list
    
    @ColumnInfo(name = "diagnosis")
    val diagnosis: String?,
    
    @ColumnInfo(name = "treatment")
    val treatment: String?,
    
    @ColumnInfo(name = "visit_notes")
    val visitNotes: String?,
    
    @ColumnInfo(name = "risk_level")
    val riskLevel: String, // LOW, MEDIUM, HIGH, CRITICAL
    
    @ColumnInfo(name = "follow_up_required")
    val followUpRequired: Boolean = false,
    
    @ColumnInfo(name = "follow_up_date")
    val followUpDate: Long?,
    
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