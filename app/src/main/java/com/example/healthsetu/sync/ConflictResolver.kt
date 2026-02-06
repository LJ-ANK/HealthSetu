package com.example.healthsetu.sync

import com.google.gson.Gson
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import javax.inject.Inject
import javax.inject.Singleton

/**
 * ConflictResolver for handling data conflicts during synchronization
 * Implements medical-data-priority and other resolution strategies
 * Requirements: 8.3
 */
@Singleton
class ConflictResolver @Inject constructor(
    private val gson: Gson
) {
    
    /**
     * Resolve a list of data conflicts using appropriate strategies
     * @param conflicts List of conflicts to resolve
     * @return ConflictResolution with resolved conflicts and manual resolution requirements
     */
    suspend fun resolveConflicts(conflicts: List<DataConflict>): ConflictResolution {
        val resolvedConflicts = mutableListOf<DataConflict>()
        val manualResolutionRequired = mutableListOf<DataConflict>()
        val errors = mutableListOf<String>()
        
        for (conflict in conflicts) {
            try {
                val resolution = resolveConflict(conflict)
                if (resolution.requiresManualResolution) {
                    manualResolutionRequired.add(conflict)
                } else {
                    resolvedConflicts.add(conflict)
                }
            } catch (e: Exception) {
                errors.add("Failed to resolve conflict for ${conflict.entityType}:${conflict.entityId}: ${e.message}")
            }
        }
        
        return ConflictResolution(
            resolvedConflicts = resolvedConflicts.size,
            manualResolutionRequired = manualResolutionRequired,
            resolutionStrategy = determineOverallStrategy(conflicts),
            errors = errors
        )
    }
    
    /**
     * Resolve a single data conflict
     * @param conflict The conflict to resolve
     * @return SingleConflictResolution with resolution details
     */
    private suspend fun resolveConflict(conflict: DataConflict): SingleConflictResolution {
        return when (conflict.entityType) {
            "VILLAGER" -> resolveVillagerConflict(conflict)
            "HEALTH_RECORD" -> resolveHealthRecordConflict(conflict)
            "EMERGENCY_ALERT" -> resolveEmergencyAlertConflict(conflict)
            "VACCINATION_RECORD" -> resolveVaccinationRecordConflict(conflict)
            else -> resolveFallbackConflict(conflict)
        }
    }
    
    /**
     * Resolve villager profile conflicts
     */
    private fun resolveVillagerConflict(conflict: DataConflict): SingleConflictResolution {
        val localData = parseJsonSafely(conflict.localVersion)
        val remoteData = parseJsonSafely(conflict.remoteVersion)
        
        return when (conflict.conflictType) {
            ConflictType.CONCURRENT_MODIFICATION -> {
                // For villager data, use medical-data-priority strategy
                // Health worker changes override patient self-updates
                val localUpdatedBy = localData?.get("updatedBy")?.asString
                val remoteUpdatedBy = remoteData?.get("updatedBy")?.asString
                
                when {
                    isHealthWorker(localUpdatedBy) && !isHealthWorker(remoteUpdatedBy) -> {
                        SingleConflictResolution(false, ResolutionStrategy.MEDICAL_DATA_PRIORITY, conflict.localVersion)
                    }
                    !isHealthWorker(localUpdatedBy) && isHealthWorker(remoteUpdatedBy) -> {
                        SingleConflictResolution(false, ResolutionStrategy.MEDICAL_DATA_PRIORITY, conflict.remoteVersion)
                    }
                    else -> {
                        // Both are health workers or both are patients - use timestamp
                        if (conflict.localTimestamp > conflict.remoteTimestamp) {
                            SingleConflictResolution(false, ResolutionStrategy.LAST_WRITE_WINS, conflict.localVersion)
                        } else {
                            SingleConflictResolution(false, ResolutionStrategy.LAST_WRITE_WINS, conflict.remoteVersion)
                        }
                    }
                }
            }
            ConflictType.LOCAL_DELETE_REMOTE_MODIFY -> {
                // If remote modification is by health worker, restore and apply changes
                val remoteUpdatedBy = remoteData?.get("updatedBy")?.asString
                if (isHealthWorker(remoteUpdatedBy)) {
                    SingleConflictResolution(false, ResolutionStrategy.MEDICAL_DATA_PRIORITY, conflict.remoteVersion)
                } else {
                    SingleConflictResolution(true, ResolutionStrategy.MANUAL_RESOLUTION, null)
                }
            }
            ConflictType.LOCAL_MODIFY_REMOTE_DELETE -> {
                // If local modification is by health worker, keep local changes
                val localUpdatedBy = localData?.get("updatedBy")?.asString
                if (isHealthWorker(localUpdatedBy)) {
                    SingleConflictResolution(false, ResolutionStrategy.MEDICAL_DATA_PRIORITY, conflict.localVersion)
                } else {
                    SingleConflictResolution(true, ResolutionStrategy.MANUAL_RESOLUTION, null)
                }
            }
            ConflictType.VERSION_MISMATCH -> {
                SingleConflictResolution(true, ResolutionStrategy.MANUAL_RESOLUTION, null)
            }
        }
    }
    
    /**
     * Resolve health record conflicts
     */
    private fun resolveHealthRecordConflict(conflict: DataConflict): SingleConflictResolution {
        val localData = parseJsonSafely(conflict.localVersion)
        val remoteData = parseJsonSafely(conflict.remoteVersion)
        
        return when (conflict.conflictType) {
            ConflictType.CONCURRENT_MODIFICATION -> {
                // Health records: always prioritize health worker changes
                val localHealthWorkerId = localData?.get("healthWorkerId")?.asString
                val remoteHealthWorkerId = remoteData?.get("healthWorkerId")?.asString
                
                // If both are from health workers, use timestamp
                if (localHealthWorkerId != null && remoteHealthWorkerId != null) {
                    if (conflict.localTimestamp > conflict.remoteTimestamp) {
                        SingleConflictResolution(false, ResolutionStrategy.LAST_WRITE_WINS, conflict.localVersion)
                    } else {
                        SingleConflictResolution(false, ResolutionStrategy.LAST_WRITE_WINS, conflict.remoteVersion)
                    }
                } else {
                    // Prefer the version with health worker ID
                    when {
                        localHealthWorkerId != null -> SingleConflictResolution(false, ResolutionStrategy.MEDICAL_DATA_PRIORITY, conflict.localVersion)
                        remoteHealthWorkerId != null -> SingleConflictResolution(false, ResolutionStrategy.MEDICAL_DATA_PRIORITY, conflict.remoteVersion)
                        else -> SingleConflictResolution(true, ResolutionStrategy.MANUAL_RESOLUTION, null)
                    }
                }
            }
            ConflictType.LOCAL_DELETE_REMOTE_MODIFY,
            ConflictType.LOCAL_MODIFY_REMOTE_DELETE -> {
                // Health records should rarely be deleted - require manual resolution
                SingleConflictResolution(true, ResolutionStrategy.MANUAL_RESOLUTION, null)
            }
            ConflictType.VERSION_MISMATCH -> {
                SingleConflictResolution(true, ResolutionStrategy.MANUAL_RESOLUTION, null)
            }
        }
    }
    
    /**
     * Resolve emergency alert conflicts
     */
    private fun resolveEmergencyAlertConflict(conflict: DataConflict): SingleConflictResolution {
        return when (conflict.conflictType) {
            ConflictType.CONCURRENT_MODIFICATION -> {
                // For emergency alerts, always use the most recent version
                if (conflict.localTimestamp > conflict.remoteTimestamp) {
                    SingleConflictResolution(false, ResolutionStrategy.LAST_WRITE_WINS, conflict.localVersion)
                } else {
                    SingleConflictResolution(false, ResolutionStrategy.LAST_WRITE_WINS, conflict.remoteVersion)
                }
            }
            ConflictType.LOCAL_DELETE_REMOTE_MODIFY -> {
                // Emergency alerts should not be deleted if modified remotely
                SingleConflictResolution(false, ResolutionStrategy.LAST_WRITE_WINS, conflict.remoteVersion)
            }
            ConflictType.LOCAL_MODIFY_REMOTE_DELETE -> {
                // Keep local modifications for emergency alerts
                SingleConflictResolution(false, ResolutionStrategy.LAST_WRITE_WINS, conflict.localVersion)
            }
            ConflictType.VERSION_MISMATCH -> {
                SingleConflictResolution(true, ResolutionStrategy.MANUAL_RESOLUTION, null)
            }
        }
    }
    
    /**
     * Resolve vaccination record conflicts
     */
    private fun resolveVaccinationRecordConflict(conflict: DataConflict): SingleConflictResolution {
        val localData = parseJsonSafely(conflict.localVersion)
        val remoteData = parseJsonSafely(conflict.remoteVersion)
        
        return when (conflict.conflictType) {
            ConflictType.CONCURRENT_MODIFICATION -> {
                // For vaccination records, use additive merge for arrays
                val mergedData = mergeVaccinationData(localData, remoteData)
                if (mergedData != null) {
                    SingleConflictResolution(false, ResolutionStrategy.ADDITIVE_MERGE, gson.toJson(mergedData))
                } else {
                    SingleConflictResolution(true, ResolutionStrategy.MANUAL_RESOLUTION, null)
                }
            }
            ConflictType.LOCAL_DELETE_REMOTE_MODIFY,
            ConflictType.LOCAL_MODIFY_REMOTE_DELETE -> {
                // Vaccination records should not be deleted - require manual resolution
                SingleConflictResolution(true, ResolutionStrategy.MANUAL_RESOLUTION, null)
            }
            ConflictType.VERSION_MISMATCH -> {
                SingleConflictResolution(true, ResolutionStrategy.MANUAL_RESOLUTION, null)
            }
        }
    }
    
    /**
     * Fallback conflict resolution for unknown entity types
     */
    private fun resolveFallbackConflict(conflict: DataConflict): SingleConflictResolution {
        return when (conflict.conflictType) {
            ConflictType.CONCURRENT_MODIFICATION -> {
                // Use timestamp-based resolution as fallback
                if (conflict.localTimestamp > conflict.remoteTimestamp) {
                    SingleConflictResolution(false, ResolutionStrategy.LAST_WRITE_WINS, conflict.localVersion)
                } else {
                    SingleConflictResolution(false, ResolutionStrategy.LAST_WRITE_WINS, conflict.remoteVersion)
                }
            }
            else -> {
                SingleConflictResolution(true, ResolutionStrategy.MANUAL_RESOLUTION, null)
            }
        }
    }
    
    /**
     * Check if user ID belongs to a health worker
     */
    private fun isHealthWorker(userId: String?): Boolean {
        // This would typically check against a user roles database
        // For now, use a simple heuristic based on ID pattern
        return userId?.startsWith("hw_") == true || userId?.startsWith("health_worker_") == true
    }
    
    /**
     * Parse JSON safely without throwing exceptions
     */
    private fun parseJsonSafely(jsonString: String): JsonObject? {
        return try {
            JsonParser.parseString(jsonString).asJsonObject
        } catch (e: Exception) {
            null
        }
    }
    
    /**
     * Merge vaccination data using additive strategy
     */
    private fun mergeVaccinationData(localData: JsonObject?, remoteData: JsonObject?): JsonObject? {
        if (localData == null || remoteData == null) return null
        
        return try {
            val merged = localData.deepCopy()
            
            // Merge vaccination arrays
            val localVaccinations = localData.getAsJsonArray("vaccinations")
            val remoteVaccinations = remoteData.getAsJsonArray("vaccinations")
            
            if (localVaccinations != null && remoteVaccinations != null) {
                val mergedVaccinations = localVaccinations.deepCopy()
                
                // Add remote vaccinations that don't exist locally
                for (remoteVaccination in remoteVaccinations) {
                    val remoteVaccineName = remoteVaccination.asJsonObject.get("vaccineName")?.asString
                    val remoteDate = remoteVaccination.asJsonObject.get("administeredDate")?.asString
                    
                    val exists = mergedVaccinations.any { localVaccination ->
                        val localVaccineName = localVaccination.asJsonObject.get("vaccineName")?.asString
                        val localDate = localVaccination.asJsonObject.get("administeredDate")?.asString
                        localVaccineName == remoteVaccineName && localDate == remoteDate
                    }
                    
                    if (!exists) {
                        mergedVaccinations.add(remoteVaccination)
                    }
                }
                
                merged.add("vaccinations", mergedVaccinations)
            }
            
            // Use most recent timestamp
            val localTimestamp = localData.get("updatedAt")?.asLong ?: 0
            val remoteTimestamp = remoteData.get("updatedAt")?.asLong ?: 0
            
            if (remoteTimestamp > localTimestamp) {
                merged.addProperty("updatedAt", remoteTimestamp)
                merged.addProperty("updatedBy", remoteData.get("updatedBy")?.asString)
            }
            
            merged
        } catch (e: Exception) {
            null
        }
    }
    
    /**
     * Determine overall resolution strategy from list of conflicts
     */
    private fun determineOverallStrategy(conflicts: List<DataConflict>): ResolutionStrategy {
        val strategies = conflicts.map { conflict ->
            when (conflict.entityType) {
                "HEALTH_RECORD", "VILLAGER" -> ResolutionStrategy.MEDICAL_DATA_PRIORITY
                "VACCINATION_RECORD" -> ResolutionStrategy.ADDITIVE_MERGE
                else -> ResolutionStrategy.LAST_WRITE_WINS
            }
        }
        
        return when {
            strategies.contains(ResolutionStrategy.MEDICAL_DATA_PRIORITY) -> ResolutionStrategy.MEDICAL_DATA_PRIORITY
            strategies.contains(ResolutionStrategy.ADDITIVE_MERGE) -> ResolutionStrategy.ADDITIVE_MERGE
            else -> ResolutionStrategy.LAST_WRITE_WINS
        }
    }
}

/**
 * Result of resolving a single conflict
 */
private data class SingleConflictResolution(
    val requiresManualResolution: Boolean,
    val strategy: ResolutionStrategy,
    val resolvedData: String?
)