package com.example.healthsetu.services

import com.example.healthsetu.models.*
import kotlinx.coroutines.flow.Flow

/**
 * Service interface for health card operations
 * Provides methods for creating, updating, and managing digital health cards
 */
interface HealthCardService {
    
    /**
     * Creates a new villager profile with health card
     */
    suspend fun createVillagerProfile(
        personalInfo: PersonalInfo,
        emergencyContacts: List<EmergencyContact>,
        createdBy: String,
        initialHealthCard: HealthCard? = null,
        villagerId: String? = null
    ): Result<VillagerProfile>
    
    /**
     * Updates an existing villager profile
     */
    suspend fun updateVillagerProfile(profile: VillagerProfile): Result<VillagerProfile>
    
    /**
     * Gets a villager profile by ID
     */
    suspend fun getVillagerProfile(villagerId: String): Result<VillagerProfile?>
    
    /**
     * Observes a villager profile for reactive UI updates
     */
    fun observeVillagerProfile(villagerId: String): Flow<VillagerProfile?>
    
    /**
     * Gets all villager profiles
     */
    suspend fun getAllVillagerProfiles(): Result<List<VillagerProfile>>
    
    /**
     * Searches villager profiles by name, phone, or health card ID
     */
    suspend fun searchVillagerProfiles(query: String): Result<List<VillagerProfile>>
    
    /**
     * Creates a new health card for an existing villager
     */
    suspend fun createHealthCard(
        villagerId: String,
        bloodGroup: BloodGroup,
        allergies: List<Allergy> = emptyList(),
        chronicConditions: List<ChronicCondition> = emptyList(),
        currentMedications: List<Medication> = emptyList()
    ): Result<HealthCard>
    
    /**
     * Updates an existing health card
     */
    suspend fun updateHealthCard(healthCard: HealthCard): Result<HealthCard>
    
    /**
     * Gets a health card by card ID
     */
    suspend fun getHealthCard(cardId: String): Result<HealthCard?>
    
    /**
     * Gets a health card by villager ID
     */
    suspend fun getHealthCardByVillagerId(villagerId: String): Result<HealthCard?>
    
    /**
     * Generates QR code data for a health card
     */
    suspend fun generateQRCode(cardId: String): Result<String>
    
    /**
     * Scans and validates QR code data
     */
    suspend fun scanQRCode(qrData: String): Result<HealthCard?>
    
    /**
     * Adds an allergy to a health card
     */
    suspend fun addAllergy(cardId: String, allergy: Allergy): Result<HealthCard>
    
    /**
     * Removes an allergy from a health card
     */
    suspend fun removeAllergy(cardId: String, allergyName: String): Result<HealthCard>
    
    /**
     * Adds a chronic condition to a health card
     */
    suspend fun addChronicCondition(cardId: String, condition: ChronicCondition): Result<HealthCard>
    
    /**
     * Removes a chronic condition from a health card
     */
    suspend fun removeChronicCondition(cardId: String, conditionName: String): Result<HealthCard>
    
    /**
     * Adds a medication to a health card
     */
    suspend fun addMedication(cardId: String, medication: Medication): Result<HealthCard>
    
    /**
     * Removes a medication from a health card
     */
    suspend fun removeMedication(cardId: String, medicationName: String): Result<HealthCard>
    
    /**
     * Adds a vaccination record to a health card
     */
    suspend fun addVaccinationRecord(cardId: String, vaccination: VaccinationRecord): Result<HealthCard>
    
    /**
     * Adds a medical history entry to a health card
     */
    suspend fun addMedicalHistoryEntry(cardId: String, entry: MedicalHistoryEntry): Result<HealthCard>
    
    /**
     * Gets health cards by blood group (for emergency matching)
     */
    suspend fun getHealthCardsByBloodGroup(bloodGroup: BloodGroup): Result<List<HealthCard>>
    
    /**
     * Gets health cards with specific allergies
     */
    suspend fun getHealthCardsWithAllergy(allergyName: String): Result<List<HealthCard>>
    
    /**
     * Gets health cards with specific chronic conditions
     */
    suspend fun getHealthCardsWithCondition(conditionName: String): Result<List<HealthCard>>
    
    /**
     * Gets health cards with emergency medications
     */
    suspend fun getHealthCardsWithEmergencyMedications(): Result<List<HealthCard>>
    
    /**
     * Validates health card data
     */
    suspend fun validateHealthCard(healthCard: HealthCard): ValidationResult
    
    /**
     * Validates villager profile data
     */
    suspend fun validateVillagerProfile(profile: VillagerProfile): ValidationResult
    
    /**
     * Syncs health card data with remote server
     */
    suspend fun syncHealthCard(cardId: String): Result<HealthCard>
    
    /**
     * Syncs all pending health card changes
     */
    suspend fun syncAllHealthCards(): Result<Int>
    
    /**
     * Gets offline health card data (for emergency access)
     */
    suspend fun getOfflineHealthCard(cardId: String): Result<HealthCard?>
    
    /**
     * Exports health card data for sharing
     */
    suspend fun exportHealthCardData(cardId: String, format: ExportFormat): Result<String>
    
    /**
     * Imports health card data from external source
     */
    suspend fun importHealthCardData(data: String, format: ExportFormat): Result<HealthCard>
}

/**
 * Export format options for health card data
 */
enum class ExportFormat {
    JSON,
    PDF,
    QR_CODE
}

/**
 * Result wrapper for service operations
 */
sealed class Result<out T> {
    data class Success<T>(val data: T) : Result<T>()
    data class Error(val exception: Throwable, val message: String = exception.message ?: "Unknown error") : Result<Nothing>()
    
    inline fun <R> map(transform: (T) -> R): Result<R> {
        return when (this) {
            is Success -> Success(transform(data))
            is Error -> this
        }
    }
    
    inline fun onSuccess(action: (T) -> Unit): Result<T> {
        if (this is Success) action(data)
        return this
    }
    
    inline fun onError(action: (Throwable, String) -> Unit): Result<T> {
        if (this is Error) action(exception, message)
        return this
    }
    
    // Alias for onError to support onFailure pattern
    inline fun onFailure(action: (Error) -> Unit): Result<T> {
        if (this is Error) action(this)
        return this
    }
    
    fun getOrNull(): T? = when (this) {
        is Success -> data
        is Error -> null
    }
    
    fun getOrThrow(): T = when (this) {
        is Success -> data
        is Error -> throw exception
    }
}