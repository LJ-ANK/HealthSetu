package com.example.healthsetu.sync

import android.content.Context
import com.example.healthsetu.data.local.dao.*
import com.example.healthsetu.data.local.entities.*
import com.example.healthsetu.firebase.FirebaseManager
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.CollectionReference
import com.google.gson.Gson
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test
import org.junit.Assert.*
import org.mockito.Mock
import org.mockito.MockitoAnnotations
import org.mockito.kotlin.*
import java.util.*

/**
 * Unit tests for SyncManagerImpl
 * Tests sync operations, conflict resolution, and connectivity monitoring
 */
class SyncManagerImplTest {
    
    @Mock
    private lateinit var context: Context
    
    @Mock
    private lateinit var syncQueueDao: SyncQueueDao
    
    @Mock
    private lateinit var healthRecordDao: HealthRecordDao
    
    @Mock
    private lateinit var villagerDao: VillagerDao
    
    @Mock
    private lateinit var emergencyAlertDao: EmergencyAlertDao
    
    @Mock
    private lateinit var vaccinationRecordDao: VaccinationRecordDao
    
    @Mock
    private lateinit var connectivityMonitor: ConnectivityMonitor
    
    @Mock
    private lateinit var conflictResolver: ConflictResolver
    
    @Mock
    private lateinit var firebaseManager: FirebaseManager
    
    @Mock
    private lateinit var firestore: FirebaseFirestore
    
    @Mock
    private lateinit var collectionReference: CollectionReference
    
    @Mock
    private lateinit var documentReference: DocumentReference
    
    private lateinit var gson: Gson
    private lateinit var syncManager: SyncManagerImpl
    
    @Before
    fun setup() {
        MockitoAnnotations.openMocks(this)
        gson = Gson()
        
        // Mock Firebase setup
        whenever(firebaseManager.firestore).thenReturn(firestore)
        whenever(firestore.collection(any())).thenReturn(collectionReference)
        whenever(collectionReference.document(any())).thenReturn(documentReference)
        
        syncManager = SyncManagerImpl(
            context = context,
            syncQueueDao = syncQueueDao,
            healthRecordDao = healthRecordDao,
            villagerDao = villagerDao,
            emergencyAlertDao = emergencyAlertDao,
            vaccinationRecordDao = vaccinationRecordDao,
            connectivityMonitor = connectivityMonitor,
            conflictResolver = conflictResolver,
            firebaseManager = firebaseManager,
            gson = gson
        )
    }
    
    @Test
    fun `syncHealthRecords should sync all health record operations successfully`() = runTest {
        // Given
        val healthRecordOperations = listOf(
            createMockSyncOperation(EntityType.HEALTH_RECORD.name, SyncOperation.CREATE.name),
            createMockSyncOperation(EntityType.HEALTH_RECORD.name, SyncOperation.UPDATE.name)
        )
        
        whenever(syncQueueDao.getSyncOperationsByEntityType(EntityType.HEALTH_RECORD.name))
            .thenReturn(healthRecordOperations)
        whenever(syncQueueDao.getTotalSyncOperationCount()).thenReturn(0)
        
        // Mock successful Firebase operations
        mockSuccessfulFirebaseOperations()
        
        // When
        val result = syncManager.syncHealthRecords()
        
        // Then
        assertTrue(result.success)
        assertEquals(2, result.syncedOperations)
        assertEquals(0, result.failedOperations)
        verify(syncQueueDao, times(2)).deleteSyncOperationById(any())
    }
    
    @Test
    fun `syncEmergencyData should prioritize emergency operations`() = runTest {
        // Given
        val emergencyOperations = listOf(
            createMockSyncOperation(
                EntityType.EMERGENCY_ALERT.name, 
                SyncOperation.CREATE.name,
                priority = SyncPriority.EMERGENCY
            )
        )
        
        whenever(syncQueueDao.getEmergencySyncOperations()).thenReturn(emergencyOperations)
        whenever(syncQueueDao.getTotalSyncOperationCount()).thenReturn(0)
        
        // Mock successful Firebase operations
        mockSuccessfulFirebaseOperations()
        
        // When
        val result = syncManager.syncEmergencyData()
        
        // Then
        assertTrue(result.success)
        assertEquals(1, result.syncedOperations)
        assertEquals(0, result.failedOperations)
        verify(syncQueueDao).getEmergencySyncOperations()
    }
    
    @Test
    fun `queueOfflineChange should add operation to sync queue`() = runTest {
        // Given
        val dataChange = DataChange(
            entityId = "entity123",
            entityType = EntityType.VILLAGER.name,
            operation = SyncOperation.UPDATE,
            data = """{"name": "John Doe", "age": 30}""",
            priority = SyncPriority.NORMAL,
            timestamp = System.currentTimeMillis(),
            userId = "user123"
        )
        
        whenever(syncQueueDao.insertSyncOperations(any())).thenReturn(listOf(1L))
        whenever(syncQueueDao.getTotalSyncOperationCount()).thenReturn(1)
        whenever(syncQueueDao.getFailedSyncOperationCount()).thenReturn(0)
        
        // When
        syncManager.queueOfflineChange(dataChange)
        
        // Then
        verify(syncQueueDao).insertSyncOperations(any())
    }
    
    @Test
    fun `queueOfflineChanges should add multiple operations to sync queue`() = runTest {
        // Given
        val dataChanges = listOf(
            createMockDataChange(EntityType.VILLAGER.name),
            createMockDataChange(EntityType.HEALTH_RECORD.name)
        )
        
        whenever(syncQueueDao.insertSyncOperations(any())).thenReturn(listOf(1L, 2L))
        whenever(syncQueueDao.getTotalSyncOperationCount()).thenReturn(2)
        whenever(syncQueueDao.getFailedSyncOperationCount()).thenReturn(0)
        
        // When
        syncManager.queueOfflineChanges(dataChanges)
        
        // Then
        verify(syncQueueDao).insertSyncOperations(argThat { list -> list.size == 2 })
    }
    
    @Test
    fun `getSyncStatus should return current sync status`() = runTest {
        // Given
        whenever(connectivityMonitor.isConnected()).thenReturn(true)
        whenever(syncQueueDao.getTotalSyncOperationCount()).thenReturn(5)
        whenever(syncQueueDao.getFailedSyncOperationCount()).thenReturn(1)
        
        // When
        val status = syncManager.getSyncStatus()
        
        // Then
        assertTrue(status.isConnected)
        assertEquals(5, status.pendingOperations)
        assertEquals(1, status.failedOperations)
        assertFalse(status.isSyncing)
    }
    
    @Test
    fun `observeConnectivityChanges should return connectivity flow`() = runTest {
        // Given
        val connectivityStatus = ConnectivityStatus(
            isConnected = true,
            connectionType = ConnectionType.WIFI,
            isMetered = false,
            timestamp = System.currentTimeMillis()
        )
        
        whenever(connectivityMonitor.observeConnectivity()).thenReturn(flowOf(connectivityStatus))
        
        // When
        val flow = syncManager.observeConnectivityChanges()
        
        // Then
        flow.collect { status ->
            assertTrue(status.isConnected)
            assertEquals(ConnectionType.WIFI, status.connectionType)
            assertFalse(status.isMetered)
        }
    }
    
    @Test
    fun `resolveConflicts should delegate to conflict resolver`() = runTest {
        // Given
        val conflicts = listOf(
            createMockDataConflict(EntityType.VILLAGER.name),
            createMockDataConflict(EntityType.HEALTH_RECORD.name)
        )
        
        val expectedResolution = ConflictResolution(
            resolvedConflicts = 2,
            manualResolutionRequired = emptyList(),
            resolutionStrategy = ResolutionStrategy.MEDICAL_DATA_PRIORITY,
            errors = emptyList()
        )
        
        whenever(conflictResolver.resolveConflicts(conflicts)).thenReturn(expectedResolution)
        
        // When
        val result = syncManager.resolveConflicts(conflicts)
        
        // Then
        assertEquals(expectedResolution, result)
        verify(conflictResolver).resolveConflicts(conflicts)
    }
    
    @Test
    fun `retryFailedOperations should retry operations ready for retry`() = runTest {
        // Given
        val retryOperations = listOf(
            createMockSyncOperation(EntityType.VILLAGER.name, SyncOperation.UPDATE.name, retryCount = 1)
        )
        
        whenever(syncQueueDao.getSyncOperationsReadyForRetry(any())).thenReturn(retryOperations)
        
        // Mock successful Firebase operations
        mockSuccessfulFirebaseOperations()
        
        // When
        val result = syncManager.retryFailedOperations()
        
        // Then
        assertTrue(result.success)
        assertEquals(1, result.syncedOperations)
        verify(syncQueueDao).getSyncOperationsReadyForRetry(any())
    }
    
    @Test
    fun `clearSyncQueue should remove all pending operations`() = runTest {
        // Given
        whenever(syncQueueDao.clearAllSyncOperations()).thenReturn(5)
        whenever(syncQueueDao.getTotalSyncOperationCount()).thenReturn(0)
        whenever(syncQueueDao.getFailedSyncOperationCount()).thenReturn(0)
        
        // When
        syncManager.clearSyncQueue()
        
        // Then
        verify(syncQueueDao).clearAllSyncOperations()
    }
    
    @Test
    fun `getSyncStatistics should return comprehensive sync statistics`() = runTest {
        // Given
        whenever(syncQueueDao.getTotalSyncOperationCount()).thenReturn(10)
        whenever(syncQueueDao.getFailedSyncOperationCount()).thenReturn(2)
        whenever(syncQueueDao.getSyncOperationCountByEntityType()).thenReturn(
            listOf(
                EntityTypeCount("VILLAGER", 5),
                EntityTypeCount("HEALTH_RECORD", 3)
            )
        )
        whenever(syncQueueDao.getSyncOperationCountByPriority()).thenReturn(
            listOf(
                PriorityCount(SyncPriority.NORMAL, 8),
                PriorityCount(SyncPriority.EMERGENCY, 2)
            )
        )
        whenever(syncQueueDao.getAverageRetryCount()).thenReturn(1.5)
        
        // When
        val statistics = syncManager.getSyncStatistics()
        
        // Then
        assertEquals(10, statistics.totalOperations)
        assertEquals(8, statistics.successfulOperations)
        assertEquals(2, statistics.failedOperations)
        assertEquals(1.5, statistics.averageRetryCount, 0.01)
        assertEquals(2, statistics.operationsByType.size)
        assertEquals(2, statistics.operationsByPriority.size)
    }
    
    // Helper methods
    
    private fun createMockSyncOperation(
        entityType: String,
        operation: String,
        priority: Int = SyncPriority.NORMAL,
        retryCount: Int = 0
    ): SyncQueueEntity {
        return SyncQueueEntity(
            id = UUID.randomUUID().toString(),
            entityType = entityType,
            entityId = UUID.randomUUID().toString(),
            operation = operation,
            data = """{"test": "data"}""",
            timestamp = System.currentTimeMillis(),
            retryCount = retryCount,
            priority = priority
        )
    }
    
    private fun createMockDataChange(entityType: String): DataChange {
        return DataChange(
            entityId = UUID.randomUUID().toString(),
            entityType = entityType,
            operation = SyncOperation.UPDATE,
            data = """{"test": "data"}""",
            priority = SyncPriority.NORMAL,
            timestamp = System.currentTimeMillis(),
            userId = "user123"
        )
    }
    
    private fun createMockDataConflict(entityType: String): DataConflict {
        return DataConflict(
            entityId = UUID.randomUUID().toString(),
            entityType = entityType,
            localVersion = """{"version": "local", "data": "test"}""",
            remoteVersion = """{"version": "remote", "data": "test"}""",
            localTimestamp = System.currentTimeMillis() - 1000,
            remoteTimestamp = System.currentTimeMillis(),
            conflictType = ConflictType.CONCURRENT_MODIFICATION
        )
    }
    
    private fun mockSuccessfulFirebaseOperations() {
        // Mock successful Firebase task completion
        // Note: In a real test, you would use Firebase test utilities
        // For now, we'll assume operations succeed
    }
}