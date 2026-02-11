package com.example.healthsetu.models

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.ServerTimestamp
import com.google.gson.annotations.SerializedName
import java.util.UUID

/**
 * Main health record data class representing a complete medical visit/consultation
 * Contains patient information, vital signs, symptoms, diagnosis, and treatment
 */
data class HealthRecord(
    @DocumentId
    val recordId: String = UUID.randomUUID().toString(),
    val patientId: String = "",
    val healthWorkerId: String = "",
    val healthWorkerName: String = "",
    @ServerTimestamp
    val visitDate: Timestamp? = null,
    val vitalSigns: VitalSigns? = null,
    val symptoms: List<Symptom> = emptyList(),
    val diagnosis: String = "",
    val treatment: String = "",
    val visitNotes: String = "",
    val riskLevel: RiskLevel = RiskLevel.LOW,
    val followUpRequired: Boolean = false,
    @ServerTimestamp
    val followUpDate: Timestamp? = null,
    val prescriptions: List<Prescription> = emptyList(),
    val labResults: List<LabResult> = emptyList(),
    @ServerTimestamp
    val createdAt: Timestamp? = null,
    @ServerTimestamp
    val updatedAt: Timestamp? = null,
    val syncVersion: Int = 1,
    val isDeleted: Boolean = false
) {
    /**
     * Validates the health record data
     */
    fun validate(): ValidationResult {
        val errors = mutableListOf<String>()
        
        if (patientId.isBlank()) {
            errors.add("Patient ID is required")
        }
        
        if (healthWorkerId.isBlank()) {
            errors.add("Health worker ID is required")
        }
        
        if (visitDate == null) {
            errors.add("Visit date is required")
        }
        
        // Validate vital signs if present
        vitalSigns?.let { vitals ->
            val vitalsValidation = vitals.validate()
            if (!vitalsValidation.isValid) {
                errors.addAll(vitalsValidation.errors.map { error -> "Vital signs: $error" })
            }
        }
        
        // Validate symptoms
        symptoms.forEachIndexed { index, symptom ->
            val symptomValidation = symptom.validate()
            if (!symptomValidation.isValid) {
                errors.addAll(symptomValidation.errors.map { error -> "Symptom ${index + 1}: $error" })
            }
        }
        
        // Validate prescriptions
        prescriptions.forEachIndexed { index, prescription ->
            val prescriptionValidation = prescription.validate()
            if (!prescriptionValidation.isValid) {
                errors.addAll(prescriptionValidation.errors.map { error -> "Prescription ${index + 1}: $error" })
            }
        }
        
        // Validate lab results
        labResults.forEachIndexed { index, labResult ->
            val labValidation = labResult.validate()
            if (!labValidation.isValid) {
                errors.addAll(labValidation.errors.map { error -> "Lab result ${index + 1}: $error" })
            }
        }
        
        // Validate follow-up logic
        if (followUpRequired && followUpDate == null) {
            errors.add("Follow-up date is required when follow-up is marked as required")
        }
        
        return ValidationResult(errors.isEmpty(), errors)
    }
    
    /**
     * Determines if this record indicates a high-risk patient
     */
    fun isHighRiskRecord(): Boolean {
        return riskLevel in listOf(RiskLevel.HIGH, RiskLevel.CRITICAL) ||
                vitalSigns?.isAbnormal() == true ||
                symptoms.any { it.severity == SymptomSeverity.SEVERE }
    }
    
    /**
     * Gets a summary of critical information for emergency situations
     */
    fun getEmergencySummary(): EmergencyMedicalSummary {
        return EmergencyMedicalSummary(
            patientId = patientId,
            lastVisitDate = visitDate,
            criticalVitals = vitalSigns?.getCriticalValues(),
            severeSymptoms = symptoms.filter { it.severity == SymptomSeverity.SEVERE }.map { it.name },
            riskLevel = riskLevel,
            activePrescriptions = prescriptions.filter { it.isActive }.map { it.medicationName },
            lastDiagnosis = diagnosis.takeIf { it.isNotBlank() }
        )
    }
}

/**
 * Vital signs data class with comprehensive medical measurements
 * Includes validation ranges based on medical standards
 */
data class VitalSigns(
    val bloodPressure: BloodPressure? = null,
    val heartRate: Int? = null, // beats per minute
    val temperature: Double? = null, // Celsius
    val weight: Double? = null, // kg
    val height: Double? = null, // cm
    val bloodSugar: Double? = null, // mg/dL
    val oxygenSaturation: Int? = null, // percentage
    val respiratoryRate: Int? = null, // breaths per minute
    @ServerTimestamp
    val recordedAt: Timestamp? = null,
    val notes: String = ""
) {
    /**
     * Validates vital signs against medical normal ranges
     */
    fun validate(): ValidationResult {
        val errors = mutableListOf<String>()
        
        // Validate blood pressure
        bloodPressure?.let { bp ->
            val bpValidation = bp.validate()
            if (!bpValidation.isValid) {
                errors.addAll(bpValidation.errors)
            }
        }
        
        // Validate heart rate (normal: 60-100 bpm for adults)
        heartRate?.let { hr ->
            if (hr < 30 || hr > 200) {
                errors.add("Heart rate must be between 30-200 bpm")
            }
        }
        
        // Validate temperature (normal: 36.1-37.2°C)
        temperature?.let { temp ->
            if (temp < 30.0 || temp > 45.0) {
                errors.add("Temperature must be between 30-45°C")
            }
        }
        
        // Validate weight (reasonable range: 1-300 kg)
        weight?.let { w ->
            if (w <= 0 || w > 300) {
                errors.add("Weight must be between 1-300 kg")
            }
        }
        
        // Validate height (reasonable range: 30-250 cm)
        height?.let { h ->
            if (h <= 0 || h > 250) {
                errors.add("Height must be between 30-250 cm")
            }
        }
        
        // Validate blood sugar (reasonable range: 50-500 mg/dL)
        bloodSugar?.let { bs ->
            if (bs < 50 || bs > 500) {
                errors.add("Blood sugar must be between 50-500 mg/dL")
            }
        }
        
        // Validate oxygen saturation (normal: 95-100%)
        oxygenSaturation?.let { os ->
            if (os < 70 || os > 100) {
                errors.add("Oxygen saturation must be between 70-100%")
            }
        }
        
        // Validate respiratory rate (normal: 12-20 breaths/min for adults)
        respiratoryRate?.let { rr ->
            if (rr < 5 || rr > 60) {
                errors.add("Respiratory rate must be between 5-60 breaths/min")
            }
        }
        
        return ValidationResult(errors.isEmpty(), errors)
    }
    
    /**
     * Checks if any vital signs are in abnormal/critical ranges
     */
    fun isAbnormal(): Boolean {
        return bloodPressure?.isHypertensive() == true ||
                heartRate?.let { it < 60 || it > 100 } == true ||
                temperature?.let { it < 36.1 || it > 37.2 } == true ||
                bloodSugar?.let { it < 70 || it > 140 } == true ||
                oxygenSaturation?.let { it < 95 } == true ||
                respiratoryRate?.let { it < 12 || it > 20 } == true
    }
    
    /**
     * Gets critical vital signs that need immediate attention
     */
    fun getCriticalValues(): List<String> {
        val critical = mutableListOf<String>()
        
        bloodPressure?.let { bp ->
            if (bp.systolic >= 180 || bp.diastolic >= 110) {
                critical.add("Critical hypertension: ${bp.systolic}/${bp.diastolic}")
            }
        }
        
        heartRate?.let { hr ->
            if (hr < 50 || hr > 120) {
                critical.add("Abnormal heart rate: $hr bpm")
            }
        }
        
        temperature?.let { temp ->
            if (temp >= 39.0 || temp <= 35.0) {
                critical.add("Critical temperature: ${temp}°C")
            }
        }
        
        oxygenSaturation?.let { os ->
            if (os < 90) {
                critical.add("Low oxygen saturation: $os%")
            }
        }
        
        bloodSugar?.let { bs ->
            if (bs < 60 || bs > 250) {
                critical.add("Critical blood sugar: $bs mg/dL")
            }
        }
        
        return critical
    }
}

/**
 * Blood pressure measurement with systolic and diastolic values
 */
data class BloodPressure(
    val systolic: Int,
    val diastolic: Int,
    val measurementMethod: BPMeasurementMethod = BPMeasurementMethod.MANUAL
) {
    /**
     * Validates blood pressure values
     */
    fun validate(): ValidationResult {
        val errors = mutableListOf<String>()
        
        if (systolic < 70 || systolic > 250) {
            errors.add("Systolic pressure must be between 70-250 mmHg")
        }
        
        if (diastolic < 40 || diastolic > 150) {
            errors.add("Diastolic pressure must be between 40-150 mmHg")
        }
        
        if (systolic <= diastolic) {
            errors.add("Systolic pressure must be higher than diastolic pressure")
        }
        
        return ValidationResult(errors.isEmpty(), errors)
    }
    
    /**
     * Determines blood pressure category according to medical guidelines
     */
    fun getCategory(): BPCategory {
        return when {
            systolic < 120 && diastolic < 80 -> BPCategory.NORMAL
            systolic < 130 && diastolic < 80 -> BPCategory.ELEVATED
            systolic < 140 || diastolic < 90 -> BPCategory.STAGE_1_HYPERTENSION
            systolic < 180 || diastolic < 120 -> BPCategory.STAGE_2_HYPERTENSION
            else -> BPCategory.HYPERTENSIVE_CRISIS
        }
    }
    
    /**
     * Checks if blood pressure indicates hypertension
     */
    fun isHypertensive(): Boolean {
        return systolic >= 140 || diastolic >= 90
    }
    
    override fun toString(): String = "$systolic/$diastolic mmHg"
}

/**
 * Symptom information with severity and duration
 */
data class Symptom(
    val name: String = "",
    val severity: SymptomSeverity = SymptomSeverity.MILD,
    val duration: String = "", // e.g., "2 days", "1 week"
    val description: String = "",
    val bodyPart: String = "",
    val onsetDate: Timestamp? = null,
    val triggers: List<String> = emptyList(),
    val relievingFactors: List<String> = emptyList()
) {
    /**
     * Validates symptom data
     */
    fun validate(): ValidationResult {
        val errors = mutableListOf<String>()
        
        if (name.isBlank()) {
            errors.add("Symptom name is required")
        }
        
        if (duration.isBlank()) {
            errors.add("Symptom duration is required")
        }
        
        return ValidationResult(errors.isEmpty(), errors)
    }
}

/**
 * Prescription information for medications prescribed during visit
 */
data class Prescription(
    val prescriptionId: String = UUID.randomUUID().toString(),
    val medicationName: String = "",
    val dosage: String = "",
    val frequency: MedicationFrequency = MedicationFrequency.AS_NEEDED,
    val duration: String = "", // e.g., "7 days", "2 weeks"
    val instructions: String = "",
    val prescribedBy: String = "",
    @ServerTimestamp
    val prescribedDate: Timestamp? = null,
    val isActive: Boolean = true,
    val sideEffects: List<String> = emptyList(),
    val contraindications: List<String> = emptyList()
) {
    /**
     * Validates prescription data
     */
    fun validate(): ValidationResult {
        val errors = mutableListOf<String>()
        
        if (medicationName.isBlank()) {
            errors.add("Medication name is required")
        }
        
        if (dosage.isBlank()) {
            errors.add("Dosage is required")
        }
        
        if (duration.isBlank()) {
            errors.add("Duration is required")
        }
        
        if (prescribedBy.isBlank()) {
            errors.add("Prescribing doctor is required")
        }
        
        return ValidationResult(errors.isEmpty(), errors)
    }
}

/**
 * Laboratory test result information
 */
data class LabResult(
    val testId: String = UUID.randomUUID().toString(),
    val testName: String = "",
    val testType: LabTestType = LabTestType.BLOOD_TEST,
    val result: String = "",
    val normalRange: String = "",
    val unit: String = "",
    val isAbnormal: Boolean = false,
    @ServerTimestamp
    val testDate: Timestamp? = null,
    val laboratoryName: String = "",
    val technicianName: String = "",
    val notes: String = ""
) {
    /**
     * Validates lab result data
     */
    fun validate(): ValidationResult {
        val errors = mutableListOf<String>()
        
        if (testName.isBlank()) {
            errors.add("Test name is required")
        }
        
        if (result.isBlank()) {
            errors.add("Test result is required")
        }
        
        if (testDate == null) {
            errors.add("Test date is required")
        }
        
        return ValidationResult(errors.isEmpty(), errors)
    }
}

/**
 * Medical history entry for past medical events
 */
data class MedicalHistoryEntry(
    val entryId: String = UUID.randomUUID().toString(),
    @ServerTimestamp
    val date: Timestamp? = null,
    val condition: String = "",
    val treatment: String = "",
    val doctor: String = "",
    val hospital: String = "",
    val outcome: TreatmentOutcome = TreatmentOutcome.ONGOING,
    val notes: String = "",
    val documents: List<String> = emptyList(), // URLs to medical documents
    val isChronicCondition: Boolean = false
) {
    /**
     * Validates medical history entry data
     */
    fun validate(): ValidationResult {
        val errors = mutableListOf<String>()
        
        if (date == null) {
            errors.add("Date is required")
        }
        
        if (condition.isBlank()) {
            errors.add("Condition is required")
        }
        
        if (treatment.isBlank()) {
            errors.add("Treatment is required")
        }
        
        return ValidationResult(errors.isEmpty(), errors)
    }
}

/**
 * Emergency medical summary for quick access during emergencies
 */
data class EmergencyMedicalSummary(
    val patientId: String,
    val lastVisitDate: Timestamp?,
    val criticalVitals: List<String>?,
    val severeSymptoms: List<String>,
    val riskLevel: RiskLevel,
    val activePrescriptions: List<String>,
    val lastDiagnosis: String?
)

/**
 * Validation result data class
 */
data class ValidationResult(
    val isValid: Boolean,
    val errors: List<String> = emptyList()
)

// Enums for health record fields

enum class RiskLevel {
    @SerializedName("LOW") LOW,
    @SerializedName("MEDIUM") MEDIUM,
    @SerializedName("HIGH") HIGH,
    @SerializedName("CRITICAL") CRITICAL
}

enum class SymptomSeverity {
    @SerializedName("MILD") MILD,
    @SerializedName("MODERATE") MODERATE,
    @SerializedName("SEVERE") SEVERE
}

enum class BPMeasurementMethod {
    @SerializedName("MANUAL") MANUAL,
    @SerializedName("AUTOMATIC") AUTOMATIC,
    @SerializedName("AMBULATORY") AMBULATORY
}

enum class BPCategory {
    @SerializedName("NORMAL") NORMAL,
    @SerializedName("ELEVATED") ELEVATED,
    @SerializedName("STAGE_1_HYPERTENSION") STAGE_1_HYPERTENSION,
    @SerializedName("STAGE_2_HYPERTENSION") STAGE_2_HYPERTENSION,
    @SerializedName("HYPERTENSIVE_CRISIS") HYPERTENSIVE_CRISIS
}

enum class LabTestType {
    @SerializedName("BLOOD_TEST") BLOOD_TEST,
    @SerializedName("URINE_TEST") URINE_TEST,
    @SerializedName("STOOL_TEST") STOOL_TEST,
    @SerializedName("IMAGING") IMAGING,
    @SerializedName("BIOPSY") BIOPSY,
    @SerializedName("CULTURE") CULTURE,
    @SerializedName("OTHER") OTHER
}