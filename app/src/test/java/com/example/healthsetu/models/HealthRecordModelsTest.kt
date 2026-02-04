package com.example.healthsetu.models

import com.google.firebase.Timestamp
import org.junit.Test
import org.junit.Assert.*
import java.util.*

/**
 * Unit tests for HealthRecord models
 * Tests validation, data integrity, and business logic
 */
class HealthRecordModelsTest {
    
    @Test
    fun `test HealthRecord validation with valid data`() {
        val healthRecord = createValidHealthRecord()
        val validation = healthRecord.validate()
        
        assertTrue("Valid health record should pass validation", validation.isValid)
        assertTrue("Valid health record should have no errors", validation.errors.isEmpty())
    }
    
    @Test
    fun `test HealthRecord validation with missing required fields`() {
        val healthRecord = HealthRecord(
            patientId = "", // Missing patient ID
            healthWorkerId = "", // Missing health worker ID
            visitDate = null // Missing visit date
        )
        
        val validation = healthRecord.validate()
        
        assertFalse("Invalid health record should fail validation", validation.isValid)
        assertTrue("Should have validation errors", validation.errors.isNotEmpty())
        assertTrue("Should report missing patient ID", validation.errors.any { it.contains("Patient ID") })
        assertTrue("Should report missing health worker ID", validation.errors.any { it.contains("Health worker ID") })
        assertTrue("Should report missing visit date", validation.errors.any { it.contains("Visit date") })
    }
    
    @Test
    fun `test VitalSigns validation with normal values`() {
        val vitalSigns = VitalSigns(
            bloodPressure = BloodPressure(120, 80),
            heartRate = 75,
            temperature = 36.5,
            weight = 70.0,
            height = 175.0,
            bloodSugar = 90.0,
            oxygenSaturation = 98,
            respiratoryRate = 16
        )
        
        val validation = vitalSigns.validate()
        
        assertTrue("Normal vital signs should pass validation", validation.isValid)
        assertFalse("Normal vital signs should not be abnormal", vitalSigns.isAbnormal())
    }
    
    @Test
    fun `test VitalSigns validation with abnormal values`() {
        val vitalSigns = VitalSigns(
            bloodPressure = BloodPressure(180, 110), // Hypertensive
            heartRate = 130, // Tachycardia
            temperature = 39.5, // High fever
            oxygenSaturation = 88 // Low oxygen
        )
        
        val validation = vitalSigns.validate()
        
        assertTrue("Abnormal vital signs should still pass basic validation", validation.isValid)
        assertTrue("Abnormal vital signs should be flagged as abnormal", vitalSigns.isAbnormal())
    }
    
    @Test
    fun `test BloodPressure categories`() {
        val normal = BloodPressure(115, 75)
        val elevated = BloodPressure(125, 75)
        val stage1 = BloodPressure(135, 85)
        val stage2 = BloodPressure(155, 95)
        val crisis = BloodPressure(185, 115)
        
        assertEquals(BPCategory.NORMAL, normal.getCategory())
        assertEquals(BPCategory.ELEVATED, elevated.getCategory())
        assertEquals(BPCategory.STAGE_1_HYPERTENSION, stage1.getCategory())
        assertEquals(BPCategory.STAGE_2_HYPERTENSION, stage2.getCategory())
        assertEquals(BPCategory.HYPERTENSIVE_CRISIS, crisis.getCategory())
    }
    
    @Test
    fun `test BloodPressure validation with invalid values`() {
        val invalidBP = BloodPressure(80, 90) // Systolic lower than diastolic
        val validation = invalidBP.validate()
        
        assertFalse("Invalid blood pressure should fail validation", validation.isValid)
        assertTrue("Should report systolic/diastolic error", 
            validation.errors.any { it.contains("higher than diastolic") })
    }
    
    @Test
    fun `test Symptom validation`() {
        val validSymptom = Symptom(
            name = "Headache",
            severity = SymptomSeverity.MODERATE,
            duration = "2 days"
        )
        
        val invalidSymptom = Symptom(
            name = "", // Missing name
            duration = "" // Missing duration
        )
        
        assertTrue("Valid symptom should pass validation", validSymptom.validate().isValid)
        assertFalse("Invalid symptom should fail validation", invalidSymptom.validate().isValid)
    }
    
    @Test
    fun `test Prescription validation`() {
        val validPrescription = Prescription(
            medicationName = "Paracetamol",
            dosage = "500mg",
            duration = "5 days",
            prescribedBy = "Dr. Smith"
        )
        
        val invalidPrescription = Prescription(
            medicationName = "", // Missing name
            dosage = "", // Missing dosage
            duration = "", // Missing duration
            prescribedBy = "" // Missing prescriber
        )
        
        assertTrue("Valid prescription should pass validation", validPrescription.validate().isValid)
        assertFalse("Invalid prescription should fail validation", invalidPrescription.validate().isValid)
    }
    
    @Test
    fun `test LabResult validation`() {
        val validLabResult = LabResult(
            testName = "Blood Sugar",
            result = "95 mg/dL",
            testDate = Timestamp.now()
        )
        
        val invalidLabResult = LabResult(
            testName = "", // Missing name
            result = "", // Missing result
            testDate = null // Missing date
        )
        
        assertTrue("Valid lab result should pass validation", validLabResult.validate().isValid)
        assertFalse("Invalid lab result should fail validation", invalidLabResult.validate().isValid)
    }
    
    @Test
    fun `test MedicalHistoryEntry validation`() {
        val validEntry = MedicalHistoryEntry(
            date = Timestamp.now(),
            condition = "Hypertension",
            treatment = "Medication"
        )
        
        val invalidEntry = MedicalHistoryEntry(
            date = null, // Missing date
            condition = "", // Missing condition
            treatment = "" // Missing treatment
        )
        
        assertTrue("Valid medical history entry should pass validation", validEntry.validate().isValid)
        assertFalse("Invalid medical history entry should fail validation", invalidEntry.validate().isValid)
    }
    
    @Test
    fun `test HealthRecord high risk detection`() {
        val highRiskRecord = createValidHealthRecord().copy(
            riskLevel = RiskLevel.HIGH
        )
        
        val criticalVitalsRecord = createValidHealthRecord().copy(
            vitalSigns = VitalSigns(
                bloodPressure = BloodPressure(200, 120), // Critical BP
                oxygenSaturation = 85 // Critical oxygen
            )
        )
        
        val severeSymptomRecord = createValidHealthRecord().copy(
            symptoms = listOf(
                Symptom(
                    name = "Chest Pain",
                    severity = SymptomSeverity.SEVERE,
                    duration = "30 minutes"
                )
            )
        )
        
        assertTrue("High risk level should be detected", highRiskRecord.isHighRiskRecord())
        assertTrue("Critical vitals should be detected", criticalVitalsRecord.isHighRiskRecord())
        assertTrue("Severe symptoms should be detected", severeSymptomRecord.isHighRiskRecord())
    }
    
    @Test
    fun `test HealthRecord emergency summary generation`() {
        val healthRecord = createValidHealthRecord().copy(
            symptoms = listOf(
                Symptom(
                    name = "Chest Pain",
                    severity = SymptomSeverity.SEVERE,
                    duration = "1 hour"
                )
            ),
            prescriptions = listOf(
                Prescription(
                    medicationName = "Aspirin",
                    dosage = "81mg",
                    duration = "Daily",
                    prescribedBy = "Dr. Smith",
                    isActive = true
                )
            )
        )
        
        val summary = healthRecord.getEmergencySummary()
        
        assertEquals(healthRecord.patientId, summary.patientId)
        assertEquals(healthRecord.riskLevel, summary.riskLevel)
        assertTrue("Should include severe symptoms", summary.severeSymptoms.contains("Chest Pain"))
        assertTrue("Should include active prescriptions", summary.activePrescriptions.contains("Aspirin"))
    }
    
    private fun createValidHealthRecord(): HealthRecord {
        return HealthRecord(
            recordId = UUID.randomUUID().toString(),
            patientId = "patient123",
            healthWorkerId = "worker456",
            healthWorkerName = "Nurse Jane",
            visitDate = Timestamp.now(),
            vitalSigns = VitalSigns(
                bloodPressure = BloodPressure(120, 80),
                heartRate = 75,
                temperature = 36.5,
                weight = 70.0,
                height = 175.0,
                bloodSugar = 90.0,
                oxygenSaturation = 98,
                respiratoryRate = 16
            ),
            symptoms = listOf(
                Symptom(
                    name = "Mild headache",
                    severity = SymptomSeverity.MILD,
                    duration = "1 day"
                )
            ),
            diagnosis = "Routine checkup",
            treatment = "Continue current medications",
            visitNotes = "Patient feeling well",
            riskLevel = RiskLevel.LOW,
            followUpRequired = false,
            prescriptions = listOf(
                Prescription(
                    medicationName = "Multivitamin",
                    dosage = "1 tablet",
                    duration = "Daily",
                    prescribedBy = "Dr. Smith",
                    isActive = true
                )
            ),
            labResults = listOf(
                LabResult(
                    testName = "Blood Sugar",
                    result = "90 mg/dL",
                    testDate = Timestamp.now(),
                    isAbnormal = false
                )
            )
        )
    }
}