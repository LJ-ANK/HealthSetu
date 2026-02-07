package com.example.healthsetu.services

import com.example.healthsetu.data.local.dao.HealthCardDao
import com.example.healthsetu.data.local.dao.VillagerDao
import com.example.healthsetu.data.local.entities.HealthCardEntity
import com.example.healthsetu.data.local.entities.VillagerEntity
import com.example.healthsetu.models.*
import com.google.firebase.Timestamp
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test
import org.junit.Assert.*
import org.mockito.Mock
import org.mockito.MockitoAnnotations
import org.mockito.kotlin.*

/**
 * Unit tests for HealthCardService sync methods
 * Tests basic sync functionality with last-write-wins strategy
 */
class HealthCardSyncTest {
    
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
    fun `syncHealthCard returns error for non-existent health card`() = runTest {
        // Given
        val cardId = "NON_EXISTENT_CARD"
        whenever(healthCardDao.getHealthCardById(cardId)).thenReturn(null)
        
        // When
        val result = healthCardService.syncHealthCard(cardId)
        
        // Then
        assertTrue("Result should be error", result is Result.Error)
        val error = result as Result.Error
        assertTrue("Error message should mention card not found", 
            error.message.contains("not found"))
        
        verify(healthCardDao).getHealthCardById(cardId)
    }
    
    @Test
    fun `syncHealthCard returns error when villager ID is missing`() = runTest {
        // Given
        val cardId = "HC_NO_VILLAGER"
        val healthCardEntity = HealthCardEntity(
            cardId = cardId,
            villagerId = "", // Empty villager ID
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
        val result = healthCardService.syncHealthCard(cardId)
        
        // Then
        assertTrue("Result should be error", result is Result.Error)
        val error = result as Result.Error
        assertTrue("Error message should mention villager ID", 
            error.message.contains("Villager ID"))
        
        verify(healthCardDao, atLeastOnce()).getHealthCardById(cardId)
    }
    
    @Test
    fun `syncAllHealthCards returns zero when no profiles exist`() = runTest {
        // Given
        whenever(villagerDao.getAllVillagers()).thenReturn(emptyList())
        
        // When
        val result = healthCardService.syncAllHealthCards()
        
        // Then
        assertTrue("Result should be success", result is Result.Success)
        val syncedCount = (result as Result.Success).data
        assertEquals("Synced count should be 0", 0, syncedCount)
        
        verify(villagerDao).getAllVillagers()
    }
    
    @Test
    fun `syncAllHealthCards skips profiles without health cards`() = runTest {
        // Given
        val villagerEntity = VillagerEntity(
            id = "villager_123",
            name = "Test User",
            age = 30,
            gender = "MALE",
            phoneNumber = "1234567890",
            address = "Test Address",
            village = "Test Village",
            district = "Test District",
            state = "Test State",
            pinCode = "123456",
            healthCardId = "", // Empty health card ID
            emergencyContacts = "[]",
            isHighRisk = false,
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis(),
            createdBy = "test_worker",
            lastSyncTimestamp = System.currentTimeMillis()
        )
        
        // Health card with empty cardId
        val healthCardEntity = HealthCardEntity(
            cardId = "", // Empty card ID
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
        
        whenever(villagerDao.getAllVillagers()).thenReturn(listOf(villagerEntity))
        whenever(healthCardDao.getHealthCardByVillagerId("villager_123")).thenReturn(healthCardEntity)
        
        // When
        val result = healthCardService.syncAllHealthCards()
        
        // Then
        assertTrue("Result should be success", result is Result.Success)
        val syncedCount = (result as Result.Success).data
        assertEquals("Synced count should be 0 (no valid cards)", 0, syncedCount)
        
        verify(villagerDao).getAllVillagers()
        verify(healthCardDao).getHealthCardByVillagerId("villager_123")
    }
}
