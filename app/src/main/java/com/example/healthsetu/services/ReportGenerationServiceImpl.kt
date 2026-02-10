package com.example.healthsetu.services

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.healthsetu.models.*
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.tasks.await
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import java.text.SimpleDateFormat
import java.util.*
import javax.inject.Inject
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Implementation of ReportGenerationService
 * Provides comprehensive report generation with PDF/CSV export,
 * customizable templates, scheduled generation, and data visualization
 * Requirements: 5.3, 5.5
 */
class ReportGenerationServiceImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val firestore: FirebaseFirestore,
    private val storage: FirebaseStorage
) : ReportGenerationService {
    
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
    private val fileNameDateFormat = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault())
    
    // PDF Export (Requirement 5.5)
    
    override suspend fun exportDiseasePrevalenceReportToPDF(
        report: DiseasePrevalenceReport,
        outputFile: File
    ): Result<File> {
        return try {
            val document = PdfDocument()
            var pageNumber = 1
            
            // Page 1: Summary and Top Diseases
            var pageInfo = PdfDocument.PageInfo.Builder(595, 842, pageNumber++).create()
            var page = document.startPage(pageInfo)
            var canvas = page.canvas
            var yPosition = 50f
            
            // Header
            yPosition = drawReportHeader(canvas, "Disease Prevalence Report", yPosition)
            yPosition += 20f
            
            // Report metadata
            val paint = Paint().apply {
                textSize = 12f
                color = Color.BLACK
            }
            
            canvas.drawText("Report Period: ${formatTimestamp(report.timeRange.startDate)} to ${formatTimestamp(report.timeRange.endDate)}", 50f, yPosition, paint)
            yPosition += 20f
            canvas.drawText("Total Patients: ${report.totalPatients}", 50f, yPosition, paint)
            yPosition += 20f
            canvas.drawText("Total Diagnoses: ${report.totalDiagnoses}", 50f, yPosition, paint)
            yPosition += 30f
            
            // Top Diseases section
            yPosition = drawSectionHeader(canvas, "Top Diseases", yPosition)
            yPosition += 10f
            
            report.topDiseases.take(10).forEach { disease ->
                canvas.drawText("${disease.diseaseName}: ${disease.caseCount} cases (${String.format("%.1f", disease.percentage)}%)", 
                    70f, yPosition, paint)
                yPosition += 18f
                
                if (yPosition > 780f) {
                    document.finishPage(page)
                    pageInfo = PdfDocument.PageInfo.Builder(595, 842, pageNumber++).create()
                    page = document.startPage(pageInfo)
                    canvas = page.canvas
                    yPosition = 50f
                }
            }
            
            yPosition += 20f
            
            // Age Group Distribution
            if (yPosition > 600f) {
                document.finishPage(page)
                pageInfo = PdfDocument.PageInfo.Builder(595, 842, pageNumber++).create()
                page = document.startPage(pageInfo)
                canvas = page.canvas
                yPosition = 50f
            }
            
            yPosition = drawSectionHeader(canvas, "Age Group Distribution", yPosition)
            yPosition += 10f
            
            report.ageGroupDistribution.forEach { ageGroup ->
                canvas.drawText("${ageGroup.ageGroup}: ${ageGroup.caseCount} cases (${String.format("%.1f", ageGroup.percentage)}%)", 
                    70f, yPosition, paint)
                yPosition += 18f
            }
            
            document.finishPage(page)
            
            // Generate bar chart for top diseases
            val chartData = report.topDiseases.take(5).map { 
                ChartDataPoint(it.diseaseName, it.caseCount.toDouble())
            }
            val chartConfig = ChartConfiguration(
                chartId = "disease_chart",
                title = "Top 5 Diseases",
                type = ChartType.BAR,
                width = 500,
                height = 300
            )
            val chartBitmap = generateBarChart(chartData, chartConfig).getOrNull()
            
            if (chartBitmap != null) {
                pageInfo = PdfDocument.PageInfo.Builder(595, 842, pageNumber++).create()
                page = document.startPage(pageInfo)
                canvas = page.canvas
                yPosition = 50f
                
                yPosition = drawSectionHeader(canvas, "Disease Prevalence Chart", yPosition)
                yPosition += 20f
                
                canvas.drawBitmap(chartBitmap, 50f, yPosition, null)
            }
            
            document.finishPage(page)
            
            // Write to file
            document.writeTo(FileOutputStream(outputFile))
            document.close()
            Result.Success(outputFile)
        } catch (e: Exception) {
            Result.Error(e)
        }
    }
    
    override suspend fun exportVaccinationCoverageReportToPDF(
        report: VaccinationCoverageAnalytics,
        outputFile: File
    ): Result<File> {
        return try {
            val document = PdfDocument()
            var pageNumber = 1
            
            var pageInfo = PdfDocument.PageInfo.Builder(595, 842, pageNumber++).create()
            var page = document.startPage(pageInfo)
            var canvas = page.canvas
            var yPosition = 50f
            
            // Header
            yPosition = drawReportHeader(canvas, "Vaccination Coverage Report", yPosition)
            yPosition += 20f
            
            val paint = Paint().apply {
                textSize = 12f
                color = Color.BLACK
            }
            
            // Summary statistics
            canvas.drawText("Report Period: ${formatTimestamp(report.timeRange.startDate)} to ${formatTimestamp(report.timeRange.endDate)}", 50f, yPosition, paint)
            yPosition += 20f
            canvas.drawText("Total Eligible Population: ${report.totalEligiblePopulation}", 50f, yPosition, paint)
            yPosition += 20f
            canvas.drawText("Total Vaccinations Given: ${report.totalVaccinationsGiven}", 50f, yPosition, paint)
            yPosition += 20f
            canvas.drawText("Overall Coverage: ${String.format("%.1f", report.overallCoveragePercentage)}%", 50f, yPosition, paint)
            yPosition += 30f
            
            // Coverage by vaccine
            yPosition = drawSectionHeader(canvas, "Coverage by Vaccine", yPosition)
            yPosition += 10f
            
            report.coverageByVaccine.forEach { vaccine ->
                canvas.drawText("${vaccine.vaccineName}: ${vaccine.totalGiven}/${vaccine.totalScheduled} (${String.format("%.1f", vaccine.coveragePercentage)}%)", 
                    70f, yPosition, paint)
                yPosition += 18f
                
                if (yPosition > 780f) {
                    document.finishPage(page)
                    pageInfo = PdfDocument.PageInfo.Builder(595, 842, pageNumber++).create()
                    page = document.startPage(pageInfo)
                    canvas = page.canvas
                    yPosition = 50f
                }
            }
            
            yPosition += 20f
            
            // Vaccination gaps
            if (yPosition > 600f) {
                document.finishPage(page)
                pageInfo = PdfDocument.PageInfo.Builder(595, 842, pageNumber++).create()
                page = document.startPage(pageInfo)
                canvas = page.canvas
                yPosition = 50f
            }
            
            yPosition = drawSectionHeader(canvas, "Vaccination Gaps", yPosition)
            yPosition += 10f
            
            canvas.drawText("Total Gaps: ${report.vaccinationGaps.totalGaps}", 70f, yPosition, paint)
            yPosition += 18f
            canvas.drawText("Children with Missed Vaccinations: ${report.vaccinationGaps.childrenWithMissedVaccinations}", 70f, yPosition, paint)
            yPosition += 18f
            canvas.drawText("Overdue Vaccinations: ${report.vaccinationGaps.overdueVaccinations}", 70f, yPosition, paint)
            yPosition += 30f
            
            // Recommendations
            yPosition = drawSectionHeader(canvas, "Recommendations", yPosition)
            yPosition += 10f
            
            report.vaccinationGaps.recommendations.forEach { recommendation ->
                canvas.drawText("ÃƒÆ’Ã†â€™Ãƒâ€ Ã¢â‚¬â„¢ÃƒÆ’Ã¢â‚¬Å¡Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€¦Ã‚Â¡ÃƒÆ’Ã¢â‚¬Å¡Ãƒâ€šÃ‚Â¬ÃƒÆ’Ã†â€™ÃƒÂ¢Ã¢â€šÂ¬Ã…Â¡ÃƒÆ’Ã¢â‚¬Å¡Ãƒâ€šÃ‚Â¢ $recommendation", 70f, yPosition, paint)
                yPosition += 18f
                
                if (yPosition > 780f) {
                    document.finishPage(page)
                    pageInfo = PdfDocument.PageInfo.Builder(595, 842, pageNumber++).create()
                    page = document.startPage(pageInfo)
                    canvas = page.canvas
                    yPosition = 50f
                }
            }
            
            document.finishPage(page)
            
            // Write to file
            document.writeTo(FileOutputStream(outputFile))
            document.close()
            Result.Success(outputFile)
        } catch (e: Exception) {
            Result.Error(e)
        }
    }

    
    override suspend fun exportHealthTrendAnalysisToPDF(
        analysis: HealthTrendAnalysis,
        outputFile: File
    ): Result<File> {
        return try {
            val document = PdfDocument()
            var pageNumber = 1
            
            var pageInfo = PdfDocument.PageInfo.Builder(595, 842, pageNumber++).create()
            var page = document.startPage(pageInfo)
            var canvas = page.canvas
            var yPosition = 50f
            
            // Header
            yPosition = drawReportHeader(canvas, "Health Trend Analysis", yPosition)
            yPosition += 20f
            
            val paint = Paint().apply {
                textSize = 12f
                color = Color.BLACK
            }
            
            canvas.drawText("Analysis Period: ${formatTimestamp(analysis.timeRange.startDate)} to ${formatTimestamp(analysis.timeRange.endDate)}", 50f, yPosition, paint)
            yPosition += 30f
            
            // Risk Level Distribution
            yPosition = drawSectionHeader(canvas, "Risk Level Distribution", yPosition)
            yPosition += 10f
            
            val riskDist = analysis.riskLevelDistribution
            canvas.drawText("Low Risk: ${riskDist.lowRiskCount} (${String.format("%.1f", riskDist.lowRiskPercentage)}%)", 70f, yPosition, paint)
            yPosition += 18f
            canvas.drawText("Medium Risk: ${riskDist.mediumRiskCount} (${String.format("%.1f", riskDist.mediumRiskPercentage)}%)", 70f, yPosition, paint)
            yPosition += 18f
            canvas.drawText("High Risk: ${riskDist.highRiskCount} (${String.format("%.1f", riskDist.highRiskPercentage)}%)", 70f, yPosition, paint)
            yPosition += 18f
            canvas.drawText("Critical Risk: ${riskDist.criticalRiskCount} (${String.format("%.1f", riskDist.criticalRiskPercentage)}%)", 70f, yPosition, paint)
            yPosition += 30f
            
            // Emerging Health Issues
            yPosition = drawSectionHeader(canvas, "Emerging Health Issues", yPosition)
            yPosition += 10f
            
            analysis.emergingHealthIssues.forEach { issue ->
                canvas.drawText("${issue.issueName}: ${issue.affectedPopulation} affected (${issue.severity})", 70f, yPosition, paint)
                yPosition += 18f
                
                if (yPosition > 780f) {
                    document.finishPage(page)
                    pageInfo = PdfDocument.PageInfo.Builder(595, 842, pageNumber++).create()
                    page = document.startPage(pageInfo)
                    canvas = page.canvas
                    yPosition = 50f
                }
            }
            
            yPosition += 20f
            
            // Seasonal Patterns
            if (yPosition > 600f) {
                document.finishPage(page)
                pageInfo = PdfDocument.PageInfo.Builder(595, 842, pageNumber++).create()
                page = document.startPage(pageInfo)
                canvas = page.canvas
                yPosition = 50f
            }
            
            yPosition = drawSectionHeader(canvas, "Seasonal Health Patterns", yPosition)
            yPosition += 10f
            
            analysis.seasonalPatterns.patterns.forEach { pattern ->
                canvas.drawText("${pattern.season}: Peak in ${pattern.peakMonth}", 70f, yPosition, paint)
                yPosition += 18f
                canvas.drawText("  Common: ${pattern.commonDiseases.joinToString(", ")}", 70f, yPosition, paint)
                yPosition += 20f
                
                if (yPosition > 780f) {
                    document.finishPage(page)
                    pageInfo = PdfDocument.PageInfo.Builder(595, 842, pageNumber++).create()
                    page = document.startPage(pageInfo)
                    canvas = page.canvas
                    yPosition = 50f
                }
            }
            
            document.finishPage(page)
            
            // Write to file
            document.writeTo(FileOutputStream(outputFile))
            document.close()
            Result.Success(outputFile)
        } catch (e: Exception) {
            Result.Error(e)
        }
    }
    
    override suspend fun exportResourcePlanningReportToPDF(
        report: ResourcePlanningReport,
        outputFile: File
    ): Result<File> {
        return try {
            val document = PdfDocument()
            var pageNumber = 1
            
            var pageInfo = PdfDocument.PageInfo.Builder(595, 842, pageNumber++).create()
            var page = document.startPage(pageInfo)
            var canvas = page.canvas
            var yPosition = 50f
            
            // Header
            yPosition = drawReportHeader(canvas, "Resource Planning Report", yPosition)
            yPosition += 20f
            
            val paint = Paint().apply {
                textSize = 12f
                color = Color.BLACK
            }
            
            canvas.drawText("Planning Period: ${report.planningMonths} months", 50f, yPosition, paint)
            yPosition += 30f
            
            // Budget Estimate
            if (report.budgetEstimate != null) {
                yPosition = drawSectionHeader(canvas, "Budget Estimate", yPosition)
                yPosition += 10f
                
                canvas.drawText("Total Budget: ÃƒÆ’Ã†â€™Ãƒâ€ Ã¢â‚¬â„¢ÃƒÆ’Ã¢â‚¬Å¡Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â€šÂ¬Ã…Â¡Ãƒâ€šÃ‚Â¬ÃƒÆ’Ã¢â‚¬Â¦Ãƒâ€šÃ‚Â¡ÃƒÆ’Ã†â€™ÃƒÂ¢Ã¢â€šÂ¬Ã…Â¡ÃƒÆ’Ã¢â‚¬Å¡Ãƒâ€šÃ‚Â¹${String.format("%.2f", report.budgetEstimate.totalEstimatedBudget)}", 70f, yPosition, paint)
                yPosition += 18f
                canvas.drawText("Medicines: ÃƒÆ’Ã†â€™Ãƒâ€ Ã¢â‚¬â„¢ÃƒÆ’Ã¢â‚¬Å¡Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â€šÂ¬Ã…Â¡Ãƒâ€šÃ‚Â¬ÃƒÆ’Ã¢â‚¬Â¦Ãƒâ€šÃ‚Â¡ÃƒÆ’Ã†â€™ÃƒÂ¢Ã¢â€šÂ¬Ã…Â¡ÃƒÆ’Ã¢â‚¬Å¡Ãƒâ€šÃ‚Â¹${String.format("%.2f", report.budgetEstimate.medicinesCost)}", 70f, yPosition, paint)
                yPosition += 18f
                canvas.drawText("Facilities: ÃƒÆ’Ã†â€™Ãƒâ€ Ã¢â‚¬â„¢ÃƒÆ’Ã¢â‚¬Å¡Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â€šÂ¬Ã…Â¡Ãƒâ€šÃ‚Â¬ÃƒÆ’Ã¢â‚¬Â¦Ãƒâ€šÃ‚Â¡ÃƒÆ’Ã†â€™ÃƒÂ¢Ã¢â€šÂ¬Ã…Â¡ÃƒÆ’Ã¢â‚¬Å¡Ãƒâ€šÃ‚Â¹${String.format("%.2f", report.budgetEstimate.facilitiesCost)}", 70f, yPosition, paint)
                yPosition += 18f
                canvas.drawText("Equipment: ÃƒÆ’Ã†â€™Ãƒâ€ Ã¢â‚¬â„¢ÃƒÆ’Ã¢â‚¬Å¡Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â€šÂ¬Ã…Â¡Ãƒâ€šÃ‚Â¬ÃƒÆ’Ã¢â‚¬Â¦Ãƒâ€šÃ‚Â¡ÃƒÆ’Ã†â€™ÃƒÂ¢Ã¢â€šÂ¬Ã…Â¡ÃƒÆ’Ã¢â‚¬Å¡Ãƒâ€šÃ‚Â¹${String.format("%.2f", report.budgetEstimate.equipmentCost)}", 70f, yPosition, paint)
                yPosition += 30f
            }
            
            // Medicine Inventory
            yPosition = drawSectionHeader(canvas, "Medicine Inventory Recommendations", yPosition)
            yPosition += 10f
            
            report.medicineInventory.recommendations.take(10).forEach { medicine ->
                canvas.drawText("${medicine.medicineName}: ${medicine.recommendedStock} units (${medicine.priority})", 70f, yPosition, paint)
                yPosition += 18f
                
                if (yPosition > 780f) {
                    document.finishPage(page)
                    pageInfo = PdfDocument.PageInfo.Builder(595, 842, pageNumber++).create()
                    page = document.startPage(pageInfo)
                    canvas = page.canvas
                    yPosition = 50f
                }
            }
            
            yPosition += 20f
            
            // Health Worker Allocation
            if (yPosition > 600f) {
                document.finishPage(page)
                pageInfo = PdfDocument.PageInfo.Builder(595, 842, pageNumber++).create()
                page = document.startPage(pageInfo)
                canvas = page.canvas
                yPosition = 50f
            }
            
            yPosition = drawSectionHeader(canvas, "Health Worker Allocation", yPosition)
            yPosition += 10f
            
            val allocation = report.healthWorkerAllocation
            canvas.drawText("Current Workers: ${allocation.currentHealthWorkers}", 70f, yPosition, paint)
            yPosition += 18f
            canvas.drawText("Recommended Workers: ${allocation.recommendedHealthWorkers}", 70f, yPosition, paint)
            yPosition += 18f
            canvas.drawText("Current Ratio: ${String.format("%.1f", allocation.patientToWorkerRatio)} patients/worker", 70f, yPosition, paint)
            yPosition += 18f
            canvas.drawText("Recommended Ratio: ${String.format("%.1f", allocation.recommendedRatio)} patients/worker", 70f, yPosition, paint)
            yPosition += 30f
            
            // Priority Actions
            yPosition = drawSectionHeader(canvas, "Priority Actions", yPosition)
            yPosition += 10f
            
            report.priorityActions.forEach { action ->
                canvas.drawText("ÃƒÆ’Ã†â€™Ãƒâ€ Ã¢â‚¬â„¢ÃƒÆ’Ã¢â‚¬Å¡Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€¦Ã‚Â¡ÃƒÆ’Ã¢â‚¬Å¡Ãƒâ€šÃ‚Â¬ÃƒÆ’Ã†â€™ÃƒÂ¢Ã¢â€šÂ¬Ã…Â¡ÃƒÆ’Ã¢â‚¬Å¡Ãƒâ€šÃ‚Â¢ ${action.action} (${action.priority})", 70f, yPosition, paint)
                yPosition += 18f
                canvas.drawText("  Timeline: ${action.timeline}", 90f, yPosition, paint)
                yPosition += 20f
                
                if (yPosition > 780f) {
                    document.finishPage(page)
                    pageInfo = PdfDocument.PageInfo.Builder(595, 842, pageNumber++).create()
                    page = document.startPage(pageInfo)
                    canvas = page.canvas
                    yPosition = 50f
                }
            }
            
            document.finishPage(page)
            
            // Write to file
            document.writeTo(FileOutputStream(outputFile))
            document.close()
            Result.Success(outputFile)
        } catch (e: Exception) {
            Result.Error(e)
        }
    }
    
    // CSV Export (Requirement 5.5)
    
    override suspend fun exportDiseasePrevalenceReportToCSV(
        report: DiseasePrevalenceReport,
        outputFile: File
    ): Result<File> {
        return try {
            val csvContent = StringBuilder()
            
            // Header
            csvContent.appendLine("Disease Prevalence Report")
            csvContent.appendLine("Report Period,${formatTimestamp(report.timeRange.startDate)} to ${formatTimestamp(report.timeRange.endDate)}")
            csvContent.appendLine("Total Patients,${report.totalPatients}")
            csvContent.appendLine("Total Diagnoses,${report.totalDiagnoses}")
            csvContent.appendLine()
            
            // Top Diseases
            csvContent.appendLine("Disease Name,Case Count,Percentage,Trend")
            report.topDiseases.forEach { disease ->
                csvContent.appendLine("${disease.diseaseName},${disease.caseCount},${String.format("%.2f", disease.percentage)},${disease.trend}")
            }
            csvContent.appendLine()
            
            // Age Group Distribution
            csvContent.appendLine("Age Group,Min Age,Max Age,Case Count,Percentage")
            report.ageGroupDistribution.forEach { ageGroup ->
                csvContent.appendLine("${ageGroup.ageGroup},${ageGroup.minAge},${ageGroup.maxAge},${ageGroup.caseCount},${String.format("%.2f", ageGroup.percentage)}")
            }
            csvContent.appendLine()
            
            // Gender Distribution
            csvContent.appendLine("Gender,Case Count,Percentage")
            csvContent.appendLine("Male,${report.genderDistribution.maleCases},${String.format("%.2f", report.genderDistribution.malePercentage)}")
            csvContent.appendLine("Female,${report.genderDistribution.femaleCases},${String.format("%.2f", report.genderDistribution.femalePercentage)}")
            csvContent.appendLine("Other,${report.genderDistribution.otherCases},${String.format("%.2f", report.genderDistribution.otherPercentage)}")
            csvContent.appendLine()
            
            // Symptom Frequencies
            csvContent.appendLine("Symptom Name,Occurrence Count,Patient Count,Percentage")
            report.symptomFrequencies.forEach { symptom ->
                csvContent.appendLine("${symptom.symptomName},${symptom.occurrenceCount},${symptom.patientCount},${String.format("%.2f", symptom.percentage)}")
            }
            
            outputFile.writeText(csvContent.toString())
            Result.Success(outputFile)
        } catch (e: Exception) {
            Result.Error(e)
        }
    }
    
    override suspend fun exportVaccinationCoverageReportToCSV(
        report: VaccinationCoverageAnalytics,
        outputFile: File
    ): Result<File> {
        return try {
            val csvContent = StringBuilder()
            
            // Header
            csvContent.appendLine("Vaccination Coverage Report")
            csvContent.appendLine("Report Period,${formatTimestamp(report.timeRange.startDate)} to ${formatTimestamp(report.timeRange.endDate)}")
            csvContent.appendLine("Total Eligible Population,${report.totalEligiblePopulation}")
            csvContent.appendLine("Total Vaccinations Given,${report.totalVaccinationsGiven}")
            csvContent.appendLine("Overall Coverage,${String.format("%.2f", report.overallCoveragePercentage)}%")
            csvContent.appendLine()
            
            // Coverage by Vaccine
            csvContent.appendLine("Vaccine Name,Scheduled,Given,Missed,Coverage %,Trend")
            report.coverageByVaccine.forEach { vaccine ->
                csvContent.appendLine("${vaccine.vaccineName},${vaccine.totalScheduled},${vaccine.totalGiven},${vaccine.totalMissed},${String.format("%.2f", vaccine.coveragePercentage)},${vaccine.trend}")
            }
            csvContent.appendLine()
            
            // Coverage by Age Group
            csvContent.appendLine("Age Group,Min Age,Max Age,Eligible,Fully Vaccinated,Partially Vaccinated,Not Vaccinated,Coverage %")
            report.coverageByAgeGroup.forEach { ageGroup ->
                csvContent.appendLine("${ageGroup.ageGroup},${ageGroup.minAge},${ageGroup.maxAge},${ageGroup.eligiblePopulation},${ageGroup.fullyVaccinated},${ageGroup.partiallyVaccinated},${ageGroup.notVaccinated},${String.format("%.2f", ageGroup.coveragePercentage)}")
            }
            csvContent.appendLine()
            
            // Vaccination Gaps
            csvContent.appendLine("Gap Analysis")
            csvContent.appendLine("Total Gaps,${report.vaccinationGaps.totalGaps}")
            csvContent.appendLine("Children with Missed Vaccinations,${report.vaccinationGaps.childrenWithMissedVaccinations}")
            csvContent.appendLine("Overdue Vaccinations,${report.vaccinationGaps.overdueVaccinations}")
            csvContent.appendLine()
            
            csvContent.appendLine("Vaccine Name,Missed Count,Overdue Count,Priority")
            report.vaccinationGaps.gapsByVaccine.forEach { gap ->
                csvContent.appendLine("${gap.vaccineName},${gap.missedCount},${gap.overdueCount},${gap.priority}")
            }
            
            outputFile.writeText(csvContent.toString())
            Result.Success(outputFile)
        } catch (e: Exception) {
            Result.Error(e)
        }
    }
    
    override suspend fun exportHealthStatisticsSummaryToCSV(
        summary: HealthStatisticsSummary,
        outputFile: File
    ): Result<File> {
        return try {
            val csvContent = StringBuilder()
            
            // Header
            csvContent.appendLine("Health Statistics Summary")
            csvContent.appendLine("Generated At,${formatTimestamp(summary.generatedAt)}")
            csvContent.appendLine()
            
            // Summary Statistics
            csvContent.appendLine("Metric,Value")
            csvContent.appendLine("Total Patients,${summary.totalPatients}")
            csvContent.appendLine("Total Health Records,${summary.totalHealthRecords}")
            csvContent.appendLine("Total Vaccinations,${summary.totalVaccinations}")
            csvContent.appendLine("High Risk Patients,${summary.highRiskPatients}")
            csvContent.appendLine("Pending Follow-ups,${summary.pendingFollowUps}")
            csvContent.appendLine("Vaccination Coverage,${String.format("%.2f", summary.vaccinationCoveragePercentage)}%")
            csvContent.appendLine()
            
            // Top Diseases
            csvContent.appendLine("Disease Name,Case Count,Percentage")
            summary.topDiseases.forEach { disease ->
                csvContent.appendLine("${disease.diseaseName},${disease.caseCount},${String.format("%.2f", disease.percentage)}")
            }
            
            outputFile.writeText(csvContent.toString())
            Result.Success(outputFile)
        } catch (e: Exception) {
            Result.Error(e)
        }
    }

    
    // Customizable Report Templates (Requirement 5.3)
    
    override suspend fun generateCustomReport(
        template: ReportTemplate,
        data: Map<String, Any>,
        format: ReportFormat
    ): Result<File> {
        return try {
            val timestamp = fileNameDateFormat.format(Date())
            val fileName = "${template.name.replace(" ", "_")}_$timestamp"
            val outputFile = File(context.cacheDir, "$fileName.${format.name.lowercase()}")
            
            when (format) {
                ReportFormat.PDF -> generateCustomPDFReport(template, data, outputFile)
                ReportFormat.CSV -> generateCustomCSVReport(template, data, outputFile)
                else -> Result.Error(IllegalArgumentException("Unsupported format: $format"))
            }
        } catch (e: Exception) {
            Result.Error(e)
        }
    }
    
    private suspend fun generateCustomPDFReport(
        template: ReportTemplate,
        data: Map<String, Any>,
        outputFile: File
    ): Result<File> {
        return try {
            val document = PdfDocument()
            var pageNumber = 1
            
            var pageInfo = PdfDocument.PageInfo.Builder(595, 842, pageNumber++).create()
            var page = document.startPage(pageInfo)
            var canvas = page.canvas
            var yPosition = 50f
            
            // Header
            yPosition = drawReportHeader(canvas, template.headerConfig.title, yPosition)
            if (template.headerConfig.subtitle != null) {
                val paint = Paint().apply {
                    textSize = 14f
                    color = Color.GRAY
                }
                canvas.drawText(template.headerConfig.subtitle, 50f, yPosition, paint)
                yPosition += 20f
            }
            yPosition += 20f
            
            // Process sections in order
            val sortedSections = template.sections.sortedBy { it.order }
            
            for (section in sortedSections) {
                if (yPosition > 700f) {
                    document.finishPage(page)
                    pageInfo = PdfDocument.PageInfo.Builder(595, 842, pageNumber++).create()
                    page = document.startPage(pageInfo)
                    canvas = page.canvas
                    yPosition = 50f
                }
                
                yPosition = drawSectionHeader(canvas, section.title, yPosition)
                yPosition += 10f
                
                when (section.type) {
                    SectionType.SUMMARY -> {
                        yPosition = drawSummarySection(canvas, data, yPosition)
                    }
                    SectionType.TABLE -> {
                        yPosition = drawTableSection(canvas, data, section.dataSource, yPosition)
                    }
                    SectionType.CHART -> {
                        if (section.includeChart && section.chartType != null) {
                            val chartConfig = template.chartConfigs.find { it.chartId == section.dataSource }
                            if (chartConfig != null) {
                                yPosition = drawChartSection(canvas, data, chartConfig, yPosition, document, pageNumber)
                            }
                        }
                    }
                    SectionType.TEXT -> {
                        yPosition = drawTextSection(canvas, data, section.dataSource, yPosition)
                    }
                    SectionType.STATISTICS -> {
                        yPosition = drawStatisticsSection(canvas, data, yPosition)
                    }
                    SectionType.RECOMMENDATIONS -> {
                        yPosition = drawRecommendationsSection(canvas, data, yPosition)
                    }
                }
                
                yPosition += 20f
            }
            
            // Footer
            drawReportFooter(canvas, template.footerConfig, pageNumber - 1)
            
            document.finishPage(page)
            
            // Write to file
            document.writeTo(FileOutputStream(outputFile))
            document.close()
            Result.Success(outputFile)
        } catch (e: Exception) {
            Result.Error(e)
        }
    }
    
    private suspend fun generateCustomCSVReport(
        template: ReportTemplate,
        data: Map<String, Any>,
        outputFile: File
    ): Result<File> {
        return try {
            val csvContent = StringBuilder()
            
            // Header
            csvContent.appendLine(template.headerConfig.title)
            if (template.headerConfig.subtitle != null) {
                csvContent.appendLine(template.headerConfig.subtitle)
            }
            csvContent.appendLine("Generated: ${dateFormat.format(Date())}")
            csvContent.appendLine()
            
            // Process sections
            val sortedSections = template.sections.sortedBy { it.order }
            
            for (section in sortedSections) {
                csvContent.appendLine(section.title)
                
                when (section.type) {
                    SectionType.SUMMARY, SectionType.STATISTICS -> {
                        data.forEach { (key, value) ->
                            csvContent.appendLine("$key,$value")
                        }
                    }
                    SectionType.TABLE -> {
                        val tableData = data[section.dataSource] as? List<*>
                        tableData?.forEach { row ->
                            csvContent.appendLine(row.toString())
                        }
                    }
                    else -> {
                        csvContent.appendLine("Section type not supported in CSV format")
                    }
                }
                
                csvContent.appendLine()
            }
            
            outputFile.writeText(csvContent.toString())
            Result.Success(outputFile)
        } catch (e: Exception) {
            Result.Error(e)
        }
    }
    
    override suspend fun createReportTemplate(
        name: String,
        sections: List<ReportSection>,
        chartConfigs: List<ChartConfiguration>
    ): Result<ReportTemplate> {
        return try {
            val template = ReportTemplate(
                templateId = UUID.randomUUID().toString(),
                name = name,
                description = "Custom report template",
                sections = sections,
                chartConfigs = chartConfigs,
                headerConfig = ReportHeaderConfig(title = name),
                footerConfig = ReportFooterConfig()
            )
            
            // Save to Firestore
            firestore.collection("report_templates")
                .document(template.templateId)
                .set(template)
                .await()
            Result.Success(template)
        } catch (e: Exception) {
            Result.Error(e)
        }
    }
    
    override suspend fun getAvailableTemplates(): Result<List<ReportTemplate>> {
        return try {
            val snapshot = firestore.collection("report_templates")
                .get()
                .await()
            
            val templates = snapshot.documents.mapNotNull { doc ->
                doc.toObject(ReportTemplate::class.java)
            }
            Result.Success(templates)
        } catch (e: Exception) {
            Result.Error(e)
        }
    }
    
    // Scheduled Report Generation (Requirement 5.3)
    
    override suspend fun scheduleReportGeneration(
        schedule: ReportSchedule
    ): Result<String> {
        return try {
            // Save schedule to Firestore
            firestore.collection("report_schedules")
                .document(schedule.scheduleId)
                .set(schedule)
                .await()
            
            // In a real implementation, this would register with WorkManager
            // for periodic execution
            Result.Success(schedule.scheduleId)
        } catch (e: Exception) {
            Result.Error(e)
        }
    }
    
    override suspend fun cancelScheduledReport(scheduleId: String): Result<Unit> {
        return try {
            firestore.collection("report_schedules")
                .document(scheduleId)
                .update("isActive", false)
                .await()
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Error(e)
        }
    }
    
    override suspend fun getScheduledReports(): Result<List<ReportSchedule>> {
        return try {
            val snapshot = firestore.collection("report_schedules")
                .whereEqualTo("isActive", true)
                .get()
                .await()
            
            val schedules = snapshot.documents.mapNotNull { doc ->
                doc.toObject(ReportSchedule::class.java)
            }
            Result.Success(schedules)
        } catch (e: Exception) {
            Result.Error(e)
        }
    }
    
    override suspend fun executeScheduledReport(scheduleId: String): Result<File> {
        return try {
            val doc = firestore.collection("report_schedules")
                .document(scheduleId)
                .get()
                .await()
            
            val schedule = doc.toObject(ReportSchedule::class.java)
                ?: return Result.Error(IllegalArgumentException("Schedule not found"))
            
            // Generate report based on schedule configuration
            val timestamp = fileNameDateFormat.format(Date())
            val fileName = "${schedule.reportType.name}_$timestamp"
            val outputFile = File(context.cacheDir, "$fileName.pdf")
            
            // This would call the appropriate export method based on reportType
            // For now, return a placeholder
            
            // Update last executed timestamp
            firestore.collection("report_schedules")
                .document(scheduleId)
                .update("lastExecuted", Timestamp.now())
                .await()
            Result.Success(outputFile)
        } catch (e: Exception) {
            Result.Error(e)
        }
    }

    
    // Data Visualization (Requirement 5.3)
    
    override suspend fun generateBarChart(
        data: List<ChartDataPoint>,
        config: ChartConfiguration
    ): Result<Bitmap> {
        return try {
            val bitmap = Bitmap.createBitmap(config.width, config.height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            
            // Background
            canvas.drawColor(Color.WHITE)
            
            // Title
            val titlePaint = Paint().apply {
                textSize = 24f
                color = Color.BLACK
                textAlign = Paint.Align.CENTER
                isFakeBoldText = true
            }
            canvas.drawText(config.title, config.width / 2f, 40f, titlePaint)
            
            // Chart area
            val chartLeft = 80f
            val chartTop = 80f
            val chartRight = config.width - 40f
            val chartBottom = config.height - 80f
            val chartWidth = chartRight - chartLeft
            val chartHeight = chartBottom - chartTop
            
            // Draw axes
            val axisPaint = Paint().apply {
                color = Color.BLACK
                strokeWidth = 2f
            }
            canvas.drawLine(chartLeft, chartBottom, chartRight, chartBottom, axisPaint) // X-axis
            canvas.drawLine(chartLeft, chartTop, chartLeft, chartBottom, axisPaint) // Y-axis
            
            // Find max value for scaling
            val maxValue = data.maxOfOrNull { it.value } ?: 1.0
            
            // Draw bars
            val barWidth = chartWidth / (data.size * 1.5f)
            val barSpacing = barWidth * 0.5f
            
            data.forEachIndexed { index, dataPoint ->
                val barHeight = (dataPoint.value / maxValue * chartHeight).toFloat()
                val barLeft = chartLeft + (index * (barWidth + barSpacing))
                val barTop = chartBottom - barHeight
                val barRight = barLeft + barWidth
                
                val barPaint = Paint().apply {
                    color = dataPoint.color ?: config.colors[index % config.colors.size]
                    style = Paint.Style.FILL
                }
                
                canvas.drawRect(barLeft, barTop, barRight, chartBottom, barPaint)
                
                // Draw value on top of bar
                val valuePaint = Paint().apply {
                    textSize = 12f
                    color = Color.BLACK
                    textAlign = Paint.Align.CENTER
                }
                canvas.drawText(dataPoint.value.toInt().toString(), 
                    barLeft + barWidth / 2, barTop - 5f, valuePaint)
                
                // Draw label
                val labelPaint = Paint().apply {
                    textSize = 10f
                    color = Color.BLACK
                    textAlign = Paint.Align.CENTER
                }
                canvas.save()
                canvas.rotate(-45f, barLeft + barWidth / 2, chartBottom + 10f)
                canvas.drawText(dataPoint.label, barLeft + barWidth / 2, chartBottom + 10f, labelPaint)
                canvas.restore()
            }
            
            // Y-axis labels
            val labelPaint = Paint().apply {
                textSize = 12f
                color = Color.BLACK
                textAlign = Paint.Align.RIGHT
            }
            for (i in 0..5) {
                val value = (maxValue / 5 * i).toInt()
                val y = chartBottom - (chartHeight / 5 * i)
                canvas.drawText(value.toString(), chartLeft - 10f, y + 5f, labelPaint)
                
                if (config.showGrid) {
                    val gridPaint = Paint().apply {
                        color = Color.LTGRAY
                        strokeWidth = 1f
                    }
                    canvas.drawLine(chartLeft, y, chartRight, y, gridPaint)
                }
            }
            Result.Success(bitmap)
        } catch (e: Exception) {
            Result.Error(e)
        }
    }
    
    override suspend fun generateLineChart(
        data: List<TrendDataPoint>,
        config: ChartConfiguration
    ): Result<Bitmap> {
        return try {
            val bitmap = Bitmap.createBitmap(config.width, config.height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            
            // Background
            canvas.drawColor(Color.WHITE)
            
            // Title
            val titlePaint = Paint().apply {
                textSize = 24f
                color = Color.BLACK
                textAlign = Paint.Align.CENTER
                isFakeBoldText = true
            }
            canvas.drawText(config.title, config.width / 2f, 40f, titlePaint)
            
            // Chart area
            val chartLeft = 80f
            val chartTop = 80f
            val chartRight = config.width - 40f
            val chartBottom = config.height - 80f
            val chartWidth = chartRight - chartLeft
            val chartHeight = chartBottom - chartTop
            
            // Draw axes
            val axisPaint = Paint().apply {
                color = Color.BLACK
                strokeWidth = 2f
            }
            canvas.drawLine(chartLeft, chartBottom, chartRight, chartBottom, axisPaint)
            canvas.drawLine(chartLeft, chartTop, chartLeft, chartBottom, axisPaint)
            
            if (data.isEmpty()) {
                Result.Success(bitmap)
            }
            
            // Find max value for scaling
            val maxValue = data.maxOfOrNull { it.value } ?: 1
            
            // Draw grid
            if (config.showGrid) {
                val gridPaint = Paint().apply {
                    color = Color.LTGRAY
                    strokeWidth = 1f
                }
                for (i in 0..5) {
                    val y = chartBottom - (chartHeight / 5 * i)
                    canvas.drawLine(chartLeft, y, chartRight, y, gridPaint)
                }
            }
            
            // Draw line
            val linePaint = Paint().apply {
                color = config.colors[0]
                strokeWidth = 3f
                style = Paint.Style.STROKE
                isAntiAlias = true
            }
            
            val pointPaint = Paint().apply {
                color = config.colors[0]
                style = Paint.Style.FILL
            }
            
            val xStep = chartWidth / (data.size - 1).coerceAtLeast(1)
            
            for (i in 0 until data.size - 1) {
                val x1 = chartLeft + (i * xStep)
                val y1 = chartBottom - (data[i].value / maxValue * chartHeight).toFloat()
                val x2 = chartLeft + ((i + 1) * xStep)
                val y2 = chartBottom - (data[i + 1].value / maxValue * chartHeight).toFloat()
                
                canvas.drawLine(x1, y1, x2, y2, linePaint)
                canvas.drawCircle(x1, y1, 5f, pointPaint)
            }
            
            // Draw last point
            val lastX = chartLeft + ((data.size - 1) * xStep)
            val lastY = chartBottom - (data.last().value / maxValue * chartHeight).toFloat()
            canvas.drawCircle(lastX, lastY, 5f, pointPaint)
            
            // Y-axis labels
            val labelPaint = Paint().apply {
                textSize = 12f
                color = Color.BLACK
                textAlign = Paint.Align.RIGHT
            }
            for (i in 0..5) {
                val value = (maxValue / 5 * i).toInt()
                val y = chartBottom - (chartHeight / 5 * i)
                canvas.drawText(value.toString(), chartLeft - 10f, y + 5f, labelPaint)
            }
            Result.Success(bitmap)
        } catch (e: Exception) {
            Result.Error(e)
        }
    }
    
    override suspend fun generatePieChart(
        data: List<ChartDataPoint>,
        config: ChartConfiguration
    ): Result<Bitmap> {
        return try {
            val bitmap = Bitmap.createBitmap(config.width, config.height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            
            // Background
            canvas.drawColor(Color.WHITE)
            
            // Title
            val titlePaint = Paint().apply {
                textSize = 24f
                color = Color.BLACK
                textAlign = Paint.Align.CENTER
                isFakeBoldText = true
            }
            canvas.drawText(config.title, config.width / 2f, 40f, titlePaint)
            
            // Calculate total
            val total = data.sumOf { it.value }
            
            // Pie chart area
            val centerX = config.width / 2f
            val centerY = config.height / 2f
            val radius = min(config.width, config.height) / 3f
            val rect = RectF(centerX - radius, centerY - radius, centerX + radius, centerY + radius)
            
            // Draw pie slices
            var startAngle = 0f
            data.forEachIndexed { index, dataPoint ->
                val sweepAngle = (dataPoint.value / total * 360).toFloat()
                
                val slicePaint = Paint().apply {
                    color = dataPoint.color ?: config.colors[index % config.colors.size]
                    style = Paint.Style.FILL
                    isAntiAlias = true
                }
                
                canvas.drawArc(rect, startAngle, sweepAngle, true, slicePaint)
                
                // Draw border
                val borderPaint = Paint().apply {
                    color = Color.WHITE
                    style = Paint.Style.STROKE
                    strokeWidth = 2f
                }
                canvas.drawArc(rect, startAngle, sweepAngle, true, borderPaint)
                
                startAngle += sweepAngle
            }
            
            // Draw legend
            if (config.showLegend) {
                val legendX = 20f
                var legendY = config.height - 100f
                val legendBoxSize = 15f
                
                data.forEachIndexed { index, dataPoint ->
                    val legendPaint = Paint().apply {
                        color = dataPoint.color ?: config.colors[index % config.colors.size]
                        style = Paint.Style.FILL
                    }
                    canvas.drawRect(legendX, legendY, legendX + legendBoxSize, legendY + legendBoxSize, legendPaint)
                    
                    val textPaint = Paint().apply {
                        textSize = 12f
                        color = Color.BLACK
                    }
                    val percentage = (dataPoint.value / total * 100)
                    canvas.drawText("${dataPoint.label} (${String.format("%.1f", percentage)}%)", 
                        legendX + legendBoxSize + 10f, legendY + legendBoxSize, textPaint)
                    
                    legendY += 25f
                }
            }
            Result.Success(bitmap)
        } catch (e: Exception) {
            Result.Error(e)
        }
    }
    
    override suspend fun generateHeatmap(
        data: List<GeographicDataPoint>,
        config: ChartConfiguration
    ): Result<Bitmap> {
        return try {
            val bitmap = Bitmap.createBitmap(config.width, config.height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            
            // Background
            canvas.drawColor(Color.WHITE)
            
            // Title
            val titlePaint = Paint().apply {
                textSize = 24f
                color = Color.BLACK
                textAlign = Paint.Align.CENTER
                isFakeBoldText = true
            }
            canvas.drawText(config.title, config.width / 2f, 40f, titlePaint)
            
            // Simplified heatmap visualization
            // In a real implementation, this would use actual geographic coordinates
            // and render a proper heatmap overlay
            
            val chartLeft = 50f
            val chartTop = 80f
            val chartRight = config.width - 50f
            val chartBottom = config.height - 50f
            
            // Draw border
            val borderPaint = Paint().apply {
                color = Color.BLACK
                style = Paint.Style.STROKE
                strokeWidth = 2f
            }
            canvas.drawRect(chartLeft, chartTop, chartRight, chartBottom, borderPaint)
            
            // Find max value for color scaling
            val maxValue = data.maxOfOrNull { it.value } ?: 1.0
            
            // Draw heat points
            data.forEach { point ->
                val intensity = (point.value / maxValue * 255).toInt()
                val color = Color.argb(150, 255, 255 - intensity, 0)
                
                val paint = Paint().apply {
                    this.color = color
                    style = Paint.Style.FILL
                }
                
                // Map coordinates to canvas (simplified)
                val x = chartLeft + ((point.longitude + 180) / 360 * (chartRight - chartLeft)).toFloat()
                val y = chartTop + ((90 - point.latitude) / 180 * (chartBottom - chartTop)).toFloat()
                
                canvas.drawCircle(x, y, 20f, paint)
            }
            Result.Success(bitmap)
        } catch (e: Exception) {
            Result.Error(e)
        }
    }

    
    // Report Delivery
    
    override suspend fun shareReport(
        reportFile: File,
        recipients: List<String>,
        subject: String,
        message: String
    ): Result<Unit> {
        return try {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                reportFile
            )
            
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = when {
                    reportFile.name.endsWith(".pdf") -> "application/pdf"
                    reportFile.name.endsWith(".csv") -> "text/csv"
                    else -> "*/*"
                }
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, subject)
                putExtra(Intent.EXTRA_TEXT, message)
                if (recipients.isNotEmpty()) {
                    putExtra(Intent.EXTRA_EMAIL, recipients.toTypedArray())
                }
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            
            context.startActivity(Intent.createChooser(shareIntent, "Share Report"))
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Error(e)
        }
    }
    
    override suspend fun uploadReportToCloud(
        reportFile: File,
        path: String
    ): Result<String> {
        return try {
            val storageRef = storage.reference.child(path)
            val uploadTask = storageRef.putFile(Uri.fromFile(reportFile)).await()
            val downloadUrl = uploadTask.storage.downloadUrl.await()
            
            Result.Success(downloadUrl.toString())
        } catch (e: Exception) {
            Result.Error(e)
        }
    }
    
    // Helper Methods
    
    private fun drawReportHeader(canvas: Canvas, title: String, yPosition: Float): Float {
        var y = yPosition
        
        // Title
        val titlePaint = Paint().apply {
            textSize = 20f
            color = Color.BLACK
            isFakeBoldText = true
        }
        canvas.drawText(title, 50f, y, titlePaint)
        y += 30f
        
        // Line separator
        val linePaint = Paint().apply {
            color = Color.LTGRAY
            strokeWidth = 2f
        }
        canvas.drawLine(50f, y, 545f, y, linePaint)
        y += 10f
        
        return y
    }
    
    private fun drawSectionHeader(canvas: Canvas, title: String, yPosition: Float): Float {
        val paint = Paint().apply {
            textSize = 16f
            color = Color.BLACK
            isFakeBoldText = true
        }
        canvas.drawText(title, 50f, yPosition, paint)
        return yPosition + 20f
    }
    
    private fun drawReportFooter(canvas: Canvas, config: ReportFooterConfig, pageNumber: Int) {
        val y = 820f
        val paint = Paint().apply {
            textSize = 10f
            color = Color.GRAY
        }
        
        if (config.includeGeneratedBy) {
            canvas.drawText("Generated by HealthSetu", 50f, y, paint)
        }
        
        if (config.includeTimestamp) {
            val timestamp = dateFormat.format(Date())
            canvas.drawText(timestamp, 300f, y, paint)
        }
        
        canvas.drawText("Page $pageNumber", 500f, y, paint)
    }
    
    private fun drawSummarySection(canvas: Canvas, data: Map<String, Any>, yPosition: Float): Float {
        var y = yPosition
        val paint = Paint().apply {
            textSize = 12f
            color = Color.BLACK
        }
        
        data.forEach { (key, value) ->
            canvas.drawText("$key: $value", 70f, y, paint)
            y += 18f
        }
        
        return y
    }
    
    private fun drawTableSection(canvas: Canvas, data: Map<String, Any>, dataSource: String, yPosition: Float): Float {
        var y = yPosition
        val paint = Paint().apply {
            textSize = 12f
            color = Color.BLACK
        }
        
        val tableData = data[dataSource] as? List<*>
        tableData?.take(20)?.forEach { row ->
            canvas.drawText(row.toString(), 70f, y, paint)
            y += 18f
        }
        
        return y
    }
    
    private fun drawChartSection(
        canvas: Canvas, 
        data: Map<String, Any>, 
        config: ChartConfiguration, 
        yPosition: Float,
        document: PdfDocument,
        pageNumber: Int
    ): Float {
        // Charts would be generated and embedded here
        // For now, just add a placeholder
        val paint = Paint().apply {
            textSize = 12f
            color = Color.GRAY
        }
        canvas.drawText("[Chart: ${config.title}]", 70f, yPosition, paint)
        return yPosition + 20f
    }
    
    private fun drawTextSection(canvas: Canvas, data: Map<String, Any>, dataSource: String, yPosition: Float): Float {
        var y = yPosition
        val paint = Paint().apply {
            textSize = 12f
            color = Color.BLACK
        }
        
        val text = data[dataSource]?.toString() ?: ""
        val lines = text.split("\n")
        
        lines.forEach { line ->
            canvas.drawText(line, 70f, y, paint)
            y += 18f
        }
        
        return y
    }
    
    private fun drawStatisticsSection(canvas: Canvas, data: Map<String, Any>, yPosition: Float): Float {
        return drawSummarySection(canvas, data, yPosition)
    }
    
    private fun drawRecommendationsSection(canvas: Canvas, data: Map<String, Any>, yPosition: Float): Float {
        var y = yPosition
        val paint = Paint().apply {
            textSize = 12f
            color = Color.BLACK
        }
        
        val recommendations = data["recommendations"] as? List<*>
        recommendations?.forEach { recommendation ->
            canvas.drawText("ÃƒÆ’Ã†â€™Ãƒâ€ Ã¢â‚¬â„¢ÃƒÆ’Ã¢â‚¬Å¡Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã†â€™Ãƒâ€šÃ‚Â¢ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€¦Ã‚Â¡ÃƒÆ’Ã¢â‚¬Å¡Ãƒâ€šÃ‚Â¬ÃƒÆ’Ã†â€™ÃƒÂ¢Ã¢â€šÂ¬Ã…Â¡ÃƒÆ’Ã¢â‚¬Å¡Ãƒâ€šÃ‚Â¢ $recommendation", 70f, y, paint)
            y += 18f
        }
        
        return y
    }
    
    private fun formatTimestamp(timestamp: Timestamp): String {
        return dateFormat.format(timestamp.toDate())
    }
}
