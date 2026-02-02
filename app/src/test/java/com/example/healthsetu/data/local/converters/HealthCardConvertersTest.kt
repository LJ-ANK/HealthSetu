package com.example.healthsetu.data.local.converters

import com.example.healthsetu.models.*
import com.google.firebase.Timestamp
import org.junit.Test
import org.junit.Assert.*

/**
 * Unit tests for HealthCardConverters
 * Tests conversion between data models and Room entities
 */
class HealthCardConvertersTest {

    @Test
    fun `test villager profile to entity conversion`() {
        val profile = createTestVillagerProfile()
        val entity = HealthCardConverters.villagerProfileToEntity(profile)
        
        assertEquals("ID should match", profile.id, entity.id)
        assertEquals("Name should match", profile.personalInfo.name, entity.name)
        assertEquals("Age should match", profile.personalInfo.age, entity.age)
        assertEquals("Gender should match", profile.personalInfo.gender.name, entity.gender)
        assertEquals("Phone should match", profile.personalInfo.phoneNumber, entity.phoneNumber)
        assertEquals("Address should match", profile.personalInfo.address, entity.address)
        assertEquals("Village should match", profile.personalInfo.village, entity.village)
        assertEquals("District should match", profile.personalInfo.district, entity.district)
        assertEquals("State should match", profile.personalInfo.state, entity.state)
        assertEquals("PIN code should match", profile.personalInfo.pinCode, entity.pinCode)
        assertEquals("Health card ID should match", profile.healthCard.cardId, entity.healthCardId)
        assertEquals("Created by should match", profile.createdBy, entity.createdBy)
        assertEquals("Sync version should match", profile.lastSyncVersion, entity.syncVersion)
        
        // Test emergency contacts JSON serialization
        assertNotNull("Emergency contacts should be serialized", entity.emergencyContacts)
        assertTrue("Emergency contacts should not be empty", entity.emergencyContacts.isNotEmpty())
    }

    @Test
    fun `test entity to villager profile conversion`() {
        val profile = createTestVillagerProfile()
        val entity = HealthCardConverters.villagerProfileToEntity(profile)
        val convertedProfile = HealthCardConverters.entityToVillagerProfile(entity, profile.healthCard)
        
        assertEquals("ID should match", profile.id, convertedProfile.id)
        assertEquals("Name should match", profile.personalInfo.name, convertedProfile.personalInfo.name)
        assertEquals("Age should match", profile.personalInfo.age, convertedProfile.personalInfo.age)
        assertEquals("Gender should match", profile.personalInfo.gender, convertedProfile.personalInfo.gender)
        assertEquals("Phone should match", profile.personalInfo.phoneNumber, convertedProfile.personalInfo.phoneNumber)
        assertEquals("Address should match", profile.personalInfo.address, convertedProfile.personalInfo.address)
        assertEquals("Village should match", profile.personalInfo.village, convertedProfile.personalInfo.village)
        assertEquals("District should match", profile.personalInfo.district, convertedProfile.personalInfo.district)
        assertEquals("State should match", profile.personalInfo.state, convertedProfile.personalInfo.state)
        assertEquals("PIN code should match", profile.personalInfo.pinCode, convertedProfile.personalInfo.pinCode)
        assertEquals("Created by should match", profile.createdBy, convertedProfile.createdBy)
        assertEquals("Sync version should match", profile.lastSyncVersion, convertedProfile.lastSyncVersion)
        
        // Test emergency contacts deserialization
        assertEquals("Emergency contacts count should match", 
            profile.emergencyContacts.size, convertedProfile.emergencyContacts.size)
        if (profile.emergencyContacts.isNotEmpty() && convertedProfile.emergencyContacts.isNotEmpty()) {
            assertEquals("First emergency contact name should match",
                profile.emergencyContacts[0].name, convertedProfile.emergencyContacts[0].name)
        }
    }

    @Test
    fun `test health card to entity conversion`() {
        val healthCard = createTestHealthCard()
        val villagerId = "test-villager-123"
        val entity = HealthCardConverters.healthCardToEntity(healthCard, villagerId)
        
        assertEquals("Card ID should match", healthCard.cardId, entity.cardId)
        assertEquals("Villager ID should match", villagerId, entity.villagerId)
        assertEquals("QR code data should match", healthCard.qrCodeData, entity.qrCodeData)
        assertEquals("Blood group should match", healthCard.bloodGroup.name, entity.bloodGroup)
        
        // Test JSON serialization of complex fields
        assertNotNull("Allergies should be serialized", entity.allergies)
        assertNotNull("Chronic conditions should be serialized", entity.chronicConditions)
        assertNotNull("Medications should be serialized", entity.currentMedications)
        assertNotNull("Vaccination records should be serialized", entity.vaccinationRecords)
        assertNotNull("Medical history should be serialized", entity.medicalHistory)
        
        assertTrue("Allergies JSON should not be empty", entity.allergies.isNotEmpty())
        assertTrue("Chronic conditions JSON should not be empty", entity.chronicConditions.isNotEmpty())
        assertTrue("Medications JSON should not be empty", entity.currentMedications.isNotEmpty())
    }

    @Test
    fun `test entity to health card conversion`() {
        val healthCard = createTestHealthCard()
        val villagerId = "test-villager-123"
        val entity = HealthCardConverters.healthCardToEntity(healthCard, villagerId)
        val convertedHealthCard = HealthCardConverters.entityToHealthCard(entity)
        
        assertEquals("Card ID should match", healthCard.cardId, convertedHealthCard.cardId)
        assertEquals("QR code data should match", healthCard.qrCodeData, convertedHealthCard.qrCodeData)
        assertEquals("Blood group should match", healthCard.bloodGroup, convertedHealthCard.bloodGroup)
        
        // Test deserialization of complex fields
        assertEquals("Allergies count should match", 
            healthCard.allergies.size, convertedHealthCard.allergies.size)
        assertEquals("Chronic conditions count should match", 
            healthCard.chronicConditions.size, convertedHealthCard.chronicConditions.size)
        assertEquals("Medications count should match", 
            healthCard.currentMedications.size, convertedHealthCard.currentMedications.size)
        assertEquals("Vaccination records count should match", 
            healthCard.vaccinationRecords.size, convertedHealthCard.vaccinationRecords.size)
        assertEquals("Medical history count should match", 
            healthCard.medicalHistory.size, convertedHealthCard.medicalHistory.size)
        
        // Test specific field values
        if (healthCard.allergies.isNotEmpty() && convertedHealthCard.allergies.isNotEmpty()) {
            assertEquals("First allergy name should match",
                healthCard.allergies[0].name, convertedHealthCard.allergies[0].name)
            assertEquals("First allergy severity should match",
                healthCard.allergies[0].severity, convertedHealthCard.allergies[0].severity)
        }
        
        if (healthCard.currentMedications.isNotEmpty() && convertedHealthCard.currentMedications.isNotEmpty()) {
            assertEquals("First medication name should match",
                healthCard.currentMedications[0].name, convertedHealthCard.currentMedications[0].name)
            assertEquals("First medication dosage should match",
                healthCard.currentMedications[0].dosage, convertedHealthCard.currentMedications[0].dosage)
        }
    }

    @Test
    fun `test JSON serialization and deserialization of allergies`() {
        val allergies = listOf(
            Allergy(
                name = "Penicillin",
                severity = AllergySeverity.SEVERE,
                reaction = "Skin rash and difficulty breathing"
            ),
            Allergy(
                name = "Peanuts",
                severity = AllergySeverity.MODERATE,
                reaction = "Hives and swelling"
            )
        )
        
        val json = HealthCardConverters.allergiesToJson(allergies)
        val deserializedAllergies = HealthCardConverters.jsonToAllergies(json)
        
        assertEquals("Allergies count should match", allergies.size, deserializedAllergies.size)
        assertEquals("First allergy name should match", allergies[0].name, deserializedAllergies[0].name)
        assertEquals("First allergy severity should match", allergies[0].severity, deserializedAllergies[0].severity)
        assertEquals("First allergy reaction should match", allergies[0].reaction, deserializedAllergies[0].reaction)
        assertEquals("Second allergy name should match", allergies[1].name, deserializedAllergies[1].name)
    }

    @Test
    fun `test JSON serialization and deserialization of medications`() {
        val medications = listOf(
            Medication(
                name = "Metformin",
                dosage = "500mg",
                frequency = MedicationFrequency.TWICE_DAILY,
                prescribedBy = "Dr. Patel",
                isEmergencyMedication = false
            ),
            Medication(
                name = "Insulin",
                dosage = "10 units",
                frequency = MedicationFrequency.THREE_TIMES_DAILY,
                prescribedBy = "Dr. Shah",
                isEmergencyMedication = true
            )
        )
        
        val json = HealthCardConverters.medicationsToJson(medications)
        val deserializedMedications = HealthCardConverters.jsonToMedications(json)
        
        assertEquals("Medications count should match", medications.size, deserializedMedications.size)
        assertEquals("First medication name should match", medications[0].name, deserializedMedications[0].name)
        assertEquals("First medication dosage should match", medications[0].dosage, deserializedMedications[0].dosage)
        assertEquals("First medication frequency should match", medications[0].frequency, deserializedMedications[0].frequency)
        assertEquals("First medication prescriber should match", medications[0].prescribedBy, deserializedMedications[0].prescribedBy)
        assertEquals("First medication emergency flag should match", medications[0].isEmergencyMedication, deserializedMedications[0].isEmergencyMedication)
        assertEquals("Second medication emergency flag should match", medications[1].isEmergencyMedication, deserializedMedications[1].isEmergencyMedication)
    }

    @Test
    fun `test QR code data generation`() {
        val healthCard = createTestHealthCard()
        val qrData = HealthCardConverters.generateQRCodeData(healthCard)
        
        assertNotNull("QR data should not be null", qrData)
        assertTrue("QR data should not be empty", qrData.isNotEmpty())
        assertTrue("QR data should contain card ID", qrData.contains(healthCard.cardId))
        assertTrue("QR data should contain blood group", qrData.contains(healthCard.bloodGroup.name))
        
        // Test parsing QR code data
        val parsedData = HealthCardConverters.parseQRCodeData(qrData)
        assertNotNull("Parsed data should not be null", parsedData)
        assertTrue("Parsed data should contain cardId", parsedData!!.containsKey("cardId"))
        assertTrue("Parsed data should contain bloodGroup", parsedData.containsKey("bloodGroup"))
        assertTrue("Parsed data should contain allergies", parsedData.containsKey("allergies"))
        assertTrue("Parsed data should contain chronicConditions", parsedData.containsKey("chronicConditions"))
        assertTrue("Parsed data should contain emergencyMedications", parsedData.containsKey("emergencyMedications"))
    }

    @Test
    fun `test invalid JSON handling`() {
        val invalidJson = "invalid json string"
        
        val allergies = HealthCardConverters.jsonToAllergies(invalidJson)
        assertTrue("Invalid JSON should return empty list for allergies", allergies.isEmpty())
        
        val medications = HealthCardConverters.jsonToMedications(invalidJson)
        assertTrue("Invalid JSON should return empty list for medications", medications.isEmpty())
        
        val chronicConditions = HealthCardConverters.jsonToChronicConditions(invalidJson)
        assertTrue("Invalid JSON should return empty list for chronic conditions", chronicConditions.isEmpty())
        
        val vaccinationRecords = HealthCardConverters.jsonToVaccinationRecords(invalidJson)
        assertTrue("Invalid JSON should return empty list for vaccination records", vaccinationRecords.isEmpty())
        
        val medicalHistory = HealthCardConverters.jsonToMedicalHistory(invalidJson)
        assertTrue("Invalid JSON should return empty list for medical history", medicalHistory.isEmpty())
        
        val emergencyContacts = HealthCardConverters.jsonToEmergencyContacts(invalidJson)
        assertTrue("Invalid JSON should return empty list for emergency contacts", emergencyContacts.isEmpty())
        
        val parsedQRData = HealthCardConverters.parseQRCodeData(invalidJson)
        assertNull("Invalid QR JSON should return null", parsedQRData)
    }

    // Helper methods to create test data
    private fun createTestVillagerProfile(): VillagerProfile {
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
            healthCard = createTestHealthCard(),
            emergencyContacts = listOf(
                EmergencyContact(
                    name = "Sita Kumar",
                    relationship = Relationship.SPOUSE,
                    phoneNumber = "9876543211"
                )
            ),
            createdAt = Timestamp.now(),
            updatedAt = Timestamp.now(),
            createdBy = "health-worker-456",
            lastSyncVersion = 1
        )
    }

    private fun createTestHealthCard(): HealthCard {
        return HealthCard(
            cardId = "HC-123456",
            qrCodeData = "test-qr-data",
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
                    prescribedBy = "Dr. Patel",
                    isEmergencyMedication = false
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