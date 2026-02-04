package com.example.healthsetu.models

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.ServerTimestamp
import com.google.gson.annotations.SerializedName
import java.util.UUID

/**
 * Main data class representing a villager's complete profile
 * Includes personal information and health card data
 */
data class VillagerProfile(
    @DocumentId
    val id: String = "",
    val personalInfo: PersonalInfo = PersonalInfo(),
    val healthCard: HealthCard = HealthCard(),
    val emergencyContacts: List<EmergencyContact> = emptyList(),
    @ServerTimestamp
    val createdAt: Timestamp? = null,
    @ServerTimestamp
    val updatedAt: Timestamp? = null,
    val createdBy: String = "", // Health worker ID who created this record
    val lastSyncVersion: Int = 1
) {
    /**
     * Validates the villager profile data
     */
    fun validate(): ValidationResult {
        val errors = mutableListOf<String>()
        
        // Validate personal info
        val personalInfoValidation = personalInfo.validate()
        if (!personalInfoValidation.isValid) {
            errors.addAll(personalInfoValidation.errors)
        }
        
        // Validate health card
        val healthCardValidation = healthCard.validate()
        if (!healthCardValidation.isValid) {
            errors.addAll(healthCardValidation.errors)
        }
        
        // Validate emergency contacts
        if (emergencyContacts.isEmpty()) {
            errors.add("At least one emergency contact is required")
        } else {
            emergencyContacts.forEachIndexed { index, contact ->
                val contactValidation = contact.validate()
                if (!contactValidation.isValid) {
                    errors.addAll(contactValidation.errors.map { error -> "Emergency contact ${index + 1}: $error" })
                }
            }
        }
        
        return ValidationResult(errors.isEmpty(), errors)
    }
}

/**
 * Personal information data class
 */
data class PersonalInfo(
    val name: String = "",
    val age: Int = 0,
    val gender: Gender = Gender.OTHER,
    val phoneNumber: String = "",
    val address: String = "",
    val village: String = "",
    val district: String = "",
    val state: String = "",
    val pinCode: String = ""
) {
    /**
     * Validates personal information
     */
    fun validate(): ValidationResult {
        val errors = mutableListOf<String>()
        
        if (name.isBlank()) {
            errors.add("Name is required")
        } else if (name.length < 2) {
            errors.add("Name must be at least 2 characters long")
        }
        
        if (age <= 0 || age > 150) {
            errors.add("Age must be between 1 and 150")
        }
        
        if (phoneNumber.isBlank()) {
            errors.add("Phone number is required")
        } else if (!phoneNumber.matches(Regex("^[+]?[0-9]{10,15}$"))) {
            errors.add("Phone number must be 10-15 digits")
        }
        
        if (address.isBlank()) {
            errors.add("Address is required")
        }
        
        if (village.isBlank()) {
            errors.add("Village is required")
        }
        
        if (district.isBlank()) {
            errors.add("District is required")
        }
        
        if (state.isBlank()) {
            errors.add("State is required")
        }
        
        if (pinCode.isNotBlank() && !pinCode.matches(Regex("^[0-9]{6}$"))) {
            errors.add("PIN code must be 6 digits")
        }
        
        return ValidationResult(errors.isEmpty(), errors)
    }
}

/**
 * Digital health card data class containing all medical information
 */
data class HealthCard(
    val cardId: String = UUID.randomUUID().toString(),
    val qrCodeData: String = "",
    val bloodGroup: BloodGroup = BloodGroup.UNKNOWN,
    val allergies: List<Allergy> = emptyList(),
    val chronicConditions: List<ChronicCondition> = emptyList(),
    val currentMedications: List<Medication> = emptyList(),
    val vaccinationRecords: List<VaccinationRecord> = emptyList(),
    val medicalHistory: List<MedicalHistoryEntry> = emptyList(),
    @ServerTimestamp
    val issuedAt: Timestamp? = null,
    @ServerTimestamp
    val lastUpdated: Timestamp? = null
) {
    /**
     * Validates health card data
     */
    fun validate(): ValidationResult {
        val errors = mutableListOf<String>()
        
        if (cardId.isBlank()) {
            errors.add("Health card ID is required")
        }
        
        // Validate allergies
        allergies.forEachIndexed { index, allergy ->
            val allergyValidation = allergy.validate()
            if (!allergyValidation.isValid) {
                errors.addAll(allergyValidation.errors.map { error -> "Allergy ${index + 1}: $error" })
            }
        }
        
        // Validate chronic conditions
        chronicConditions.forEachIndexed { index, condition ->
            val conditionValidation = condition.validate()
            if (!conditionValidation.isValid) {
                errors.addAll(conditionValidation.errors.map { error -> "Chronic condition ${index + 1}: $error" })
            }
        }
        
        // Validate medications
        currentMedications.forEachIndexed { index, medication ->
            val medicationValidation = medication.validate()
            if (!medicationValidation.isValid) {
                errors.addAll(medicationValidation.errors.map { error -> "Medication ${index + 1}: $error" })
            }
        }
        
        // Validate vaccination records
        vaccinationRecords.forEachIndexed { index, vaccination ->
            val vaccinationValidation = vaccination.validate()
            if (!vaccinationValidation.isValid) {
                errors.addAll(vaccinationValidation.errors.map { error -> "Vaccination ${index + 1}: $error" })
            }
        }
        
        // Validate medical history
        medicalHistory.forEachIndexed { index, entry ->
            val entryValidation = entry.validate()
            if (!entryValidation.isValid) {
                errors.addAll(entryValidation.errors.map { error -> "Medical history ${index + 1}: $error" })
            }
        }
        
        return ValidationResult(errors.isEmpty(), errors)
    }
    
    /**
     * Generates QR code data string containing essential health information
     */
    fun generateQRCodeData(): String {
        val essentialData = mapOf(
            "type" to "HEALTHSETU_CARD",
            "version" to "1.0",
            "cardId" to cardId,
            "bloodGroup" to bloodGroup.name,
            "allergies" to allergies.map { it.name },
            "chronicConditions" to chronicConditions.map { it.name },
            "emergencyMedications" to currentMedications.filter { it.isEmergencyMedication }.map { it.name },
            "timestamp" to System.currentTimeMillis()
        )
        return com.google.gson.Gson().toJson(essentialData)
    }
}

/**
 * Emergency contact information
 */
data class EmergencyContact(
    val name: String = "",
    val relationship: Relationship = Relationship.OTHER,
    val phoneNumber: String = "",
    val alternatePhoneNumber: String = "",
    val address: String = ""
) {
    /**
     * Validates emergency contact data
     */
    fun validate(): ValidationResult {
        val errors = mutableListOf<String>()
        
        if (name.isBlank()) {
            errors.add("Contact name is required")
        }
        
        if (phoneNumber.isBlank()) {
            errors.add("Phone number is required")
        } else if (!phoneNumber.matches(Regex("^[+]?[0-9]{10,15}$"))) {
            errors.add("Phone number must be 10-15 digits")
        }
        
        if (alternatePhoneNumber.isNotBlank() && !alternatePhoneNumber.matches(Regex("^[+]?[0-9]{10,15}$"))) {
            errors.add("Alternate phone number must be 10-15 digits")
        }
        
        return ValidationResult(errors.isEmpty(), errors)
    }
}

/**
 * Allergy information
 */
data class Allergy(
    val name: String = "",
    val severity: AllergySeverity = AllergySeverity.MILD,
    val reaction: String = "",
    val diagnosedDate: Timestamp? = null,
    val notes: String = ""
) {
    /**
     * Validates allergy data
     */
    fun validate(): ValidationResult {
        val errors = mutableListOf<String>()
        
        if (name.isBlank()) {
            errors.add("Allergy name is required")
        }
        
        if (reaction.isBlank()) {
            errors.add("Allergic reaction description is required")
        }
        
        return ValidationResult(errors.isEmpty(), errors)
    }
}

/**
 * Chronic condition information
 */
data class ChronicCondition(
    val name: String = "",
    val diagnosedDate: Timestamp? = null,
    val severity: ConditionSeverity = ConditionSeverity.MILD,
    val currentStatus: ConditionStatus = ConditionStatus.STABLE,
    val notes: String = ""
) {
    /**
     * Validates chronic condition data
     */
    fun validate(): ValidationResult {
        val errors = mutableListOf<String>()
        
        if (name.isBlank()) {
            errors.add("Condition name is required")
        }
        
        return ValidationResult(errors.isEmpty(), errors)
    }
}

/**
 * Medication information
 */
data class Medication(
    val name: String = "",
    val dosage: String = "",
    val frequency: MedicationFrequency = MedicationFrequency.AS_NEEDED,
    val startDate: Timestamp? = null,
    val endDate: Timestamp? = null,
    val prescribedBy: String = "",
    val isEmergencyMedication: Boolean = false,
    val notes: String = ""
) {
    /**
     * Validates medication data
     */
    fun validate(): ValidationResult {
        val errors = mutableListOf<String>()
        
        if (name.isBlank()) {
            errors.add("Medication name is required")
        }
        
        if (dosage.isBlank()) {
            errors.add("Dosage is required")
        }
        
        if (prescribedBy.isBlank()) {
            errors.add("Prescribing doctor is required")
        }
        
        return ValidationResult(errors.isEmpty(), errors)
    }
}

/**
 * Vaccination record information
 */
data class VaccinationRecord(
    val vaccineName: String = "",
    val vaccineType: VaccineType = VaccineType.OTHER,
    val administeredDate: Timestamp? = null,
    val nextDueDate: Timestamp? = null,
    val batchNumber: String = "",
    val administeredBy: String = "",
    val administrationSite: String = "",
    val notes: String = ""
) {
    /**
     * Validates vaccination record data
     */
    fun validate(): ValidationResult {
        val errors = mutableListOf<String>()
        
        if (vaccineName.isBlank()) {
            errors.add("Vaccine name is required")
        }
        
        if (administeredDate == null) {
            errors.add("Administration date is required")
        }
        
        if (administeredBy.isBlank()) {
            errors.add("Administrator name is required")
        }
        
        return ValidationResult(errors.isEmpty(), errors)
    }
}

/**
 * Medical history entry
 */
data class MedicalHistoryEntry(
    val date: Timestamp? = null,
    val condition: String = "",
    val treatment: String = "",
    val doctor: String = "",
    val hospital: String = "",
    val outcome: TreatmentOutcome = TreatmentOutcome.ONGOING,
    val notes: String = ""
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
 * Validation result data class
 */
data class ValidationResult(
    val isValid: Boolean,
    val errors: List<String> = emptyList()
)

// Enums for various health card fields

enum class Gender {
    @SerializedName("MALE") MALE,
    @SerializedName("FEMALE") FEMALE,
    @SerializedName("OTHER") OTHER
}

enum class BloodGroup {
    @SerializedName("A_POSITIVE") A_POSITIVE,
    @SerializedName("A_NEGATIVE") A_NEGATIVE,
    @SerializedName("B_POSITIVE") B_POSITIVE,
    @SerializedName("B_NEGATIVE") B_NEGATIVE,
    @SerializedName("AB_POSITIVE") AB_POSITIVE,
    @SerializedName("AB_NEGATIVE") AB_NEGATIVE,
    @SerializedName("O_POSITIVE") O_POSITIVE,
    @SerializedName("O_NEGATIVE") O_NEGATIVE,
    @SerializedName("UNKNOWN") UNKNOWN
}

enum class Relationship {
    @SerializedName("SPOUSE") SPOUSE,
    @SerializedName("PARENT") PARENT,
    @SerializedName("CHILD") CHILD,
    @SerializedName("SIBLING") SIBLING,
    @SerializedName("RELATIVE") RELATIVE,
    @SerializedName("FRIEND") FRIEND,
    @SerializedName("NEIGHBOR") NEIGHBOR,
    @SerializedName("OTHER") OTHER
}

enum class AllergySeverity {
    @SerializedName("MILD") MILD,
    @SerializedName("MODERATE") MODERATE,
    @SerializedName("SEVERE") SEVERE,
    @SerializedName("LIFE_THREATENING") LIFE_THREATENING
}

enum class ConditionSeverity {
    @SerializedName("MILD") MILD,
    @SerializedName("MODERATE") MODERATE,
    @SerializedName("SEVERE") SEVERE
}

enum class ConditionStatus {
    @SerializedName("STABLE") STABLE,
    @SerializedName("IMPROVING") IMPROVING,
    @SerializedName("WORSENING") WORSENING,
    @SerializedName("CRITICAL") CRITICAL
}

enum class MedicationFrequency {
    @SerializedName("ONCE_DAILY") ONCE_DAILY,
    @SerializedName("TWICE_DAILY") TWICE_DAILY,
    @SerializedName("THREE_TIMES_DAILY") THREE_TIMES_DAILY,
    @SerializedName("FOUR_TIMES_DAILY") FOUR_TIMES_DAILY,
    @SerializedName("AS_NEEDED") AS_NEEDED,
    @SerializedName("WEEKLY") WEEKLY,
    @SerializedName("MONTHLY") MONTHLY
}

enum class VaccineType {
    @SerializedName("ROUTINE_IMMUNIZATION") ROUTINE_IMMUNIZATION,
    @SerializedName("SEASONAL") SEASONAL,
    @SerializedName("TRAVEL") TRAVEL,
    @SerializedName("EMERGENCY") EMERGENCY,
    @SerializedName("OTHER") OTHER
}

enum class TreatmentOutcome {
    @SerializedName("CURED") CURED,
    @SerializedName("IMPROVED") IMPROVED,
    @SerializedName("STABLE") STABLE,
    @SerializedName("ONGOING") ONGOING,
    @SerializedName("WORSENED") WORSENED
}