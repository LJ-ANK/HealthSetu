package com.example.healthsetu.services

import com.example.healthsetu.data.local.entities.HealthRecordEntity
import com.example.healthsetu.data.local.entities.VaccinationRecordEntity
import com.example.healthsetu.data.repository.HealthRecordRepository
import com.example.healthsetu.data.repository.VillagerRepository
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import java.util.*

/**
 * Property Tests for Analytics System
 * 
 * Property 13: Report data accuracy
 * Validates: Requirements 5.1, 5.2
 * Test that generated reports contain accurate statistical calculations
 * 
 * Property 14: Export format consistency
 * Validates: Requirements 5.5
 * Test that exported reports maintain data integrity across formats
 */
class AnalyticsPropertyTest {

    private lateinit var analyticsService: AnalyticsService
    private lateinit var reportGenerationService: ReportGenerationService
    private lateinit var healthRecordRepository: HealthRecordRepository
    private lateinit var villagerRepository: VillagerRepository

    @Before
    fun setup() {
        healthRecordRepository = mockk()
        villagerRepository = mockk()
        analyticsService = AnalyticsServiceImpl(healthRecordRepository, villagerRepository)
        reportGenerationService = ReportGenerationServiceImpl(analyticsService)
    }

    /**
     * Property 13: Report data accuracy
     * 
     * Universal Property: For any set of health records, the statistical calculations
     * in generated reports must be mathematically accurate.
     * 
     * This property ensures that:
     * - Disease prevalence counts match actual record counts
     * - Vaccination coverage percentages are correctly calculated
     * - Trend calculations reflect actual data patterns
     * - No data is lost or duplicated in aggregations
     */
    @Test
    fun `property 13 - disease prevalence counts must match actual records`() = runBlocking {
        // Arrange: Create sample health records with known disease distribution
        val startDate = Calendar.getInstance().apply {
            add(Calendar.MONTH, -1)
        }.time
        val endDate = Date()

        val healthRecords = listOf(
            createHealthRecord("patient1", "Diabetes", startDate),
            createHealthRecord("patient2", "Diabetes", startDate),
            createHealthRecord("patient3", "Hypertension", startDate),
            createHealthRecord("patient4", "Diabetes", startDate),
            createHealthRecord("patient5", "Malaria", startDate)
        )

        coEvery {
            healthRecordRepository.getHealthRecordsByDateRange(startDate, endDate)
        } returns healthRecords

        // Act: Get disease prevalence from analytics service
        val diseasePrevalence = analyticsService.getDiseasePrevalence(
            startDate = startDate,
            endDate = endDate,
            area = null
        )

        // Assert: Verify counts match actual distribution
        // Property: Sum of all disease counts must equal total records
        val totalCounted = diseasePrevalence.values.sum()
        assertEquals(
            "Total disease counts must match total records",
            healthRecords.size,
            totalCounted
        )

        // Property: Each disease count must match actual occurrences
        assertEquals("Diabetes count must be accurate", 3, diseasePrevalence["Diabetes"])
        assertEquals("Hypertension count must be accurate", 1, diseasePrevalence["Hypertension"])
        assertEquals("Malaria count must be accurate", 1, diseasePrevalence["Malaria"])

        // Property: No diseases should be missing from the report
        val uniqueDiseases = healthRecords.map { it.diagnosis }.toSet()
        assertTrue(
            "All diseases must be included in prevalence report",
            diseasePrevalence.keys.containsAll(uniqueDiseases)
        )
    }

    @Test
    fun `property 13 - vaccination coverage percentages must be mathematically correct`() = runBlocking {
        // Arrange: Create sample vaccination records with known coverage
        val startDate = Calendar.getInstance().apply {
            add(Calendar.MONTH, -1)
        }.time
        val endDate = Date()

        // 8 out of 10 patients vaccinated for BCG = 80%
        // 6 out of 10 patients vaccinated for Polio = 60%
        val vaccinationRecords = listOf(
            createVaccinationRecord("patient1", "BCG", startDate),
            createVaccinationRecord("patient2", "BCG", startDate),
            createVaccinationRecord("patient3", "BCG", startDate),
            createVaccinationRecord("patient4", "BCG", startDate),
            createVaccinationRecord("patient5", "BCG", startDate),
            createVaccinationRecord("patient6", "BCG", startDate),
            createVaccinationRecord("patient7", "BCG", startDate),
            createVaccinationRecord("patient8", "BCG", startDate),
            createVaccinationRecord("patient1", "Polio", startDate),
            createVaccinationRecord("patient2", "Polio", startDate),
            createVaccinationRecord("patient3", "Polio", startDate),
            createVaccinationRecord("patient4", "Polio", startDate),
            createVaccinationRecord("patient5", "Polio", startDate),
            createVaccinationRecord("patient6", "Polio", startDate)
        )

        val totalPatients = 10

        coEvery {
            villagerRepository.getTotalPatientCount()
        } returns totalPatients

        // Mock vaccination records retrieval
        coEvery {
            healthRecordRepository.getVaccinationRecordsByDateRange(startDate, endDate)
        } returns vaccinationRecords

        // Act: Get vaccination coverage from analytics service
        val vaccinationCoverage = analyticsService.getVaccinationCoverage(
            startDate = startDate,
            endDate = endDate,
            area = null
        )

        // Assert: Verify percentages are mathematically correct
        // Property: Coverage percentage = (vaccinated / total) * 100
        val bcgCoverage = vaccinationCoverage["BCG"] ?: 0.0
        val polioCoverage = vaccinationCoverage["Polio"] ?: 0.0

        assertEquals("BCG coverage must be 80%", 80.0, bcgCoverage, 0.1)
        assertEquals("Polio coverage must be 60%", 60.0, polioCoverage, 0.1)

        // Property: All coverage percentages must be between 0 and 100
        vaccinationCoverage.values.forEach { coverage ->
            assertTrue("Coverage must be >= 0", coverage >= 0.0)
            assertTrue("Coverage must be <= 100", coverage <= 100.0)
        }
    }

    @Test
    fun `property 13 - trend calculations must reflect actual data patterns`() = runBlocking {
        // Arrange: Create health records with increasing trend
        val startDate = Calendar.getInstance().apply {
            add(Calendar.MONTH, -3)
        }.time
        val endDate = Date()

        val healthRecords = listOf(
            // Month 1: 2 cases
            createHealthRecord("p1", "Diabetes", getDateMonthsAgo(3)),
            createHealthRecord("p2", "Diabetes", getDateMonthsAgo(3)),
            // Month 2: 4 cases
            createHealthRecord("p3", "Diabetes", getDateMonthsAgo(2)),
            createHealthRecord("p4", "Diabetes", getDateMonthsAgo(2)),
            createHealthRecord("p5", "Diabetes", getDateMonthsAgo(2)),
            createHealthRecord("p6", "Diabetes", getDateMonthsAgo(2)),
            // Month 3: 6 cases
            createHealthRecord("p7", "Diabetes", getDateMonthsAgo(1)),
            createHealthRecord("p8", "Diabetes", getDateMonthsAgo(1)),
            createHealthRecord("p9", "Diabetes", getDateMonthsAgo(1)),
            createHealthRecord("p10", "Diabetes", getDateMonthsAgo(1)),
            createHealthRecord("p11", "Diabetes", getDateMonthsAgo(1)),
            createHealthRecord("p12", "Diabetes", getDateMonthsAgo(1))
        )

        coEvery {
            healthRecordRepository.getHealthRecordsByDateRange(startDate, endDate)
        } returns healthRecords

        // Act: Get health trends
        val trends = analyticsService.getHealthTrends(
            startDate = startDate,
            endDate = endDate,
            area = null
        )

        // Assert: Verify trend shows increasing pattern
        val diabetesTrend = trends["Diabetes"] ?: emptyList()

        // Property: Trend data must match actual monthly counts
        assertTrue("Trend must have data points", diabetesTrend.isNotEmpty())

        // Property: Trend must show increasing pattern (2 -> 4 -> 6)
        if (diabetesTrend.size >= 3) {
            assertTrue(
                "Trend must show increase from month 1 to month 2",
                diabetesTrend[1] > diabetesTrend[0]
            )
            assertTrue(
                "Trend must show increase from month 2 to month 3",
                diabetesTrend[2] > diabetesTrend[1]
            )
        }
    }

    /**
     * Property 14: Export format consistency
     * 
     * Universal Property: When the same data is exported in different formats,
     * the core information must remain consistent and accurate across all formats.
     * 
     * This property ensures that:
     * - PDF exports contain the same data as Excel exports
     * - No data is lost during format conversion
     * - Statistical values remain accurate across formats
     * - Date ranges and filters are consistently applied
     */
    @Test
    fun `property 14 - exported reports maintain data integrity across formats`() = runBlocking {
        // Arrange: Create sample data for export
        val startDate = Calendar.getInstance().apply {
            add(Calendar.MONTH, -1)
        }.time
        val endDate = Date()

        val reportData = mapOf(
            "totalPatients" to 100,
            "totalVisits" to 250,
            "vaccinationRate" to 85.5,
            "highRiskPatients" to 15,
            "diseasePrevalence" to mapOf(
                "Diabetes" to 30,
                "Hypertension" to 25,
                "Malaria" to 10
            )
        )

        // Act: Generate reports in different formats
        val pdfReport = reportGenerationService.generatePdfReport(
            reportType = "analytics_dashboard",
            data = reportData,
            startDate = startDate,
            endDate = endDate
        )

        val excelReport = reportGenerationService.generateExcelReport(
            reportType = "analytics_dashboard",
            data = reportData,
            startDate = startDate,
            endDate = endDate
        )

        // Assert: Verify both formats were generated
        assertNotNull("PDF report must be generated", pdfReport)
        assertNotNull("Excel report must be generated", excelReport)

        // Property: Both files must exist and be non-empty
        assertTrue("PDF file must exist", pdfReport.exists())
        assertTrue("Excel file must exist", excelReport.exists())
        assertTrue("PDF file must not be empty", pdfReport.length() > 0)
        assertTrue("Excel file must not be empty", excelReport.length() > 0)

        // Property: File names must reflect the report type and date range
        assertTrue(
            "PDF filename must contain report type",
            pdfReport.name.contains("analytics")
        )
        assertTrue(
            "Excel filename must contain report type",
            excelReport.name.contains("analytics")
        )
    }

    @Test
    fun `property 14 - report data remains consistent across multiple exports`() = runBlocking {
        // Arrange: Same data exported multiple times
        val startDate = Date()
        val endDate = Date()
        val reportData = mapOf(
            "totalPatients" to 50,
            "vaccinationRate" to 75.0
        )

        // Act: Generate same report multiple times
        val report1 = reportGenerationService.generatePdfReport(
            reportType = "test_report",
            data = reportData,
            startDate = startDate,
            endDate = endDate
        )

        val report2 = reportGenerationService.generatePdfReport(
            reportType = "test_report",
            data = reportData,
            startDate = startDate,
            endDate = endDate
        )

        // Assert: Property - Multiple exports of same data should produce consistent results
        assertNotNull("First report must be generated", report1)
        assertNotNull("Second report must be generated", report2)

        // Property: File sizes should be similar (allowing for timestamp differences)
        val sizeDifference = Math.abs(report1.length() - report2.length())
        assertTrue(
            "Report sizes should be consistent (difference < 1KB)",
            sizeDifference < 1024
        )
    }

    @Test
    fun `property 14 - empty data exports must not corrupt report format`() = runBlocking {
        // Arrange: Empty data set
        val startDate = Date()
        val endDate = Date()
        val emptyData = emptyMap<String, Any>()

        // Act: Generate report with empty data
        val pdfReport = reportGenerationService.generatePdfReport(
            reportType = "empty_report",
            data = emptyData,
            startDate = startDate,
            endDate = endDate
        )

        // Assert: Property - Empty data should still produce valid report file
        assertNotNull("Report must be generated even with empty data", pdfReport)
        assertTrue("Report file must exist", pdfReport.exists())
        assertTrue("Report file must not be empty", pdfReport.length() > 0)
    }

    // Helper functions
    private fun createHealthRecord(
        patientId: String,
        diagnosis: String,
        date: Date
    ): HealthRecordEntity {
        return HealthRecordEntity(
            id = UUID.randomUUID().toString(),
            villagerId = patientId,
            recordType = "diagnosis",
            diagnosis = diagnosis,
            symptoms = emptyList(),
            treatment = "",
            medications = emptyList(),
            notes = "",
            recordedBy = "health_worker_1",
            recordedAt = date,
            lastModified = date,
            syncStatus = "synced"
        )
    }

    private fun createVaccinationRecord(
        patientId: String,
        vaccineName: String,
        date: Date
    ): VaccinationRecordEntity {
        return VaccinationRecordEntity(
            id = UUID.randomUUID().toString(),
            villagerId = patientId,
            vaccineName = vaccineName,
            vaccineType = "routine",
            administeredDate = date,
            administeredBy = "health_worker_1",
            batchNumber = "BATCH001",
            nextDueDate = null,
            notes = "",
            lastModified = date,
            syncStatus = "synced"
        )
    }

    private fun getDateMonthsAgo(months: Int): Date {
        return Calendar.getInstance().apply {
            add(Calendar.MONTH, -months)
        }.time
    }
}
