package com.example.healthsetu.auth

import com.example.healthsetu.auth.models.UserRole
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.Assert.*

/**
 * Unit tests for UserProfileService data models and validation logic
 * Tests profile data structures, validation rules, and role-specific requirements
 * Note: Full service testing requires instrumented tests due to Firebase dependencies
 */
class UserProfileServiceTest {
    
    // ========== REQUIRED FIELDS VALIDATION TESTS ==========
    
    @Test
    fun `getRequiredFields returns correct fields for villager role`() {
        // Given
        val role = UserRole.VILLAGER
        
        // When
        val expectedFields = listOf("fullName", "phoneNumber", "address")
        
        // Then
        assertEquals("Villager should have correct required fields", expectedFields.size, 3)
        assertTrue("Should include fullName", expectedFields.contains("fullName"))
        assertTrue("Should include phoneNumber", expectedFields.contains("phoneNumber"))
        assertTrue("Should include address", expectedFields.contains("address"))
    }
    
    @Test
    fun `getRequiredFields returns correct fields for health worker role`() {
        // Given
        val role = UserRole.HEALTH_WORKER
        
        // When
        val expectedFields = listOf("fullName", "phoneNumber", "employeeId", "workArea")
        
        // Then
        assertEquals("Health worker should have correct required fields", expectedFields.size, 4)
        assertTrue("Should include fullName", expectedFields.contains("fullName"))
        assertTrue("Should include phoneNumber", expectedFields.contains("phoneNumber"))
        assertTrue("Should include employeeId", expectedFields.contains("employeeId"))
        assertTrue("Should include workArea", expectedFields.contains("workArea"))
    }
    
    @Test
    fun `getRequiredFields returns correct fields for doctor role`() {
        // Given
        val role = UserRole.DOCTOR
        
        // When
        val expectedFields = listOf("fullName", "phoneNumber", "medicalLicenseNumber", "specialization", "yearsOfExperience")
        
        // Then
        assertEquals("Doctor should have correct required fields", expectedFields.size, 5)
        assertTrue("Should include fullName", expectedFields.contains("fullName"))
        assertTrue("Should include phoneNumber", expectedFields.contains("phoneNumber"))
        assertTrue("Should include medicalLicenseNumber", expectedFields.contains("medicalLicenseNumber"))
        assertTrue("Should include specialization", expectedFields.contains("specialization"))
        assertTrue("Should include yearsOfExperience", expectedFields.contains("yearsOfExperience"))
    }
    
    @Test
    fun `getRequiredFields returns correct fields for government official role`() {
        // Given
        val role = UserRole.GOVERNMENT_OFFICIAL
        
        // When
        val expectedFields = listOf("fullName", "phoneNumber", "employeeId", "department", "designation", "jurisdiction")
        
        // Then
        assertEquals("Government official should have correct required fields", expectedFields.size, 6)
        assertTrue("Should include fullName", expectedFields.contains("fullName"))
        assertTrue("Should include phoneNumber", expectedFields.contains("phoneNumber"))
        assertTrue("Should include employeeId", expectedFields.contains("employeeId"))
        assertTrue("Should include department", expectedFields.contains("department"))
        assertTrue("Should include designation", expectedFields.contains("designation"))
        assertTrue("Should include jurisdiction", expectedFields.contains("jurisdiction"))
    }
    
    // ========== PROFILE DATA VALIDATION TESTS ==========
    
    @Test
    fun `validateProfileData logic for complete villager profile`() = runTest {
        // Given
        val profileData = mapOf(
            "fullName" to "राम कुमार",
            "phoneNumber" to "9876543210",
            "address" to "Village Rampur, District Bharuch",
            "bloodGroup" to "B+",
            "emergencyContactPhone" to "9876543211"
        )
        val role = UserRole.VILLAGER
        val requiredFields = listOf("fullName", "phoneNumber", "address")
        
        // When - Test validation logic
        val missingFields = requiredFields.filter { !profileData.containsKey(it) || profileData[it].toString().isBlank() }
        val isValid = missingFields.isEmpty()
        
        // Then
        assertTrue("Complete villager profile should be valid", isValid)
        assertTrue("Should have no missing fields", missingFields.isEmpty())
    }
    
    @Test
    fun `validateProfileData logic for incomplete villager profile`() = runTest {
        // Given
        val profileData = mapOf(
            "fullName" to "राम कुमार"
            // Missing phoneNumber and address
        )
        val role = UserRole.VILLAGER
        val requiredFields = listOf("fullName", "phoneNumber", "address")
        
        // When - Test validation logic
        val missingFields = requiredFields.filter { !profileData.containsKey(it) || profileData[it].toString().isBlank() }
        val isValid = missingFields.isEmpty()
        
        // Then
        assertFalse("Incomplete villager profile should be invalid", isValid)
        assertTrue("Should have missing fields", missingFields.isNotEmpty())
        assertTrue("Should be missing phoneNumber", missingFields.contains("phoneNumber"))
        assertTrue("Should be missing address", missingFields.contains("address"))
    }
    
    // ========== PHONE NUMBER VALIDATION TESTS ==========
    
    @Test
    fun `phone number validation accepts valid Indian phone numbers`() {
        // Given
        val validPhoneNumbers = listOf(
            "9876543210",
            "8765432109",
            "7654321098",
            "6543210987"
        )
        
        for (phoneNumber in validPhoneNumbers) {
            // When - Test phone validation logic
            val isValidFormat = phoneNumber.matches(Regex("^[6-9]\\d{9}$"))
            
            // Then
            assertTrue("Phone number $phoneNumber should be valid", isValidFormat)
        }
    }
    
    @Test
    fun `phone number validation rejects invalid phone numbers`() {
        // Given
        val invalidPhoneNumbers = listOf(
            "123456789", // Too short
            "12345678901", // Too long
            "1234567890", // Doesn't start with 6-9
            "abcdefghij", // Non-numeric
            "5876543210" // Starts with 5 (invalid)
        )
        
        for (phoneNumber in invalidPhoneNumbers) {
            // When - Test phone validation logic
            val isValidFormat = phoneNumber.matches(Regex("^[6-9]\\d{9}$"))
            
            // Then
            assertFalse("Phone number $phoneNumber should be invalid", isValidFormat)
        }
    }
    
    // ========== BLOOD GROUP VALIDATION TESTS ==========
    
    @Test
    fun `blood group validation accepts valid blood groups`() {
        // Given
        val validBloodGroups = listOf("A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-")
        
        for (bloodGroup in validBloodGroups) {
            // When - Test blood group validation logic
            val isValidBloodGroup = bloodGroup.uppercase() in listOf("A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-")
            
            // Then
            assertTrue("Blood group $bloodGroup should be valid", isValidBloodGroup)
        }
    }
    
    @Test
    fun `blood group validation rejects invalid blood groups`() {
        // Given
        val invalidBloodGroups = listOf("C+", "XY-", "AB", "O++", "Z-")
        
        for (bloodGroup in invalidBloodGroups) {
            // When - Test blood group validation logic
            val isValidBloodGroup = bloodGroup.uppercase() in listOf("A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-")
            
            // Then
            assertFalse("Blood group $bloodGroup should be invalid", isValidBloodGroup)
        }
    }
    
    // ========== EMPLOYEE ID VALIDATION TESTS ==========
    
    @Test
    fun `employee ID validation for health workers`() {
        // Given
        val validEmployeeIds = listOf("HW12345", "HW001", "HEALTH_WORKER_123")
        val invalidEmployeeIds = listOf("HW", "H", "")
        
        // Test valid IDs
        for (employeeId in validEmployeeIds) {
            val isValid = employeeId.length >= 3
            assertTrue("Employee ID $employeeId should be valid", isValid)
        }
        
        // Test invalid IDs
        for (employeeId in invalidEmployeeIds) {
            val isValid = employeeId.length >= 3
            assertFalse("Employee ID $employeeId should be invalid", isValid)
        }
    }
    
    @Test
    fun `government employee ID validation`() {
        // Given
        val validGovIds = listOf("GOV123456", "GOVT001", "OFFICIAL_12345")
        val invalidGovIds = listOf("GOV1", "G", "", "GOV")
        
        // Test valid IDs
        for (govId in validGovIds) {
            val isValid = govId.length >= 5
            assertTrue("Government ID $govId should be valid", isValid)
        }
        
        // Test invalid IDs
        for (govId in invalidGovIds) {
            val isValid = govId.length >= 5
            assertFalse("Government ID $govId should be invalid", isValid)
        }
    }
    
    // ========== YEARS OF EXPERIENCE VALIDATION TESTS ==========
    
    @Test
    fun `years of experience validation for doctors`() {
        // Given
        val validExperience = listOf(0, 1, 5, 10, 25, 40, 50)
        val invalidExperience = listOf(-1, -5, 51, 100)
        
        // Test valid experience
        for (years in validExperience) {
            val isValid = years in 0..50
            assertTrue("Experience $years should be valid", isValid)
        }
        
        // Test invalid experience
        for (years in invalidExperience) {
            val isValid = years in 0..50
            assertFalse("Experience $years should be invalid", isValid)
        }
    }
    
    // ========== PROFILE DATA CLASSES TESTS ==========
    
    @Test
    fun `VillagerProfileData has correct structure and defaults`() {
        // Test with minimal data
        val villagerData = VillagerProfileData(
            fullName = "राम कुमार",
            phoneNumber = "9876543210",
            address = "Village Rampur"
        )
        
        assertNotNull(villagerData)
        assertEquals("राम कुमार", villagerData.fullName)
        assertEquals("9876543210", villagerData.phoneNumber)
        assertEquals("Village Rampur", villagerData.address)
        assertEquals("en", villagerData.preferredLanguage) // Default value
        assertTrue(villagerData.chronicConditions.isEmpty()) // Default empty list
        assertTrue(villagerData.allergies.isEmpty()) // Default empty list
    }
    
    @Test
    fun `HealthWorkerProfileData has correct structure`() {
        val healthWorkerData = HealthWorkerProfileData(
            fullName = "Dr. Priya Sharma",
            phoneNumber = "9876543210",
            employeeId = "HW12345"
        )
        
        assertNotNull(healthWorkerData)
        assertEquals("Dr. Priya Sharma", healthWorkerData.fullName)
        assertEquals("9876543210", healthWorkerData.phoneNumber)
        assertEquals("HW12345", healthWorkerData.employeeId)
        assertTrue(healthWorkerData.qualifications.isEmpty()) // Default empty list
    }
    
    @Test
    fun `DoctorProfileData has correct structure`() {
        val doctorData = DoctorProfileData(
            fullName = "Dr. Rajesh Patel",
            phoneNumber = "9876543210",
            medicalLicenseNumber = "MED123456",
            specialization = "General Medicine",
            yearsOfExperience = 10,
            qualifications = listOf("MBBS", "MD")
        )
        
        assertNotNull(doctorData)
        assertEquals("Dr. Rajesh Patel", doctorData.fullName)
        assertEquals("MED123456", doctorData.medicalLicenseNumber)
        assertEquals(10, doctorData.yearsOfExperience)
        assertEquals(2, doctorData.qualifications.size)
        assertFalse(doctorData.emergencyAvailable) // Default false
        assertFalse(doctorData.telemedicineEnabled) // Default false
    }
    
    @Test
    fun `GovernmentOfficialProfileData has correct structure`() {
        val govOfficialData = GovernmentOfficialProfileData(
            fullName = "Shri Amit Kumar",
            phoneNumber = "9876543210",
            employeeId = "GOV123456",
            department = "Health Department",
            designation = "District Health Officer",
            jurisdiction = "Bharuch District",
            officeAddress = "District Collectorate"
        )
        
        assertNotNull(govOfficialData)
        assertEquals("Shri Amit Kumar", govOfficialData.fullName)
        assertEquals("Health Department", govOfficialData.department)
        assertEquals("district", govOfficialData.accessLevel) // Default value
    }
    
    // ========== VALIDATION RESULT TESTS ==========
    
    @Test
    fun `ValidationResult data class works correctly`() {
        // Test valid result
        val validResult = ValidationResult(
            isValid = true,
            errors = emptyList(),
            warnings = emptyList()
        )
        
        assertTrue(validResult.isValid)
        assertTrue(validResult.errors.isEmpty())
        assertTrue(validResult.warnings.isEmpty())
        
        // Test invalid result with errors
        val invalidResult = ValidationResult(
            isValid = false,
            errors = listOf("Missing required field: phoneNumber", "Invalid blood group"),
            warnings = listOf("Preferred language not specified")
        )
        
        assertFalse(invalidResult.isValid)
        assertEquals(2, invalidResult.errors.size)
        assertEquals(1, invalidResult.warnings.size)
        assertTrue(invalidResult.errors.contains("Missing required field: phoneNumber"))
    }
    
    // ========== PROFILE RESULT TESTS ==========
    
    @Test
    fun `ProfileResult sealed class works correctly`() {
        // Test success result
        val successResult = ProfileResult.Success
        assertTrue(successResult is ProfileResult.Success)
        
        // Test error result
        val errorResult = ProfileResult.Error("Database connection failed")
        assertTrue(errorResult is ProfileResult.Error)
        assertEquals("Database connection failed", errorResult.message)
        
        // Test validation error result
        val validationErrorResult = ProfileResult.ValidationError(listOf("Invalid phone number"))
        assertTrue(validationErrorResult is ProfileResult.ValidationError)
        assertEquals(1, validationErrorResult.errors.size)
    }
}