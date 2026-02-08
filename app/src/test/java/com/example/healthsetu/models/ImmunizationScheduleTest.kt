package com.example.healthsetu.models

import com.google.firebase.Timestamp
import org.junit.Assert.*
import org.junit.Test
import java.util.*

/**
 * Unit tests for ImmunizationSchedule
 */
class ImmunizationScheduleTest {
    
    @Test
    fun `ImmunizationSchedule validation succeeds with valid data`() {
        val schedule = ImmunizationSchedule(
            patientId = "patient123",
            patientName = "Test Patient",
            dateOfBirth = Timestamp.now()
        )
        
        val result = schedule.validate()
        assertTrue("Validation should succeed", result.isValid)
        assertTrue("Should have no errors", result.errors.isEmpty())
    }
    
    @Test
    fun `ImmunizationSchedule validation fails with missing patient ID`() {
        val schedule = ImmunizationSchedule(
            patientId = "",
            dateOfBirth = Timestamp.now()
        )
        
        val result = schedule.validate()
        assertFalse("Validation should fail", result.isValid)
        assertTrue("Should have patient ID error", 
            result.errors.any { it.contains("Patient ID") })
    }
    
    @Test
    fun `ImmunizationSchedule validation fails with missing date of birth`() {
        val schedule = ImmunizationSchedule(
            patientId = "patient123",
            dateOfBirth = null
        )
        
        val result = schedule.validate()
        assertFalse("Validation should fail", result.isValid)
        assertTrue("Should have date of birth error", 
            result.errors.any { it.contains("Date of birth") })
    }
    
    @Test
    fun `ImmunizationSchedule getCoveragePercentage calculates correctly`() {
        val scheduled = listOf(
            createVaccinationRecord("BCG", VaccinationStatus.SCHEDULED),
            createVaccinationRecord("DPT1", VaccinationStatus.SCHEDULED),
            createVaccinationRecord("DPT2", VaccinationStatus.SCHEDULED),
            createVaccinationRecord("DPT3", VaccinationStatus.SCHEDULED)
        )
        
        val completed = listOf(
            createVaccinationRecord("BCG", VaccinationStatus.GIVEN),
            createVaccinationRecord("DPT1", VaccinationStatus.GIVEN)
        )
        
        val schedule = ImmunizationSchedule(
            patientId = "patient123",
            dateOfBirth = Timestamp.now(),
            scheduledVaccinations = scheduled,
            completedVaccinations = completed
        )
        
        val coverage = schedule.getCoveragePercentage()
        assertEquals("Coverage should be 50%", 50.0, coverage, 0.01)
    }
    
    @Test
    fun `ImmunizationSchedule getCoveragePercentage returns zero for empty schedule`() {
        val schedule = ImmunizationSchedule(
            patientId = "patient123",
            dateOfBirth = Timestamp.now(),
            scheduledVaccinations = emptyList(),
            completedVaccinations = emptyList()
        )
        
        val coverage = schedule.getCoveragePercentage()
        assertEquals("Coverage should be 0%", 0.0, coverage, 0.01)
    }
    
    @Test
    fun `ImmunizationSchedule getOverdueCount counts overdue vaccinations`() {
        val calendar = Calendar.getInstance()
        calendar.add(Calendar.DAY_OF_MONTH, -10)
        
        val scheduled = listOf(
            createVaccinationRecord("BCG", VaccinationStatus.SCHEDULED, Timestamp(calendar.time)),
            createVaccinationRecord("DPT1", VaccinationStatus.SCHEDULED, Timestamp(calendar.time)),
            createVaccinationRecord("DPT2", VaccinationStatus.SCHEDULED, Timestamp(Date()))
        )
        
        val schedule = ImmunizationSchedule(
            patientId = "patient123",
            dateOfBirth = Timestamp.now(),
            scheduledVaccinations = scheduled
        )
        
        val overdueCount = schedule.getOverdueCount()
        assertEquals("Should have 2 overdue vaccinations", 2, overdueCount)
    }
    
    @Test
    fun `ImmunizationSchedule isUpToDate returns true when no overdue vaccinations`() {
        val calendar = Calendar.getInstance()
        calendar.add(Calendar.DAY_OF_MONTH, 10)
        
        val scheduled = listOf(
            createVaccinationRecord("BCG", VaccinationStatus.SCHEDULED, Timestamp(calendar.time)),
            createVaccinationRecord("DPT1", VaccinationStatus.SCHEDULED, Timestamp(calendar.time))
        )
        
        val schedule = ImmunizationSchedule(
            patientId = "patient123",
            dateOfBirth = Timestamp.now(),
            scheduledVaccinations = scheduled
        )
        
        assertTrue("Schedule should be up to date", schedule.isUpToDate())
    }
    
    @Test
    fun `ImmunizationSchedule isUpToDate returns false when overdue vaccinations exist`() {
        val calendar = Calendar.getInstance()
        calendar.add(Calendar.DAY_OF_MONTH, -10)
        
        val scheduled = listOf(
            createVaccinationRecord("BCG", VaccinationStatus.SCHEDULED, Timestamp(calendar.time))
        )
        
        val schedule = ImmunizationSchedule(
            patientId = "patient123",
            dateOfBirth = Timestamp.now(),
            scheduledVaccinations = scheduled
        )
        
        assertFalse("Schedule should not be up to date", schedule.isUpToDate())
    }
    
    private fun createVaccinationRecord(
        name: String,
        status: VaccinationStatus,
        dueDate: Timestamp = Timestamp.now()
    ): VaccinationRecord {
        return VaccinationRecord(
            patientId = "patient123",
            vaccineName = name,
            doseNumber = 1,
            totalDoses = 1,
            dueDate = dueDate,
            status = status
        )
    }
}
