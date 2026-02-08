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
    
    @Test
    fun `addAllergy adds new allergy to health card`() = runTest {
        // Given
        val cardId = "HC_ALLERGY_TEST"
        val existingAllergy = Allergy(name = "PENICILLIN", severity = AllergySeverity.SEVERE, reaction = "Rash")
        val newAllergy = Allergy(name = "PEANUTS", severity = AllergySeverity.LIFE_THREATENING, reaction = "Anaphylaxis")
        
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
        assertTrue("Should contain new allergy", updatedHealthCard.allergies.any { it.name == "PEANUTS" })
        assertTrue("Should contain existing allergy", updatedHealthCard.allergies.any { it.name == "PENICILLIN" })
        
        verify(healthCardDao).getHealthCardById(cardId)
        verify(healthCardDao).updateHealthCard(any())
    }
    
    @Test
    fun `addAllergy returns error for duplicate allergy`() = runTest {
        // Given
        val cardId = "HC_DUPLICATE_ALLERGY"
        val existingAllergy = Allergy(name = "PENICILLIN", severity = AllergySeverity.SEVERE, reaction = "Rash")
        val duplicateAllergy = Allergy(name = "penicillin", severity = AllergySeverity.MODERATE, reaction = "Different reaction")
        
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
        val result = healthCardService.addAllergy(cardId, duplicateAllergy)
        
        // Then
        assertTrue("Result should be error", result is Result.Error)
        val error = result as Result.Error
        assertTrue("Error message should mention duplicate", error.message.contains("already exists"))
        
        verify(healthCardDao).getHealthCardById(cardId)
        verify(healthCardDao, never()).updateHealthCard(any())
    }
    
    @Test
    fun `addAllergy returns error for non-existent health card`() = runTest {
        // Given
        val cardId = "NON_EXISTENT"
        val allergy = Allergy(name = "LATEX", reaction = "Rash")
        
        whenever(healthCardDao.getHealthCardById(cardId)).thenReturn(null)
        
        // When
        val result = healthCardService.addAllergy(cardId, allergy)
        
        // Then
        assertTrue("Result should be error", result is Result.Error)
        val error = result as Result.Error
        assertTrue("Error message should mention card not found", error.message.contains("not found"))
        
        verify(healthCardDao).getHealthCardById(cardId)
        verify(healthCardDao, never()).updateHealthCard(any())
    }
    
    @Test
    fun `removeAllergy removes allergy from health card`() = runTest {
        // Given
        val cardId = "HC_REMOVE_ALLERGY"
        
        val healthCardEntity = HealthCardEntity(
            cardId = cardId,
            villagerId = "villager_123",
            qrCodeData = "",
            bloodGroup = "A_POSITIVE",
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
        assertFalse("Should not contain removed allergy", updatedHealthCard.allergies.any { it.name == "PENICILLIN" })
        assertTrue("Should contain remaining allergy", updatedHealthCard.allergies.any { it.name == "PEANUTS" })
        
        verify(healthCardDao).getHealthCardById(cardId)
        verify(healthCardDao).updateHealthCard(any())
    }
    
    @Test
    fun `removeAllergy returns error for non-existent allergy`() = runTest {
        // Given
        val cardId = "HC_NO_ALLERGY"
        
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
        val result = healthCardService.removeAllergy(cardId, "SHELLFISH")
        
        // Then
        assertTrue("Result should be error", result is Result.Error)
        val error = result as Result.Error
        assertTrue("Error message should mention allergy not found", error.message.contains("not found"))
        
        verify(healthCardDao).getHealthCardById(cardId)
        verify(healthCardDao, never()).updateHealthCard(any())
    }
    
    @Test
    fun `addMedication adds new medication to health card`() = runTest {
        // Given
        val cardId = "HC_MEDICATION_TEST"
        val newMedication = Medication(
            name = "METFORMIN",
            dosage = "500mg",
            frequency = MedicationFrequency.TWICE_DAILY,
            prescribedBy = "Dr. Sharma",
            isEmergencyMedication = false
        )
        
        val healthCardEntity = HealthCardEntity(
            cardId = cardId,
            villagerId = "villager_123",
            qrCodeData = "",
            bloodGroup = "A_POSITIVE",
            allergies = "[]",
            chronicConditions = "[]",
            currentMedications = """[{"name":"INSULIN","dosage":"10 units","frequency":"TWICE_DAILY","prescribedBy":"Dr. Kumar","isEmergencyMedication":true}]""",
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
        
        assertEquals("Should have 2 medications", 2, updatedHealthCard.currentMedications.size)
        assertTrue("Should contain new medication", updatedHealthCard.currentMedications.any { it.name == "METFORMIN" })
        assertTrue("Should contain existing medication", updatedHealthCard.currentMedications.any { it.name == "INSULIN" })
        
        verify(healthCardDao).getHealthCardById(cardId)
        verify(healthCardDao).updateHealthCard(any())
    }
    
    @Test
    fun `addMedication returns error for duplicate medication`() = runTest {
        // Given
        val cardId = "HC_DUPLICATE_MED"
        val duplicateMedication = Medication(
            name = "insulin",
            dosage = "15 units",
            frequency = MedicationFrequency.ONCE_DAILY,
            prescribedBy = "Dr. Patel"
        )
        
        val healthCardEntity = HealthCardEntity(
            cardId = cardId,
            villagerId = "villager_123",
            qrCodeData = "",
            bloodGroup = "A_POSITIVE",
            allergies = "[]",
            chronicConditions = "[]",
            currentMedications = """[{"name":"INSULIN","dosage":"10 units","frequency":"TWICE_DAILY","prescribedBy":"Dr. Kumar","isEmergencyMedication":true}]""",
            vaccinationRecords = "[]",
            medicalHistory = "[]",
            issuedAt = System.currentTimeMillis(),
            lastUpdated = System.currentTimeMillis(),
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis()
        )
        
        whenever(healthCardDao.getHealthCardById(cardId)).thenReturn(healthCardEntity)
        
        // When
        val result = healthCardService.addMedication(cardId, duplicateMedication)
        
        // Then
        assertTrue("Result should be error", result is Result.Error)
        val error = result as Result.Error
        assertTrue("Error message should mention duplicate", error.message.contains("already exists"))
        
        verify(healthCardDao).getHealthCardById(cardId)
        verify(healthCardDao, never()).updateHealthCard(any())
    }
    
    @Test
    fun `removeMedication removes medication from health card`() = runTest {
        // Given
        val cardId = "HC_REMOVE_MED"
        
        val healthCardEntity = HealthCardEntity(
            cardId = cardId,
            villagerId = "villager_123",
            qrCodeData = "",
            bloodGroup = "A_POSITIVE",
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
        assertFalse("Should not contain removed medication", updatedHealthCard.currentMedications.any { it.name == "INSULIN" })
        assertTrue("Should contain remaining medication", updatedHealthCard.currentMedications.any { it.name == "METFORMIN" })
        
        verify(healthCardDao).getHealthCardById(cardId)
        verify(healthCardDao).updateHealthCard(any())
    }
    
    @Test
    fun `removeMedication returns error for non-existent medication`() = runTest {
        // Given
        val cardId = "HC_NO_MED"
        
        val healthCardEntity = HealthCardEntity(
            cardId = cardId,
            villagerId = "villager_123",
            qrCodeData = "",
            bloodGroup = "A_POSITIVE",
            allergies = "[]",
            chronicConditions = "[]",
            currentMedications = """[{"name":"INSULIN","dosage":"10 units","frequency":"TWICE_DAILY","prescribedBy":"Dr. Kumar"}]""",
            vaccinationRecords = "[]",
            medicalHistory = "[]",
            issuedAt = System.currentTimeMillis(),
            lastUpdated = System.currentTimeMillis(),
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis()
        )
        
        whenever(healthCardDao.getHealthCardById(cardId)).thenReturn(healthCardEntity)
        
        // When
        val result = healthCardService.removeMedication(cardId, "ASPIRIN")
        
        // Then
        assertTrue("Result should be error", result is Result.Error)
        val error = result as Result.Error
        assertTrue("Error message should mention medication not found", error.message.contains("not found"))
        
        verify(healthCardDao).getHealthCardById(cardId)
        verify(healthCardDao, never()).updateHealthCard(any())
    }

    @Test
    fun `addVaccinationRecord adds new vaccination to health card`() = runTest {
        // Given
        val cardId = "HC_VACCINATION_TEST"
        val newVaccination = VaccinationRecord(
            vaccineName = "COVID-19",
            vaccineType = VaccineType.ROUTINE_IMMUNIZATION,
            administeredDate = com.google.firebase.Timestamp.now(),
            batchNumber = "BATCH123",
            administeredBy = "Dr. Sharma",
            administrationSite = "Left arm"
        )
        
        val healthCardEntity = HealthCardEntity(
            cardId = cardId,
            villagerId = "villager_123",
            qrCodeData = "",
            bloodGroup = "A_POSITIVE",
            allergies = "[]",
            chronicConditions = "[]",
            currentMedications = "[]",
            vaccinationRecords = """[{"vaccineName":"BCG","vaccineType":"ROUTINE_IMMUNIZATION","administeredDate":{"seconds":1640000000,"nanoseconds":0},"administeredBy":"Dr. Kumar"}]""",
            medicalHistory = "[]",
            issuedAt = System.currentTimeMillis(),
            lastUpdated = System.currentTimeMillis(),
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis()
        )
        
        whenever(healthCardDao.getHealthCardById(cardId)).thenReturn(healthCardEntity)
        
        // When
        val result = healthCardService.addVaccinationRecord(cardId, newVaccination)
        
        // Then
        assertTrue("Result should be success", result is Result.Success)
        val updatedHealthCard = (result as Result.Success).data
        
        assertEquals("Should have 2 vaccination records", 2, updatedHealthCard.vaccinationRecords.size)
        assertTrue("Should contain new vaccination", updatedHealthCard.vaccinationRecords.any { it.vaccineName == "COVID-19" })
        assertTrue("Should contain existing vaccination", updatedHealthCard.vaccinationRecords.any { it.vaccineName == "BCG" })
        
        verify(healthCardDao).getHealthCardById(cardId)
        verify(healthCardDao).updateHealthCard(any())
    }
    
    @Test
    fun `addVaccinationRecord returns error for duplicate vaccination`() = runTest {
        // Given
        val cardId = "HC_DUPLICATE_VACCINATION"
        val administeredDate = com.google.firebase.Timestamp.now()
        val duplicateVaccination = VaccinationRecord(
            vaccineName = "BCG",
            vaccineType = VaccineType.ROUTINE_IMMUNIZATION,
            administeredDate = administeredDate,
            administeredBy = "Dr. Patel"
        )
        
        val healthCardEntity = HealthCardEntity(
            cardId = cardId,
            villagerId = "villager_123",
            qrCodeData = "",
            bloodGroup = "A_POSITIVE",
            allergies = "[]",
            chronicConditions = "[]",
            currentMedications = "[]",
            vaccinationRecords = """[{"vaccineName":"BCG","vaccineType":"ROUTINE_IMMUNIZATION","administeredDate":{"seconds":${administeredDate.seconds},"nanoseconds":${administeredDate.nanoseconds}},"administeredBy":"Dr. Kumar"}]""",
            medicalHistory = "[]",
            issuedAt = System.currentTimeMillis(),
            lastUpdated = System.currentTimeMillis(),
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis()
        )
        
        whenever(healthCardDao.getHealthCardById(cardId)).thenReturn(healthCardEntity)
        
        // When
        val result = healthCardService.addVaccinationRecord(cardId, duplicateVaccination)
        
        // Then
        assertTrue("Result should be error", result is Result.Error)
        val error = result as Result.Error
        assertTrue("Error message should mention duplicate", error.message.contains("already exists"))
        
        verify(healthCardDao).getHealthCardById(cardId)
        verify(healthCardDao, never()).updateHealthCard(any())
    }
    
    @Test
    fun `addVaccinationRecord returns error for invalid vaccination record`() = runTest {
        // Given
        val cardId = "HC_INVALID_VACCINATION"
        val invalidVaccination = VaccinationRecord(
            vaccineName = "", // Invalid: empty name
            vaccineType = VaccineType.ROUTINE_IMMUNIZATION,
            administeredDate = null, // Invalid: null date
            administeredBy = "" // Invalid: empty administrator
        )
        
        val healthCardEntity = HealthCardEntity(
            cardId = cardId,
            villagerId = "villager_123",
            qrCodeData = "",
            bloodGroup = "A_POSITIVE",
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
        val result = healthCardService.addVaccinationRecord(cardId, invalidVaccination)
        
        // Then
        assertTrue("Result should be error", result is Result.Error)
        val error = result as Result.Error
        assertTrue("Error message should mention validation failure", error.message.contains("validation failed"))
        
        verify(healthCardDao).getHealthCardById(cardId)
        verify(healthCardDao, never()).updateHealthCard(any())
    }
    
    @Test
    fun `addVaccinationRecord returns error for non-existent health card`() = runTest {
        // Given
        val cardId = "NON_EXISTENT"
        val vaccination = VaccinationRecord(
            vaccineName = "COVID-19",
            vaccineType = VaccineType.ROUTINE_IMMUNIZATION,
            administeredDate = com.google.firebase.Timestamp.now(),
            administeredBy = "Dr. Sharma"
        )
        
        whenever(healthCardDao.getHealthCardById(cardId)).thenReturn(null)
        
        // When
        val result = healthCardService.addVaccinationRecord(cardId, vaccination)
        
        // Then
        assertTrue("Result should be error", result is Result.Error)
        val error = result as Result.Error
        assertTrue("Error message should mention card not found", error.message.contains("not found"))
        
        verify(healthCardDao).getHealthCardById(cardId)
        verify(healthCardDao, never()).updateHealthCard(any())
    }
    
    @Test
    fun `addMedicalHistoryEntry adds new entry to health card`() = runTest {
        // Given
        val cardId = "HC_MEDICAL_HISTORY_TEST"
        val newEntry = MedicalHistoryEntry(
            date = com.google.firebase.Timestamp.now(),
            condition = "Pneumonia",
            treatment = "Antibiotics and rest",
            doctor = "Dr. Sharma",
            hospital = "District Hospital",
            outcome = TreatmentOutcome.CURED,
            notes = "Recovered fully after 2 weeks"
        )
        
        val healthCardEntity = HealthCardEntity(
            cardId = cardId,
            villagerId = "villager_123",
            qrCodeData = "",
            bloodGroup = "A_POSITIVE",
            allergies = "[]",
            chronicConditions = "[]",
            currentMedications = "[]",
            vaccinationRecords = "[]",
            medicalHistory = """[{"date":{"seconds":1640000000,"nanoseconds":0},"condition":"Malaria","treatment":"Antimalarial drugs","doctor":"Dr. Kumar","outcome":"CURED"}]""",
            issuedAt = System.currentTimeMillis(),
            lastUpdated = System.currentTimeMillis(),
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis()
        )
        
        whenever(healthCardDao.getHealthCardById(cardId)).thenReturn(healthCardEntity)
        
        // When
        val result = healthCardService.addMedicalHistoryEntry(cardId, newEntry)
        
        // Then
        assertTrue("Result should be success", result is Result.Success)
        val updatedHealthCard = (result as Result.Success).data
        
        assertEquals("Should have 2 medical history entries", 2, updatedHealthCard.medicalHistory.size)
        assertTrue("Should contain new entry", updatedHealthCard.medicalHistory.any { it.condition == "Pneumonia" })
        assertTrue("Should contain existing entry", updatedHealthCard.medicalHistory.any { it.condition == "Malaria" })
        
        verify(healthCardDao).getHealthCardById(cardId)
        verify(healthCardDao).updateHealthCard(any())
    }
    
    @Test
    fun `addMedicalHistoryEntry returns error for invalid entry`() = runTest {
        // Given
        val cardId = "HC_INVALID_HISTORY"
        val invalidEntry = MedicalHistoryEntry(
            date = null, // Invalid: null date
            condition = "", // Invalid: empty condition
            treatment = "", // Invalid: empty treatment
            doctor = "Dr. Sharma"
        )
        
        val healthCardEntity = HealthCardEntity(
            cardId = cardId,
            villagerId = "villager_123",
            qrCodeData = "",
            bloodGroup = "A_POSITIVE",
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
        val result = healthCardService.addMedicalHistoryEntry(cardId, invalidEntry)
        
        // Then
        assertTrue("Result should be error", result is Result.Error)
        val error = result as Result.Error
        assertTrue("Error message should mention validation failure", error.message.contains("validation failed"))
        
        verify(healthCardDao).getHealthCardById(cardId)
        verify(healthCardDao, never()).updateHealthCard(any())
    }
    
    @Test
    fun `addMedicalHistoryEntry returns error for non-existent health card`() = runTest {
        // Given
        val cardId = "NON_EXISTENT"
        val entry = MedicalHistoryEntry(
            date = com.google.firebase.Timestamp.now(),
            condition = "Pneumonia",
            treatment = "Antibiotics",
            doctor = "Dr. Sharma"
        )
        
        whenever(healthCardDao.getHealthCardById(cardId)).thenReturn(null)
        
        // When
        val result = healthCardService.addMedicalHistoryEntry(cardId, entry)
        
        // Then
        assertTrue("Result should be error", result is Result.Error)
        val error = result as Result.Error
        assertTrue("Error message should mention card not found", error.message.contains("not found"))
        
        verify(healthCardDao).getHealthCardById(cardId)
        verify(healthCardDao, never()).updateHealthCard(any())
    }
    
    @Test
    fun `exportHealthCardData exports health card as JSON string`() = runTest {
        // Given
        val cardId = "HC_EXPORT_TEST"
        val healthCard = HealthCard(
            cardId = cardId,
            bloodGroup = BloodGroup.A_POSITIVE,
            allergies = listOf(
                Allergy(name = "PENICILLIN", severity = AllergySeverity.SEVERE, reaction = "Rash")
            ),
            chronicConditions = listOf(
                ChronicCondition(name = "DIABETES", severity = ConditionSeverity.MODERATE)
            ),
            currentMedications = listOf(
                Medication(name = "METFORMIN", dosage = "500mg", frequency = MedicationFrequency.TWICE_DAILY)
            )
        )
        
        val healthCardEntity = HealthCardEntity(
            cardId = cardId,
            villagerId = "villager_123",
            qrCodeData = "",
            bloodGroup = "A_POSITIVE",
            allergies = """[{"name":"PENICILLIN","severity":"SEVERE","reaction":"Rash"}]""",
            chronicConditions = """[{"name":"DIABETES","severity":"MODERATE"}]""",
            currentMedications = """[{"name":"METFORMIN","dosage":"500mg","frequency":"TWICE_DAILY"}]""",
            vaccinationRecords = "[]",
            medicalHistory = "[]",
            issuedAt = System.currentTimeMillis(),
            lastUpdated = System.currentTimeMillis(),
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis()
        )
        
        whenever(healthCardDao.getHealthCardById(cardId)).thenReturn(healthCardEntity)
        
        // When
        val result = healthCardService.exportHealthCardData(cardId, ExportFormat.JSON)
        
        // Then
        assertTrue("Result should be success", result is Result.Success)
        val jsonString = (result as Result.Success).data
        
        assertNotNull("JSON string should not be null", jsonString)
        assertTrue("JSON should contain card ID", jsonString.contains(cardId))
        assertTrue("JSON should contain blood group", jsonString.contains("A_POSITIVE"))
        assertTrue("JSON should contain allergy", jsonString.contains("PENICILLIN"))
        assertTrue("JSON should contain chronic condition", jsonString.contains("DIABETES"))
        assertTrue("JSON should contain medication", jsonString.contains("METFORMIN"))
        
        verify(healthCardDao).getHealthCardById(cardId)
    }
    
    @Test
    fun `exportHealthCardData returns error for non-existent health card`() = runTest {
        // Given
        val cardId = "NON_EXISTENT"
        whenever(healthCardDao.getHealthCardById(cardId)).thenReturn(null)
        
        // When
        val result = healthCardService.exportHealthCardData(cardId, ExportFormat.JSON)
        
        // Then
        assertTrue("Result should be error", result is Result.Error)
        val error = result as Result.Error
        assertTrue("Error message should mention card not found", error.message.contains("not found"))
        
        verify(healthCardDao).getHealthCardById(cardId)
    }
    
    @Test
    fun `exportHealthCardData returns error for unsupported format`() = runTest {
        // Given
        val cardId = "HC_EXPORT_PDF"
        val healthCardEntity = HealthCardEntity(
            cardId = cardId,
            villagerId = "villager_123",
            qrCodeData = "",
            bloodGroup = "A_POSITIVE",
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
        val result = healthCardService.exportHealthCardData(cardId, ExportFormat.PDF)
        
        // Then
        assertTrue("Result should be error", result is Result.Error)
        val error = result as Result.Error
        assertTrue("Error message should mention format not supported", 
            error.message.contains("not yet implemented") || error.message.contains("not yet supported"))
        
        verify(healthCardDao).getHealthCardById(cardId)
    }
    
    @Test
    fun `importHealthCardData imports health card from JSON string`() = runTest {
        // Given
        val cardId = "HC_IMPORT_TEST"
        val jsonString = """
            {
                "cardId": "$cardId",
                "qrCodeData": "",
                "bloodGroup": "B_POSITIVE",
                "allergies": [
                    {
                        "name": "SHELLFISH",
                        "severity": "MODERATE",
                        "reaction": "Swelling"
                    }
                ],
                "chronicConditions": [
                    {
                        "name": "HYPERTENSION",
                        "severity": "MODERATE"
                    }
                ],
                "currentMedications": [
                    {
                        "name": "LISINOPRIL",
                        "dosage": "10mg",
                        "frequency": "ONCE_DAILY"
                    }
                ],
                "vaccinationRecords": [],
                "medicalHistory": []
            }
        """.trimIndent()
        
        val existingHealthCardEntity = HealthCardEntity(
            cardId = cardId,
            villagerId = "villager_456",
            qrCodeData = "",
            bloodGroup = "A_POSITIVE",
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
        
        whenever(healthCardDao.getHealthCardById(cardId)).thenReturn(existingHealthCardEntity)
        
        // When
        val result = healthCardService.importHealthCardData(jsonString, ExportFormat.JSON)
        
        // Then
        assertTrue("Result should be success", result is Result.Success)
        val importedHealthCard = (result as Result.Success).data
        
        assertEquals("Card ID should match", cardId, importedHealthCard.cardId)
        assertEquals("Blood group should match", BloodGroup.B_POSITIVE, importedHealthCard.bloodGroup)
        assertEquals("Should have 1 allergy", 1, importedHealthCard.allergies.size)
        assertEquals("Allergy name should match", "SHELLFISH", importedHealthCard.allergies[0].name)
        assertEquals("Should have 1 chronic condition", 1, importedHealthCard.chronicConditions.size)
        assertEquals("Condition name should match", "HYPERTENSION", importedHealthCard.chronicConditions[0].name)
        assertEquals("Should have 1 medication", 1, importedHealthCard.currentMedications.size)
        assertEquals("Medication name should match", "LISINOPRIL", importedHealthCard.currentMedications[0].name)
        
        verify(healthCardDao).getHealthCardById(cardId)
        verify(healthCardDao).updateHealthCard(any())
    }
    
    @Test
    fun `importHealthCardData returns error for invalid JSON`() = runTest {
        // Given
        val invalidJson = "{ invalid json syntax }"
        
        // When
        val result = healthCardService.importHealthCardData(invalidJson, ExportFormat.JSON)
        
        // Then
        assertTrue("Result should be error", result is Result.Error)
        val error = result as Result.Error
        assertTrue("Error message should mention JSON parsing", 
            error.message.contains("parse JSON") || error.message.contains("JsonSyntaxException"))
    }
    
    @Test
    fun `importHealthCardData returns error for non-existent health card`() = runTest {
        // Given
        val cardId = "HC_NEW_IMPORT"
        val jsonString = """
            {
                "cardId": "$cardId",
                "bloodGroup": "O_POSITIVE",
                "allergies": [],
                "chronicConditions": [],
                "currentMedications": [],
                "vaccinationRecords": [],
                "medicalHistory": []
            }
        """.trimIndent()
        
        whenever(healthCardDao.getHealthCardById(cardId)).thenReturn(null)
        
        // When
        val result = healthCardService.importHealthCardData(jsonString, ExportFormat.JSON)
        
        // Then
        assertTrue("Result should be error", result is Result.Error)
        val error = result as Result.Error
        assertTrue("Error message should mention villager context", 
            error.message.contains("villager") || error.message.contains("does not exist"))
        
        verify(healthCardDao).getHealthCardById(cardId)
        verify(healthCardDao, never()).updateHealthCard(any())
    }
    
    @Test
    fun `importHealthCardData returns error for invalid health card data`() = runTest {
        // Given
        val cardId = "HC_INVALID_IMPORT"
        val jsonString = """
            {
                "cardId": "",
                "bloodGroup": "INVALID_BLOOD_GROUP",
                "allergies": [
                    {
                        "name": "",
                        "reaction": ""
                    }
                ],
                "chronicConditions": [],
                "currentMedications": [],
                "vaccinationRecords": [],
                "medicalHistory": []
            }
        """.trimIndent()
        
        // When
        val result = healthCardService.importHealthCardData(jsonString, ExportFormat.JSON)
        
        // Then
        assertTrue("Result should be error", result is Result.Error)
        val error = result as Result.Error
        assertTrue("Error message should mention validation", 
            error.message.contains("validation") || error.message.contains("Invalid"))
    }
    
    @Test
    fun `importHealthCardData returns error for unsupported format`() = runTest {
        // Given
        val data = "some data"
        
        // When
        val result = healthCardService.importHealthCardData(data, ExportFormat.PDF)
        
        // Then
        assertTrue("Result should be error", result is Result.Error)
        val error = result as Result.Error
        assertTrue("Error message should mention format not supported", 
            error.message.contains("not yet implemented") || error.message.contains("not yet supported"))
    }
}
