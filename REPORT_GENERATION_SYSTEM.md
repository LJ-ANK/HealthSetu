# Report Generation System

## Overview

The Report Generation System provides comprehensive reporting capabilities for the HealthSetu application, including PDF and CSV export, customizable report templates, scheduled report generation, and data visualization with charts.

**Requirements Implemented:** 5.3, 5.5

## Features

### 1. PDF Export (Requirement 5.5)

Generate professional PDF reports with:
- Disease prevalence reports with statistics and charts
- Vaccination coverage reports with gap analysis
- Health trend analysis with seasonal patterns
- Resource planning reports with budget estimates

**Example:**
```kotlin
val report = analyticsService.generateDiseasePrevalenceReport(area, startDate, endDate).getOrThrow()
val pdfFile = File(context.cacheDir, "disease_report.pdf")
reportService.exportDiseasePrevalenceReportToPDF(report, pdfFile)
```

### 2. CSV/Excel Export (Requirement 5.5)

Export data in CSV format (Excel-compatible) for:
- Disease prevalence data with age/gender distribution
- Vaccination coverage with detailed breakdowns
- Health statistics summaries

**Example:**
```kotlin
val report = analyticsService.generateDiseasePrevalenceReport(area, startDate, endDate).getOrThrow()
val csvFile = File(context.cacheDir, "disease_report.csv")
reportService.exportDiseasePrevalenceReportToCSV(report, csvFile)
```

### 3. Customizable Report Templates (Requirement 5.3)

Create custom report templates with:
- Multiple section types (summary, table, chart, text, statistics, recommendations)
- Configurable chart types (bar, line, pie, heatmap)
- Custom headers and footers
- Flexible data sources

**Example:**
```kotlin
val sections = listOf(
    ReportSection(
        sectionId = "summary",
        title = "Executive Summary",
        type = SectionType.SUMMARY,
        dataSource = "summary_data",
        order = 1
    ),
    ReportSection(
        sectionId = "chart",
        title = "Disease Distribution",
        type = SectionType.CHART,
        dataSource = "disease_chart",
        includeChart = true,
        chartType = ChartType.BAR,
        order = 2
    )
)

val template = reportService.createReportTemplate(
    name = "Monthly Health Summary",
    sections = sections,
    chartConfigs = chartConfigs
).getOrThrow()

val report = reportService.generateCustomReport(
    template = template,
    data = reportData,
    format = ReportFormat.PDF
)
```

### 4. Scheduled Report Generation (Requirement 5.3)

Automate report generation with:
- Daily, weekly, monthly, quarterly, or yearly schedules
- Automatic delivery to specified recipients
- Multiple report formats
- Geographic area filtering

**Example:**
```kotlin
val schedule = ReportSchedule(
    scheduleId = UUID.randomUUID().toString(),
    reportType = ReportType.DISEASE_PREVALENCE,
    frequency = ScheduleFrequency.WEEKLY,
    dayOfWeek = Calendar.MONDAY,
    time = "09:00",
    recipients = listOf("admin@healthsetu.com"),
    format = ReportFormat.PDF,
    isActive = true,
    nextExecution = Timestamp(nextMonday)
)

reportService.scheduleReportGeneration(schedule)
```

### 5. Data Visualization (Requirement 5.3)

Generate charts and graphs:
- **Bar Charts**: Disease frequency, vaccination coverage
- **Line Charts**: Health trends over time
- **Pie Charts**: Distribution analysis
- **Heatmaps**: Geographic disease spread

**Example:**
```kotlin
val data = listOf(
    ChartDataPoint("Fever", 50.0),
    ChartDataPoint("Cold", 30.0),
    ChartDataPoint("Headache", 20.0)
)

val config = ChartConfiguration(
    chartId = "disease_chart",
    title = "Top Diseases",
    type = ChartType.BAR,
    width = 800,
    height = 600,
    showLegend = true,
    showGrid = true
)

val chartBitmap = reportService.generateBarChart(data, config).getOrThrow()
```

## Architecture

### Service Interface

```kotlin
interface ReportGenerationService {
    // PDF Export
    suspend fun exportDiseasePrevalenceReportToPDF(report: DiseasePrevalenceReport, outputFile: File): Result<File>
    suspend fun exportVaccinationCoverageReportToPDF(report: VaccinationCoverageAnalytics, outputFile: File): Result<File>
    suspend fun exportHealthTrendAnalysisToPDF(analysis: HealthTrendAnalysis, outputFile: File): Result<File>
    suspend fun exportResourcePlanningReportToPDF(report: ResourcePlanningReport, outputFile: File): Result<File>
    
    // CSV Export
    suspend fun exportDiseasePrevalenceReportToCSV(report: DiseasePrevalenceReport, outputFile: File): Result<File>
    suspend fun exportVaccinationCoverageReportToCSV(report: VaccinationCoverageAnalytics, outputFile: File): Result<File>
    suspend fun exportHealthStatisticsSummaryToCSV(summary: HealthStatisticsSummary, outputFile: File): Result<File>
    
    // Custom Templates
    suspend fun generateCustomReport(template: ReportTemplate, data: Map<String, Any>, format: ReportFormat): Result<File>
    suspend fun createReportTemplate(name: String, sections: List<ReportSection>, chartConfigs: List<ChartConfiguration>): Result<ReportTemplate>
    suspend fun getAvailableTemplates(): Result<List<ReportTemplate>>
    
    // Scheduled Reports
    suspend fun scheduleReportGeneration(schedule: ReportSchedule): Result<String>
    suspend fun cancelScheduledReport(scheduleId: String): Result<Unit>
    suspend fun getScheduledReports(): Result<List<ReportSchedule>>
    suspend fun executeScheduledReport(scheduleId: String): Result<File>
    
    // Data Visualization
    suspend fun generateBarChart(data: List<ChartDataPoint>, config: ChartConfiguration): Result<Bitmap>
    suspend fun generateLineChart(data: List<TrendDataPoint>, config: ChartConfiguration): Result<Bitmap>
    suspend fun generatePieChart(data: List<ChartDataPoint>, config: ChartConfiguration): Result<Bitmap>
    suspend fun generateHeatmap(data: List<GeographicDataPoint>, config: ChartConfiguration): Result<Bitmap>
    
    // Report Delivery
    suspend fun shareReport(reportFile: File, recipients: List<String>, subject: String, message: String): Result<Unit>
    suspend fun uploadReportToCloud(reportFile: File, path: String): Result<String>
}
```

### Data Models

#### Report Template
```kotlin
data class ReportTemplate(
    val templateId: String,
    val name: String,
    val description: String,
    val sections: List<ReportSection>,
    val chartConfigs: List<ChartConfiguration>,
    val headerConfig: ReportHeaderConfig,
    val footerConfig: ReportFooterConfig
)
```

#### Report Section
```kotlin
data class ReportSection(
    val sectionId: String,
    val title: String,
    val type: SectionType, // SUMMARY, TABLE, CHART, TEXT, STATISTICS, RECOMMENDATIONS
    val dataSource: String,
    val includeChart: Boolean = false,
    val chartType: ChartType? = null,
    val order: Int
)
```

#### Chart Configuration
```kotlin
data class ChartConfiguration(
    val chartId: String,
    val title: String,
    val type: ChartType, // BAR, LINE, PIE, HEATMAP, SCATTER
    val width: Int = 800,
    val height: Int = 600,
    val xAxisLabel: String? = null,
    val yAxisLabel: String? = null,
    val showLegend: Boolean = true,
    val showGrid: Boolean = true,
    val colors: List<Int> = defaultChartColors()
)
```

#### Report Schedule
```kotlin
data class ReportSchedule(
    val scheduleId: String,
    val reportType: ReportType,
    val templateId: String?,
    val frequency: ScheduleFrequency, // DAILY, WEEKLY, MONTHLY, QUARTERLY, YEARLY
    val dayOfWeek: Int? = null,
    val dayOfMonth: Int? = null,
    val time: String,
    val recipients: List<String>,
    val format: ReportFormat,
    val area: GeographicArea? = null,
    val isActive: Boolean = true,
    val nextExecution: Timestamp
)
```

## Implementation Details

### PDF Generation

Uses Android's `PdfDocument` API to create professional PDF reports with:
- Custom headers and footers
- Section headers with formatting
- Tables and data grids
- Embedded charts and graphs
- Page numbering
- Multi-page support

### CSV Generation

Creates Excel-compatible CSV files with:
- Proper header rows
- Comma-separated values
- Quoted strings for special characters
- Multiple data sections
- Summary statistics

### Chart Generation

Uses Android Canvas API to draw charts:
- Custom colors and styling
- Axes with labels
- Grid lines
- Legends
- Data point markers
- Anti-aliased rendering

### Scheduled Reports

Integrates with Firebase Firestore for:
- Storing schedule configurations
- Tracking execution history
- Managing active/inactive schedules
- Automatic report generation triggers

## Usage Examples

### Complete Report Generation Workflow

```kotlin
@AndroidEntryPoint
class ReportsActivity : AppCompatActivity() {
    
    @Inject
    lateinit var analyticsService: AnalyticsService
    
    @Inject
    lateinit var reportService: ReportGenerationService
    
    fun generateMonthlyReport() {
        lifecycleScope.launch {
            // 1. Get analytics data
            val calendar = Calendar.getInstance()
            calendar.add(Calendar.MONTH, -1)
            val startDate = Timestamp(calendar.time)
            val endDate = Timestamp.now()
            
            val report = analyticsService.generateDiseasePrevalenceReport(
                area = null,
                startDate = startDate,
                endDate = endDate
            ).getOrThrow()
            
            // 2. Export to PDF
            val pdfFile = File(cacheDir, "monthly_report.pdf")
            reportService.exportDiseasePrevalenceReportToPDF(report, pdfFile)
            
            // 3. Upload to cloud
            val cloudUrl = reportService.uploadReportToCloud(
                reportFile = pdfFile,
                path = "reports/monthly/${pdfFile.name}"
            ).getOrThrow()
            
            // 4. Share with stakeholders
            reportService.shareReport(
                reportFile = pdfFile,
                recipients = listOf("admin@healthsetu.com", "doctor@healthsetu.com"),
                subject = "Monthly Health Report",
                message = "Please find the attached monthly health report. Cloud URL: $cloudUrl"
            )
        }
    }
}
```

## Testing

Comprehensive unit tests cover:
- PDF generation for all report types
- CSV export functionality
- Chart generation (bar, line, pie, heatmap)
- Custom template creation
- Report scheduling

Run tests:
```bash
./gradlew :app:testDebugUnitTest --tests "*ReportGenerationServiceImplTest"
```

## Dependencies

- Android PdfDocument API (built-in)
- Firebase Firestore (for template and schedule storage)
- Firebase Storage (for cloud report storage)
- Hilt (dependency injection)

## Future Enhancements

1. **Advanced Charts**: Integration with MPAndroidChart library for more sophisticated visualizations
2. **Excel Export**: Native Excel file generation with formatting
3. **Email Integration**: Direct email sending without user interaction
4. **Report Analytics**: Track report views and downloads
5. **Interactive Reports**: HTML reports with interactive charts
6. **Batch Processing**: Generate multiple reports in parallel
7. **Report Versioning**: Track report changes over time
8. **Custom Branding**: Organization-specific logos and colors

## Requirements Traceability

- **Requirement 5.3**: Customizable report templates with scheduled generation ✓
- **Requirement 5.5**: PDF and Excel export functionality ✓

## Files Created

1. `app/src/main/java/com/example/healthsetu/services/ReportGenerationService.kt` - Service interface
2. `app/src/main/java/com/example/healthsetu/services/ReportGenerationServiceImpl.kt` - Service implementation
3. `app/src/main/java/com/example/healthsetu/ReportsActivity.kt` - Example usage activity
4. `app/src/test/java/com/example/healthsetu/services/ReportGenerationServiceImplTest.kt` - Unit tests
5. `app/src/main/java/com/example/healthsetu/di/ServicesModule.kt` - Updated with report service binding

## Summary

The Report Generation System provides a comprehensive solution for creating, scheduling, and distributing health reports in the HealthSetu application. It supports multiple export formats, customizable templates, automated scheduling, and rich data visualizations, enabling health officials and administrators to make data-driven decisions for rural healthcare management.
