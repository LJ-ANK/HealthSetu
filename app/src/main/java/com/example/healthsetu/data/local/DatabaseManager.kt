package com.example.healthsetu.data.local

import android.content.Context
import androidx.room.withTransaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.example.healthsetu.data.local.entities.*
import com.example.healthsetu.data.local.dao.*
import javax.inject.Inject
import javax.inject.Singleton
import java.util.UUID

/**
 * Database manager for complex database operations
 * Handles transactions, batch operations, and data integrity
 */
@Singleton
class DatabaseManager @Inject constructor(
    private val database: HealthSetuDatabase,
    private val villagerDao: VillagerDao,
    private val healthRecordDao: HealthRecordDao,
    private val syncQueueDao: SyncQueueDao,
    private val vaccinationRecordDao: VaccinationRecordDao,
    private val emergencyAlertDao: EmergencyAlertDao
) {

    /**
     * Register a new villager with health card and initial health record
     * This is a complex transaction that ensures data consistency
     */
    suspend fun registerVillagerWithHealthCard(
        villager: VillagerEntity,
        initialHealthRecord: HealthRecordEntity? = null
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            database.withTransaction {
                // Insert villager
                val villagerId = villagerDao.insertVillager(villager)
                
                // Insert initial health record if provided
                initialHealthRecord?.let { record ->
                    val updatedRecord = record.copy(patientId = villager.id)
                    healthRecordDao.insertHealthRecord(updatedRecord)
                }
                
                // Add sync operations for both entities
                val timestamp = System.currentTimeMillis()
                syncQueueDao.insertSyncOperation(
                    SyncQueueEntity(
                        id = UUID.randomUUID().toString(),
                        entityType = "VILLAGER",
                        entityId = villager.id,
                        operation = "CREATE",
                        priority = 50,
                        timestamp = timestamp,
                        requiresNetwork = true,
                        retryCount = 0,
                        maxRetries = 3,
                        data = "{}"
                    )
                )
                
                initialHealthRecord?.let {
                    syncQueueDao.insertSyncOperation(
                        SyncQueueEntity(
                            id = UUID.randomUUID().toString(),
                            entityType = "HEALTH_RECORD",
                            entityId = it.recordId,
                            operation = "CREATE",
                            priority = 50,
                            timestamp = timestamp,
                            requiresNetwork = true,
                            retryCount = 0,
                            maxRetries = 3,
                            data = "{}"
                        )
                    )
                }
            }
            kotlin.Result.success(villager.id)
        } catch (e: Exception) {
            kotlin.Result.failure(e)
        }
    }

    /**
     * Record a health visit with vital signs and follow-up scheduling
     */
    suspend fun recordHealthVisit(
        healthRecord: HealthRecordEntity,
        updateVillagerRiskStatus: Boolean = false,
        scheduleFollowUp: Boolean = false
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            database.withTransaction {
                // Insert health record
                healthRecordDao.insertHealthRecord(healthRecord)
                
                // Update villager risk status if needed
                if (updateVillagerRiskStatus) {
                    val isHighRisk = healthRecord.riskLevel in listOf("HIGH", "CRITICAL")
                    villagerDao.updateHighRiskStatus(
                        healthRecord.patientId,
                        isHighRisk,
                        System.currentTimeMillis()
                    )
                }
                
                // Add sync operation
                val timestamp = System.currentTimeMillis()
                syncQueueDao.insertSyncOperation(
                    SyncQueueEntity(
                        id = UUID.randomUUID().toString(),
                        entityType = "HEALTH_RECORD",
                        entityId = healthRecord.recordId,
                        operation = "CREATE",
                        priority = if (healthRecord.riskLevel == "CRITICAL") 100 else 50,
                        timestamp = timestamp,
                        requiresNetwork = true,
                        retryCount = 0,
                        maxRetries = 3,
                        data = "{}"
                    )
                )
            }
            kotlin.Result.success(healthRecord.recordId)
        } catch (e: Exception) {
            kotlin.Result.failure(e)
        }
    }

    /**
     * Administer vaccination and update vaccination schedule
     */
    suspend fun administerVaccination(
        vaccinationRecord: VaccinationRecordEntity,
        batchNumber: String?,
        manufacturer: String?,
        siteOfInjection: String?,
        notes: String?
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            database.withTransaction {
                val timestamp = System.currentTimeMillis()
                
                // Update vaccination record as given
                vaccinationRecordDao.recordVaccinationGiven(
                    vaccinationRecord.recordId,
                    timestamp,
                    vaccinationRecord.administeredBy ?: "",
                    batchNumber,
                    manufacturer,
                    siteOfInjection,
                    notes,
                    timestamp
                )
                
                // Add high-priority sync operation for vaccination
                syncQueueDao.insertSyncOperation(
                    SyncQueueEntity(
                        id = UUID.randomUUID().toString(),
                        entityType = "VACCINATION_RECORD",
                        entityId = vaccinationRecord.recordId,
                        operation = "UPDATE",
                        priority = 80, // High priority for vaccination records
                        timestamp = timestamp,
                        requiresNetwork = true,
                        retryCount = 0,
                        maxRetries = 3,
                        data = "{}"
                    )
                )
            }
            kotlin.Result.success(vaccinationRecord.recordId)
        } catch (e: Exception) {
            kotlin.Result.failure(e)
        }
    }

    /**
     * Trigger emergency alert with location and patient data
     */
    suspend fun triggerEmergencyAlert(
        emergencyAlert: EmergencyAlertEntity
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            database.withTransaction {
                // Insert emergency alert
                emergencyAlertDao.insertEmergencyAlert(emergencyAlert)
                
                // Add highest priority sync operation
                val timestamp = System.currentTimeMillis()
                syncQueueDao.insertSyncOperation(
                    SyncQueueEntity(
                        id = UUID.randomUUID().toString(),
                        entityType = "EMERGENCY_ALERT",
                        entityId = emergencyAlert.alertId,
                        operation = "CREATE",
                        priority = 100, // Highest priority for emergencies
                        timestamp = timestamp,
                        requiresNetwork = true,
                        retryCount = 0,
                        maxRetries = 5, // More retries for emergencies
                        data = "{}"
                    )
                )
            }
            kotlin.Result.success(emergencyAlert.alertId)
        } catch (e: Exception) {
            kotlin.Result.failure(e)
        }
    }

    /**
     * Batch sync operations for offline data
     */
    suspend fun performBatchSync(): Result<Int> = withContext(Dispatchers.IO) {
        try {
            var syncedCount = 0
            database.withTransaction {
                // Get all pending sync operations ordered by priority
                val pendingSyncOps = syncQueueDao.getSyncOperationsForRetry()
                
                for (syncOp in pendingSyncOps) {
                    try {
                        // Mark as attempted
                        syncQueueDao.incrementRetryCount(syncOp.id, System.currentTimeMillis())
                        
                        // Here you would typically call your sync service
                        // For now, we'll just mark as synced for successful operations
                        // In real implementation, this would involve Firebase sync
                        
                        syncedCount++
                    } catch (e: Exception) {
                        // Record the error
                        syncQueueDao.updateErrorMessage(
                            syncOp.id,
                            e.message ?: "Unknown sync error",
                            System.currentTimeMillis()
                        )
                    }
                }
            }
            kotlin.Result.success(syncedCount)
        } catch (e: Exception) {
            kotlin.Result.failure(e)
        }
    }

    /**
     * Get comprehensive patient dashboard data
     */
    suspend fun getPatientDashboardData(patientId: String): Result<PatientDashboardData> = 
        withContext(Dispatchers.IO) {
            try {
                val villager = villagerDao.getVillagerById(patientId)
                    ?: return@withContext kotlin.Result.failure(Exception("Patient not found"))
                
                val healthRecords = healthRecordDao.getHealthRecordsByPatientId(patientId)
                val vaccinationRecords = vaccinationRecordDao.getVaccinationRecordsByPatientId(patientId)
                val emergencyAlerts = emergencyAlertDao.getEmergencyAlertsByPatientId(patientId)
                
                val dashboardData = PatientDashboardData(
                    villager = villager,
                    recentHealthRecords = healthRecords.take(5),
                    upcomingVaccinations = vaccinationRecords.filter { it.status == "SCHEDULED" }.take(3),
                    recentEmergencyAlerts = emergencyAlerts.take(3),
                    totalHealthRecords = healthRecords.size,
                    completedVaccinations = vaccinationRecords.count { it.status == "GIVEN" },
                    missedVaccinations = vaccinationRecords.count { it.status == "MISSED" }
                )
                
                kotlin.Result.success(dashboardData)
            } catch (e: Exception) {
                kotlin.Result.failure(e)
            }
        }

    /**
     * Get health worker dashboard statistics
     */
    suspend fun getHealthWorkerDashboard(healthWorkerId: String): Result<HealthWorkerDashboardData> = 
        withContext(Dispatchers.IO) {
            try {
                val totalPatients = villagerDao.getVillagerCountByHealthWorker(healthWorkerId)
                val highRiskPatients = villagerDao.getHighRiskVillagers().count { 
                    it.createdBy == healthWorkerId 
                }
                val recentHealthRecords = healthRecordDao.getHealthRecordsByHealthWorker(healthWorkerId).take(10)
                val pendingFollowUps = healthRecordDao.getRecordsRequiringFollowUp()
                    .filter { it.healthWorkerId == healthWorkerId }
                val activeEmergencies = emergencyAlertDao.getActiveEmergencyAlerts()
                
                val dashboardData = HealthWorkerDashboardData(
                    totalPatients = totalPatients,
                    highRiskPatients = highRiskPatients,
                    recentVisits = recentHealthRecords.size,
                    pendingFollowUps = pendingFollowUps.size,
                    activeEmergencies = activeEmergencies.size,
                    recentHealthRecords = recentHealthRecords,
                    upcomingFollowUps = pendingFollowUps.take(5)
                )
                
                kotlin.Result.success(dashboardData)
            } catch (e: Exception) {
                kotlin.Result.failure(e)
            }
        }

    /**
     * Clean up old data and optimize database
     */
    suspend fun performDatabaseMaintenance(): Result<DatabaseMaintenanceResult> = 
        withContext(Dispatchers.IO) {
            try {
                val cutoffTimestamp = System.currentTimeMillis() - (30L * 24 * 60 * 60 * 1000) // 30 days ago
                
                database.withTransaction {
                    val deletedVillagers = villagerDao.cleanupDeletedVillagers(cutoffTimestamp)
                    val deletedHealthRecords = healthRecordDao.cleanupDeletedHealthRecords(cutoffTimestamp)
                    val deletedVaccinationRecords = vaccinationRecordDao.cleanupDeletedVaccinationRecords(cutoffTimestamp)
                    val deletedEmergencyAlerts = emergencyAlertDao.cleanupResolvedEmergencyAlerts(cutoffTimestamp)
                    val deletedSyncOps = syncQueueDao.cleanupFailedOperations(cutoffTimestamp)
                    
                    val maintenanceResult = DatabaseMaintenanceResult(
                        deletedVillagers = deletedVillagers,
                        deletedHealthRecords = deletedHealthRecords,
                        deletedVaccinationRecords = deletedVaccinationRecords,
                        deletedEmergencyAlerts = deletedEmergencyAlerts,
                        deletedSyncOperations = deletedSyncOps,
                        maintenanceTimestamp = System.currentTimeMillis()
                    )
                    
                    kotlin.Result.success(maintenanceResult)
                }
            } catch (e: Exception) {
                kotlin.Result.failure(e)
            }
        }

    /**
     * Get system health and sync status
     */
    suspend fun getSystemHealthStatus(): Result<SystemHealthStatus> = withContext(Dispatchers.IO) {
        try {
            val totalVillagers = villagerDao.getTotalVillagerCount()
            val totalHealthRecords = healthRecordDao.getTotalHealthRecordCount()
            val pendingSyncOps = syncQueueDao.getTotalSyncOperationCount()
            val failedSyncOps = syncQueueDao.getFailedSyncOperationCount()
            val activeEmergencies = emergencyAlertDao.getActiveEmergencyAlertCount()
            
            val systemHealth = SystemHealthStatus(
                totalVillagers = totalVillagers,
                totalHealthRecords = totalHealthRecords,
                pendingSyncOperations = pendingSyncOps,
                failedSyncOperations = failedSyncOps,
                activeEmergencies = activeEmergencies,
                lastMaintenanceCheck = System.currentTimeMillis(),
                databaseHealthy = failedSyncOps < 10 && activeEmergencies < 5
            )
            
            kotlin.Result.success(systemHealth)
        } catch (e: Exception) {
            kotlin.Result.failure(e)
        }
    }
}

/**
 * Data classes for complex query results
 */
data class PatientDashboardData(
    val villager: VillagerEntity,
    val recentHealthRecords: List<HealthRecordEntity>,
    val upcomingVaccinations: List<VaccinationRecordEntity>,
    val recentEmergencyAlerts: List<EmergencyAlertEntity>,
    val totalHealthRecords: Int,
    val completedVaccinations: Int,
    val missedVaccinations: Int
)

data class HealthWorkerDashboardData(
    val totalPatients: Int,
    val highRiskPatients: Int,
    val recentVisits: Int,
    val pendingFollowUps: Int,
    val activeEmergencies: Int,
    val recentHealthRecords: List<HealthRecordEntity>,
    val upcomingFollowUps: List<HealthRecordEntity>
)

data class DatabaseMaintenanceResult(
    val deletedVillagers: Int,
    val deletedHealthRecords: Int,
    val deletedVaccinationRecords: Int,
    val deletedEmergencyAlerts: Int,
    val deletedSyncOperations: Int,
    val maintenanceTimestamp: Long
)

data class SystemHealthStatus(
    val totalVillagers: Int,
    val totalHealthRecords: Int,
    val pendingSyncOperations: Int,
    val failedSyncOperations: Int,
    val activeEmergencies: Int,
    val lastMaintenanceCheck: Long,
    val databaseHealthy: Boolean
)