package com.example.healthsetu.services

import com.example.healthsetu.data.local.dao.HealthRecordDao
import com.example.healthsetu.data.local.dao.VillagerDao
import com.example.healthsetu.data.local.converters.HealthRecordConverters
import com.example.healthsetu.firebase.FirebaseManager
import com.example.healthsetu.models.*
import com.google.firebase.Timestamp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Implementation of HealthRecordsService
 * Handles health records operations with offline-first architecture and vital signs validation
 * Requirements: 2.2, 2.4, 2.5
 */
@Singleton
class HealthRecordsServiceImpl @Inject constructor(
    private val healthRecordDao: HealthRecordDao,
    private val villagerDao: VillagerDao
) : HealthRecordsService {
    
    override suspend fun createHealthRecord(record: HealthRecord): Result<HealthRecord> {
        return try {
            // Validate the health record
            val validation = validateHealthRecord(record)
            if (!validation.isValid) {
                return Result.Error(
                    IllegalArgumentException("Invalid health record data"),
                    "Validation failed: ${validation.errors.joinToString(", ")}"
                )
            }
            
            // Validate vital signs if present
            record.vitalSigns?.let { vitals ->
                val vitalValidation = validateVitalSigns(vitals)
                if (!vitalValidation.isValid) {
                    return Result.Error(
                        IllegalArgumentException("Invalid vital signs"),
                        "Vital signs validation failed: ${vitalValidation.errors.joinToString(", ")}"
                    )
                }
            }
            
            // Assess risk level based on vital signs and symptoms
            val assessedRecord = assessRiskLevel(record)
            
            // Convert to entity and save to local database
            val entity = HealthRecordConverters.healthRecordToEntity(assessedRecord)
            healthRecordDao.insertHealthRecord(entity)
            
            // Save to Firestore
            try {
                FirebaseManager.getInstance()
                    .getCollection(FirebaseManager.Collections.HEALTH_RECORDS)
                    .document(assessedRecord.recordId)
                    .set(assessedRecord)
                    .await()
                
                android.util.Log.d("HealthRecordsService", "Health record saved to Firestore: ${assessedRecord.recordId}")
            } catch (e: Exception) {
                android.util.Log.e("HealthRecordsService", "Failed to save to Firestore, will sync later", e)
                // Mark for sync later
                healthRecordDao.markHealthRecordForSync(assessedRecord.recordId, System.currentTimeMillis())
            }
            
            // Update villager's high-risk status if needed
            if (assessedRecord.riskLevel in listOf(RiskLevel.HIGH, RiskLevel.CRITICAL)) {
                updateVillagerRiskStatus(assessedRecord.patientId, true)
            }
            
            Result.Success(assessedRecord)
        } catch (e: Exception) {
            Result.Error(e, "Failed to create health record: ${e.message}")
        }
    }
    
    override suspend fun updateHealthRecord(record: HealthRecord): Result<HealthRecord> {
        return try {
            // Validate the updated record
            val validation = validateHealthRecord(record)
            if (!validation.isValid) {
                return Result.Error(
                    IllegalArgumentException("Invalid health record data"),
                    "Validation failed: ${validation.errors.joinToString(", ")}"
                )
            }
            
            // Validate vital signs if present
            record.vitalSigns?.let { vitals ->
                val vitalValidation = validateVitalSigns(vitals)
                if (!vitalValidation.isValid) {
                    return Result.Error(
                        IllegalArgumentException("Invalid vital signs"),
                        "Vital signs validation failed: ${vitalValidation.errors.joinToString(", ")}"
                    )
                }
            }
            
            // Re-assess risk level
            val assessedRecord = assessRiskLevel(record.copy(updatedAt = Timestamp.now()))
            
            // Convert to entity and update local database
            val entity = HealthRecordConverters.healthRecordToEntity(assessedRecord)
            val rowsUpdated = healthRecordDao.updateHealthRecord(entity)
            
            if (rowsUpdated == 0) {
                return Result.Error(
                    IllegalArgumentException("Health record not found"),
                    "No health record found with ID: ${record.recordId}"
                )
            }
            
            // Update in Firestore
            try {
                FirebaseManager.getInstance()
                    .getCollection(FirebaseManager.Collections.HEALTH_RECORDS)
                    .document(assessedRecord.recordId)
                    .set(assessedRecord)
                    .await()
                
                android.util.Log.d("HealthRecordsService", "Health record updated in Firestore: ${assessedRecord.recordId}")
            } catch (e: Exception) {
                android.util.Log.e("HealthRecordsService", "Failed to update in Firestore, will sync later", e)
                // Mark for sync later
                healthRecordDao.markHealthRecordForSync(assessedRecord.recordId, System.currentTimeMillis())
            }
            
            // Update villager's risk status
            updateVillagerRiskStatusFromRecords(assessedRecord.patientId)
            
            Result.Success(assessedRecord)
        } catch (e: Exception) {
            Result.Error(e, "Failed to update health record: ${e.message}")
        }
    }
    
    override suspend fun getHealthRecord(recordId: String): Result<HealthRecord?> {
        return try {
            val entity = healthRecordDao.getHealthRecordById(recordId)
            val record = entity?.let { HealthRecordConverters.entityToHealthRecord(it) }
            Result.Success(record)
        } catch (e: Exception) {
            Result.Error(e, "Failed to get health record: ${e.message}")
        }
    }
    
    override fun observeHealthRecord(recordId: String): Flow<HealthRecord?> {
        return healthRecordDao.getHealthRecordByIdFlow(recordId).map { entity ->
            entity?.let { HealthRecordConverters.entityToHealthRecord(it) }
        }
    }
    
    override suspend fun getPatientHealthRecords(patientId: String): Result<List<HealthRecord>> {
        return try {
            val entities = healthRecordDao.getHealthRecordsByPatientId(patientId)
            val records = entities.map { HealthRecordConverters.entityToHealthRecord(it) }
            Result.Success(records)
        } catch (e: Exception) {
            Result.Error(e, "Failed to get patient health records: ${e.message}")
        }
    }
    
    override fun observePatientHealthRecords(patientId: String): Flow<List<HealthRecord>> {
        return healthRecordDao.getHealthRecordsByPatientIdFlow(patientId).map { entities ->
            entities.map { HealthRecordConverters.entityToHealthRecord(it) }
        }
    }
    
    override suspend fun getHealthWorkerRecords(healthWorkerId: String): Result<List<HealthRecord>> {
        return try {
            val entities = healthRecordDao.getHealthRecordsByHealthWorker(healthWorkerId)
            val records = entities.map { HealthRecordConverters.entityToHealthRecord(it) }
            Result.Success(records)
        } catch (e: Exception) {
            Result.Error(e, "Failed to get health worker records: ${e.message}")
        }
    }
    
    override suspend fun getRecentHealthRecords(limit: Int): Result<List<HealthRecord>> {
        return try {
            val entities = healthRecordDao.getRecentHealthRecords(limit)
            val records = entities.map { HealthRecordConverters.entityToHealthRecord(it) }
            Result.Success(records)
        } catch (e: Exception) {
            Result.Error(e, "Failed to get recent health records: ${e.message}")
        }
    }
    
    override suspend fun updateVitalSigns(patientId: String, vitals: VitalSigns): Result<HealthRecord> {
        return try {
            // Validate vital signs
            val validation = validateVitalSigns(vitals)
            if (!validation.isValid) {
                return Result.Error(
                    IllegalArgumentException("Invalid vital signs"),
                    "Validation failed: ${validation.errors.joinToString(", ")}"
                )
            }
            
            // Get the latest health record for the patient or create new one
            val patientRecords = healthRecordDao.getHealthRecordsByPatientId(patientId)
            val latestRecord = patientRecords.firstOrNull()?.let { 
                HealthRecordConverters.entityToHealthRecord(it) 
            }
            
            val recordToSave = if (latestRecord != null) {
                // Update existing record with new vital signs
                latestRecord.copy(
                    vitalSigns = vitals,
                    updatedAt = Timestamp.now()
                )
            } else {
                // Create new health record with vital signs
                val currentUserId = FirebaseManager.getInstance().getCurrentUserId() ?: "system"
                HealthRecord(
                    recordId = UUID.randomUUID().toString(),
                    patientId = patientId,
                    healthWorkerId = currentUserId,
                    healthWorkerName = "Health Worker",
                    visitDate = Timestamp.now(),
                    vitalSigns = vitals,
                    visitNotes = "Vital signs recorded",
                    createdAt = Timestamp.now(),
                    updatedAt = Timestamp.now()
                )
            }
            
            // Re-assess risk level based on new vitals
            val assessedRecord = assessRiskLevel(recordToSave)
            
            // Update or create the record
            if (latestRecord != null) {
                updateHealthRecord(assessedRecord)
            } else {
                createHealthRecord(assessedRecord)
            }
        } catch (e: Exception) {
            Result.Error(e, "Failed to update vital signs: ${e.message}")
        }
    }
    
    override suspend fun addMedicalHistory(patientId: String, history: MedicalHistoryEntry): Result<HealthRecord> {
        return try {
            // Validate medical history entry
            val validation = history.validate()
            if (!validation.isValid) {
                return Result.Error(
                    IllegalArgumentException("Invalid medical history entry"),
                    "Validation failed: ${validation.errors.joinToString(", ")}"
                )
            }
            
            // Get the latest health record for the patient or create a new one
            val patientRecords = healthRecordDao.getHealthRecordsByPatientId(patientId)
            val latestRecord = patientRecords.firstOrNull()?.let { 
                HealthRecordConverters.entityToHealthRecord(it) 
            }
            
            val updatedRecord = if (latestRecord != null) {
                // Add to existing record
                latestRecord.copy(
                    visitNotes = "${latestRecord.visitNotes}\n\nMedical History Added: ${history.condition} - ${history.treatment}",
                    updatedAt = Timestamp.now()
                )
            } else {
                // Create new record for medical history
                HealthRecord(
                    recordId = UUID.randomUUID().toString(),
                    patientId = patientId,
                    healthWorkerId = "system", // System-generated entry
                    healthWorkerName = "Medical History Entry",
                    visitDate = Timestamp.now(),
                    visitNotes = "Medical History: ${history.condition} - ${history.treatment}",
                    diagnosis = history.condition,
                    treatment = history.treatment,
                    createdAt = Timestamp.now(),
                    updatedAt = Timestamp.now()
                )
            }
            
            // Update or create the record
            if (latestRecord != null) {
                updateHealthRecord(updatedRecord)
            } else {
                createHealthRecord(updatedRecord)
            }
        } catch (e: Exception) {
            Result.Error(e, "Failed to add medical history: ${e.message}")
        }
    }
    
    override suspend fun getPatientHistory(patientId: String): Result<List<HealthRecord>> {
        return getPatientHealthRecords(patientId)
    }
    
    override suspend fun flagHighRiskPatient(patientId: String, riskFactors: List<RiskFactor>): Result<HealthRecord> {
        return try {
            // Get the latest health record for the patient
            val patientRecords = healthRecordDao.getHealthRecordsByPatientId(patientId)
            val latestRecord = patientRecords.firstOrNull()?.let { 
                HealthRecordConverters.entityToHealthRecord(it) 
            }
            
            if (latestRecord == null) {
                return Result.Error(
                    IllegalArgumentException("No health record found"),
                    "No existing health record found for patient: $patientId"
                )
            }
            
            // Determine risk level based on risk factors
            val riskLevel = when {
                riskFactors.any { it.severity == RiskSeverity.CRITICAL } -> RiskLevel.CRITICAL
                riskFactors.any { it.severity == RiskSeverity.HIGH } -> RiskLevel.HIGH
                riskFactors.any { it.severity == RiskSeverity.MODERATE } -> RiskLevel.MEDIUM
                else -> RiskLevel.LOW
            }
            
            // Update the record with risk information
            val riskNotes = riskFactors.joinToString("\n") { 
                "${it.type}: ${it.description} (${it.severity})" 
            }
            
            val updatedRecord = latestRecord.copy(
                riskLevel = riskLevel,
                visitNotes = "${latestRecord.visitNotes}\n\nRisk Assessment:\n$riskNotes",
                updatedAt = Timestamp.now()
            )
            
            // Update villager's high-risk status
            updateVillagerRiskStatus(patientId, riskLevel in listOf(RiskLevel.HIGH, RiskLevel.CRITICAL))
            
            updateHealthRecord(updatedRecord)
        } catch (e: Exception) {
            Result.Error(e, "Failed to flag high-risk patient: ${e.message}")
        }
    }
    
    override suspend fun getHighRiskPatients(): Result<List<HealthRecord>> {
        return try {
            val entities = healthRecordDao.getHighRiskHealthRecords()
            val records = entities.map { HealthRecordConverters.entityToHealthRecord(it) }
            Result.Success(records)
        } catch (e: Exception) {
            Result.Error(e, "Failed to get high-risk patients: ${e.message}")
        }
    }
    
    override fun observeHighRiskPatients(): Flow<List<HealthRecord>> {
        return healthRecordDao.getHighRiskHealthRecordsFlow().map { entities ->
            entities.map { HealthRecordConverters.entityToHealthRecord(it) }
        }
    }
    
    override suspend fun getPatientsRequiringFollowUp(): Result<List<HealthRecord>> {
        return try {
            val entities = healthRecordDao.getRecordsRequiringFollowUp()
            val records = entities.map { HealthRecordConverters.entityToHealthRecord(it) }
            Result.Success(records)
        } catch (e: Exception) {
            Result.Error(e, "Failed to get patients requiring follow-up: ${e.message}")
        }
    }
    
    override suspend fun getOverdueFollowUps(): Result<List<HealthRecord>> {
        return try {
            val currentTime = System.currentTimeMillis()
            val entities = healthRecordDao.getOverdueFollowUps(currentTime)
            val records = entities.map { HealthRecordConverters.entityToHealthRecord(it) }
            Result.Success(records)
        } catch (e: Exception) {
            Result.Error(e, "Failed to get overdue follow-ups: ${e.message}")
        }
    }
    
    override suspend fun searchHealthRecords(query: String): Result<List<HealthRecord>> {
        return try {
            // Search by symptoms first
            val symptomEntities = healthRecordDao.getRecordsBySymptom(query)
            val records = symptomEntities.map { HealthRecordConverters.entityToHealthRecord(it) }
            Result.Success(records)
        } catch (e: Exception) {
            Result.Error(e, "Failed to search health records: ${e.message}")
        }
    }
    
    override suspend fun getHealthRecordsByDateRange(
        startDate: Timestamp,
        endDate: Timestamp,
        patientId: String?
    ): Result<List<HealthRecord>> {
        return try {
            val entities = if (patientId != null) {
                healthRecordDao.getPatientHealthRecordsByDateRange(
                    patientId, 
                    startDate.toDate().time, 
                    endDate.toDate().time
                )
            } else {
                healthRecordDao.getHealthRecordsByDateRange(
                    startDate.toDate().time, 
                    endDate.toDate().time
                )
            }
            val records = entities.map { HealthRecordConverters.entityToHealthRecord(it) }
            Result.Success(records)
        } catch (e: Exception) {
            Result.Error(e, "Failed to get health records by date range: ${e.message}")
        }
    }
    
    override suspend fun getRecordsBySymptom(symptom: String, sinceDate: Timestamp?): Result<List<HealthRecord>> {
        return try {
            val entities = if (sinceDate != null) {
                healthRecordDao.getRecentRecordsBySymptom(symptom, sinceDate.toDate().time)
            } else {
                healthRecordDao.getRecordsBySymptom(symptom)
            }
            val records = entities.map { HealthRecordConverters.entityToHealthRecord(it) }
            Result.Success(records)
        } catch (e: Exception) {
            Result.Error(e, "Failed to get records by symptom: ${e.message}")
        }
    }
    
    override suspend fun getPatientsWithAbnormalVitals(): Result<List<HealthRecord>> {
        return try {
            // Get all recent records and filter for abnormal vitals
            val entities = healthRecordDao.getRecentHealthRecords(1000) // Get more records for filtering
            val abnormalRecords = entities.mapNotNull { entity ->
                val record = HealthRecordConverters.entityToHealthRecord(entity)
                if (record.vitalSigns?.isAbnormal() == true) record else null
            }
            Result.Success(abnormalRecords)
        } catch (e: Exception) {
            Result.Error(e, "Failed to get patients with abnormal vitals: ${e.message}")
        }
    }
    
    override suspend fun getPatientsWithHighBloodPressure(): Result<List<HealthRecord>> {
        return try {
            val entities = healthRecordDao.getRecordsWithHighBloodPressure()
            val records = entities.map { HealthRecordConverters.entityToHealthRecord(it) }
            Result.Success(records)
        } catch (e: Exception) {
            Result.Error(e, "Failed to get patients with high blood pressure: ${e.message}")
        }
    }
    
    override suspend fun getPatientsWithHighBloodSugar(): Result<List<HealthRecord>> {
        return try {
            val entities = healthRecordDao.getRecordsWithHighBloodSugar()
            val records = entities.map { HealthRecordConverters.entityToHealthRecord(it) }
            Result.Success(records)
        } catch (e: Exception) {
            Result.Error(e, "Failed to get patients with high blood sugar: ${e.message}")
        }
    }
    
    override suspend fun getPatientsWithFever(): Result<List<HealthRecord>> {
        return try {
            val entities = healthRecordDao.getRecordsWithFever()
            val records = entities.map { HealthRecordConverters.entityToHealthRecord(it) }
            Result.Success(records)
        } catch (e: Exception) {
            Result.Error(e, "Failed to get patients with fever: ${e.message}")
        }
    }
    
    override suspend fun validateVitalSigns(vitals: VitalSigns): VitalSignsValidationResult {
        val errors = mutableListOf<String>()
        val abnormalValues = mutableListOf<AbnormalVitalSign>()
        val criticalValues = mutableListOf<AbnormalVitalSign>()
        
        // Validate and check for abnormalities
        val basicValidation = vitals.validate()
        errors.addAll(basicValidation.errors)
        
        // Check blood pressure
        vitals.bloodPressure?.let { bp ->
            when (bp.getCategory()) {
                BPCategory.ELEVATED -> {
                    abnormalValues.add(AbnormalVitalSign(
                        vitalType = VitalType.BLOOD_PRESSURE,
                        value = bp.toString(),
                        normalRange = "<120/80 mmHg",
                        severity = AbnormalitySeverity.MILD,
                        recommendation = "Monitor blood pressure regularly, lifestyle modifications recommended"
                    ))
                }
                BPCategory.STAGE_1_HYPERTENSION -> {
                    abnormalValues.add(AbnormalVitalSign(
                        vitalType = VitalType.BLOOD_PRESSURE,
                        value = bp.toString(),
                        normalRange = "<120/80 mmHg",
                        severity = AbnormalitySeverity.MODERATE,
                        recommendation = "Medical consultation recommended, consider antihypertensive therapy"
                    ))
                }
                BPCategory.STAGE_2_HYPERTENSION -> {
                    abnormalValues.add(AbnormalVitalSign(
                        vitalType = VitalType.BLOOD_PRESSURE,
                        value = bp.toString(),
                        normalRange = "<120/80 mmHg",
                        severity = AbnormalitySeverity.SEVERE,
                        recommendation = "Immediate medical attention required, antihypertensive therapy needed"
                    ))
                }
                BPCategory.HYPERTENSIVE_CRISIS -> {
                    criticalValues.add(AbnormalVitalSign(
                        vitalType = VitalType.BLOOD_PRESSURE,
                        value = bp.toString(),
                        normalRange = "<120/80 mmHg",
                        severity = AbnormalitySeverity.CRITICAL,
                        recommendation = "EMERGENCY: Immediate hospitalization required"
                    ))
                }
                else -> { /* Normal */ }
            }
        }
        
        // Check heart rate
        vitals.heartRate?.let { hr ->
            when {
                hr < 60 -> {
                    abnormalValues.add(AbnormalVitalSign(
                        vitalType = VitalType.HEART_RATE,
                        value = "$hr bpm",
                        normalRange = "60-100 bpm",
                        severity = if (hr < 50) AbnormalitySeverity.SEVERE else AbnormalitySeverity.MODERATE,
                        recommendation = if (hr < 50) "Immediate medical evaluation for bradycardia" else "Monitor for symptoms, consider medical evaluation"
                    ))
                }
                hr > 100 -> {
                    val severity = when {
                        hr > 150 -> AbnormalitySeverity.CRITICAL
                        hr > 120 -> AbnormalitySeverity.SEVERE
                        else -> AbnormalitySeverity.MODERATE
                    }
                    abnormalValues.add(AbnormalVitalSign(
                        vitalType = VitalType.HEART_RATE,
                        value = "$hr bpm",
                        normalRange = "60-100 bpm",
                        severity = severity,
                        recommendation = when (severity) {
                            AbnormalitySeverity.CRITICAL -> "EMERGENCY: Immediate medical attention for severe tachycardia"
                            AbnormalitySeverity.SEVERE -> "Urgent medical evaluation required"
                            else -> "Medical consultation recommended"
                        }
                    ))
                    if (severity == AbnormalitySeverity.CRITICAL) {
                        criticalValues.add(abnormalValues.last())
                    }
                }
            }
        }
        
        // Check temperature
        vitals.temperature?.let { temp ->
            when {
                temp >= 39.0 -> {
                    criticalValues.add(AbnormalVitalSign(
                        vitalType = VitalType.TEMPERATURE,
                        value = "${temp}°C",
                        normalRange = "36.1-37.2°C",
                        severity = AbnormalitySeverity.CRITICAL,
                        recommendation = "High fever - immediate medical attention required"
                    ))
                }
                temp >= 37.8 -> {
                    abnormalValues.add(AbnormalVitalSign(
                        vitalType = VitalType.TEMPERATURE,
                        value = "${temp}°C",
                        normalRange = "36.1-37.2°C",
                        severity = AbnormalitySeverity.MODERATE,
                        recommendation = "Fever present - monitor closely, consider medical consultation"
                    ))
                }
                temp <= 35.0 -> {
                    criticalValues.add(AbnormalVitalSign(
                        vitalType = VitalType.TEMPERATURE,
                        value = "${temp}°C",
                        normalRange = "36.1-37.2°C",
                        severity = AbnormalitySeverity.CRITICAL,
                        recommendation = "Hypothermia - immediate medical attention required"
                    ))
                }
            }
        }
        
        // Check blood sugar
        vitals.bloodSugar?.let { bs ->
            when {
                bs >= 250 -> {
                    criticalValues.add(AbnormalVitalSign(
                        vitalType = VitalType.BLOOD_SUGAR,
                        value = "$bs mg/dL",
                        normalRange = "70-140 mg/dL",
                        severity = AbnormalitySeverity.CRITICAL,
                        recommendation = "Severe hyperglycemia - immediate medical attention required"
                    ))
                }
                bs >= 180 -> {
                    abnormalValues.add(AbnormalVitalSign(
                        vitalType = VitalType.BLOOD_SUGAR,
                        value = "$bs mg/dL",
                        normalRange = "70-140 mg/dL",
                        severity = AbnormalitySeverity.SEVERE,
                        recommendation = "High blood sugar - medical consultation required"
                    ))
                }
                bs < 60 -> {
                    criticalValues.add(AbnormalVitalSign(
                        vitalType = VitalType.BLOOD_SUGAR,
                        value = "$bs mg/dL",
                        normalRange = "70-140 mg/dL",
                        severity = AbnormalitySeverity.CRITICAL,
                        recommendation = "Hypoglycemia - immediate treatment required"
                    ))
                }
            }
        }
        
        // Check oxygen saturation
        vitals.oxygenSaturation?.let { os ->
            when {
                os < 90 -> {
                    criticalValues.add(AbnormalVitalSign(
                        vitalType = VitalType.OXYGEN_SATURATION,
                        value = "$os%",
                        normalRange = "95-100%",
                        severity = AbnormalitySeverity.CRITICAL,
                        recommendation = "Severe hypoxemia - immediate oxygen therapy required"
                    ))
                }
                os < 95 -> {
                    abnormalValues.add(AbnormalVitalSign(
                        vitalType = VitalType.OXYGEN_SATURATION,
                        value = "$os%",
                        normalRange = "95-100%",
                        severity = AbnormalitySeverity.MODERATE,
                        recommendation = "Low oxygen saturation - medical evaluation required"
                    ))
                }
            }
        }
        
        // Determine overall risk level
        val riskLevel = when {
            criticalValues.isNotEmpty() -> RiskLevel.CRITICAL
            abnormalValues.any { it.severity == AbnormalitySeverity.SEVERE } -> RiskLevel.HIGH
            abnormalValues.any { it.severity == AbnormalitySeverity.MODERATE } -> RiskLevel.MEDIUM
            else -> RiskLevel.LOW
        }
        
        return VitalSignsValidationResult(
            isValid = errors.isEmpty(),
            errors = errors,
            abnormalValues = abnormalValues,
            criticalValues = criticalValues,
            riskLevel = riskLevel
        )
    }
    
    override suspend fun validateHealthRecord(record: HealthRecord): ValidationResult {
        return record.validate()
    }
    
    override suspend fun getEmergencyMedicalSummary(patientId: String): Result<EmergencyMedicalSummary?> {
        return try {
            val patientRecords = healthRecordDao.getHealthRecordsByPatientId(patientId)
            val latestRecord = patientRecords.firstOrNull()?.let { 
                HealthRecordConverters.entityToHealthRecord(it) 
            }
            
            val summary = latestRecord?.getEmergencySummary()
            Result.Success(summary)
        } catch (e: Exception) {
            Result.Error(e, "Failed to get emergency medical summary: ${e.message}")
        }
    }
    
    override suspend fun syncHealthRecord(recordId: String): Result<HealthRecord> {
        return try {
            // Mark record for sync
            val currentTime = System.currentTimeMillis()
            healthRecordDao.markHealthRecordForSync(recordId, currentTime)
            
            // Get the updated record
            val entity = healthRecordDao.getHealthRecordById(recordId)
            val record = entity?.let { HealthRecordConverters.entityToHealthRecord(it) }
            
            if (record != null) {
                Result.Success(record)
            } else {
                Result.Error(
                    IllegalArgumentException("Health record not found"),
                    "No health record found with ID: $recordId"
                )
            }
        } catch (e: Exception) {
            Result.Error(e, "Failed to sync health record: ${e.message}")
        }
    }
    
    override suspend fun syncAllHealthRecords(): Result<Int> {
        return try {
            val recordsNeedingSync = healthRecordDao.getHealthRecordsNeedingSync()
            // In a real implementation, this would sync with Firebase
            // For now, just mark them as synced
            val currentTime = System.currentTimeMillis()
            recordsNeedingSync.forEach { entity ->
                healthRecordDao.markHealthRecordSynced(entity.recordId, currentTime)
            }
            Result.Success(recordsNeedingSync.size)
        } catch (e: Exception) {
            Result.Error(e, "Failed to sync all health records: ${e.message}")
        }
    }
    
    override suspend fun deleteHealthRecord(recordId: String): Result<Boolean> {
        return try {
            val currentTime = System.currentTimeMillis()
            val rowsAffected = healthRecordDao.softDeleteHealthRecord(recordId, currentTime)
            Result.Success(rowsAffected > 0)
        } catch (e: Exception) {
            Result.Error(e, "Failed to delete health record: ${e.message}")
        }
    }
    
    override suspend fun getHealthRecordStatistics(): Result<HealthRecordStatistics> {
        return try {
            val totalRecords = healthRecordDao.getTotalHealthRecordCount()
            val thirtyDaysAgo = System.currentTimeMillis() - (30 * 24 * 60 * 60 * 1000L)
            val recordsThisMonth = healthRecordDao.getHealthRecordCountSince(thirtyDaysAgo)
            val highRiskRecords = healthRecordDao.getHighRiskHealthRecords()
            val followUpRecords = healthRecordDao.getRecordsRequiringFollowUp()
            val riskDistribution = healthRecordDao.getRiskLevelDistribution()
            
            val statistics = HealthRecordStatistics(
                totalRecords = totalRecords,
                recordsThisMonth = recordsThisMonth,
                highRiskPatients = highRiskRecords.size,
                pendingFollowUps = followUpRecords.size,
                riskLevelDistribution = riskDistribution.associate { 
                    RiskLevel.valueOf(it.risk_level) to it.count 
                },
                commonSymptoms = emptyList(), // Would need more complex query
                averageVitals = null // Would need more complex calculation
            )
            
            Result.Success(statistics)
        } catch (e: Exception) {
            Result.Error(e, "Failed to get health record statistics: ${e.message}")
        }
    }
    
    // Private helper methods
    
    private suspend fun assessRiskLevel(record: HealthRecord): HealthRecord {
        var riskLevel = record.riskLevel
        
        // Assess based on vital signs
        record.vitalSigns?.let { vitals ->
            val vitalValidation = validateVitalSigns(vitals)
            if (vitalValidation.riskLevel > riskLevel) {
                riskLevel = vitalValidation.riskLevel
            }
        }
        
        // Assess based on symptoms
        val severeSymptoms = record.symptoms.count { it.severity == SymptomSeverity.SEVERE }
        if (severeSymptoms > 0) {
            riskLevel = maxOf(riskLevel, RiskLevel.HIGH)
        }
        
        return record.copy(riskLevel = riskLevel)
    }
    
    private suspend fun updateVillagerRiskStatus(patientId: String, isHighRisk: Boolean) {
        try {
            val villager = villagerDao.getVillagerById(patientId)
            villager?.let {
                val updatedVillager = it.copy(isHighRisk = isHighRisk)
                villagerDao.updateVillager(updatedVillager)
            }
        } catch (e: Exception) {
            // Log error but don't fail the main operation
        }
    }
    
    private suspend fun updateVillagerRiskStatusFromRecords(patientId: String) {
        try {
            val patientRecords = healthRecordDao.getHealthRecordsByPatientId(patientId)
            val hasHighRisk = patientRecords.any { 
                it.riskLevel in listOf("HIGH", "CRITICAL") 
            }
            updateVillagerRiskStatus(patientId, hasHighRisk)
        } catch (e: Exception) {
            // Log error but don't fail the main operation
        }
    }
}