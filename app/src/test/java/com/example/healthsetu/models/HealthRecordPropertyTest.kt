package com.example.healthsetu.models

import com.example.healthsetu.services.*
import com.example.healthsetu.data.local.dao.HealthRecordDao
import com.example.healthsetu.data.local.dao.VillagerDao
import com.google.firebase.Timestamp
import io.kotest.core.spec.style.BehaviorSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.booleans.shouldBeTrue
import io.kotest.matchers.booleans.shouldBeFalse
import io.kotest.matchers.collections.shouldNotBeEmpty
import io.kotest.matchers.string.shouldNotBeEmpty
import io.kotest.property.Arb
import io.kotest.property.arbitrary.*
import io.kotest.property.checkAll
import org.mockito.kotlin.mock
import java.util.*

/**
 * Property-based tests for Health Records system
 * **Validates: Requirements 2.4, 2.5**
 * 
 * Tests universal properties that must hold for all health record instances,
 * vital signs validation, and health record completeness scenarios.
 */
class HealthRecordPropertyTest : BehaviorSpec({

    val mockHealthRecordDao = mock<HealthRecordDao>()
    val mockVillagerDao = mock<VillagerDao>()
    val healthRecordsService = HealthRecordsServiceImpl(mockHealthRecordDao, mockVillagerDao)

    Given("a health records system") {
        
        When("validating vital signs against medical ranges") {
            
            Then("Property 3: Vital signs validation - Validates: Requirements 2.4") {
                checkAll(100, vitalSignsArb()) { vitals ->
                    // All vital signs should be validated against medical ranges
                    val validation = healthRecordsService.validateVitalSigns(vitals)
                    
                    // Validation result should always be returned
                    validation shouldNotBe null
                    
                    // Basic validation should work
                    val basicValidation = vitals.validate()
                    basicValidation shouldNotBe null
                    
                    // Invalid ranges should always be caught by basic validation
                    if (vitals.heartRate != null && (vitals.heartRate!! < 30 || vitals.heartRate!! > 200)) {
                        basicValidation.isValid shouldBe false
                        basicValidation.errors.shouldNotBeEmpty()
                    }
                    
                    if (vitals.temperature != null && (vitals.temperature!! < 30.0 || vitals.temperature!! > 45.0)) {
                        basicValidation.isValid shouldBe false
                        basicValidation.errors.shouldNotBeEmpty()
                    }
                    
                    if (vitals.oxygenSaturation != null && (vitals.oxygenSaturation!! < 70 || vitals.oxygenSaturation!! > 100)) {
                        basicValidation.isValid shouldBe false
                        basicValidation.errors.shouldNotBeEmpty()
                    }
                }
            }
        }
        
        When("validating complete health record data") {
            
            Then("Property 4: Health record completeness - Validates: Requirements 2.5") {
                checkAll(100, completeHealthRecordArb()) { healthRecord ->
                    // All completed visits should contain required information
                    val validation = healthRecord.validate()
                    
                    // Complete health records should always be valid
                    validation.isValid shouldBe true
                    validation.errors.isEmpty() shouldBe true
                    
                    // Required fields should never be empty
                    healthRecord.patientId.shouldNotBeEmpty()
                    healthRecord.healthWorkerId.shouldNotBeEmpty()
                    healthRecord.visitDate shouldNotBe null
                    
                    // Follow-up logic should be consistent
                    if (healthRecord.followUpRequired) {
                        healthRecord.followUpDate shouldNotBe null
                    }
                    
                    // If symptoms are present, they should be valid
                    healthRecord.symptoms.forEach { symptom ->
                        val symptomValidation = symptom.validate()
                        symptomValidation.isValid shouldBe true
                        symptom.name.shouldNotBeEmpty()
                        symptom.duration.shouldNotBeEmpty()
                    }
                    
                    // If prescriptions are present, they should be valid
                    healthRecord.prescriptions.forEach { prescription ->
                        val prescriptionValidation = prescription.validate()
                        prescriptionValidation.isValid shouldBe true
                        prescription.medicationName.shouldNotBeEmpty()
                        prescription.dosage.shouldNotBeEmpty()
                        prescription.duration.shouldNotBeEmpty()
                        prescription.prescribedBy.shouldNotBeEmpty()
                    }
                    
                    // If lab results are present, they should be valid
                    healthRecord.labResults.forEach { labResult ->
                        val labValidation = labResult.validate()
                        labValidation.isValid shouldBe true
                        labResult.testName.shouldNotBeEmpty()
                        labResult.result.shouldNotBeEmpty()
                        labResult.testDate shouldNotBe null
                    }
                    
                    // High-risk records should have appropriate risk indicators
                    if (healthRecord.riskLevel in listOf(RiskLevel.HIGH, RiskLevel.CRITICAL)) {
                        val hasRiskIndicators = healthRecord.vitalSigns?.isAbnormal() == true ||
                                healthRecord.symptoms.any { it.severity == SymptomSeverity.SEVERE } ||
                                healthRecord.diagnosis.isNotBlank()
                        hasRiskIndicators shouldBe true
                    }
                    
                    // Emergency summary should be available for any record
                    val emergencySummary = healthRecord.getEmergencySummary()
                    emergencySummary shouldNotBe null
                    emergencySummary.patientId shouldBe healthRecord.patientId
                    emergencySummary.riskLevel shouldBe healthRecord.riskLevel
                }
            }
        }
    }
})

/**
 * Arbitrary generator for VitalSigns instances with realistic medical ranges
 */
private fun vitalSignsArb(): Arb<VitalSigns> = arbitrary { rs ->
    VitalSigns(
        bloodPressure = bloodPressureArb().orNull().bind(),
        heartRate = Arb.int(25..220).orNull().bind(), // Include some invalid ranges for testing
        temperature = Arb.double(28.0..47.0).orNull().bind(), // Include some invalid ranges
        weight = Arb.double(0.5..350.0).orNull().bind(),
        height = Arb.double(20.0..280.0).orNull().bind(),
        bloodSugar = Arb.double(30.0..600.0).orNull().bind(), // Include some invalid ranges
        oxygenSaturation = Arb.int(60..105).orNull().bind(), // Include some invalid ranges
        respiratoryRate = Arb.int(3..70).orNull().bind(),
        recordedAt = Arb.constant(Timestamp.now()).orNull().bind(),
        notes = Arb.string(0..200, Codepoint.alphanumeric()).bind()
    )
}

/**
 * Arbitrary generator for BloodPressure instances
 */
private fun bloodPressureArb(): Arb<BloodPressure> = arbitrary { rs ->
    val systolic = Arb.int(60..280).bind()
    val diastolic = Arb.int(30..160).bind()
    
    BloodPressure(
        systolic = systolic,
        diastolic = minOf(diastolic, systolic - 10), // Ensure diastolic < systolic
        measurementMethod = Arb.enum<BPMeasurementMethod>().bind()
    )
}

/**
 * Arbitrary generator for complete HealthRecord instances (with all required fields)
 */
private fun completeHealthRecordArb(): Arb<HealthRecord> = arbitrary { rs ->
    val followUpRequired = Arb.boolean().bind()
    // Generate a future timestamp for follow-up date when required
    val followUpDate = if (followUpRequired) {
        // Create a timestamp 7-30 days in the future
        val futureMillis = System.currentTimeMillis() + (7..30).random() * 24 * 60 * 60 * 1000L
        Timestamp(java.util.Date(futureMillis))
    } else {
        null
    }
    
    HealthRecord(
        recordId = UUID.randomUUID().toString(),
        patientId = "patient-${Arb.string(6, Codepoint.alphanumeric()).bind()}",
        healthWorkerId = "worker-${Arb.string(6, Codepoint.alphanumeric()).bind()}",
        healthWorkerName = Arb.choice(
            Arb.constant("Dr. Sharma"),
            Arb.constant("Nurse Patel"),
            Arb.constant("ASHA Worker Kumar")
        ).bind(),
        visitDate = Arb.constant(Timestamp.now()).bind(),
        vitalSigns = validVitalSignsArb().orNull().bind(),
        symptoms = Arb.list(validSymptomArb(), 0..5).bind(),
        diagnosis = Arb.choice(
            Arb.constant("Normal checkup"),
            Arb.constant("Hypertension"),
            Arb.constant("Diabetes"),
            Arb.constant("Upper respiratory infection"),
            Arb.string(5..50, Codepoint.alphanumeric())
        ).bind(),
        treatment = Arb.choice(
            Arb.constant("Lifestyle modifications"),
            Arb.constant("Medication prescribed"),
            Arb.constant("Rest and fluids"),
            Arb.string(5..100, Codepoint.alphanumeric())
        ).bind(),
        visitNotes = Arb.string(10..200, Codepoint.alphanumeric()).bind(),
        riskLevel = Arb.enum<RiskLevel>().bind(),
        followUpRequired = followUpRequired,
        followUpDate = followUpDate,
        prescriptions = Arb.list(validPrescriptionArb(), 0..5).bind(),
        labResults = Arb.list(validLabResultArb(), 0..3).bind(),
        createdAt = Arb.constant(Timestamp.now()).bind(),
        updatedAt = Arb.constant(Timestamp.now()).bind(),
        syncVersion = Arb.int(1..10).bind(),
        isDeleted = Arb.constant(false).bind()
    )
}

/**
 * Arbitrary generator for valid VitalSigns instances (within medical ranges)
 */
private fun validVitalSignsArb(): Arb<VitalSigns> = arbitrary { rs ->
    VitalSigns(
        bloodPressure = validBloodPressureArb().orNull().bind(),
        heartRate = Arb.int(50..180).orNull().bind(), // Valid range
        temperature = Arb.double(35.0..42.0).orNull().bind(), // Valid range
        weight = Arb.double(2.0..200.0).orNull().bind(),
        height = Arb.double(50.0..220.0).orNull().bind(),
        bloodSugar = Arb.double(60.0..400.0).orNull().bind(), // Valid range
        oxygenSaturation = Arb.int(85..100).orNull().bind(), // Valid range
        respiratoryRate = Arb.int(8..40).orNull().bind(),
        recordedAt = Arb.constant(Timestamp.now()).bind(),
        notes = Arb.string(0..100, Codepoint.alphanumeric()).bind()
    )
}

/**
 * Arbitrary generator for valid BloodPressure instances
 */
private fun validBloodPressureArb(): Arb<BloodPressure> = arbitrary { rs ->
    val systolic = Arb.int(90..200).bind()
    val diastolic = Arb.int(60..120).bind()
    
    BloodPressure(
        systolic = systolic,
        diastolic = minOf(diastolic, systolic - 20), // Ensure reasonable gap
        measurementMethod = Arb.enum<BPMeasurementMethod>().bind()
    )
}

/**
 * Arbitrary generator for valid Symptom instances
 */
private fun validSymptomArb(): Arb<Symptom> = arbitrary { rs ->
    Symptom(
        name = Arb.choice(
            Arb.constant("Headache"),
            Arb.constant("Fever"),
            Arb.constant("Cough"),
            Arb.constant("Fatigue"),
            Arb.constant("Nausea")
        ).bind(),
        severity = Arb.enum<SymptomSeverity>().bind(),
        duration = Arb.choice(
            Arb.constant("1 day"),
            Arb.constant("2 days"),
            Arb.constant("1 week"),
            Arb.constant("2 weeks")
        ).bind(),
        description = Arb.string(5..100, Codepoint.alphanumeric()).bind(),
        bodyPart = Arb.choice(
            Arb.constant("Head"),
            Arb.constant("Chest"),
            Arb.constant("Abdomen"),
            Arb.constant("Back")
        ).bind(),
        onsetDate = Arb.constant(Timestamp.now()).orNull().bind(),
        triggers = Arb.list(Arb.string(3..20, Codepoint.alphanumeric()), 0..3).bind(),
        relievingFactors = Arb.list(Arb.string(3..20, Codepoint.alphanumeric()), 0..3).bind()
    )
}

/**
 * Arbitrary generator for valid Prescription instances
 */
private fun validPrescriptionArb(): Arb<Prescription> = arbitrary { rs ->
    Prescription(
        prescriptionId = UUID.randomUUID().toString(),
        medicationName = Arb.choice(
            Arb.constant("Paracetamol"),
            Arb.constant("Metformin"),
            Arb.constant("Lisinopril"),
            Arb.constant("Aspirin")
        ).bind(),
        dosage = Arb.choice(
            Arb.constant("500mg"),
            Arb.constant("10mg"),
            Arb.constant("100mg"),
            Arb.constant("5mg")
        ).bind(),
        frequency = Arb.enum<MedicationFrequency>().bind(),
        duration = Arb.choice(
            Arb.constant("7 days"),
            Arb.constant("14 days"),
            Arb.constant("30 days"),
            Arb.constant("3 months")
        ).bind(),
        instructions = Arb.string(10..100, Codepoint.alphanumeric()).bind(),
        prescribedBy = Arb.choice(
            Arb.constant("Dr. Sharma"),
            Arb.constant("Dr. Patel"),
            Arb.constant("Dr. Kumar")
        ).bind(),
        prescribedDate = Arb.constant(Timestamp.now()).bind(),
        isActive = Arb.boolean().bind(),
        sideEffects = Arb.list(Arb.string(5..30, Codepoint.alphanumeric()), 0..3).bind(),
        contraindications = Arb.list(Arb.string(5..30, Codepoint.alphanumeric()), 0..2).bind()
    )
}

/**
 * Arbitrary generator for valid LabResult instances
 */
private fun validLabResultArb(): Arb<LabResult> = arbitrary { rs ->
    LabResult(
        testId = UUID.randomUUID().toString(),
        testName = Arb.choice(
            Arb.constant("Blood Sugar"),
            Arb.constant("Hemoglobin"),
            Arb.constant("Blood Pressure"),
            Arb.constant("Cholesterol")
        ).bind(),
        testType = Arb.enum<LabTestType>().bind(),
        result = Arb.choice(
            Arb.constant("Normal"),
            Arb.constant("120 mg/dL"),
            Arb.constant("12.5 g/dL"),
            Arb.constant("Elevated")
        ).bind(),
        normalRange = Arb.choice(
            Arb.constant("70-140 mg/dL"),
            Arb.constant("12-16 g/dL"),
            Arb.constant("<200 mg/dL")
        ).bind(),
        unit = Arb.choice(
            Arb.constant("mg/dL"),
            Arb.constant("g/dL"),
            Arb.constant("mmHg")
        ).bind(),
        isAbnormal = Arb.boolean().bind(),
        testDate = Arb.constant(Timestamp.now()).bind(),
        laboratoryName = Arb.choice(
            Arb.constant("Village Health Lab"),
            Arb.constant("District Hospital Lab")
        ).bind(),
        technicianName = Arb.choice(
            Arb.constant("Lab Tech Kumar"),
            Arb.constant("Lab Tech Patel")
        ).bind(),
        notes = Arb.string(0..100, Codepoint.alphanumeric()).bind()
    )
}