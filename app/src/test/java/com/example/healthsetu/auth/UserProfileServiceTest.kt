package com.example.healthsetu.auth

import android.content.Context
import com.example.healthsetu.auth.models.AccountStatus
import com.example.healthsetu.auth.models.User
import com.example.healthsetu.auth.models.UserRole
import com.google.firebase.Timestamp
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mock
import org.mockito.junit.MockitoJUnitRunner
import org.mockito.kotlin.whenever
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * Unit tests for UserProfileService implementation
 * Tests profile creation, updates, validation, and role-specific functionality
 */
@RunWith(MockitoJUnitRunner::class)
class UserProfileServiceTest {
    
    @Mock
    private lateinit var mockContext: Context
    
    @Mock
    private lateinit var mockSecureStorageService: SecureStorageService
    
    private lateinit var userProfileService: FirebaseUserProfileService
    
    @Before
    fun setup() {
        userProfileService = FirebaseUserProfileService(mockContext, mockSecureStorageService)
    }
    
    @Test
    fun `getRequiredFields returns correct fields for villager role`() {
        // Given
        val role = UserRole.VILLAGER
        
        // When
        val requiredFields = userProfileService.getRequiredFields(role)
        
        // Then
        val expectedFields = listOf("fullName", "phoneNumber", "address")
        assertEquals(expectedFields, requiredFields)
    }
    
    @Test
    fun `getRequiredFields returns correct fields for health worker role`() {
        // Given
        val role = UserRole.HEALTH_WORKER
        
        // When
        val requiredFields = userProfileService.getRequiredFields(role)
        
        // Then
        val expectedFields = listOf("fullName", "phoneNumber", "employeeId", "workArea")
        assertEquals(expectedFields, requiredFields)
    }
    
    @Test
    fun `getRequiredFields returns correct fields for doctor role`() {
        // Given
        val role = UserRole.DOCTOR
        
        // When
        val requiredFields = userProfileService.getRequiredFields(role)
        
        // Then
        val expectedFields = listOf("fullName", "phoneNumber", "medicalLicenseNumber", "specialization", "yearsOfExperience")
        assertEquals(expectedFields, requiredFields)
    }
    
    @Test
    fun `getRequiredFields returns correct fields for government official role`() {
        // Given
        val role = UserRole.GOVERNMENT_OFFICIAL
        
        // When
        val requiredFields = userProfileService.getRequiredFields(role)
        
        // Then
        val expectedFields = listOf("fullName", "phoneNumber", "employeeId", "department", "designation", "jurisdiction")
        assertEquals(expectedFields, requiredFields)
    }
    
    @Test
    fun `validateProfileData returns valid result for complete villager profile`() = runTest {
        // Given
        val profileData = mapOf(
            "fullName" to "राम कुमार",
            "phoneNumber" to "9876543210",
            "address" to "Village Rampur, District Bharuch",
            "bloodGroup" to "B+",
            "emergencyContactPhone" to "9876543211"
        )
        val role = UserRole.VILLAGER
        
        // When
        val result = userProfileService.validateProfileData(profileData, role)
        
        // Then
        assertTrue(result.isValid)
        assertTrue(result.errors.isEmpty())
    }
    
    @Test
    fun `validateProfileData returns invalid result for incomplete villager profile`() = runTest {
        // Given
        val profileData = mapOf(
            "fullName" to "राम कुमार"
            // Missing phoneNumber and address
        )
        val role = UserRole.VILLAGER
        
        // When
        val result = userProfileService.validateProfileData(profileData, role)
        
        // Then
        assertFalse(result.isValid)
        assertTrue(result.errors.isNotEmpty())
        assertTrue(result.errors.any { it.contains("phoneNumber") })
        assertTrue(result.errors.any { it.contains("address") })
    }
    
    @Test
    fun `validateProfileData returns invalid result for invalid phone number`() = runTest {
        // Given
        val profileData = mapOf(
            "fullName" to "राम कुमार",
            "phoneNumber" to "123", // Invalid phone number
            "address" to "Village Rampur"
        )
        val role = UserRole.VILLAGER
        
        // When
        val result = userProfileService.validateProfileData(profileData, role)
        
        // Then
        assertFalse(result.isValid)
        assertTrue(result.errors.any { it.contains("Invalid phone number format") })
    }
    
    @Test
    fun `validateProfileData returns invalid result for invalid blood group`() = runTest {
        // Given
        val profileData = mapOf(
            "fullName" to "राम कुमार",
            "phoneNumber" to "9876543210",
            "address" to "Village Rampur",
            "bloodGroup" to "XY+" // Invalid blood group
        )
        val role = UserRole.VILLAGER
        
        // When
        val result = userProfileService.validateProfileData(profileData, role)
        
        // Then
        assertFalse(result.isValid)
        assertTrue(result.errors.any { it.contains("Invalid blood group") })
    }
    
    @Test
    fun `validateProfileData returns valid result for complete health worker profile`() = runTest {
        // Given
        val profileData = mapOf(
            "fullName" to "Dr. Priya Sharma",
            "phoneNumber" to "9876543210",
            "employeeId" to "HW12345",
            "workArea" to "Bharuch District",
            "certificationNumber" to "CERT123456"
        )
        val role = UserRole.HEALTH_WORKER
        
        // When
        val result = userProfileService.validateProfileData(profileData, role)
        
        // Then
        assertTrue(result.isValid)
        assertTrue(result.errors.isEmpty())
    }
    
    @Test
    fun `validateProfileData returns invalid result for short employee ID`() = runTest {
        // Given
        val profileData = mapOf(
            "fullName" to "Dr. Priya Sharma",
            "phoneNumber" to "9876543210",
            "employeeId" to "HW", // Too short
            "workArea" to "Bharuch District"
        )
        val role = UserRole.HEALTH_WORKER
        
        // When
        val result = userProfileService.validateProfileData(profileData, role)
        
        // Then
        assertFalse(result.isValid)
        assertTrue(result.errors.any { it.contains("Employee ID must be at least 3 characters long") })
    }
    
    @Test
    fun `validateProfileData returns valid result for complete doctor profile`() = runTest {
        // Given
        val profileData = mapOf(
            "fullName" to "Dr. Rajesh Patel",
            "phoneNumber" to "9876543210",
            "medicalLicenseNumber" to "MED123456",
            "specialization" to "General Medicine",
            "yearsOfExperience" to 10
        )
        val role = UserRole.DOCTOR
        
        // When
        val result = userProfileService.validateProfileData(profileData, role)
        
        // Then
        assertTrue(result.isValid)
        assertTrue(result.errors.isEmpty())
    }
    
    @Test
    fun `validateProfileData returns invalid result for invalid years of experience`() = runTest {
        // Given
        val profileData = mapOf(
            "fullName" to "Dr. Rajesh Patel",
            "phoneNumber" to "9876543210",
            "medicalLicenseNumber" to "MED123456",
            "specialization" to "General Medicine",
            "yearsOfExperience" to -5 // Invalid negative value
        )
        val role = UserRole.DOCTOR
        
        // When
        val result = userProfileService.validateProfileData(profileData, role)
        
        // Then
        assertFalse(result.isValid)
        assertTrue(result.errors.any { it.contains("Years of experience must be a valid number between 0 and 50") })
    }
    
    @Test
    fun `validateProfileData returns valid result for complete government official profile`() = runTest {
        // Given
        val profileData = mapOf(
            "fullName" to "Shri Amit Kumar",
            "phoneNumber" to "9876543210",
            "employeeId" to "GOV123456",
            "department" to "Health Department",
            "designation" to "District Health Officer",
            "jurisdiction" to "Bharuch District"
        )
        val role = UserRole.GOVERNMENT_OFFICIAL
        
        // When
        val result = userProfileService.validateProfileData(profileData, role)
        
        // Then
        assertTrue(result.isValid)
        assertTrue(result.errors.isEmpty())
    }
    
    @Test
    fun `validateProfileData returns invalid result for short government employee ID`() = runTest {
        // Given
        val profileData = mapOf(
            "fullName" to "Shri Amit Kumar",
            "phoneNumber" to "9876543210",
            "employeeId" to "GOV1", // Too short
            "department" to "Health Department",
            "designation" to "District Health Officer",
            "jurisdiction" to "Bharuch District"
        )
        val role = UserRole.GOVERNMENT_OFFICIAL
        
        // When
        val result = userProfileService.validateProfileData(profileData, role)
        
        // Then
        assertFalse(result.isValid)
        assertTrue(result.errors.any { it.contains("Government employee ID must be at least 5 characters long") })
    }
    
    @Test
    fun `validateProfileData accepts valid Indian phone numbers`() = runTest {
        // Given
        val validPhoneNumbers = listOf(
            "9876543210",
            "8765432109",
            "7654321098",
            "6543210987"
        )
        
        for (phoneNumber in validPhoneNumbers) {
            val profileData = mapOf(
                "fullName" to "Test User",
                "phoneNumber" to phoneNumber,
                "address" to "Test Address"
            )
            
            // When
            val result = userProfileService.validateProfileData(profileData, UserRole.VILLAGER)
            
            // Then
            assertTrue(result.isValid, "Phone number $phoneNumber should be valid")
        }
    }
    
    @Test
    fun `validateProfileData rejects invalid phone numbers`() = runTest {
        // Given
        val invalidPhoneNumbers = listOf(
            "123456789", // Too short
            "12345678901", // Too long
            "1234567890", // Doesn't start with 6-9
            "abcdefghij", // Non-numeric
            "5876543210" // Starts with 5 (invalid)
        )
        
        for (phoneNumber in invalidPhoneNumbers) {
            val profileData = mapOf(
                "fullName" to "Test User",
                "phoneNumber" to phoneNumber,
                "address" to "Test Address"
            )
            
            // When
            val result = userProfileService.validateProfileData(profileData, UserRole.VILLAGER)
            
            // Then
            assertFalse(result.isValid, "Phone number $phoneNumber should be invalid")
            assertTrue(result.errors.any { it.contains("Invalid phone number format") })
        }
    }
    
    @Test
    fun `validateProfileData accepts valid blood groups`() = runTest {
        // Given
        val validBloodGroups = listOf("A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-", "a+", "o-")
        
        for (bloodGroup in validBloodGroups) {
            val profileData = mapOf(
                "fullName" to "Test User",
                "phoneNumber" to "9876543210",
                "address" to "Test Address",
                "bloodGroup" to bloodGroup
            )
            
            // When
            val result = userProfileService.validateProfileData(profileData, UserRole.VILLAGER)
            
            // Then
            assertTrue(result.isValid, "Blood group $bloodGroup should be valid")
        }
    }
    
    @Test
    fun `validateProfileData rejects invalid blood groups`() = runTest {
        // Given
        val invalidBloodGroups = listOf("C+", "XY-", "AB", "O++", "Z-")
        
        for (bloodGroup in invalidBloodGroups) {
            val profileData = mapOf(
                "fullName" to "Test User",
                "phoneNumber" to "9876543210",
                "address" to "Test Address",
                "bloodGroup" to bloodGroup
            )
            
            // When
            val result = userProfileService.validateProfileData(profileData, UserRole.VILLAGER)
            
            // Then
            assertFalse(result.isValid, "Blood group $bloodGroup should be invalid")
            assertTrue(result.errors.any { it.contains("Invalid blood group") })
        }
    }
    
    @Test
    fun `profile data classes have correct structure`() {
        // Test VillagerProfileData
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
        
        // Test HealthWorkerProfileData
        val healthWorkerData = HealthWorkerProfileData(
            fullName = "Dr. Priya Sharma",
            phoneNumber = "9876543210",
            employeeId = "HW12345"
        )
        assertNotNull(healthWorkerData)
        assertEquals("Dr. Priya Sharma", healthWorkerData.fullName)
        assertEquals("9876543210", healthWorkerData.phoneNumber)
        assertEquals("HW12345", healthWorkerData.employeeId)
        
        // Test DoctorProfileData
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
        
        // Test GovernmentOfficialProfileData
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
}