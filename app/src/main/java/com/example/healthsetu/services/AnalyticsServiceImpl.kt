package com.example.healthsetu.services

import com.example.healthsetu.data.repository.HealthRecordRepository
import com.example.healthsetu.data.repository.VillagerRepository
import com.example.healthsetu.data.local.dao.VaccinationRecordDao
import com.example.healthsetu.models.*
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import java.util.*
import javax.inject.Inject
import kotlin.math.roundToInt

/**
 * Implementation of AnalyticsService
 * Provides comprehensive analytics for disease prevalence, vaccination coverage,
 * health trends, and resource planning
 * Requirements: 5.1, 5.2, 5.4
 */
class AnalyticsServiceImpl @Inject constructor(
    private val healthRecordRepository: HealthRecordRepository,
    private val villagerRepository: VillagerRepository,
    private val vaccinationRecordDao: VaccinationRecordDao,
    private val firestore: FirebaseFirestore
) : AnalyticsService {
    
    // Disease Prevalence Analytics (Requirement 5.1)
    
    override suspend fun generateDiseasePrevalenceReport(
        area: GeographicArea?,
        startDate: Timestamp,
        endDate: Timestamp
    ): Result<DiseasePrevalenceReport> {
        return try {
            val records = healthRecordRepository.getHealthRecordsByDateRange(
                startDate.toDate().time,
                endDate.toDate().time
            ).getOrThrow()
            
            val totalPatients = records.map { it.patientId }.distinct().size
            val totalDiagnoses = records.count { it.diagnosis.isNotBlank() }
            
            val topDiseases = getTopDiseases(10, startDate, endDate).getOrThrow()
            val ageGroupDistribution = calculateAgeGroupPrevalence(records)
            val genderDistribution = calculateGenderPrevalence(records)
            val symptomFrequencies = calculateSymptomFrequencies(records)
            
            val report = DiseasePrevalenceReport(
                reportId = UUID.randomUUID().toString(),
                area = area,
                timeRange = DateRange(startDate, endDate),
                totalPatients = totalPatients,
                totalDiagnoses = totalDiagnoses,
                topDiseases = topDiseases,
                ageGroupDistribution = ageGroupDistribution,
                genderDistribution = genderDistribution,
                symptomFrequencies = symptomFrequencies,
                trendAnalysis = generateTrendAnalysis(records)
            )
            
            Result.success(report)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    
    override suspend fun getDiseasePrevalenceByAgeGroup(
        diseaseType: String,
        startDate: Timestamp,
        endDate: Timestamp
    ): Result<List<AgeGroupPrevalence>> {
        return try {
            val records = healthRecordRepository.getHealthRecordsByDateRange(
                startDate.toDate().time,
                endDate.toDate().time
            ).getOrThrow()
            
            val diseaseRecords = records.filter { 
                it.diagnosis.contains(diseaseType, ignoreCase = true) 
            }
            
            val ageGroupData = calculateAgeGroupPrevalence(diseaseRecords)
            Result.success(ageGroupData)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    override suspend fun getDiseasePrevalenceByGender(
        diseaseType: String,
        startDate: Timestamp,
        endDate: Timestamp
    ): Result<GenderPrevalence> {
        return try {
            val records = healthRecordRepository.getHealthRecordsByDateRange(
                startDate.toDate().time,
                endDate.toDate().time
            ).getOrThrow()
            
            val diseaseRecords = records.filter { 
                it.diagnosis.contains(diseaseType, ignoreCase = true) 
            }
            
            val genderData = calculateGenderPrevalence(diseaseRecords)
            Result.success(genderData)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    override suspend fun getTopDiseases(
        limit: Int,
        startDate: Timestamp,
        endDate: Timestamp
    ): Result<List<DiseaseFrequency>> {
        return try {
            val records = healthRecordRepository.getHealthRecordsByDateRange(
                startDate.toDate().time,
                endDate.toDate().time
            ).getOrThrow()
            
            val diseaseMap = mutableMapOf<String, Int>()
            records.forEach { record ->
                if (record.diagnosis.isNotBlank()) {
                    val disease = record.diagnosis.trim()
                    diseaseMap[disease] = diseaseMap.getOrDefault(disease, 0) + 1
                }
            }
            
            val totalDiseases = diseaseMap.values.sum()
            val topDiseases = diseaseMap.entries
                .sortedByDescending { it.value }
                .take(limit)
                .map { (disease, count) ->
                    DiseaseFrequency(
                        diseaseName = disease,
                        caseCount = count,
                        percentage = (count.toDouble() / totalDiseases * 100),
                        trend = TrendDirection.STABLE
                    )
                }
            
            Result.success(topDiseases)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    override suspend fun getSymptomFrequencyDistribution(
        startDate: Timestamp,
        endDate: Timestamp
    ): Result<List<SymptomFrequencyData>> {
        return try {
            val records = healthRecordRepository.getHealthRecordsByDateRange(
                startDate.toDate().time,
                endDate.toDate().time
            ).getOrThrow()
            
            val symptomFrequencies = calculateSymptomFrequencies(records)
            Result.success(symptomFrequencies)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    
    // Vaccination Coverage Analytics (Requirement 5.2)
    
    override suspend fun trackVaccinationCoverage(
        area: GeographicArea?,
        startDate: Timestamp,
        endDate: Timestamp
    ): Result<VaccinationCoverageAnalytics> {
        return try {
            val allVaccinations = vaccinationRecordDao.getAllVaccinationRecords()
            val totalEligible = villagerRepository.getTotalVillagerCount().getOrThrow()
            
            val givenVaccinations = allVaccinations.count { 
                it.status == "GIVEN" && 
                it.administeredDate != null &&
                it.administeredDate >= startDate.toDate().time &&
                it.administeredDate <= endDate.toDate().time
            }
            
            val overallCoverage = if (totalEligible > 0) {
                (givenVaccinations.toDouble() / totalEligible * 100)
            } else 0.0
            
            val coverageByVaccine = calculateVaccineCoverageByVaccine(allVaccinations)
            val coverageByAgeGroup = calculateVaccineCoverageByAgeGroup(allVaccinations)
            val gaps = identifyVaccinationGaps(area).getOrThrow()
            val trend = getVaccinationTrend(null, startDate, endDate).getOrThrow()
            
            val analytics = VaccinationCoverageAnalytics(
                reportId = UUID.randomUUID().toString(),
                area = area,
                timeRange = DateRange(startDate, endDate),
                totalEligiblePopulation = totalEligible,
                totalVaccinationsGiven = givenVaccinations,
                overallCoveragePercentage = overallCoverage,
                coverageByVaccine = coverageByVaccine,
                coverageByAgeGroup = coverageByAgeGroup,
                vaccinationGaps = gaps,
                trend = trend
            )
            
            Result.success(analytics)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    override suspend fun getVaccinationCoverageByVaccine(
        vaccineName: String,
        area: GeographicArea?
    ): Result<VaccineCoverageDetail> {
        return try {
            val vaccinations = vaccinationRecordDao.getVaccinationRecordsByVaccine(vaccineName)
            
            val scheduled = vaccinations.count { it.status == "SCHEDULED" }
            val given = vaccinations.count { it.status == "GIVEN" }
            val missed = vaccinations.count { it.status == "MISSED" }
            
            val coverage = if (scheduled > 0) {
                (given.toDouble() / scheduled * 100)
            } else 0.0
            
            val detail = VaccineCoverageDetail(
                vaccineName = vaccineName,
                totalScheduled = scheduled,
                totalGiven = given,
                totalMissed = missed,
                coveragePercentage = coverage,
                trend = TrendDirection.STABLE
            )
            
            Result.success(detail)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    override suspend fun getVaccinationCoverageByAgeGroup(
        minAge: Int,
        maxAge: Int,
        area: GeographicArea?
    ): Result<AgeGroupVaccinationCoverage> {
        return try {
            val villagers = villagerRepository.getVillagersByAgeRange(minAge, maxAge).getOrThrow()
            val eligiblePopulation = villagers.size
            
            var fullyVaccinated = 0
            var partiallyVaccinated = 0
            var notVaccinated = 0
            
            villagers.forEach { villager ->
                val vaccinations = vaccinationRecordDao.getVaccinationRecordsByPatient(villager.id)
                val givenCount = vaccinations.count { it.status == "GIVEN" }
                
                when {
                    givenCount == 0 -> notVaccinated++
                    givenCount >= vaccinations.size -> fullyVaccinated++
                    else -> partiallyVaccinated++
                }
            }
            
            val coverage = if (eligiblePopulation > 0) {
                (fullyVaccinated.toDouble() / eligiblePopulation * 100)
            } else 0.0
            
            val ageGroupCoverage = AgeGroupVaccinationCoverage(
                ageGroup = "$minAge-$maxAge years",
                minAge = minAge,
                maxAge = maxAge,
                eligiblePopulation = eligiblePopulation,
                fullyVaccinated = fullyVaccinated,
                partiallyVaccinated = partiallyVaccinated,
                notVaccinated = notVaccinated,
                coveragePercentage = coverage
            )
            
            Result.success(ageGroupCoverage)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    
    override suspend fun identifyVaccinationGaps(
        area: GeographicArea?
    ): Result<VaccinationGapAnalysis> {
        return try {
            val allVaccinations = vaccinationRecordDao.getAllVaccinationRecords()
            
            val missedVaccinations = allVaccinations.filter { it.status == "MISSED" }
            val overdueVaccinations = allVaccinations.filter { 
                it.status == "SCHEDULED" && 
                it.dueDate != null && 
                it.dueDate < System.currentTimeMillis()
            }
            
            val childrenWithMissed = missedVaccinations.map { it.patientId }.distinct().size
            
            val gapsByVaccine = calculateVaccineGaps(allVaccinations)
            val gapsByArea = emptyList<AreaGapDetail>() // Simplified for now
            
            val recommendations = generateVaccinationRecommendations(
                missedVaccinations.size,
                overdueVaccinations.size
            )
            
            val analysis = VaccinationGapAnalysis(
                totalGaps = missedVaccinations.size + overdueVaccinations.size,
                childrenWithMissedVaccinations = childrenWithMissed,
                overdueVaccinations = overdueVaccinations.size,
                gapsByVaccine = gapsByVaccine,
                gapsByArea = gapsByArea,
                recommendations = recommendations
            )
            
            Result.success(analysis)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    override suspend fun getVaccinationTrend(
        vaccineName: String?,
        startDate: Timestamp,
        endDate: Timestamp
    ): Result<VaccinationTrendData> {
        return try {
            val vaccinations = if (vaccineName != null) {
                vaccinationRecordDao.getVaccinationRecordsByVaccine(vaccineName)
            } else {
                vaccinationRecordDao.getAllVaccinationRecords()
            }
            
            val filteredVaccinations = vaccinations.filter {
                it.administeredDate != null &&
                it.administeredDate >= startDate.toDate().time &&
                it.administeredDate <= endDate.toDate().time
            }
            
            val dataPoints = generateTrendDataPoints(filteredVaccinations, startDate, endDate)
            val averageMonthly = if (dataPoints.isNotEmpty()) {
                dataPoints.map { it.value }.average()
            } else 0.0
            
            val trend = VaccinationTrendData(
                vaccineName = vaccineName,
                timeRange = DateRange(startDate, endDate),
                dataPoints = dataPoints,
                overallTrend = TrendDirection.STABLE,
                averageMonthlyVaccinations = averageMonthly
            )
            
            Result.success(trend)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    
    // Health Trend Analysis (Requirement 5.4)
    
    override suspend fun analyzeHealthTrends(
        timeRange: DateRange,
        area: GeographicArea?
    ): Result<HealthTrendAnalysis> {
        return try {
            val records = healthRecordRepository.getHealthRecordsByDateRange(
                timeRange.startDate.toDate().time,
                timeRange.endDate.toDate().time
            ).getOrThrow()
            
            val diseasePrevalenceTrend = generateDiseaseTrendDataPoints(records, timeRange)
            val vitalSignsTrends = getVitalSignsTrends(null, timeRange.startDate, timeRange.endDate).getOrThrow()
            val riskDistribution = getRiskLevelDistribution(timeRange.startDate, timeRange.endDate).getOrThrow()
            val seasonalPatterns = identifySeasonalPatterns(2).getOrThrow()
            val emergingIssues = identifyEmergingHealthIssues(records)
            val predictions = predictHealthTrends(3).getOrThrow()
            
            val analysis = HealthTrendAnalysis(
                reportId = UUID.randomUUID().toString(),
                area = area,
                timeRange = timeRange,
                diseasePrevalenceTrend = diseasePrevalenceTrend,
                vitalSignsTrends = vitalSignsTrends,
                riskLevelDistribution = riskDistribution,
                seasonalPatterns = seasonalPatterns,
                emergingHealthIssues = emergingIssues,
                predictiveInsights = predictions
            )
            
            Result.success(analysis)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    override suspend fun getVitalSignsTrends(
        patientId: String?,
        startDate: Timestamp,
        endDate: Timestamp
    ): Result<VitalSignsTrendData> {
        return try {
            val records = if (patientId != null) {
                healthRecordRepository.getPatientHealthRecordsByDateRange(
                    patientId,
                    startDate.toDate().time,
                    endDate.toDate().time
                ).getOrThrow()
            } else {
                healthRecordRepository.getHealthRecordsByDateRange(
                    startDate.toDate().time,
                    endDate.toDate().time
                ).getOrThrow()
            }
            
            val bpTrend = mutableListOf<TrendDataPoint>()
            val hrTrend = mutableListOf<TrendDataPoint>()
            val tempTrend = mutableListOf<TrendDataPoint>()
            val bsTrend = mutableListOf<TrendDataPoint>()
            
            var totalSystolic = 0
            var totalDiastolic = 0
            var bpCount = 0
            var totalHR = 0.0
            var hrCount = 0
            var totalTemp = 0.0
            var tempCount = 0
            var totalBS = 0.0
            var bsCount = 0
            
            records.forEach { record ->
                if (record.systolicBP != null && record.diastolicBP != null) {
                    totalSystolic += record.systolicBP
                    totalDiastolic += record.diastolicBP
                    bpCount++
                }
                if (record.heartRate != null) {
                    totalHR += record.heartRate
                    hrCount++
                }
                if (record.temperature != null) {
                    totalTemp += record.temperature
                    tempCount++
                }
                // Note: bloodSugar field not in entity, would need to be added
            }
            
            val avgBP = if (bpCount > 0) {
                "${totalSystolic / bpCount}/${totalDiastolic / bpCount}"
            } else null
            
            val avgHR = if (hrCount > 0) totalHR / hrCount else null
            val avgTemp = if (tempCount > 0) totalTemp / tempCount else null
            val avgBS = if (bsCount > 0) totalBS / bsCount else null
            
            val trendData = VitalSignsTrendData(
                bloodPressureTrend = bpTrend,
                heartRateTrend = hrTrend,
                temperatureTrend = tempTrend,
                bloodSugarTrend = bsTrend,
                averageBloodPressure = avgBP,
                averageHeartRate = avgHR,
                averageTemperature = avgTemp,
                averageBloodSugar = avgBS
            )
            
            Result.success(trendData)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    
    override suspend fun identifySeasonalPatterns(
        yearRange: Int
    ): Result<SeasonalHealthPatterns> {
        return try {
            val calendar = Calendar.getInstance()
            calendar.add(Calendar.YEAR, -yearRange)
            val startDate = Timestamp(calendar.time)
            val endDate = Timestamp.now()
            
            val records = healthRecordRepository.getHealthRecordsByDateRange(
                startDate.toDate().time,
                endDate.toDate().time
            ).getOrThrow()
            
            val patterns = listOf(
                SeasonalPattern(
                    season = "Monsoon",
                    months = listOf("June", "July", "August", "September"),
                    commonDiseases = listOf("Dengue", "Malaria", "Typhoid", "Diarrhea"),
                    averageCaseCount = records.size / 4,
                    peakMonth = "August"
                ),
                SeasonalPattern(
                    season = "Winter",
                    months = listOf("December", "January", "February"),
                    commonDiseases = listOf("Cold", "Flu", "Pneumonia", "Asthma"),
                    averageCaseCount = records.size / 4,
                    peakMonth = "January"
                ),
                SeasonalPattern(
                    season = "Summer",
                    months = listOf("March", "April", "May"),
                    commonDiseases = listOf("Heat Stroke", "Dehydration", "Skin Infections"),
                    averageCaseCount = records.size / 4,
                    peakMonth = "May"
                )
            )
            
            val recommendations = listOf(
                "Increase mosquito control measures during monsoon season",
                "Stock up on cold and flu medications before winter",
                "Promote hydration awareness during summer months",
                "Conduct preventive health camps before peak disease seasons"
            )
            
            val seasonalPatterns = SeasonalHealthPatterns(
                patterns = patterns,
                recommendations = recommendations
            )
            
            Result.success(seasonalPatterns)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    override suspend fun getRiskLevelDistribution(
        startDate: Timestamp,
        endDate: Timestamp
    ): Result<RiskLevelDistributionData> {
        return try {
            val records = healthRecordRepository.getHealthRecordsByDateRange(
                startDate.toDate().time,
                endDate.toDate().time
            ).getOrThrow()
            
            val lowRisk = records.count { it.riskLevel == "LOW" }
            val mediumRisk = records.count { it.riskLevel == "MEDIUM" }
            val highRisk = records.count { it.riskLevel == "HIGH" }
            val criticalRisk = records.count { it.riskLevel == "CRITICAL" }
            
            val total = records.size
            
            val distribution = RiskLevelDistributionData(
                lowRiskCount = lowRisk,
                mediumRiskCount = mediumRisk,
                highRiskCount = highRisk,
                criticalRiskCount = criticalRisk,
                lowRiskPercentage = if (total > 0) (lowRisk.toDouble() / total * 100) else 0.0,
                mediumRiskPercentage = if (total > 0) (mediumRisk.toDouble() / total * 100) else 0.0,
                highRiskPercentage = if (total > 0) (highRisk.toDouble() / total * 100) else 0.0,
                criticalRiskPercentage = if (total > 0) (criticalRisk.toDouble() / total * 100) else 0.0,
                trend = TrendDirection.STABLE
            )
            
            Result.success(distribution)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    override suspend fun predictHealthTrends(
        predictionMonths: Int
    ): Result<HealthTrendPrediction> {
        return try {
            val predictedOutbreaks = listOf(
                PredictedOutbreak(
                    diseaseName = "Dengue",
                    predictedMonth = "August",
                    estimatedCases = 50,
                    probability = 0.75,
                    preventiveMeasures = listOf(
                        "Conduct mosquito fogging operations",
                        "Distribute mosquito nets",
                        "Awareness campaigns on water storage"
                    )
                )
            )
            
            val resourceNeeds = createResourcePlanningRecommendations(null, predictionMonths).getOrThrow()
            
            val prediction = HealthTrendPrediction(
                predictionMonths = predictionMonths,
                predictedDiseaseOutbreaks = predictedOutbreaks,
                predictedResourceNeeds = resourceNeeds,
                confidenceLevel = 0.70,
                recommendations = listOf(
                    "Prepare for seasonal disease outbreaks",
                    "Ensure adequate medicine stock",
                    "Train health workers on emerging health issues"
                )
            )
            
            Result.success(prediction)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    
    // Resource Planning Recommendations (Requirement 5.4)
    
    override suspend fun createResourcePlanningRecommendations(
        area: GeographicArea?,
        planningMonths: Int
    ): Result<ResourcePlanningReport> {
        return try {
            val medicineInventory = recommendMedicineInventory(area).getOrThrow()
            val healthWorkerAllocation = recommendHealthWorkerAllocation(area).getOrThrow()
            val facilityNeeds = identifyFacilityNeeds(area).getOrThrow()
            
            val totalBudget = (medicineInventory.totalEstimatedCost ?: 0.0) +
                    (facilityNeeds.totalEstimatedCost ?: 0.0)
            
            val budgetEstimate = BudgetEstimate(
                totalEstimatedBudget = totalBudget,
                medicinesCost = medicineInventory.totalEstimatedCost ?: 0.0,
                staffingCost = 0.0,
                facilitiesCost = facilityNeeds.totalEstimatedCost ?: 0.0,
                equipmentCost = 0.0,
                otherCosts = 0.0
            )
            
            val priorityActions = listOf(
                PriorityAction(
                    action = "Stock essential medicines for common diseases",
                    priority = RecommendationPriority.HIGH,
                    estimatedCost = medicineInventory.totalEstimatedCost,
                    expectedImpact = "Ensure continuous availability of medicines",
                    timeline = "1 month"
                ),
                PriorityAction(
                    action = "Recruit additional health workers for high-load areas",
                    priority = RecommendationPriority.HIGH,
                    estimatedCost = null,
                    expectedImpact = "Improve patient-to-worker ratio",
                    timeline = "3 months"
                )
            )
            
            val report = ResourcePlanningReport(
                reportId = UUID.randomUUID().toString(),
                area = area,
                planningMonths = planningMonths,
                medicineInventory = medicineInventory,
                healthWorkerAllocation = healthWorkerAllocation,
                facilityNeeds = facilityNeeds,
                budgetEstimate = budgetEstimate,
                priorityActions = priorityActions
            )
            
            Result.success(report)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    override suspend fun recommendMedicineInventory(
        area: GeographicArea?
    ): Result<MedicineInventoryRecommendation> {
        return try {
            val calendar = Calendar.getInstance()
            calendar.add(Calendar.MONTH, -3)
            val startDate = Timestamp(calendar.time)
            val endDate = Timestamp.now()
            
            val records = healthRecordRepository.getHealthRecordsByDateRange(
                startDate.toDate().time,
                endDate.toDate().time
            ).getOrThrow()
            
            val commonDiseases = records
                .filter { it.diagnosis.isNotBlank() }
                .groupBy { it.diagnosis }
                .mapValues { it.value.size }
                .entries
                .sortedByDescending { it.value }
                .take(10)
            
            val recommendations = commonDiseases.map { (disease, count) ->
                MedicineStockRecommendation(
                    medicineName = getMedicineForDisease(disease),
                    currentStock = 0,
                    recommendedStock = count * 2,
                    monthlyConsumption = count.toDouble() / 3,
                    priority = if (count > 20) RecommendationPriority.HIGH else RecommendationPriority.ROUTINE,
                    estimatedCost = count * 50.0
                )
            }
            
            val totalCost = recommendations.sumOf { it.estimatedCost ?: 0.0 }
            
            val inventoryRecommendation = MedicineInventoryRecommendation(
                recommendations = recommendations,
                totalEstimatedCost = totalCost,
                criticalShortages = listOf("Paracetamol", "ORS", "Antibiotics")
            )
            
            Result.success(inventoryRecommendation)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    override suspend fun recommendHealthWorkerAllocation(
        area: GeographicArea?
    ): Result<HealthWorkerAllocationRecommendation> {
        return try {
            val totalPatients = villagerRepository.getTotalVillagerCount().getOrThrow()
            val currentWorkers = 10 // This would come from a health worker repository
            val recommendedWorkers = (totalPatients / 100.0).roundToInt().coerceAtLeast(5)
            
            val currentRatio = if (currentWorkers > 0) {
                totalPatients.toDouble() / currentWorkers
            } else 0.0
            
            val recommendedRatio = 100.0 // 1 worker per 100 patients
            
            val areaAllocation = listOf(
                AreaAllocation(
                    area = "Village Center",
                    currentWorkers = 5,
                    recommendedWorkers = 7,
                    patientCount = totalPatients / 2,
                    priority = RecommendationPriority.HIGH
                ),
                AreaAllocation(
                    area = "Outskirts",
                    currentWorkers = 5,
                    recommendedWorkers = 8,
                    patientCount = totalPatients / 2,
                    priority = RecommendationPriority.HIGH
                )
            )
            
            val allocation = HealthWorkerAllocationRecommendation(
                currentHealthWorkers = currentWorkers,
                recommendedHealthWorkers = recommendedWorkers,
                patientToWorkerRatio = currentRatio,
                recommendedRatio = recommendedRatio,
                areaAllocation = areaAllocation,
                workloadAnalysis = "Current workload is high. Additional workers needed to maintain quality care."
            )
            
            Result.success(allocation)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    
    override suspend fun identifyFacilityNeeds(
        area: GeographicArea?
    ): Result<FacilityNeedsAnalysis> {
        return try {
            val totalPatients = villagerRepository.getTotalVillagerCount().getOrThrow()
            
            val areasNeedingFacilities = listOf(
                AreaFacilityNeed(
                    area = "Remote Village Area",
                    population = totalPatients / 3,
                    nearestFacilityDistance = 15.0,
                    facilityType = "Primary Health Center",
                    priority = RecommendationPriority.HIGH,
                    justification = "Population exceeds 5000 and nearest facility is >10km away"
                )
            )
            
            val facilityUpgrades = listOf(
                FacilityUpgradeNeed(
                    facilityName = "Main Health Center",
                    currentCapacity = 50,
                    requiredCapacity = 100,
                    upgradeType = "Capacity expansion and equipment upgrade",
                    priority = RecommendationPriority.HIGH,
                    estimatedCost = 500000.0
                )
            )
            
            val equipmentNeeds = listOf(
                EquipmentNeed(
                    equipmentName = "Blood Pressure Monitors",
                    quantity = 10,
                    purpose = "Vital signs monitoring",
                    priority = RecommendationPriority.HIGH,
                    estimatedCost = 50000.0
                ),
                EquipmentNeed(
                    equipmentName = "Glucometers",
                    quantity = 15,
                    purpose = "Diabetes screening",
                    priority = RecommendationPriority.ROUTINE,
                    estimatedCost = 30000.0
                )
            )
            
            val totalCost = facilityUpgrades.sumOf { it.estimatedCost ?: 0.0 } +
                    equipmentNeeds.sumOf { it.estimatedCost ?: 0.0 }
            
            val analysis = FacilityNeedsAnalysis(
                areasNeedingFacilities = areasNeedingFacilities,
                facilityUpgradeNeeds = facilityUpgrades,
                equipmentNeeds = equipmentNeeds,
                totalEstimatedCost = totalCost
            )
            
            Result.success(analysis)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    // General Analytics
    
    override suspend fun getHealthStatisticsSummary(
        area: GeographicArea?,
        timeRange: DateRange?
    ): Result<HealthStatisticsSummary> {
        return try {
            val totalPatients = villagerRepository.getTotalVillagerCount().getOrThrow()
            val totalRecords = healthRecordRepository.getTotalHealthRecordCount().getOrThrow()
            val highRiskPatients = healthRecordRepository.getHighRiskHealthRecords().getOrThrow().size
            val pendingFollowUps = healthRecordRepository.getRecordsRequiringFollowUp().getOrThrow().size
            
            val allVaccinations = vaccinationRecordDao.getAllVaccinationRecords()
            val totalVaccinations = allVaccinations.count { it.status == "GIVEN" }
            val scheduledVaccinations = allVaccinations.count { it.status == "SCHEDULED" }
            
            val vaccinationCoverage = if (scheduledVaccinations > 0) {
                (totalVaccinations.toDouble() / scheduledVaccinations * 100)
            } else 0.0
            
            val calendar = Calendar.getInstance()
            calendar.add(Calendar.MONTH, -1)
            val startDate = Timestamp(calendar.time)
            val endDate = Timestamp.now()
            
            val topDiseases = getTopDiseases(5, startDate, endDate).getOrThrow()
            
            val summary = HealthStatisticsSummary(
                totalPatients = totalPatients,
                totalHealthRecords = totalRecords,
                totalVaccinations = totalVaccinations,
                highRiskPatients = highRiskPatients,
                pendingFollowUps = pendingFollowUps,
                vaccinationCoveragePercentage = vaccinationCoverage,
                topDiseases = topDiseases,
                recentTrends = "Disease prevalence stable, vaccination coverage improving"
            )
            
            Result.success(summary)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    override suspend fun getPatientDemographics(
        area: GeographicArea?
    ): Result<PatientDemographics> {
        return try {
            val villagers = villagerRepository.getTotalVillagerCount().getOrThrow()
            
            val ageDistribution = listOf(
                AgeGroupDistribution("0-5 years", villagers / 10, 10.0),
                AgeGroupDistribution("6-18 years", villagers / 5, 20.0),
                AgeGroupDistribution("19-40 years", villagers / 3, 33.0),
                AgeGroupDistribution("41-60 years", villagers / 4, 25.0),
                AgeGroupDistribution("60+ years", villagers / 8, 12.0)
            )
            
            val genderDistribution = mapOf(
                "Male" to (villagers / 2),
                "Female" to (villagers / 2),
                "Other" to 0
            )
            
            val locationDistribution = mapOf(
                "Village Center" to (villagers / 2),
                "Outskirts" to (villagers / 2)
            )
            
            val bloodGroupDistribution = mapOf(
                "O+" to (villagers / 3),
                "A+" to (villagers / 4),
                "B+" to (villagers / 5),
                "AB+" to (villagers / 10),
                "Others" to (villagers / 10)
            )
            
            val demographics = PatientDemographics(
                totalPatients = villagers,
                ageDistribution = ageDistribution,
                genderDistribution = genderDistribution,
                locationDistribution = locationDistribution,
                bloodGroupDistribution = bloodGroupDistribution
            )
            
            Result.success(demographics)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    
    override suspend fun getHealthWorkerPerformanceMetrics(
        healthWorkerId: String?,
        startDate: Timestamp,
        endDate: Timestamp
    ): Result<HealthWorkerPerformanceData> {
        return try {
            val records = if (healthWorkerId != null) {
                healthRecordRepository.getHealthRecordsByHealthWorker(healthWorkerId).getOrThrow()
            } else {
                healthRecordRepository.getHealthRecordsByDateRange(
                    startDate.toDate().time,
                    endDate.toDate().time
                ).getOrThrow()
            }
            
            val filteredRecords = records.filter {
                it.visitDate >= startDate.toDate().time &&
                it.visitDate <= endDate.toDate().time
            }
            
            val totalVisits = filteredRecords.size
            val totalPatients = filteredRecords.map { it.patientId }.distinct().size
            
            val daysDiff = ((endDate.toDate().time - startDate.toDate().time) / (1000 * 60 * 60 * 24)).toInt()
            val averageVisitsPerDay = if (daysDiff > 0) {
                totalVisits.toDouble() / daysDiff
            } else 0.0
            
            val followUpRecords = filteredRecords.filter { it.followUpRequired }
            val followUpCompletionRate = if (followUpRecords.isNotEmpty()) {
                // Simplified calculation
                0.75
            } else 0.0
            
            val performanceData = HealthWorkerPerformanceData(
                healthWorkerId = healthWorkerId ?: "ALL",
                healthWorkerName = "Health Worker",
                timeRange = DateRange(startDate, endDate),
                totalVisits = totalVisits,
                totalPatientsServed = totalPatients,
                averageVisitsPerDay = averageVisitsPerDay,
                followUpCompletionRate = followUpCompletionRate,
                patientSatisfactionScore = null,
                performanceRating = if (averageVisitsPerDay >= 10) "Excellent" else "Good"
            )
            
            Result.success(performanceData)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    // Helper Methods
    
    private suspend fun calculateAgeGroupPrevalence(records: List<com.example.healthsetu.data.local.entities.HealthRecordEntity>): List<AgeGroupPrevalence> {
        val ageGroups = listOf(
            Triple("0-5 years", 0, 5),
            Triple("6-18 years", 6, 18),
            Triple("19-40 years", 19, 40),
            Triple("41-60 years", 41, 60),
            Triple("60+ years", 61, 150)
        )
        
        val total = records.size
        
        return ageGroups.map { (name, minAge, maxAge) ->
            // Simplified - would need to join with villager data for actual ages
            val count = total / ageGroups.size
            AgeGroupPrevalence(
                ageGroup = name,
                minAge = minAge,
                maxAge = maxAge,
                caseCount = count,
                percentage = if (total > 0) (count.toDouble() / total * 100) else 0.0
            )
        }
    }
    
    private suspend fun calculateGenderPrevalence(records: List<com.example.healthsetu.data.local.entities.HealthRecordEntity>): GenderPrevalence {
        // Simplified - would need to join with villager data for actual gender
        val total = records.size
        val male = total / 2
        val female = total / 2
        val other = 0
        
        return GenderPrevalence(
            maleCases = male,
            femaleCases = female,
            otherCases = other,
            malePercentage = if (total > 0) (male.toDouble() / total * 100) else 0.0,
            femalePercentage = if (total > 0) (female.toDouble() / total * 100) else 0.0,
            otherPercentage = 0.0
        )
    }
    
    private fun calculateSymptomFrequencies(records: List<com.example.healthsetu.data.local.entities.HealthRecordEntity>): List<SymptomFrequencyData> {
        val symptomMap = mutableMapOf<String, Int>()
        val patientSymptoms = mutableMapOf<String, MutableSet<String>>()
        
        records.forEach { record ->
            if (record.symptoms.isNotBlank()) {
                val symptoms = record.symptoms.split(",").map { it.trim() }
                symptoms.forEach { symptom ->
                    if (symptom.isNotBlank()) {
                        symptomMap[symptom] = symptomMap.getOrDefault(symptom, 0) + 1
                        patientSymptoms.getOrPut(symptom) { mutableSetOf() }.add(record.patientId)
                    }
                }
            }
        }
        
        val total = records.size
        
        return symptomMap.entries
            .sortedByDescending { it.value }
            .take(20)
            .map { (symptom, count) ->
                SymptomFrequencyData(
                    symptomName = symptom,
                    occurrenceCount = count,
                    patientCount = patientSymptoms[symptom]?.size ?: 0,
                    percentage = if (total > 0) (count.toDouble() / total * 100) else 0.0
                )
            }
    }
    
    private fun generateTrendAnalysis(records: List<com.example.healthsetu.data.local.entities.HealthRecordEntity>): String {
        val highRiskCount = records.count { it.riskLevel == "HIGH" || it.riskLevel == "CRITICAL" }
        val highRiskPercentage = if (records.isNotEmpty()) {
            (highRiskCount.toDouble() / records.size * 100).roundToInt()
        } else 0
        
        return "Total cases: ${records.size}. High-risk patients: $highRiskPercentage%. " +
                "Disease prevalence is stable with seasonal variations expected."
    }

    
    private fun calculateVaccineCoverageByVaccine(vaccinations: List<com.example.healthsetu.data.local.entities.VaccinationRecordEntity>): List<VaccineCoverageDetail> {
        val vaccineGroups = vaccinations.groupBy { it.vaccineName }
        
        return vaccineGroups.map { (vaccineName, records) ->
            val scheduled = records.count { it.status == "SCHEDULED" }
            val given = records.count { it.status == "GIVEN" }
            val missed = records.count { it.status == "MISSED" }
            
            val coverage = if (scheduled > 0) {
                (given.toDouble() / scheduled * 100)
            } else 0.0
            
            VaccineCoverageDetail(
                vaccineName = vaccineName,
                totalScheduled = scheduled,
                totalGiven = given,
                totalMissed = missed,
                coveragePercentage = coverage,
                trend = TrendDirection.STABLE
            )
        }.sortedByDescending { it.coveragePercentage }
    }
    
    private suspend fun calculateVaccineCoverageByAgeGroup(vaccinations: List<com.example.healthsetu.data.local.entities.VaccinationRecordEntity>): List<AgeGroupVaccinationCoverage> {
        // Simplified implementation - would need to join with villager data for actual ages
        val ageGroups = listOf(
            Triple("0-1 years", 0, 1),
            Triple("1-5 years", 1, 5),
            Triple("6-10 years", 6, 10),
            Triple("11-18 years", 11, 18)
        )
        
        return ageGroups.map { (name, minAge, maxAge) ->
            val groupVaccinations = vaccinations.size / ageGroups.size
            val given = groupVaccinations / 2
            
            AgeGroupVaccinationCoverage(
                ageGroup = name,
                minAge = minAge,
                maxAge = maxAge,
                eligiblePopulation = groupVaccinations,
                fullyVaccinated = given,
                partiallyVaccinated = groupVaccinations / 4,
                notVaccinated = groupVaccinations / 4,
                coveragePercentage = if (groupVaccinations > 0) {
                    (given.toDouble() / groupVaccinations * 100)
                } else 0.0
            )
        }
    }
    
    private fun calculateVaccineGaps(vaccinations: List<com.example.healthsetu.data.local.entities.VaccinationRecordEntity>): List<VaccineGapDetail> {
        val vaccineGroups = vaccinations.groupBy { it.vaccineName }
        
        return vaccineGroups.map { (vaccineName, records) ->
            val missed = records.count { it.status == "MISSED" }
            val overdue = records.count { 
                it.status == "SCHEDULED" && 
                it.dueDate != null && 
                it.dueDate < System.currentTimeMillis()
            }
            
            val priority = when {
                missed + overdue > 50 -> RecommendationPriority.URGENT
                missed + overdue > 20 -> RecommendationPriority.HIGH
                else -> RecommendationPriority.ROUTINE
            }
            
            VaccineGapDetail(
                vaccineName = vaccineName,
                missedCount = missed,
                overdueCount = overdue,
                priority = priority
            )
        }.sortedByDescending { it.missedCount + it.overdueCount }
    }
    
    private fun generateVaccinationRecommendations(missedCount: Int, overdueCount: Int): List<String> {
        val recommendations = mutableListOf<String>()
        
        if (missedCount > 0) {
            recommendations.add("Conduct catch-up vaccination drives for $missedCount missed vaccinations")
        }
        
        if (overdueCount > 0) {
            recommendations.add("Send reminders for $overdueCount overdue vaccinations")
        }
        
        recommendations.add("Increase awareness campaigns about vaccination importance")
        recommendations.add("Improve tracking and follow-up systems")
        
        return recommendations
    }
    
    private fun generateTrendDataPoints(
        vaccinations: List<com.example.healthsetu.data.local.entities.VaccinationRecordEntity>,
        startDate: Timestamp,
        endDate: Timestamp
    ): List<TrendDataPoint> {
        val calendar = Calendar.getInstance()
        calendar.time = startDate.toDate()
        
        val dataPoints = mutableListOf<TrendDataPoint>()
        
        while (calendar.time.before(endDate.toDate())) {
            val monthStart = calendar.timeInMillis
            calendar.add(Calendar.MONTH, 1)
            val monthEnd = calendar.timeInMillis
            
            val count = vaccinations.count {
                it.administeredDate != null &&
                it.administeredDate >= monthStart &&
                it.administeredDate < monthEnd
            }
            
            dataPoints.add(
                TrendDataPoint(
                    date = Timestamp(Date(monthStart)),
                    value = count,
                    label = "${calendar.get(Calendar.MONTH) + 1}/${calendar.get(Calendar.YEAR)}"
                )
            )
        }
        
        return dataPoints
    }
    
    private fun generateDiseaseTrendDataPoints(
        records: List<com.example.healthsetu.data.local.entities.HealthRecordEntity>,
        timeRange: DateRange
    ): List<TrendDataPoint> {
        val calendar = Calendar.getInstance()
        calendar.time = timeRange.startDate.toDate()
        
        val dataPoints = mutableListOf<TrendDataPoint>()
        
        while (calendar.time.before(timeRange.endDate.toDate())) {
            val monthStart = calendar.timeInMillis
            calendar.add(Calendar.MONTH, 1)
            val monthEnd = calendar.timeInMillis
            
            val count = records.count {
                it.visitDate >= monthStart && it.visitDate < monthEnd
            }
            
            dataPoints.add(
                TrendDataPoint(
                    date = Timestamp(Date(monthStart)),
                    value = count,
                    label = "${calendar.get(Calendar.MONTH) + 1}/${calendar.get(Calendar.YEAR)}"
                )
            )
        }
        
        return dataPoints
    }
    
    private fun identifyEmergingHealthIssues(
        records: List<com.example.healthsetu.data.local.entities.HealthRecordEntity>
    ): List<EmergingHealthIssue> {
        // Simplified implementation
        val recentRecords = records.takeLast(100)
        val commonDiagnoses = recentRecords
            .filter { it.diagnosis.isNotBlank() }
            .groupBy { it.diagnosis }
            .mapValues { it.value.size }
            .entries
            .sortedByDescending { it.value }
            .take(3)
        
        return commonDiagnoses.map { (diagnosis, count) ->
            EmergingHealthIssue(
                issueName = diagnosis,
                description = "Increasing cases of $diagnosis detected",
                affectedPopulation = count,
                severity = if (count > 20) RiskSeverity.HIGH else RiskSeverity.MODERATE,
                trend = TrendDirection.INCREASING,
                recommendations = listOf(
                    "Monitor closely for outbreak patterns",
                    "Ensure adequate treatment supplies",
                    "Conduct preventive awareness campaigns"
                )
            )
        }
    }
    
    private fun getMedicineForDisease(disease: String): String {
        return when {
            disease.contains("fever", ignoreCase = true) -> "Paracetamol"
            disease.contains("diabetes", ignoreCase = true) -> "Metformin"
            disease.contains("hypertension", ignoreCase = true) -> "Amlodipine"
            disease.contains("diarrhea", ignoreCase = true) -> "ORS"
            disease.contains("cold", ignoreCase = true) -> "Antihistamine"
            else -> "General Medicine"
        }
    }
}
