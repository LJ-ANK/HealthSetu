package com.example.healthsetu.services

import com.example.healthsetu.models.*
import com.google.firebase.Timestamp

/**
 * Service interface for analytics and reporting operations
 * Provides disease prevalence calculations, vaccination coverage tracking,
 * health trend analysis, and resource planning recommendations
 * Requirements: 5.1, 5.2, 5.4
 */
interface AnalyticsService {
    
    // Disease Prevalence Analytics (Requirement 5.1)
    
    /**
     * Generates disease prevalence report for a geographic area
     * Calculates disease frequency, distribution by age/gender, and trends
     * Requirement: 5.1
     */
    suspend fun generateDiseasePrevalenceReport(
        area: GeographicArea? = null,
        startDate: Timestamp,
        endDate: Timestamp
    ): Result<DiseasePrevalenceReport>
    
    /**
     * Gets disease prevalence statistics by age group
     * Requirement: 5.1
     */
    suspend fun getDiseasePrevalenceByAgeGroup(
        diseaseType: String,
        startDate: Timestamp,
        endDate: Timestamp
    ): Result<List<AgeGroupPrevalence>>
    
    /**
     * Gets disease prevalence statistics by gender
     * Requirement: 5.1
     */
    suspend fun getDiseasePrevalenceByGender(
        diseaseType: String,
        startDate: Timestamp,
        endDate: Timestamp
    ): Result<GenderPrevalence>
    
    /**
     * Gets top diseases by frequency in a time period
     * Requirement: 5.1
     */
    suspend fun getTopDiseases(
        limit: Int = 10,
        startDate: Timestamp,
        endDate: Timestamp
    ): Result<List<DiseaseFrequency>>
    
    /**
     * Gets symptom frequency distribution
     * Requirement: 5.1
     */
    suspend fun getSymptomFrequencyDistribution(
        startDate: Timestamp,
        endDate: Timestamp
    ): Result<List<SymptomFrequencyData>>
    
    // Vaccination Coverage Analytics (Requirement 5.2)
    
    /**
     * Tracks vaccination coverage for all vaccines
     * Calculates coverage rates, identifies gaps, and trends
     * Requirement: 5.2
     */
    suspend fun trackVaccinationCoverage(
        area: GeographicArea? = null,
        startDate: Timestamp,
        endDate: Timestamp
    ): Result<VaccinationCoverageAnalytics>
    
    /**
     * Gets vaccination coverage by specific vaccine
     * Requirement: 5.2
     */
    suspend fun getVaccinationCoverageByVaccine(
        vaccineName: String,
        area: GeographicArea? = null
    ): Result<VaccineCoverageDetail>
    
    /**
     * Gets vaccination coverage by age group
     * Requirement: 5.2
     */
    suspend fun getVaccinationCoverageByAgeGroup(
        minAge: Int,
        maxAge: Int,
        area: GeographicArea? = null
    ): Result<AgeGroupVaccinationCoverage>
    
    /**
     * Identifies vaccination gaps and missed opportunities
     * Requirement: 5.2
     */
    suspend fun identifyVaccinationGaps(
        area: GeographicArea? = null
    ): Result<VaccinationGapAnalysis>
    
    /**
     * Gets vaccination trend over time
     * Requirement: 5.2
     */
    suspend fun getVaccinationTrend(
        vaccineName: String? = null,
        startDate: Timestamp,
        endDate: Timestamp
    ): Result<VaccinationTrendData>
    
    // Health Trend Analysis (Requirement 5.4)
    
    /**
     * Analyzes health trends with predictive insights
     * Identifies patterns, seasonal variations, and emerging health issues
     * Requirement: 5.4
     */
    suspend fun analyzeHealthTrends(
        timeRange: DateRange,
        area: GeographicArea? = null
    ): Result<HealthTrendAnalysis>
    
    /**
     * Gets vital signs trends over time
     * Requirement: 5.4
     */
    suspend fun getVitalSignsTrends(
        patientId: String? = null,
        startDate: Timestamp,
        endDate: Timestamp
    ): Result<VitalSignsTrendData>
    
    /**
     * Identifies seasonal health patterns
     * Requirement: 5.4
     */
    suspend fun identifySeasonalPatterns(
        yearRange: Int = 2
    ): Result<SeasonalHealthPatterns>
    
    /**
     * Gets risk level distribution over time
     * Requirement: 5.4
     */
    suspend fun getRiskLevelDistribution(
        startDate: Timestamp,
        endDate: Timestamp
    ): Result<RiskLevelDistributionData>
    
    /**
     * Predicts future health trends based on historical data
     * Requirement: 5.4
     */
    suspend fun predictHealthTrends(
        predictionMonths: Int = 3
    ): Result<HealthTrendPrediction>
    
    // Resource Planning Recommendations (Requirement 5.4)
    
    /**
     * Creates resource planning recommendations based on health data
     * Suggests staffing, medicine inventory, and facility needs
     * Requirement: 5.4
     */
    suspend fun createResourcePlanningRecommendations(
        area: GeographicArea? = null,
        planningMonths: Int = 6
    ): Result<ResourcePlanningReport>
    
    /**
     * Recommends medicine inventory based on disease prevalence
     * Requirement: 5.4
     */
    suspend fun recommendMedicineInventory(
        area: GeographicArea? = null
    ): Result<MedicineInventoryRecommendation>
    
    /**
     * Recommends health worker allocation based on patient load
     * Requirement: 5.4
     */
    suspend fun recommendHealthWorkerAllocation(
        area: GeographicArea? = null
    ): Result<HealthWorkerAllocationRecommendation>
    
    /**
     * Identifies areas needing additional healthcare facilities
     * Requirement: 5.4
     */
    suspend fun identifyFacilityNeeds(
        area: GeographicArea? = null
    ): Result<FacilityNeedsAnalysis>
    
    // General Analytics
    
    /**
     * Gets comprehensive health statistics for dashboard
     * Requirement: 5.1, 5.2, 5.4
     */
    suspend fun getHealthStatisticsSummary(
        area: GeographicArea? = null,
        timeRange: DateRange? = null
    ): Result<HealthStatisticsSummary>
    
    /**
     * Gets patient demographics distribution
     * Requirement: 5.1
     */
    suspend fun getPatientDemographics(
        area: GeographicArea? = null
    ): Result<PatientDemographics>
    
    /**
     * Gets health worker performance metrics
     * Requirement: 5.4
     */
    suspend fun getHealthWorkerPerformanceMetrics(
        healthWorkerId: String? = null,
        startDate: Timestamp,
        endDate: Timestamp
    ): Result<HealthWorkerPerformanceData>
}

// Data Models for Analytics

/**
 * Geographic area for filtering analytics
 */
data class GeographicArea(
    val village: String? = null,
    val district: String? = null,
    val state: String? = null
)

/**
 * Date range for analytics queries
 */
data class DateRange(
    val startDate: Timestamp,
    val endDate: Timestamp
)

/**
 * Disease prevalence report
 * Requirement: 5.1
 */
data class DiseasePrevalenceReport(
    val reportId: String,
    val area: GeographicArea?,
    val timeRange: DateRange,
    val totalPatients: Int,
    val totalDiagnoses: Int,
    val topDiseases: List<DiseaseFrequency>,
    val ageGroupDistribution: List<AgeGroupPrevalence>,
    val genderDistribution: GenderPrevalence,
    val symptomFrequencies: List<SymptomFrequencyData>,
    val trendAnalysis: String,
    val generatedAt: Timestamp = Timestamp.now()
)

/**
 * Disease frequency data
 */
data class DiseaseFrequency(
    val diseaseName: String,
    val caseCount: Int,
    val percentage: Double,
    val trend: TrendDirection
)

/**
 * Age group prevalence data
 */
data class AgeGroupPrevalence(
    val ageGroup: String,
    val minAge: Int,
    val maxAge: Int,
    val caseCount: Int,
    val percentage: Double
)

/**
 * Gender prevalence data
 */
data class GenderPrevalence(
    val maleCases: Int,
    val femaleCases: Int,
    val otherCases: Int,
    val malePercentage: Double,
    val femalePercentage: Double,
    val otherPercentage: Double
)

/**
 * Symptom frequency data
 */
data class SymptomFrequencyData(
    val symptomName: String,
    val occurrenceCount: Int,
    val patientCount: Int,
    val percentage: Double
)

/**
 * Vaccination coverage analytics
 * Requirement: 5.2
 */
data class VaccinationCoverageAnalytics(
    val reportId: String,
    val area: GeographicArea?,
    val timeRange: DateRange,
    val totalEligiblePopulation: Int,
    val totalVaccinationsGiven: Int,
    val overallCoveragePercentage: Double,
    val coverageByVaccine: List<VaccineCoverageDetail>,
    val coverageByAgeGroup: List<AgeGroupVaccinationCoverage>,
    val vaccinationGaps: VaccinationGapAnalysis,
    val trend: VaccinationTrendData,
    val generatedAt: Timestamp = Timestamp.now()
)

/**
 * Vaccine coverage detail
 */
data class VaccineCoverageDetail(
    val vaccineName: String,
    val totalScheduled: Int,
    val totalGiven: Int,
    val totalMissed: Int,
    val coveragePercentage: Double,
    val trend: TrendDirection
)

/**
 * Age group vaccination coverage
 */
data class AgeGroupVaccinationCoverage(
    val ageGroup: String,
    val minAge: Int,
    val maxAge: Int,
    val eligiblePopulation: Int,
    val fullyVaccinated: Int,
    val partiallyVaccinated: Int,
    val notVaccinated: Int,
    val coveragePercentage: Double
)

/**
 * Vaccination gap analysis
 */
data class VaccinationGapAnalysis(
    val totalGaps: Int,
    val childrenWithMissedVaccinations: Int,
    val overdueVaccinations: Int,
    val gapsByVaccine: List<VaccineGapDetail>,
    val gapsByArea: List<AreaGapDetail>,
    val recommendations: List<String>
)

/**
 * Vaccine gap detail
 */
data class VaccineGapDetail(
    val vaccineName: String,
    val missedCount: Int,
    val overdueCount: Int,
    val priority: RecommendationPriority
)

/**
 * Area gap detail
 */
data class AreaGapDetail(
    val area: String,
    val gapCount: Int,
    val coveragePercentage: Double
)

/**
 * Vaccination trend data
 */
data class VaccinationTrendData(
    val vaccineName: String?,
    val timeRange: DateRange,
    val dataPoints: List<TrendDataPoint>,
    val overallTrend: TrendDirection,
    val averageMonthlyVaccinations: Double
)

/**
 * Trend data point
 */
data class TrendDataPoint(
    val date: Timestamp,
    val value: Int,
    val label: String
)

/**
 * Health trend analysis
 * Requirement: 5.4
 */
data class HealthTrendAnalysis(
    val reportId: String,
    val area: GeographicArea?,
    val timeRange: DateRange,
    val diseasePrevalenceTrend: List<TrendDataPoint>,
    val vitalSignsTrends: VitalSignsTrendData,
    val riskLevelDistribution: RiskLevelDistributionData,
    val seasonalPatterns: SeasonalHealthPatterns,
    val emergingHealthIssues: List<EmergingHealthIssue>,
    val predictiveInsights: HealthTrendPrediction,
    val generatedAt: Timestamp = Timestamp.now()
)

/**
 * Vital signs trend data
 */
data class VitalSignsTrendData(
    val bloodPressureTrend: List<TrendDataPoint>,
    val heartRateTrend: List<TrendDataPoint>,
    val temperatureTrend: List<TrendDataPoint>,
    val bloodSugarTrend: List<TrendDataPoint>,
    val averageBloodPressure: String?,
    val averageHeartRate: Double?,
    val averageTemperature: Double?,
    val averageBloodSugar: Double?
)

/**
 * Risk level distribution data
 */
data class RiskLevelDistributionData(
    val lowRiskCount: Int,
    val mediumRiskCount: Int,
    val highRiskCount: Int,
    val criticalRiskCount: Int,
    val lowRiskPercentage: Double,
    val mediumRiskPercentage: Double,
    val highRiskPercentage: Double,
    val criticalRiskPercentage: Double,
    val trend: TrendDirection
)

/**
 * Seasonal health patterns
 */
data class SeasonalHealthPatterns(
    val patterns: List<SeasonalPattern>,
    val recommendations: List<String>
)

/**
 * Seasonal pattern
 */
data class SeasonalPattern(
    val season: String,
    val months: List<String>,
    val commonDiseases: List<String>,
    val averageCaseCount: Int,
    val peakMonth: String
)

/**
 * Emerging health issue
 */
data class EmergingHealthIssue(
    val issueName: String,
    val description: String,
    val affectedPopulation: Int,
    val severity: RiskSeverity,
    val trend: TrendDirection,
    val recommendations: List<String>
)

/**
 * Health trend prediction
 */
data class HealthTrendPrediction(
    val predictionMonths: Int,
    val predictedDiseaseOutbreaks: List<PredictedOutbreak>,
    val predictedResourceNeeds: ResourcePlanningReport,
    val confidenceLevel: Double,
    val recommendations: List<String>
)

/**
 * Predicted outbreak
 */
data class PredictedOutbreak(
    val diseaseName: String,
    val predictedMonth: String,
    val estimatedCases: Int,
    val probability: Double,
    val preventiveMeasures: List<String>
)

/**
 * Resource planning report
 * Requirement: 5.4
 */
data class ResourcePlanningReport(
    val reportId: String,
    val area: GeographicArea?,
    val planningMonths: Int,
    val medicineInventory: MedicineInventoryRecommendation,
    val healthWorkerAllocation: HealthWorkerAllocationRecommendation,
    val facilityNeeds: FacilityNeedsAnalysis,
    val budgetEstimate: BudgetEstimate?,
    val priorityActions: List<PriorityAction>,
    val generatedAt: Timestamp = Timestamp.now()
)

/**
 * Medicine inventory recommendation
 */
data class MedicineInventoryRecommendation(
    val recommendations: List<MedicineStockRecommendation>,
    val totalEstimatedCost: Double?,
    val criticalShortages: List<String>
)

/**
 * Medicine stock recommendation
 */
data class MedicineStockRecommendation(
    val medicineName: String,
    val currentStock: Int,
    val recommendedStock: Int,
    val monthlyConsumption: Double,
    val priority: RecommendationPriority,
    val estimatedCost: Double?
)

/**
 * Health worker allocation recommendation
 */
data class HealthWorkerAllocationRecommendation(
    val currentHealthWorkers: Int,
    val recommendedHealthWorkers: Int,
    val patientToWorkerRatio: Double,
    val recommendedRatio: Double,
    val areaAllocation: List<AreaAllocation>,
    val workloadAnalysis: String
)

/**
 * Area allocation
 */
data class AreaAllocation(
    val area: String,
    val currentWorkers: Int,
    val recommendedWorkers: Int,
    val patientCount: Int,
    val priority: RecommendationPriority
)

/**
 * Facility needs analysis
 */
data class FacilityNeedsAnalysis(
    val areasNeedingFacilities: List<AreaFacilityNeed>,
    val facilityUpgradeNeeds: List<FacilityUpgradeNeed>,
    val equipmentNeeds: List<EquipmentNeed>,
    val totalEstimatedCost: Double?
)

/**
 * Area facility need
 */
data class AreaFacilityNeed(
    val area: String,
    val population: Int,
    val nearestFacilityDistance: Double,
    val facilityType: String,
    val priority: RecommendationPriority,
    val justification: String
)

/**
 * Facility upgrade need
 */
data class FacilityUpgradeNeed(
    val facilityName: String,
    val currentCapacity: Int,
    val requiredCapacity: Int,
    val upgradeType: String,
    val priority: RecommendationPriority,
    val estimatedCost: Double?
)

/**
 * Equipment need
 */
data class EquipmentNeed(
    val equipmentName: String,
    val quantity: Int,
    val purpose: String,
    val priority: RecommendationPriority,
    val estimatedCost: Double?
)

/**
 * Budget estimate
 */
data class BudgetEstimate(
    val totalEstimatedBudget: Double,
    val medicinesCost: Double,
    val staffingCost: Double,
    val facilitiesCost: Double,
    val equipmentCost: Double,
    val otherCosts: Double
)

/**
 * Priority action
 */
data class PriorityAction(
    val action: String,
    val priority: RecommendationPriority,
    val estimatedCost: Double?,
    val expectedImpact: String,
    val timeline: String
)

/**
 * Health statistics summary
 */
data class HealthStatisticsSummary(
    val totalPatients: Int,
    val totalHealthRecords: Int,
    val totalVaccinations: Int,
    val highRiskPatients: Int,
    val pendingFollowUps: Int,
    val vaccinationCoveragePercentage: Double,
    val topDiseases: List<DiseaseFrequency>,
    val recentTrends: String,
    val generatedAt: Timestamp = Timestamp.now()
)

/**
 * Patient demographics
 */
data class PatientDemographics(
    val totalPatients: Int,
    val ageDistribution: List<AgeGroupDistribution>,
    val genderDistribution: Map<String, Int>,
    val locationDistribution: Map<String, Int>,
    val bloodGroupDistribution: Map<String, Int>
)

/**
 * Age group distribution
 */
data class AgeGroupDistribution(
    val ageGroup: String,
    val count: Int,
    val percentage: Double
)

/**
 * Health worker performance data
 */
data class HealthWorkerPerformanceData(
    val healthWorkerId: String,
    val healthWorkerName: String,
    val timeRange: DateRange,
    val totalVisits: Int,
    val totalPatientsServed: Int,
    val averageVisitsPerDay: Double,
    val followUpCompletionRate: Double,
    val patientSatisfactionScore: Double?,
    val performanceRating: String
)

// Enums

enum class TrendDirection {
    INCREASING,
    DECREASING,
    STABLE,
    FLUCTUATING
}
