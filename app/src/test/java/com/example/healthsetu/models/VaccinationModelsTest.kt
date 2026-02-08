package com.example.healthsetu.models

import com.google.firebase.Timestamp
import org.junit.Assert.*
import org.junit.Test
import java.util.*

/**
 * Unit tests for vaccination data models
 */
class VaccinationModelsTest {
    
    @Test
    fun `VaccinationRecord validation succeeds with valid data`() {
        val record = VaccinationRecord(
            patientId = "patient123",
            vaccineName = "BCG",
            doseNumber = 1,
            totalDoses = 1,
            dueDate = Timestamp.now(),
            status = VaccinationStatus.SCHEDULED
        )
        
        val result = record.validate()
        assertTrue("Validation should succeed", result.isValid)
        assertTrue("Should have no errors", result.errors.isEmpty())
    }
    
    @Test
    fun `VaccinationRecord validation fails with missing patient ID`() {
        val record = VaccinationRecord(
            patientId = "",
            vaccineName = "BCG",
            doseNumber = 1,
            totalDoses = 1,
            dueDate = Timestamp.now()
        )
        
        val result = record.validate()
        assertFalse("Validation should fail", result.isValid)
        assertTrue("Should have patient ID error", 
            result.errors.any { it.contains("Patient ID") })
    }
    
    @Test
    fun `VaccinationRecord validation fails with missing vaccine name`() {
        val record = VaccinationRecord(
            patientId = "patient123",
            vaccineName = "",
            doseNumber = 1,
            totalDoses = 1,
            dueDate = Timestamp.now()
        )
        
        val result = record.validate()
        assertFalse("Validation should fail", result.isValid)
        assertTrue("Should have vaccine name error", 
            result.errors.any { it.contains("Vaccine name") })
    }
    
    @Test
    fun `VaccinationRecord validation fails when dose number exceeds total doses`() {
        val record = VaccinationRecord(
            patientId = "patient123",
            vaccineName = "DPT",
            doseNumber = 4,
            totalDoses = 3,
            dueDate = Timestamp.now()
        )
        
        val result = record.validate()
        assertFalse("Validation should fail", result.isValid)
        assertTrue("Should have dose number error", 
            result.errors.any { it.contains("cannot exceed") })
    }
    
    @Test
    fun `VaccinationRecord validation fails for given status without administration details`() {
        val record = VaccinationRecord(
            patientId = "patient123",
            vaccineName = "BCG",
            doseNumber = 1,
            totalDoses = 1,
            dueDate = Timestamp.now(),
            status = VaccinationStatus.GIVEN,
            administeredDate = null,
            administeredBy = "",
            batchNumber = ""
        )
        
        val result = record.validate()
        assertFalse("Validation should fail", result.isValid)
        assertTrue("Should have administration date error", 
            result.errors.any { it.contains("Administration date") })
        assertTrue("Should have administrator error", 
            result.errors.any { it.contains("Administrator ID") })
        assertTrue("Should have batch number error", 
            result.errors.any { it.contains("Batch number") })
    }
    
    @Test
    fun `VaccinationRecord isOverdue returns true for past due date`() {
        val calendar = Calendar.getInstance()
        calendar.add(Calendar.DAY_OF_MONTH, -10)
        
        val record = VaccinationRecord(
            patientId = "patient123",
            vaccineName = "BCG",
            doseNumber = 1,
            totalDoses = 1,
            dueDate = Timestamp(calendar.time),
            status = VaccinationStatus.SCHEDULED
        )
        
        assertTrue("Should be overdue", record.isOverdue())
    }
    
    @Test
    fun `VaccinationRecord isOverdue returns false for future due date`() {
        val calendar = Calendar.getInstance()
        calendar.add(Calendar.DAY_OF_MONTH, 10)
        
        val record = VaccinationRecord(
            patientId = "patient123",
            vaccineName = "BCG",
            doseNumber = 1,
            totalDoses = 1,
            dueDate = Timestamp(calendar.time),
            status = VaccinationStatus.SCHEDULED
        )
        
        assertFalse("Should not be overdue", record.isOverdue())
    }
    
    @Test
    fun `VaccinationRecord isOverdue returns false for completed vaccination`() {
        val calendar = Calendar.getInstance()
        calendar.add(Calendar.DAY_OF_MONTH, -10)
        
        val record = VaccinationRecord(
            patientId = "patient123",
            vaccineName = "BCG",
            doseNumber = 1,
            totalDoses = 1,
            dueDate = Timestamp(calendar.time),
            status = VaccinationStatus.GIVEN
        )
        
        assertFalse("Completed vaccination should not be overdue", record.isOverdue())
    }
    
    @Test
    fun `VaccinationRecord isDueWithinDays returns true for upcoming vaccination`() {
        val calendar = Calendar.getInstance()
        calendar.add(Calendar.DAY_OF_MONTH, 5)
        
        val record = VaccinationRecord(
            patientId = "patient123",
            vaccineName = "BCG",
            doseNumber = 1,
            totalDoses = 1,
            dueDate = Timestamp(calendar.time),
            status = VaccinationStatus.SCHEDULED
        )
        
        assertTrue("Should be due within 7 days", record.isDueWithinDays(7))
    }
    
    @Test
    fun `VaccinationRecord isFinalDose returns true for last dose`() {
        val record = VaccinationRecord(
            patientId = "patient123",
            vaccineName = "DPT",
            doseNumber = 3,
            totalDoses = 3,
            dueDate = Timestamp.now()
        )
        
        assertTrue("Should be final dose", record.isFinalDose())
    }
    
    @Test
    fun `VaccinationRecord isFinalDose returns false for non-final dose`() {
        val record = VaccinationRecord(
            patientId = "patient123",
            vaccineName = "DPT",
            doseNumber = 2,
            totalDoses = 3,
            dueDate = Timestamp.now()
        )
        
        assertFalse("Should not be final dose", record.isFinalDose())
    }
}
