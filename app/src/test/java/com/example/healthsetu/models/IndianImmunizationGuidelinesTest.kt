package com.example.healthsetu.models

import org.junit.Assert.*
import org.junit.Test
import java.util.*

/**
 * Unit tests for Indian Immunization Guidelines
 */
class IndianImmunizationGuidelinesTest {
    
    @Test
    fun `getAllGuidelines returns non-empty list`() {
        val guidelines = IndianImmunizationGuidelines.getAllGuidelines()
        
        assertTrue("Should have guidelines", guidelines.isNotEmpty())
        assertTrue("Should have at least 10 vaccines", guidelines.size >= 10)
    }
    
    @Test
    fun `getAllGuidelines includes BCG vaccine`() {
        val guidelines = IndianImmunizationGuidelines.getAllGuidelines()
        
        val bcg = guidelines.find { it.vaccineName == "BCG" }
        assertNotNull("Should include BCG vaccine", bcg)
        assertEquals("BCG should be routine immunization", 
            VaccineCategory.ROUTINE_IMMUNIZATION, bcg?.vaccineCategory)
        assertTrue("BCG should be government provided", bcg?.isGovernmentProvided == true)
    }
    
    @Test
    fun `getAllGuidelines includes DPT vaccine`() {
        val guidelines = IndianImmunizationGuidelines.getAllGuidelines()
        
        val dpt = guidelines.find { it.vaccineName == "DPT" }
        assertNotNull("Should include DPT vaccine", dpt)
        assertEquals("DPT should have 3 primary doses", 3, dpt?.totalDoses)
        assertTrue("DPT should have booster doses", dpt?.boosterDoses?.isNotEmpty() == true)
    }
    
    @Test
    fun `getAllGuidelines includes MMR vaccine`() {
        val guidelines = IndianImmunizationGuidelines.getAllGuidelines()
        
        val mmr = guidelines.find { it.vaccineName == "MMR" }
        assertNotNull("Should include MMR vaccine", mmr)
        assertTrue("MMR should prevent measles", 
            mmr?.diseasesPrevented?.contains("Measles") == true)
    }
    
    @Test
    fun `getGuidelineForVaccine returns correct guideline`() {
        val bcg = IndianImmunizationGuidelines.getGuidelineForVaccine("BCG")
        
        assertNotNull("Should find BCG guideline", bcg)
        assertEquals("Should return BCG", "BCG", bcg?.vaccineName)
    }
    
    @Test
    fun `getGuidelineForVaccine is case insensitive`() {
        val bcg = IndianImmunizationGuidelines.getGuidelineForVaccine("bcg")
        
        assertNotNull("Should find BCG guideline", bcg)
        assertEquals("Should return BCG", "BCG", bcg?.vaccineName)
    }
    
    @Test
    fun `getGuidelineForVaccine returns null for unknown vaccine`() {
        val unknown = IndianImmunizationGuidelines.getGuidelineForVaccine("UnknownVaccine")
        
        assertNull("Should return null for unknown vaccine", unknown)
    }
    
    @Test
    fun `getRoutineImmunizationVaccines returns only government-provided vaccines`() {
        val routine = IndianImmunizationGuidelines.getRoutineImmunizationVaccines()
        
        assertTrue("Should have routine vaccines", routine.isNotEmpty())
        assertTrue("All should be government provided", 
            routine.all { it.isGovernmentProvided })
        assertTrue("None should be optional", 
            routine.none { it.isOptional })
    }
    
    @Test
    fun `getOptionalVaccines returns only optional vaccines`() {
        val optional = IndianImmunizationGuidelines.getOptionalVaccines()
        
        assertTrue("Should have optional vaccines", optional.isNotEmpty())
        assertTrue("All should be optional", 
            optional.all { it.isOptional })
    }
    
    @Test
    fun `BCG guideline generates schedule at birth`() {
        val bcg = IndianImmunizationGuidelines.getGuidelineForVaccine("BCG")
        assertNotNull("BCG guideline should exist", bcg)
        
        val dateOfBirth = Date()
        val schedule = bcg!!.generateScheduleForPatient("patient123", dateOfBirth)
        
        assertEquals("Should generate 1 record", 1, schedule.size)
        assertEquals("Should be BCG", "BCG", schedule[0].vaccineName)
        assertEquals("Should be dose 1", 1, schedule[0].doseNumber)
    }
    
    @Test
    fun `DPT guideline generates schedule with boosters`() {
        val dpt = IndianImmunizationGuidelines.getGuidelineForVaccine("DPT")
        assertNotNull("DPT guideline should exist", dpt)
        
        val dateOfBirth = Date()
        val schedule = dpt!!.generateScheduleForPatient("patient123", dateOfBirth)
        
        assertTrue("Should generate multiple records", schedule.size > 3)
        assertEquals("First should be DPT", "DPT", schedule[0].vaccineName)
        assertTrue("Should include booster doses", 
            schedule.any { it.vaccineName.contains("Booster") })
    }
    
    @Test
    fun `VaccineAgeSchedule toString formats correctly`() {
        val birthSchedule = VaccineAgeSchedule(0, AgeUnit.BIRTH)
        assertEquals("At birth", birthSchedule.toString())
        
        val weekSchedule = VaccineAgeSchedule(6, AgeUnit.WEEKS)
        assertEquals("6 weeks", weekSchedule.toString())
        
        val monthSchedule = VaccineAgeSchedule(9, AgeUnit.MONTHS)
        assertEquals("9 months", monthSchedule.toString())
        
        val yearSchedule = VaccineAgeSchedule(5, AgeUnit.YEARS)
        assertEquals("5 years", yearSchedule.toString())
    }
    
    @Test
    fun `IndianImmunizationGuideline isDueForAge works correctly`() {
        val guideline = IndianImmunizationGuideline(
            vaccineName = "Test Vaccine",
            vaccineCategory = VaccineCategory.ROUTINE_IMMUNIZATION,
            ageAtDose = listOf(
                VaccineAgeSchedule(6, AgeUnit.WEEKS),
                VaccineAgeSchedule(10, AgeUnit.WEEKS)
            ),
            totalDoses = 2
        )
        
        assertFalse("Should not be due at 1 month", guideline.isDueForAge(1))
        assertTrue("Should be due at 2 months", guideline.isDueForAge(2))
        assertTrue("Should be due at 6 months", guideline.isDueForAge(6))
    }
}
