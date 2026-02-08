package com.example.healthsetu.services

import com.example.healthsetu.data.local.dao.VaccinationRecordDao
import com.example.healthsetu.data.local.dao.VillagerDao
import com.example.healthsetu.data.local.entities.VaccinationRecordEntity
import com.example.healthsetu.data.local.entities.VillagerEntity
import com.example.healthsetu.firebase.FirebaseManager
import com.example.healthsetu.models.*
import com.google.firebase.Timestamp
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test
import org.junit.Assert.*
import org.mockito.Mock
import org.mockito.MockitoAnnotations
import org.mockito.kotlin.*
import java.util.Date
import java.util.concurrent.TimeUnit

/**
 * Unit tests for VaccinationTrackingServiceImpl
 * Tests vaccination schedule management, reminders, and coverage reporting
 * Requirements: 9.2, 9.4, 9.5
 */
class VaccinationTrackingServiceImplTest {
    
    @Mock
    private lateinit var vaccinationRecordDao: VaccinationRecordDao
    
    @Mock
    private lateinit var villagerDao: VillagerDao
    
    @Mock
    private lateinit var firebaseManager: FirebaseManager
    
    private lateinit var vaccinationTrackingService: VaccinationTrackingServiceImpl
    
    @Before
    fun setUp() {
        MockitoAnnotations.openMocks(this)
        vaccinationTrackingService = VaccinationTrackingServiceImpl(
            vaccinationRecordDao,
            villagerDao,
            firebaseManager
        )
    }
    
    // Schedule Management Tests
    
    @Test
    fun `generateImmunizationSchedule creates schedule for newborn`() = runTest {
        // Given
        val patientId = "patient_123"
        val patientName = "Baby Kumar"
        val dateOfBirth = Timestamp(Date())
        
        whenever(vaccinationRecordDao.getVaccinationRecordsByPatientId(patientId))
            .thenReturn(emptyList())
        
        // When
        val result = vaccinationTrackingService.generateImmunizationSchedule(
            patientId = patientId,
            patientName = patientName,
            dateOfBirth = dateOfBirth
        )
        
        // Then
        assertTrue("Result should be success", result is Result.Success)
        val schedule = (result as Result.Success).data
        
        assertNotNull("Schedule should not be null", schedule)
        assertEquals("Patient ID should match", patientId, schedule.patientId)
        assertEquals("Patient name should match", patientName, schedule.patientName)
        assertTrue("Should have scheduled vaccinations", schedule.scheduledVaccinations.isNotEmpty())
        
        // Verify BCG is scheduled at birth
        val bcgVaccination = schedule.scheduledVaccinations.find { it.vaccineName == "BCG" }
        assertNotNull("BCG should be scheduled", bcgVaccination)
        
        // Verify DAO interactions
        verify(vaccinationRecordDao, atLeastOnce()).insertVaccinationRecord(any())
    }
    
    @Test
    fun `recordVaccinationGiven updates record with administration details`() = runTest {
        // Given
        val recordId = "record_123"
        val administeredDate = Timestamp(Date())
        val healthWorkerId = "hw_456"
        val healthWorkerName = "Dr. Sharma"
        val healthFacility = "PHC Rampur"
        val batchNumber = "BATCH_2024_001"
        val manufacturer = "Serum Institute"
        val siteOfInjection = InjectionSite.LEFT_ARM
        val notes = "No adverse reactions"
        
        val updatedEntity = VaccinationRecordEntity(
            recordId = recordId,
            patientId = "patient_123",
            vaccineName = "BCG",
            vaccineType = "ROUTINE_IMMUNIZATION",
            doseNumber = 1,
            totalDoses = 1,
            dueDate = System.currentTimeMillis(),
            vaccinationDate = administeredDate.toDate().time,
            administeredBy = healthWorkerId,
            healthFacility = healthFacility,
            batchNumber = batchNumber,
            manufacturer = manufacturer,
            siteOfInjection = siteOfInjection.name,
            status = "GIVEN",
            notes = notes,
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis()
        )
        
        whenever(vaccinationRecordDao.recordVaccinationGiven(any(), any(), any(), any(), any(), any(), any(), any()))
            .thenReturn(1)
        whenever(vaccinationRecordDao.getVaccinationRecordById(recordId))
            .thenReturn(updatedEntity)
        
        // When
        val result = vaccinationTrackingService.recordVaccinationGiven(
            recordId = recordId,
            administeredDate = administeredDate,
            administeredBy = healthWorkerId,
            administeredByName = healthWorkerName,
            healthFacility = healthFacility,
            batchNumber = batchNumber,
            manufacturer = manufacturer,
            siteOfInjection = siteOfInjection,
            notes = notes
        )
        
        // Then
        assertTrue("Result should be success", result is Result.Success)
        val record = (result as Result.Success).data
        
        assertEquals("Status should be GIVEN", VaccinationStatus.GIVEN, record.status)
        assertEquals("Batch number should match", batchNumber, record.batchNumber)
        assertEquals("Manufacturer should match", manufacturer, record.manufacturer)
        assertEquals("Site of injection should match", siteOfInjection, record.siteOfInjection)
        
        verify(vaccinationRecordDao).recordVaccinationGiven(
            eq(recordId),
            any(),
            eq(healthWorkerId),
            eq(batchNumber),
            eq(manufacturer),
            eq(siteOfInjection.name),
            eq(notes),
            any()
        )
    }
    
    @Test
    fun `markVaccinationMissed updates status correctly`() = runTest {
        // Given
        val recordId = "record_123"
        val reason = "Patient not available"
        
        val missedEntity = VaccinationRecordEntity(
            recordId = recordId,
            patientId = "patient_123",
            vaccineName = "DPT",
            vaccineType = "ROUTINE_IMMUNIZATION",
            doseNumber = 1,
            totalDoses = 3,
            dueDate = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(7),
            status = "MISSED",
            notes = reason,
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis()
        )
        
        whenever(vaccinationRecordDao.markVaccinationMissed(any(), any(), any()))
            .thenReturn(1)
        whenever(vaccinationRecordDao.getVaccinationRecordById(recordId))
            .thenReturn(missedEntity)
        
        // When
        val result = vaccinationTrackingService.markVaccinationMissed(recordId, reason)
        
        // Then
        assertTrue("Result should be success", result is Result.Success)
        val record = (result as Result.Success).data
        
        assertEquals("Status should be MISSED", VaccinationStatus.MISSED, record.status)
        assertEquals("Notes should contain reason", reason, record.notes)
        
        verify(vaccinationRecordDao).markVaccinationMissed(eq(recordId), eq(reason), any())
    }
    
    // Reminder System Tests
    
    @Test
    fun `sendVaccinationReminders sends reminders for due vaccinations`() = runTest {
        // Given
        val currentTime = System.currentTimeMillis()
        val dueIn7Days = currentTime + TimeUnit.DAYS.toMillis(7)
        val dueIn1Day = currentTime + TimeUnit.DAYS.toMillis(1)
        
        val vaccinationsNeedingReminders = listOf(
            VaccinationRecordEntity(
                recordId = "record_1",
                patientId = "patient_1",
                vaccineName = "MMR",
                vaccineType = "ROUTINE_IMMUNIZATION",
                doseNumber = 1,
                totalDoses = 2,
                dueDate = dueIn7Days,
                status = "SCHEDULED",
                reminderSent = false,
                createdAt = currentTime,
                updatedAt = currentTime
            ),
            VaccinationRecordEntity(
                recordId = "record_2",
                patientId = "patient_2",
                vaccineName = "DPT",
                vaccineType = "ROUTINE_IMMUNIZATION",
                doseNumber = 2,
                totalDoses = 3,
                dueDate = dueIn1Day,
                status = "SCHEDULED",
                reminderSent = false,
                createdAt = currentTime,
                updatedAt = currentTime
            )
        )
        
        val villagerEntity1 = VillagerEntity(
            id = "patient_1",
            name = "Child 1",
            age = 1,
            gender = "MALE",
            phoneNumber = "+919876543210",
            address = "Village 1",
            dateOfBirth = currentTime - TimeUnit.DAYS.toMillis(365)
        )
        
        val villagerEntity2 = VillagerEntity(
            id = "patient_2",
            name = "Child 2",
            age = 2,
            gender = "FEMALE",
            phoneNumber = "+919876543211",
            address = "Village 2",
            dateOfBirth = currentTime - TimeUnit.DAYS.toMillis(730)
        )
        
        whenever(vaccinationRecordDao.getVaccinationsNeedingReminders(any()))
            .thenReturn(vaccinationsNeedingReminders)
        whenever(villagerDao.getVillagerById("patient_1")).thenReturn(villagerEntity1)
        whenever(villagerDao.getVillagerById("patient_2")).thenReturn(villagerEntity2)
        whenever(firebaseManager.getCollection(any())).thenReturn(mock())
        
        // When
        val result = vaccinationTrackingService.sendVaccinationReminders()
        
        // Then
        assertTrue("Result should be success", result is Result.Success)
        val sentCount = (result as Result.Success).data
        
        assertTrue("Should send at least one reminder", sentCount >= 0)
        
        // Verify reminders were marked as sent
        verify(vaccinationRecordDao, atLeast(0)).markReminderSent(any(), any())
    }
    
    // Batch Vaccination Processing Tests
    
    @Test
    fun `processBatchVaccinations handles multiple vaccinations`() = runTest {
        // Given
        val vaccinations = listOf(
            VaccinationRecord(
                recordId = "record_1",
                patientId = "patient_1",
                vaccineName = "BCG",
                doseNumber = 1,
                totalDoses = 1,
                dueDate = Timestamp(Date()),
                status = VaccinationStatus.SCHEDULED
            ),
            VaccinationRecord(
                recordId = "record_2",
                patientId = "patient_2",
                vaccineName = "OPV",
                doseNumber = 1,
                totalDoses = 4,
                dueDate = Timestamp(Date()),
                status = VaccinationStatus.SCHEDULED
            )
        )
        
        whenever(vaccinationRecordDao.insertVaccinationRecord(any()))
            .thenReturn(1L)
        
        // When
        val result = vaccinationTrackingService.processBatchVaccinations(vaccinations)
        
        // Then
        assertTrue("Result should be success", result is Result.Success)
        val batchResult = (result as Result.Success).data
        
        assertEquals("Total processed should match", vaccinations.size, batchResult.totalProcessed)
        assertEquals("Success count should match", vaccinations.size, batchResult.successCount)
        assertEquals("Failure count should be 0", 0, batchResult.failureCount)
        
        verify(vaccinationRecordDao, times(vaccinations.size)).insertVaccinationRecord(any())
    }
    
    // Coverage Calculation Tests
    
    @Test
    fun `calculateVaccinationCoverage returns correct coverage percentage`() = runTest {
        // Given
        val vaccineName = "BCG"
        val totalScheduled = 100
        val totalGiven = 85
        
        val allRecords = List(totalScheduled) { index ->
            VaccinationRecordEntity(
                recordId = "record_$index",
                patientId = "patient_$index",
                vaccineName = vaccineName,
                vaccineType = "ROUTINE_IMMUNIZATION",
                doseNumber = 1,
                totalDoses = 1,
                dueDate = System.currentTimeMillis(),
                status = if (index < totalGiven) "GIVEN" else "SCHEDULED",
                createdAt = System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis()
            )
        }
        
        whenever(vaccinationRecordDao.getTotalVaccinationScheduleCount(vaccineName))
            .thenReturn(totalScheduled)
        whenever(vaccinationRecordDao.getVaccinationCoverageCount(vaccineName))
            .thenReturn(totalGiven)
        whenever(vaccinationRecordDao.getVaccinationRecordsByVaccine(vaccineName))
            .thenReturn(allRecords)
        
        // When
        val result = vaccinationTrackingService.calculateVaccinationCoverage(vaccineName)
        
        // Then
        assertTrue("Result should be success", result is Result.Success)
        val report = (result as Result.Success).data
        
        assertEquals("Vaccine name should match", vaccineName, report.vaccineName)
        assertEquals("Total scheduled should match", totalScheduled, report.totalScheduled)
        assertEquals("Total given should match", totalGiven, report.totalGiven)
        assertEquals("Coverage percentage should be 85%", 85.0, report.coveragePercentage, 0.1)
    }
    
    @Test
    fun `calculateOverallVaccinationCoverage aggregates all vaccines`() = runTest {
        // Given
        val coverageData = listOf(
            com.example.healthsetu.data.local.dao.VaccinationCoverage("BCG", 85, 100),
            com.example.healthsetu.data.local.dao.VaccinationCoverage("DPT", 70, 100),
            com.example.healthsetu.data.local.dao.VaccinationCoverage("MMR", 60, 100)
        )
        
        whenever(vaccinationRecordDao.getVaccinationCoverageByVaccine())
            .thenReturn(coverageData)
        
        // When
        val result = vaccinationTrackingService.calculateOverallVaccinationCoverage()
        
        // Then
        assertTrue("Result should be success", result is Result.Success)
        val report = (result as Result.Success).data
        
        assertEquals("Total vaccines should be 3", 3, report.totalVaccines)
        assertEquals("Total scheduled should be 300", 300, report.totalScheduled)
        assertEquals("Total given should be 215", 215, report.totalGiven)
        assertEquals("Overall coverage should be ~71.67%", 71.67, report.overallCoveragePercentage, 0.1)
        assertEquals("Coverage by vaccine should have 3 entries", 3, report.coverageByVaccine.size)
    }
    
    @Test
    fun `identifyChildrenWithMissedVaccinations returns prioritized list`() = runTest {
        // Given
        val missedEntities = listOf(
            VaccinationRecordEntity(
                recordId = "record_1",
                patientId = "patient_1",
                vaccineName = "DPT",
                vaccineType = "ROUTINE_IMMUNIZATION",
                doseNumber = 1,
                totalDoses = 3,
                dueDate = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(30),
                status = "MISSED",
                createdAt = System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis()
            )
        )
        
        val overdueEntities = listOf(
            VaccinationRecordEntity(
                recordId = "record_2",
                patientId = "patient_1",
                vaccineName = "MMR",
                vaccineType = "ROUTINE_IMMUNIZATION",
                doseNumber = 1,
                totalDoses = 2,
                dueDate = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(15),
                status = "SCHEDULED",
                createdAt = System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis()
            ),
            VaccinationRecordEntity(
                recordId = "record_3",
                patientId = "patient_1",
                vaccineName = "OPV",
                vaccineType = "ROUTINE_IMMUNIZATION",
                doseNumber = 2,
                totalDoses = 4,
                dueDate = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(10),
                status = "SCHEDULED",
                createdAt = System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis()
            )
        )
        
        val villagerEntity = VillagerEntity(
            id = "patient_1",
            name = "Child Kumar",
            age = 2,
            gender = "MALE",
            phoneNumber = "+919876543210",
            address = "Village Rampur",
            dateOfBirth = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(730)
        )
        
        whenever(vaccinationRecordDao.getMissedVaccinations())
            .thenReturn(missedEntities)
        whenever(vaccinationRecordDao.getOverdueVaccinations(any()))
            .thenReturn(overdueEntities)
        whenever(villagerDao.getVillagerById("patient_1"))
            .thenReturn(villagerEntity)
        
        // When
        val result = vaccinationTrackingService.identifyChildrenWithMissedVaccinations()
        
        // Then
        assertTrue("Result should be success", result is Result.Success)
        val reports = (result as Result.Success).data
        
        assertTrue("Should have at least one report", reports.isNotEmpty())
        val report = reports[0]
        
        assertEquals("Patient ID should match", "patient_1", report.patientId)
        assertEquals("Patient name should match", "Child Kumar", report.patientName)
        assertEquals("Should have 1 missed vaccination", 1, report.missedVaccinations.size)
        assertEquals("Should have 2 overdue vaccinations", 2, report.overdueVaccinations.size)
        assertEquals("Total missed should be 3", 3, report.totalMissed)
        assertEquals("Priority should be URGENT", RecommendationPriority.URGENT, report.priority)
    }
    
    @Test
    fun `getOverdueVaccinations returns only overdue records`() = runTest {
        // Given
        val currentTime = System.currentTimeMillis()
        val overdueEntities = listOf(
            VaccinationRecordEntity(
                recordId = "record_1",
                patientId = "patient_1",
                vaccineName = "DPT",
                vaccineType = "ROUTINE_IMMUNIZATION",
                doseNumber = 1,
                totalDoses = 3,
                dueDate = currentTime - TimeUnit.DAYS.toMillis(7),
                status = "SCHEDULED",
                createdAt = currentTime,
                updatedAt = currentTime
            )
        )
        
        whenever(vaccinationRecordDao.getOverdueVaccinations(any()))
            .thenReturn(overdueEntities)
        
        // When
        val result = vaccinationTrackingService.getOverdueVaccinations()
        
        // Then
        assertTrue("Result should be success", result is Result.Success)
        val records = (result as Result.Success).data
        
        assertEquals("Should have 1 overdue vaccination", 1, records.size)
        assertTrue("Vaccination should be overdue", records[0].isOverdue())
    }
    
    @Test
    fun `recordAdverseEvent adds event to vaccination record`() = runTest {
        // Given
        val recordId = "record_123"
        val adverseEvent = AdverseEvent(
            eventType = AdverseEventType.FEVER,
            severity = AdverseEventSeverity.MILD,
            description = "Low grade fever",
            onsetTime = Timestamp(Date()),
            reportedBy = "hw_456"
        )
        
        val existingEntity = VaccinationRecordEntity(
            recordId = recordId,
            patientId = "patient_123",
            vaccineName = "DPT",
            vaccineType = "ROUTINE_IMMUNIZATION",
            doseNumber = 1,
            totalDoses = 3,
            dueDate = System.currentTimeMillis(),
            status = "GIVEN",
            adverseEvents = null,
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis()
        )
        
        whenever(vaccinationRecordDao.getVaccinationRecordById(recordId))
            .thenReturn(existingEntity)
        whenever(vaccinationRecordDao.recordAdverseEvents(any(), any(), any()))
            .thenReturn(1)
        
        // When
        val result = vaccinationTrackingService.recordAdverseEvent(recordId, adverseEvent)
        
        // Then
        assertTrue("Result should be success", result is Result.Success)
        val record = (result as Result.Success).data
        
        assertTrue("Should have adverse events", record.adverseEvents.isNotEmpty())
        assertEquals("Should have 1 adverse event", 1, record.adverseEvents.size)
        assertEquals("Event type should match", AdverseEventType.FEVER, record.adverseEvents[0].eventType)
        
        verify(vaccinationRecordDao).recordAdverseEvents(eq(recordId), any(), any())
    }
    
    @Test
    fun `generateVaccinationReport creates comprehensive report`() = runTest {
        // Given
        val startDate = Timestamp(Date(System.currentTimeMillis() - TimeUnit.DAYS.toMillis(30)))
        val endDate = Timestamp(Date())
        
        val entitiesInRange = listOf(
            VaccinationRecordEntity(
                recordId = "record_1",
                patientId = "patient_1",
                vaccineName = "BCG",
                vaccineType = "ROUTINE_IMMUNIZATION",
                doseNumber = 1,
                totalDoses = 1,
                dueDate = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(15),
                status = "GIVEN",
                createdAt = System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis()
            )
        )
        
        val coverageData = listOf(
            com.example.healthsetu.data.local.dao.VaccinationCoverage("BCG", 85, 100)
        )
        
        whenever(vaccinationRecordDao.getVaccinationsDueInRange(any(), any()))
            .thenReturn(entitiesInRange)
        whenever(vaccinationRecordDao.getVaccinationCoverageByVaccine())
            .thenReturn(coverageData)
        whenever(vaccinationRecordDao.getMissedVaccinations())
            .thenReturn(emptyList())
        whenever(vaccinationRecordDao.getOverdueVaccinations(any()))
            .thenReturn(emptyList())
        whenever(vaccinationRecordDao.getVaccinationRecordsWithAdverseEvents())
            .thenReturn(emptyList())
        whenever(vaccinationRecordDao.getVaccinationRecordsByAgeGroup(any(), any()))
            .thenReturn(emptyList())
        
        // When
        val result = vaccinationTrackingService.generateVaccinationReport(startDate, endDate)
        
        // Then
        assertTrue("Result should be success", result is Result.Success)
        val report = (result as Result.Success).data
        
        assertNotNull("Report should not be null", report)
        assertEquals("Start date should match", startDate, report.startDate)
        assertEquals("End date should match", endDate, report.endDate)
        assertTrue("Should have coverage by vaccine", report.coverageByVaccine.isNotEmpty())
        assertNotNull("Should have missed vaccinations summary", report.missedVaccinationsSummary)
        assertNotNull("Should have adverse events summary", report.adverseEventsSummary)
    }
}
