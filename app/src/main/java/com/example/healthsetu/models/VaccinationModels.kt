package com.example.healthsetu.models

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.ServerTimestamp
import com.google.gson.annotations.SerializedName
import java.util.UUID
import java.util.Calendar
import java.util.Date
import java.util.concurrent.TimeUnit

/**
 * Comprehensive vaccination record with Indian immunization guidelines support
 * Includes scheduling, administration, and certificate generation capabilities
 */
data class VaccinationRecord(
    @DocumentId
    val recordId: String = UUID.randomUUID().toString(),
    val patientId: String = "",
    val vaccineName: String = "",
    val vaccineType: VaccineCategory = VaccineCategory.ROUTINE_IMMUNIZATION,
    val doseNumber: Int = 1,
    val totalDoses: Int = 1,
    val dueDate: Timestamp? = null,
    val administeredDate: Timestamp? = null,
    val administeredBy: String = "",
    val administeredByName: String = "",
    val healthFacility: String = "",
    val batchNumber: String = "",
    val manufacturer: String = "",
    val siteOfInjection: InjectionSite = InjectionSite.LEFT_ARM,
    val status: VaccinationStatus = VaccinationStatus.SCHEDULED,
    val adverseEvents: List<AdverseEvent> = emptyList(),
    val notes: String = "",
    val reminderSent: Boolean = false,
    val reminderDate: Timestamp? = null,
    val certificateGenerated: Boolean = false,
    val certificateUrl: String = "",
    @ServerTimestamp
    val createdAt: Timestamp? = null,
    @ServerTimestamp
    val updatedAt: Timestamp? = null,
    val syncVersion: Int = 1,
    val isDeleted: Boolean = false
) {
    /**
     * Validates vaccination record data
     */
    fun validate(): ValidationResult {
        val errors = mutableListOf<String>()
        
        if (patientId.isBlank()) {
            errors.add("Patient ID is required")
        }
        
        if (vaccineName.isBlank()) {
            errors.add("Vaccine name is required")
        }
        
        if (doseNumber < 1) {
            errors.add("Dose number must be at least 1")
        }
        
        if (totalDoses < 1) {
            errors.add("Total doses must be at least 1")
        }
        
        if (doseNumber > totalDoses) {
            errors.add("Dose number cannot exceed total doses")
        }
        
        if (dueDate == null) {
            errors.add("Due date is required")
        }
        
        // Validate administered vaccination
        if (status == VaccinationStatus.GIVEN) {
            if (administeredDate == null) {
                errors.add("Administration date is required for given vaccinations")
            }
            
            if (administeredBy.isBlank()) {
                errors.add("Administrator ID is required for given vaccinations")
            }
            
            if (batchNumber.isBlank()) {
                errors.add("Batch number is required for given vaccinations")
            }
        }
        
        // Validate adverse events
        adverseEvents.forEachIndexed { index, event ->
            val eventValidation = event.validate()
            if (!eventValidation.isValid) {
                errors.addAll(eventValidation.errors.map { error -> "Adverse event ${index + 1}: $error" })
            }
        }
        
        return ValidationResult(errors.isEmpty(), errors)
    }
    
    /**
     * Checks if vaccination is overdue
     */
    fun isOverdue(): Boolean {
        if (status != VaccinationStatus.SCHEDULED) return false
        val due = dueDate ?: return false
        return due.toDate().before(Date())
    }
    
    /**
     * Checks if vaccination is due within specified days
     */
    fun isDueWithinDays(days: Int): Boolean {
        if (status != VaccinationStatus.SCHEDULED) return false
        val due = dueDate ?: return false
        val daysUntilDue = TimeUnit.MILLISECONDS.toDays(due.toDate().time - System.currentTimeMillis())
        return daysUntilDue in 0..days.toLong()
    }
    
    /**
     * Gets days until due (negative if overdue)
     */
    fun getDaysUntilDue(): Long? {
        val due = dueDate ?: return null
        return TimeUnit.MILLISECONDS.toDays(due.toDate().time - System.currentTimeMillis())
    }
    
    /**
     * Checks if this is the final dose in the series
     */
    fun isFinalDose(): Boolean = doseNumber == totalDoses
    
    /**
     * Checks if adverse events were reported
     */
    fun hasAdverseEvents(): Boolean = adverseEvents.isNotEmpty()
}

/**
 * Immunization schedule for a patient based on age and Indian guidelines
 * Manages complete vaccination schedule from birth to adulthood
 */
data class ImmunizationSchedule(
    val scheduleId: String = UUID.randomUUID().toString(),
    val patientId: String = "",
    val patientName: String = "",
    val dateOfBirth: Timestamp? = null,
    val scheduledVaccinations: List<VaccinationRecord> = emptyList(),
    val completedVaccinations: List<VaccinationRecord> = emptyList(),
    val missedVaccinations: List<VaccinationRecord> = emptyList(),
    val upcomingVaccinations: List<VaccinationRecord> = emptyList(),
    @ServerTimestamp
    val createdAt: Timestamp? = null,
    @ServerTimestamp
    val updatedAt: Timestamp? = null
) {
    /**
     * Validates immunization schedule
     */
    fun validate(): ValidationResult {
        val errors = mutableListOf<String>()
        
        if (patientId.isBlank()) {
            errors.add("Patient ID is required")
        }
        
        if (dateOfBirth == null) {
            errors.add("Date of birth is required")
        }
        
        return ValidationResult(errors.isEmpty(), errors)
    }
    
    /**
     * Calculates vaccination coverage percentage
     */
    fun getCoveragePercentage(): Double {
        val total = scheduledVaccinations.size
        if (total == 0) return 0.0
        val completed = completedVaccinations.size
        return (completed.toDouble() / total.toDouble()) * 100.0
    }
    
    /**
     * Gets count of overdue vaccinations
     */
    fun getOverdueCount(): Int {
        return scheduledVaccinations.count { it.isOverdue() }
    }
    
    /**
     * Gets vaccinations due within next 7 days
     */
    fun getVaccinationsDueThisWeek(): List<VaccinationRecord> {
        return scheduledVaccinations.filter { it.isDueWithinDays(7) }
    }
    
    /**
     * Checks if schedule is up to date
     */
    fun isUpToDate(): Boolean {
        return getOverdueCount() == 0
    }
}

/**
 * Indian immunization guideline definition
 * Based on Universal Immunization Programme (UIP) and IAP guidelines
 */
data class IndianImmunizationGuideline(
    val vaccineName: String,
    val vaccineCategory: VaccineCategory,
    val ageAtDose: List<VaccineAgeSchedule>,
    val totalDoses: Int,
    val boosterDoses: List<VaccineAgeSchedule> = emptyList(),
    val description: String = "",
    val diseasesPrevented: List<String> = emptyList(),
    val contraindications: List<String> = emptyList(),
    val sideEffects: List<String> = emptyList(),
    val isOptional: Boolean = false,
    val isGovernmentProvided: Boolean = true
) {
    /**
     * Generates vaccination schedule for a patient based on date of birth
     */
    fun generateScheduleForPatient(
        patientId: String,
        dateOfBirth: Date
    ): List<VaccinationRecord> {
        val records = mutableListOf<VaccinationRecord>()
        
        // Generate primary dose schedule
        ageAtDose.forEachIndexed { index, ageSchedule ->
            val dueDate = calculateDueDate(dateOfBirth, ageSchedule)
            records.add(
                VaccinationRecord(
                    patientId = patientId,
                    vaccineName = vaccineName,
                    vaccineType = vaccineCategory,
                    doseNumber = index + 1,
                    totalDoses = totalDoses + boosterDoses.size,
                    dueDate = Timestamp(dueDate),
                    status = VaccinationStatus.SCHEDULED
                )
            )
        }
        
        // Generate booster dose schedule
        boosterDoses.forEachIndexed { index, ageSchedule ->
            val dueDate = calculateDueDate(dateOfBirth, ageSchedule)
            records.add(
                VaccinationRecord(
                    patientId = patientId,
                    vaccineName = "$vaccineName (Booster ${index + 1})",
                    vaccineType = vaccineCategory,
                    doseNumber = totalDoses + index + 1,
                    totalDoses = totalDoses + boosterDoses.size,
                    dueDate = Timestamp(dueDate),
                    status = VaccinationStatus.SCHEDULED
                )
            )
        }
        
        return records
    }
    
    /**
     * Calculates due date based on date of birth and age schedule
     */
    private fun calculateDueDate(dateOfBirth: Date, ageSchedule: VaccineAgeSchedule): Date {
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
    
    /**
     * Checks if vaccine is due for a patient of given age
     */
    fun isDueForAge(ageInMonths: Int): Boolean {
        return ageAtDose.any { schedule ->
            val ageInMonthsForDose = when (schedule.unit) {
                AgeUnit.BIRTH -> 0
                AgeUnit.WEEKS -> schedule.value / 4
                AgeUnit.MONTHS -> schedule.value
                AgeUnit.YEARS -> schedule.value * 12
            }
            ageInMonths >= ageInMonthsForDose
        }
    }
}

/**
 * Age schedule for vaccine dose
 */
data class VaccineAgeSchedule(
    val value: Int,
    val unit: AgeUnit,
    val description: String = ""
) {
    override fun toString(): String {
        return when (unit) {
            AgeUnit.BIRTH -> "At birth"
            AgeUnit.WEEKS -> "$value ${if (value == 1) "week" else "weeks"}"
            AgeUnit.MONTHS -> "$value ${if (value == 1) "month" else "months"}"
            AgeUnit.YEARS -> "$value ${if (value == 1) "year" else "years"}"
        }
    }
}

/**
 * Vaccination certificate data for generating official certificates
 */
data class VaccinationCertificate(
    val certificateId: String = UUID.randomUUID().toString(),
    val patientId: String = "",
    val patientName: String = "",
    val dateOfBirth: Timestamp? = null,
    val fatherName: String = "",
    val motherName: String = "",
    val address: String = "",
    val vaccinationRecords: List<VaccinationRecord> = emptyList(),
    val issuedBy: String = "",
    val issuedByName: String = "",
    val healthFacility: String = "",
    @ServerTimestamp
    val issuedDate: Timestamp? = null,
    val certificateNumber: String = "",
    val qrCodeData: String = "",
    val digitalSignature: String = "",
    val isVerified: Boolean = false
) {
    /**
     * Validates certificate data
     */
    fun validate(): ValidationResult {
        val errors = mutableListOf<String>()
        
        if (patientId.isBlank()) {
            errors.add("Patient ID is required")
        }
        
        if (patientName.isBlank()) {
            errors.add("Patient name is required")
        }
        
        if (dateOfBirth == null) {
            errors.add("Date of birth is required")
        }
        
        if (vaccinationRecords.isEmpty()) {
            errors.add("At least one vaccination record is required")
        }
        
        if (issuedBy.isBlank()) {
            errors.add("Issuer ID is required")
        }
        
        if (healthFacility.isBlank()) {
            errors.add("Health facility is required")
        }
        
        return ValidationResult(errors.isEmpty(), errors)
    }
    
    /**
     * Generates QR code data for certificate verification
     */
    fun generateQRCodeData(): String {
        val certificateData = mapOf(
            "type" to "VACCINATION_CERTIFICATE",
            "version" to "1.0",
            "certificateId" to certificateId,
            "certificateNumber" to certificateNumber,
            "patientId" to patientId,
            "patientName" to patientName,
            "dateOfBirth" to dateOfBirth?.toDate()?.time,
            "vaccinations" to vaccinationRecords.map {
                mapOf(
                    "vaccine" to it.vaccineName,
                    "date" to it.administeredDate?.toDate()?.time,
                    "batch" to it.batchNumber
                )
            },
            "issuedBy" to issuedByName,
            "facility" to healthFacility,
            "issuedDate" to issuedDate?.toDate()?.time,
            "signature" to digitalSignature
        )
        return com.google.gson.Gson().toJson(certificateData)
    }
    
    /**
     * Gets certificate summary for display
     */
    fun getSummary(): String {
        val completedCount = vaccinationRecords.count { it.status == VaccinationStatus.GIVEN }
        return "Certificate #$certificateNumber - $completedCount vaccinations completed"
    }
}

/**
 * Adverse event following immunization (AEFI)
 */
data class AdverseEvent(
    val eventId: String = UUID.randomUUID().toString(),
    val eventType: AdverseEventType = AdverseEventType.LOCAL_REACTION,
    val severity: AdverseEventSeverity = AdverseEventSeverity.MILD,
    val description: String = "",
    val onsetTime: Timestamp? = null,
    val duration: String = "",
    val treatment: String = "",
    val outcome: AdverseEventOutcome = AdverseEventOutcome.RECOVERED,
    val reportedBy: String = "",
    @ServerTimestamp
    val reportedDate: Timestamp? = null,
    val requiresFollowUp: Boolean = false
) {
    /**
     * Validates adverse event data
     */
    fun validate(): ValidationResult {
        val errors = mutableListOf<String>()
        
        if (description.isBlank()) {
            errors.add("Event description is required")
        }
        
        if (onsetTime == null) {
            errors.add("Onset time is required")
        }
        
        if (reportedBy.isBlank()) {
            errors.add("Reporter is required")
        }
        
        return ValidationResult(errors.isEmpty(), errors)
    }
    
    /**
     * Checks if event is serious
     */
    fun isSerious(): Boolean {
        return severity in listOf(
            AdverseEventSeverity.SEVERE,
            AdverseEventSeverity.LIFE_THREATENING
        )
    }
}

/**
 * Age-based vaccination recommendation
 */
data class VaccinationRecommendation(
    val recommendationId: String = UUID.randomUUID().toString(),
    val patientId: String = "",
    val patientAge: Int = 0, // Age in months
    val recommendedVaccines: List<String> = emptyList(),
    val overdueVaccines: List<String> = emptyList(),
    val upcomingVaccines: List<String> = emptyList(),
    val priority: RecommendationPriority = RecommendationPriority.ROUTINE,
    val reason: String = "",
    @ServerTimestamp
    val generatedDate: Timestamp? = null
) {
    /**
     * Checks if there are overdue vaccinations
     */
    fun hasOverdueVaccinations(): Boolean = overdueVaccines.isNotEmpty()
    
    /**
     * Gets total recommended vaccines
     */
    fun getTotalRecommendations(): Int = recommendedVaccines.size
}

// Enums for vaccination models

enum class VaccineCategory {
    @SerializedName("ROUTINE_IMMUNIZATION") ROUTINE_IMMUNIZATION,
    @SerializedName("SEASONAL") SEASONAL,
    @SerializedName("CAMPAIGN") CAMPAIGN,
    @SerializedName("CATCH_UP") CATCH_UP,
    @SerializedName("OUTBREAK_RESPONSE") OUTBREAK_RESPONSE,
    @SerializedName("TRAVEL") TRAVEL,
    @SerializedName("OPTIONAL") OPTIONAL
}

enum class VaccinationStatus {
    @SerializedName("SCHEDULED") SCHEDULED,
    @SerializedName("GIVEN") GIVEN,
    @SerializedName("MISSED") MISSED,
    @SerializedName("CONTRAINDICATED") CONTRAINDICATED,
    @SerializedName("DEFERRED") DEFERRED,
    @SerializedName("CANCELLED") CANCELLED
}

enum class InjectionSite {
    @SerializedName("LEFT_ARM") LEFT_ARM,
    @SerializedName("RIGHT_ARM") RIGHT_ARM,
    @SerializedName("LEFT_THIGH") LEFT_THIGH,
    @SerializedName("RIGHT_THIGH") RIGHT_THIGH,
    @SerializedName("ORAL") ORAL,
    @SerializedName("NASAL") NASAL,
    @SerializedName("OTHER") OTHER
}

enum class AgeUnit {
    @SerializedName("BIRTH") BIRTH,
    @SerializedName("WEEKS") WEEKS,
    @SerializedName("MONTHS") MONTHS,
    @SerializedName("YEARS") YEARS
}

enum class AdverseEventType {
    @SerializedName("LOCAL_REACTION") LOCAL_REACTION,
    @SerializedName("FEVER") FEVER,
    @SerializedName("ALLERGIC_REACTION") ALLERGIC_REACTION,
    @SerializedName("ANAPHYLAXIS") ANAPHYLAXIS,
    @SerializedName("SEIZURE") SEIZURE,
    @SerializedName("ENCEPHALOPATHY") ENCEPHALOPATHY,
    @SerializedName("OTHER") OTHER
}

enum class AdverseEventSeverity {
    @SerializedName("MILD") MILD,
    @SerializedName("MODERATE") MODERATE,
    @SerializedName("SEVERE") SEVERE,
    @SerializedName("LIFE_THREATENING") LIFE_THREATENING
}

enum class AdverseEventOutcome {
    @SerializedName("RECOVERED") RECOVERED,
    @SerializedName("RECOVERING") RECOVERING,
    @SerializedName("NOT_RECOVERED") NOT_RECOVERED,
    @SerializedName("FATAL") FATAL,
    @SerializedName("UNKNOWN") UNKNOWN
}

enum class RecommendationPriority {
    @SerializedName("URGENT") URGENT,
    @SerializedName("HIGH") HIGH,
    @SerializedName("ROUTINE") ROUTINE,
    @SerializedName("OPTIONAL") OPTIONAL
}
