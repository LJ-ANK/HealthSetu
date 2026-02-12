package com.example.healthsetu.data.local.converters

import androidx.room.TypeConverter
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.example.healthsetu.models.*
import com.example.healthsetu.data.local.entities.HealthRecordEntity
import com.google.firebase.Timestamp
import java.util.Date
import com.example.healthsetu.models.RiskLevel as ModelRiskLevel

/**
 * Room database type converters for complex health record data types
 * Handles JSON serialization/deserialization for lists and complex objects
 * Also provides entity-to-model conversion methods
 */
class HealthRecordConverters {
    
    private val gson = Gson()
    
    // Symptom list converters
    @TypeConverter
    fun fromSymptomList(symptoms: List<Symptom>?): String? {
        return symptoms?.let { gson.toJson(it) }
    }
    
    @TypeConverter
    fun toSymptomList(symptomsJson: String?): List<Symptom>? {
        return symptomsJson?.let {
            val type = object : TypeToken<List<Symptom>>() {}.type
            gson.fromJson(it, type)
        }
    }
    
    // Prescription list converters
    @TypeConverter
    fun fromPrescriptionList(prescriptions: List<Prescription>?): String? {
        return prescriptions?.let { gson.toJson(it) }
    }
    
    @TypeConverter
    fun toPrescriptionList(prescriptionsJson: String?): List<Prescription>? {
        return prescriptionsJson?.let {
            val type = object : TypeToken<List<Prescription>>() {}.type
            gson.fromJson(it, type)
        }
    }
    
    // Lab result list converters
    @TypeConverter
    fun fromLabResultList(labResults: List<LabResult>?): String? {
        return labResults?.let { gson.toJson(it) }
    }
    
    @TypeConverter
    fun toLabResultList(labResultsJson: String?): List<LabResult>? {
        return labResultsJson?.let {
            val type = object : TypeToken<List<LabResult>>() {}.type
            gson.fromJson(it, type)
        }
    }
    
    // Medical history entry list converters
    @TypeConverter
    fun fromMedicalHistoryList(history: List<MedicalHistoryEntry>?): String? {
        return history?.let { gson.toJson(it) }
    }
    
    @TypeConverter
    fun toMedicalHistoryList(historyJson: String?): List<MedicalHistoryEntry>? {
        return historyJson?.let {
            val type = object : TypeToken<List<MedicalHistoryEntry>>() {}.type
            gson.fromJson(it, type)
        }
    }
    
    // VitalSigns converter
    @TypeConverter
    fun fromVitalSigns(vitalSigns: VitalSigns?): String? {
        return vitalSigns?.let { gson.toJson(it) }
    }
    
    @TypeConverter
    fun toVitalSigns(vitalSignsJson: String?): VitalSigns? {
        return vitalSignsJson?.let { gson.fromJson(it, VitalSigns::class.java) }
    }
    
    // BloodPressure converter
    @TypeConverter
    fun fromBloodPressure(bloodPressure: BloodPressure?): String? {
        return bloodPressure?.let { gson.toJson(it) }
    }
    
    @TypeConverter
    fun toBloodPressure(bloodPressureJson: String?): BloodPressure? {
        return bloodPressureJson?.let { gson.fromJson(it, BloodPressure::class.java) }
    }
    
    // Enum converters for health records
    @TypeConverter
    fun fromRiskLevel(riskLevel: ModelRiskLevel?): String? {
        return riskLevel?.name
    }
    
    @TypeConverter
    fun toRiskLevel(riskLevelString: String?): ModelRiskLevel? {
        return riskLevelString?.let { ModelRiskLevel.valueOf(it) }
    }
    
    @TypeConverter
    fun fromSymptomSeverity(severity: SymptomSeverity?): String? {
        return severity?.name
    }
    
    @TypeConverter
    fun toSymptomSeverity(severityString: String?): SymptomSeverity? {
        return severityString?.let { SymptomSeverity.valueOf(it) }
    }
    
    @TypeConverter
    fun fromLabTestType(testType: LabTestType?): String? {
        return testType?.name
    }
    
    @TypeConverter
    fun toLabTestType(testTypeString: String?): LabTestType? {
        return testTypeString?.let { LabTestType.valueOf(it) }
    }
    
    @TypeConverter
    fun fromBPMeasurementMethod(method: BPMeasurementMethod?): String? {
        return method?.name
    }
    
    @TypeConverter
    fun toBPMeasurementMethod(methodString: String?): BPMeasurementMethod? {
        return methodString?.let { BPMeasurementMethod.valueOf(it) }
    }
    
    @TypeConverter
    fun fromBPCategory(category: BPCategory?): String? {
        return category?.name
    }
    
    @TypeConverter
    fun toBPCategory(categoryString: String?): BPCategory? {
        return categoryString?.let { BPCategory.valueOf(it) }
    }
    
    companion object {
        private val gson = Gson()
        
        /**
         * Converts HealthRecord model to HealthRecordEntity for database storage
         */
        fun healthRecordToEntity(record: HealthRecord): HealthRecordEntity {
            return HealthRecordEntity(
                recordId = record.recordId,
                patientId = record.patientId,
                healthWorkerId = record.healthWorkerId,
                healthWorkerName = record.healthWorkerName,
                visitDate = record.visitDate?.toDate()?.time ?: System.currentTimeMillis(),
                
                // Vital Signs
                systolicBP = record.vitalSigns?.bloodPressure?.systolic,
                diastolicBP = record.vitalSigns?.bloodPressure?.diastolic,
                bpMeasurementMethod = record.vitalSigns?.bloodPressure?.measurementMethod?.name,
                heartRate = record.vitalSigns?.heartRate,
                temperature = record.vitalSigns?.temperature,
                weight = record.vitalSigns?.weight,
                height = record.vitalSigns?.height,
                bloodSugar = record.vitalSigns?.bloodSugar,
                oxygenSaturation = record.vitalSigns?.oxygenSaturation,
                respiratoryRate = record.vitalSigns?.respiratoryRate,
                vitalSignsNotes = record.vitalSigns?.notes,
                vitalSignsRecordedAt = record.vitalSigns?.recordedAt?.toDate()?.time,
                
                // Clinical Data
                symptoms = gson.toJson(record.symptoms),
                diagnosis = record.diagnosis,
                treatment = record.treatment,
                visitNotes = record.visitNotes,
                riskLevel = record.riskLevel.name,
                followUpRequired = record.followUpRequired,
                followUpDate = record.followUpDate?.toDate()?.time,
                
                // Related Data
                prescriptions = gson.toJson(record.prescriptions),
                labResults = gson.toJson(record.labResults),
                
                // Metadata
                createdAt = record.createdAt?.toDate()?.time ?: System.currentTimeMillis(),
                updatedAt = record.updatedAt?.toDate()?.time ?: System.currentTimeMillis(),
                needsSync = true, // New records need sync
                lastModified = System.currentTimeMillis(),
                isDeleted = record.isDeleted,
                syncVersion = record.syncVersion
            )
        }
        
        /**
         * Converts HealthRecordEntity from database to HealthRecord model
         */
        fun entityToHealthRecord(entity: HealthRecordEntity): HealthRecord {
            // Parse JSON fields
            val symptoms = try {
                val type = object : TypeToken<List<Symptom>>() {}.type
                gson.fromJson<List<Symptom>>(entity.symptoms, type) ?: emptyList()
            } catch (e: Exception) {
                emptyList<Symptom>()
            }
            
            val prescriptions = try {
                val type = object : TypeToken<List<Prescription>>() {}.type
                gson.fromJson<List<Prescription>>(entity.prescriptions, type) ?: emptyList()
            } catch (e: Exception) {
                emptyList<Prescription>()
            }
            
            val labResults = try {
                val type = object : TypeToken<List<LabResult>>() {}.type
                gson.fromJson<List<LabResult>>(entity.labResults, type) ?: emptyList()
            } catch (e: Exception) {
                emptyList<LabResult>()
            }
            
            // Reconstruct vital signs
            val vitalSigns = if (entity.systolicBP != null || entity.heartRate != null || 
                                entity.temperature != null || entity.weight != null ||
                                entity.bloodSugar != null || entity.oxygenSaturation != null) {
                VitalSigns(
                    bloodPressure = if (entity.systolicBP != null && entity.diastolicBP != null) {
                        BloodPressure(
                            systolic = entity.systolicBP,
                            diastolic = entity.diastolicBP,
                            measurementMethod = entity.bpMeasurementMethod?.let { 
                                BPMeasurementMethod.valueOf(it) 
                            } ?: BPMeasurementMethod.MANUAL
                        )
                    } else null,
                    heartRate = entity.heartRate,
                    temperature = entity.temperature,
                    weight = entity.weight,
                    height = entity.height,
                    bloodSugar = entity.bloodSugar,
                    oxygenSaturation = entity.oxygenSaturation,
                    respiratoryRate = entity.respiratoryRate,
                    recordedAt = entity.vitalSignsRecordedAt?.let { Timestamp(Date(it)) },
                    notes = entity.vitalSignsNotes ?: ""
                )
            } else null
            
            return HealthRecord(
                recordId = entity.recordId,
                patientId = entity.patientId,
                healthWorkerId = entity.healthWorkerId,
                healthWorkerName = entity.healthWorkerName,
                visitDate = Timestamp(Date(entity.visitDate)),
                vitalSigns = vitalSigns,
                symptoms = symptoms,
                diagnosis = entity.diagnosis,
                treatment = entity.treatment,
                visitNotes = entity.visitNotes,
                riskLevel = ModelRiskLevel.valueOf(entity.riskLevel),
                followUpRequired = entity.followUpRequired,
                followUpDate = entity.followUpDate?.let { Timestamp(Date(it)) },
                prescriptions = prescriptions,
                labResults = labResults,
                createdAt = Timestamp(Date(entity.createdAt)),
                updatedAt = Timestamp(Date(entity.updatedAt)),
                syncVersion = entity.syncVersion,
                isDeleted = entity.isDeleted
            )
        }
    }
}