package com.example.healthsetu.data.local.converters

import com.example.healthsetu.data.local.entities.HealthCardEntity
import com.example.healthsetu.data.local.entities.VillagerEntity
import com.example.healthsetu.models.*
import com.google.firebase.Timestamp
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.util.Date

/**
 * Converter utility class for transforming between data models and Room entities
 * Handles JSON serialization/deserialization for complex data types
 */
object HealthCardConverters {
    
    private val gson = Gson()
    
    // Type tokens for Gson serialization
    private val allergyListType = object : TypeToken<List<Allergy>>() {}.type
    private val chronicConditionListType = object : TypeToken<List<ChronicCondition>>() {}.type
    private val medicationListType = object : TypeToken<List<Medication>>() {}.type
    private val vaccinationRecordListType = object : TypeToken<List<VaccinationRecord>>() {}.type
    private val medicalHistoryListType = object : TypeToken<List<MedicalHistoryEntry>>() {}.type
    private val emergencyContactListType = object : TypeToken<List<EmergencyContact>>() {}.type
    
    /**
     * Converts VillagerProfile to VillagerEntity for Room storage
     */
    fun villagerProfileToEntity(profile: VillagerProfile): VillagerEntity {
        val currentTime = System.currentTimeMillis()
        
        return VillagerEntity(
            id = profile.id,
            name = profile.personalInfo.name,
            age = profile.personalInfo.age,
            gender = profile.personalInfo.gender.name,
            phoneNumber = profile.personalInfo.phoneNumber,
            address = profile.personalInfo.address,
            village = profile.personalInfo.village,
            district = profile.personalInfo.district,
            state = profile.personalInfo.state,
            pinCode = profile.personalInfo.pinCode,
            healthCardId = profile.healthCard.cardId,
            emergencyContacts = gson.toJson(profile.emergencyContacts),
            isHighRisk = false, // Will be calculated based on health data
            createdAt = profile.createdAt?.toDate()?.time ?: currentTime,
            updatedAt = profile.updatedAt?.toDate()?.time ?: currentTime,
            createdBy = profile.createdBy,
            needsSync = false,
            syncVersion = profile.lastSyncVersion
        )
    }
    
    /**
     * Converts VillagerEntity to VillagerProfile
     */
    fun entityToVillagerProfile(entity: VillagerEntity, healthCard: HealthCard): VillagerProfile {
        val emergencyContacts: List<EmergencyContact> = try {
            gson.fromJson(entity.emergencyContacts, emergencyContactListType) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
        
        return VillagerProfile(
            id = entity.id,
            personalInfo = PersonalInfo(
                name = entity.name,
                age = entity.age,
                gender = try { Gender.valueOf(entity.gender) } catch (e: Exception) { Gender.OTHER },
                phoneNumber = entity.phoneNumber,
                address = entity.address,
                village = entity.village,
                district = entity.district,
                state = entity.state,
                pinCode = entity.pinCode
            ),
            healthCard = healthCard,
            emergencyContacts = emergencyContacts,
            createdAt = Timestamp(Date(entity.createdAt)),
            updatedAt = Timestamp(Date(entity.updatedAt)),
            createdBy = entity.createdBy,
            lastSyncVersion = entity.syncVersion
        )
    }
    
    /**
     * Converts HealthCard to HealthCardEntity for Room storage
     */
    fun healthCardToEntity(healthCard: HealthCard, villagerId: String): HealthCardEntity {
        val currentTime = System.currentTimeMillis()
        
        return HealthCardEntity(
            cardId = healthCard.cardId,
            villagerId = villagerId,
            qrCodeData = healthCard.qrCodeData,
            bloodGroup = healthCard.bloodGroup.name,
            allergies = gson.toJson(healthCard.allergies),
            chronicConditions = gson.toJson(healthCard.chronicConditions),
            currentMedications = gson.toJson(healthCard.currentMedications),
            vaccinationRecords = gson.toJson(healthCard.vaccinationRecords),
            medicalHistory = gson.toJson(healthCard.medicalHistory),
            issuedAt = healthCard.issuedAt?.toDate()?.time ?: currentTime,
            lastUpdated = healthCard.lastUpdated?.toDate()?.time ?: currentTime,
            createdAt = currentTime,
            updatedAt = currentTime,
            needsSync = false,
            syncVersion = 1
        )
    }
    
    /**
     * Converts HealthCardEntity to HealthCard
     */
    fun entityToHealthCard(entity: HealthCardEntity): HealthCard {
        val allergies: List<Allergy> = try {
            gson.fromJson(entity.allergies, allergyListType) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
        
        val chronicConditions: List<ChronicCondition> = try {
            gson.fromJson(entity.chronicConditions, chronicConditionListType) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
        
        val currentMedications: List<Medication> = try {
            gson.fromJson(entity.currentMedications, medicationListType) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
        
        val vaccinationRecords: List<VaccinationRecord> = try {
            gson.fromJson(entity.vaccinationRecords, vaccinationRecordListType) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
        
        val medicalHistory: List<MedicalHistoryEntry> = try {
            gson.fromJson(entity.medicalHistory, medicalHistoryListType) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
        
        return HealthCard(
            cardId = entity.cardId,
            qrCodeData = entity.qrCodeData,
            bloodGroup = try { BloodGroup.valueOf(entity.bloodGroup) } catch (e: Exception) { BloodGroup.UNKNOWN },
            allergies = allergies,
            chronicConditions = chronicConditions,
            currentMedications = currentMedications,
            vaccinationRecords = vaccinationRecords,
            medicalHistory = medicalHistory,
            issuedAt = Timestamp(Date(entity.issuedAt)),
            lastUpdated = Timestamp(Date(entity.lastUpdated))
        )
    }
    
    /**
     * Serializes a list of allergies to JSON string
     */
    fun allergiesToJson(allergies: List<Allergy>): String {
        return gson.toJson(allergies)
    }
    
    /**
     * Deserializes JSON string to list of allergies
     */
    fun jsonToAllergies(json: String): List<Allergy> {
        return try {
            gson.fromJson(json, allergyListType) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }
    
    /**
     * Serializes a list of chronic conditions to JSON string
     */
    fun chronicConditionsToJson(conditions: List<ChronicCondition>): String {
        return gson.toJson(conditions)
    }
    
    /**
     * Deserializes JSON string to list of chronic conditions
     */
    fun jsonToChronicConditions(json: String): List<ChronicCondition> {
        return try {
            gson.fromJson(json, chronicConditionListType) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }
    
    /**
     * Serializes a list of medications to JSON string
     */
    fun medicationsToJson(medications: List<Medication>): String {
        return gson.toJson(medications)
    }
    
    /**
     * Deserializes JSON string to list of medications
     */
    fun jsonToMedications(json: String): List<Medication> {
        return try {
            gson.fromJson(json, medicationListType) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }
    
    /**
     * Serializes a list of vaccination records to JSON string
     */
    fun vaccinationRecordsToJson(records: List<VaccinationRecord>): String {
        return gson.toJson(records)
    }
    
    /**
     * Deserializes JSON string to list of vaccination records
     */
    fun jsonToVaccinationRecords(json: String): List<VaccinationRecord> {
        return try {
            gson.fromJson(json, vaccinationRecordListType) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }
    
    /**
     * Serializes a list of medical history entries to JSON string
     */
    fun medicalHistoryToJson(history: List<MedicalHistoryEntry>): String {
        return gson.toJson(history)
    }
    
    /**
     * Deserializes JSON string to list of medical history entries
     */
    fun jsonToMedicalHistory(json: String): List<MedicalHistoryEntry> {
        return try {
            gson.fromJson(json, medicalHistoryListType) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }
    
    /**
     * Serializes a list of emergency contacts to JSON string
     */
    fun emergencyContactsToJson(contacts: List<EmergencyContact>): String {
        return gson.toJson(contacts)
    }
    
    /**
     * Deserializes JSON string to list of emergency contacts
     */
    fun jsonToEmergencyContacts(json: String): List<EmergencyContact> {
        return try {
            gson.fromJson(json, emergencyContactListType) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }
    
    /**
     * Validates and generates QR code data for a health card
     */
    fun generateQRCodeData(healthCard: HealthCard): String {
        val essentialData = mapOf(
            "cardId" to healthCard.cardId,
            "bloodGroup" to healthCard.bloodGroup.name,
            "allergies" to healthCard.allergies.map { it.name },
            "chronicConditions" to healthCard.chronicConditions.map { it.name },
            "emergencyMedications" to healthCard.currentMedications
                .filter { it.isEmergencyMedication }
                .map { "${it.name} - ${it.dosage}" }
        )
        return gson.toJson(essentialData)
    }
    
    /**
     * Parses QR code data back to essential health information
     */
    fun parseQRCodeData(qrData: String): Map<String, Any>? {
        return try {
            gson.fromJson(qrData, object : TypeToken<Map<String, Any>>() {}.type)
        } catch (e: Exception) {
            null
        }
    }
}