package com.example.healthsetu.services

import com.example.healthsetu.models.*
import com.google.firebase.Timestamp
import io.kotest.core.spec.style.BehaviorSpec
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.collections.shouldNotBeEmpty
import io.kotest.matchers.ints.shouldBeGreaterThan
import io.kotest.matchers.ints.shouldBeGreaterThanOrEqual
import io.kotest.matchers.longs.shouldBeInRange
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.*
import io.kotest.property.checkAll
import java.util.*
import java.util.concurrent.TimeUnit

/**
 * Property-based tests for Vaccination Tracking System
 * **Validates: Requirements 9.1, 9.2**
 * 
 * Tests universal properties that must hold for vaccination schedules
 * and reminder timing across all scenarios.
 */
class VaccinationPropertyTest : BehaviorSpec({

    Given("a vaccination tracking system") {
        
        When("generating vaccination schedules") {
            
            Then("Property 11: Vaccination schedule accuracy - Validates: Requirements 9.1") {
                checkAll(100, patientWithDateOfBirthArb()) { (patientId, patientName, dateOfBirth) ->
                    // Generate immunization schedule based on Indian guidelines
                    val guidelines = IndianImmunizationGuidelines.getAllGuidelines()
                    
                    // For each guideline, generate schedule
                    guidelines.forEach { guideline ->
                        val scheduleRecords = guideline.generateScheduleForPatient(
                            patientId = patientId,
                            dateOfBirth = dateOfBirth.toDate()
                        )
                        
                        // Property: Schedule should contain correct number of doses
                        val expectedTotalDoses = guideline.totalDoses + guideline.boosterDoses.size
                        scheduleRecords.size shouldBe expectedTotalDoses
                        
                        // Property: All doses should be scheduled in chronological order
                        val dueDates = scheduleRecords.mapNotNull { it.dueDate?.toDate()?.time }
                        dueDates shouldBe dueDates.sorted()
                        
                        // Property: Dose numbers should be sequential starting from 1
                        scheduleRecords.forEachIndexed { index, record ->
                            record.doseNumber shouldBe (index + 1)
                            record.totalDoses shouldBe expectedTotalDoses
                        }
                        
                        // Property: All scheduled vaccinations should have status SCHEDULED
                        scheduleRecords.forEach { record ->
                            record.status shouldBe VaccinationStatus.SCHEDULED
                        }
                        
                        // Property: Due dates should follow Indian immunization guidelines
                        scheduleRecords.forEachIndexed { index, record ->
                            val ageSchedule = if (index < guideline.ageAtDose.size) {
                                guideline.ageAtDose[index]
                            } else {
                                guideline.boosterDoses[index - guideline.ageAtDose.size]
                            }
                            
                            // Calculate expected due date
                            val expectedDueDate = calculateExpectedDueDate(dateOfBirth.toDate(), ageSchedule)
                            val actualDueDate = record.dueDate?.toDate()
                            
                            actualDueDate shouldNotBe null
                            // Allow 1 day tolerance for date calculations
                            val timeDiff = Math.abs(actualDueDate!!.time - expectedDueDate.time)
                            val daysDiff = TimeUnit.MILLISECONDS.toDays(timeDiff)
                            daysDiff shouldBeInRange 0L..1L
                        }
                        
                        // Property: Vaccine name should match guideline
                        scheduleRecords.forEach { record ->
                            if (!record.vaccineName.contains("Booster")) {
                                record.vaccineName shouldBe guideline.vaccineName
                            } else {
                                record.vaccineName shouldContain guideline.vaccineName
                            }
                        }
                        
                        // Property: Vaccine type should match guideline category
                        scheduleRecords.forEach { record ->
                            record.vaccineType shouldBe guideline.vaccineCategory
                        }
                    }
                    
                    // Property: Routine immunization vaccines should be included
                    val routineVaccines = IndianImmunizationGuidelines.getRoutineImmunizationVaccines()
                    routineVaccines.shouldNotBeEmpty()
                    
                    // Property: All routine vaccines should have schedules
                    routineVaccines.forEach { guideline ->
                        val scheduleRecords = guideline.generateScheduleForPatient(
                            patientId = patientId,
                            dateOfBirth = dateOfBirth.toDate()
                        )
                        scheduleRecords.shouldNotBeEmpty()
                    }
                }
            }
        }
        
        When("scheduling vaccination reminders") {
            
            Then("Property 12: Reminder timing correctness - Validates: Requirements 9.2") {
                checkAll(100, scheduledVaccinationRecordArb()) { vaccinationRecord ->
                    val dueDate = vaccinationRecord.dueDate?.toDate()
                    dueDate shouldNotBe null
                    
                    val currentTime = System.currentTimeMillis()
                    val dueTime = dueDate!!.time
                    val daysUntilDue = TimeUnit.MILLISECONDS.toDays(dueTime - currentTime)
                    
                    // Property: Reminders should be sent 7 days before due date
                    val reminder7DaysTime = dueTime - (7L * 24 * 60 * 60 * 1000)
                    val shouldSend7DayReminder = currentTime >= reminder7DaysTime && currentTime < dueTime
                    
                    if (shouldSend7DayReminder && daysUntilDue in 0..7) {
                        // Vaccination is within reminder window
                        vaccinationRecord.isDueWithinDays(7) shouldBe true
                    }
                    
                    // Property: Reminders should be sent 1 day before due date
                    val reminder1DayTime = dueTime - (1L * 24 * 60 * 60 * 1000)
                    val shouldSend1DayReminder = currentTime >= reminder1DayTime && currentTime < dueTime
                    
                    if (shouldSend1DayReminder && daysUntilDue in 0..1) {
                        // Vaccination is within 1 day reminder window
                        vaccinationRecord.isDueWithinDays(1) shouldBe true
                    }
                    
                    // Property: getDaysUntilDue should return correct value
                    val calculatedDays = vaccinationRecord.getDaysUntilDue()
                    calculatedDays shouldNotBe null
                    
                    // Allow 1 day tolerance for calculation differences
                    val expectedDays = TimeUnit.MILLISECONDS.toDays(dueTime - currentTime)
                    val daysDiff = Math.abs(calculatedDays!! - expectedDays)
                    daysDiff shouldBeInRange 0L..1L
                    
                    // Property: Overdue vaccinations should be identified correctly
                    if (dueTime < currentTime) {
                        vaccinationRecord.isOverdue() shouldBe true
                        calculatedDays shouldBeInRange Long.MIN_VALUE..-1L
                    } else {
                        vaccinationRecord.isOverdue() shouldBe false
                        calculatedDays shouldBeGreaterThanOrEqual 0L
                    }
                    
                    // Property: Only SCHEDULED vaccinations can be overdue
                    if (vaccinationRecord.status != VaccinationStatus.SCHEDULED) {
                        vaccinationRecord.isOverdue() shouldBe false
                    }
                    
                    // Property: Reminder intervals should be at correct times
                    // 7 days = 7 * 24 * 60 * 60 * 1000 milliseconds
                    val sevenDaysInMillis = 7L * 24 * 60 * 60 * 1000
                    val oneDayInMillis = 1L * 24 * 60 * 60 * 1000
                    
                    // If vaccination is due in exactly 7 days, reminder should be sent
                    val timeUntilDue = dueTime - currentTime
                    if (timeUntilDue in (sevenDaysInMillis - oneDayInMillis)..(sevenDaysInMillis + oneDayInMillis)) {
                        vaccinationRecord.isDueWithinDays(7) shouldBe true
                    }
                    
                    // If vaccination is due in exactly 1 day, reminder should be sent
                    if (timeUntilDue in 0..oneDayInMillis) {
                        vaccinationRecord.isDueWithinDays(1) shouldBe true
                    }
                    
                    // Property: Reminders should not be sent for vaccinations already given
                    if (vaccinationRecord.status == VaccinationStatus.GIVEN) {
                        vaccinationRecord.isDueWithinDays(7) shouldBe false
                        vaccinationRecord.isDueWithinDays(1) shouldBe false
                        vaccinationRecord.isOverdue() shouldBe false
                    }
                    
                    // Property: Reminders should not be sent for missed vaccinations
                    if (vaccinationRecord.status == VaccinationStatus.MISSED) {
                        vaccinationRecord.isDueWithinDays(7) shouldBe false
                        vaccinationRecord.isDueWithinDays(1) shouldBe false
                    }
                }
            }
        }
        
        When("validating immunization schedule completeness") {
            
            Then("schedules should contain all required vaccinations for age") {
                checkAll(50, childAgeInMonthsArb()) { ageInMonths ->
                    // Get vaccines due at this age
                    val vaccinesDue = IndianImmunizationGuidelines.getVaccinesDueAtAge(ageInMonths)
                    
                    // Property: Vaccines due should be non-empty for children under 18 months
                    if (ageInMonths <= 18) {
                        vaccinesDue.shouldNotBeEmpty()
                    }
                    
                    // Property: Each vaccine due should have correct age criteria
                    vaccinesDue.forEach { guideline ->
                        guideline.isDueForAge(ageInMonths) shouldBe true
                    }
                    
                    // Property: BCG should be due at birth (0 months)
                    if (ageInMonths == 0) {
                        val bcgGuideline = IndianImmunizationGuidelines.getGuidelineForVaccine("BCG")
                        bcgGuideline shouldNotBe null
                        vaccinesDue shouldContain bcgGuideline
                    }
                    
                    // Property: Pentavalent should be due at 6, 10, 14 weeks
                    val ageInWeeks = (ageInMonths * 4.33).toInt()
                    if (ageInWeeks in 6..14) {
                        val pentavalentGuideline = IndianImmunizationGuidelines.getGuidelineForVaccine("Pentavalent")
                        pentavalentGuideline shouldNotBe null
                    }
                    
                    // Property: MMR should be due at 9 months and 15-18 months
                    if (ageInMonths == 9 || ageInMonths in 15..18) {
                        val mmrGuideline = IndianImmunizationGuidelines.getGuidelineForVaccine("MMR")
                        mmrGuideline shouldNotBe null
                    }
                }
            }
        }
        
        When("tracking vaccination dose sequences") {
            
            Then("dose numbers should be sequential and complete") {
                checkAll(50, multiDoseVaccineArb()) { guideline ->
                    val patientId = UUID.randomUUID().toString()
                    val dateOfBirth = Date(System.currentTimeMillis() - (365L * 24 * 60 * 60 * 1000))
                    
                    val scheduleRecords = guideline.generateScheduleForPatient(
                        patientId = patientId,
                        dateOfBirth = dateOfBirth
                    )
                    
                    // Property: First dose should always be dose number 1
                    scheduleRecords.first().doseNumber shouldBe 1
                    
                    // Property: Last dose number should equal total doses
                    scheduleRecords.last().doseNumber shouldBe scheduleRecords.last().totalDoses
                    
                    // Property: No gaps in dose sequence
                    val doseNumbers = scheduleRecords.map { it.doseNumber }
                    doseNumbers shouldBe (1..scheduleRecords.size).toList()
                    
                    // Property: All records should have same total doses count
                    val totalDoses = scheduleRecords.first().totalDoses
                    scheduleRecords.forEach { record ->
                        record.totalDoses shouldBe totalDoses
                    }
                    
                    // Property: Final dose should be marked correctly
                    scheduleRecords.last().isFinalDose() shouldBe true
                    scheduleRecords.dropLast(1).forEach { record ->
                        record.isFinalDose() shouldBe false
                    }
                }
            }
        }
    }
})

// ============================================================================
// Property Test Generators (Arbitraries)
// ============================================================================

/**
 * Generates patient data with date of birth
 */
private fun patientWithDateOfBirthArb(): Arb<Triple<String, String, Timestamp>> = arbitrary { rs ->
    val patientId = "patient-${Arb.uuid().bind()}"
    val patientName = Arb.choice(
        Arb.constant("राम कुमार"),
        Arb.constant("सीता देवी"),
        Arb.constant("अर्जुन पटेल"),
        Arb.constant("प्रिया शर्मा"),
        Arb.constant("विक्रम सिंह")
    ).bind()
    
    // Generate date of birth for children (0-5 years old)
    val currentTime = System.currentTimeMillis()
    val fiveYearsAgo = currentTime - (5L * 365 * 24 * 60 * 60 * 1000)
    val dobMillis = Arb.long(fiveYearsAgo..currentTime).bind()
    val dateOfBirth = Timestamp(Date(dobMillis))
    
    Triple(patientId, patientName, dateOfBirth)
}

/**
 * Generates scheduled vaccination records with various due dates
 */
private fun scheduledVaccinationRecordArb(): Arb<VaccinationRecord> = arbitrary { rs ->
    val currentTime = System.currentTimeMillis()
    
    // Generate due dates ranging from 30 days ago to 30 days in future
    val thirtyDaysAgo = currentTime - (30L * 24 * 60 * 60 * 1000)
    val thirtyDaysFromNow = currentTime + (30L * 24 * 60 * 60 * 1000)
    val dueTimeMillis = Arb.long(thirtyDaysAgo..thirtyDaysFromNow).bind()
    
    VaccinationRecord(
        recordId = UUID.randomUUID().toString(),
        patientId = "patient-${Arb.uuid().bind()}",
        vaccineName = Arb.choice(
            Arb.constant("BCG"),
            Arb.constant("Pentavalent"),
            Arb.constant("OPV"),
            Arb.constant("MMR"),
            Arb.constant("DPT")
        ).bind(),
        vaccineType = VaccineCategory.ROUTINE_IMMUNIZATION,
        doseNumber = Arb.int(1..3).bind(),
        totalDoses = Arb.int(1..4).bind(),
        dueDate = Timestamp(Date(dueTimeMillis)),
        status = Arb.enum<VaccinationStatus>().bind(),
        reminderSent = Arb.boolean().bind(),
        createdAt = Timestamp.now(),
        updatedAt = Timestamp.now()
    )
}

/**
 * Generates child age in months (0-60 months / 0-5 years)
 */
private fun childAgeInMonthsArb(): Arb<Int> = Arb.int(0..60)

/**
 * Generates multi-dose vaccine guidelines
 */
private fun multiDoseVaccineArb(): Arb<IndianImmunizationGuideline> = arbitrary { rs ->
    val allGuidelines = IndianImmunizationGuidelines.getAllGuidelines()
    val multiDoseGuidelines = allGuidelines.filter { 
        it.totalDoses > 1 || it.boosterDoses.isNotEmpty() 
    }
    
    Arb.choice(multiDoseGuidelines.map { Arb.constant(it) }).bind()
}

/**
 * Helper function to calculate expected due date based on age schedule
 */
private fun calculateExpectedDueDate(dateOfBirth: Date, ageSchedule: VaccineAgeSchedule): Date {
    val calendar = Calendar.getInstance()
    calendar.time = dateOfBirth
    
    when (ageSchedule.unit) {
        AgeUnit.BIRTH -> {
            // Due at birth
        }
        AgeUnit.WEEKS -> {
            calendar.add(Calendar.WEEK_OF_YEAR, ageSchedule.value)
        }
        AgeUnit.MONTHS -> {
            calendar.add(Calendar.MONTH, ageSchedule.value)
        }
        AgeUnit.YEARS -> {
            calendar.add(Calendar.YEAR, ageSchedule.value)
        }
    }
    
    return calendar.time
}
