package com.example.healthsetu.services

import com.example.healthsetu.data.local.dao.HealthCardDao
import com.example.healthsetu.data.local.dao.VillagerDao
import com.example.healthsetu.data.local.entities.HealthCardEntity
import com.example.healthsetu.models.*
import com.google.gson.Gson
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test
import org.junit.Assert.*
import org.mockito.Mock
import org.mockito.MockitoAnnotations
import org.mockito.kotlin.*

/**
 * Focused tests for export/import functionality
 */
class HealthCardExportImportTest {
    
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
    fun `export and import health card maintains data integrity`() = runTest {
        // Given - Create a health card with various data
        val cardId = "HC_ROUNDTRIP_TEST"
        val originalHealthCard = HealthCard(
            cardId = cardId,
            bloodGroup = BloodGroup.AB_POSITIVE,
            allergies = listOf(
                Allergy(name = "PENICILLIN", severity = AllergySeverity.SEVERE, reaction = "Rash"),
                Allergy(name = "SHELLFISH", severity = AllergySeverity.MODERATE, reaction = "Swelling")
            ),
            chronicConditions = listOf(
                ChronicCondition(name = "DIABETES", severity = ConditionSeverity.MODERATE),
                ChronicCondition(name = "HYPERTENSION", severity = ConditionSeverity.MILD)
            ),
            currentMedications = listOf(
                Medication(name = "METFORMIN", dosage = "500mg", frequency = MedicationFrequency.TWICE_DAILY),
                Medication(name = "LISINOPRIL", dosage = "10mg", frequency = MedicationFrequency.ONCE_DAILY)
            )
        )
        
        val healthCardEntity = HealthCardEntity(
            cardId = cardId,
            villagerId = "villager_123",
            qrCodeData = "",
            bloodGroup = "AB_POSITIVE",
            allergies = """[{"name":"PENICILLIN","severity":"SEVERE","reaction":"Rash"},{"name":"SHELLFISH","severity":"MODERATE","reaction":"Swelling"}]""",
            chronicConditions = """[{"name":"DIABETES","severity":"MODERATE"},{"name":"HYPERTENSION","severity":"MILD"}]""",
            currentMedications = """[{"name":"METFORMIN","dosage":"500mg","frequency":"TWICE_DAILY"},{"name":"LISINOPRIL","dosage":"10mg","frequency":"ONCE_DAILY"}]""",
            vaccinationRecords = "[]",
            medicalHistory = "[]",
            issuedAt = System.currentTimeMillis(),
            lastUpdated = System.currentTimeMillis(),
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis()
        )
        
        whenever(healthCardDao.getHealthCardById(cardId)).thenReturn(healthCardEntity)
        
        // When - Export the health card
        val exportResult = healthCardService.exportHealthCardData(cardId, ExportFormat.JSON)
        
        // Then - Export should succeed
        assertTrue("Export should succeed", exportResult is Result.Success)
        val jsonString = (exportResult as Result.Success).data
        
        // Verify JSON contains expected data
        assertTrue("JSON should contain card ID", jsonString.contains(cardId))
        assertTrue("JSON should contain blood group", jsonString.contains("AB_POSITIVE"))
        assertTrue("JSON should contain allergies", jsonString.contains("PENICILLIN"))
        assertTrue("JSON should contain chronic conditions", jsonString.contains("DIABETES"))
        assertTrue("JSON should contain medications", jsonString.contains("METFORMIN"))
        
        // When - Import the health card back
        val importResult = healthCardService.importHealthCardData(jsonString, ExportFormat.JSON)
        
        // Then - Import should succeed
        assertTrue("Import should succeed", importResult is Result.Success)
        val importedHealthCard = (importResult as Result.Success).data
        
        // Verify imported data matches original
        assertEquals("Card ID should match", originalHealthCard.cardId, importedHealthCard.cardId)
        assertEquals("Blood group should match", originalHealthCard.bloodGroup, importedHealthCard.bloodGroup)
        assertEquals("Number of allergies should match", originalHealthCard.allergies.size, importedHealthCard.allergies.size)
        assertEquals("Number of chronic conditions should match", originalHealthCard.chronicConditions.size, importedHealthCard.chronicConditions.size)
        assertEquals("Number of medications should match", originalHealthCard.currentMedications.size, importedHealthCard.currentMedications.size)
        
        // Verify specific allergy data
        val importedPenicillinAllergy = importedHealthCard.allergies.find { it.name == "PENICILLIN" }
        assertNotNull("Penicillin allergy should exist", importedPenicillinAllergy)
        assertEquals("Allergy severity should match", AllergySeverity.SEVERE, importedPenicillinAllergy?.severity)
        assertEquals("Allergy reaction should match", "Rash", importedPenicillinAllergy?.reaction)
        
        verify(healthCardDao, times(2)).getHealthCardById(cardId)
        verify(healthCardDao).updateHealthCard(any())
    }
    
    @Test
    fun `exported JSON is valid and parseable by Gson`() = runTest {
        // Given
        val cardId = "HC_JSON_VALID_TEST"
        val healthCardEntity = HealthCardEntity(
            cardId = cardId,
            villagerId = "villager_456",
            qrCodeData = "",
            bloodGroup = "O_NEGATIVE",
            allergies = """[{"name":"LATEX","reaction":"Rash"}]""",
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
        val result = healthCardService.exportHealthCardData(cardId, ExportFormat.JSON)
        
        // Then
        assertTrue("Result should be success", result is Result.Success)
        val jsonString = (result as Result.Success).data
        
        // Verify JSON is valid by parsing it with Gson
        val gson = Gson()
        val parsedHealthCard = gson.fromJson(jsonString, HealthCard::class.java)
        
        assertNotNull("Parsed health card should not be null", parsedHealthCard)
        assertEquals("Card ID should match", cardId, parsedHealthCard.cardId)
        assertEquals("Blood group should match", BloodGroup.O_NEGATIVE, parsedHealthCard.bloodGroup)
        assertEquals("Should have 1 allergy", 1, parsedHealthCard.allergies.size)
        assertEquals("Allergy name should match", "LATEX", parsedHealthCard.allergies[0].name)
    }
}
