package com.example.healthsetu.data.local.dao

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.Assert.*
import org.junit.runner.RunWith
import android.content.Context
import com.example.healthsetu.data.local.HealthSetuDatabase
import com.example.healthsetu.data.local.entities.*
import java.util.UUID

/**
 * Unit tests for DAO operations and query correctness
 * Tests Requirements: 8.1 (Offline Functionality)
 */
@RunWith(AndroidJUnit4::class)
class DaoOperationsTest {

    private lateinit var database: HealthSetuDatabase
    private lateinit var villagerDao: VillagerDao
    private lateinit var healthRecordDao: HealthRecordDao
    private lateinit var syncQueueDao: SyncQueueDao
    private lateinit var emergencyAlertDao: EmergencyAlertDao
    private lateinit var vaccinationRecordDao: VaccinationRecordDao

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        
        database = Room.inMemoryDatabaseBuilder(
            context,
            HealthSetuDatabase::class.java
        )
        .allowMainThreadQueries()
        .build()
        
        villagerDao = database.villagerDao()
        healthRecordDao = database.healthRecordDao()
        syncQueueDao = database.syncQueueDao()
        emergencyAlertDao = database.emergencyAlertDao()
        vaccinationRecordDao = database.vaccinationRecordDao()
    }

    @After
    fun tearDown() {
        database.close()
    }

    // VillagerDao Tests
    @Test
    fun `villager CRUD operations should work correctly`() = runBlocking {
        val villager = createTestVillager("test_villager_1")
        
        // Test Insert
        val insertResult = villagerDao.insertVillager(villager)
        assertTrue("Insert should return positive ID", insertResult > 0)
        
        // Test Read
        val retrievedVillager = villagerDao.getVillagerById(villager.id)
        assertNotNull("Villager should be retrieved", retrievedVillager)
        assertEquals("Names should match", villager.name, retrievedVillager?.name)
        assertEquals("Phone numbers should match", villager.phoneNumber, retrievedVillager?.phoneNumber)
        
        // Test Update
        val updatedVillager = villager.copy(name = "Updated Name", updatedAt = System.currentTimeMillis())
        val updateResult = villagerDao.updateVillager(updatedVillager)
        assertEquals("Update should affect 1 row", 1, updateResult)
        
        val retrievedUpdated = villagerDao.getVillagerById(villager.id)
        assertEquals("Name should be updated", "Updated Name", retrievedUpdated?.name)
        
        // Test Delete
        val deleteResult = villagerDao.deleteVillager(updatedVillager)
        assertEquals("Delete should affect 1 row", 1, deleteResult)
        
        val retrievedDeleted = villagerDao.getVillagerById(villager.id)
        assertNull("Villager should be deleted", retrievedDeleted)
    }

    @Test
    fun `villager search queries should work correctly`() = runBlocking {
        // Insert test data
        val villager1 = createTestVillager("1").copy(name = "राम कुमार", phoneNumber = "+91-9876543210")
        val villager2 = createTestVillager("2").copy(name = "सीता देवी", phoneNumber = "+91-9876543211")
        val villager3 = createTestVillager("3").copy(name = "John Smith", phoneNumber = "+91-9876543212")
        
        villagerDao.insertVillager(villager1)
        villagerDao.insertVillager(villager2)
        villagerDao.insertVillager(villager3)
        
        // Test search by name
        val searchByName = villagerDao.searchVillagers("राम")
        assertEquals("Should find 1 villager by name", 1, searchByName.size)
        assertEquals("Should find correct villager", villager1.id, searchByName[0].id)
        
        // Test search by phone number
        val searchByPhone = villagerDao.searchVillagers("9876543211")
        assertEquals("Should find 1 villager by phone", 1, searchByPhone.size)
        assertEquals("Should find correct villager", villager2.id, searchByPhone[0].id)
        
        // Test search by health card ID
        val searchByHealthCard = villagerDao.searchVillagers("HC_3")
        assertEquals("Should find 1 villager by health card", 1, searchByHealthCard.size)
        assertEquals("Should find correct villager", villager3.id, searchByHealthCard[0].id)
    }

    @Test
    fun `villager high risk queries should work correctly`() = runBlocking {
        val normalVillager = createTestVillager("normal").copy(isHighRisk = false)
        val highRiskVillager = createTestVillager("high_risk").copy(isHighRisk = true)
        
        villagerDao.insertVillager(normalVillager)
        villagerDao.insertVillager(highRiskVillager)
        
        val highRiskVillagers = villagerDao.getHighRiskVillagers()
        assertEquals("Should find 1 high risk villager", 1, highRiskVillagers.size)
        assertEquals("Should find correct high risk villager", highRiskVillager.id, highRiskVillagers[0].id)
        
        // Test updating high risk status
        val timestamp = System.currentTimeMillis()
        villagerDao.updateHighRiskStatus(normalVillager.id, true, timestamp)
        
        val updatedHighRiskVillagers = villagerDao.getHighRiskVillagers()
        assertEquals("Should find 2 high risk villagers after update", 2, updatedHighRiskVillagers.size)
    }

    @Test
    fun `villager soft delete should work correctly`() = runBlocking {
        val villager = createTestVillager("soft_delete_test")
        villagerDao.insertVillager(villager)
        
        // Verify villager exists
        val beforeDelete = villagerDao.getVillagerById(villager.id)
        assertNotNull("Villager should exist before soft delete", beforeDelete)
        
        // Soft delete
        val timestamp = System.currentTimeMillis()
        val deleteResult = villagerDao.softDeleteVillager(villager.id, timestamp)
        assertEquals("Soft delete should affect 1 row", 1, deleteResult)
        
        // Verify villager is not returned in normal queries
        val afterDelete = villagerDao.getVillagerById(villager.id)
        assertNull("Villager should not be found after soft delete", afterDelete)
        
        // Verify villager still exists in database but marked as deleted
        val allIncludingDeleted = database.query(
            "SELECT * FROM villagers WHERE id = ?", 
            arrayOf(villager.id)
        ).use { cursor ->
            cursor.moveToFirst()
            cursor.getInt(cursor.getColumnIndexOrThrow("is_deleted")) == 1
        }
        assertTrue("Villager should be marked as deleted", allIncludingDeleted)
    }

    // HealthRecordDao Tests
    @Test
    fun `health record CRUD operations should work correctly`() = runBlocking {
        // First create a villager
        val villager = createTestVillager("patient_1")
        villagerDao.insertVillager(villager)
        
        val healthRecord = createTestHealthRecord("record_1", villager.id)
        
        // Test Insert
        val insertResult = healthRecordDao.insertHealthRecord(healthRecord)
        assertTrue("Insert should return positive ID", insertResult > 0)
        
        // Test Read
        val retrievedRecord = healthRecordDao.getHealthRecordById(healthRecord.recordId)
        assertNotNull("Health record should be retrieved", retrievedRecord)
        assertEquals("Patient IDs should match", healthRecord.patientId, retrievedRecord?.patientId)
        assertEquals("Systolic BP should match", healthRecord.systolicBP, retrievedRecord?.systolicBP)
        
        // Test Update
        val updatedRecord = healthRecord.copy(
            systolicBP = 140, 
            diastolicBP = 90, 
            riskLevel = "HIGH",
            updatedAt = System.currentTimeMillis(),
            lastModified = System.currentTimeMillis()
        )
        val updateResult = healthRecordDao.updateHealthRecord(updatedRecord)
        assertEquals("Update should affect 1 row", 1, updateResult)
        
        val retrievedUpdated = healthRecordDao.getHealthRecordById(healthRecord.recordId)
        assertEquals("Systolic BP should be updated", 140, retrievedUpdated?.systolicBP)
        assertEquals("Risk level should be updated", "HIGH", retrievedUpdated?.riskLevel)
    }

    @Test
    fun `health record queries by patient should work correctly`() = runBlocking {
        val villager = createTestVillager("patient_with_records")
        villagerDao.insertVillager(villager)
        
        // Create multiple health records for the same patient
        val record1 = createTestHealthRecord("record_1", villager.id).copy(visitDate = 1000L)
        val record2 = createTestHealthRecord("record_2", villager.id).copy(visitDate = 2000L)
        val record3 = createTestHealthRecord("record_3", villager.id).copy(visitDate = 3000L)
        
        healthRecordDao.insertHealthRecord(record1)
        healthRecordDao.insertHealthRecord(record2)
        healthRecordDao.insertHealthRecord(record3)
        
        val patientRecords = healthRecordDao.getHealthRecordsByPatientId(villager.id)
        assertEquals("Should find 3 records for patient", 3, patientRecords.size)
        
        // Records should be ordered by visit date descending
        assertEquals("First record should be most recent", record3.recordId, patientRecords[0].recordId)
        assertEquals("Last record should be oldest", record1.recordId, patientRecords[2].recordId)
    }

    @Test
    fun `health record risk level queries should work correctly`() = runBlocking {
        val villager = createTestVillager("risk_patient")
        villagerDao.insertVillager(villager)
        
        val lowRiskRecord = createTestHealthRecord("low_risk", villager.id).copy(riskLevel = "LOW")
        val highRiskRecord = createTestHealthRecord("high_risk", villager.id).copy(riskLevel = "HIGH")
        val criticalRiskRecord = createTestHealthRecord("critical_risk", villager.id).copy(riskLevel = "CRITICAL")
        
        healthRecordDao.insertHealthRecord(lowRiskRecord)
        healthRecordDao.insertHealthRecord(highRiskRecord)
        healthRecordDao.insertHealthRecord(criticalRiskRecord)
        
        val highRiskRecords = healthRecordDao.getHighRiskHealthRecords()
        assertEquals("Should find 2 high/critical risk records", 2, highRiskRecords.size)
        
        val criticalRecords = healthRecordDao.getHealthRecordsByRiskLevel("CRITICAL")
        assertEquals("Should find 1 critical risk record", 1, criticalRecords.size)
        assertEquals("Should find correct critical record", criticalRiskRecord.recordId, criticalRecords[0].recordId)
    }

    // SyncQueueDao Tests
    @Test
    fun `sync queue operations should work correctly`() = runBlocking {
        val syncOp = createTestSyncOperation("sync_1", "VILLAGER", "villager_1", "CREATE")
        
        // Test Insert
        val insertResult = syncQueueDao.insertSyncOperation(syncOp)
        assertTrue("Insert should return positive ID", insertResult > 0)
        
        // Test Read
        val retrievedOp = syncQueueDao.getSyncOperationById(syncOp.id)
        assertNotNull("Sync operation should be retrieved", retrievedOp)
        assertEquals("Entity types should match", syncOp.entityType, retrievedOp?.entityType)
        assertEquals("Operations should match", syncOp.operation, retrievedOp?.operation)
        
        // Test priority ordering
        val highPriorityOp = createTestSyncOperation("sync_2", "EMERGENCY_ALERT", "alert_1", "CREATE")
            .copy(priority = 100)
        syncQueueDao.insertSyncOperation(highPriorityOp)
        
        val orderedOps = syncQueueDao.getAllSyncOperations()
        assertEquals("Should have 2 operations", 2, orderedOps.size)
        assertEquals("High priority should be first", highPriorityOp.id, orderedOps[0].id)
    }

    @Test
    fun `sync queue retry logic should work correctly`() = runBlocking {
        val syncOp = createTestSyncOperation("retry_test", "VILLAGER", "villager_1", "CREATE")
        syncQueueDao.insertSyncOperation(syncOp)
        
        // Test increment retry count
        val timestamp = System.currentTimeMillis()
        syncQueueDao.incrementRetryCount(syncOp.id, timestamp)
        
        val updatedOp = syncQueueDao.getSyncOperationById(syncOp.id)
        assertEquals("Retry count should be incremented", 1, updatedOp?.retryCount)
        assertEquals("Last retry timestamp should be updated", timestamp, updatedOp?.lastRetryTimestamp)
        
        // Test error message update
        val errorMessage = "Network timeout"
        syncQueueDao.updateErrorMessage(syncOp.id, errorMessage, timestamp)
        
        val opWithError = syncQueueDao.getSyncOperationById(syncOp.id)
        assertEquals("Error message should be updated", errorMessage, opWithError?.errorMessage)
    }

    // EmergencyAlertDao Tests
    @Test
    fun `emergency alert operations should work correctly`() = runBlocking {
        val villager = createTestVillager("emergency_patient")
        villagerDao.insertVillager(villager)
        
        val emergencyAlert = createTestEmergencyAlert("alert_1", villager.id)
        
        // Test Insert
        val insertResult = emergencyAlertDao.insertEmergencyAlert(emergencyAlert)
        assertTrue("Insert should return positive ID", insertResult > 0)
        
        // Test Read
        val retrievedAlert = emergencyAlertDao.getEmergencyAlertById(emergencyAlert.alertId)
        assertNotNull("Emergency alert should be retrieved", retrievedAlert)
        assertEquals("Patient IDs should match", emergencyAlert.patientId, retrievedAlert?.patientId)
        assertEquals("Alert types should match", emergencyAlert.emergencyType, retrievedAlert?.emergencyType)
        
        // Test status queries
        val activeAlerts = emergencyAlertDao.getActiveEmergencyAlerts()
        assertEquals("Should find 1 active alert", 1, activeAlerts.size)
        
        // Update status to resolved
        val timestamp = System.currentTimeMillis()
        emergencyAlertDao.updateEmergencyAlertStatus(emergencyAlert.alertId, "RESOLVED")
        
        val activeAlertsAfterResolve = emergencyAlertDao.getActiveEmergencyAlerts()
        assertEquals("Should find 0 active alerts after resolve", 0, activeAlertsAfterResolve.size)
    }

    // VaccinationRecordDao Tests
    @Test
    fun `vaccination record operations should work correctly`() = runBlocking {
        val villager = createTestVillager("vaccination_patient")
        villagerDao.insertVillager(villager)
        
        val vaccinationRecord = createTestVaccinationRecord("vacc_1", villager.id)
        
        // Test Insert
        val insertResult = vaccinationRecordDao.insertVaccinationRecord(vaccinationRecord)
        assertTrue("Insert should return positive ID", insertResult > 0)
        
        // Test Read
        val retrievedRecord = vaccinationRecordDao.getVaccinationRecordById(vaccinationRecord.recordId)
        assertNotNull("Vaccination record should be retrieved", retrievedRecord)
        assertEquals("Vaccine names should match", vaccinationRecord.vaccineName, retrievedRecord?.vaccineName)
        
        // Test status queries
        val scheduledVaccinations = vaccinationRecordDao.getScheduledVaccinations()
        assertEquals("Should find 1 scheduled vaccination", 1, scheduledVaccinations.size)
        
        // Test recording vaccination as given
        val timestamp = System.currentTimeMillis()
        vaccinationRecordDao.recordVaccinationGiven(
            vaccinationRecord.recordId,
            timestamp,
            "Dr. Smith",
            "BATCH123",
            "Pfizer",
            "Left arm",
            "No adverse reactions",
            timestamp
        )
        
        val updatedRecord = vaccinationRecordDao.getVaccinationRecordById(vaccinationRecord.recordId)
        assertEquals("Status should be updated to GIVEN", "GIVEN", updatedRecord?.status)
        assertEquals("Batch number should be updated", "BATCH123", updatedRecord?.batchNumber)
    }

    // Helper methods
    private fun createTestVillager(id: String): VillagerEntity {
        val timestamp = System.currentTimeMillis()
        return VillagerEntity(
            id = id,
            name = "Test Villager $id",
            age = 30,
            gender = "MALE",
            phoneNumber = "+91-9876543210",
            address = "Test Address",
            bloodGroup = "O_POSITIVE",
            allergies = "[]",
            chronicConditions = "[]",
            currentMedications = "[]",
            emergencyContacts = "[]",
            healthCardId = "HC_$id",
            qrCodeData = "QR_$id",
            isHighRisk = false,
            createdAt = timestamp,
            updatedAt = timestamp,
            createdBy = "test_health_worker",
            lastSyncTimestamp = 0,
            needsSync = false,
            isDeleted = false,
            syncVersion = 1
        )
    }

    private fun createTestHealthRecord(recordId: String, patientId: String): HealthRecordEntity {
        val timestamp = System.currentTimeMillis()
        return HealthRecordEntity(
            recordId = recordId,
            patientId = patientId,
            visitDate = timestamp,
            healthWorkerId = "test_health_worker",
            systolicBP = 120,
            diastolicBP = 80,
            heartRate = 72,
            temperature = 98.6,
            weight = 70.0,
            bloodSugar = 90.0,
            oxygenSaturation = 98,
            symptoms = "[]",
            diagnosis = "Normal checkup",
            treatment = "No treatment required",
            visitNotes = "Regular checkup",
            riskLevel = "LOW",
            followUpRequired = false,
            followUpDate = null,
            createdAt = timestamp,
            updatedAt = timestamp,
            needsSync = false,
            lastModified = timestamp,
            isDeleted = false,
            syncVersion = 1
        )
    }

    private fun createTestSyncOperation(id: String, entityType: String, entityId: String, operation: String): SyncQueueEntity {
        return SyncQueueEntity(
            id = id,
            entityType = entityType,
            entityId = entityId,
            operation = operation,
            data = "{}",
            timestamp = System.currentTimeMillis(),
            retryCount = 0,
            lastRetryTimestamp = 0,
            errorMessage = null,
            priority = 10,
            requiresNetwork = true,
            maxRetries = 3
        )
    }

    private fun createTestEmergencyAlert(alertId: String, patientId: String): EmergencyAlertEntity {
        val timestamp = System.currentTimeMillis()
        return EmergencyAlertEntity(
            alertId = alertId,
            patientId = patientId,
            latitude = 23.0225,
            longitude = 72.5714,
            locationAccuracy = 10.0f,
            emergencyType = "MEDICAL",
            medicalSummary = "{\"bloodGroup\": \"O+\", \"allergies\": []}",
            triggeredAt = timestamp,
            status = "ACTIVE",
            responderId = null,
            responseTime = null,
            resolutionTime = null,
            notes = "Test emergency alert",
            needsSync = true,
            syncAttempts = 0,
            lastSyncAttempt = 0,
            isSynced = false
        )
    }

    private fun createTestVaccinationRecord(recordId: String, patientId: String): VaccinationRecordEntity {
        val timestamp = System.currentTimeMillis()
        return VaccinationRecordEntity(
            recordId = recordId,
            patientId = patientId,
            vaccineName = "COVID-19",
            vaccineType = "ROUTINE",
            doseNumber = 1,
            dueDate = timestamp + 86400000, // Tomorrow
            vaccinationDate = null,
            administeredBy = null,
            batchNumber = null,
            manufacturer = null,
            siteOfInjection = null,
            status = "SCHEDULED",
            adverseEvents = null,
            notes = "First dose of COVID-19 vaccine",
            reminderSent = false,
            reminderDate = null,
            createdAt = timestamp,
            updatedAt = timestamp,
            needsSync = false,
            isDeleted = false,
            syncVersion = 1
        )
    }
}