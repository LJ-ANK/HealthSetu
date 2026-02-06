package com.example.healthsetu.sync

import com.google.gson.Gson
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test
import org.junit.Assert.*

/**
 * Unit tests for ConflictResolver
 * Tests conflict resolution strategies for different entity types
 */
class ConflictResolverTest {
    
    private lateinit var gson: Gson
    private lateinit var conflictResolver: ConflictResolver
    
    @Before
    fun setup() {
        gson = Gson()
        conflictResolver = ConflictResolver(gson)
    }
    
    @Test
    fun `resolveConflicts should resolve villager conflicts using medical data priority`() = runTest {
        // Given
        val localData = mapOf(
            "name" to "John Doe",
            "age" to 30,
            "updatedBy" to "patient123",
            "updatedAt" to 1000L
        )
        
        val remoteData = mapOf(
            "name" to "John Doe",
            "age" to 31,
            "updatedBy" to "hw_456",
            "updatedAt" to 2000L
        )
        
        val conflict = DataConflict(
            entityId = "villager123",
            entityType = "VILLAGER",
            localVersion = gson.toJson(localData),
            remoteVersion = gson.toJson(remoteData),
            localTimestamp = 1000L,
            remoteTimestamp = 2000L,
            conflictType = ConflictType.CONCURRENT_MODIFICATION
        )
        
        // When
        val result = conflictResolver.resolveConflicts(listOf(conflict))
        
        // Then
        assertEquals(1, result.resolvedConflicts)
        assertEquals(0, result.manualResolutionRequired.size)
        assertEquals(ResolutionStrategy.MEDICAL_DATA_PRIORITY, result.resolutionStrategy)
    }
    
    @Test
    fun `resolveConflicts should use last write wins when both users are patients`() = runTest {
        // Given
        val localData = mapOf(
            "name" to "John Doe",
            "age" to 30,
            "updatedBy" to "patient123",
            "updatedAt" to 2000L
        )
        
        val remoteData = mapOf(
            "name" to "John Doe",
            "age" to 31,
            "updatedBy" to "patient456",
            "updatedAt" to 1000L
        )
        
        val conflict = DataConflict(
            entityId = "villager123",
            entityType = "VILLAGER",
            localVersion = gson.toJson(localData),
            remoteVersion = gson.toJson(remoteData),
            localTimestamp = 2000L,
            remoteTimestamp = 1000L,
            conflictType = ConflictType.CONCURRENT_MODIFICATION
        )
        
        // When
        val result = conflictResolver.resolveConflicts(listOf(conflict))
        
        // Then
        assertEquals(1, result.resolvedConflicts)
        assertEquals(0, result.manualResolutionRequired.size)
        assertEquals(ResolutionStrategy.MEDICAL_DATA_PRIORITY, result.resolutionStrategy)
    }
    
    @Test
    fun `resolveConflicts should prioritize health worker changes over patient changes`() = runTest {
        // Given
        val localData = mapOf(
            "name" to "John Doe",
            "age" to 30,
            "updatedBy" to "hw_123", // Health worker
            "updatedAt" to 1000L
        )
        
        val remoteData = mapOf(
            "name" to "John Doe",
            "age" to 31,
            "updatedBy" to "patient456", // Patient
            "updatedAt" to 2000L // Later timestamp
        )
        
        val conflict = DataConflict(
            entityId = "villager123",
            entityType = "VILLAGER",
            localVersion = gson.toJson(localData),
            remoteVersion = gson.toJson(remoteData),
            localTimestamp = 1000L,
            remoteTimestamp = 2000L,
            conflictType = ConflictType.CONCURRENT_MODIFICATION
        )
        
        // When
        val result = conflictResolver.resolveConflicts(listOf(conflict))
        
        // Then
        assertEquals(1, result.resolvedConflicts)
        assertEquals(0, result.manualResolutionRequired.size)
        assertEquals(ResolutionStrategy.MEDICAL_DATA_PRIORITY, result.resolutionStrategy)
    }
    
    @Test
    fun `resolveConflicts should resolve health record conflicts using medical priority`() = runTest {
        // Given
        val localData = mapOf(
            "patientId" to "patient123",
            "healthWorkerId" to "hw_456",
            "diagnosis" to "Hypertension",
            "updatedAt" to 2000L
        )
        
        val remoteData = mapOf(
            "patientId" to "patient123",
            "healthWorkerId" to "hw_789",
            "diagnosis" to "Diabetes",
            "updatedAt" to 1000L
        )
        
        val conflict = DataConflict(
            entityId = "record123",
            entityType = "HEALTH_RECORD",
            localVersion = gson.toJson(localData),
            remoteVersion = gson.toJson(remoteData),
            localTimestamp = 2000L,
            remoteTimestamp = 1000L,
            conflictType = ConflictType.CONCURRENT_MODIFICATION
        )
        
        // When
        val result = conflictResolver.resolveConflicts(listOf(conflict))
        
        // Then
        assertEquals(1, result.resolvedConflicts)
        assertEquals(0, result.manualResolutionRequired.size)
        assertEquals(ResolutionStrategy.MEDICAL_DATA_PRIORITY, result.resolutionStrategy)
    }
    
    @Test
    fun `resolveConflicts should require manual resolution for health record deletion conflicts`() = runTest {
        // Given
        val remoteData = mapOf(
            "patientId" to "patient123",
            "healthWorkerId" to "hw_456",
            "diagnosis" to "Updated diagnosis",
            "updatedAt" to 2000L
        )
        
        val conflict = DataConflict(
            entityId = "record123",
            entityType = "HEALTH_RECORD",
            localVersion = "", // Deleted locally
            remoteVersion = gson.toJson(remoteData),
            localTimestamp = 1000L,
            remoteTimestamp = 2000L,
            conflictType = ConflictType.LOCAL_DELETE_REMOTE_MODIFY
        )
        
        // When
        val result = conflictResolver.resolveConflicts(listOf(conflict))
        
        // Then
        assertEquals(0, result.resolvedConflicts)
        assertEquals(1, result.manualResolutionRequired.size)
        assertEquals(ResolutionStrategy.MEDICAL_DATA_PRIORITY, result.resolutionStrategy)
    }
    
    @Test
    fun `resolveConflicts should use last write wins for emergency alerts`() = runTest {
        // Given
        val localData = mapOf(
            "patientId" to "patient123",
            "status" to "ACTIVE",
            "location" to "Village A",
            "updatedAt" to 2000L
        )
        
        val remoteData = mapOf(
            "patientId" to "patient123",
            "status" to "RESOLVED",
            "location" to "Village A",
            "updatedAt" to 1000L
        )
        
        val conflict = DataConflict(
            entityId = "alert123",
            entityType = "EMERGENCY_ALERT",
            localVersion = gson.toJson(localData),
            remoteVersion = gson.toJson(remoteData),
            localTimestamp = 2000L,
            remoteTimestamp = 1000L,
            conflictType = ConflictType.CONCURRENT_MODIFICATION
        )
        
        // When
        val result = conflictResolver.resolveConflicts(listOf(conflict))
        
        // Then
        assertEquals(1, result.resolvedConflicts)
        assertEquals(0, result.manualResolutionRequired.size)
        assertEquals(ResolutionStrategy.MEDICAL_DATA_PRIORITY, result.resolutionStrategy)
    }
    
    @Test
    fun `resolveConflicts should use additive merge for vaccination records`() = runTest {
        // Given
        val localVaccinations = listOf(
            mapOf(
                "vaccineName" to "COVID-19",
                "administeredDate" to "2024-01-15",
                "dose" to 1
            )
        )
        
        val remoteVaccinations = listOf(
            mapOf(
                "vaccineName" to "Hepatitis B",
                "administeredDate" to "2024-01-20",
                "dose" to 1
            )
        )
        
        val localData = mapOf(
            "patientId" to "patient123",
            "vaccinations" to localVaccinations,
            "updatedAt" to 1000L,
            "updatedBy" to "hw_456"
        )
        
        val remoteData = mapOf(
            "patientId" to "patient123",
            "vaccinations" to remoteVaccinations,
            "updatedAt" to 2000L,
            "updatedBy" to "hw_789"
        )
        
        val conflict = DataConflict(
            entityId = "vaccination123",
            entityType = "VACCINATION_RECORD",
            localVersion = gson.toJson(localData),
            remoteVersion = gson.toJson(remoteData),
            localTimestamp = 1000L,
            remoteTimestamp = 2000L,
            conflictType = ConflictType.CONCURRENT_MODIFICATION
        )
        
        // When
        val result = conflictResolver.resolveConflicts(listOf(conflict))
        
        // Then
        assertEquals(1, result.resolvedConflicts)
        assertEquals(0, result.manualResolutionRequired.size)
        assertEquals(ResolutionStrategy.ADDITIVE_MERGE, result.resolutionStrategy)
    }
    
    @Test
    fun `resolveConflicts should handle multiple conflicts with different strategies`() = runTest {
        // Given
        val villagerConflict = DataConflict(
            entityId = "villager123",
            entityType = "VILLAGER",
            localVersion = gson.toJson(mapOf("updatedBy" to "hw_123")),
            remoteVersion = gson.toJson(mapOf("updatedBy" to "patient456")),
            localTimestamp = 1000L,
            remoteTimestamp = 2000L,
            conflictType = ConflictType.CONCURRENT_MODIFICATION
        )
        
        val emergencyConflict = DataConflict(
            entityId = "alert123",
            entityType = "EMERGENCY_ALERT",
            localVersion = gson.toJson(mapOf("status" to "ACTIVE")),
            remoteVersion = gson.toJson(mapOf("status" to "RESOLVED")),
            localTimestamp = 2000L,
            remoteTimestamp = 1000L,
            conflictType = ConflictType.CONCURRENT_MODIFICATION
        )
        
        val conflicts = listOf(villagerConflict, emergencyConflict)
        
        // When
        val result = conflictResolver.resolveConflicts(conflicts)
        
        // Then
        assertEquals(2, result.resolvedConflicts)
        assertEquals(0, result.manualResolutionRequired.size)
        assertEquals(ResolutionStrategy.MEDICAL_DATA_PRIORITY, result.resolutionStrategy)
    }
    
    @Test
    fun `resolveConflicts should handle version mismatch conflicts`() = runTest {
        // Given
        val conflict = DataConflict(
            entityId = "villager123",
            entityType = "VILLAGER",
            localVersion = gson.toJson(mapOf("version" to 1)),
            remoteVersion = gson.toJson(mapOf("version" to 3)),
            localTimestamp = 1000L,
            remoteTimestamp = 2000L,
            conflictType = ConflictType.VERSION_MISMATCH
        )
        
        // When
        val result = conflictResolver.resolveConflicts(listOf(conflict))
        
        // Then
        assertEquals(0, result.resolvedConflicts)
        assertEquals(1, result.manualResolutionRequired.size)
        assertEquals(ResolutionStrategy.MEDICAL_DATA_PRIORITY, result.resolutionStrategy)
    }
    
    @Test
    fun `resolveConflicts should handle unknown entity types with fallback strategy`() = runTest {
        // Given
        val conflict = DataConflict(
            entityId = "unknown123",
            entityType = "UNKNOWN_TYPE",
            localVersion = gson.toJson(mapOf("data" to "local")),
            remoteVersion = gson.toJson(mapOf("data" to "remote")),
            localTimestamp = 2000L,
            remoteTimestamp = 1000L,
            conflictType = ConflictType.CONCURRENT_MODIFICATION
        )
        
        // When
        val result = conflictResolver.resolveConflicts(listOf(conflict))
        
        // Then
        assertEquals(1, result.resolvedConflicts)
        assertEquals(0, result.manualResolutionRequired.size)
        assertEquals(ResolutionStrategy.LAST_WRITE_WINS, result.resolutionStrategy)
    }
}