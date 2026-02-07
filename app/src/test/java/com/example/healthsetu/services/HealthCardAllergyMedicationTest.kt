package com.example.healthsetu.services

import com.example.healthsetu.data.local.dao.HealthCardDao
import com.example.healthsetu.data.local.dao.VillagerDao
import com.example.healthsetu.data.local.entities.HealthCardEntity
import com.example.healthsetu.models.*
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test
import org.junit.Assert.*
import org.mockito.Mock
import org.mockito.MockitoAnnotations
import org.mockito.kotlin.*

/**
 * Focused tests for allergy, medication, and chronic condition management in HealthCardServiceImpl
 * Tests for Task 8.1 and 8.2 implementation
 */
class HealthCardAllergyMedicationTest {
    
    @Mock
    private lateinit var villagerDao: VillagerDao
    
    @Mock
    private lateinit var healthCardDao: HealthCardDao
    
    @Mock
    private lateinit var qrCodeScannerService: QRCodeScannerService
    
    private lateinit var healthCardService: HealthCardServiceImpl
    
    @Before
    fun setUp() {
        MockitoAnnotations.openMocks(this)
        healthCardService = HealthCardServiceImpl(villagerDao, healthCardDao, qrCodeScannerService)
    }
    
    @Test
    fun `addAllergy successfully adds new allergy`() = runTest {
        // Given
        val cardId = "HC_TEST_001"
        val newAllergy = Allergy(
            name = "PEANUTS",
            severity = AllergySeverity.LIFE_THREATENING,
            reaction = "Anaphylaxis"
        )
        
        val healthCardEntity = HealthCardEntity(
            cardId = cardId,
            villagerId = "villager_123",
            qrCodeData = "",
            bloodGroup = "A_POSITIVE",
            allergies = """[{"name":"PENICILLIN","severity":"SEVERE","reaction":"Rash"}]""",
            chronicConditions = "[]",
            currentMedications = "[]",
            vaccinationRecords = "[]",
            medicalHistory = "[]",
            issuedAt = System.currentTimeMillis(),
            lastUpdated = System.currentTimeMillis(),
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis()
        )
        
        whenever(healthCardDao.getHealthCardById(cardId)).thenReturn(healthCardEntity)
        
        // When
        val result = healthCardService.addAllergy(cardId, newAllergy)
        
        // Then
        assertTrue("Result should be success", result is Result.Success)
        val updatedHealthCard = (result as Result.Success).data
        
        assertEquals("Should have 2 allergies", 2, updatedHealthCard.allergies.size)
        assertTrue("Should contain new allergy", 
            updatedHealthCard.allergies.any { it.name == "PEANUTS" })
        
        verify(healthCardDao).getHealthCardById(cardId)
        verify(healthCardDao).updateHealthCard(any())
    }
    
    @Test
    fun `addMedication successfully adds new medication`() = runTest {
        // Given
        val cardId = "HC_TEST_002"
        val newMedication = Medication(
            name = "METFORMIN",
            dosage = "500mg",
            frequency = MedicationFrequency.TWICE_DAILY,
            prescribedBy = "Dr. Sharma"
        )
        
        val healthCardEntity = HealthCardEntity(
            cardId = cardId,
            villagerId = "villager_456",
            qrCodeData = "",
            bloodGroup = "B_POSITIVE",
            allergies = "[]",
            chronicConditions = "[]",
            currentMedications = "[]",
            vaccinationRecords = "[]",
            medicalHistory = "[]",
            issuedAt = System.currentTimeMillis(),
            lastUpdated = System.currentTimeMillis(),
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis()
        )
        
        whenever(healthCardDao.getHealthCardById(cardId)).thenReturn(healthCardEntity)
        
        // When
        val result = healthCardService.addMedication(cardId, newMedication)
        
        // Then
        assertTrue("Result should be success", result is Result.Success)
        val updatedHealthCard = (result as Result.Success).data
        
        assertEquals("Should have 1 medication", 1, updatedHealthCard.currentMedications.size)
        assertTrue("Should contain new medication", 
            updatedHealthCard.currentMedications.any { it.name == "METFORMIN" })
        
        verify(healthCardDao).getHealthCardById(cardId)
        verify(healthCardDao).updateHealthCard(any())
    }
    
    @Test
    fun `removeAllergy successfully removes allergy`() = runTest {
        // Given
        val cardId = "HC_TEST_003"
        
        val healthCardEntity = HealthCardEntity(
            cardId = cardId,
            villagerId = "villager_789",
            qrCodeData = "",
            bloodGroup = "O_POSITIVE",
            allergies = """[{"name":"PENICILLIN","severity":"SEVERE","reaction":"Rash"},{"name":"PEANUTS","severity":"LIFE_THREATENING","reaction":"Anaphylaxis"}]""",
            chronicConditions = "[]",
            currentMedications = "[]",
            vaccinationRecords = "[]",
            medicalHistory = "[]",
            issuedAt = System.currentTimeMillis(),
            lastUpdated = System.currentTimeMillis(),
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis()
        )
        
        whenever(healthCardDao.getHealthCardById(cardId)).thenReturn(healthCardEntity)
        
        // When
        val result = healthCardService.removeAllergy(cardId, "PENICILLIN")
        
        // Then
        assertTrue("Result should be success", result is Result.Success)
        val updatedHealthCard = (result as Result.Success).data
        
        assertEquals("Should have 1 allergy", 1, updatedHealthCard.allergies.size)
        assertFalse("Should not contain removed allergy", 
            updatedHealthCard.allergies.any { it.name == "PENICILLIN" })
        
        verify(healthCardDao).getHealthCardById(cardId)
        verify(healthCardDao).updateHealthCard(any())
    }
    
    @Test
    fun `removeMedication successfully removes medication`() = runTest {
        // Given
        val cardId = "HC_TEST_004"
        
        val healthCardEntity = HealthCardEntity(
            cardId = cardId,
            villagerId = "villager_012",
            qrCodeData = "",
            bloodGroup = "AB_POSITIVE",
            allergies = "[]",
            chronicConditions = "[]",
            currentMedications = """[{"name":"INSULIN","dosage":"10 units","frequency":"TWICE_DAILY","prescribedBy":"Dr. Kumar"},{"name":"METFORMIN","dosage":"500mg","frequency":"TWICE_DAILY","prescribedBy":"Dr. Sharma"}]""",
            vaccinationRecords = "[]",
            medicalHistory = "[]",
            issuedAt = System.currentTimeMillis(),
            lastUpdated = System.currentTimeMillis(),
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis()
        )
        
        whenever(healthCardDao.getHealthCardById(cardId)).thenReturn(healthCardEntity)
        
        // When
        val result = healthCardService.removeMedication(cardId, "INSULIN")
        
        // Then
        assertTrue("Result should be success", result is Result.Success)
        val updatedHealthCard = (result as Result.Success).data
        
        assertEquals("Should have 1 medication", 1, updatedHealthCard.currentMedications.size)
        assertFalse("Should not contain removed medication", 
            updatedHealthCard.currentMedications.any { it.name == "INSULIN" })
        
        verify(healthCardDao).getHealthCardById(cardId)
        verify(healthCardDao).updateHealthCard(any())
    }
    
    @Test
    fun `addChronicCondition successfully adds new chronic condition`() = runTest {
        // Given
        val cardId = "HC_TEST_005"
        val newCondition = ChronicCondition(
            name = "DIABETES",
            severity = ConditionSeverity.MODERATE,
            currentStatus = ConditionStatus.STABLE,
            notes = "Type 2 Diabetes"
        )
        
        val healthCardEntity = HealthCardEntity(
            cardId = cardId,
            villagerId = "villager_345",
            qrCodeData = "",
            bloodGroup = "A_POSITIVE",
            allergies = "[]",
            chronicConditions = """[{"name":"HYPERTENSION","severity":"MILD","currentStatus":"STABLE"}]""",
            currentMedications = "[]",
            vaccinationRecords = "[]",
            medicalHistory = "[]",
            issuedAt = System.currentTimeMillis(),
            lastUpdated = System.currentTimeMillis(),
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis()
        )
        
        whenever(healthCardDao.getHealthCardById(cardId)).thenReturn(healthCardEntity)
        
        // When
        val result = healthCardService.addChronicCondition(cardId, newCondition)
        
        // Then
        assertTrue("Result should be success", result is Result.Success)
        val updatedHealthCard = (result as Result.Success).data
        
        assertEquals("Should have 2 chronic conditions", 2, updatedHealthCard.chronicConditions.size)
        assertTrue("Should contain new chronic condition", 
            updatedHealthCard.chronicConditions.any { it.name == "DIABETES" })
        
        verify(healthCardDao).getHealthCardById(cardId)
        verify(healthCardDao).updateHealthCard(any())
    }
    
    @Test
    fun `removeChronicCondition successfully removes chronic condition`() = runTest {
        // Given
        val cardId = "HC_TEST_006"
        
        val healthCardEntity = HealthCardEntity(
            cardId = cardId,
            villagerId = "villager_678",
            qrCodeData = "",
            bloodGroup = "B_POSITIVE",
            allergies = "[]",
            chronicConditions = """[{"name":"HYPERTENSION","severity":"MILD","currentStatus":"STABLE"},{"name":"DIABETES","severity":"MODERATE","currentStatus":"STABLE"}]""",
            currentMedications = "[]",
            vaccinationRecords = "[]",
            medicalHistory = "[]",
            issuedAt = System.currentTimeMillis(),
            lastUpdated = System.currentTimeMillis(),
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis()
        )
        
        whenever(healthCardDao.getHealthCardById(cardId)).thenReturn(healthCardEntity)
        
        // When
        val result = healthCardService.removeChronicCondition(cardId, "HYPERTENSION")
        
        // Then
        assertTrue("Result should be success", result is Result.Success)
        val updatedHealthCard = (result as Result.Success).data
        
        assertEquals("Should have 1 chronic condition", 1, updatedHealthCard.chronicConditions.size)
        assertFalse("Should not contain removed chronic condition", 
            updatedHealthCard.chronicConditions.any { it.name == "HYPERTENSION" })
        
        verify(healthCardDao).getHealthCardById(cardId)
        verify(healthCardDao).updateHealthCard(any())
    }
    
    @Test
    fun `addChronicCondition fails when condition already exists`() = runTest {
        // Given
        val cardId = "HC_TEST_007"
        val duplicateCondition = ChronicCondition(
            name = "DIABETES",
            severity = ConditionSeverity.MODERATE,
            currentStatus = ConditionStatus.STABLE
        )
        
        val healthCardEntity = HealthCardEntity(
            cardId = cardId,
            villagerId = "villager_901",
            qrCodeData = "",
            bloodGroup = "O_POSITIVE",
            allergies = "[]",
            chronicConditions = """[{"name":"DIABETES","severity":"MILD","currentStatus":"STABLE"}]""",
            currentMedications = "[]",
            vaccinationRecords = "[]",
            medicalHistory = "[]",
            issuedAt = System.currentTimeMillis(),
            lastUpdated = System.currentTimeMillis(),
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis()
        )
        
        whenever(healthCardDao.getHealthCardById(cardId)).thenReturn(healthCardEntity)
        
        // When
        val result = healthCardService.addChronicCondition(cardId, duplicateCondition)
        
        // Then
        assertTrue("Result should be error", result is Result.Error)
        val error = result as Result.Error
        assertTrue("Error message should mention duplicate", 
            error.message.contains("already exists", ignoreCase = true))
        
        verify(healthCardDao).getHealthCardById(cardId)
        verify(healthCardDao, never()).updateHealthCard(any())
    }
    
    @Test
    fun `removeChronicCondition fails when condition not found`() = runTest {
        // Given
        val cardId = "HC_TEST_008"
        
        val healthCardEntity = HealthCardEntity(
            cardId = cardId,
            villagerId = "villager_234",
            qrCodeData = "",
            bloodGroup = "AB_NEGATIVE",
            allergies = "[]",
            chronicConditions = """[{"name":"HYPERTENSION","severity":"MILD","currentStatus":"STABLE"}]""",
            currentMedications = "[]",
            vaccinationRecords = "[]",
            medicalHistory = "[]",
            issuedAt = System.currentTimeMillis(),
            lastUpdated = System.currentTimeMillis(),
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis()
        )
        
        whenever(healthCardDao.getHealthCardById(cardId)).thenReturn(healthCardEntity)
        
        // When
        val result = healthCardService.removeChronicCondition(cardId, "DIABETES")
        
        // Then
        assertTrue("Result should be error", result is Result.Error)
        val error = result as Result.Error
        assertTrue("Error message should mention not found", 
            error.message.contains("not found", ignoreCase = true))
        
        verify(healthCardDao).getHealthCardById(cardId)
        verify(healthCardDao, never()).updateHealthCard(any())
    }
}
