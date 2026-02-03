package com.example.healthsetu.services

import com.example.healthsetu.data.local.dao.HealthCardDao
import com.example.healthsetu.data.local.dao.VillagerDao
import com.example.healthsetu.data.local.converters.HealthCardConverters
import com.example.healthsetu.models.*
import com.example.healthsetu.utils.QRCodeUtils
import com.google.firebase.Timestamp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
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
        createdBy: String
    ): Result<VillagerProfile> {
        return try {
            // Create villager profile
            val villagerProfile = VillagerProfile(
                id = UUID.randomUUID().toString(),
                personalInfo = personalInfo,
                emergencyContacts = emergencyContacts,
                createdBy = createdBy,
                createdAt = Timestamp.now(),
                updatedAt = Timestamp.now()
            )
            
            // Convert to entity and save
            val entity = HealthCardConverters.villagerProfileToEntity(villagerProfile)
            villagerDao.insertVillager(entity)
            
            Result.Success(villagerProfile)
        } catch (e: Exception) {
            Result.Error(e, "Failed to create villager profile")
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
            val entity = villagerDao.getVillagerById(villagerId)
            val profile = entity?.let { villagerEntity ->
                val healthCardEntity = healthCardDao.getHealthCardByVillagerId(villagerEntity.id)
                val healthCard = healthCardEntity?.let { HealthCardConverters.entityToHealthCard(it) } ?: HealthCard()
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
                val healthCard = healthCardEntity?.let { HealthCardConverters.entityToHealthCard(it) } ?: HealthCard()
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
                val healthCard = healthCardEntity?.let { HealthCardConverters.entityToHealthCard(it) } ?: HealthCard()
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
    
    // Stub implementations for remaining methods
    override suspend fun addAllergy(cardId: String, allergy: Allergy): Result<HealthCard> {
        return Result.Error(NotImplementedError(), "Method not implemented yet")
    }
    
    override suspend fun removeAllergy(cardId: String, allergyName: String): Result<HealthCard> {
        return Result.Error(NotImplementedError(), "Method not implemented yet")
    }
    
    override suspend fun addChronicCondition(cardId: String, condition: ChronicCondition): Result<HealthCard> {
        return Result.Error(NotImplementedError(), "Method not implemented yet")
    }
    
    override suspend fun removeChronicCondition(cardId: String, conditionName: String): Result<HealthCard> {
        return Result.Error(NotImplementedError(), "Method not implemented yet")
    }
    
    override suspend fun addMedication(cardId: String, medication: Medication): Result<HealthCard> {
        return Result.Error(NotImplementedError(), "Method not implemented yet")
    }
    
    override suspend fun removeMedication(cardId: String, medicationName: String): Result<HealthCard> {
        return Result.Error(NotImplementedError(), "Method not implemented yet")
    }
    
    override suspend fun addVaccinationRecord(cardId: String, vaccination: VaccinationRecord): Result<HealthCard> {
        return Result.Error(NotImplementedError(), "Method not implemented yet")
    }
    
    override suspend fun addMedicalHistoryEntry(cardId: String, entry: MedicalHistoryEntry): Result<HealthCard> {
        return Result.Error(NotImplementedError(), "Method not implemented yet")
    }
    
    override suspend fun getHealthCardsByBloodGroup(bloodGroup: BloodGroup): Result<List<HealthCard>> {
        return Result.Error(NotImplementedError(), "Method not implemented yet")
    }
    
    override suspend fun getHealthCardsWithAllergy(allergyName: String): Result<List<HealthCard>> {
        return Result.Error(NotImplementedError(), "Method not implemented yet")
    }
    
    override suspend fun getHealthCardsWithCondition(conditionName: String): Result<List<HealthCard>> {
        return Result.Error(NotImplementedError(), "Method not implemented yet")
    }
    
    override suspend fun getHealthCardsWithEmergencyMedications(): Result<List<HealthCard>> {
        return Result.Error(NotImplementedError(), "Method not implemented yet")
    }
    
    override suspend fun validateHealthCard(healthCard: HealthCard): ValidationResult {
        return healthCard.validate()
    }
    
    override suspend fun validateVillagerProfile(profile: VillagerProfile): ValidationResult {
        return profile.validate()
    }
    
    override suspend fun syncHealthCard(cardId: String): Result<HealthCard> {
        return Result.Error(NotImplementedError(), "Method not implemented yet")
    }
    
    override suspend fun syncAllHealthCards(): Result<Int> {
        return Result.Error(NotImplementedError(), "Method not implemented yet")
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
        return Result.Error(NotImplementedError(), "Method not implemented yet")
    }
    
    override suspend fun importHealthCardData(data: String, format: ExportFormat): Result<HealthCard> {
        return Result.Error(NotImplementedError(), "Method not implemented yet")
    }
}
