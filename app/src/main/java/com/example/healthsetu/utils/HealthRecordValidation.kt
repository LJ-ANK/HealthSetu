package com.example.healthsetu.utils

import com.example.healthsetu.models.*

/**
 * Comprehensive validation utilities for health record data
 * Provides medical range validation and data integrity checks
 */
object HealthRecordValidation {
    
    /**
     * Validates vital signs against medical normal ranges
     */
    fun validateVitalSigns(vitalSigns: VitalSigns): ValidationResult {
        val errors = mutableListOf<String>()
        val warnings = mutableListOf<String>()
        
        // Validate blood pressure
        vitalSigns.bloodPressure?.let { bp ->
            val bpValidation = validateBloodPressure(bp)
            errors.addAll(bpValidation.errors)
            warnings.addAll(bpValidation.warnings)
        }
        
        // Validate heart rate
        vitalSigns.heartRate?.let { hr ->
            when {
                hr < 30 -> errors.add("Heart rate too low: $hr bpm (minimum: 30)")
                hr > 200 -> errors.add("Heart rate too high: $hr bpm (maximum: 200)")
                hr < 50 -> warnings.add("Bradycardia detected: $hr bpm (normal: 60-100)")
                hr > 120 -> warnings.add("Tachycardia detected: $hr bpm (normal: 60-100)")
            }
        }
        
        // Validate temperature
        vitalSigns.temperature?.let { temp ->
            when {
                temp < 30.0 -> errors.add("Temperature too low: ${temp}°C (minimum: 30°C)")
                temp > 45.0 -> errors.add("Temperature too high: ${temp}°C (maximum: 45°C)")
                temp < 35.0 -> warnings.add("Hypothermia risk: ${temp}°C (normal: 36.1-37.2°C)")
                temp >= 39.0 -> warnings.add("High fever: ${temp}°C (normal: 36.1-37.2°C)")
                temp >= 37.5 -> warnings.add("Fever detected: ${temp}°C (normal: 36.1-37.2°C)")
            }
        }
        
        // Validate weight
        vitalSigns.weight?.let { weight ->
            when {
                weight <= 0 -> errors.add("Weight must be positive: $weight kg")
                weight > 300 -> errors.add("Weight too high: $weight kg (maximum: 300)")
                weight < 2 -> warnings.add("Very low weight: $weight kg")
            }
        }
        
        // Validate height
        vitalSigns.height?.let { height ->
            when {
                height <= 0 -> errors.add("Height must be positive: $height cm")
                height > 250 -> errors.add("Height too high: $height cm (maximum: 250)")
                height < 30 -> warnings.add("Very low height: $height cm")
            }
        }
        
        // Validate blood sugar
        vitalSigns.bloodSugar?.let { bs ->
            when {
                bs < 50 -> errors.add("Blood sugar too low: $bs mg/dL (minimum: 50)")
                bs > 500 -> errors.add("Blood sugar too high: $bs mg/dL (maximum: 500)")
                bs < 70 -> warnings.add("Hypoglycemia risk: $bs mg/dL (normal fasting: 70-100)")
                bs > 200 -> warnings.add("Severe hyperglycemia: $bs mg/dL (normal fasting: 70-100)")
                bs > 140 -> warnings.add("Hyperglycemia detected: $bs mg/dL (normal fasting: 70-100)")
            }
        }
        
        // Validate oxygen saturation
        vitalSigns.oxygenSaturation?.let { os ->
            when {
                os < 70 -> errors.add("Oxygen saturation too low: $os% (minimum: 70)")
                os > 100 -> errors.add("Oxygen saturation too high: $os% (maximum: 100)")
                os < 90 -> warnings.add("Critical hypoxemia: $os% (normal: 95-100%)")
                os < 95 -> warnings.add("Mild hypoxemia: $os% (normal: 95-100%)")
            }
        }
        
        // Validate respiratory rate
        vitalSigns.respiratoryRate?.let { rr ->
            when {
                rr < 5 -> errors.add("Respiratory rate too low: $rr breaths/min (minimum: 5)")
                rr > 60 -> errors.add("Respiratory rate too high: $rr breaths/min (maximum: 60)")
                rr < 12 -> warnings.add("Bradypnea: $rr breaths/min (normal: 12-20)")
                rr > 20 -> warnings.add("Tachypnea: $rr breaths/min (normal: 12-20)")
            }
        }
        
        return ValidationResult(
            isValid = errors.isEmpty(),
            errors = errors,
            warnings = warnings
        )
    }
    
    /**
     * Validates blood pressure measurements
     */
    fun validateBloodPressure(bloodPressure: BloodPressure): ValidationResult {
        val errors = mutableListOf<String>()
        val warnings = mutableListOf<String>()
        
        val systolic = bloodPressure.systolic
        val diastolic = bloodPressure.diastolic
        
        // Range validation
        when {
            systolic < 70 -> errors.add("Systolic pressure too low: $systolic mmHg (minimum: 70)")
            systolic > 250 -> errors.add("Systolic pressure too high: $systolic mmHg (maximum: 250)")
        }
        
        when {
            diastolic < 40 -> errors.add("Diastolic pressure too low: $diastolic mmHg (minimum: 40)")
            diastolic > 150 -> errors.add("Diastolic pressure too high: $diastolic mmHg (maximum: 150)")
        }
        
        // Logical validation
        if (systolic <= diastolic) {
            errors.add("Systolic pressure ($systolic) must be higher than diastolic pressure ($diastolic)")
        }
        
        // Medical category warnings
        val category = bloodPressure.getCategory()
        when (category) {
            BPCategory.ELEVATED -> warnings.add("Elevated BP: $systolic/$diastolic mmHg")
            BPCategory.STAGE_1_HYPERTENSION -> warnings.add("Stage 1 Hypertension: $systolic/$diastolic mmHg")
            BPCategory.STAGE_2_HYPERTENSION -> warnings.add("Stage 2 Hypertension: $systolic/$diastolic mmHg")
            BPCategory.HYPERTENSIVE_CRISIS -> warnings.add("HYPERTENSIVE CRISIS: $systolic/$diastolic mmHg - Immediate medical attention required!")
            else -> { /* Normal - no warning */ }
        }
        
        return ValidationResult(
            isValid = errors.isEmpty(),
            errors = errors,
            warnings = warnings
        )
    }
    
    /**
     * Validates complete health record
     */
    fun validateHealthRecord(healthRecord: HealthRecord): ValidationResult {
        val errors = mutableListOf<String>()
        val warnings = mutableListOf<String>()
        
        // Basic field validation
        if (healthRecord.patientId.isBlank()) {
            errors.add("Patient ID is required")
        }
        
        if (healthRecord.healthWorkerId.isBlank()) {
            errors.add("Health worker ID is required")
        }
        
        if (healthRecord.visitDate == null) {
            errors.add("Visit date is required")
        }
        
        // Validate vital signs if present
        healthRecord.vitalSigns?.let { vitals ->
            val vitalsValidation = validateVitalSigns(vitals)
            errors.addAll(vitalsValidation.errors.map { "Vital signs: $it" })
            warnings.addAll(vitalsValidation.warnings.map { "Vital signs: $it" })
        }
        
        // Validate symptoms
        healthRecord.symptoms.forEachIndexed { index, symptom ->
            if (symptom.name.isBlank()) {
                errors.add("Symptom ${index + 1}: Name is required")
            }
            if (symptom.duration.isBlank()) {
                errors.add("Symptom ${index + 1}: Duration is required")
            }
        }
        
        // Validate prescriptions
        healthRecord.prescriptions.forEachIndexed { index, prescription ->
            val prescriptionValidation = validatePrescription(prescription)
            errors.addAll(prescriptionValidation.errors.map { "Prescription ${index + 1}: $it" })
            warnings.addAll(prescriptionValidation.warnings.map { "Prescription ${index + 1}: $it" })
        }
        
        // Validate follow-up logic
        if (healthRecord.followUpRequired && healthRecord.followUpDate == null) {
            errors.add("Follow-up date is required when follow-up is marked as required")
        }
        
        // Risk level validation
        if (healthRecord.riskLevel == RiskLevel.CRITICAL && healthRecord.diagnosis.isBlank()) {
            warnings.add("Critical risk level should have a diagnosis")
        }
        
        return ValidationResult(
            isValid = errors.isEmpty(),
            errors = errors,
            warnings = warnings
        )
    }
    
    /**
     * Validates prescription data
     */
    fun validatePrescription(prescription: Prescription): ValidationResult {
        val errors = mutableListOf<String>()
        val warnings = mutableListOf<String>()
        
        if (prescription.medicationName.isBlank()) {
            errors.add("Medication name is required")
        }
        
        if (prescription.dosage.isBlank()) {
            errors.add("Dosage is required")
        }
        
        if (prescription.duration.isBlank()) {
            errors.add("Duration is required")
        }
        
        if (prescription.prescribedBy.isBlank()) {
            errors.add("Prescribing doctor is required")
        }
        
        if (prescription.prescribedDate == null) {
            warnings.add("Prescription date not set")
        }
        
        return ValidationResult(
            isValid = errors.isEmpty(),
            errors = errors,
            warnings = warnings
        )
    }
    
    /**
     * Determines risk level based on vital signs and symptoms
     */
    fun assessRiskLevel(vitalSigns: VitalSigns?, symptoms: List<Symptom>): RiskLevel {
        var riskScore = 0
        
        // Assess vital signs risk
        vitalSigns?.let { vitals ->
            // Blood pressure risk
            vitals.bloodPressure?.let { bp ->
                when (bp.getCategory()) {
                    BPCategory.STAGE_1_HYPERTENSION -> riskScore += 1
                    BPCategory.STAGE_2_HYPERTENSION -> riskScore += 2
                    BPCategory.HYPERTENSIVE_CRISIS -> riskScore += 4
                    else -> { /* No additional risk */ }
                }
            }
            
            // Temperature risk
            vitals.temperature?.let { temp ->
                when {
                    temp >= 39.0 -> riskScore += 2 // High fever
                    temp >= 37.5 -> riskScore += 1 // Fever
                    temp <= 35.0 -> riskScore += 3 // Hypothermia
                }
            }
            
            // Heart rate risk
            vitals.heartRate?.let { hr ->
                when {
                    hr < 50 || hr > 120 -> riskScore += 2
                    hr < 60 || hr > 100 -> riskScore += 1
                }
            }
            
            // Oxygen saturation risk
            vitals.oxygenSaturation?.let { os ->
                when {
                    os < 90 -> riskScore += 3
                    os < 95 -> riskScore += 1
                }
            }
            
            // Blood sugar risk
            vitals.bloodSugar?.let { bs ->
                when {
                    bs < 70 || bs > 250 -> riskScore += 2
                    bs > 140 -> riskScore += 1
                }
            }
        }
        
        // Assess symptom severity risk
        symptoms.forEach { symptom ->
            when (symptom.severity) {
                SymptomSeverity.SEVERE -> riskScore += 2
                SymptomSeverity.MODERATE -> riskScore += 1
                else -> { /* No additional risk */ }
            }
        }
        
        // Determine risk level based on score
        return when {
            riskScore >= 6 -> RiskLevel.CRITICAL
            riskScore >= 3 -> RiskLevel.HIGH
            riskScore >= 1 -> RiskLevel.MEDIUM
            else -> RiskLevel.LOW
        }
    }
}

/**
 * Enhanced validation result with warnings
 */
data class ValidationResult(
    val isValid: Boolean,
    val errors: List<String> = emptyList(),
    val warnings: List<String> = emptyList()
) {
    fun hasWarnings(): Boolean = warnings.isNotEmpty()
    
    fun getAllMessages(): List<String> = errors + warnings
    
    fun getFormattedErrors(): String = errors.joinToString("\n• ", "• ")
    
    fun getFormattedWarnings(): String = warnings.joinToString("\n• ", "• ")
}