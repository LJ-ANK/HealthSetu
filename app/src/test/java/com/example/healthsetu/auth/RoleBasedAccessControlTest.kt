package com.example.healthsetu.auth

import com.example.healthsetu.auth.models.*
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test
import org.junit.Assert.*
import org.mockito.Mock
import org.mockito.MockitoAnnotations
import org.mockito.kotlin.whenever

/**
 * Unit tests for RoleBasedAccessControl
 * Tests permission checking logic for different user roles
 */
class RoleBasedAccessControlTest {
    
    @Mock
    private lateinit var mockAuthService: AuthenticationService
    
    private lateinit var rbac: RoleBasedAccessControl
    
    @Before
    fun setUp() {
        MockitoAnnotations.openMocks(this)
        rbac = RoleBasedAccessControl(mockAuthService)
    }
    
    @Test
    fun testDataAccessLevels() {
        val levels = RoleBasedAccessControl.DataAccessLevel.values()
        
        assertTrue("Should have NONE level", levels.contains(RoleBasedAccessControl.DataAccessLevel.NONE))
        assertTrue("Should have PERSONAL level", levels.contains(RoleBasedAccessControl.DataAccessLevel.PERSONAL))
        assertTrue("Should have PATIENT_CARE level", levels.contains(RoleBasedAccessControl.DataAccessLevel.PATIENT_CARE))
        assertTrue("Should have MEDICAL_FULL level", levels.contains(RoleBasedAccessControl.DataAccessLevel.MEDICAL_FULL))
        assertTrue("Should have ADMINISTRATIVE level", levels.contains(RoleBasedAccessControl.DataAccessLevel.ADMINISTRATIVE))
    }
    
    @Test
    fun testVillagerDataAccess() = runTest {
        val villagerUser = User(
            uid = "villager-123",
            email = "villager@healthsetu.app",
            phoneNumber = "+91-9876543210",
            displayName = "Test Villager",
            role = UserRole.VILLAGER
        )
        
        whenever(mockAuthService.getCurrentUser()).thenReturn(villagerUser)
        
        // Villagers can access their own data
        assertTrue("Villager should access own data", rbac.canAccessPatientData("villager-123"))
        assertTrue("Villager should access own data (null check)", rbac.canAccessPatientData(null))
        
        // Villagers cannot access other patient data
        assertFalse("Villager should not access other patient data", rbac.canAccessPatientData("other-patient"))
        
        // Villagers can modify their own basic data
        assertTrue("Villager should modify own data", rbac.canModifyPatientData("villager-123"))
        
        // Villagers cannot access analytics
        assertFalse("Villager should not access analytics", rbac.canAccessAnalytics())
        
        // Villagers cannot manage users
        assertFalse("Villager should not manage users", rbac.canManageUsers())
        
        // Villagers can trigger their own emergencies
        assertTrue("Villager should trigger emergencies", rbac.canTriggerEmergencyAlerts())
        
        // Villagers cannot respond to emergencies
        assertFalse("Villager should not respond to emergencies", rbac.canRespondToEmergencies())
        
        // Villagers cannot access outbreak detection
        assertFalse("Villager should not access outbreak detection", rbac.canAccessOutbreakDetection())
        
        // Villagers cannot manage vaccinations
        assertFalse("Villager should not manage vaccinations", rbac.canManageVaccinations())
        
        // Villagers can access government schemes
        assertTrue("Villager should access government schemes", rbac.canAccessGovernmentSchemes())
        
        // Villagers don't require MFA
        assertFalse("Villager should not require MFA", rbac.requiresMFA())
        
        // Villagers have personal data access level
        assertEquals(RoleBasedAccessControl.DataAccessLevel.PERSONAL, rbac.getDataAccessLevel())
    }
    
    @Test
    fun testHealthWorkerDataAccess() = runTest {
        val healthWorkerUser = User(
            uid = "hw-123",
            email = "healthworker@example.com",
            phoneNumber = "+91-9876543210",
            displayName = "Test Health Worker",
            role = UserRole.HEALTH_WORKER
        )
        
        whenever(mockAuthService.getCurrentUser()).thenReturn(healthWorkerUser)
        
        // Health workers can access all patient data
        assertTrue("Health worker should access patient data", rbac.canAccessPatientData("any-patient"))
        assertTrue("Health worker should access patient data (null)", rbac.canAccessPatientData(null))
        
        // Health workers can modify patient data
        assertTrue("Health worker should modify patient data", rbac.canModifyPatientData("any-patient"))
        
        // Health workers cannot access analytics
        assertFalse("Health worker should not access analytics", rbac.canAccessAnalytics())
        
        // Health workers cannot manage users
        assertFalse("Health worker should not manage users", rbac.canManageUsers())
        
        // Health workers can trigger emergency alerts
        assertTrue("Health worker should trigger emergencies", rbac.canTriggerEmergencyAlerts())
        
        // Health workers can respond to emergencies
        assertTrue("Health worker should respond to emergencies", rbac.canRespondToEmergencies())
        
        // Health workers can access outbreak detection
        assertTrue("Health worker should access outbreak detection", rbac.canAccessOutbreakDetection())
        
        // Health workers can manage vaccinations
        assertTrue("Health worker should manage vaccinations", rbac.canManageVaccinations())
        
        // Health workers can access government schemes
        assertTrue("Health worker should access government schemes", rbac.canAccessGovernmentSchemes())
        
        // Health workers require MFA
        assertTrue("Health worker should require MFA", rbac.requiresMFA())
        
        // Health workers have patient care access level
        assertEquals(RoleBasedAccessControl.DataAccessLevel.PATIENT_CARE, rbac.getDataAccessLevel())
    }
    
    @Test
    fun testASHADataAccess() = runTest {
        val ashaUser = User(
            uid = "asha-123",
            email = "asha@example.com",
            phoneNumber = "+91-9876543210",
            displayName = "Test ASHA",
            role = UserRole.ASHA
        )
        
        whenever(mockAuthService.getCurrentUser()).thenReturn(ashaUser)
        
        // ASHA has same permissions as health worker
        assertTrue("ASHA should access patient data", rbac.canAccessPatientData("any-patient"))
        assertTrue("ASHA should modify patient data", rbac.canModifyPatientData("any-patient"))
        assertTrue("ASHA should trigger emergencies", rbac.canTriggerEmergencyAlerts())
        assertTrue("ASHA should respond to emergencies", rbac.canRespondToEmergencies())
        assertTrue("ASHA should access outbreak detection", rbac.canAccessOutbreakDetection())
        assertTrue("ASHA should manage vaccinations", rbac.canManageVaccinations())
        assertTrue("ASHA should access government schemes", rbac.canAccessGovernmentSchemes())
        assertTrue("ASHA should require MFA", rbac.requiresMFA())
        
        assertEquals(RoleBasedAccessControl.DataAccessLevel.PATIENT_CARE, rbac.getDataAccessLevel())
    }
    
    @Test
    fun testANMDataAccess() = runTest {
        val anmUser = User(
            uid = "anm-123",
            email = "anm@example.com",
            phoneNumber = "+91-9876543210",
            displayName = "Test ANM",
            role = UserRole.ANM
        )
        
        whenever(mockAuthService.getCurrentUser()).thenReturn(anmUser)
        
        // ANM has same permissions as health worker
        assertTrue("ANM should access patient data", rbac.canAccessPatientData("any-patient"))
        assertTrue("ANM should modify patient data", rbac.canModifyPatientData("any-patient"))
        assertTrue("ANM should trigger emergencies", rbac.canTriggerEmergencyAlerts())
        assertTrue("ANM should respond to emergencies", rbac.canRespondToEmergencies())
        assertTrue("ANM should access outbreak detection", rbac.canAccessOutbreakDetection())
        assertTrue("ANM should manage vaccinations", rbac.canManageVaccinations())
        assertTrue("ANM should access government schemes", rbac.canAccessGovernmentSchemes())
        assertTrue("ANM should require MFA", rbac.requiresMFA())
        
        assertEquals(RoleBasedAccessControl.DataAccessLevel.PATIENT_CARE, rbac.getDataAccessLevel())
    }
    
    @Test
    fun testDoctorDataAccess() = runTest {
        val doctorUser = User(
            uid = "doctor-123",
            email = "doctor@example.com",
            phoneNumber = "+91-9876543210",
            displayName = "Dr. Test Doctor",
            role = UserRole.DOCTOR
        )
        
        whenever(mockAuthService.getCurrentUser()).thenReturn(doctorUser)
        
        // Doctors can access all patient data
        assertTrue("Doctor should access patient data", rbac.canAccessPatientData("any-patient"))
        assertTrue("Doctor should modify patient data", rbac.canModifyPatientData("any-patient"))
        
        // Doctors can access analytics
        assertTrue("Doctor should access analytics", rbac.canAccessAnalytics())
        
        // Doctors cannot manage users
        assertFalse("Doctor should not manage users", rbac.canManageUsers())
        
        // Doctors can trigger emergency alerts
        assertTrue("Doctor should trigger emergencies", rbac.canTriggerEmergencyAlerts())
        
        // Doctors can respond to emergencies
        assertTrue("Doctor should respond to emergencies", rbac.canRespondToEmergencies())
        
        // Doctors can access outbreak detection
        assertTrue("Doctor should access outbreak detection", rbac.canAccessOutbreakDetection())
        
        // Doctors can manage vaccinations
        assertTrue("Doctor should manage vaccinations", rbac.canManageVaccinations())
        
        // Doctors can access government schemes
        assertTrue("Doctor should access government schemes", rbac.canAccessGovernmentSchemes())
        
        // Doctors require MFA
        assertTrue("Doctor should require MFA", rbac.requiresMFA())
        
        // Doctors have full medical access level
        assertEquals(RoleBasedAccessControl.DataAccessLevel.MEDICAL_FULL, rbac.getDataAccessLevel())
    }
    
    @Test
    fun testGovernmentOfficialDataAccess() = runTest {
        val govUser = User(
            uid = "gov-123",
            email = "official@gov.in",
            phoneNumber = "+91-9876543210",
            displayName = "Test Official",
            role = UserRole.GOVERNMENT_OFFICIAL
        )
        
        whenever(mockAuthService.getCurrentUser()).thenReturn(govUser)
        
        // Government officials cannot access individual patient data
        assertFalse("Gov official should not access patient data", rbac.canAccessPatientData("any-patient"))
        assertFalse("Gov official should not modify patient data", rbac.canModifyPatientData("any-patient"))
        
        // Government officials can access analytics
        assertTrue("Gov official should access analytics", rbac.canAccessAnalytics())
        
        // Government officials can manage users
        assertTrue("Gov official should manage users", rbac.canManageUsers())
        
        // Government officials cannot trigger emergency alerts
        assertFalse("Gov official should not trigger emergencies", rbac.canTriggerEmergencyAlerts())
        
        // Government officials cannot respond to emergencies
        assertFalse("Gov official should not respond to emergencies", rbac.canRespondToEmergencies())
        
        // Government officials can access outbreak detection
        assertTrue("Gov official should access outbreak detection", rbac.canAccessOutbreakDetection())
        
        // Government officials cannot manage vaccinations
        assertFalse("Gov official should not manage vaccinations", rbac.canManageVaccinations())
        
        // Government officials can access government schemes
        assertTrue("Gov official should access government schemes", rbac.canAccessGovernmentSchemes())
        
        // Government officials require MFA
        assertTrue("Gov official should require MFA", rbac.requiresMFA())
        
        // Government officials have administrative access level
        assertEquals(RoleBasedAccessControl.DataAccessLevel.ADMINISTRATIVE, rbac.getDataAccessLevel())
    }
    
    @Test
    fun testNoUserLoggedIn() = runTest {
        whenever(mockAuthService.getCurrentUser()).thenReturn(null)
        
        // No permissions when no user is logged in
        assertFalse("Should not access patient data", rbac.canAccessPatientData("any-patient"))
        assertFalse("Should not modify patient data", rbac.canModifyPatientData("any-patient"))
        assertFalse("Should not access analytics", rbac.canAccessAnalytics())
        assertFalse("Should not manage users", rbac.canManageUsers())
        assertFalse("Should not trigger emergencies", rbac.canTriggerEmergencyAlerts())
        assertFalse("Should not respond to emergencies", rbac.canRespondToEmergencies())
        assertFalse("Should not access outbreak detection", rbac.canAccessOutbreakDetection())
        assertFalse("Should not manage vaccinations", rbac.canManageVaccinations())
        assertFalse("Should not access government schemes", rbac.canAccessGovernmentSchemes())
        assertFalse("Should not require MFA", rbac.requiresMFA())
        
        assertEquals(RoleBasedAccessControl.DataAccessLevel.NONE, rbac.getDataAccessLevel())
    }
}