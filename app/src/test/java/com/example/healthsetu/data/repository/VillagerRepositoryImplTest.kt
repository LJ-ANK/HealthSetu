package com.example.healthsetu.data.repository

import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test
import org.junit.Assert.*
import org.mockito.Mock
import org.mockito.MockitoAnnotations
import org.mockito.kotlin.*
import com.example.healthsetu.data.local.dao.VillagerDao
import com.example.healthsetu.data.local.dao.SyncQueueDao
import com.example.healthsetu.data.local.entities.VillagerEntity
import com.example.healthsetu.data.local.entities.SyncQueueEntity

/**
 * Unit tests for VillagerRepositoryImpl
 * Tests offline-first data access and caching functionality
 */
class VillagerRepositoryImplTest {
    
    @Mock
    private lateinit var villagerDao: VillagerDao
    
    @Mock
    private lateinit var syncQueueDao: SyncQueueDao
    
    @Mock
    private lateinit var cacheManager: CacheManager
    
    private lateinit var repository: VillagerRepositoryImpl
    
    private val testVillager = VillagerEntity(
        id = "test_villager_1",
        name = "Test Villager",
        age = 30,
        gender = "MALE",
        phoneNumber = "+91-9876543210",
        address = "Test Address",
        village = "Test Village",
        district = "Test District",
        state = "Gujarat",
        pinCode = "123456",
        healthCardId = "HC_123456",
        emergencyContacts = "[]",
        isHighRisk = false,
        createdAt = System.currentTimeMillis(),
        updatedAt = System.currentTimeMillis(),
        createdBy = "test_health_worker"
    )
    
    @Before
    fun setup() {
        MockitoAnnotations.openMocks(this)
        repository = VillagerRepositoryImpl(villagerDao, syncQueueDao, cacheManager)
    }
    
    @Test
    fun `insertVillager should insert villager and add to sync queue`() = runTest {
        // Given
        whenever(villagerDao.insertVillager(any())).thenReturn(1L)
        whenever(villagerDao.getTotalVillagerCount()).thenReturn(1)
        whenever(syncQueueDao.insertSyncOperation(any())).thenReturn(1L)
        
        // When
        val result = repository.insertVillager(testVillager)
        
        // Then
        assertTrue(result.isSuccess)
        assertEquals(testVillager.id, result.getOrNull())
        
        verify(villagerDao).insertVillager(argThat { villager -> 
            villager.id == testVillager.id && villager.needsSync == true 
        })
        verify(syncQueueDao).insertSyncOperation(argThat { syncOp -> 
            syncOp.entityType == "VILLAGER" && syncOp.operation == "CREATE" 
        })
        verify(cacheManager).updateCacheSize(CacheEntityType.VILLAGER, 1)
    }
    
    @Test
    fun `updateVillager should update villager and mark for sync`() = runTest {
        // Given
        whenever(villagerDao.updateVillager(any())).thenReturn(1)
        whenever(syncQueueDao.insertSyncOperation(any())).thenReturn(1L)
        
        // When
        val result = repository.updateVillager(testVillager)
        
        // Then
        assertTrue(result.isSuccess)
        
        verify(villagerDao).updateVillager(argThat { villager -> 
            villager.id == testVillager.id && villager.needsSync == true 
        })
        verify(syncQueueDao).insertSyncOperation(argThat { syncOp -> 
            syncOp.entityType == "VILLAGER" && syncOp.operation == "UPDATE" 
        })
    }
    
    @Test
    fun `deleteVillager should soft delete and add to sync queue`() = runTest {
        // Given
        whenever(villagerDao.softDeleteVillager(any(), any())).thenReturn(1)
        whenever(villagerDao.getTotalVillagerCount()).thenReturn(0)
        whenever(syncQueueDao.insertSyncOperation(any())).thenReturn(1L)
        
        // When
        val result = repository.deleteVillager(testVillager.id)
        
        // Then
        assertTrue(result.isSuccess)
        
        verify(villagerDao).softDeleteVillager(eq(testVillager.id), any())
        verify(syncQueueDao).insertSyncOperation(argThat { syncOp -> 
            syncOp.entityType == "VILLAGER" && syncOp.operation == "DELETE" 
        })
        verify(cacheManager).updateCacheSize(CacheEntityType.VILLAGER, 0)
    }
    
    @Test
    fun `getVillagerById should return villager from dao`() = runTest {
        // Given
        whenever(villagerDao.getVillagerById(testVillager.id)).thenReturn(testVillager)
        
        // When
        val result = repository.getVillagerById(testVillager.id)
        
        // Then
        assertTrue(result.isSuccess)
        assertEquals(testVillager, result.getOrNull())
        
        verify(villagerDao).getVillagerById(testVillager.id)
    }
    
    @Test
    fun `searchVillagers should return filtered results`() = runTest {
        // Given
        val searchQuery = "Test"
        val villagers = listOf(testVillager)
        whenever(villagerDao.searchVillagers(searchQuery)).thenReturn(villagers)
        
        // When
        val result = repository.searchVillagers(searchQuery)
        
        // Then
        assertTrue(result.isSuccess)
        assertEquals(villagers, result.getOrNull())
        
        verify(villagerDao).searchVillagers(searchQuery)
    }
    
    @Test
    fun `searchVillagers with blank query should return all villagers`() = runTest {
        // Given
        val villagers = listOf(testVillager)
        whenever(villagerDao.getAllVillagers()).thenReturn(villagers)
        
        // When
        val result = repository.searchVillagers("")
        
        // Then
        assertTrue(result.isSuccess)
        assertEquals(villagers, result.getOrNull())
        
        verify(villagerDao).getAllVillagers()
        verify(villagerDao, never()).searchVillagers(any())
    }
    
    @Test
    fun `getVillagersByAgeRange should return filtered villagers`() = runTest {
        // Given
        val minAge = 25
        val maxAge = 35
        val villagers = listOf(testVillager)
        whenever(villagerDao.getVillagersByAgeRange(minAge, maxAge)).thenReturn(villagers)
        
        // When
        val result = repository.getVillagersByAgeRange(minAge, maxAge)
        
        // Then
        assertTrue(result.isSuccess)
        assertEquals(villagers, result.getOrNull())
        
        verify(villagerDao).getVillagersByAgeRange(minAge, maxAge)
    }
    
    @Test
    fun `getVillagersByLocation should return villagers by village`() = runTest {
        // Given
        val village = "Test Village"
        val villagers = listOf(testVillager)
        whenever(villagerDao.getVillagersByVillage(village)).thenReturn(villagers)
        
        // When
        val result = repository.getVillagersByLocation(village, null, null)
        
        // Then
        assertTrue(result.isSuccess)
        assertEquals(villagers, result.getOrNull())
        
        verify(villagerDao).getVillagersByVillage(village)
    }
    
    @Test
    fun `updateHighRiskStatus should update status and mark for sync`() = runTest {
        // Given
        val isHighRisk = true
        whenever(villagerDao.updateHighRiskStatus(any(), any(), any())).thenReturn(1)
        whenever(syncQueueDao.insertSyncOperation(any())).thenReturn(1L)
        
        // When
        val result = repository.updateHighRiskStatus(testVillager.id, isHighRisk)
        
        // Then
        assertTrue(result.isSuccess)
        
        verify(villagerDao).updateHighRiskStatus(eq(testVillager.id), eq(isHighRisk), any())
        verify(syncQueueDao).insertSyncOperation(argThat { syncOp -> 
            syncOp.entityType == "VILLAGER" && syncOp.operation == "UPDATE" 
        })
    }
    
    @Test
    fun `getVillageDistribution should return distribution map`() = runTest {
        // Given
        val distribution = listOf(
            com.example.healthsetu.data.local.dao.VillageCount("Village1", 5),
            com.example.healthsetu.data.local.dao.VillageCount("Village2", 3)
        )
        whenever(villagerDao.getVillageDistribution()).thenReturn(distribution)
        
        // When
        val result = repository.getVillageDistribution()
        
        // Then
        assertTrue(result.isSuccess)
        val expectedMap = mapOf("Village1" to 5, "Village2" to 3)
        assertEquals(expectedMap, result.getOrNull())
        
        verify(villagerDao).getVillageDistribution()
    }
    
    @Test
    fun `refreshCache should update cache timestamp and size`() = runTest {
        // Given
        whenever(villagerDao.getTotalVillagerCount()).thenReturn(10)
        
        // When
        val result = repository.refreshCache()
        
        // Then
        assertTrue(result.isSuccess)
        
        verify(cacheManager).updateCacheRefreshTimestamp(CacheEntityType.VILLAGER)
        verify(cacheManager).updateCacheSize(CacheEntityType.VILLAGER, 10)
    }
    
    @Test
    fun `clearExpiredCache should cleanup old records and update cache size`() = runTest {
        // Given
        val cutoffTimestamp = 123456789L
        whenever(cacheManager.getCacheExpiryTimestamp(CacheEntityType.VILLAGER)).thenReturn(cutoffTimestamp)
        whenever(villagerDao.cleanupDeletedVillagers(cutoffTimestamp)).thenReturn(5)
        whenever(villagerDao.getTotalVillagerCount()).thenReturn(15)
        
        // When
        val result = repository.clearExpiredCache()
        
        // Then
        assertTrue(result.isSuccess)
        
        verify(villagerDao).cleanupDeletedVillagers(cutoffTimestamp)
        verify(cacheManager).updateCacheSize(CacheEntityType.VILLAGER, 15)
    }
    
    @Test
    fun `getCacheStatus should return current cache status`() = runTest {
        // Given
        val totalVillagers = 20
        val pendingSync = 3
        val cacheStats = CacheStatistics(
            villagerCacheSize = totalVillagers,
            healthRecordCacheSize = 0,
            lastVillagerRefresh = 123456789L,
            lastHealthRecordRefresh = 0L,
            lastCleanup = 0L,
            villagerCacheExpired = false,
            healthRecordCacheExpired = false,
            cleanupNeeded = false
        )
        
        whenever(villagerDao.getTotalVillagerCount()).thenReturn(totalVillagers)
        whenever(villagerDao.getVillagersNeedingSync()).thenReturn(List(pendingSync) { testVillager })
        whenever(cacheManager.getCacheStatistics()).thenReturn(cacheStats)
        
        // When
        val result = repository.getCacheStatus()
        
        // Then
        assertTrue(result.isSuccess)
        val status = result.getOrNull()!!
        assertEquals(totalVillagers, status.totalCachedVillagers)
        assertEquals(pendingSync, status.pendingSyncCount)
        assertEquals(123456789L, status.lastRefreshTimestamp)
    }
    
    @Test
    fun `repository operations should handle dao exceptions gracefully`() = runTest {
        // Given
        val exception = RuntimeException("Database error")
        whenever(villagerDao.insertVillager(any())).thenThrow(exception)
        
        // When
        val result = repository.insertVillager(testVillager)
        
        // Then
        assertTrue(result.isFailure)
        assertEquals(exception, result.exceptionOrNull())
    }
}