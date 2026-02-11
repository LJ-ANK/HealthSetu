package com.example.healthsetu.services

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import com.example.healthsetu.models.*
import com.google.firebase.Timestamp
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*

/**
 * Service interface for report generation and export
 * Provides PDF and Excel export, customizable templates, scheduled generation,
 * and data visualization with charts
 * Requirements: 5.3, 5.5
 */
interface ReportGenerationService {
    
    // PDF Export (Requirement 5.5)
    
    /**
     * Exports disease prevalence report to PDF
     * Requirement: 5.5
     */
    suspend fun exportDiseasePrevalenceReportToPDF(
        report: DiseasePrevalenceReport,
        outputFile: File
    ): Result<File>
    
    /**
     * Exports vaccination coverage report to PDF
     * Requirement: 5.5
     */
    suspend fun exportVaccinationCoverageReportToPDF(
        report: VaccinationCoverageAnalytics,
        outputFile: File
    ): Result<File>
    
    /**
     * Exports health trend analysis to PDF
     * Requirement: 5.5
     */
    suspend fun exportHealthTrendAnalysisToPDF(
        analysis: HealthTrendAnalysis,
        outputFile: File
    ): Result<File>
    
    /**
     * Exports resource planning report to PDF
     * Requirement: 5.5
     */
    suspend fun exportResourcePlanningReportToPDF(
        report: ResourcePlanningReport,
        outputFile: File
    ): Result<File>
    
    // Excel Export (Requirement 5.5)
    
    /**
     * Exports disease prevalence data to CSV (Excel-compatible)
     * Requirement: 5.5
     */
    suspend fun exportDiseasePrevalenceReportToCSV(
        report: DiseasePrevalenceReport,
        outputFile: File
    ): Result<File>
    
    /**
     * Exports vaccination coverage data to CSV
     * Requirement: 5.5
     */
    suspend fun exportVaccinationCoverageReportToCSV(
        report: VaccinationCoverageAnalytics,
        outputFile: File
    ): Result<File>
    
    /**
     * Exports health statistics summary to CSV
     * Requirement: 5.5
     */
    suspend fun exportHealthStatisticsSummaryToCSV(
        summary: HealthStatisticsSummary,
        outputFile: File
    ): Result<File>
    
    // Customizable Report Templates (Requirement 5.3)
    
    /**
     * Generates custom report from template
     * Requirement: 5.3
     */
    suspend fun generateCustomReport(
        template: ReportTemplate,
        data: Map<String, Any>,
        format: ReportFormat
    ): Result<File>
    
    /**
     * Creates a new report template
     * Requirement: 5.3
     */
    suspend fun createReportTemplate(
        name: String,
        sections: List<ReportSection>,
        chartConfigs: List<ChartConfiguration>
    ): Result<ReportTemplate>
    
    /**
     * Gets available report templates
     * Requirement: 5.3
     */
    suspend fun getAvailableTemplates(): Result<List<ReportTemplate>>
    
    // Scheduled Report Generation (Requirement 5.3)
    
    /**
     * Schedules automatic report generation
     * Requirement: 5.3
     */
    suspend fun scheduleReportGeneration(
        schedule: ReportSchedule
    ): Result<String>
    
    /**
     * Cancels scheduled report generation
     * Requirement: 5.3
     */
    suspend fun cancelScheduledReport(scheduleId: String): Result<Unit>
    
    /**
     * Gets all scheduled reports
     * Requirement: 5.3
     */
    suspend fun getScheduledReports(): Result<List<ReportSchedule>>
    
    /**
     * Executes scheduled report generation
     * Requirement: 5.3
     */
    suspend fun executeScheduledReport(scheduleId: String): Result<File>
    
    // Data Visualization (Requirement 5.3)
    
    /**
     * Generates bar chart bitmap for disease prevalence
     * Requirement: 5.3
     */
    suspend fun generateBarChart(
        data: List<ChartDataPoint>,
        config: ChartConfiguration
    ): Result<Bitmap>
    
    /**
     * Generates line chart bitmap for trends
     * Requirement: 5.3
     */
    suspend fun generateLineChart(
        data: List<TrendDataPoint>,
        config: ChartConfiguration
    ): Result<Bitmap>
    
    /**
     * Generates pie chart bitmap for distribution
     * Requirement: 5.3
     */
    suspend fun generatePieChart(
        data: List<ChartDataPoint>,
        config: ChartConfiguration
    ): Result<Bitmap>
    
    /**
     * Generates heatmap visualization for geographic data
     * Requirement: 5.3
     */
    suspend fun generateHeatmap(
        data: List<GeographicDataPoint>,
        config: ChartConfiguration
    ): Result<Bitmap>
    
    // Report Delivery
    
    /**
     * Shares report via email or other apps
     * Requirement: 5.5
     */
    suspend fun shareReport(
        reportFile: File,
        recipients: List<String>,
        subject: String,
        message: String
    ): Result<Unit>
    
    /**
     * Uploads report to Firebase Storage
     * Requirement: 5.5
     */
    suspend fun uploadReportToCloud(
        reportFile: File,
        path: String
    ): Result<String>
}

// Data Models for Report Generation

/**
 * Report format enumeration
 */
enum class ReportFormat {
    PDF,
    CSV,
    EXCEL,
    HTML
}

/**
 * Report template definition
 * Requirement: 5.3
 */
data class ReportTemplate(
    val templateId: String,
    val name: String,
    val description: String,
    val sections: List<ReportSection>,
    val chartConfigs: List<ChartConfiguration>,
    val headerConfig: ReportHeaderConfig,
    val footerConfig: ReportFooterConfig,
    val createdAt: Timestamp = Timestamp.now(),
    val updatedAt: Timestamp = Timestamp.now()
)

/**
 * Report section definition
 */
data class ReportSection(
    val sectionId: String,
    val title: String,
    val type: SectionType,
    val dataSource: String,
    val includeChart: Boolean = false,
    val chartType: ChartType? = null,
    val order: Int
)

/**
 * Section type enumeration
 */
enum class SectionType {
    SUMMARY,
    TABLE,
    CHART,
    TEXT,
    STATISTICS,
    RECOMMENDATIONS
}

/**
 * Chart type enumeration
 */
enum class ChartType {
    BAR,
    LINE,
    PIE,
    HEATMAP,
    SCATTER
}

/**
 * Chart configuration
 * Requirement: 5.3
 */
data class ChartConfiguration(
    val chartId: String,
    val title: String,
    val type: ChartType,
    val width: Int = 800,
    val height: Int = 600,
    val xAxisLabel: String? = null,
    val yAxisLabel: String? = null,
    val showLegend: Boolean = true,
    val showGrid: Boolean = true,
    val colors: List<Int> = defaultChartColors()
)

/**
 * Chart data point
 */
data class ChartDataPoint(
    val label: String,
    val value: Double,
    val color: Int? = null
)

/**
 * Geographic data point for heatmaps
 */
data class GeographicDataPoint(
    val latitude: Double,
    val longitude: Double,
    val value: Double,
    val label: String
)

/**
 * Report header configuration
 */
data class ReportHeaderConfig(
    val title: String,
    val subtitle: String? = null,
    val logoPath: String? = null,
    val organizationName: String = "HealthSetu",
    val includeDate: Boolean = true,
    val includePageNumbers: Boolean = true
)

/**
 * Report footer configuration
 */
data class ReportFooterConfig(
    val text: String? = null,
    val includeGeneratedBy: Boolean = true,
    val includeTimestamp: Boolean = true,
    val contactInfo: String? = null
)

/**
 * Report schedule configuration
 * Requirement: 5.3
 */
data class ReportSchedule(
    val scheduleId: String,
    val reportType: ReportType,
    val templateId: String?,
    val frequency: ScheduleFrequency,
    val dayOfWeek: Int? = null, // 1-7 for weekly
    val dayOfMonth: Int? = null, // 1-31 for monthly
    val time: String, // HH:mm format
    val recipients: List<String>,
    val format: ReportFormat,
    val area: GeographicArea? = null,
    val isActive: Boolean = true,
    val lastExecuted: Timestamp? = null,
    val nextExecution: Timestamp,
    val createdAt: Timestamp = Timestamp.now()
)

/**
 * Report type enumeration
 */
enum class ReportType {
    DISEASE_PREVALENCE,
    VACCINATION_COVERAGE,
    HEALTH_TRENDS,
    RESOURCE_PLANNING,
    HEALTH_STATISTICS,
    CUSTOM
}

/**
 * Schedule frequency enumeration
 */
enum class ScheduleFrequency {
    DAILY,
    WEEKLY,
    MONTHLY,
    QUARTERLY,
    YEARLY
}

/**
 * Report generation result
 */
data class ReportGenerationResult(
    val reportId: String,
    val reportType: ReportType,
    val format: ReportFormat,
    val filePath: String,
    val fileSize: Long,
    val generatedAt: Timestamp = Timestamp.now(),
    val generatedBy: String,
    val cloudUrl: String? = null
)

// Helper function for default chart colors
private fun defaultChartColors(): List<Int> {
    return listOf(
        Color.parseColor("#2196F3"), // Blue
        Color.parseColor("#4CAF50"), // Green
        Color.parseColor("#FF9800"), // Orange
        Color.parseColor("#F44336"), // Red
        Color.parseColor("#9C27B0"), // Purple
        Color.parseColor("#00BCD4"), // Cyan
        Color.parseColor("#FFEB3B"), // Yellow
        Color.parseColor("#795548")  // Brown
    )
}
