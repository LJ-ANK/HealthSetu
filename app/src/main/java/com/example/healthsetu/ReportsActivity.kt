package com.example.healthsetu

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.healthsetu.models.*
import com.example.healthsetu.services.AnalyticsService
import com.example.healthsetu.services.ReportGenerationService
import com.example.healthsetu.services.ReportSection
import com.example.healthsetu.services.SectionType
import com.example.healthsetu.services.ChartType
import com.example.healthsetu.services.ChartConfiguration
import com.example.healthsetu.services.ReportFormat
import com.example.healthsetu.services.ReportSchedule
import com.example.healthsetu.services.ReportType
import com.example.healthsetu.services.ScheduleFrequency
import com.google.firebase.Timestamp
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import java.io.File
import java.util.*
import javax.inject.Inject

/**
 * Activity for generating and managing reports
 * Demonstrates usage of ReportGenerationService
 * Requirements: 5.3, 5.5
 */
@AndroidEntryPoint
class ReportsActivity : AppCompatActivity() {
    
    @Inject
    lateinit var analyticsService: AnalyticsService
    
    @Inject
    lateinit var reportService: ReportGenerationService
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Example: Generate disease prevalence report
        generateDiseasePrevalenceReport()
        
        // Example: Generate vaccination coverage report
        generateVaccinationCoverageReport()
        
        // Example: Schedule weekly report
        scheduleWeeklyReport()
        
        // Example: Generate custom report with charts
        generateCustomReportWithCharts()
    }
    
    private fun generateDiseasePrevalenceReport() {
        lifecycleScope.launch {
            try {
                // Get analytics data
                val calendar = Calendar.getInstance()
                calendar.add(Calendar.MONTH, -1)
                val startDate = Timestamp(calendar.time)
                val endDate = Timestamp.now()
                
                val reportResult = analyticsService.generateDiseasePrevalenceReport(
                    area = null,
                    startDate = startDate,
                    endDate = endDate
                )
                
                if (reportResult is com.example.healthsetu.services.Result.Success) {
                    val report = reportResult.data
                    
                    // Export to PDF
                    val pdfFile = File(cacheDir, "disease_prevalence_${System.currentTimeMillis()}.pdf")
                    val pdfResult = reportService.exportDiseasePrevalenceReportToPDF(report, pdfFile)
                    
                    if (pdfResult is com.example.healthsetu.services.Result.Success) {
                        Toast.makeText(this@ReportsActivity, "PDF report generated", Toast.LENGTH_SHORT).show()
                        
                        // Share the report
                        reportService.shareReport(
                            reportFile = pdfFile,
                            recipients = listOf("health@example.com"),
                            subject = "Disease Prevalence Report",
                            message = "Please find the attached disease prevalence report."
                        )
                    }
                    
                    // Export to CSV
                    val csvFile = File(cacheDir, "disease_prevalence_${System.currentTimeMillis()}.csv")
                    val csvResult = reportService.exportDiseasePrevalenceReportToCSV(report, csvFile)
                    
                    if (csvResult is com.example.healthsetu.services.Result.Success) {
                        Toast.makeText(this@ReportsActivity, "CSV report generated", Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (e: Exception) {
                Toast.makeText(this@ReportsActivity, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }
    
    private fun generateVaccinationCoverageReport() {
        lifecycleScope.launch {
            try {
                val calendar = Calendar.getInstance()
                calendar.add(Calendar.MONTH, -1)
                val startDate = Timestamp(calendar.time)
                val endDate = Timestamp.now()
                
                val reportResult = analyticsService.trackVaccinationCoverage(
                    area = null,
                    startDate = startDate,
                    endDate = endDate
                )
                
                if (reportResult is com.example.healthsetu.services.Result.Success) {
                    val report = reportResult.data
                    
                    // Export to PDF
                    val pdfFile = File(cacheDir, "vaccination_coverage_${System.currentTimeMillis()}.pdf")
                    val pdfResult = reportService.exportVaccinationCoverageReportToPDF(report, pdfFile)
                    
                    if (pdfResult is com.example.healthsetu.services.Result.Success) {
                        Toast.makeText(this@ReportsActivity, "Vaccination report generated", Toast.LENGTH_SHORT).show()
                        
                        // Upload to cloud
                        val uploadResult = reportService.uploadReportToCloud(
                            reportFile = pdfFile,
                            path = "reports/vaccination/${pdfFile.name}"
                        )
                        
                        if (uploadResult is com.example.healthsetu.services.Result.Success) {
                            val cloudUrl = uploadResult.data
                            Toast.makeText(this@ReportsActivity, "Report uploaded: $cloudUrl", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            } catch (e: Exception) {
                Toast.makeText(this@ReportsActivity, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }
    
    private fun scheduleWeeklyReport() {
        lifecycleScope.launch {
            try {
                val calendar = Calendar.getInstance()
                calendar.add(Calendar.DAY_OF_MONTH, 7)
                
                val schedule = ReportSchedule(
                    scheduleId = UUID.randomUUID().toString(),
                    reportType = ReportType.DISEASE_PREVALENCE,
                    templateId = null,
                    frequency = ScheduleFrequency.WEEKLY,
                    dayOfWeek = Calendar.MONDAY,
                    dayOfMonth = null,
                    time = "09:00",
                    recipients = listOf("admin@healthsetu.com", "doctor@healthsetu.com"),
                    format = ReportFormat.PDF,
                    area = null,
                    isActive = true,
                    lastExecuted = null,
                    nextExecution = Timestamp(calendar.time)
                )
                
                val result = reportService.scheduleReportGeneration(schedule)
                
                if (result is com.example.healthsetu.services.Result.Success) {
                    Toast.makeText(this@ReportsActivity, "Weekly report scheduled", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(this@ReportsActivity, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }
    
    private fun generateCustomReportWithCharts() {
        lifecycleScope.launch {
            try {
                // Create custom report template
                val sections = listOf(
                    ReportSection(
                        sectionId = "summary",
                        title = "Executive Summary",
                        type = SectionType.SUMMARY,
                        dataSource = "summary_data",
                        includeChart = false,
                        chartType = null,
                        order = 1
                    ),
                    ReportSection(
                        sectionId = "disease_chart",
                        title = "Disease Distribution",
                        type = SectionType.CHART,
                        dataSource = "disease_chart",
                        includeChart = true,
                        chartType = ChartType.BAR,
                        order = 2
                    ),
                    ReportSection(
                        sectionId = "recommendations",
                        title = "Recommendations",
                        type = SectionType.RECOMMENDATIONS,
                        dataSource = "recommendations",
                        includeChart = false,
                        chartType = null,
                        order = 3
                    )
                )
                
                val chartConfigs = listOf(
                    ChartConfiguration(
                        chartId = "disease_chart",
                        title = "Top Diseases by Frequency",
                        type = ChartType.BAR,
                        width = 800,
                        height = 600,
                        xAxisLabel = "Disease",
                        yAxisLabel = "Case Count",
                        showLegend = true,
                        showGrid = true
                    )
                )
                
                val templateResult = reportService.createReportTemplate(
                    name = "Monthly Health Summary",
                    sections = sections,
                    chartConfigs = chartConfigs
                )
                
                when (templateResult) {
                    is com.example.healthsetu.services.Result.Success -> {
                        val template = templateResult.data
                        
                        // Generate report from template
                        val data = mapOf(
                            "summary_data" to mapOf(
                                "Total Patients" to 500,
                                "Total Visits" to 1200,
                                "High Risk Patients" to 45
                            ),
                            "recommendations" to listOf(
                                "Increase vaccination coverage in rural areas",
                                "Conduct health awareness campaigns",
                                "Stock essential medicines for monsoon season"
                            )
                        )
                        
                        val reportResult = reportService.generateCustomReport(
                            template = template,
                            data = data,
                            format = ReportFormat.PDF
                        )
                        
                        when (reportResult) {
                            is com.example.healthsetu.services.Result.Success -> {
                                Toast.makeText(this@ReportsActivity, "Custom report generated", Toast.LENGTH_SHORT).show()
                            }
                            is com.example.healthsetu.services.Result.Error -> {
                                Toast.makeText(this@ReportsActivity, "Error: ${reportResult.message}", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                    is com.example.healthsetu.services.Result.Error -> {
                        Toast.makeText(this@ReportsActivity, "Error: ${templateResult.message}", Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (e: Exception) {
                Toast.makeText(this@ReportsActivity, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
