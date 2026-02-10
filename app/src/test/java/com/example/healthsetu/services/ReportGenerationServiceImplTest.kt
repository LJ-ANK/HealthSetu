package com.example.healthsetu.services

import android.content.Context
import android.graphics.Bitmap
import com.example.healthsetu.models.*
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test
import org.mockito.Mock
import org.mockito.MockitoAnnotations
import org.mockito.kotlin.any
import org.mockito.kotlin.whenever
import java.io.File
import java.util.*
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * Unit tests for ReportGenerationServiceImpl
 * Tests PDF/CSV export, chart generation, and report templates
 * Requirements: 5.3, 5.5
 */
class ReportGenerationServiceImplTest {
    
    @Mock
    private lateinit var context: Context
    
    @Mock
    private lateinit var firestore: FirebaseFirestore
    
    @Mock
    private lateinit var storage: FirebaseStorage
    
    private lateinit var reportService: ReportGenerationServiceImpl
    
    @Before
    fun setup() {
        MockitoAnnotations.openMocks(this)
        
        // Mock context cache directory
        val cacheDir = File(System.getProperty("java.io.tmpdir"))
        whenever(context.cacheDir).thenReturn(cacheDir)
        whenever(context.packageName).thenReturn("com.example.healthsetu")
        
        reportService = ReportGenerationServiceImpl(context, firestore, storage)
    }
    
    @Test
    fun `test exportDiseasePrevalenceReportToPDF creates PDF file`() = runTest {
        // Given
        val report = createSampleDiseasePrevalenceReport()
        val outputFile = File(context.cacheDir, "test_disease_report.pdf")
        
        // When
        val result = reportService.exportDiseasePrevalenceReportToPDF(report, outputFile)
        
        // Then
        assertTrue(result.isSuccess)
        val file = result.getOrNull()
        assertNotNull(file)
        assertTrue(file.exists())
        assertTrue(file.length() > 0)
        
        // Cleanup
        file.delete()
    }
    
    @Test
    fun `test exportVaccinationCoverageReportToPDF creates PDF file`() = runTest {
        // Given
        val report = createSampleVaccinationCoverageReport()
        val outputFile = File(context.cacheDir, "test_vaccination_report.pdf")
        
        // When
        val result = reportService.exportVaccinationCoverageReportToPDF(report, outputFile)
        
        // Then
        assertTrue(result.isSuccess)
        val file = result.getOrNull()
        assertNotNull(file)
        assertTrue(file.exists())
        assertTrue(file.length() > 0)
        
        // Cleanup
        file.delete()
    }
    
    @Test
    fun `test exportDiseasePrevalenceReportToCSV creates CSV file`() = runTest {
        // Given
        val report = createSampleDiseasePrevalenceReport()
        val outputFile = File(context.cacheDir, "test_disease_report.csv")
        
        // When
        val result = reportService.exportDiseasePrevalenceReportToCSV(report, outputFile)
        
        // Then
        assertTrue(result.isSuccess)
        val file = result.getOrNull()
        assertNotNull(file)
        assertTrue(file.exists())
        assertTrue(file.length() > 0)
        
        val content = file.readText()
        assertTrue(content.contains("Disease Prevalence Report"))
        assertTrue(content.contains("Disease Name,Case Count,Percentage,Trend"))
        
        // Cleanup
        file.delete()
    }
    
    @Test
    fun `test exportVaccinationCoverageReportToCSV creates CSV file`() = runTest {
        // Given
        val report = createSampleVaccinationCoverageReport()
        val outputFile = File(context.cacheDir, "test_vaccination_report.csv")
        
        // When
        val result = reportService.exportVaccinationCoverageReportToCSV(report, outputFile)
        
        // Then
        assertTrue(result.isSuccess)
        val file = result.getOrNull()
        assertNotNull(file)
        assertTrue(file.exists())
        assertTrue(file.length() > 0)
        
        val content = file.readText()
        assertTrue(content.contains("Vaccination Coverage Report"))
        assertTrue(content.contains("Vaccine Name,Scheduled,Given,Missed,Coverage %,Trend"))
        
        // Cleanup
        file.delete()
    }
    
    @Test
    fun `test exportHealthStatisticsSummaryToCSV creates CSV file`() = runTest {
        // Given
        val summary = createSampleHealthStatisticsSummary()
        val outputFile = File(context.cacheDir, "test_statistics_summary.csv")
        
        // When
        val result = reportService.exportHealthStatisticsSummaryToCSV(summary, outputFile)
        
        // Then
        assertTrue(result.isSuccess)
        val file = result.getOrNull()
        assertNotNull(file)
        assertTrue(file.exists())
        assertTrue(file.length() > 0)
        
        val content = file.readText()
        assertTrue(content.contains("Health Statistics Summary"))
        assertTrue(content.contains("Total Patients"))
        
        // Cleanup
        file.delete()
    }
    
    @Test
    fun `test generateBarChart creates bitmap`() = runTest {
        // Given
        val data = listOf(
            ChartDataPoint("Disease A", 50.0),
            ChartDataPoint("Disease B", 30.0),
            ChartDataPoint("Disease C", 20.0)
        )
        val config = ChartConfiguration(
            chartId = "test_chart",
            title = "Test Bar Chart",
            type = ChartType.BAR,
            width = 800,
            height = 600
        )
        
        // When
        val result = reportService.generateBarChart(data, config)
        
        // Then
        assertTrue(result.isSuccess)
        val bitmap = result.getOrNull()
        assertNotNull(bitmap)
        assertEquals(800, bitmap.width)
        assertEquals(600, bitmap.height)
    }
    
    @Test
    fun `test generateLineChart creates bitmap`() = runTest {
        // Given
        val data = listOf(
            TrendDataPoint(Timestamp.now(), 10, "Jan"),
            TrendDataPoint(Timestamp.now(), 20, "Feb"),
            TrendDataPoint(Timestamp.now(), 15, "Mar")
        )
        val config = ChartConfiguration(
            chartId = "test_chart",
            title = "Test Line Chart",
            type = ChartType.LINE,
            width = 800,
            height = 600
        )
        
        // When
        val result = reportService.generateLineChart(data, config)
        
        // Then
        assertTrue(result.isSuccess)
        val bitmap = result.getOrNull()
        assertNotNull(bitmap)
        assertEquals(800, bitmap.width)
        assertEquals(600, bitmap.height)
    }
    
    @Test
    fun `test generatePieChart creates bitmap`() = runTest {
        // Given
        val data = listOf(
            ChartDataPoint("Category A", 40.0),
            ChartDataPoint("Category B", 35.0),
            ChartDataPoint("Category C", 25.0)
        )
        val config = ChartConfiguration(
            chartId = "test_chart",
            title = "Test Pie Chart",
            type = ChartType.PIE,
            width = 800,
            height = 600
        )
        
        // When
        val result = reportService.generatePieChart(data, config)
        
        // Then
        assertTrue(result.isSuccess)
        val bitmap = result.getOrNull()
        assertNotNull(bitmap)
        assertEquals(800, bitmap.width)
        assertEquals(600, bitmap.height)
    }
    
    @Test
    fun `test generateHeatmap creates bitmap`() = runTest {
        // Given
        val data = listOf(
            GeographicDataPoint(23.0, 72.0, 50.0, "Location A"),
            GeographicDataPoint(23.5, 72.5, 30.0, "Location B")
        )
        val config = ChartConfiguration(
            chartId = "test_chart",
            title = "Test Heatmap",
            type = ChartType.HEATMAP,
            width = 800,
            height = 600
        )
        
        // When
        val result = reportService.generateHeatmap(data, config)
        
        // Then
        assertTrue(result.isSuccess)
        val bitmap = result.getOrNull()
        assertNotNull(bitmap)
        assertEquals(800, bitmap.width)
        assertEquals(600, bitmap.height)
    }
    
    // Helper methods to create sample data
    
    private fun createSampleDiseasePrevalenceReport(): DiseasePrevalenceReport {
        val startDate = Timestamp(Date(System.currentTimeMillis() - 30L * 24 * 60 * 60 * 1000))
        val endDate = Timestamp.now()
        
        return DiseasePrevalenceReport(
            reportId = UUID.randomUUID().toString(),
            area = null,
            timeRange = DateRange(startDate, endDate),
            totalPatients = 100,
            totalDiagnoses = 80,
            topDiseases = listOf(
                DiseaseFrequency("Fever", 30, 37.5, TrendDirection.STABLE),
                DiseaseFrequency("Cold", 20, 25.0, TrendDirection.DECREASING),
                DiseaseFrequency("Headache", 15, 18.75, TrendDirection.INCREASING)
            ),
            ageGroupDistribution = listOf(
                AgeGroupPrevalence("0-5 years", 0, 5, 10, 12.5),
                AgeGroupPrevalence("6-18 years", 6, 18, 20, 25.0),
                AgeGroupPrevalence("19-40 years", 19, 40, 30, 37.5),
                AgeGroupPrevalence("41-60 years", 41, 60, 20, 25.0)
            ),
            genderDistribution = GenderPrevalence(40, 40, 0, 50.0, 50.0, 0.0),
            symptomFrequencies = listOf(
                SymptomFrequencyData("Fever", 30, 25, 37.5),
                SymptomFrequencyData("Cough", 20, 18, 25.0)
            ),
            trendAnalysis = "Disease prevalence is stable"
        )
    }
    
    private fun createSampleVaccinationCoverageReport(): VaccinationCoverageAnalytics {
        val startDate = Timestamp(Date(System.currentTimeMillis() - 30L * 24 * 60 * 60 * 1000))
        val endDate = Timestamp.now()
        
        return VaccinationCoverageAnalytics(
            reportId = UUID.randomUUID().toString(),
            area = null,
            timeRange = DateRange(startDate, endDate),
            totalEligiblePopulation = 200,
            totalVaccinationsGiven = 150,
            overallCoveragePercentage = 75.0,
            coverageByVaccine = listOf(
                VaccineCoverageDetail("BCG", 50, 45, 5, 90.0, TrendDirection.STABLE),
                VaccineCoverageDetail("DPT", 50, 40, 10, 80.0, TrendDirection.INCREASING)
            ),
            coverageByAgeGroup = listOf(
                AgeGroupVaccinationCoverage("0-1 years", 0, 1, 50, 40, 5, 5, 80.0)
            ),
            vaccinationGaps = VaccinationGapAnalysis(
                totalGaps = 15,
                childrenWithMissedVaccinations = 10,
                overdueVaccinations = 5,
                gapsByVaccine = listOf(
                    VaccineGapDetail("DPT", 10, 5, RecommendationPriority.HIGH)
                ),
                gapsByArea = emptyList(),
                recommendations = listOf("Conduct catch-up vaccination drives")
            ),
            trend = VaccinationTrendData(
                vaccineName = null,
                timeRange = DateRange(startDate, endDate),
                dataPoints = emptyList(),
                overallTrend = TrendDirection.INCREASING,
                averageMonthlyVaccinations = 50.0
            )
        )
    }
    
    private fun createSampleHealthStatisticsSummary(): HealthStatisticsSummary {
        return HealthStatisticsSummary(
            totalPatients = 500,
            totalHealthRecords = 1000,
            totalVaccinations = 300,
            highRiskPatients = 50,
            pendingFollowUps = 20,
            vaccinationCoveragePercentage = 75.0,
            topDiseases = listOf(
                DiseaseFrequency("Fever", 100, 20.0, TrendDirection.STABLE),
                DiseaseFrequency("Cold", 80, 16.0, TrendDirection.DECREASING)
            ),
            recentTrends = "Overall health improving"
        )
    }
}
