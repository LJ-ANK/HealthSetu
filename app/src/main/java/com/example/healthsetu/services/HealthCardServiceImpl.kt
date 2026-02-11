package com.example.healthsetu.services

import com.example.healthsetu.data.local.dao.HealthCardDao
import com.example.healthsetu.data.local.dao.VillagerDao
import com.example.healthsetu.data.local.converters.HealthCardConverters
import com.example.healthsetu.firebase.FirebaseManager
import com.example.healthsetu.models.*
import com.example.healthsetu.utils.QRCodeUtils
import com.google.firebase.Timestamp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Implementation of HealthCardService
 * Handles health card operations with offline-first architecture
 */
@Singleton
class HealthCardServiceImpl @Inject constructor(
    private val villagerDao: VillagerDao,
    private val healthCardDao: HealthCardDao,
    private val qrCodeScannerService: QRCodeScannerService
) : HealthCardService {
    
    override suspend fun createVillagerProfile(
        personalInfo: PersonalInfo,
        emergencyContacts: List<EmergencyContact>,
        createdBy: String,
        initialHealthCard: HealthCard?,
        villagerId: String?
    ): Result<VillagerProfile> {
        return try {
            val resolvedVillagerId = villagerId?.takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString()
            val resolvedHealthCard = initialHealthCard?.let { card ->
                // Ensure we always have a stable, non-blank cardId for DB indices + QR codes
                if (card.cardId.isBlank()) card.copy(cardId = UUID.randomUUID().toString()) else card
            } ?: HealthCard(
                cardId = UUID.randomUUID().toString(),
                issuedAt = Timestamp.now(),
                lastUpdated = Timestamp.now()
            )

            // Create villager profile with a stable health card reference
            val villagerProfile = VillagerProfile(
                id = resolvedVillagerId,
                personalInfo = personalInfo,
                healthCard = resolvedHealthCard,
                emergencyContacts = emergencyContacts,
                createdBy = createdBy,
                createdAt = Timestamp.now(),
                updatedAt = Timestamp.now()
            )
            
            // Convert to entity and save to local database
            val entity = HealthCardConverters.villagerProfileToEntity(villagerProfile)
            villagerDao.insertVillager(entity)

            // Ensure the referenced health card exists locally too (offline-first)
            try {
                val cardEntity = HealthCardConverters.healthCardToEntity(resolvedHealthCard, resolvedVillagerId)
                healthCardDao.insertHealthCard(cardEntity)
            } catch (e: Exception) {
                android.util.Log.w("HealthCardService", "Failed to persist initial health card locally", e)
            }
            
            // Save to Firestore
            try {
                FirebaseManager.getInstance()
                    .getCollection(FirebaseManager.Collections.VILLAGERS)
                    .document(villagerProfile.id)
                    .set(villagerProfile)
                    .await()
                
                android.util.Log.d("HealthCardService", "Villager profile saved to Firestore: ${villagerProfile.id}")
            } catch (e: Exception) {
                android.util.Log.e("HealthCardService", "Failed to save to Firestore, will sync later", e)
                // Mark for sync later - profile is still saved locally
            }
            
            Result.Success(villagerProfile)
        } catch (e: Exception) {
            Result.Error(e, "Failed to create villager profile: ${e.message}")
        }
    }
    
    override suspend fun updateVillagerProfile(profile: VillagerProfile): Result<VillagerProfile> {
        return try {
            val updatedProfile = profile.copy(updatedAt = Timestamp.now())
            val entity = HealthCardConverters.villagerProfileToEntity(updatedProfile)
            villagerDao.updateVillager(entity)
            Result.Success(updatedProfile)
        } catch (e: Exception) {
            Result.Error(e, "Failed to update villager profile")
        }
    }
    
    override suspend fun getVillagerProfile(villagerId: String): Result<VillagerProfile?> {
        return try {
            // First try to fetch from Firestore to get latest data
            try {
                val document = FirebaseManager.getInstance()
                    .getCollection(FirebaseManager.Collections.VILLAGERS)
                    .document(villagerId)
                    .get()
                    .await()
                
                if (document.exists()) {
                    val profile = document.toObject(VillagerProfile::class.java)
                    if (profile != null) {
                        // Update local database with latest data
                        val entity = HealthCardConverters.villagerProfileToEntity(profile)
                        villagerDao.insertVillager(entity)
                        
                        // Also update health card if present
                        val healthCardEntity = HealthCardConverters.healthCardToEntity(profile.healthCard, profile.id)
                        healthCardDao.insertHealthCard(healthCardEntity)
                        
                        return Result.Success(profile)
                    }
                }
            } catch (e: Exception) {
                android.util.Log.w("HealthCardService", "Failed to fetch from Firestore, falling back to local DB", e)
            }
            
            // Fallback to local database
            val entity = villagerDao.getVillagerById(villagerId)
            val profile = entity?.let { villagerEntity ->
                val healthCardEntity = healthCardDao.getHealthCardByVillagerId(villagerEntity.id)
                val healthCard = if (healthCardEntity != null) {
                    HealthCardConverters.entityToHealthCard(healthCardEntity)
                } else {
                    // Backfill a missing HealthCard row so QR/cardId stays stable
                    val backfilled = HealthCard(cardId = villagerEntity.healthCardId)
                    try {
                        healthCardDao.insertHealthCard(HealthCardConverters.healthCardToEntity(backfilled, villagerEntity.id))
                    } catch (e: Exception) {
                        android.util.Log.w("HealthCardService", "Failed to backfill missing health card entity", e)
                    }
                    backfilled
                }
                HealthCardConverters.entityToVillagerProfile(villagerEntity, healthCard)
            }
            Result.Success(profile)
        } catch (e: Exception) {
            Result.Error(e, "Failed to get villager profile")
        }
    }
    
    override fun observeVillagerProfile(villagerId: String): Flow<VillagerProfile?> {
        return villagerDao.getVillagerByIdFlow(villagerId).combine(
            healthCardDao.observeHealthCardByVillagerId(villagerId)
        ) { villagerEntity, healthCardEntity ->
            villagerEntity?.let {
                val healthCard = healthCardEntity?.let { HealthCardConverters.entityToHealthCard(it) } ?: HealthCard()
                HealthCardConverters.entityToVillagerProfile(it, healthCard)
            }
        }
    }
    
    override suspend fun getAllVillagerProfiles(): Result<List<VillagerProfile>> {
        return try {
            val entities = villagerDao.getAllVillagers()
            val profiles = entities.map { villagerEntity ->
                val healthCardEntity = healthCardDao.getHealthCardByVillagerId(villagerEntity.id)
                val healthCard = if (healthCardEntity != null) {
                    HealthCardConverters.entityToHealthCard(healthCardEntity)
                } else {
                    val backfilled = HealthCard(cardId = villagerEntity.healthCardId)
                    try {
                        healthCardDao.insertHealthCard(HealthCardConverters.healthCardToEntity(backfilled, villagerEntity.id))
                    } catch (e: Exception) {
                        android.util.Log.w("HealthCardService", "Failed to backfill missing health card entity", e)
                    }
                    backfilled
                }
                HealthCardConverters.entityToVillagerProfile(villagerEntity, healthCard)
            }
            Result.Success(profiles)
        } catch (e: Exception) {
            Result.Error(e, "Failed to get all villager profiles")
        }
    }
    
    override suspend fun searchVillagerProfiles(query: String): Result<List<VillagerProfile>> {
        return try {
            val entities = villagerDao.searchVillagers(query)
            val profiles = entities.map { villagerEntity ->
                val healthCardEntity = healthCardDao.getHealthCardByVillagerId(villagerEntity.id)
                val healthCard = if (healthCardEntity != null) {
                    HealthCardConverters.entityToHealthCard(healthCardEntity)
                } else {
                    val backfilled = HealthCard(cardId = villagerEntity.healthCardId)
                    try {
                        healthCardDao.insertHealthCard(HealthCardConverters.healthCardToEntity(backfilled, villagerEntity.id))
                    } catch (e: Exception) {
                        android.util.Log.w("HealthCardService", "Failed to backfill missing health card entity", e)
                    }
                    backfilled
                }
                HealthCardConverters.entityToVillagerProfile(villagerEntity, healthCard)
            }
            Result.Success(profiles)
        } catch (e: Exception) {
            Result.Error(e, "Failed to search villager profiles")
        }
    }
    
    override suspend fun createHealthCard(
        villagerId: String,
        bloodGroup: BloodGroup,
        allergies: List<Allergy>,
        chronicConditions: List<ChronicCondition>,
        currentMedications: List<Medication>
    ): Result<HealthCard> {
        return try {
            val cardId = UUID.randomUUID().toString()
            
            // Generate QR code data with essential health information
            val qrCodeData = QRCodeUtils.generateHealthCardQRData(
                cardId = cardId,
                bloodGroup = bloodGroup.name,
                allergies = allergies.map { it.name },
                chronicConditions = chronicConditions.map { it.name },
                emergencyMedications = currentMedications.filter { it.isEmergencyMedication }.map { it.name }
            )
            
            // Create health card
            val healthCard = HealthCard(
                cardId = cardId,
                qrCodeData = qrCodeData,
                bloodGroup = bloodGroup,
                allergies = allergies,
                chronicConditions = chronicConditions,
                currentMedications = currentMedications,
                issuedAt = Timestamp.now(),
                lastUpdated = Timestamp.now()
            )
            
            // Convert to entity and save
            val entity = HealthCardConverters.healthCardToEntity(healthCard, villagerId)
            healthCardDao.insertHealthCard(entity)
            
            Result.Success(healthCard)
        } catch (e: Exception) {
            Result.Error(e, "Failed to create health card")
        }
    }
    
    override suspend fun updateHealthCard(healthCard: HealthCard): Result<HealthCard> {
        return try {
            // Regenerate QR code data with updated information
            val updatedQRData = QRCodeUtils.generateHealthCardQRData(
                cardId = healthCard.cardId,
                bloodGroup = healthCard.bloodGroup.name,
                allergies = healthCard.allergies.map { it.name },
                chronicConditions = healthCard.chronicConditions.map { it.name },
                emergencyMedications = healthCard.currentMedications.filter { it.isEmergencyMedication }.map { it.name }
            )
            
            val updatedCard = healthCard.copy(
                qrCodeData = updatedQRData,
                lastUpdated = Timestamp.now()
            )
            
            // Need villagerId for the entity conversion
            val existingEntity = healthCardDao.getHealthCardById(healthCard.cardId)
            val villagerId = existingEntity?.villagerId ?: ""
            
            val entity = HealthCardConverters.healthCardToEntity(updatedCard, villagerId)
            healthCardDao.updateHealthCard(entity)
            Result.Success(updatedCard)
        } catch (e: Exception) {
            Result.Error(e, "Failed to update health card")
        }
    }
    
    override suspend fun getHealthCard(cardId: String): Result<HealthCard?> {
        return try {
            val entity = healthCardDao.getHealthCardById(cardId)
            val healthCard = entity?.let { HealthCardConverters.entityToHealthCard(it) }
            Result.Success(healthCard)
        } catch (e: Exception) {
            Result.Error(e, "Failed to get health card")
        }
    }
    
    override suspend fun getHealthCardByVillagerId(villagerId: String): Result<HealthCard?> {
        return try {
            val entity = healthCardDao.getHealthCardByVillagerId(villagerId)
            val healthCard = entity?.let { HealthCardConverters.entityToHealthCard(it) }
            Result.Success(healthCard)
        } catch (e: Exception) {
            Result.Error(e, "Failed to get health card")
        }
    }
    
    override suspend fun generateQRCode(cardId: String): Result<String> {
        return try {
            // Get the health card from database
            val healthCardResult = getHealthCard(cardId)
            
            when (healthCardResult) {
                is Result.Success -> {
                    val healthCard = healthCardResult.data
                    if (healthCard != null) {
                        // Generate fresh QR code data
                        val qrCodeData = QRCodeUtils.generateHealthCardQRData(
                            cardId = healthCard.cardId,
                            bloodGroup = healthCard.bloodGroup.name,
                            allergies = healthCard.allergies.map { it.name },
                            chronicConditions = healthCard.chronicConditions.map { it.name },
                            emergencyMedications = healthCard.currentMedications.filter { it.isEmergencyMedication }.map { it.name }
                        )
                        Result.Success(qrCodeData)
                    } else {
                        Result.Error(IllegalArgumentException("Health card not found"), "Health card with ID $cardId not found")
                    }
                }
                is Result.Error -> healthCardResult
            }
        } catch (e: Exception) {
            Result.Error(e, "Failed to generate QR code")
        }
    }
    
    override suspend fun scanQRCode(qrData: String): Result<HealthCard?> {
        return try {
            // Validate QR code format
            if (!QRCodeUtils.isValidHealthCardQR(qrData)) {
                return Result.Error(IllegalArgumentException("Invalid QR code format"), "QR code is not a valid HealthSetu health card")
            }
            
            // Extract card ID from QR data
            val cardId = QRCodeUtils.extractCardIdFromQR(qrData)
            if (cardId == null) {
                return Result.Error(IllegalArgumentException("Invalid QR code"), "Could not extract card ID from QR code")
            }
            
            // Try to get health card from local database first (offline support)
            val localResult = getOfflineHealthCard(cardId)
            when (localResult) {
                is Result.Success -> {
                    if (localResult.data != null) {
                        return localResult
                    }
                }
                is Result.Error -> {
                    // Continue to try other methods if local lookup fails
                }
            }
            
            // If not found locally, try to get from main database
            getHealthCard(cardId)
        } catch (e: Exception) {
            Result.Error(e, "Failed to scan QR code")
        }
    }
    
    // Allergy management methods
    override suspend fun addAllergy(cardId: String, allergy: Allergy): Result<HealthCard> {
        return try {
            // Get the existing health card
            val healthCardResult = getHealthCard(cardId)
            
            when (healthCardResult) {
                is Result.Success -> {
                    val healthCard = healthCardResult.data
                    if (healthCard == null) {
                        return Result.Error(IllegalArgumentException("Health card not found"), "Health card with ID $cardId not found")
                    }
                    
                    // Check if allergy already exists
                    val existingAllergy = healthCard.allergies.find { it.name.equals(allergy.name, ignoreCase = true) }
                    if (existingAllergy != null) {
                        return Result.Error(IllegalArgumentException("Allergy already exists"), "Allergy '${allergy.name}' already exists in health card")
                    }
                    
                    // Add the new allergy
                    val updatedAllergies = healthCard.allergies + allergy
                    val updatedHealthCard = healthCard.copy(allergies = updatedAllergies)
                    
                    // Update the health card in database
                    updateHealthCard(updatedHealthCard)
                }
                is Result.Error -> healthCardResult
            }
        } catch (e: Exception) {
            Result.Error(e, "Failed to add allergy")
        }
    }
    
    override suspend fun removeAllergy(cardId: String, allergyName: String): Result<HealthCard> {
        return try {
            // Get the existing health card
            val healthCardResult = getHealthCard(cardId)
            
            when (healthCardResult) {
                is Result.Success -> {
                    val healthCard = healthCardResult.data
                    if (healthCard == null) {
                        return Result.Error(IllegalArgumentException("Health card not found"), "Health card with ID $cardId not found")
                    }
                    
                    // Remove the allergy
                    val updatedAllergies = healthCard.allergies.filter { !it.name.equals(allergyName, ignoreCase = true) }
                    
                    // Check if any allergy was actually removed
                    if (updatedAllergies.size == healthCard.allergies.size) {
                        return Result.Error(IllegalArgumentException("Allergy not found"), "Allergy '$allergyName' not found in health card")
                    }
                    
                    val updatedHealthCard = healthCard.copy(allergies = updatedAllergies)
                    
                    // Update the health card in database
                    updateHealthCard(updatedHealthCard)
                }
                is Result.Error -> healthCardResult
            }
        } catch (e: Exception) {
            Result.Error(e, "Failed to remove allergy")
        }
    }
    
    override suspend fun addChronicCondition(cardId: String, condition: ChronicCondition): Result<HealthCard> {
        return try {
            // Get the existing health card
            val healthCardResult = getHealthCard(cardId)
            
            when (healthCardResult) {
                is Result.Success -> {
                    val healthCard = healthCardResult.data
                    if (healthCard == null) {
                        return Result.Error(IllegalArgumentException("Health card not found"), "Health card with ID $cardId not found")
                    }
                    
                    // Check if chronic condition already exists
                    val existingCondition = healthCard.chronicConditions.find { it.name.equals(condition.name, ignoreCase = true) }
                    if (existingCondition != null) {
                        return Result.Error(IllegalArgumentException("Chronic condition already exists"), "Chronic condition '${condition.name}' already exists in health card")
                    }
                    
                    // Add the new chronic condition
                    val updatedConditions = healthCard.chronicConditions + condition
                    val updatedHealthCard = healthCard.copy(chronicConditions = updatedConditions)
                    
                    // Update the health card in database
                    updateHealthCard(updatedHealthCard)
                }
                is Result.Error -> healthCardResult
            }
        } catch (e: Exception) {
            Result.Error(e, "Failed to add chronic condition")
        }
    }
    
    override suspend fun removeChronicCondition(cardId: String, conditionName: String): Result<HealthCard> {
        return try {
            // Get the existing health card
            val healthCardResult = getHealthCard(cardId)
            
            when (healthCardResult) {
                is Result.Success -> {
                    val healthCard = healthCardResult.data
                    if (healthCard == null) {
                        return Result.Error(IllegalArgumentException("Health card not found"), "Health card with ID $cardId not found")
                    }
                    
                    // Remove the chronic condition
                    val updatedConditions = healthCard.chronicConditions.filter { !it.name.equals(conditionName, ignoreCase = true) }
                    
                    // Check if any condition was actually removed
                    if (updatedConditions.size == healthCard.chronicConditions.size) {
                        return Result.Error(IllegalArgumentException("Chronic condition not found"), "Chronic condition '$conditionName' not found in health card")
                    }
                    
                    val updatedHealthCard = healthCard.copy(chronicConditions = updatedConditions)
                    
                    // Update the health card in database
                    updateHealthCard(updatedHealthCard)
                }
                is Result.Error -> healthCardResult
            }
        } catch (e: Exception) {
            Result.Error(e, "Failed to remove chronic condition")
        }
    }
    
    // Medication management methods
    override suspend fun addMedication(cardId: String, medication: Medication): Result<HealthCard> {
        return try {
            // Get the existing health card
            val healthCardResult = getHealthCard(cardId)
            
            when (healthCardResult) {
                is Result.Success -> {
                    val healthCard = healthCardResult.data
                    if (healthCard == null) {
                        return Result.Error(IllegalArgumentException("Health card not found"), "Health card with ID $cardId not found")
                    }
                    
                    // Check if medication already exists
                    val existingMedication = healthCard.currentMedications.find { it.name.equals(medication.name, ignoreCase = true) }
                    if (existingMedication != null) {
                        return Result.Error(IllegalArgumentException("Medication already exists"), "Medication '${medication.name}' already exists in health card")
                    }
                    
                    // Add the new medication
                    val updatedMedications = healthCard.currentMedications + medication
                    val updatedHealthCard = healthCard.copy(currentMedications = updatedMedications)
                    
                    // Update the health card in database
                    updateHealthCard(updatedHealthCard)
                }
                is Result.Error -> healthCardResult
            }
        } catch (e: Exception) {
            Result.Error(e, "Failed to add medication")
        }
    }
    
    override suspend fun removeMedication(cardId: String, medicationName: String): Result<HealthCard> {
        return try {
            // Get the existing health card
            val healthCardResult = getHealthCard(cardId)
            
            when (healthCardResult) {
                is Result.Success -> {
                    val healthCard = healthCardResult.data
                    if (healthCard == null) {
                        return Result.Error(IllegalArgumentException("Health card not found"), "Health card with ID $cardId not found")
                    }
                    
                    // Remove the medication
                    val updatedMedications = healthCard.currentMedications.filter { !it.name.equals(medicationName, ignoreCase = true) }
                    
                    // Check if any medication was actually removed
                    if (updatedMedications.size == healthCard.currentMedications.size) {
                        return Result.Error(IllegalArgumentException("Medication not found"), "Medication '$medicationName' not found in health card")
                    }
                    
                    val updatedHealthCard = healthCard.copy(currentMedications = updatedMedications)
                    
                    // Update the health card in database
                    updateHealthCard(updatedHealthCard)
                }
                is Result.Error -> healthCardResult
            }
        } catch (e: Exception) {
            Result.Error(e, "Failed to remove medication")
        }
    }
    
    override suspend fun addVaccinationRecord(cardId: String, vaccination: VaccinationRecord): Result<HealthCard> {
        return try {
            // Get the existing health card
            val healthCardResult = getHealthCard(cardId)
            
            when (healthCardResult) {
                is Result.Success -> {
                    val healthCard = healthCardResult.data
                    if (healthCard == null) {
                        return Result.Error(IllegalArgumentException("Health card not found"), "Health card with ID $cardId not found")
                    }
                    
                    // Validate the vaccination record
                    val validationResult = vaccination.validate()
                    if (!validationResult.isValid) {
                        return Result.Error(
                            IllegalArgumentException("Invalid vaccination record"),
                            "Vaccination validation failed: ${validationResult.errors.joinToString(", ")}"
                        )
                    }
                    
                    // Check if vaccination already exists (same vaccine name and date)
                    val existingVaccination = healthCard.vaccinationRecords.find { 
                        it.vaccineName.equals(vaccination.vaccineName, ignoreCase = true) && 
                        it.administeredDate == vaccination.administeredDate 
                    }
                    if (existingVaccination != null) {
                        return Result.Error(
                            IllegalArgumentException("Vaccination already exists"),
                            "Vaccination '${vaccination.vaccineName}' on ${vaccination.administeredDate} already exists in health card"
                        )
                    }
                    
                    // Add the new vaccination record
                    val updatedVaccinations = healthCard.vaccinationRecords + vaccination
                    val updatedHealthCard = healthCard.copy(vaccinationRecords = updatedVaccinations)
                    
                    // Update the health card in database
                    updateHealthCard(updatedHealthCard)
                }
                is Result.Error -> healthCardResult
            }
        } catch (e: Exception) {
            Result.Error(e, "Failed to add vaccination record")
        }
    }
    
    override suspend fun addMedicalHistoryEntry(cardId: String, entry: MedicalHistoryEntry): Result<HealthCard> {
        return try {
            // Get the existing health card
            val healthCardResult = getHealthCard(cardId)
            
            when (healthCardResult) {
                is Result.Success -> {
                    val healthCard = healthCardResult.data
                    if (healthCard == null) {
                        return Result.Error(IllegalArgumentException("Health card not found"), "Health card with ID $cardId not found")
                    }
                    
                    // Validate the medical history entry
                    val validationResult = entry.validate()
                    if (!validationResult.isValid) {
                        return Result.Error(
                            IllegalArgumentException("Invalid medical history entry"),
                            "Medical history validation failed: ${validationResult.errors.joinToString(", ")}"
                        )
                    }
                    
                    // Add the new medical history entry
                    val updatedHistory = healthCard.medicalHistory + entry
                    val updatedHealthCard = healthCard.copy(medicalHistory = updatedHistory)
                    
                    // Update the health card in database
                    updateHealthCard(updatedHealthCard)
                }
                is Result.Error -> healthCardResult
            }
        } catch (e: Exception) {
            Result.Error(e, "Failed to add medical history entry")
        }
    }
    
    override suspend fun getHealthCardsByBloodGroup(bloodGroup: BloodGroup): Result<List<HealthCard>> {
        return try {
            // TODO: Implement proper query logic to filter health cards by blood group
            // For now, return empty list to avoid crashes
            Result.Success(emptyList())
        } catch (e: Exception) {
            Result.Error(e, "Failed to get health cards by blood group")
        }
    }
    
    override suspend fun getHealthCardsWithAllergy(allergyName: String): Result<List<HealthCard>> {
        return try {
            // TODO: Implement proper query logic to filter health cards with specific allergy
            // For now, return empty list to avoid crashes
            Result.Success(emptyList())
        } catch (e: Exception) {
            Result.Error(e, "Failed to get health cards with allergy")
        }
    }
    
    override suspend fun getHealthCardsWithCondition(conditionName: String): Result<List<HealthCard>> {
        return try {
            // TODO: Implement proper query logic to filter health cards with specific chronic condition
            // For now, return empty list to avoid crashes
            Result.Success(emptyList())
        } catch (e: Exception) {
            Result.Error(e, "Failed to get health cards with condition")
        }
    }
    
    override suspend fun getHealthCardsWithEmergencyMedications(): Result<List<HealthCard>> {
        return try {
            // TODO: Implement proper query logic to filter health cards with emergency medications
            // For now, return empty list to avoid crashes
            Result.Success(emptyList())
        } catch (e: Exception) {
            Result.Error(e, "Failed to get health cards with emergency medications")
        }
    }
    
    override suspend fun validateHealthCard(healthCard: HealthCard): ValidationResult {
        return healthCard.validate()
    }
    
    override suspend fun validateVillagerProfile(profile: VillagerProfile): ValidationResult {
        return profile.validate()
    }
    
    override suspend fun syncHealthCard(cardId: String): Result<HealthCard> {
        return try {
            // Get the health card from local database
            val localHealthCardResult = getHealthCard(cardId)
            
            when (localHealthCardResult) {
                is Result.Success -> {
                    val localHealthCard = localHealthCardResult.data
                    if (localHealthCard == null) {
                        return Result.Error(
                            IllegalArgumentException("Health card not found"),
                            "Health card with ID $cardId not found in local database"
                        )
                    }
                    
                    // Get the villager ID for this health card
                    val healthCardEntity = healthCardDao.getHealthCardById(cardId)
                    val villagerId = healthCardEntity?.villagerId
                    
                    if (villagerId == null) {
                        return Result.Error(
                            IllegalStateException("Villager ID not found"),
                            "Could not find villager ID for health card $cardId"
                        )
                    }
                    
                    // Get the villager profile
                    val villagerProfileResult = getVillagerProfile(villagerId)
                    
                    when (villagerProfileResult) {
                        is Result.Success -> {
                            val villagerProfile = villagerProfileResult.data
                            if (villagerProfile == null) {
                                return Result.Error(
                                    IllegalStateException("Villager profile not found"),
                                    "Could not find villager profile for ID $villagerId"
                                )
                            }
                            
                            // Sync to Firebase using last-write-wins strategy
                            val firebaseManager = com.example.healthsetu.firebase.FirebaseManager.getInstance()
                            val villagersCollection = firebaseManager.getCollection(
                                com.example.healthsetu.firebase.FirebaseManager.Collections.VILLAGERS
                            )
                            
                            // Update the villager profile with the latest health card
                            val updatedProfile = villagerProfile.copy(
                                healthCard = localHealthCard,
                                updatedAt = com.google.firebase.Timestamp.now()
                            )
                            
                            // Write to Firestore (last-write-wins)
                            villagersCollection.document(villagerId)
                                .set(updatedProfile)
                                .await()
                            
                            Result.Success(localHealthCard)
                        }
                        is Result.Error -> villagerProfileResult
                    }
                }
                is Result.Error -> localHealthCardResult
            }
        } catch (e: Exception) {
            Result.Error(e, "Failed to sync health card: ${e.message}")
        }
    }
    
    override suspend fun syncAllHealthCards(): Result<Int> {
        return try {
            // Get all villager profiles from local database
            val allProfilesResult = getAllVillagerProfiles()
            
            when (allProfilesResult) {
                is Result.Success -> {
                    val profiles = allProfilesResult.data
                    var syncedCount = 0
                    val errors = mutableListOf<String>()
                    
                    // Sync each health card
                    for (profile in profiles) {
                        if (profile.healthCard.cardId.isNotBlank()) {
                            val syncResult = syncHealthCard(profile.healthCard.cardId)
                            when (syncResult) {
                                is Result.Success -> syncedCount++
                                is Result.Error -> {
                                    errors.add("Failed to sync card ${profile.healthCard.cardId}: ${syncResult.message}")
                                }
                            }
                        }
                    }
                    
                    // Return success with count, even if some failed
                    if (errors.isEmpty()) {
                        Result.Success(syncedCount)
                    } else {
                        // If there were errors but some succeeded, still return success with count
                        // Log the errors for debugging
                        errors.forEach { error ->
                            com.example.healthsetu.firebase.FirebaseManager.getInstance()
                                .logError(Exception(error), "Sync error during syncAllHealthCards")
                        }
                        Result.Success(syncedCount)
                    }
                }
                is Result.Error -> Result.Error(
                    allProfilesResult.exception,
                    "Failed to get villager profiles for sync: ${allProfilesResult.message}"
                )
            }
        } catch (e: Exception) {
            Result.Error(e, "Failed to sync all health cards: ${e.message}")
        }
    }
    
    override suspend fun getOfflineHealthCard(cardId: String): Result<HealthCard?> {
        return try {
            // Get health card from local database for offline access
            val entity = healthCardDao.getHealthCardById(cardId)
            val healthCard = entity?.let { HealthCardConverters.entityToHealthCard(it) }
            Result.Success(healthCard)
        } catch (e: Exception) {
            Result.Error(e, "Failed to get offline health card")
        }
    }
    
    override suspend fun exportHealthCardData(cardId: String, format: ExportFormat): Result<String> {
        return try {
            // Get the health card from database
            val healthCardResult = getHealthCard(cardId)
            
            when (healthCardResult) {
                is Result.Success -> {
                    val healthCard = healthCardResult.data
                    if (healthCard == null) {
                        return Result.Error(
                            IllegalArgumentException("Health card not found"),
                            "Health card with ID $cardId not found"
                        )
                    }
                    
                    // Export based on format
                    when (format) {
                        ExportFormat.JSON -> {
                            // Use Gson to serialize health card to JSON
                            val gson = com.google.gson.GsonBuilder()
                                .setPrettyPrinting()
                                .create()
                            val jsonString = gson.toJson(healthCard)
                            Result.Success(jsonString)
                        }
                        ExportFormat.PDF, ExportFormat.QR_CODE -> {
                            // Basic implementation - these formats can be enhanced later
                            Result.Error(
                                NotImplementedError("Format not yet supported"),
                                "Export format ${format.name} is not yet implemented. Use JSON format."
                            )
                        }
                    }
                }
                is Result.Error -> healthCardResult
            }
        } catch (e: Exception) {
            Result.Error(e, "Failed to export health card data: ${e.message}")
        }
    }
    
    override suspend fun importHealthCardData(data: String, format: ExportFormat): Result<HealthCard> {
        return try {
            // Import based on format
            when (format) {
                ExportFormat.JSON -> {
                    // Use Gson to deserialize JSON to health card
                    val gson = com.google.gson.Gson()
                    val healthCard = gson.fromJson(data, HealthCard::class.java)
                    
                    // Validate the imported health card
                    val validationResult = healthCard.validate()
                    if (!validationResult.isValid) {
                        return Result.Error(
                            IllegalArgumentException("Invalid health card data"),
                            "Imported health card validation failed: ${validationResult.errors.joinToString(", ")}"
                        )
                    }
                    
                    // Save the imported health card to database
                    // Note: We need to find the villager ID or create a new entry
                    // For now, just update if it exists
                    val existingCard = healthCardDao.getHealthCardById(healthCard.cardId)
                    if (existingCard != null) {
                        // Update existing card
                        val entity = HealthCardConverters.healthCardToEntity(healthCard, existingCard.villagerId)
                        healthCardDao.updateHealthCard(entity)
                    } else {
                        // For new imports, we would need a villager ID
                        // This is a basic implementation - can be enhanced to handle new villagers
                        return Result.Error(
                            IllegalStateException("Cannot import new health card without villager context"),
                            "Health card ${healthCard.cardId} does not exist. Create villager profile first."
                        )
                    }
                    
                    Result.Success(healthCard)
                }
                ExportFormat.PDF, ExportFormat.QR_CODE -> {
                    // Basic implementation - these formats can be enhanced later
                    Result.Error(
                        NotImplementedError("Format not yet supported"),
                        "Import format ${format.name} is not yet implemented. Use JSON format."
                    )
                }
            }
        } catch (e: com.google.gson.JsonSyntaxException) {
            Result.Error(e, "Failed to parse JSON data: ${e.message}")
        } catch (e: Exception) {
            Result.Error(e, "Failed to import health card data: ${e.message}")
        }
    }
}
