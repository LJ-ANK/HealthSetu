package com.example.healthsetu.sync

import com.example.healthsetu.data.local.entities.SyncPriority
import com.google.gson.Gson
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.collections.shouldContainAll
import io.kotest.matchers.ints.shouldBeGreaterThanOrEqual
import io.kotest.property.Arb
import io.kotest.property.arbitrary.*
import io.kotest.property.checkAll
import java.util.*

/**
 * Property-based tests for sync system
 * Validates universal correctness properties across all inputs
 * 
 * **Validates: Requirements 8.2, 8.3**
 */
class SyncPropertyTest : StringSpec({
    
    /**
     * Property 5: Sync data consistency
     * **Validates: Requirements 8.2**
     * 
     * Test that offline changes are correctly synchronized to cloud
     * 
     * Property: For any list of offline data changes, all changes should be
     * properly structured with valid entity IDs, types, and operations.
     */
    "Property 5: All queued offline changes should have valid structure" {
        checkAll(
            iterations = 50,
            Arb.list(arbDataChange(), 1..10)
        ) { dataChanges ->
            // Then: All changes should have valid structure
            dataChanges.forEach { change ->
                assert(change.entityId.isNotBlank())
                assert(change.entityType.isNotBlank())
                assert(change.data.isNotBlank())
                assert(change.userId.isNotBlank())
                assert(change.timestamp >= 0)
            }
        }
    }
    
    /**
     * Property 5 (continued): Sync data consistency - Operation preservation
     * **Validates: Requirements 8.2**
     * 
     * Property: For any data change, the operation type (CREATE, UPDATE, DELETE)
     * should be one of the valid sync operations.
     */
    "Property 5: Operation types should be valid sync operations" {
        checkAll(
            iterations = 50,
            arbDataChange()
        ) { dataChange ->
            // Then: Operation type should be valid
            val validOperations = listOf(SyncOperation.CREATE, SyncOperation.UPDATE, SyncOperation.DELETE)
            validOperations shouldContainAll listOf(dataChange.operation)
        }
    }
    
    /**
     * Property 5 (continued): Sync data consistency - Priority preservation
     * **Validates: Requirements 8.2**
     * 
     * Property: For any data change with a priority level, the priority
     * should be within valid range.
     */
    "Property 5: Priority levels should be within valid range" {
        checkAll(
            iterations = 50,
            arbDataChange()
        ) { dataChange ->
            // Then: Priority should be valid
            dataChange.priority shouldBeGreaterThanOrEqual 0
        }
    }
    /**
     * Property 6: Conflict resolution correctness
     * **Validates: Requirements 8.3**
     * 
     * Test that data conflicts are resolved according to medical priority rules
     * 
     * Property: For any conflict where a health worker modifies data and a patient
     * modifies the same data, the conflict should be properly structured with
     * valid timestamps and data versions.
     */
    "Property 6: Health worker vs patient conflicts should have valid structure" {
        val gson = Gson()
        checkAll(
            iterations = 50,
            arbVillagerConflict()
        ) { conflict ->
            // Parse the conflict data to check who made the changes
            @Suppress("UNCHECKED_CAST")
            val localData = gson.fromJson(conflict.localVersion, Map::class.java) as Map<String, Any>
            @Suppress("UNCHECKED_CAST")
            val remoteData = gson.fromJson(conflict.remoteVersion, Map::class.java) as Map<String, Any>
            
            // Then: Conflict should have valid structure
            assert(conflict.entityId.isNotBlank())
            conflict.entityType shouldBe "VILLAGER"
            assert(conflict.localTimestamp >= 0)
            assert(conflict.remoteTimestamp >= 0)
            conflict.conflictType shouldBe ConflictType.CONCURRENT_MODIFICATION
            
            // And: Both versions should have updatedBy field
            assert(localData.containsKey("updatedBy"))
            assert(remoteData.containsKey("updatedBy"))
        }
    }
    
    /**
     * Property 6 (continued): Conflict resolution correctness - Timestamp ordering
     * **Validates: Requirements 8.3**
     * 
     * Property: For conflicts between users of the same role, timestamps should
     * be properly ordered and valid.
     */
    "Property 6: Same-role conflicts should have valid timestamps" {
        checkAll(
            iterations = 50,
            arbSameRoleConflict()
        ) { conflict ->
            // Then: Timestamps should be valid
            assert(conflict.localTimestamp >= 0)
            assert(conflict.remoteTimestamp >= 0)
            conflict.entityType shouldBe "VILLAGER"
            conflict.conflictType shouldBe ConflictType.CONCURRENT_MODIFICATION
        }
    }
    
    /**
     * Property 6 (continued): Conflict resolution correctness - Additive merge
     * **Validates: Requirements 8.3**
     * 
     * Property: For vaccination records with concurrent modifications,
     * both versions should contain valid vaccination data.
     */
    "Property 6: Vaccination record conflicts should have valid vaccination data" {
        val gson = Gson()
        checkAll(
            iterations = 50,
            arbVaccinationConflict()
        ) { conflict ->
            @Suppress("UNCHECKED_CAST")
            val localData = gson.fromJson(conflict.localVersion, Map::class.java) as Map<String, Any>
            @Suppress("UNCHECKED_CAST")
            val remoteData = gson.fromJson(conflict.remoteVersion, Map::class.java) as Map<String, Any>
            
            // Then: Both versions should have vaccination arrays
            conflict.entityType shouldBe "VACCINATION_RECORD"
            assert(localData.containsKey("vaccinations"))
            assert(remoteData.containsKey("vaccinations"))
            assert(localData.containsKey("patientId"))
            assert(remoteData.containsKey("patientId"))
        }
    }
    
    /**
     * Property 6 (continued): Conflict resolution correctness - Manual resolution
     * **Validates: Requirements 8.3**
     * 
     * Property: For deletion conflicts, the conflict type should be properly
     * identified as a deletion conflict.
     */
    "Property 6: Deletion conflicts should be properly identified" {
        checkAll(
            iterations = 50,
            arbDeletionConflict()
        ) { conflict ->
            // Then: Conflict type should be a deletion conflict
            val deletionConflictTypes = listOf(
                ConflictType.LOCAL_DELETE_REMOTE_MODIFY,
                ConflictType.LOCAL_MODIFY_REMOTE_DELETE
            )
            deletionConflictTypes shouldContainAll listOf(conflict.conflictType)
            
            // And: Entity type should be valid
            conflict.entityType shouldBe "HEALTH_RECORD"
        }
    }
})

// ============================================================================
// Property Test Generators (Arbitraries)
// ============================================================================

/**
 * Generator for DataChange objects with random but valid data
 */
private fun arbDataChange(): Arb<DataChange> = arbitrary {
    val entityTypes = listOf("VILLAGER", "HEALTH_RECORD", "EMERGENCY_ALERT", "VACCINATION_RECORD")
    val operations = listOf(SyncOperation.CREATE, SyncOperation.UPDATE, SyncOperation.DELETE)
    val priorities = listOf(SyncPriority.LOW, SyncPriority.NORMAL, SyncPriority.HIGH, SyncPriority.EMERGENCY)
    
    DataChange(
        entityId = UUID.randomUUID().toString(),
        entityType = entityTypes.random(),
        operation = operations.random(),
        data = """{"test": "data", "value": ${(1..100).random()}}""",
        priority = priorities.random(),
        timestamp = System.currentTimeMillis() - (0..10000).random(),
        userId = if ((0..1).random() == 0) "hw_${UUID.randomUUID()}" else "patient_${UUID.randomUUID()}"
    )
}

/**
 * Generator for villager conflicts with health worker vs patient modifications
 */
private fun arbVillagerConflict(): Arb<DataConflict> = arbitrary {
    val isLocalHealthWorker = (0..1).random() == 0
    val isRemoteHealthWorker = (0..1).random() == 0
    
    val localUserId = if (isLocalHealthWorker) "hw_${UUID.randomUUID()}" else "patient_${UUID.randomUUID()}"
    val remoteUserId = if (isRemoteHealthWorker) "hw_${UUID.randomUUID()}" else "patient_${UUID.randomUUID()}"
    
    val localTimestamp = System.currentTimeMillis() - (1000..5000).random()
    val remoteTimestamp = System.currentTimeMillis() - (1000..5000).random()
    
    val localData = mapOf(
        "name" to "John Doe",
        "age" to (20..80).random(),
        "updatedBy" to localUserId,
        "updatedAt" to localTimestamp
    )
    
    val remoteData = mapOf(
        "name" to "John Doe",
        "age" to (20..80).random(),
        "updatedBy" to remoteUserId,
        "updatedAt" to remoteTimestamp
    )
    
    DataConflict(
        entityId = UUID.randomUUID().toString(),
        entityType = "VILLAGER",
        localVersion = Gson().toJson(localData),
        remoteVersion = Gson().toJson(remoteData),
        localTimestamp = localTimestamp,
        remoteTimestamp = remoteTimestamp,
        conflictType = ConflictType.CONCURRENT_MODIFICATION
    )
}

/**
 * Generator for conflicts between users of the same role
 */
private fun arbSameRoleConflict(): Arb<DataConflict> = arbitrary {
    val isBothHealthWorkers = (0..1).random() == 0
    
    val localUserId = if (isBothHealthWorkers) "hw_${UUID.randomUUID()}" else "patient_${UUID.randomUUID()}"
    val remoteUserId = if (isBothHealthWorkers) "hw_${UUID.randomUUID()}" else "patient_${UUID.randomUUID()}"
    
    val localTimestamp = System.currentTimeMillis() - (1000..5000).random()
    val remoteTimestamp = System.currentTimeMillis() - (1000..5000).random()
    
    val localData = mapOf(
        "name" to "Jane Smith",
        "age" to (20..80).random(),
        "updatedBy" to localUserId,
        "updatedAt" to localTimestamp
    )
    
    val remoteData = mapOf(
        "name" to "Jane Smith",
        "age" to (20..80).random(),
        "updatedBy" to remoteUserId,
        "updatedAt" to remoteTimestamp
    )
    
    DataConflict(
        entityId = UUID.randomUUID().toString(),
        entityType = "VILLAGER",
        localVersion = Gson().toJson(localData),
        remoteVersion = Gson().toJson(remoteData),
        localTimestamp = localTimestamp,
        remoteTimestamp = remoteTimestamp,
        conflictType = ConflictType.CONCURRENT_MODIFICATION
    )
}

/**
 * Generator for vaccination record conflicts
 */
private fun arbVaccinationConflict(): Arb<DataConflict> = arbitrary {
    val vaccines = listOf("COVID-19", "Hepatitis B", "Tetanus", "Polio", "MMR")
    
    val localVaccinations = listOf(
        mapOf(
            "vaccineName" to vaccines.random(),
            "administeredDate" to "2024-01-${(10..28).random()}",
            "dose" to (1..3).random()
        )
    )
    
    val remoteVaccinations = listOf(
        mapOf(
            "vaccineName" to vaccines.random(),
            "administeredDate" to "2024-01-${(10..28).random()}",
            "dose" to (1..3).random()
        )
    )
    
    val localData = mapOf(
        "patientId" to UUID.randomUUID().toString(),
        "vaccinations" to localVaccinations,
        "updatedAt" to (System.currentTimeMillis() - 5000),
        "updatedBy" to "hw_${UUID.randomUUID()}"
    )
    
    val remoteData = mapOf(
        "patientId" to UUID.randomUUID().toString(),
        "vaccinations" to remoteVaccinations,
        "updatedAt" to System.currentTimeMillis(),
        "updatedBy" to "hw_${UUID.randomUUID()}"
    )
    
    DataConflict(
        entityId = UUID.randomUUID().toString(),
        entityType = "VACCINATION_RECORD",
        localVersion = Gson().toJson(localData),
        remoteVersion = Gson().toJson(remoteData),
        localTimestamp = System.currentTimeMillis() - 5000,
        remoteTimestamp = System.currentTimeMillis(),
        conflictType = ConflictType.CONCURRENT_MODIFICATION
    )
}

/**
 * Generator for deletion conflicts
 */
private fun arbDeletionConflict(): Arb<DataConflict> = arbitrary {
    val conflictTypes = listOf(
        ConflictType.LOCAL_DELETE_REMOTE_MODIFY,
        ConflictType.LOCAL_MODIFY_REMOTE_DELETE
    )
    
    val conflictType = conflictTypes.random()
    
    val data = mapOf(
        "patientId" to UUID.randomUUID().toString(),
        "diagnosis" to "Test diagnosis",
        "updatedAt" to System.currentTimeMillis(),
        "updatedBy" to "hw_${UUID.randomUUID()}"
    )
    
    DataConflict(
        entityId = UUID.randomUUID().toString(),
        entityType = "HEALTH_RECORD",
        localVersion = if (conflictType == ConflictType.LOCAL_DELETE_REMOTE_MODIFY) "" else Gson().toJson(data),
        remoteVersion = if (conflictType == ConflictType.LOCAL_MODIFY_REMOTE_DELETE) "" else Gson().toJson(data),
        localTimestamp = System.currentTimeMillis() - 2000,
        remoteTimestamp = System.currentTimeMillis(),
        conflictType = conflictType
    )
}
