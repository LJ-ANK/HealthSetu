package com.example.healthsetu.services

import com.example.healthsetu.data.local.dao.HealthRecordDao
import com.example.healthsetu.data.local.dao.VillagerDao
import com.example.healthsetu.data.local.entities.HealthRecordEntity
import com.example.healthsetu.models.*
import com.google.firebase.Timestamp
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test
import org.junit.Assert.*
import org.mockito.Mock
import org.mockito.MockitoAnnotations
import org.mockito.kotlin.*
import java.util.*

/**
 * Unit tests for HealthRecordsServiceImpl
 * Tests core functionality including CRUD operations, vital signs validation, and risk assessment
 */
class HealthRecordsServiceImplTest {
    
    @Mock
    private lateinit var healthRecordDao: HealthRecordDao
    
    @Mock
    private lateinit var villagerDao: VillagerDao
    
    private lateinit var healthRecordsService: HealthRecordsServiceImpl
    
    @Before
    fun setup() {
        MockitoAnnotations.openMocks(this)
        healthRecordsService = HealthRecordsServiceImpl(healthRecordDao, villagerDao)
    }
    
    @Test
    fun `createHealthRecord should validate and save valid health record`() = runTest {
        // Given
        val validRecord = createValidHealthRecord()
        
        // When
        val result = healthRecordsService.createHealthRecord(validRecord)
        
        // Then
        assertTrue(result is Result.Success)
        verify(healthRecordDao).insertHealthRecord(any())
    }
    
    @Test
    fun `createHealthRecord should reject invalid health record`() = runTest {
        // Given
        val invalidRecord = HealthRecord(
            recordId = "",
            patientId = "", // Invalid - empty patient ID
            healthWorkerId = "",
            visitDate = null // Invalid - null visit date
        )
        
        // When
        val result = healthRecordsService.createHealthRecord(invalidRecord)
        
        // Then
        assertTrue(result is Result.Error)
        verify(healthRecordDao, never()).insertHealthRecord(any())
    }
    
    @Test
    fun `validateVitalSigns should flag high blood pressure as abnormal`() = runTest {
        // Given
        val highBPVitals = VitalSigns(
            bloodPressure = BloodPressure(systolic = 180, diastolic = 110), // Hypertensive crisis
            heartRate = 80,
            temperature = 37.0
        )
        
        // When
        val result = healthRecordsService.validateVitalSigns(highBPVitals)
        
        // Then
        assertFalse(result.isValid)
        assertTrue(result.criticalValues.isNotEmpty())
        assertEquals(RiskLevel.CRITICAL, result.riskLevel)
        assertTrue(result.criticalValues.any { it.vitalType == VitalType.BLOOD_PRESSURE })
    }
    
    @Test
    fun `validateVitalSigns should flag low oxygen saturation as critical`() = runTest {
        // Given
        val lowOxygenVitals = VitalSigns(
            oxygenSaturation = 85, // Critical - below 90%
            heartRate = 90,
            temperature = 37.0
        )
        
        // When
        val result = healthRecordsService.validateVitalSigns(lowOxygenVitals)
        
        // Then
        assertFalse(result.isValid)
        assertTrue(result.criticalValues.isNotEmpty())
        assertEquals(RiskLevel.CRITICAL, result.riskLevel)
        assertTrue(result.criticalValues.any { it.vitalType == VitalType.OXYGEN_SATURATION })
    }
    
    @Test
    fun `validateVitalSigns should flag high blood sugar as abnormal`() = runTest {
        // Given
        val highBloodSugarVitals = VitalSigns(
            bloodSugar = 300.0, // Critical - very high
            heartRate = 85,
            temperature = 37.0
        )
        
        // When
        val result = healthRecordsService.validateVitalSigns(highBloodSugarVitals)
        
        // Then
        assertFalse(result.isValid)
        assertTrue(result.criticalValues.isNotEmpty())
        assertEquals(RiskLevel.CRITICAL, result.riskLevel)
        assertTrue(result.criticalValues.any { it.vitalType == VitalType.BLOOD_SUGAR })
    }
    
    @Test
    fun `validateVitalSigns should pass normal vital signs`() = runTest {
        // Given
        val normalVitals = VitalSigns(
            bloodPressure = BloodPressure(systolic = 120, diastolic = 80),
            heartRate = 75,
            temperature = 37.0,
            oxygenSaturation = 98,
            bloodSugar = 100.0
        )
        
        // When
        val result = healthRecordsService.validateVitalSigns(normalVitals)
        
        // Then
        assertTrue(result.isValid)
        assertTrue(result.abnormalValues.isEmpty())
        assertTrue(result.criticalValues.isEmpty())
        assertEquals(RiskLevel.LOW, result.riskLevel)
    }
    
    @Test
    fun `getPatientHealthRecords should return records for specific patient`() = runTest {
        // Given
        val patientId = "patient123"
        val mockEntities = listOf(
            createMockHealthRecordEntity(patientId = patientId),
            createMockHealthRecordEntity(patientId = patientId)
        )
        whenever(healthRecordDao.getHealthRecordsByPatientId(patientId)).thenReturn(mockEntities)
        
        // When
        val result = healthRecordsService.getPatientHealthRecords(patientId)
        
        // Then
        assertTrue(result is Result.Success)
        assertEquals(2, (result as Result.Success).data.size)
        verify(healthRecordDao).getHealthRecordsByPatientId(patientId)
    }
    
    @Test
    fun `updateVitalSigns should update existing record with new vitals`() = runTest {
        // Given
        val patientId = "patient123"
        val existingEntity = createMockHealthRecordEntity(patientId = patientId)
        val newVitals = VitalSigns(
            bloodPressure = BloodPressure(systolic = 130, diastolic = 85),
            heartRate = 80
        )
        
        whenever(healthRecordDao.getHealthRecordsByPatientId(patientId)).thenReturn(listOf(existingEntity))
        whenever(healthRecordDao.updateHealthRecord(any())).thenReturn(1)
        
        // When
        val result = healthRecordsService.updateVitalSigns(patientId, newVitals)
        
        // Then
        assertTrue(result is Result.Success)
        verify(healthRecordDao).updateHealthRecord(any())
    }
    
    @Test
    fun `flagHighRiskPatient should update risk level and villager status`() = runTest {
        // Given
        val patientId = "patient123"
        val existingEntity = createMockHealthRecordEntity(patientId = patientId)
        val riskFactors = listOf(
            RiskFactor(
                type = RiskFactorType.VITAL_SIGNS_ABNORMAL,
                description = "High blood pressure",
                severity = RiskSeverity.HIGH
            )
        )
        
        whenever(healthRecordDao.getHealthRecordsByPatientId(patientId)).thenReturn(listOf(existingEntity))
        whenever(healthRecordDao.updateHealthRecord(any())).thenReturn(1)
        
        // When
        val result = healthRecordsService.flagHighRiskPatient(patientId, riskFactors)
        
        // Then
        assertTrue(result is Result.Success)
        verify(healthRecordDao).updateHealthRecord(any())
    }
    
    @Test
    fun `getHighRiskPatients should return only high and critical risk patients`() = runTest {
        // Given
        val mockEntities = listOf(
            createMockHealthRecordEntity(riskLevel = "HIGH"),
            createMockHealthRecordEntity(riskLevel = "CRITICAL")
        )
        whenever(healthRecordDao.getHighRiskHealthRecords()).thenReturn(mockEntities)
        
        // When
        val result = healthRecordsService.getHighRiskPatients()
        
        // Then
        assertTrue(result is Result.Success)
        assertEquals(2, (result as Result.Success).data.size)
        verify(healthRecordDao).getHighRiskHealthRecords()
    }
    
    @Test
    fun `deleteHealthRecord should perform soft delete`() = runTest {
        // Given
        val recordId = "record123"
        whenever(healthRecordDao.softDeleteHealthRecord(eq(recordId), any())).thenReturn(1)
        
        // When
        val result = healthRecordsService.deleteHealthRecord(recordId)
        
        // Then
        assertTrue(result is Result.Success)
        assertTrue((result as Result.Success).data)
        verify(healthRecordDao).softDeleteHealthRecord(eq(recordId), any())
    }
    
    // Helper methods
    
    private fun createValidHealthRecord(): HealthRecord {
        return HealthRecord(
            recordId = UUID.randomUUID().toString(),
            patientId = "patient123",
            healthWorkerId = "worker456",
            healthWorkerName = "Dr. Smith",
            visitDate = Timestamp.now(),
            vitalSigns = VitalSigns(
                bloodPressure = BloodPressure(systolic = 120, diastolic = 80),
                heartRate = 75,
                temperature = 37.0
            ),
            symptoms = listOf(
                Symptom(
                    name = "Headache",
                    severity = SymptomSeverity.MILD,
                    duration = "2 days"
                )
            ),
            diagnosis = "Mild hypertension",
            treatment = "Lifestyle modifications",
            visitNotes = "Patient reports occasional headaches",
            riskLevel = RiskLevel.LOW,
            createdAt = Timestamp.now(),
            updatedAt = Timestamp.now()
        )
    }
    
    private fun createMockHealthRecordEntity(
        patientId: String = "patient123",
        riskLevel: String = "LOW"
    ): HealthRecordEntity {
        return HealthRecordEntity(
            recordId = UUID.randomUUID().toString(),
            patientId = patientId,
            healthWorkerId = "worker456",
            healthWorkerName = "Dr. Smith",
            visitDate = System.currentTimeMillis(),
            systolicBP = 120,
            diastolicBP = 80,
            bpMeasurementMethod = "MANUAL",
            heartRate = 75,
            temperature = 37.0,
            weight = 70.0,
            height = 170.0,
            bloodSugar = 100.0,
            oxygenSaturation = 98,
            respiratoryRate = 16,
            vitalSignsNotes = "Normal vitals",
            vitalSignsRecordedAt = System.currentTimeMillis(),
            symptoms = "[]",
            diagnosis = "Normal checkup",
            treatment = "None required",
            visitNotes = "Routine visit",
            riskLevel = riskLevel,
            followUpRequired = false,
            followUpDate = null,
            prescriptions = "[]",
            labResults = "[]",
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis(),
            needsSync = false,
            lastModified = System.currentTimeMillis(),
            isDeleted = false,
            syncVersion = 1
        )
    }
}