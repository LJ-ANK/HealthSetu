package com.example.healthsetu.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.ColumnInfo
import androidx.room.ForeignKey
import androidx.room.Index

/**
 * Room entity representing a health record/visit in the local database
 * Updated to align with comprehensive HealthRecord model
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
        Index(value = ["risk_level"]),
        Index(value = ["follow_up_required"]),
        Index(value = ["follow_up_date"])
    ]
)
data class HealthRecordEntity(
    @PrimaryKey 
    val recordId: String,
    
    @ColumnInfo(name = "patient_id")
    val patientId: String,
    
    @ColumnInfo(name = "health_worker_id")
    val healthWorkerId: String,
    
    @ColumnInfo(name = "health_worker_name")
    val healthWorkerName: String,
    
    @ColumnInfo(name = "visit_date")
    val visitDate: Long, // Timestamp
    
    // Vital Signs - Expanded
    @ColumnInfo(name = "systolic_bp")
    val systolicBP: Int?,
    
    @ColumnInfo(name = "diastolic_bp")
    val diastolicBP: Int?,
    
    @ColumnInfo(name = "bp_measurement_method")
    val bpMeasurementMethod: String?, // BPMeasurementMethod enum as string
    
    @ColumnInfo(name = "heart_rate")
    val heartRate: Int?,
    
    @ColumnInfo(name = "temperature")
    val temperature: Double?,
    
    @ColumnInfo(name = "weight")
    val weight: Double?,
    
    @ColumnInfo(name = "height")
    val height: Double?,
    
    @ColumnInfo(name = "blood_sugar")
    val bloodSugar: Double?,
    
    @ColumnInfo(name = "oxygen_saturation")
    val oxygenSaturation: Int?,
    
    @ColumnInfo(name = "respiratory_rate")
    val respiratoryRate: Int?,
    
    @ColumnInfo(name = "vital_signs_notes")
    val vitalSignsNotes: String?,
    
    @ColumnInfo(name = "vital_signs_recorded_at")
    val vitalSignsRecordedAt: Long?,
    
    // Clinical Data
    @ColumnInfo(name = "symptoms")
    val symptoms: String, // JSON string of Symptom objects
    
    @ColumnInfo(name = "diagnosis")
    val diagnosis: String,
    
    @ColumnInfo(name = "treatment")
    val treatment: String,
    
    @ColumnInfo(name = "visit_notes")
    val visitNotes: String,
    
    @ColumnInfo(name = "risk_level")
    val riskLevel: String, // RiskLevel enum as string: LOW, MEDIUM, HIGH, CRITICAL
    
    @ColumnInfo(name = "follow_up_required")
    val followUpRequired: Boolean = false,
    
    @ColumnInfo(name = "follow_up_date")
    val followUpDate: Long?,
    
    // Related Data (JSON strings)
    @ColumnInfo(name = "prescriptions")
    val prescriptions: String, // JSON string of Prescription objects
    
    @ColumnInfo(name = "lab_results")
    val labResults: String, // JSON string of LabResult objects
    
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