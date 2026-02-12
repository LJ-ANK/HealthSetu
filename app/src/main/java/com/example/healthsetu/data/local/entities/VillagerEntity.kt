package com.example.healthsetu.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.ColumnInfo
import androidx.room.Index

/**
 * Room entity representing a villager/patient in the local database
 * Supports offline-first architecture with sync capabilities
 * Updated to match VillagerProfile structure from HealthCardModels
 */
@Entity(
    tableName = "villagers",
    indices = [
        Index(value = ["phone_number"]),
        Index(value = ["village"]),
        Index(value = ["district"]),
        Index(value = ["health_card_id"], unique = true),
        Index(value = ["is_high_risk"]),
        Index(value = ["created_by"])
    ]
)
data class VillagerEntity(
    @PrimaryKey 
    val id: String,
    
    // Personal Information
    @ColumnInfo(name = "name")
    val name: String,
    
    @ColumnInfo(name = "age")
    val age: Int,
    
    @ColumnInfo(name = "gender")
    val gender: String, // Gender enum as string: MALE, FEMALE, OTHER
    
    @ColumnInfo(name = "phone_number")
    val phoneNumber: String,
    
    @ColumnInfo(name = "address")
    val address: String,
    
    @ColumnInfo(name = "village")
    val village: String,
    
    @ColumnInfo(name = "district")
    val district: String,
    
    @ColumnInfo(name = "state")
    val state: String,
    
    @ColumnInfo(name = "pin_code")
    val pinCode: String,
    
    // Health Card Reference
    @ColumnInfo(name = "health_card_id")
    val healthCardId: String,
    
    // Emergency Contacts (JSON)
    @ColumnInfo(name = "emergency_contacts")
    val emergencyContacts: String, // JSON string of EmergencyContact list
    
    // Risk Assessment
    @ColumnInfo(name = "is_high_risk")
    val isHighRisk: Boolean = false,
    
    // Timestamps
    @ColumnInfo(name = "created_at")
    val createdAt: Long,
    
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long,
    
    // Metadata
    @ColumnInfo(name = "created_by")
    val createdBy: String, // Health worker ID who created this record
    
    // Sync Information
    @ColumnInfo(name = "last_sync_timestamp")
    val lastSyncTimestamp: Long = 0,
    
    @ColumnInfo(name = "needs_sync")
    val needsSync: Boolean = false,
    
    @ColumnInfo(name = "is_deleted")
    val isDeleted: Boolean = false,
    
    @ColumnInfo(name = "sync_version")
    val syncVersion: Int = 1
)