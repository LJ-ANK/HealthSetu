package com.example.healthsetu.data.repository

import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test
import org.junit.Assert.*
import org.mockito.Mock
import org.mockito.MockitoAnnotations
import org.mockito.kotlin.*
import com.example.healthsetu.data.local.dao.HealthRecordDao
import com.example.healthsetu.data.local.dao.SyncQueueDao
import com.example.healthsetu.data.local.entities.HealthRecordEntity
import java.util.concurrent.TimeUnit

/**
 * Unit tests for HealthRecordRepositoryImpl
 * Tests medical data access and analytics functionality
 */
class HealthRecordRepositoryImplTest {
    
    @Mock
    private lateinit var healthRecordDao: HealthRecordDao
    
    @Mock
    private lateinit var syncQueueDao: SyncQueueDao
    
    @Mock
    private lateinit var cacheManager: CacheManager
    
    private lateinit var repository: HealthRecordRepositoryImpl
    
    private val testHealthRecord = HealthRecordEntity(
        recordId = "test_record_1",
        patientId = "test_patient_1",
        healthWorkerId = "test_worker_1",
        healthWorkerName = "Test Worker",
        visitDate = System.currentTimeMillis(),
        systolicBP = 120,
        diastolicBP = 80,
        bpMeasurementMethod = "MANUAL",
        heartRate = 72,
        temperature = 98.6,
        weight = 70.0,
        height = 170.0,
        bloodSugar = 100.0,
        oxygenSaturation = 98,
        respiratoryRate = 16,
        vitalSignsNotes = "Normal vitals",
        vitalSignsRecordedAt = System.currentTimeMillis(),
        symptoms = "[\"HEADACHE\", \"FATIGUE\"]",
        diagnosis = "Common cold",
        treatment = "Rest and fluids",
        visitNotes = "Patient feeling better",
        riskLevel = "LOW",
        followUpRequired = false,
        followUpDate = null,
        prescriptions = "[]",
        labResults = "[]",
        createdAt = System.currentTimeMillis(),
        updatedAt = System.currentTimeMillis(),
        needsSync = false,
        lastModified = System.currentTimeMillis()
    )
    
    @Before
    fun setup() {
        MockitoAnnotations.openMocks(this)
        repository = HealthRecordRepositoryImpl(healthRecordDao, syncQueueDao, cacheManager)
    }
    
    @Test
    fun `insertHealthRecord should insert record and add to sync queue`() = runTest {
        // Given
        whenever(healthRecordDao.insertHealthRecord(any())).thenReturn(1L)
        whenever(healthRecordDao.getTotalHealthRecordCount()).thenReturn(1)
        whenever(syncQueueDao.insertSyncOperation(any())).thenReturn(1L)
        
        // When
        val result = repository.insertHealthRecord(testHealthRecord)
        
        // Then
        assertTrue(result.isSuccess)
        assertEquals(testHealthRecord.recordId, result.getOrNull())
        
        verify(healthRecordDao).insertHealthRecord(argThat { record -> 
            record.recordId == testHealthRecord.recordId && record.needsSync == true 
        })
        verify(syncQueueDao).insertSyncOperation(argThat { syncOp -> 
            syncOp.entityType == "HEALTH_RECORD" && syncOp.operation == "CREATE" 
        })
        verify(cacheManager).updateCacheSize(CacheEntityType.HEALTH_RECORD, 1)
    }
    
    @Test
    fun `insertHealthRecord with high risk should use higher priority`() = runTest {
        // Given
        val highRiskRecord = testHealthRecord.copy(riskLevel = "HIGH")
        whenever(healthRecordDao.insertHealthRecord(any())).thenReturn(1L)
        whenever(healthRecordDao.getTotalHealthRecordCount()).thenReturn(1)
        whenever(syncQueueDao.insertSyncOperation(any())).thenReturn(1L)
        
        // When
        val result = repository.insertHealthRecord(highRiskRecord)
        
        // Then
        assertTrue(result.isSuccess)
        
        verify(syncQueueDao).insertSyncOperation(argThat { syncOp -> 
            syncOp.priority == 80 // Higher priority for high-risk records
        })
    }
    
    @Test
    fun `getHealthRecordsByPatientId should return patient records`() = runTest {
        // Given
        val patientId = "test_patient_1"
        val records = listOf(testHealthRecord)
        whenever(healthRecordDao.getHealthRecordsByPatientId(patientId)).thenReturn(records)
        
        // When
        val result = repository.getHealthRecordsByPatientId(patientId)
        
        // Then
        assertTrue(result.isSuccess)
        assertEquals(records, result.getOrNull())
        
        verify(healthRecordDao).getHealthRecordsByPatientId(patientId)
    }
    
    @Test
    fun `getLatestHealthRecordForPatient should return most recent record`() = runTest {
        // Given
        val patientId = "test_patient_1"
        val olderRecord = testHealthRecord.copy(
            recordId = "older_record",
            visitDate = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(1)
        )
        val newerRecord = testHealthRecord.copy(
            recordId = "newer_record",
            visitDate = System.currentTimeMillis()
        )
        val records = listOf(olderRecord, newerRecord)
        whenever(healthRecordDao.getHealthRecordsByPatientId(patientId)).thenReturn(records)
        
        // When
        val result = repository.getLatestHealthRecordForPatient(patientId)
        
        // Then
        assertTrue(result.isSuccess)
        assertEquals(newerRecord, result.getOrNull())
    }
    
    @Test
    fun `getHighRiskHealthRecords should return high risk records`() = runTest {
        // Given
        val highRiskRecords = listOf(testHealthRecord.copy(riskLevel = "HIGH"))
        whenever(healthRecordDao.getHighRiskHealthRecords()).thenReturn(highRiskRecords)
        
        // When
        val result = repository.getHighRiskHealthRecords()
        
        // Then
        assertTrue(result.isSuccess)
        assertEquals(highRiskRecords, result.getOrNull())
        
        verify(healthRecordDao).getHighRiskHealthRecords()
    }
    
    @Test
    fun `getCriticalPatients should return critical risk records`() = runTest {
        // Given
        val criticalRecords = listOf(testHealthRecord.copy(riskLevel = "CRITICAL"))
        whenever(healthRecordDao.getHealthRecordsByRiskLevel("CRITICAL")).thenReturn(criticalRecords)
        
        // When
        val result = repository.getCriticalPatients()
        
        // Then
        assertTrue(result.isSuccess)
        assertEquals(criticalRecords, result.getOrNull())
        
        verify(healthRecordDao).getHealthRecordsByRiskLevel("CRITICAL")
    }
    
    @Test
    fun `getRecordsWithAbnormalVitals should combine multiple vital queries`() = runTest {
        // Given
        val highBPRecords = listOf(testHealthRecord.copy(recordId = "high_bp", systolicBP = 150))
        val highSugarRecords = listOf(testHealthRecord.copy(recordId = "high_sugar", bloodSugar = 200.0))
        val feverRecords = listOf(testHealthRecord.copy(recordId = "fever", temperature = 101.0))
        
        whenever(healthRecordDao.getRecordsWithHighBloodPressure()).thenReturn(highBPRecords)
        whenever(healthRecordDao.getRecordsWithHighBloodSugar()).thenReturn(highSugarRecords)
        whenever(healthRecordDao.getRecordsWithFever()).thenReturn(feverRecords)
        
        // When
        val result = repository.getRecordsWithAbnormalVitals()
        
        // Then
        assertTrue(result.isSuccess)
        val abnormalRecords = result.getOrNull()!!
        assertEquals(3, abnormalRecords.size)
        assertTrue(abnormalRecords.any { it.recordId == "high_bp" })
        assertTrue(abnormalRecords.any { it.recordId == "high_sugar" })
        assertTrue(abnormalRecords.any { it.recordId == "fever" })
    }
    
    @Test
    fun `getRecentRecordsBySymptom should filter by time range`() = runTest {
        // Given
        val symptom = "HEADACHE"
        val daysSince = 7
        val records = listOf(testHealthRecord)
        val expectedTimestamp = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(daysSince.toLong())
        
        whenever(healthRecordDao.getRecentRecordsBySymptom(eq(symptom), any())).thenReturn(records)
        
        // When
        val result = repository.getRecentRecordsBySymptom(symptom, daysSince)
        
        // Then
        assertTrue(result.isSuccess)
        assertEquals(records, result.getOrNull())
        
        verify(healthRecordDao).getRecentRecordsBySymptom(eq(symptom), argThat { timestamp -> 
            // Allow some tolerance for timestamp comparison
            kotlin.math.abs(timestamp - expectedTimestamp) < 1000 
        })
    }
    
    @Test
    fun `getSymptomClusters should analyze symptom patterns`() = runTest {
        // Given
        val symptoms = listOf("HEADACHE", "FEVER")
        val headacheRecords = listOf(
            testHealthRecord.copy(recordId = "r1", patientId = "p1", riskLevel = "HIGH"),
            testHealthRecord.copy(recordId = "r2", patientId = "p2", riskLevel = "LOW")
        )
        val feverRecords = listOf(
            testHealthRecord.copy(recordId = "r3", patientId = "p3", riskLevel = "CRITICAL")
        )
        
        whenever(healthRecordDao.getRecentRecordsBySymptom(eq("HEADACHE"), any())).thenReturn(headacheRecords)
        whenever(healthRecordDao.getRecentRecordsBySymptom(eq("FEVER"), any())).thenReturn(feverRecords)
        
        // When
        val result = repository.getSymptomClusters(symptoms, 7)
        
        // Then
        assertTrue(result.isSuccess)
        val clusters = result.getOrNull()!!
        assertEquals(2, clusters.size)
        
        val headacheCluster = clusters.find { it.symptom == "HEADACHE" }!!
        assertEquals(2, headacheCluster.patientCount)
        assertEquals(2, headacheCluster.recordCount)
        assertEquals("HIGH", headacheCluster.riskLevel)
        
        val feverCluster = clusters.find { it.symptom == "FEVER" }!!
        assertEquals(1, feverCluster.patientCount)
        assertEquals(1, feverCluster.recordCount)
        assertEquals("CRITICAL", feverCluster.riskLevel)
    }
    
    @Test
    fun `getHealthTrends should calculate comprehensive statistics`() = runTest {
        // Given
        val daysSince = 30
        val records = listOf(
            testHealthRecord.copy(riskLevel = "HIGH", systolicBP = 140, heartRate = 80),
            testHealthRecord.copy(riskLevel = "LOW", systolicBP = 120, heartRate = 70),
            testHealthRecord.copy(riskLevel = "MEDIUM", systolicBP = 130, heartRate = 75)
        )
        
        whenever(healthRecordDao.getHealthRecordsByDateRange(any(), any())).thenReturn(records)
        
        // When
        val result = repository.getHealthTrends(daysSince)
        
        // Then
        assertTrue(result.isSuccess)
        val trends = result.getOrNull()!!
        
        assertEquals(3, trends.totalRecords)
        assertEquals(33.33, trends.highRiskPercentage, 0.01) // 1 out of 3 is high risk
        assertEquals(130.0, trends.averageVitals.avgSystolicBP!!, 0.01)
        assertEquals(75.0, trends.averageVitals.avgHeartRate!!, 0.01)
    }
    
    @Test
    fun `searchHealthRecords should filter by query text`() = runTest {
        // Given
        val query = "cold"
        val allRecords = listOf(
            testHealthRecord.copy(recordId = "r1", diagnosis = "Common cold"),
            testHealthRecord.copy(recordId = "r2", diagnosis = "Flu"),
            testHealthRecord.copy(recordId = "r3", treatment = "Cold medicine")
        )
        whenever(healthRecordDao.getRecentHealthRecords(1000)).thenReturn(allRecords)
        
        // When
        val result = repository.searchHealthRecords(query)
        
        // Then
        assertTrue(result.isSuccess)
        val filteredRecords = result.getOrNull()!!
        assertEquals(2, filteredRecords.size)
        assertTrue(filteredRecords.any { it.recordId == "r1" })
        assertTrue(filteredRecords.any { it.recordId == "r3" })
    }
    
    @Test
    fun `filterHealthRecords should apply multiple filters`() = runTest {
        // Given
        val filter = HealthRecordFilter(
            patientId = "test_patient_1",
            riskLevels = listOf("HIGH", "CRITICAL"),
            followUpRequired = true
        )
        val patientRecords = listOf(
            testHealthRecord.copy(recordId = "r1", riskLevel = "HIGH", followUpRequired = true),
            testHealthRecord.copy(recordId = "r2", riskLevel = "LOW", followUpRequired = true),
            testHealthRecord.copy(recordId = "r3", riskLevel = "HIGH", followUpRequired = false)
        )
        whenever(healthRecordDao.getHealthRecordsByPatientId("test_patient_1")).thenReturn(patientRecords)
        
        // When
        val result = repository.filterHealthRecords(filter)
        
        // Then
        assertTrue(result.isSuccess)
        val filteredRecords = result.getOrNull()!!
        assertEquals(1, filteredRecords.size)
        assertEquals("r1", filteredRecords[0].recordId)
    }
    
    @Test
    fun `getRiskLevelDistribution should return distribution map`() = runTest {
        // Given
        val distribution = listOf(
            com.example.healthsetu.data.local.dao.RiskLevelCount("HIGH", 5),
            com.example.healthsetu.data.local.dao.RiskLevelCount("LOW", 10)
        )
        whenever(healthRecordDao.getRiskLevelDistribution()).thenReturn(distribution)
        
        // When
        val result = repository.getRiskLevelDistribution()
        
        // Then
        assertTrue(result.isSuccess)
        val expectedMap = mapOf("HIGH" to 5, "LOW" to 10)
        assertEquals(expectedMap, result.getOrNull())
    }
    
    @Test
    fun `preloadEssentialRecords should load high-risk and recent records`() = runTest {
        // Given
        val highRiskRecords = listOf(testHealthRecord.copy(riskLevel = "HIGH"))
        val recentRecords = listOf(testHealthRecord)
        
        whenever(healthRecordDao.getHighRiskHealthRecords()).thenReturn(highRiskRecords)
        whenever(healthRecordDao.getRecentHealthRecords(100)).thenReturn(recentRecords)
        
        // When
        val result = repository.preloadEssentialRecords()
        
        // Then
        assertTrue(result.isSuccess)
        
        verify(healthRecordDao).getHighRiskHealthRecords()
        verify(healthRecordDao).getRecentHealthRecords(100)
        verify(cacheManager).updateCacheRefreshTimestamp(CacheEntityType.HEALTH_RECORD)
    }
    
    @Test
    fun `repository operations should handle dao exceptions gracefully`() = runTest {
        // Given
        val exception = RuntimeException("Database error")
        whenever(healthRecordDao.insertHealthRecord(any())).thenThrow(exception)
        
        // When
        val result = repository.insertHealthRecord(testHealthRecord)
        
        // Then
        assertTrue(result.isFailure)
        assertEquals(exception, result.exceptionOrNull())
    }
}