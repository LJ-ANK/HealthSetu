package com.example.healthsetu.models

import com.google.firebase.Timestamp
import org.junit.Test
import org.junit.Assert.*
import java.util.*

/**
 * Unit tests for HealthCard data models
 * Tests validation, serialization, and core functionality
 */
class HealthCardModelsTest {

    @Test
    fun `test VillagerProfile validation with valid data`() {
        val validProfile = createValidVillagerProfile()
        val result = validProfile.validate()
        
        assertTrue("Valid profile should pass validation", result.isValid)
        assertTrue("Valid profile should have no errors", result.errors.isEmpty())
    }

    @Test
    fun `test VillagerProfile validation with invalid personal info`() {
        val invalidProfile = VillagerProfile(
            personalInfo = PersonalInfo(
                name = "", // Invalid: empty name
                age = -1,  // Invalid: negative age
                phoneNumber = "123", // Invalid: too short
                address = "", // Invalid: empty address
                village = "", // Invalid: empty village
                district = "", // Invalid: empty district
                state = "" // Invalid: empty state
            ),
            emergencyContacts = listOf(
                EmergencyContact(
                    name = "Test Contact",
                    phoneNumber = "9876543210"
                )
            )
        )
        
        val result = invalidProfile.validate()
        
        assertFalse("Invalid profile should fail validation", result.isValid)
        assertTrue("Invalid profile should have errors", result.errors.isNotEmpty())
        assertTrue("Should contain name error", result.errors.any { it.contains("Name is required") })
        assertTrue("Should contain age error", result.errors.any { it.contains("Age must be between") })
        assertTrue("Should contain phone error", result.errors.any { it.contains("Phone number must be") })
    }

    @Test
    fun `test HealthCard validation with valid data`() {
        val validHealthCard = createValidHealthCard()
        val result = validHealthCard.validate()
        
        assertTrue("Valid health card should pass validation", result.isValid)
        assertTrue("Valid health card should have no errors", result.errors.isEmpty())
    }

    @Test
    fun `test HealthCard QR code generation`() {
        val healthCard = createValidHealthCard()
        val qrData = healthCard.generateQRCodeData()
        
        assertNotNull("QR code data should not be null", qrData)
        assertTrue("QR code data should not be empty", qrData.isNotEmpty())
        assertTrue("QR code should contain card ID", qrData.contains(healthCard.cardId))
        assertTrue("QR code should contain blood group", qrData.contains(healthCard.bloodGroup.name))
    }

    @Test
    fun `test Allergy validation`() {
        val validAllergy = Allergy(
            name = "Penicillin",
            severity = AllergySeverity.SEVERE,
            reaction = "Skin rash and difficulty breathing"
        )
        
        val result = validAllergy.validate()
        assertTrue("Valid allergy should pass validation", result.isValid)
        
        val invalidAllergy = Allergy(
            name = "", // Invalid: empty name
            reaction = "" // Invalid: empty reaction
        )
        
        val invalidResult = invalidAllergy.validate()
        assertFalse("Invalid allergy should fail validation", invalidResult.isValid)
        assertTrue("Should contain name error", invalidResult.errors.any { it.contains("Allergy name is required") })
        assertTrue("Should contain reaction error", invalidResult.errors.any { it.contains("Allergic reaction description is required") })
    }

    @Test
    fun `test Medication validation`() {
        val validMedication = Medication(
            name = "Metformin",
            dosage = "500mg",
            frequency = MedicationFrequency.TWICE_DAILY,
            prescribedBy = "Dr. Smith"
        )
        
        val result = validMedication.validate()
        assertTrue("Valid medication should pass validation", result.isValid)
        
        val invalidMedication = Medication(
            name = "", // Invalid: empty name
            dosage = "", // Invalid: empty dosage
            prescribedBy = "" // Invalid: empty prescriber
        )
        
        val invalidResult = invalidMedication.validate()
        assertFalse("Invalid medication should fail validation", invalidResult.isValid)
        assertTrue("Should contain name error", invalidResult.errors.any { it.contains("Medication name is required") })
        assertTrue("Should contain dosage error", invalidResult.errors.any { it.contains("Dosage is required") })
        assertTrue("Should contain prescriber error", invalidResult.errors.any { it.contains("Prescribing doctor is required") })
    }

    @Test
    fun `test VaccinationRecord validation`() {
        val validVaccination = VaccinationRecord(
            vaccineName = "COVID-19 Vaccine",
            administeredDate = Timestamp.now(),
            administeredBy = "Nurse Johnson"
        )
        
        val result = validVaccination.validate()
        assertTrue("Valid vaccination should pass validation", result.isValid)
        
        val invalidVaccination = VaccinationRecord(
            vaccineName = "", // Invalid: empty name
            administeredDate = null, // Invalid: null date
            administeredBy = "" // Invalid: empty administrator
        )
        
        val invalidResult = invalidVaccination.validate()
        assertFalse("Invalid vaccination should fail validation", invalidResult.isValid)
        assertTrue("Should contain name error", invalidResult.errors.any { it.contains("Vaccine name is required") })
        assertTrue("Should contain date error", invalidResult.errors.any { it.contains("Administration date is required") })
        assertTrue("Should contain administrator error", invalidResult.errors.any { it.contains("Administrator name is required") })
    }

    @Test
    fun `test EmergencyContact validation`() {
        val validContact = EmergencyContact(
            name = "John Doe",
            relationship = Relationship.SPOUSE,
            phoneNumber = "9876543210"
        )
        
        val result = validContact.validate()
        assertTrue("Valid emergency contact should pass validation", result.isValid)
        
        val invalidContact = EmergencyContact(
            name = "", // Invalid: empty name
            phoneNumber = "123", // Invalid: too short
            alternatePhoneNumber = "abc" // Invalid: non-numeric
        )
        
        val invalidResult = invalidContact.validate()
        assertFalse("Invalid emergency contact should fail validation", invalidResult.isValid)
        assertTrue("Should contain name error", invalidResult.errors.any { it.contains("Contact name is required") })
        assertTrue("Should contain phone error", invalidResult.errors.any { it.contains("Phone number must be") })
        assertTrue("Should contain alternate phone error", invalidResult.errors.any { it.contains("Alternate phone number must be") })
    }

    @Test
    fun `test PersonalInfo phone number validation`() {
        val validPhoneNumbers = listOf(
            "9876543210",
            "+919876543210",
            "1234567890123"
        )
        
        validPhoneNumbers.forEach { phone ->
            val personalInfo = PersonalInfo(
                name = "Test User",
                age = 30,
                phoneNumber = phone,
                address = "Test Address",
                village = "Test Village",
                district = "Test District",
                state = "Test State"
            )
            
            val result = personalInfo.validate()
            assertTrue("Phone number $phone should be valid", result.isValid)
        }
        
        val invalidPhoneNumbers = listOf(
            "123", // Too short
            "abcdefghij", // Non-numeric
            "12345678901234567890", // Too long
            "" // Empty
        )
        
        invalidPhoneNumbers.forEach { phone ->
            val personalInfo = PersonalInfo(
                name = "Test User",
                age = 30,
                phoneNumber = phone,
                address = "Test Address",
                village = "Test Village",
                district = "Test District",
                state = "Test State"
            )
            
            val result = personalInfo.validate()
            assertFalse("Phone number $phone should be invalid", result.isValid)
        }
    }

    @Test
    fun `test PersonalInfo PIN code validation`() {
        val validPinCodes = listOf(
            "123456",
            "000000",
            "999999"
        )
        
        validPinCodes.forEach { pinCode ->
            val personalInfo = PersonalInfo(
                name = "Test User",
                age = 30,
                phoneNumber = "9876543210",
                address = "Test Address",
                village = "Test Village",
                district = "Test District",
                state = "Test State",
                pinCode = pinCode
            )
            
            val result = personalInfo.validate()
            assertTrue("PIN code $pinCode should be valid", result.isValid)
        }
        
        val invalidPinCodes = listOf(
            "12345", // Too short
            "1234567", // Too long
            "abcdef", // Non-numeric
            "12345a" // Mixed
        )
        
        invalidPinCodes.forEach { pinCode ->
            val personalInfo = PersonalInfo(
                name = "Test User",
                age = 30,
                phoneNumber = "9876543210",
                address = "Test Address",
                village = "Test Village",
                district = "Test District",
                state = "Test State",
                pinCode = pinCode
            )
            
            val result = personalInfo.validate()
            assertFalse("PIN code $pinCode should be invalid", result.isValid)
        }
    }

    // Helper methods to create valid test data
    private fun createValidVillagerProfile(): VillagerProfile {
        return VillagerProfile(
            id = "test-villager-123",
            personalInfo = PersonalInfo(
                name = "Ram Kumar",
                age = 45,
                gender = Gender.MALE,
                phoneNumber = "9876543210",
                address = "Village Rampur, District Bharuch",
                village = "Rampur",
                district = "Bharuch",
                state = "Gujarat",
                pinCode = "392001"
            ),
            healthCard = createValidHealthCard(),
            emergencyContacts = listOf(
                EmergencyContact(
                    name = "Sita Kumar",
                    relationship = Relationship.SPOUSE,
                    phoneNumber = "9876543211"
                )
            ),
            createdAt = Timestamp.now(),
            updatedAt = Timestamp.now(),
            createdBy = "health-worker-456"
        )
    }

    private fun createValidHealthCard(): HealthCard {
        return HealthCard(
            cardId = "HC-123456",
            bloodGroup = BloodGroup.B_POSITIVE,
            allergies = listOf(
                Allergy(
                    name = "Penicillin",
                    severity = AllergySeverity.SEVERE,
                    reaction = "Skin rash"
                )
            ),
            chronicConditions = listOf(
                ChronicCondition(
                    name = "Diabetes",
                    severity = ConditionSeverity.MODERATE,
                    currentStatus = ConditionStatus.STABLE
                )
            ),
            currentMedications = listOf(
                Medication(
                    name = "Metformin",
                    dosage = "500mg",
                    frequency = MedicationFrequency.TWICE_DAILY,
                    prescribedBy = "Dr. Patel"
                )
            ),
            vaccinationRecords = listOf(
                VaccinationRecord(
                    vaccineName = "COVID-19",
                    administeredDate = Timestamp.now(),
                    administeredBy = "Nurse Johnson"
                )
            ),
            medicalHistory = listOf(
                MedicalHistoryEntry(
                    date = Timestamp.now(),
                    condition = "Hypertension",
                    treatment = "Lifestyle changes and medication",
                    doctor = "Dr. Shah"
                )
            ),
            issuedAt = Timestamp.now(),
            lastUpdated = Timestamp.now()
        )
    }
}