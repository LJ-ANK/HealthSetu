package com.example.healthsetu.services

import com.example.healthsetu.data.local.dao.VaccinationRecordDao
import com.example.healthsetu.data.local.dao.VillagerDao
import com.example.healthsetu.data.local.entities.VaccinationRecordEntity
import com.example.healthsetu.firebase.FirebaseManager
import com.example.healthsetu.models.*
import com.example.healthsetu.utils.VaccinationRecommendationEngine
import com.example.healthsetu.utils.VaccinationCertificateGenerator
import com.google.firebase.Timestamp
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Implementation of VaccinationTrackingService
 * Handles vaccination schedule management, reminders, and coverage reporting
 * Requirements: 9.2, 9.4, 9.5
 */
@Singleton
class VaccinationTrackingServiceImpl @Inject constructor(
    private val vaccinationRecordDao: VaccinationRecordDao,
    private val villagerDao: VillagerDao,
    private val firebaseManager: FirebaseManager
) : VaccinationTrackingService {
    
    companion object {
        private const val REMINDER_7_DAYS = 7L * 24 * 60 * 60 * 1000 // 7 days in milliseconds
        private const val REMINDER_1_DAY = 1L * 24 * 60 * 60 * 1000 // 1 day in milliseconds
        private const val FCM_TOPIC_VACCINATIONS = "vaccination_reminders"
    }
    
    // Schedule Management
    
    override suspend fun generateImmunizationSchedule(
        patientId: String,
        patientName: String,
        dateOfBirth: Timestamp
    ): Result<ImmunizationSchedule> {
        return try {
            // Get existing vaccination records
            val existingRecords = getVaccinationRecordsForPatient(patientId).getOrNull() ?: emptyList()
            
            // Generate schedule using recommendation engine
            val schedule = VaccinationRecommendationEngine.generateImmunizationSchedule(
                patientId = patientId,
                patientName = patientName,
                dateOfBirth = dateOfBirth,
                existingVaccinations = existingRecords
            )
            
            // Save new scheduled vaccinations to database
            val newScheduledRecords = schedule.scheduledVaccinations.filter { scheduled ->
                existingRecords.none { existing -> 
                    existing.vaccineName == scheduled.vaccineName && 
                    existing.doseNumber == scheduled.doseNumber 
                }
            }
            
            newScheduledRecords.forEach { record ->
                val entity = vaccinationRecordToEntity(record)
                vaccinationRecordDao.insertVaccinationRecord(entity)
            }
            
            Result.Success(schedule)
        } catch (e: Exception) {
            Result.Error(e, "Failed to generate immunization schedule: ${e.message}")
        }
    }
    
    override suspend fun getImmunizationSchedule(patientId: String): Result<ImmunizationSchedule?> {
        return try {
            // Get villager info
            val villagerEntity = villagerDao.getVillagerById(patientId)
            if (villagerEntity == null) {
                return Result.Success(null)
            }
            
            // Get all vaccination records
            val records = getVaccinationRecordsForPatient(patientId).getOrNull() ?: emptyList()
            
            // Categorize records
            val scheduled = records.filter { it.status == VaccinationStatus.SCHEDULED }
            val completed = records.filter { it.status == VaccinationStatus.GIVEN }
            val missed = records.filter { it.status == VaccinationStatus.MISSED }
            val upcoming = scheduled.filter { it.isDueWithinDays(30) && !it.isOverdue() }
            
            // Calculate approximate date of birth from age
            val calendar = java.util.Calendar.getInstance()
            calendar.add(java.util.Calendar.YEAR, -villagerEntity.age)
            val approximateDateOfBirth = Timestamp(calendar.time)
            
            val schedule = ImmunizationSchedule(
                patientId = patientId,
                patientName = villagerEntity.name,
                dateOfBirth = approximateDateOfBirth,
                scheduledVaccinations = scheduled,
                completedVaccinations = completed,
                missedVaccinations = missed,
                upcomingVaccinations = upcoming,
                createdAt = Timestamp.now(),
                updatedAt = Timestamp.now()
            )
            
            Result.Success(schedule)
        } catch (e: Exception) {
            Result.Error(e, "Failed to get immunization schedule: ${e.message}")
        }
    }
    
    override suspend fun updateVaccinationRecord(record: VaccinationRecord): Result<VaccinationRecord> {
        return try {
            val entity = vaccinationRecordToEntity(record)
            vaccinationRecordDao.updateVaccinationRecord(entity)
            Result.Success(record)
        } catch (e: Exception) {
            Result.Error(e, "Failed to update vaccination record: ${e.message}")
        }
    }
    
    override suspend fun recordVaccinationGiven(
        recordId: String,
        administeredDate: Timestamp,
        administeredBy: String,
        administeredByName: String,
        healthFacility: String,
        batchNumber: String,
        manufacturer: String,
        siteOfInjection: InjectionSite,
        notes: String
    ): Result<VaccinationRecord> {
        return try {
            // Update the record in database
            vaccinationRecordDao.recordVaccinationGiven(
                recordId = recordId,
                vaccinationDate = administeredDate.toDate().time,
                healthWorkerId = administeredBy,
                batchNumber = batchNumber,
                manufacturer = manufacturer,
                siteOfInjection = siteOfInjection.name,
                notes = notes,
                timestamp = System.currentTimeMillis()
            )
            
            // Get the updated record
            val entity = vaccinationRecordDao.getVaccinationRecordById(recordId)
            if (entity == null) {
                return Result.Error(
                    IllegalStateException("Record not found"),
                    "Vaccination record $recordId not found after update"
                )
            }
            
            val record = entityToVaccinationRecord(entity)
            Result.Success(record)
        } catch (e: Exception) {
            Result.Error(e, "Failed to record vaccination: ${e.message}")
        }
    }
    
    override suspend fun markVaccinationMissed(
        recordId: String,
        reason: String
    ): Result<VaccinationRecord> {
        return try {
            vaccinationRecordDao.markVaccinationMissed(
                recordId = recordId,
                notes = reason,
                timestamp = System.currentTimeMillis()
            )
            
            val entity = vaccinationRecordDao.getVaccinationRecordById(recordId)
            if (entity == null) {
                return Result.Error(
                    IllegalStateException("Record not found"),
                    "Vaccination record $recordId not found after update"
                )
            }
            
            val record = entityToVaccinationRecord(entity)
            Result.Success(record)
        } catch (e: Exception) {
            Result.Error(e, "Failed to mark vaccination as missed: ${e.message}")
        }
    }
    
    override suspend fun getVaccinationRecordsForPatient(patientId: String): Result<List<VaccinationRecord>> {
        return try {
            val entities = vaccinationRecordDao.getVaccinationRecordsByPatientId(patientId)
            val records = entities.map { entityToVaccinationRecord(it) }
            Result.Success(records)
        } catch (e: Exception) {
            Result.Error(e, "Failed to get vaccination records: ${e.message}")
        }
    }
    
    override fun observeVaccinationRecordsForPatient(patientId: String): Flow<List<VaccinationRecord>> {
        return vaccinationRecordDao.getVaccinationRecordsByPatientIdFlow(patientId)
            .map { entities -> entities.map { entityToVaccinationRecord(it) } }
    }
    
    // Automated Reminder System
    
    override suspend fun sendVaccinationReminders(): Result<Int> {
        return try {
            val currentTime = System.currentTimeMillis()
            val reminderThreshold7Days = currentTime + REMINDER_7_DAYS
            val reminderThreshold1Day = currentTime + REMINDER_1_DAY
            
            // Get vaccinations needing reminders
            val vaccinationsNeedingReminders = vaccinationRecordDao.getVaccinationsNeedingReminders(reminderThreshold7Days)
            
            var sentCount = 0
            
            for (entity in vaccinationsNeedingReminders) {
                val record = entityToVaccinationRecord(entity)
                val daysUntilDue = record.getDaysUntilDue() ?: continue
                
                // Send reminder if within 7 days or 1 day
                if (daysUntilDue <= 7 && daysUntilDue >= 0) {
                    val sent = sendReminderNotification(record, daysUntilDue.toInt())
                    if (sent) {
                        vaccinationRecordDao.markReminderSent(
                            recordId = record.recordId,
                            reminderDate = currentTime
                        )
                        sentCount++
                    }
                }
            }
            
            Result.Success(sentCount)
        } catch (e: Exception) {
            Result.Error(e, "Failed to send vaccination reminders: ${e.message}")
        }
    }
    
    override suspend fun sendVaccinationReminder(recordId: String): Result<Boolean> {
        return try {
            val entity = vaccinationRecordDao.getVaccinationRecordById(recordId)
            if (entity == null) {
                return Result.Error(
                    IllegalArgumentException("Record not found"),
                    "Vaccination record $recordId not found"
                )
            }
            
            val record = entityToVaccinationRecord(entity)
            val daysUntilDue = record.getDaysUntilDue() ?: 0
            
            val sent = sendReminderNotification(record, daysUntilDue.toInt())
            
            if (sent) {
                vaccinationRecordDao.markReminderSent(
                    recordId = recordId,
                    reminderDate = System.currentTimeMillis()
                )
            }
            
            Result.Success(sent)
        } catch (e: Exception) {
            Result.Error(e, "Failed to send vaccination reminder: ${e.message}")
        }
    }
    
    override suspend fun getVaccinationsNeedingReminders(): Result<List<VaccinationRecord>> {
        return try {
            val currentTime = System.currentTimeMillis()
            val reminderThreshold = currentTime + REMINDER_7_DAYS
            
            val entities = vaccinationRecordDao.getVaccinationsNeedingReminders(reminderThreshold)
            val records = entities.map { entityToVaccinationRecord(it) }
            
            Result.Success(records)
        } catch (e: Exception) {
            Result.Error(e, "Failed to get vaccinations needing reminders: ${e.message}")
        }
    }
    
    override suspend fun scheduleAutomatedReminders(patientId: String): Result<Int> {
        return try {
            // Get upcoming vaccinations for patient
            val currentTime = System.currentTimeMillis()
            val thirtyDaysFromNow = currentTime + (30L * 24 * 60 * 60 * 1000)
            
            val entities = vaccinationRecordDao.getUpcomingVaccinationsForPatient(
                patientId = patientId,
                withinDays = thirtyDaysFromNow
            )
            
            // Mark all for reminder scheduling
            entities.forEach { entity ->
                if (!entity.reminderSent) {
                    vaccinationRecordDao.markVaccinationRecordForSync(
                        recordId = entity.recordId,
                        timestamp = currentTime
                    )
                }
            }
            
            Result.Success(entities.size)
        } catch (e: Exception) {
            Result.Error(e, "Failed to schedule automated reminders: ${e.message}")
        }
    }
    
    // Batch Vaccination Processing
    
    override suspend fun processBatchVaccinations(
        vaccinations: List<VaccinationRecord>
    ): Result<BatchVaccinationResult> {
        return try {
            var successCount = 0
            var failureCount = 0
            val errors = mutableListOf<String>()
            
            for (vaccination in vaccinations) {
                try {
                    val entity = vaccinationRecordToEntity(vaccination)
                    vaccinationRecordDao.insertVaccinationRecord(entity)
                    successCount++
                } catch (e: Exception) {
                    failureCount++
                    errors.add("Failed to process vaccination ${vaccination.recordId}: ${e.message}")
                }
            }
            
            val result = BatchVaccinationResult(
                totalProcessed = vaccinations.size,
                successCount = successCount,
                failureCount = failureCount,
                errors = errors
            )
            
            Result.Success(result)
        } catch (e: Exception) {
            Result.Error(e, "Failed to process batch vaccinations: ${e.message}")
        }
    }
    
    override suspend fun recordVaccinationDrive(
        driveName: String,
        driveDate: Timestamp,
        location: String,
        vaccinations: List<VaccinationRecord>
    ): Result<VaccinationDriveResult> {
        return try {
            val driveId = UUID.randomUUID().toString()
            var successfulVaccinations = 0
            var failedVaccinations = 0
            val errors = mutableListOf<String>()
            
            // Process each vaccination
            for (vaccination in vaccinations) {
                try {
                    // Mark vaccination as part of this drive
                    val driveVaccination = vaccination.copy(
                        notes = "${vaccination.notes}\nDrive: $driveName at $location"
                    )
                    
                    val entity = vaccinationRecordToEntity(driveVaccination)
                    vaccinationRecordDao.insertVaccinationRecord(entity)
                    successfulVaccinations++
                } catch (e: Exception) {
                    failedVaccinations++
                    errors.add("Failed to record vaccination for patient ${vaccination.patientId}: ${e.message}")
                }
            }
            
            // Store drive information in Firestore
            val driveData = mapOf(
                "driveId" to driveId,
                "driveName" to driveName,
                "driveDate" to driveDate,
                "location" to location,
                "totalVaccinations" to vaccinations.size,
                "successfulVaccinations" to successfulVaccinations,
                "failedVaccinations" to failedVaccinations,
                "createdAt" to Timestamp.now()
            )
            
            firebaseManager.getCollection("vaccination_drives")
                .document(driveId)
                .set(driveData)
                .await()
            
            val result = VaccinationDriveResult(
                driveId = driveId,
                driveName = driveName,
                driveDate = driveDate,
                location = location,
                totalVaccinations = vaccinations.size,
                successfulVaccinations = successfulVaccinations,
                failedVaccinations = failedVaccinations,
                errors = errors
            )
            
            Result.Success(result)
        } catch (e: Exception) {
            Result.Error(e, "Failed to record vaccination drive: ${e.message}")
        }
    }
    
    override suspend fun getVaccinationsByBatch(batchNumber: String): Result<List<VaccinationRecord>> {
        return try {
            val entities = vaccinationRecordDao.getVaccinationRecordsByBatch(batchNumber)
            val records = entities.map { entityToVaccinationRecord(it) }
            Result.Success(records)
        } catch (e: Exception) {
            Result.Error(e, "Failed to get vaccinations by batch: ${e.message}")
        }
    }
    
    // Coverage Rate Calculation and Reporting
    
    override suspend fun calculateVaccinationCoverage(vaccineName: String): Result<VaccinationCoverageReport> {
        return try {
            val totalScheduled = vaccinationRecordDao.getTotalVaccinationScheduleCount(vaccineName)
            val totalGiven = vaccinationRecordDao.getVaccinationCoverageCount(vaccineName)
            
            // Get missed count
            val allRecords = vaccinationRecordDao.getVaccinationRecordsByVaccine(vaccineName)
            val totalMissed = allRecords.count { it.status == "MISSED" }
            
            val coveragePercentage = if (totalScheduled > 0) {
                (totalGiven.toDouble() / totalScheduled.toDouble()) * 100.0
            } else {
                0.0
            }
            
            val report = VaccinationCoverageReport(
                vaccineName = vaccineName,
                totalScheduled = totalScheduled,
                totalGiven = totalGiven,
                totalMissed = totalMissed,
                coveragePercentage = coveragePercentage
            )
            
            Result.Success(report)
        } catch (e: Exception) {
            Result.Error(e, "Failed to calculate vaccination coverage: ${e.message}")
        }
    }
    
    override suspend fun calculateOverallVaccinationCoverage(): Result<OverallCoverageReport> {
        return try {
            val coverageData = vaccinationRecordDao.getVaccinationCoverageByVaccine()
            
            val coverageReports = coverageData.map { data ->
                val coveragePercentage = if (data.total_count > 0) {
                    (data.given_count.toDouble() / data.total_count.toDouble()) * 100.0
                } else {
                    0.0
                }
                
                VaccinationCoverageReport(
                    vaccineName = data.vaccine_name,
                    totalScheduled = data.total_count,
                    totalGiven = data.given_count,
                    totalMissed = data.total_count - data.given_count,
                    coveragePercentage = coveragePercentage
                )
            }
            
            val totalScheduled = coverageData.sumOf { it.total_count }
            val totalGiven = coverageData.sumOf { it.given_count }
            val totalMissed = totalScheduled - totalGiven
            
            val overallCoveragePercentage = if (totalScheduled > 0) {
                (totalGiven.toDouble() / totalScheduled.toDouble()) * 100.0
            } else {
                0.0
            }
            
            val report = OverallCoverageReport(
                totalVaccines = coverageData.size,
                totalScheduled = totalScheduled,
                totalGiven = totalGiven,
                totalMissed = totalMissed,
                overallCoveragePercentage = overallCoveragePercentage,
                coverageByVaccine = coverageReports
            )
            
            Result.Success(report)
        } catch (e: Exception) {
            Result.Error(e, "Failed to calculate overall vaccination coverage: ${e.message}")
        }
    }
    
    override suspend fun getVaccinationCoverageByAgeGroup(
        minAge: Int,
        maxAge: Int
    ): Result<AgeGroupCoverageReport> {
        return try {
            val entities = vaccinationRecordDao.getVaccinationRecordsByAgeGroup(minAge, maxAge)
            
            // Get unique patients
            val patientIds = entities.map { it.patientId }.distinct()
            val totalChildren = patientIds.size
            
            // Calculate vaccination status for each patient
            var fullyVaccinated = 0
            var partiallyVaccinated = 0
            var notVaccinated = 0
            
            for (patientId in patientIds) {
                val patientRecords = entities.filter { it.patientId == patientId }
                val givenCount = patientRecords.count { it.status == "GIVEN" }
                val totalCount = patientRecords.size
                
                when {
                    givenCount == 0 -> notVaccinated++
                    givenCount == totalCount -> fullyVaccinated++
                    else -> partiallyVaccinated++
                }
            }
            
            val coveragePercentage = if (totalChildren > 0) {
                (fullyVaccinated.toDouble() / totalChildren.toDouble()) * 100.0
            } else {
                0.0
            }
            
            val ageGroupName = when {
                minAge == 0 && maxAge <= 1 -> "Infants (0-1 year)"
                minAge <= 1 && maxAge <= 5 -> "Toddlers (1-5 years)"
                minAge <= 5 && maxAge <= 12 -> "Children (5-12 years)"
                else -> "Age $minAge-$maxAge"
            }
            
            val report = AgeGroupCoverageReport(
                ageGroupName = ageGroupName,
                minAge = minAge,
                maxAge = maxAge,
                totalChildren = totalChildren,
                fullyVaccinated = fullyVaccinated,
                partiallyVaccinated = partiallyVaccinated,
                notVaccinated = notVaccinated,
                coveragePercentage = coveragePercentage
            )
            
            Result.Success(report)
        } catch (e: Exception) {
            Result.Error(e, "Failed to get vaccination coverage by age group: ${e.message}")
        }
    }
    
    override suspend fun identifyChildrenWithMissedVaccinations(): Result<List<MissedVaccinationReport>> {
        return try {
            val missedEntities = vaccinationRecordDao.getMissedVaccinations()
            val overdueEntities = vaccinationRecordDao.getOverdueVaccinations(System.currentTimeMillis())
            
            // Group by patient
            val patientIds = (missedEntities.map { it.patientId } + overdueEntities.map { it.patientId }).distinct()
            
            val reports = mutableListOf<MissedVaccinationReport>()
            
            for (patientId in patientIds) {
                val villagerEntity = villagerDao.getVillagerById(patientId) ?: continue
                
                val missedRecords = missedEntities
                    .filter { it.patientId == patientId }
                    .map { entityToVaccinationRecord(it) }
                
                val overdueRecords = overdueEntities
                    .filter { it.patientId == patientId }
                    .map { entityToVaccinationRecord(it) }
                
                val totalMissed = missedRecords.size + overdueRecords.size
                
                val priority = when {
                    overdueRecords.size >= 3 -> RecommendationPriority.URGENT
                    overdueRecords.size >= 1 -> RecommendationPriority.HIGH
                    missedRecords.size >= 2 -> RecommendationPriority.HIGH
                    else -> RecommendationPriority.ROUTINE
                }
                
                reports.add(
                    MissedVaccinationReport(
                        patientId = patientId,
                        patientName = villagerEntity.name,
                        age = villagerEntity.age,
                        missedVaccinations = missedRecords,
                        overdueVaccinations = overdueRecords,
                        totalMissed = totalMissed,
                        priority = priority
                    )
                )
            }
            
            // Sort by priority and total missed
            val sortedReports = reports.sortedWith(
                compareByDescending<MissedVaccinationReport> { it.priority.ordinal }
                    .thenByDescending { it.totalMissed }
            )
            
            Result.Success(sortedReports)
        } catch (e: Exception) {
            Result.Error(e, "Failed to identify children with missed vaccinations: ${e.message}")
        }
    }
    
    override suspend fun generateVaccinationReport(
        startDate: Timestamp,
        endDate: Timestamp
    ): Result<ComprehensiveVaccinationReport> {
        return try {
            val reportId = UUID.randomUUID().toString()
            
            // Get all vaccinations given in the date range
            val allEntities = vaccinationRecordDao.getVaccinationsDueInRange(
                startDate = startDate.toDate().time,
                endDate = endDate.toDate().time
            )
            
            val givenEntities = allEntities.filter { it.status == "GIVEN" }
            val totalVaccinationsGiven = givenEntities.size
            
            // Get unique patients
            val patientIds = allEntities.map { it.patientId }.distinct()
            val totalPatients = patientIds.size
            
            // Calculate coverage by vaccine
            val coverageByVaccine = vaccinationRecordDao.getVaccinationCoverageByVaccine().map { data ->
                val coveragePercentage = if (data.total_count > 0) {
                    (data.given_count.toDouble() / data.total_count.toDouble()) * 100.0
                } else {
                    0.0
                }
                
                VaccinationCoverageReport(
                    vaccineName = data.vaccine_name,
                    totalScheduled = data.total_count,
                    totalGiven = data.given_count,
                    totalMissed = data.total_count - data.given_count,
                    coveragePercentage = coveragePercentage
                )
            }
            
            // Calculate age group coverage
            val ageGroupCoverage = listOf(
                getVaccinationCoverageByAgeGroup(0, 1).getOrNull(),
                getVaccinationCoverageByAgeGroup(1, 5).getOrNull(),
                getVaccinationCoverageByAgeGroup(5, 12).getOrNull()
            ).filterNotNull()
            
            // Missed vaccinations summary
            val missedEntities = vaccinationRecordDao.getMissedVaccinations()
            val overdueEntities = vaccinationRecordDao.getOverdueVaccinations(System.currentTimeMillis())
            
            val missedByVaccine = missedEntities.groupBy { it.vaccineName }
                .map { (vaccine, records) -> vaccine to records.size }
                .sortedByDescending { it.second }
                .take(5)
            
            val missedVaccinationsSummary = MissedVaccinationsSummary(
                totalMissed = missedEntities.size,
                totalOverdue = overdueEntities.size,
                childrenWithMissedVaccinations = missedEntities.map { it.patientId }.distinct().size,
                topMissedVaccines = missedByVaccine
            )
            
            // Adverse events summary
            val adverseEventsEntities = vaccinationRecordDao.getVaccinationRecordsWithAdverseEvents()
            val adverseEventRecords = adverseEventsEntities.map { entityToVaccinationRecord(it) }
            
            var mildEvents = 0
            var moderateEvents = 0
            var severeEvents = 0
            
            adverseEventRecords.forEach { record ->
                record.adverseEvents.forEach { event ->
                    when (event.severity) {
                        AdverseEventSeverity.MILD -> mildEvents++
                        AdverseEventSeverity.MODERATE -> moderateEvents++
                        AdverseEventSeverity.SEVERE, AdverseEventSeverity.LIFE_THREATENING -> severeEvents++
                    }
                }
            }
            
            val eventsByVaccine = adverseEventRecords.groupBy { it.vaccineName }
                .map { (vaccine, records) -> vaccine to records.sumOf { it.adverseEvents.size } }
                .sortedByDescending { it.second }
            
            val adverseEventsSummary = AdverseEventsSummary(
                totalAdverseEvents = adverseEventRecords.sumOf { it.adverseEvents.size },
                mildEvents = mildEvents,
                moderateEvents = moderateEvents,
                severeEvents = severeEvents,
                eventsByVaccine = eventsByVaccine
            )
            
            val report = ComprehensiveVaccinationReport(
                reportId = reportId,
                startDate = startDate,
                endDate = endDate,
                totalVaccinationsGiven = totalVaccinationsGiven,
                totalPatients = totalPatients,
                coverageByVaccine = coverageByVaccine,
                ageGroupCoverage = ageGroupCoverage,
                missedVaccinationsSummary = missedVaccinationsSummary,
                adverseEventsSummary = adverseEventsSummary
            )
            
            Result.Success(report)
        } catch (e: Exception) {
            Result.Error(e, "Failed to generate vaccination report: ${e.message}")
        }
    }
    
    // Additional Tracking Features
    
    override suspend fun getOverdueVaccinations(): Result<List<VaccinationRecord>> {
        return try {
            val entities = vaccinationRecordDao.getOverdueVaccinations(System.currentTimeMillis())
            val records = entities.map { entityToVaccinationRecord(it) }
            Result.Success(records)
        } catch (e: Exception) {
            Result.Error(e, "Failed to get overdue vaccinations: ${e.message}")
        }
    }
    
    override suspend fun getUpcomingVaccinations(withinDays: Int): Result<List<VaccinationRecord>> {
        return try {
            val currentTime = System.currentTimeMillis()
            val futureTime = currentTime + (withinDays.toLong() * 24 * 60 * 60 * 1000)
            
            val entities = vaccinationRecordDao.getVaccinationsDueInRange(currentTime, futureTime)
            val records = entities
                .filter { it.status == "SCHEDULED" }
                .map { entityToVaccinationRecord(it) }
            
            Result.Success(records)
        } catch (e: Exception) {
            Result.Error(e, "Failed to get upcoming vaccinations: ${e.message}")
        }
    }
    
    override suspend fun recordAdverseEvent(
        recordId: String,
        adverseEvent: AdverseEvent
    ): Result<VaccinationRecord> {
        return try {
            // Get existing record
            val entity = vaccinationRecordDao.getVaccinationRecordById(recordId)
            if (entity == null) {
                return Result.Error(
                    IllegalArgumentException("Record not found"),
                    "Vaccination record $recordId not found"
                )
            }
            
            val record = entityToVaccinationRecord(entity)
            
            // Add adverse event
            val updatedRecord = record.copy(
                adverseEvents = record.adverseEvents + adverseEvent
            )
            
            // Serialize adverse events to JSON
            val adverseEventsJson = com.google.gson.Gson().toJson(updatedRecord.adverseEvents)
            
            vaccinationRecordDao.recordAdverseEvents(
                recordId = recordId,
                adverseEvents = adverseEventsJson,
                timestamp = System.currentTimeMillis()
            )
            
            Result.Success(updatedRecord)
        } catch (e: Exception) {
            Result.Error(e, "Failed to record adverse event: ${e.message}")
        }
    }
    
    override suspend fun getVaccinationsWithAdverseEvents(): Result<List<VaccinationRecord>> {
        return try {
            val entities = vaccinationRecordDao.getVaccinationRecordsWithAdverseEvents()
            val records = entities.map { entityToVaccinationRecord(it) }
            Result.Success(records)
        } catch (e: Exception) {
            Result.Error(e, "Failed to get vaccinations with adverse events: ${e.message}")
        }
    }
    
    override suspend fun generateVaccinationCertificate(
        patientId: String,
        issuedBy: String,
        issuedByName: String,
        healthFacility: String
    ): Result<VaccinationCertificate> {
        return try {
            // Get villager info
            val villagerEntity = villagerDao.getVillagerById(patientId)
            if (villagerEntity == null) {
                return Result.Error(
                    IllegalArgumentException("Patient not found"),
                    "Patient with ID $patientId not found"
                )
            }
            
            // Get completed vaccinations
            val completedRecords = getVaccinationRecordsForPatient(patientId)
                .getOrNull()
                ?.filter { it.status == VaccinationStatus.GIVEN }
                ?: emptyList()
            
            if (completedRecords.isEmpty()) {
                return Result.Error(
                    IllegalStateException("No completed vaccinations"),
                    "Patient has no completed vaccinations to generate certificate"
                )
            }
            
            // Calculate approximate date of birth from age
            val calendar = java.util.Calendar.getInstance()
            calendar.add(java.util.Calendar.YEAR, -villagerEntity.age)
            val approximateDateOfBirth = Timestamp(calendar.time)
            
            // Generate certificate using utility
            val certificate = VaccinationCertificateGenerator.generateCertificate(
                patientId = patientId,
                patientName = villagerEntity.name,
                dateOfBirth = approximateDateOfBirth,
                fatherName = "", // TODO: Get from villager profile
                motherName = "", // TODO: Get from villager profile
                address = villagerEntity.address,
                vaccinationRecords = completedRecords,
                issuedBy = issuedBy,
                issuedByName = issuedByName,
                healthFacility = healthFacility
            )
            
            Result.Success(certificate)
        } catch (e: Exception) {
            Result.Error(e, "Failed to generate vaccination certificate: ${e.message}")
        }
    }
    
    override suspend fun syncVaccinationRecords(): Result<Int> {
        return try {
            val recordsNeedingSync = vaccinationRecordDao.getVaccinationRecordsNeedingSync()
            var syncedCount = 0
            
            for (entity in recordsNeedingSync) {
                try {
                    val record = entityToVaccinationRecord(entity)
                    
                    // Sync to Firestore
                    firebaseManager.getCollection(FirebaseManager.Collections.VACCINATIONS)
                        .document(record.recordId)
                        .set(record)
                        .await()
                    
                    // Mark as synced
                    vaccinationRecordDao.markVaccinationRecordSynced(record.recordId)
                    syncedCount++
                } catch (e: Exception) {
                    firebaseManager.logError(e, "Failed to sync vaccination record ${entity.recordId}")
                }
            }
            
            Result.Success(syncedCount)
        } catch (e: Exception) {
            Result.Error(e, "Failed to sync vaccination records: ${e.message}")
        }
    }
    
    // Helper Methods
    
    /**
     * Sends FCM notification for vaccination reminder
     */
    private suspend fun sendReminderNotification(record: VaccinationRecord, daysUntilDue: Int): Boolean {
        return try {
            // Get patient info
            val villagerEntity = villagerDao.getVillagerById(record.patientId)
            if (villagerEntity == null) {
                return false
            }
            
            // Prepare notification message
            val title = when (daysUntilDue) {
                0 -> "Vaccination Due Today!"
                1 -> "Vaccination Due Tomorrow"
                else -> "Vaccination Reminder"
            }
            
            val body = when (daysUntilDue) {
                0 -> "${record.vaccineName} vaccination is due today for ${villagerEntity.name}"
                1 -> "${record.vaccineName} vaccination is due tomorrow for ${villagerEntity.name}"
                else -> "${record.vaccineName} vaccination is due in $daysUntilDue days for ${villagerEntity.name}"
            }
            
            // Send notification via FCM
            val notificationData = mapOf(
                "type" to "vaccination_reminder",
                "recordId" to record.recordId,
                "patientId" to record.patientId,
                "vaccineName" to record.vaccineName,
                "dueDate" to (record.dueDate?.toDate()?.time?.toString() ?: ""),
                "daysUntilDue" to daysUntilDue.toString()
            )
            
            // Store notification in Firestore for delivery
            val notificationDoc = mapOf(
                "title" to title,
                "body" to body,
                "data" to notificationData,
                "patientId" to record.patientId,
                "type" to "vaccination_reminder",
                "createdAt" to Timestamp.now(),
                "sent" to false
            )
            
            firebaseManager.getCollection(FirebaseManager.Collections.NOTIFICATIONS)
                .add(notificationDoc)
                .await()
            
            true
        } catch (e: Exception) {
            firebaseManager.logError(e, "Failed to send vaccination reminder for record ${record.recordId}")
            false
        }
    }
    
    /**
     * Converts VaccinationRecord to VaccinationRecordEntity
     */
    private fun vaccinationRecordToEntity(record: VaccinationRecord): VaccinationRecordEntity {
        val gson = com.google.gson.Gson()
        
        return VaccinationRecordEntity(
            recordId = record.recordId,
            patientId = record.patientId,
            vaccineName = record.vaccineName,
            vaccineType = record.vaccineType.name,
            doseNumber = record.doseNumber,
            totalDoses = record.totalDoses,
            dueDate = record.dueDate?.toDate()?.time ?: 0L,
            vaccinationDate = record.administeredDate?.toDate()?.time,
            administeredBy = record.administeredBy,
            healthFacility = record.healthFacility,
            batchNumber = record.batchNumber,
            manufacturer = record.manufacturer,
            siteOfInjection = record.siteOfInjection.name,
            status = record.status.name,
            adverseEvents = if (record.adverseEvents.isNotEmpty()) {
                gson.toJson(record.adverseEvents)
            } else {
                null
            },
            notes = record.notes,
            reminderSent = record.reminderSent,
            reminderDate = record.reminderDate?.toDate()?.time,
            certificateGenerated = record.certificateGenerated,
            certificateUrl = record.certificateUrl,
            createdAt = record.createdAt?.toDate()?.time ?: System.currentTimeMillis(),
            updatedAt = record.updatedAt?.toDate()?.time ?: System.currentTimeMillis(),
            needsSync = true,
            syncVersion = record.syncVersion,
            isDeleted = record.isDeleted
        )
    }
    
    /**
     * Converts VaccinationRecordEntity to VaccinationRecord
     */
    private fun entityToVaccinationRecord(entity: VaccinationRecordEntity): VaccinationRecord {
        val gson = com.google.gson.Gson()
        
        // Parse adverse events from JSON
        val adverseEvents = if (!entity.adverseEvents.isNullOrBlank()) {
            try {
                val type = object : com.google.gson.reflect.TypeToken<List<AdverseEvent>>() {}.type
                gson.fromJson<List<AdverseEvent>>(entity.adverseEvents, type)
            } catch (e: Exception) {
                emptyList()
            }
        } else {
            emptyList()
        }
        
        return VaccinationRecord(
            recordId = entity.recordId,
            patientId = entity.patientId,
            vaccineName = entity.vaccineName,
            vaccineType = VaccineCategory.valueOf(entity.vaccineType),
            doseNumber = entity.doseNumber,
            totalDoses = entity.totalDoses,
            dueDate = Timestamp(java.util.Date(entity.dueDate)),
            administeredDate = entity.vaccinationDate?.let { Timestamp(java.util.Date(it)) },
            administeredBy = entity.administeredBy ?: "",
            administeredByName = "", // Not stored in entity
            healthFacility = entity.healthFacility ?: "",
            batchNumber = entity.batchNumber ?: "",
            manufacturer = entity.manufacturer ?: "",
            siteOfInjection = InjectionSite.valueOf(entity.siteOfInjection ?: "LEFT_ARM"),
            status = VaccinationStatus.valueOf(entity.status),
            adverseEvents = adverseEvents,
            notes = entity.notes ?: "",
            reminderSent = entity.reminderSent,
            reminderDate = entity.reminderDate?.let { Timestamp(java.util.Date(it)) },
            certificateGenerated = entity.certificateGenerated,
            certificateUrl = entity.certificateUrl ?: "",
            createdAt = Timestamp(java.util.Date(entity.createdAt)),
            updatedAt = Timestamp(java.util.Date(entity.updatedAt)),
            syncVersion = entity.syncVersion,
            isDeleted = entity.isDeleted
        )
    }
}
