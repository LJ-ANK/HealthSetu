package com.example.healthsetu.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.ColumnInfo
import androidx.room.ForeignKey
import androidx.room.Index

/**
 * Room entity representing vaccination records in the local database
 * Links to VillagerEntity via patientId foreign key
 */
@Entity(
    tableName = "vaccination_records",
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
        Index(value = ["vaccine_name"]),
        Index(value = ["vaccination_date"]),
        Index(value = ["due_date"]),
        Index(value = ["status"])
    ]
)
data class VaccinationRecordEntity(
    @PrimaryKey 
    val recordId: String,
    
    @ColumnInfo(name = "patient_id")
    val patientId: String,
    
    @ColumnInfo(name = "vaccine_name")
    val vaccineName: String, // BCG, DPT, Polio, MMR, etc.
    
    @ColumnInfo(name = "vaccine_type")
    val vaccineType: String, // ROUTINE, CAMPAIGN, CATCH_UP
    
    @ColumnInfo(name = "dose_number")
    val doseNumber: Int, // 1st dose, 2nd dose, booster, etc.
    
    @ColumnInfo(name = "total_doses")
    val totalDoses: Int = 1, // Total doses in the series
    
    @ColumnInfo(name = "due_date")
    val dueDate: Long, // When vaccination is due
    
    @ColumnInfo(name = "vaccination_date")
    val vaccinationDate: Long?, // When vaccination was actually given
    
    @ColumnInfo(name = "administered_by")
    val administeredBy: String?, // Health worker ID
    
    @ColumnInfo(name = "batch_number")
    val batchNumber: String?,
    
    @ColumnInfo(name = "manufacturer")
    val manufacturer: String?,
    
    @ColumnInfo(name = "site_of_injection")
    val siteOfInjection: String?, // LEFT_ARM, RIGHT_ARM, LEFT_THIGH, etc.
    
    @ColumnInfo(name = "status")
    val status: String, // SCHEDULED, GIVEN, MISSED, CONTRAINDICATED
    
    @ColumnInfo(name = "adverse_events")
    val adverseEvents: String?, // JSON string of any adverse reactions
    
    @ColumnInfo(name = "notes")
    val notes: String?,
    
    @ColumnInfo(name = "reminder_sent")
    val reminderSent: Boolean = false,
    
    @ColumnInfo(name = "reminder_date")
    val reminderDate: Long?,
    
    @ColumnInfo(name = "certificate_generated")
    val certificateGenerated: Boolean = false,
    
    @ColumnInfo(name = "certificate_url")
    val certificateUrl: String = "",
    
    @ColumnInfo(name = "health_facility")
    val healthFacility: String = "",
    
    // Sync and Metadata
    @ColumnInfo(name = "created_at")
    val createdAt: Long,
    
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long,
    
    @ColumnInfo(name = "needs_sync")
    val needsSync: Boolean = false,
    
    @ColumnInfo(name = "is_deleted")
    val isDeleted: Boolean = false,
    
    @ColumnInfo(name = "sync_version")
    val syncVersion: Int = 1
)