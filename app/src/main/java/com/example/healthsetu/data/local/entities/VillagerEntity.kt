package com.example.healthsetu.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.ColumnInfo

/**
 * Room entity representing a villager/patient in the local database
 * Supports offline-first architecture with sync capabilities
 */
@Entity(tableName = "villagers")
data class VillagerEntity(
    @PrimaryKey 
    val id: String,
    
    @ColumnInfo(name = "name")
    val name: String,
    
    @ColumnInfo(name = "age")
    val age: Int,
    
    @ColumnInfo(name = "gender")
    val gender: String, // MALE, FEMALE, OTHER
    
    @ColumnInfo(name = "phone_number")
    val phoneNumber: String,
    
    @ColumnInfo(name = "address")
    val address: String,
    
    @ColumnInfo(name = "blood_group")
    val bloodGroup: String, // A_POSITIVE, B_NEGATIVE, etc.
    
    @ColumnInfo(name = "allergies")
    val allergies: String, // JSON string of allergies list
    
    @ColumnInfo(name = "chronic_conditions")
    val chronicConditions: String, // JSON string of conditions list
    
    @ColumnInfo(name = "current_medications")
    val currentMedications: String, // JSON string of medications list
    
    @ColumnInfo(name = "emergency_contacts")
    val emergencyContacts: String, // JSON string of emergency contacts
    
    @ColumnInfo(name = "health_card_id")
    val healthCardId: String,
    
    @ColumnInfo(name = "qr_code_data")
    val qrCodeData: String,
    
    @ColumnInfo(name = "is_high_risk")
    val isHighRisk: Boolean = false,
    
    @ColumnInfo(name = "created_at")
    val createdAt: Long,
    
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long,
    
    @ColumnInfo(name = "created_by")
    val createdBy: String, // Health worker ID who created this record
    
    @ColumnInfo(name = "last_sync_timestamp")
    val lastSyncTimestamp: Long = 0,
    
    @ColumnInfo(name = "needs_sync")
    val needsSync: Boolean = false,
    
    @ColumnInfo(name = "is_deleted")
    val isDeleted: Boolean = false,
    
    @ColumnInfo(name = "sync_version")
    val syncVersion: Int = 1
)