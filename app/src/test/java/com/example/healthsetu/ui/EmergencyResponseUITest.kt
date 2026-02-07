package com.example.healthsetu.ui

import com.example.healthsetu.models.EmergencyContact
import com.example.healthsetu.models.Relationship
import com.example.healthsetu.services.EmergencyType
import com.example.healthsetu.services.FacilityType
import com.example.healthsetu.services.HealthcareFacility
import org.junit.Assert.*
import org.junit.Test

/**
 * Unit tests for Emergency Response UI components
 * Tests data models and validation logic
 * 
 * Requirements: 4.1, 4.3
 */
class EmergencyResponseUITest {

    @Test
    fun `emergency contact validation - valid contact`() {
        val contact = EmergencyContact(
            name = "John Doe",
            relationship = Relationship.SPOUSE,
            phoneNumber = "+919876543210",
            alternatePhoneNumber = "",
            address = "123 Main St"
        )
        
        val result = contact.validate()
        assertTrue("Valid contact should pass validation", result.isValid)
        assertTrue("Valid contact should have no errors", result.errors.isEmpty())
    }

    @Test
    fun `emergency contact validation - missing name`() {
        val contact = EmergencyContact(
            name = "",
            relationship = Relationship.SPOUSE,
            phoneNumber = "+919876543210"
        )
        
        val result = contact.validate()
        assertFalse("Contact without name should fail validation", result.isValid)
        assertTrue("Should have error about missing name", 
            result.errors.any { it.contains("name", ignoreCase = true) })
    }

    @Test
    fun `emergency contact validation - invalid phone number`() {
        val contact = EmergencyContact(
            name = "John Doe",
            relationship = Relationship.SPOUSE,
            phoneNumber = "123" // Too short
        )
        
        val result = contact.validate()
        assertFalse("Contact with invalid phone should fail validation", result.isValid)
        assertTrue("Should have error about phone number", 
            result.errors.any { it.contains("phone", ignoreCase = true) })
    }

    @Test
    fun `emergency types are properly defined`() {
        val types = EmergencyType.values()
        
        assertTrue("Should have MEDICAL emergency type", 
            types.contains(EmergencyType.MEDICAL))
        assertTrue("Should have CARDIAC emergency type", 
            types.contains(EmergencyType.CARDIAC))
        assertTrue("Should have ACCIDENT emergency type", 
            types.contains(EmergencyType.ACCIDENT))
        assertTrue("Should have at least 5 emergency types", 
            types.size >= 5)
    }

    @Test
    fun `healthcare facility types are properly defined`() {
        val types = FacilityType.values()
        
        assertTrue("Should have HOSPITAL facility type", 
            types.contains(FacilityType.HOSPITAL))
        assertTrue("Should have PRIMARY_HEALTH_CENTER facility type", 
            types.contains(FacilityType.PRIMARY_HEALTH_CENTER))
        assertTrue("Should have CLINIC facility type", 
            types.contains(FacilityType.CLINIC))
    }

    @Test
    fun `healthcare facility distance calculation`() {
        val facility = HealthcareFacility(
            id = "facility1",
            name = "Test Hospital",
            type = FacilityType.HOSPITAL,
            location = android.location.Location("test").apply {
                latitude = 21.7051
                longitude = 72.9959
            },
            address = "Test Address",
            phoneNumber = "+919876543210",
            distanceKm = 2.5,
            estimatedTimeMinutes = 15,
            hasEmergencyServices = true,
            hasAmbulance = true,
            specialties = listOf("Emergency", "General Medicine")
        )
        
        assertEquals("Distance should be 2.5 km", 2.5, facility.distanceKm, 0.01)
        assertEquals("Estimated time should be 15 minutes", 15, facility.estimatedTimeMinutes)
        assertTrue("Should have emergency services", facility.hasEmergencyServices)
        assertTrue("Should have ambulance", facility.hasAmbulance)
    }

    @Test
    fun `emergency contact relationships are comprehensive`() {
        val relationships = Relationship.values()
        
        assertTrue("Should have SPOUSE relationship", 
            relationships.contains(Relationship.SPOUSE))
        assertTrue("Should have PARENT relationship", 
            relationships.contains(Relationship.PARENT))
        assertTrue("Should have CHILD relationship", 
            relationships.contains(Relationship.CHILD))
        assertTrue("Should have SIBLING relationship", 
            relationships.contains(Relationship.SIBLING))
        assertTrue("Should have at least 6 relationship types", 
            relationships.size >= 6)
    }

    @Test
    fun `emergency contact with alternate phone validation`() {
        val contact = EmergencyContact(
            name = "Jane Doe",
            relationship = Relationship.PARENT,
            phoneNumber = "+919876543210",
            alternatePhoneNumber = "+919876543211",
            address = "456 Oak St"
        )
        
        val result = contact.validate()
        assertTrue("Contact with valid alternate phone should pass", result.isValid)
    }

    @Test
    fun `emergency contact with invalid alternate phone`() {
        val contact = EmergencyContact(
            name = "Jane Doe",
            relationship = Relationship.PARENT,
            phoneNumber = "+919876543210",
            alternatePhoneNumber = "abc", // Invalid
            address = "456 Oak St"
        )
        
        val result = contact.validate()
        assertFalse("Contact with invalid alternate phone should fail", result.isValid)
        assertTrue("Should have error about alternate phone", 
            result.errors.any { it.contains("alternate", ignoreCase = true) })
    }

    @Test
    fun `healthcare facility with multiple specialties`() {
        val facility = HealthcareFacility(
            id = "facility2",
            name = "Multi-Specialty Hospital",
            type = FacilityType.HOSPITAL,
            location = android.location.Location("test").apply {
                latitude = 21.7051
                longitude = 72.9959
            },
            address = "Test Address",
            phoneNumber = "+919876543210",
            distanceKm = 5.0,
            estimatedTimeMinutes = 30,
            hasEmergencyServices = true,
            hasAmbulance = true,
            specialties = listOf("Cardiology", "Neurology", "Orthopedics", "Pediatrics")
        )
        
        assertTrue("Should have multiple specialties", facility.specialties.size >= 4)
        assertTrue("Should include Cardiology", 
            facility.specialties.contains("Cardiology"))
        assertTrue("Should include Neurology", 
            facility.specialties.contains("Neurology"))
    }

    @Test
    fun `emergency type names are readable`() {
        val medicalType = EmergencyType.MEDICAL
        val cardiacType = EmergencyType.CARDIAC
        val accidentType = EmergencyType.ACCIDENT
        
        assertEquals("MEDICAL", medicalType.name)
        assertEquals("CARDIAC", cardiacType.name)
        assertEquals("ACCIDENT", accidentType.name)
        
        // Test that names can be formatted for display
        val displayName = medicalType.name.replace("_", " ")
        assertEquals("MEDICAL", displayName)
    }
}
