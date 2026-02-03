package com.example.healthsetu.services

import com.example.healthsetu.data.local.dao.HealthCardDao
import com.example.healthsetu.data.local.dao.VillagerDao
import com.example.healthsetu.data.local.entities.HealthCardEntity
import com.example.healthsetu.models.*
import com.example.healthsetu.utils.QRCodeUtils
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test
import org.junit.Assert.*
import org.mockito.Mock
import org.mockito.MockitoAnnotations
import org.mockito.kotlin.*

/**
 * Unit tests for HealthCardServiceImpl
 * Tests health card operations including QR code generation and scanning
 */
class HealthCardServiceImplTest {
    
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
    fun `createHealthCard generates QR code with correct data`() = runTest {
        // Given
        val villagerId = "villager_123"
        val bloodGroup = BloodGroup.B_POSITIVE
        val allergies = listOf(
            Allergy(name = "PENICILLIN", severity = AllergySeverity.SEVERE, reaction = "Rash")
        )
        val chronicConditions = listOf(
            ChronicCondition(name = "DIABETES", severity = ConditionSeverity.MODERATE)
        )
        val medications = listOf(
            Medication(name = "INSULIN", dosage = "10 units", isEmergencyMedication = true)
        )
        
        // When
        val result = healthCardService.createHealthCard(
            villagerId = villagerId,
            bloodGroup = bloodGroup,
            allergies = allergies,
            chronicConditions = chronicConditions,
            currentMedications = medications
        )
        
        // Then
        assertTrue("Result should be success", result is Result.Success)
        val healthCard = (result as Result.Success).data
        
        assertNotNull("Health card should not be null", healthCard)
        assertEquals("Blood group should match", bloodGroup, healthCard.bloodGroup)
        assertEquals("Allergies should match", allergies, healthCard.allergies)
        assertEquals("Chronic conditions should match", chronicConditions, healthCard.chronicConditions)
        assertEquals("Medications should match", medications, healthCard.currentMedications)
        
        // Verify QR code data contains expected information
        val parsedQRData = QRCodeUtils.parseHealthCardQRData(healthCard.qrCodeData)
        assertNotNull("QR data should be parseable", parsedQRData)
        assertEquals("QR should contain card ID", healthCard.cardId, parsedQRData?.get("cardId"))
        assertEquals("QR should contain blood group", bloodGroup.name, parsedQRData?.get("bloodGroup"))
        
        // Verify DAO interaction
        verify(healthCardDao).insertHealthCard(any())
    }
    
    @Test
    fun `generateQRCode returns valid QR data for existing health card`() = runTest {
        // Given
        val cardId = "HC_123456"
        val healthCard = HealthCard(
            cardId = cardId,
            bloodGroup = BloodGroup.A_POSITIVE,
            allergies = listOf(Allergy(name = "SHELLFISH", reaction = "Swelling")),
            currentMedications = listOf(
                Medication(name = "EPINEPHRINE", dosage = "0.3mg", isEmergencyMedication = true)
            )
        )
        val healthCardEntity = HealthCardEntity(
            cardId = cardId,
            villagerId = "villager_123",
            qrCodeData = "",
            bloodGroup = "A_POSITIVE",
            allergies = """[{"name":"SHELLFISH","reaction":"Swelling"}]""",
            chronicConditions = "[]",
            currentMedications = """[{"name":"EPINEPHRINE","dosage":"0.3mg","isEmergencyMedication":true}]""",
            vaccinationRecords = "[]",
            medicalHistory = "[]",
            issuedAt = System.currentTimeMillis(),
            lastUpdated = System.currentTimeMillis(),
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis()
        )
        
        whenever(healthCardDao.getHealthCardById(cardId)).thenReturn(healthCardEntity)
        
        // When
        val result = healthCardService.generateQRCode(cardId)
        
        // Then
        assertTrue("Result should be success", result is Result.Success)
        val qrData = (result as Result.Success).data
        
        assertTrue("QR data should be valid HealthSetu format", QRCodeUtils.isValidHealthCardQR(qrData))
        assertEquals("QR should contain correct card ID", cardId, QRCodeUtils.extractCardIdFromQR(qrData))
        
        verify(healthCardDao).getHealthCardById(cardId)
    }
    
    @Test
    fun `generateQRCode returns error for non-existent health card`() = runTest {
        // Given
        val cardId = "NON_EXISTENT"
        whenever(healthCardDao.getHealthCardById(cardId)).thenReturn(null)
        
        // When
        val result = healthCardService.generateQRCode(cardId)
        
        // Then
        assertTrue("Result should be error", result is Result.Error)
        val error = result as Result.Error
        assertTrue("Error message should mention card not found", 
            error.message.contains("not found"))
    }
    
    @Test
    fun `scanQRCode returns health card for valid QR data`() = runTest {
        // Given
        val cardId = "HC_789012"
        val qrData = QRCodeUtils.generateHealthCardQRData(
            cardId = cardId,
            bloodGroup = "O_POSITIVE"
        )
        val healthCardEntity = HealthCardEntity(
            cardId = cardId,
            villagerId = "villager_456",
            qrCodeData = qrData,
            bloodGroup = "O_POSITIVE",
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
        val result = healthCardService.scanQRCode(qrData)
        
        // Then
        assertTrue("Result should be success", result is Result.Success)
        val healthCard = (result as Result.Success).data
        
        assertNotNull("Health card should not be null", healthCard)
        assertEquals("Card ID should match", cardId, healthCard?.cardId)
        assertEquals("Blood group should match", BloodGroup.O_POSITIVE, healthCard?.bloodGroup)
        
        verify(healthCardDao).getHealthCardById(cardId)
    }
    
    @Test
    fun `scanQRCode returns error for invalid QR format`() = runTest {
        // Given
        val invalidQRData = "invalid qr code data"
        
        // When
        val result = healthCardService.scanQRCode(invalidQRData)
        
        // Then
        assertTrue("Result should be error", result is Result.Error)
        val error = result as Result.Error
        assertTrue("Error message should mention invalid format", 
            error.message.contains("valid HealthSetu"))
    }
    
    @Test
    fun `scanQRCode returns error for QR with missing card ID`() = runTest {
        // Given - QR data without card ID
        val invalidQRData = """{"type": "HEALTHSETU_CARD", "version": "1.0", "bloodGroup": "A_POSITIVE"}"""
        
        // When
        val result = healthCardService.scanQRCode(invalidQRData)
        
        // Then
        assertTrue("Result should be error", result is Result.Error)
        val error = result as Result.Error
        assertTrue("Error message should mention card ID extraction", 
            error.message.contains("extract card ID"))
    }
    
    @Test
    fun `updateHealthCard regenerates QR code with updated data`() = runTest {
        // Given
        val cardId = "HC_UPDATE_TEST"
        val originalHealthCard = HealthCard(
            cardId = cardId,
            bloodGroup = BloodGroup.AB_POSITIVE,
            allergies = listOf(Allergy(name = "LATEX", reaction = "Rash"))
        )
        val updatedHealthCard = originalHealthCard.copy(
            allergies = listOf(
                Allergy(name = "LATEX", reaction = "Rash"),
                Allergy(name = "PEANUTS", reaction = "Anaphylaxis")
            )
        )
        val healthCardEntity = HealthCardEntity(
            cardId = cardId,
            villagerId = "villager_789",
            qrCodeData = "",
            bloodGroup = "AB_POSITIVE",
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
        val result = healthCardService.updateHealthCard(updatedHealthCard)
        
        // Then
        assertTrue("Result should be success", result is Result.Success)
        val resultHealthCard = (result as Result.Success).data
        
        // Verify QR code was regenerated with updated data
        val parsedQRData = QRCodeUtils.parseHealthCardQRData(resultHealthCard.qrCodeData)
        assertNotNull("Updated QR data should be parseable", parsedQRData)
        assertEquals("QR should contain card ID", cardId, parsedQRData?.get("cardId"))
        
        verify(healthCardDao).getHealthCardById(cardId)
        verify(healthCardDao).updateHealthCard(any())
    }
    
    @Test
    fun `getOfflineHealthCard retrieves health card from local database`() = runTest {
        // Given
        val cardId = "HC_OFFLINE_TEST"
        val healthCardEntity = HealthCardEntity(
            cardId = cardId,
            villagerId = "villager_offline",
            qrCodeData = "",
            bloodGroup = "B_NEGATIVE",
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
        val result = healthCardService.getOfflineHealthCard(cardId)
        
        // Then
        assertTrue("Result should be success", result is Result.Success)
        val healthCard = (result as Result.Success).data
        
        assertNotNull("Health card should not be null", healthCard)
        assertEquals("Card ID should match", cardId, healthCard?.cardId)
        assertEquals("Blood group should match", BloodGroup.B_NEGATIVE, healthCard?.bloodGroup)
        
        verify(healthCardDao).getHealthCardById(cardId)
    }
    
    @Test
    fun `getOfflineHealthCard returns null for non-existent card`() = runTest {
        // Given
        val cardId = "NON_EXISTENT_OFFLINE"
        whenever(healthCardDao.getHealthCardById(cardId)).thenReturn(null)
        
        // When
        val result = healthCardService.getOfflineHealthCard(cardId)
        
        // Then
        assertTrue("Result should be success", result is Result.Success)
        val healthCard = (result as Result.Success).data
        
        assertNull("Health card should be null", healthCard)
        
        verify(healthCardDao).getHealthCardById(cardId)
    }
}