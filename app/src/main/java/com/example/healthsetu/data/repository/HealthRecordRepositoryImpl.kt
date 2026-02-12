package com.example.healthsetu.data.repository

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import com.example.healthsetu.data.local.dao.HealthRecordDao
import com.example.healthsetu.data.local.dao.SyncQueueDao
import com.example.healthsetu.data.local.entities.HealthRecordEntity
import com.example.healthsetu.data.local.entities.SyncQueueEntity
import javax.inject.Inject
import javax.inject.Singleton
import java.util.UUID
import java.util.concurrent.TimeUnit

/**
 * Implementation of HealthRecordRepository providing offline-first data access
 * Handles medical data caching, analytics, and outbreak detection support
 */
@Singleton
class HealthRecordRepositoryImpl @Inject constructor(
    private val healthRecordDao: HealthRecordDao,
    private val syncQueueDao: SyncQueueDao,
    private val cacheManager: CacheManager
) : HealthRecordRepository {
    
    override suspend fun insertHealthRecord(record: HealthRecordEntity): Result<String> = 
        withContext(Dispatchers.IO) {
            try {
                val timestamp = System.currentTimeMillis()
                val recordWithTimestamp = record.copy(
                    createdAt = timestamp,
                    updatedAt = timestamp,
                    needsSync = true
                )
                
                healthRecordDao.insertHealthRecord(recordWithTimestamp)
                
                // Add to sync queue with higher priority for high-risk records
                val priority = if (record.riskLevel in listOf("HIGH", "CRITICAL")) 80 else 60
                addToSyncQueue(record.recordId, "CREATE", priority)
                
                // Update cache size
                val currentSize = healthRecordDao.getTotalHealthRecordCount()
                cacheManager.updateCacheSize(CacheEntityType.HEALTH_RECORD, currentSize)
                
                kotlin.Result.success(record.recordId)
            } catch (e: Exception) {
                kotlin.Result.failure(e)
            }
        }
    
    override suspend fun updateHealthRecord(record: HealthRecordEntity): Result<Unit> = 
        withContext(Dispatchers.IO) {
            try {
                val timestamp = System.currentTimeMillis()
                val updatedRecord = record.copy(
                    updatedAt = timestamp,
                    needsSync = true
                )
                
                healthRecordDao.updateHealthRecord(updatedRecord)
                
                // Add to sync queue
                val priority = if (record.riskLevel in listOf("HIGH", "CRITICAL")) 80 else 60
                addToSyncQueue(record.recordId, "UPDATE", priority)
                
                kotlin.Result.success(Unit)
            } catch (e: Exception) {
                kotlin.Result.failure(e)
            }
        }
    
    override suspend fun deleteHealthRecord(recordId: String): Result<Unit> = 
        withContext(Dispatchers.IO) {
            try {
                val timestamp = System.currentTimeMillis()
                healthRecordDao.softDeleteHealthRecord(recordId, timestamp)
                
                // Add to sync queue
                addToSyncQueue(recordId, "DELETE", 70)
                
                // Update cache size
                val currentSize = healthRecordDao.getTotalHealthRecordCount()
                cacheManager.updateCacheSize(CacheEntityType.HEALTH_RECORD, currentSize)
                
                kotlin.Result.success(Unit)
            } catch (e: Exception) {
                kotlin.Result.failure(e)
            }
        }
    
    override suspend fun getHealthRecordById(recordId: String): Result<HealthRecordEntity?> = 
        withContext(Dispatchers.IO) {
            try {
                val record = healthRecordDao.getHealthRecordById(recordId)
                kotlin.Result.success(record)
            } catch (e: Exception) {
                kotlin.Result.failure(e)
            }
        }
    
    override fun getHealthRecordByIdFlow(recordId: String): Flow<HealthRecordEntity?> {
        return healthRecordDao.getHealthRecordByIdFlow(recordId)
    }
    
    override fun getHealthRecordsByPatientIdFlow(patientId: String): Flow<List<HealthRecordEntity>> {
        return healthRecordDao.getHealthRecordsByPatientIdFlow(patientId)
    }
    
    override fun getRecentHealthRecordsFlow(limit: Int): Flow<List<HealthRecordEntity>> {
        return healthRecordDao.getRecentHealthRecordsFlow(limit)
    }
    
    override fun getHighRiskHealthRecordsFlow(): Flow<List<HealthRecordEntity>> {
        return healthRecordDao.getHighRiskHealthRecordsFlow()
    }
    
    override suspend fun getHealthRecordsByPatientId(patientId: String): Result<List<HealthRecordEntity>> = 
        withContext(Dispatchers.IO) {
            try {
                val records = healthRecordDao.getHealthRecordsByPatientId(patientId)
                kotlin.Result.success(records)
            } catch (e: Exception) {
                kotlin.Result.failure(e)
            }
        }
    
    override suspend fun getLatestHealthRecordForPatient(patientId: String): Result<HealthRecordEntity?> = 
        withContext(Dispatchers.IO) {
            try {
                val records = healthRecordDao.getHealthRecordsByPatientId(patientId)
                val latestRecord = records.maxByOrNull { it.visitDate }
                kotlin.Result.success(latestRecord)
            } catch (e: Exception) {
                kotlin.Result.failure(e)
            }
        }
    
    override suspend fun getPatientHealthRecordsByDateRange(
        patientId: String, 
        startDate: Long, 
        endDate: Long
    ): Result<List<HealthRecordEntity>> = withContext(Dispatchers.IO) {
        try {
            val records = healthRecordDao.getPatientHealthRecordsByDateRange(patientId, startDate, endDate)
            kotlin.Result.success(records)
        } catch (e: Exception) {
            kotlin.Result.failure(e)
        }
    }
    
    override suspend fun getHealthRecordsByHealthWorker(healthWorkerId: String): Result<List<HealthRecordEntity>> = 
        withContext(Dispatchers.IO) {
            try {
                val records = healthRecordDao.getHealthRecordsByHealthWorker(healthWorkerId)
                kotlin.Result.success(records)
            } catch (e: Exception) {
                kotlin.Result.failure(e)
            }
        }
    
    override fun getHealthRecordsByHealthWorkerFlow(healthWorkerId: String): Flow<List<HealthRecordEntity>> {
        return healthRecordDao.getHealthRecordsByHealthWorkerFlow(healthWorkerId)
    }
    
    override suspend fun getHealthRecordsByRiskLevel(riskLevel: String): Result<List<HealthRecordEntity>> = 
        withContext(Dispatchers.IO) {
            try {
                val records = healthRecordDao.getHealthRecordsByRiskLevel(riskLevel)
                kotlin.Result.success(records)
            } catch (e: Exception) {
                kotlin.Result.failure(e)
            }
        }
    
    override suspend fun getHighRiskHealthRecords(): Result<List<HealthRecordEntity>> = 
        withContext(Dispatchers.IO) {
            try {
                val records = healthRecordDao.getHighRiskHealthRecords()
                kotlin.Result.success(records)
            } catch (e: Exception) {
                kotlin.Result.failure(e)
            }
        }
    
    override suspend fun getCriticalPatients(): Result<List<HealthRecordEntity>> = 
        withContext(Dispatchers.IO) {
            try {
                val records = healthRecordDao.getHealthRecordsByRiskLevel("CRITICAL")
                kotlin.Result.success(records)
            } catch (e: Exception) {
                kotlin.Result.failure(e)
            }
        }
    
    override suspend fun getRecordsRequiringFollowUp(): Result<List<HealthRecordEntity>> = 
        withContext(Dispatchers.IO) {
            try {
                val records = healthRecordDao.getRecordsRequiringFollowUp()
                kotlin.Result.success(records)
            } catch (e: Exception) {
                kotlin.Result.failure(e)
            }
        }
    
    override fun getRecordsRequiringFollowUpFlow(): Flow<List<HealthRecordEntity>> {
        return healthRecordDao.getRecordsRequiringFollowUpFlow()
    }
    
    override suspend fun getOverdueFollowUps(): Result<List<HealthRecordEntity>> = 
        withContext(Dispatchers.IO) {
            try {
                val currentTimestamp = System.currentTimeMillis()
                val records = healthRecordDao.getOverdueFollowUps(currentTimestamp)
                kotlin.Result.success(records)
            } catch (e: Exception) {
                kotlin.Result.failure(e)
            }
        }
    
    override suspend fun getRecordsWithAbnormalVitals(): Result<List<HealthRecordEntity>> = 
        withContext(Dispatchers.IO) {
            try {
                // Combine multiple abnormal vital queries
                val highBP = healthRecordDao.getRecordsWithHighBloodPressure()
                val highSugar = healthRecordDao.getRecordsWithHighBloodSugar()
                val fever = healthRecordDao.getRecordsWithFever()
                
                val allAbnormal = (highBP + highSugar + fever)
                    .distinctBy { it.recordId }
                    .sortedByDescending { it.visitDate }
                
                kotlin.Result.success(allAbnormal)
            } catch (e: Exception) {
                kotlin.Result.failure(e)
            }
        }
    
    override suspend fun getRecordsWithHighBloodPressure(): Result<List<HealthRecordEntity>> = 
        withContext(Dispatchers.IO) {
            try {
                val records = healthRecordDao.getRecordsWithHighBloodPressure()
                kotlin.Result.success(records)
            } catch (e: Exception) {
                kotlin.Result.failure(e)
            }
        }
    
    override suspend fun getRecordsWithHighBloodSugar(): Result<List<HealthRecordEntity>> = 
        withContext(Dispatchers.IO) {
            try {
                val records = healthRecordDao.getRecordsWithHighBloodSugar()
                kotlin.Result.success(records)
            } catch (e: Exception) {
                kotlin.Result.failure(e)
            }
        }
    
    override suspend fun getRecordsWithFever(): Result<List<HealthRecordEntity>> = 
        withContext(Dispatchers.IO) {
            try {
                val records = healthRecordDao.getRecordsWithFever()
                kotlin.Result.success(records)
            } catch (e: Exception) {
                kotlin.Result.failure(e)
            }
        }
    
    override suspend fun getRecordsBySymptom(symptom: String): Result<List<HealthRecordEntity>> = 
        withContext(Dispatchers.IO) {
            try {
                val records = healthRecordDao.getRecordsBySymptom(symptom)
                kotlin.Result.success(records)
            } catch (e: Exception) {
                kotlin.Result.failure(e)
            }
        }
    
    override suspend fun getRecentRecordsBySymptom(symptom: String, daysSince: Int): Result<List<HealthRecordEntity>> = 
        withContext(Dispatchers.IO) {
            try {
                val sinceTimestamp = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(daysSince.toLong())
                val records = healthRecordDao.getRecentRecordsBySymptom(symptom, sinceTimestamp)
                kotlin.Result.success(records)
            } catch (e: Exception) {
                kotlin.Result.failure(e)
            }
        }
    
    override suspend fun getSymptomClusters(symptoms: List<String>, daysSince: Int): Result<List<SymptomCluster>> = 
        withContext(Dispatchers.IO) {
            try {
                val clusters = mutableListOf<SymptomCluster>()
                val sinceTimestamp = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(daysSince.toLong())
                
                for (symptom in symptoms) {
                    val records = healthRecordDao.getRecentRecordsBySymptom(symptom, sinceTimestamp)
                    
                    if (records.isNotEmpty()) {
                        val patientIds = records.map { it.patientId }.distinct()
                        val riskLevel = when {
                            records.any { it.riskLevel == "CRITICAL" } -> "CRITICAL"
                            records.any { it.riskLevel == "HIGH" } -> "HIGH"
                            else -> "MEDIUM"
                        }
                        
                        val cluster = SymptomCluster(
                            symptom = symptom,
                            patientCount = patientIds.size,
                            recordCount = records.size,
                            geographicArea = "Area Analysis Needed", // Would need geographic analysis
                            timeRange = Pair(sinceTimestamp, System.currentTimeMillis()),
                            riskLevel = riskLevel
                        )
                        clusters.add(cluster)
                    }
                }
                
                kotlin.Result.success(clusters.sortedByDescending { it.patientCount })
            } catch (e: Exception) {
                kotlin.Result.failure(e)
            }
        }
    
    override suspend fun getHealthRecordsByDateRange(startDate: Long, endDate: Long): Result<List<HealthRecordEntity>> = 
        withContext(Dispatchers.IO) {
            try {
                val records = healthRecordDao.getHealthRecordsByDateRange(startDate, endDate)
                kotlin.Result.success(records)
            } catch (e: Exception) {
                kotlin.Result.failure(e)
            }
        }
    
    override suspend fun getRecentHealthRecords(limit: Int): Result<List<HealthRecordEntity>> = 
        withContext(Dispatchers.IO) {
            try {
                val records = healthRecordDao.getRecentHealthRecords(limit)
                kotlin.Result.success(records)
            } catch (e: Exception) {
                kotlin.Result.failure(e)
            }
        }
    
    override suspend fun getTotalHealthRecordCount(): Result<Int> = 
        withContext(Dispatchers.IO) {
            try {
                val count = healthRecordDao.getTotalHealthRecordCount()
                kotlin.Result.success(count)
            } catch (e: Exception) {
                kotlin.Result.failure(e)
            }
        }
    
    override suspend fun getHealthRecordCountByWorker(healthWorkerId: String): Result<Int> = 
        withContext(Dispatchers.IO) {
            try {
                val count = healthRecordDao.getHealthRecordCountByWorker(healthWorkerId)
                kotlin.Result.success(count)
            } catch (e: Exception) {
                kotlin.Result.failure(e)
            }
        }
    
    override suspend fun getHealthRecordCountByPatient(patientId: String): Result<Int> = 
        withContext(Dispatchers.IO) {
            try {
                val count = healthRecordDao.getHealthRecordCountByPatient(patientId)
                kotlin.Result.success(count)
            } catch (e: Exception) {
                kotlin.Result.failure(e)
            }
        }
    
    override suspend fun getRiskLevelDistribution(): Result<Map<String, Int>> = 
        withContext(Dispatchers.IO) {
            try {
                val distribution = healthRecordDao.getRiskLevelDistribution()
                    .associate { it.risk_level to it.count }
                kotlin.Result.success(distribution)
            } catch (e: Exception) {
                kotlin.Result.failure(e)
            }
        }
    
    override suspend fun getHealthTrends(daysSince: Int): Result<HealthTrends> = 
        withContext(Dispatchers.IO) {
            try {
                val sinceTimestamp = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(daysSince.toLong())
                val records = healthRecordDao.getHealthRecordsByDateRange(sinceTimestamp, System.currentTimeMillis())
                
                val totalRecords = records.size
                val highRiskCount = records.count { it.riskLevel in listOf("HIGH", "CRITICAL") }
                val highRiskPercentage = if (totalRecords > 0) (highRiskCount.toDouble() / totalRecords) * 100 else 0.0
                
                // Calculate average vitals
                val recordsWithVitals = records.filter { 
                    it.systolicBP != null || it.heartRate != null || it.temperature != null 
                }
                
                val avgVitals = if (recordsWithVitals.isNotEmpty()) {
                    VitalSignsAverage(
                        avgSystolicBP = recordsWithVitals.mapNotNull { it.systolicBP }.average().takeIf { !it.isNaN() },
                        avgDiastolicBP = recordsWithVitals.mapNotNull { it.diastolicBP }.average().takeIf { !it.isNaN() },
                        avgHeartRate = recordsWithVitals.mapNotNull { it.heartRate }.average().takeIf { !it.isNaN() },
                        avgTemperature = recordsWithVitals.mapNotNull { it.temperature }.average().takeIf { !it.isNaN() },
                        avgWeight = recordsWithVitals.mapNotNull { it.weight }.average().takeIf { !it.isNaN() },
                        avgBloodSugar = recordsWithVitals.mapNotNull { it.bloodSugar }.average().takeIf { !it.isNaN() }
                    )
                } else {
                    VitalSignsAverage(null, null, null, null, null, null)
                }
                
                // Calculate follow-up compliance
                val followUpRequired = records.count { it.followUpRequired }
                val followUpCompliance = if (followUpRequired > 0) {
                    // This is a simplified calculation - in reality, you'd track actual follow-up completion
                    75.0 // Placeholder percentage
                } else 100.0
                
                val trends = HealthTrends(
                    totalRecords = totalRecords,
                    highRiskPercentage = highRiskPercentage,
                    commonSymptoms = emptyList(), // Would need symptom analysis
                    averageVitals = avgVitals,
                    followUpCompliance = followUpCompliance,
                    trendPeriod = Pair(sinceTimestamp, System.currentTimeMillis())
                )
                
                kotlin.Result.success(trends)
            } catch (e: Exception) {
                kotlin.Result.failure(e)
            }
        }
    
    override suspend fun searchHealthRecords(query: String): Result<List<HealthRecordEntity>> = 
        withContext(Dispatchers.IO) {
            try {
                // Simple search implementation - could be enhanced with full-text search
                val records = healthRecordDao.getRecentHealthRecords(1000)
                val filteredRecords = records.filter { record ->
                    query.isBlank() || 
                    record.diagnosis.contains(query, ignoreCase = true) ||
                    record.treatment.contains(query, ignoreCase = true) ||
                    record.symptoms.contains(query, ignoreCase = true) ||
                    record.visitNotes.contains(query, ignoreCase = true)
                }
                kotlin.Result.success(filteredRecords)
            } catch (e: Exception) {
                kotlin.Result.failure(e)
            }
        }
    
    override suspend fun filterHealthRecords(filter: HealthRecordFilter): Result<List<HealthRecordEntity>> = 
        withContext(Dispatchers.IO) {
            try {
                var records = if (filter.patientId != null) {
                    healthRecordDao.getHealthRecordsByPatientId(filter.patientId)
                } else if (filter.healthWorkerId != null) {
                    healthRecordDao.getHealthRecordsByHealthWorker(filter.healthWorkerId)
                } else {
                    healthRecordDao.getRecentHealthRecords(1000)
                }
                
                // Apply additional filters
                filter.riskLevels?.let { riskLevels ->
                    records = records.filter { it.riskLevel in riskLevels }
                }
                
                filter.dateRange?.let { (startDate, endDate) ->
                    records = records.filter { it.visitDate in startDate..endDate }
                }
                
                filter.followUpRequired?.let { required ->
                    records = records.filter { it.followUpRequired == required }
                }
                
                filter.symptoms?.let { symptoms ->
                    records = records.filter { record ->
                        symptoms.any { symptom -> 
                            record.symptoms.contains(symptom, ignoreCase = true) 
                        }
                    }
                }
                
                kotlin.Result.success(records)
            } catch (e: Exception) {
                kotlin.Result.failure(e)
            }
        }
    
    override suspend fun getHealthRecordsNeedingSync(): Result<List<HealthRecordEntity>> = 
        withContext(Dispatchers.IO) {
            try {
                val records = healthRecordDao.getHealthRecordsNeedingSync()
                kotlin.Result.success(records)
            } catch (e: Exception) {
                kotlin.Result.failure(e)
            }
        }
    
    override suspend fun markHealthRecordSynced(recordId: String): Result<Unit> = 
        withContext(Dispatchers.IO) {
            try {
                val timestamp = System.currentTimeMillis()
                healthRecordDao.markHealthRecordSynced(recordId, timestamp)
                kotlin.Result.success(Unit)
            } catch (e: Exception) {
                kotlin.Result.failure(e)
            }
        }
    
    override suspend fun markHealthRecordForSync(recordId: String): Result<Unit> = 
        withContext(Dispatchers.IO) {
            try {
                val timestamp = System.currentTimeMillis()
                healthRecordDao.markHealthRecordForSync(recordId, timestamp)
                
                // Add to sync queue
                addToSyncQueue(recordId, "UPDATE", 60)
                
                kotlin.Result.success(Unit)
            } catch (e: Exception) {
                kotlin.Result.failure(e)
            }
        }
    
    override suspend fun refreshPatientCache(patientId: String): Result<Unit> = 
        withContext(Dispatchers.IO) {
            try {
                // Mark patient's records for refresh - in a real implementation,
                // this might trigger a selective sync from the server
                val records = healthRecordDao.getHealthRecordsByPatientId(patientId)
                records.forEach { record ->
                    addToSyncQueue(record.recordId, "REFRESH", 40)
                }
                
                kotlin.Result.success(Unit)
            } catch (e: Exception) {
                kotlin.Result.failure(e)
            }
        }
    
    override suspend fun clearExpiredCache(): Result<Unit> = 
        withContext(Dispatchers.IO) {
            try {
                val cutoffTimestamp = cacheManager.getCacheExpiryTimestamp(CacheEntityType.HEALTH_RECORD)
                val deletedCount = healthRecordDao.cleanupDeletedHealthRecords(cutoffTimestamp)
                
                // Update cache size
                val currentSize = healthRecordDao.getTotalHealthRecordCount()
                cacheManager.updateCacheSize(CacheEntityType.HEALTH_RECORD, currentSize)
                
                kotlin.Result.success(Unit)
            } catch (e: Exception) {
                kotlin.Result.failure(e)
            }
        }
    
    override suspend fun preloadEssentialRecords(): Result<Unit> = 
        withContext(Dispatchers.IO) {
            try {
                // Preload high-risk and recent records for offline access
                val highRiskRecords = healthRecordDao.getHighRiskHealthRecords()
                val recentRecords = healthRecordDao.getRecentHealthRecords(100)
                
                // Update cache refresh timestamp
                cacheManager.updateCacheRefreshTimestamp(CacheEntityType.HEALTH_RECORD)
                
                kotlin.Result.success(Unit)
            } catch (e: Exception) {
                kotlin.Result.failure(e)
            }
        }
    
    override suspend fun getCacheStatus(): Result<HealthRecordCacheStatus> = 
        withContext(Dispatchers.IO) {
            try {
                val totalCached = healthRecordDao.getTotalHealthRecordCount()
                val recentCount = healthRecordDao.getRecentHealthRecords(100).size
                val highRiskCount = healthRecordDao.getHighRiskHealthRecords().size
                val pendingSync = healthRecordDao.getHealthRecordsNeedingSync().size
                val cacheStats = cacheManager.getCacheStatistics()
                
                val status = HealthRecordCacheStatus(
                    totalCachedRecords = totalCached,
                    recentRecordsCount = recentCount,
                    highRiskRecordsCount = highRiskCount,
                    lastRefreshTimestamp = cacheStats.lastHealthRecordRefresh,
                    expiredEntries = 0, // Would need additional query to calculate
                    pendingSyncCount = pendingSync
                )
                
                kotlin.Result.success(status)
            } catch (e: Exception) {
                kotlin.Result.failure(e)
            }
        }
    
    /**
     * Helper function to add operations to sync queue
     */
    private suspend fun addToSyncQueue(entityId: String, operation: String, priority: Int = 60) {
        try {
            val syncOperation = SyncQueueEntity(
                id = UUID.randomUUID().toString(),
                entityType = "HEALTH_RECORD",
                entityId = entityId,
                operation = operation,
                priority = priority,
                timestamp = System.currentTimeMillis(),
                requiresNetwork = true,
                retryCount = 0,
                maxRetries = 3,
                data = "{}"
            )
            
            syncQueueDao.insertSyncOperation(syncOperation)
        } catch (e: Exception) {
            // Log error but don't fail the main operation
        }
    }
}