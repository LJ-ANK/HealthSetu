package com.example.healthsetu.services

import com.example.healthsetu.data.repository.HealthRecordRepository
import com.example.healthsetu.data.repository.VillagerRepository
import com.example.healthsetu.data.local.dao.VaccinationRecordDao
import com.example.healthsetu.data.local.entities.HealthRecordEntity
import com.example.healthsetu.data.local.entities.VaccinationRecordEntity
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test
import org.junit.Assert.*
import org.mockito.Mock
import org.mockito.MockitoAnnotations
import org.mockito.kotlin.*
import java.util.*

/**
 * Unit tests for AnalyticsServiceImpl
 * Tests disease prevalence calculations, vaccination coverage tracking,
 * health trend analysis, and resource planning recommendations
 * Requirements: 5.1, 5.2, 5.4
 */
class AnalyticsServiceImplTest {
    
    @Mock
    private lateinit var healthRecordRepository: HealthRecordRepository
    
    @Mock
    private lateinit var villagerRepository: VillagerRepository
    
    @Mock
    private lateinit var vaccinationRecordDao: VaccinationRecordDao
    
    @Mock
    private lateinit var firestore: FirebaseFirestore
    
    private lateinit var analyticsService: AnalyticsServiceImpl
    
    @Before
    fun setup() {
        MockitoAnnotations.openMocks(this)
        analyticsService = AnalyticsServiceImpl(
            healthRecordRepository,
            villagerRepository,
            vaccinationRecordDao,
            firestore
        )
    }
    
    // Disease Prevalence Tests (Requirement 5.1)
    
    @Test
    fun `generateDiseasePrevalenceReport should calculate disease statistics correctly`() = runTest {
        // Given
        val startDate = Timestamp.now()
        val endDate = Timestamp.now()
        val healthRecords = createSampleHealthRecords()
        
        whenever(healthRecordRepository.getHealthRecordsByDateRange(any(), any()))
            .thenReturn(Result.success(healthRecords))
        
        // When
        val result = analyticsService.generateDiseasePrevalenceReport(null, startDate, endDate)
        
        // Then
        assertTrue(result.isSuccess)
        val report = result.getOrNull()
        assertNotNull(report)
        assertEquals(3, report?.totalPatients)
        assertTrue(report?.topDiseases?.isNotEmpty() == true)
    }

    
    @Test
    fun `getTopDiseases should return diseases sorted by frequency`() = runTest {
        // Given
        val startDate = Timestamp.now()
        val endDate = Timestamp.now()
        val healthRecords = listOf(
            createHealthRecord("patient1", "Diabetes"),
            createHealthRecord("patient2", "Diabetes"),
            createHealthRecord("patient3", "Hypertension"),
            createHealthRecord("patient4", "Fever")
        )
        
        whenever(healthRecordRepository.getHealthRecordsByDateRange(any(), any()))
            .thenReturn(Result.success(healthRecords))
        
        // When
        val result = analyticsService.getTopDiseases(3, startDate, endDate)
        
        // Then
        assertTrue(result.isSuccess)
        val diseases = result.getOrNull()
        assertNotNull(diseases)
        assertEquals("Diabetes", diseases?.first()?.diseaseName)
        assertEquals(2, diseases?.first()?.caseCount)
    }
    
    @Test
    fun `getSymptomFrequencyDistribution should calculate symptom frequencies`() = runTest {
        // Given
        val startDate = Timestamp.now()
        val endDate = Timestamp.now()
        val healthRecords = listOf(
            createHealthRecordWithSymptoms("patient1", "Fever, Cough"),
            createHealthRecordWithSymptoms("patient2", "Fever, Headache"),
            createHealthRecordWithSymptoms("patient3", "Cough")
        )
        
        whenever(healthRecordRepository.getHealthRecordsByDateRange(any(), any()))
            .thenReturn(Result.success(healthRecords))
        
        // When
        val result = analyticsService.getSymptomFrequencyDistribution(startDate, endDate)
        
        // Then
        assertTrue(result.isSuccess)
        val symptoms = result.getOrNull()
        assertNotNull(symptoms)
        assertTrue(symptoms?.any { it.symptomName == "Fever" } == true)
    }
    
    // Vaccination Coverage Tests (Requirement 5.2)
    
    @Test
    fun `trackVaccinationCoverage should calculate overall coverage percentage`() = runTest {
        // Given
        val startDate = Timestamp.now()
        val endDate = Timestamp.now()
        val vaccinations = createSampleVaccinations()
        
        whenever(vaccinationRecordDao.getAllVaccinationRecords()).thenReturn(vaccinations)
        whenever(villagerRepository.getTotalVillagerCount()).thenReturn(Result.success(100))
        
        // When
        val result = analyticsService.trackVaccinationCoverage(null, startDate, endDate)
        
        // Then
        assertTrue(result.isSuccess)
        val analytics = result.getOrNull()
        assertNotNull(analytics)
        assertEquals(100, analytics?.totalEligiblePopulation)
        assertTrue(analytics?.overallCoveragePercentage!! >= 0.0)
    }
    
    @Test
    fun `getVaccinationCoverageByVaccine should calculate vaccine-specific coverage`() = runTest {
        // Given
        val vaccinations = listOf(
            createVaccinationRecord("BCG", "SCHEDULED"),
            createVaccinationRecord("BCG", "GIVEN"),
            createVaccinationRecord("BCG", "GIVEN"),
            createVaccinationRecord("BCG", "MISSED")
        )
        
        whenever(vaccinationRecordDao.getVaccinationRecordsByVaccine("BCG"))
            .thenReturn(vaccinations)
        
        // When
        val result = analyticsService.getVaccinationCoverageByVaccine("BCG", null)
        
        // Then
        assertTrue(result.isSuccess)
        val coverage = result.getOrNull()
        assertNotNull(coverage)
        assertEquals("BCG", coverage?.vaccineName)
        assertEquals(1, coverage?.totalScheduled)
        assertEquals(2, coverage?.totalGiven)
        assertEquals(1, coverage?.totalMissed)
    }
    
    @Test
    fun `identifyVaccinationGaps should find missed and overdue vaccinations`() = runTest {
        // Given
        val vaccinations = listOf(
            createVaccinationRecord("BCG", "MISSED"),
            createVaccinationRecord("DPT", "MISSED"),
            createOverdueVaccinationRecord("Polio")
        )
        
        whenever(vaccinationRecordDao.getAllVaccinationRecords()).thenReturn(vaccinations)
        
        // When
        val result = analyticsService.identifyVaccinationGaps(null)
        
        // Then
        assertTrue(result.isSuccess)
        val gaps = result.getOrNull()
        assertNotNull(gaps)
        assertTrue(gaps?.totalGaps!! > 0)
        assertTrue(gaps.recommendations.isNotEmpty())
    }

    
    // Health Trend Analysis Tests (Requirement 5.4)
    
    @Test
    fun `analyzeHealthTrends should generate comprehensive trend analysis`() = runTest {
        // Given
        val startDate = Timestamp.now()
        val endDate = Timestamp.now()
        val healthRecords = createSampleHealthRecords()
        
        whenever(healthRecordRepository.getHealthRecordsByDateRange(any(), any()))
            .thenReturn(Result.success(healthRecords))
        whenever(villagerRepository.getTotalVillagerCount()).thenReturn(Result.success(100))
        whenever(vaccinationRecordDao.getAllVaccinationRecords()).thenReturn(emptyList())
        
        // When
        val result = analyticsService.analyzeHealthTrends(
            DateRange(startDate, endDate),
            null
        )
        
        // Then
        assertTrue(result.isSuccess)
        val analysis = result.getOrNull()
        assertNotNull(analysis)
        assertNotNull(analysis?.vitalSignsTrends)
        assertNotNull(analysis?.riskLevelDistribution)
        assertNotNull(analysis?.seasonalPatterns)
    }
    
    @Test
    fun `getVitalSignsTrends should calculate average vital signs`() = runTest {
        // Given
        val startDate = Timestamp.now()
        val endDate = Timestamp.now()
        val healthRecords = listOf(
            createHealthRecordWithVitals("patient1", 120, 80, 75),
            createHealthRecordWithVitals("patient2", 130, 85, 80),
            createHealthRecordWithVitals("patient3", 140, 90, 85)
        )
        
        whenever(healthRecordRepository.getHealthRecordsByDateRange(any(), any()))
            .thenReturn(Result.success(healthRecords))
        
        // When
        val result = analyticsService.getVitalSignsTrends(null, startDate, endDate)
        
        // Then
        assertTrue(result.isSuccess)
        val trends = result.getOrNull()
        assertNotNull(trends)
        assertNotNull(trends?.averageBloodPressure)
        assertNotNull(trends?.averageHeartRate)
        assertTrue(trends?.averageHeartRate!! > 0)
    }
    
    @Test
    fun `getRiskLevelDistribution should calculate risk percentages`() = runTest {
        // Given
        val startDate = Timestamp.now()
        val endDate = Timestamp.now()
        val healthRecords = listOf(
            createHealthRecordWithRisk("patient1", "LOW"),
            createHealthRecordWithRisk("patient2", "LOW"),
            createHealthRecordWithRisk("patient3", "HIGH"),
            createHealthRecordWithRisk("patient4", "CRITICAL")
        )
        
        whenever(healthRecordRepository.getHealthRecordsByDateRange(any(), any()))
            .thenReturn(Result.success(healthRecords))
        
        // When
        val result = analyticsService.getRiskLevelDistribution(startDate, endDate)
        
        // Then
        assertTrue(result.isSuccess)
        val distribution = result.getOrNull()
        assertNotNull(distribution)
        assertEquals(2, distribution?.lowRiskCount)
        assertEquals(1, distribution?.highRiskCount)
        assertEquals(1, distribution?.criticalRiskCount)
        assertEquals(50.0, distribution?.lowRiskPercentage, 0.1)
    }
    
    @Test
    fun `identifySeasonalPatterns should return seasonal disease patterns`() = runTest {
        // Given
        val healthRecords = createSampleHealthRecords()
        
        whenever(healthRecordRepository.getHealthRecordsByDateRange(any(), any()))
            .thenReturn(Result.success(healthRecords))
        
        // When
        val result = analyticsService.identifySeasonalPatterns(2)
        
        // Then
        assertTrue(result.isSuccess)
        val patterns = result.getOrNull()
        assertNotNull(patterns)
        assertTrue(patterns?.patterns?.isNotEmpty() == true)
        assertTrue(patterns?.recommendations?.isNotEmpty() == true)
    }
    
    @Test
    fun `predictHealthTrends should generate predictions with confidence level`() = runTest {
        // Given
        whenever(villagerRepository.getTotalVillagerCount()).thenReturn(Result.success(100))
        whenever(vaccinationRecordDao.getAllVaccinationRecords()).thenReturn(emptyList())
        
        // When
        val result = analyticsService.predictHealthTrends(3)
        
        // Then
        assertTrue(result.isSuccess)
        val prediction = result.getOrNull()
        assertNotNull(prediction)
        assertEquals(3, prediction?.predictionMonths)
        assertTrue(prediction?.confidenceLevel!! > 0.0)
        assertTrue(prediction.recommendations.isNotEmpty())
    }

    
    // Resource Planning Tests (Requirement 5.4)
    
    @Test
    fun `createResourcePlanningRecommendations should generate comprehensive plan`() = runTest {
        // Given
        val healthRecords = createSampleHealthRecords()
        
        whenever(healthRecordRepository.getHealthRecordsByDateRange(any(), any()))
            .thenReturn(Result.success(healthRecords))
        whenever(villagerRepository.getTotalVillagerCount()).thenReturn(Result.success(100))
        whenever(vaccinationRecordDao.getAllVaccinationRecords()).thenReturn(emptyList())
        
        // When
        val result = analyticsService.createResourcePlanningRecommendations(null, 6)
        
        // Then
        assertTrue(result.isSuccess)
        val report = result.getOrNull()
        assertNotNull(report)
        assertEquals(6, report?.planningMonths)
        assertNotNull(report?.medicineInventory)
        assertNotNull(report?.healthWorkerAllocation)
        assertNotNull(report?.facilityNeeds)
        assertTrue(report?.priorityActions?.isNotEmpty() == true)
    }
    
    @Test
    fun `recommendMedicineInventory should suggest medicines based on disease prevalence`() = runTest {
        // Given
        val healthRecords = listOf(
            createHealthRecord("patient1", "Diabetes"),
            createHealthRecord("patient2", "Diabetes"),
            createHealthRecord("patient3", "Hypertension")
        )
        
        whenever(healthRecordRepository.getHealthRecordsByDateRange(any(), any()))
            .thenReturn(Result.success(healthRecords))
        
        // When
        val result = analyticsService.recommendMedicineInventory(null)
        
        // Then
        assertTrue(result.isSuccess)
        val inventory = result.getOrNull()
        assertNotNull(inventory)
        assertTrue(inventory?.recommendations?.isNotEmpty() == true)
        assertTrue(inventory?.totalEstimatedCost!! > 0.0)
    }
    
    @Test
    fun `recommendHealthWorkerAllocation should calculate worker needs`() = runTest {
        // Given
        whenever(villagerRepository.getTotalVillagerCount()).thenReturn(Result.success(500))
        
        // When
        val result = analyticsService.recommendHealthWorkerAllocation(null)
        
        // Then
        assertTrue(result.isSuccess)
        val allocation = result.getOrNull()
        assertNotNull(allocation)
        assertTrue(allocation?.recommendedHealthWorkers!! > 0)
        assertEquals(100.0, allocation.recommendedRatio, 0.1)
        assertTrue(allocation.areaAllocation.isNotEmpty())
    }
    
    @Test
    fun `identifyFacilityNeeds should recommend facility upgrades and equipment`() = runTest {
        // Given
        whenever(villagerRepository.getTotalVillagerCount()).thenReturn(Result.success(5000))
        
        // When
        val result = analyticsService.identifyFacilityNeeds(null)
        
        // Then
        assertTrue(result.isSuccess)
        val needs = result.getOrNull()
        assertNotNull(needs)
        assertTrue(needs?.areasNeedingFacilities?.isNotEmpty() == true)
        assertTrue(needs?.facilityUpgradeNeeds?.isNotEmpty() == true)
        assertTrue(needs?.equipmentNeeds?.isNotEmpty() == true)
        assertTrue(needs?.totalEstimatedCost!! > 0.0)
    }
    
    // General Analytics Tests
    
    @Test
    fun `getHealthStatisticsSummary should provide comprehensive statistics`() = runTest {
        // Given
        whenever(villagerRepository.getTotalVillagerCount()).thenReturn(Result.success(100))
        whenever(healthRecordRepository.getTotalHealthRecordCount()).thenReturn(Result.success(50))
        whenever(healthRecordRepository.getHighRiskHealthRecords()).thenReturn(Result.success(emptyList()))
        whenever(healthRecordRepository.getRecordsRequiringFollowUp()).thenReturn(Result.success(emptyList()))
        whenever(vaccinationRecordDao.getAllVaccinationRecords()).thenReturn(emptyList())
        whenever(healthRecordRepository.getHealthRecordsByDateRange(any(), any()))
            .thenReturn(Result.success(emptyList()))
        
        // When
        val result = analyticsService.getHealthStatisticsSummary(null, null)
        
        // Then
        assertTrue(result.isSuccess)
        val summary = result.getOrNull()
        assertNotNull(summary)
        assertEquals(100, summary?.totalPatients)
        assertEquals(50, summary?.totalHealthRecords)
    }
    
    @Test
    fun `getPatientDemographics should calculate demographic distributions`() = runTest {
        // Given
        whenever(villagerRepository.getTotalVillagerCount()).thenReturn(Result.success(1000))
        
        // When
        val result = analyticsService.getPatientDemographics(null)
        
        // Then
        assertTrue(result.isSuccess)
        val demographics = result.getOrNull()
        assertNotNull(demographics)
        assertEquals(1000, demographics?.totalPatients)
        assertTrue(demographics?.ageDistribution?.isNotEmpty() == true)
        assertTrue(demographics?.genderDistribution?.isNotEmpty() == true)
    }
    
    @Test
    fun `getHealthWorkerPerformanceMetrics should calculate performance data`() = runTest {
        // Given
        val startDate = Timestamp.now()
        val endDate = Timestamp.now()
        val healthRecords = createSampleHealthRecords()
        
        whenever(healthRecordRepository.getHealthRecordsByHealthWorker(any()))
            .thenReturn(Result.success(healthRecords))
        
        // When
        val result = analyticsService.getHealthWorkerPerformanceMetrics(
            "worker1",
            startDate,
            endDate
        )
        
        // Then
        assertTrue(result.isSuccess)
        val performance = result.getOrNull()
        assertNotNull(performance)
        assertEquals("worker1", performance?.healthWorkerId)
        assertTrue(performance?.totalVisits!! >= 0)
    }

    
    // Helper Methods for Test Data Creation
    
    private fun createSampleHealthRecords(): List<HealthRecordEntity> {
        return listOf(
            createHealthRecord("patient1", "Diabetes"),
            createHealthRecord("patient2", "Hypertension"),
            createHealthRecord("patient3", "Fever")
        )
    }
    
    private fun createHealthRecord(patientId: String, diagnosis: String): HealthRecordEntity {
        return HealthRecordEntity(
            recordId = UUID.randomUUID().toString(),
            patientId = patientId,
            visitDate = System.currentTimeMillis(),
            healthWorkerId = "worker1",
            systolicBP = 120,
            diastolicBP = 80,
            heartRate = 75,
            temperature = 37.0,
            weight = 70.0,
            symptoms = "Fever",
            diagnosis = diagnosis,
            treatment = "Medication prescribed",
            needsSync = false,
            lastModified = System.currentTimeMillis()
        )
    }
    
    private fun createHealthRecordWithSymptoms(patientId: String, symptoms: String): HealthRecordEntity {
        return HealthRecordEntity(
            recordId = UUID.randomUUID().toString(),
            patientId = patientId,
            visitDate = System.currentTimeMillis(),
            healthWorkerId = "worker1",
            systolicBP = null,
            diastolicBP = null,
            heartRate = null,
            temperature = null,
            weight = null,
            symptoms = symptoms,
            diagnosis = "Common Cold",
            treatment = "Rest and fluids",
            needsSync = false,
            lastModified = System.currentTimeMillis()
        )
    }
    
    private fun createHealthRecordWithVitals(
        patientId: String,
        systolic: Int,
        diastolic: Int,
        heartRate: Int
    ): HealthRecordEntity {
        return HealthRecordEntity(
            recordId = UUID.randomUUID().toString(),
            patientId = patientId,
            visitDate = System.currentTimeMillis(),
            healthWorkerId = "worker1",
            systolicBP = systolic,
            diastolicBP = diastolic,
            heartRate = heartRate,
            temperature = 37.0,
            weight = 70.0,
            symptoms = "",
            diagnosis = "Routine checkup",
            treatment = "",
            needsSync = false,
            lastModified = System.currentTimeMillis()
        )
    }
    
    private fun createHealthRecordWithRisk(patientId: String, riskLevel: String): HealthRecordEntity {
        return HealthRecordEntity(
            recordId = UUID.randomUUID().toString(),
            patientId = patientId,
            visitDate = System.currentTimeMillis(),
            healthWorkerId = "worker1",
            systolicBP = 120,
            diastolicBP = 80,
            heartRate = 75,
            temperature = 37.0,
            weight = 70.0,
            symptoms = "",
            diagnosis = "Checkup",
            treatment = "",
            needsSync = false,
            lastModified = System.currentTimeMillis(),
            riskLevel = riskLevel
        )
    }
    
    private fun createSampleVaccinations(): List<VaccinationRecordEntity> {
        return listOf(
            createVaccinationRecord("BCG", "GIVEN"),
            createVaccinationRecord("DPT", "GIVEN"),
            createVaccinationRecord("Polio", "SCHEDULED")
        )
    }
    
    private fun createVaccinationRecord(vaccineName: String, status: String): VaccinationRecordEntity {
        return VaccinationRecordEntity(
            recordId = UUID.randomUUID().toString(),
            patientId = "patient1",
            vaccineName = vaccineName,
            vaccineType = "ROUTINE_IMMUNIZATION",
            doseNumber = 1,
            totalDoses = 1,
            dueDate = System.currentTimeMillis(),
            administeredDate = if (status == "GIVEN") System.currentTimeMillis() else null,
            administeredBy = if (status == "GIVEN") "worker1" else "",
            administeredByName = if (status == "GIVEN") "Health Worker" else "",
            healthFacility = "Primary Health Center",
            batchNumber = if (status == "GIVEN") "BATCH123" else "",
            manufacturer = if (status == "GIVEN") "Manufacturer" else "",
            siteOfInjection = "LEFT_ARM",
            status = status,
            adverseEvents = "",
            notes = "",
            reminderSent = false,
            reminderDate = null,
            certificateGenerated = false,
            certificateUrl = "",
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis(),
            syncVersion = 1,
            isDeleted = false
        )
    }
    
    private fun createOverdueVaccinationRecord(vaccineName: String): VaccinationRecordEntity {
        val calendar = Calendar.getInstance()
        calendar.add(Calendar.MONTH, -2) // 2 months ago
        
        return VaccinationRecordEntity(
            recordId = UUID.randomUUID().toString(),
            patientId = "patient2",
            vaccineName = vaccineName,
            vaccineType = "ROUTINE_IMMUNIZATION",
            doseNumber = 1,
            totalDoses = 1,
            dueDate = calendar.timeInMillis,
            administeredDate = null,
            administeredBy = "",
            administeredByName = "",
            healthFacility = "Primary Health Center",
            batchNumber = "",
            manufacturer = "",
            siteOfInjection = "LEFT_ARM",
            status = "SCHEDULED",
            adverseEvents = "",
            notes = "",
            reminderSent = false,
            reminderDate = null,
            certificateGenerated = false,
            certificateUrl = "",
            createdAt = calendar.timeInMillis,
            updatedAt = calendar.timeInMillis,
            syncVersion = 1,
            isDeleted = false
        )
    }
}
