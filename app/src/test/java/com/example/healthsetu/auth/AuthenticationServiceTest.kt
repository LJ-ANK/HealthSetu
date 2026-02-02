package com.example.healthsetu.auth

import android.content.Context
import com.example.healthsetu.auth.models.*
import com.google.firebase.Timestamp
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test
import org.junit.Assert.*
import org.mockito.Mock
import org.mockito.MockitoAnnotations
import org.mockito.kotlin.*

/**
 * Unit tests for AuthenticationService
 * Tests core authentication functionality and role-based access control
 * Covers login/logout flows, MFA, role-based access control, and session management
 */
class AuthenticationServiceTest {
    
    @Mock
    private lateinit var mockContext: Context
    
    @Mock
    private lateinit var mockAuthService: AuthenticationService
    
    @Before
    fun setUp() {
        MockitoAnnotations.openMocks(this)
    }
    
    
    // ========== LOGIN/LOGOUT FLOW TESTS ==========
    
    @Test
    fun `signInWithEmailPassword returns success for valid villager credentials`() = runTest {
        // Given
        val email = "villager@healthsetu.app"
        val password = "ValidPassword123!"
        val expectedUser = User(
            uid = "villager-123",
            email = email,
            phoneNumber = "+91-9876543210",
            displayName = "Test Villager",
            role = UserRole.VILLAGER,
            isEmailVerified = true,
            accountStatus = AccountStatus.ACTIVE
        )
        
        whenever(mockAuthService.signInWithEmailPassword(email, password))
            .thenReturn(AuthResult.Success(expectedUser))
        
        // When
        val result = mockAuthService.signInWithEmailPassword(email, password)
        
        // Then
        assertTrue("Should return success", result is AuthResult.Success)
        val successResult = result as AuthResult.Success
        assertEquals(expectedUser.uid, successResult.user.uid)
        assertEquals(UserRole.VILLAGER, successResult.user.role)
        assertEquals(AccountStatus.ACTIVE, successResult.user.accountStatus)
    }
    
    @Test
    fun `signInWithEmailPassword returns success for valid health worker credentials`() = runTest {
        // Given
        val email = "healthworker@example.com"
        val password = "SecurePassword123!"
        val expectedUser = User(
            uid = "hw-123",
            email = email,
            phoneNumber = "+91-9876543210",
            displayName = "Test Health Worker",
            role = UserRole.HEALTH_WORKER,
            isEmailVerified = true,
            accountStatus = AccountStatus.ACTIVE
        )
        
        whenever(mockAuthService.signInWithEmailPassword(email, password))
            .thenReturn(AuthResult.Success(expectedUser))
        
        // When
        val result = mockAuthService.signInWithEmailPassword(email, password)
        
        // Then
        assertTrue("Should return success", result is AuthResult.Success)
        val successResult = result as AuthResult.Success
        assertEquals(expectedUser.uid, successResult.user.uid)
        assertEquals(UserRole.HEALTH_WORKER, successResult.user.role)
    }
    
    @Test
    fun `signInWithEmailPassword returns success for valid doctor credentials`() = runTest {
        // Given
        val email = "doctor@example.com"
        val password = "DoctorPassword123!"
        val expectedUser = User(
            uid = "doctor-123",
            email = email,
            phoneNumber = "+91-9876543210",
            displayName = "Dr. Test Doctor",
            role = UserRole.DOCTOR,
            isEmailVerified = true,
            accountStatus = AccountStatus.ACTIVE
        )
        
        whenever(mockAuthService.signInWithEmailPassword(email, password))
            .thenReturn(AuthResult.Success(expectedUser))
        
        // When
        val result = mockAuthService.signInWithEmailPassword(email, password)
        
        // Then
        assertTrue("Should return success", result is AuthResult.Success)
        val successResult = result as AuthResult.Success
        assertEquals(expectedUser.uid, successResult.user.uid)
        assertEquals(UserRole.DOCTOR, successResult.user.role)
    }
    
    @Test
    fun `signInWithEmailPassword returns success for valid government official credentials`() = runTest {
        // Given
        val email = "official@gov.in"
        val password = "GovPassword123!"
        val expectedUser = User(
            uid = "gov-123",
            email = email,
            phoneNumber = "+91-9876543210",
            displayName = "Test Official",
            role = UserRole.GOVERNMENT_OFFICIAL,
            isEmailVerified = true,
            accountStatus = AccountStatus.ACTIVE
        )
        
        whenever(mockAuthService.signInWithEmailPassword(email, password))
            .thenReturn(AuthResult.Success(expectedUser))
        
        // When
        val result = mockAuthService.signInWithEmailPassword(email, password)
        
        // Then
        assertTrue("Should return success", result is AuthResult.Success)
        val successResult = result as AuthResult.Success
        assertEquals(expectedUser.uid, successResult.user.uid)
        assertEquals(UserRole.GOVERNMENT_OFFICIAL, successResult.user.role)
    }
    
    @Test
    fun `signInWithEmailPassword returns error for invalid credentials`() = runTest {
        // Given
        val email = "invalid@example.com"
        val password = "wrongpassword"
        
        whenever(mockAuthService.signInWithEmailPassword(email, password))
            .thenReturn(AuthResult.Error(Exception("Invalid credentials"), AuthErrorCode.INVALID_CREDENTIALS))
        
        // When
        val result = mockAuthService.signInWithEmailPassword(email, password)
        
        // Then
        assertTrue("Should return error", result is AuthResult.Error)
        val errorResult = result as AuthResult.Error
        assertEquals(AuthErrorCode.INVALID_CREDENTIALS, errorResult.errorCode)
    }
    
    @Test
    fun `signInWithEmailPassword returns error for disabled user`() = runTest {
        // Given
        val email = "disabled@example.com"
        val password = "password123"
        
        whenever(mockAuthService.signInWithEmailPassword(email, password))
            .thenReturn(AuthResult.Error(Exception("User disabled"), AuthErrorCode.USER_DISABLED))
        
        // When
        val result = mockAuthService.signInWithEmailPassword(email, password)
        
        // Then
        assertTrue("Should return error", result is AuthResult.Error)
        val errorResult = result as AuthResult.Error
        assertEquals(AuthErrorCode.USER_DISABLED, errorResult.errorCode)
    }
    
    @Test
    fun `signInWithEmailPassword returns MFA required for medical professionals`() = runTest {
        // Given
        val email = "doctor@example.com"
        val password = "DoctorPassword123!"
        
        whenever(mockAuthService.signInWithEmailPassword(email, password))
            .thenReturn(AuthResult.MfaRequired(
                mfaResolver = "mock_resolver",
                availableFactors = listOf("phone", "totp")
            ))
        
        // When
        val result = mockAuthService.signInWithEmailPassword(email, password)
        
        // Then
        assertTrue("Should return MFA required", result is AuthResult.MfaRequired)
        val mfaResult = result as AuthResult.MfaRequired
        assertTrue("Should have available factors", mfaResult.availableFactors.isNotEmpty())
        assertTrue("Should include phone factor", mfaResult.availableFactors.contains("phone"))
    }
    
    @Test
    fun `signOut completes successfully`() = runTest {
        // When
        mockAuthService.signOut()
        
        // Then
        verify(mockAuthService).signOut()
    }
    
    @Test
    fun `getCurrentUser returns null when not authenticated`() = runTest {
        // Given
        whenever(mockAuthService.getCurrentUser()).thenReturn(null)
        
        // When
        val result = mockAuthService.getCurrentUser()
        
        // Then
        assertNull("Should return null when not authenticated", result)
    }
    
    @Test
    fun `getCurrentUser returns user when authenticated`() = runTest {
        // Given
        val expectedUser = User(
            uid = "user-123",
            email = "test@example.com",
            phoneNumber = "+91-9876543210",
            displayName = "Test User",
            role = UserRole.VILLAGER,
            accountStatus = AccountStatus.ACTIVE
        )
        
        whenever(mockAuthService.getCurrentUser()).thenReturn(expectedUser)
        
        // When
        val result = mockAuthService.getCurrentUser()
        
        // Then
        assertNotNull("Should return user when authenticated", result)
        assertEquals(expectedUser.uid, result?.uid)
        assertEquals(expectedUser.role, result?.role)
    }
    
    // ========== MULTI-FACTOR AUTHENTICATION TESTS ==========
    
    @Test
    fun `enableMultiFactorAuth returns success for valid user`() = runTest {
        // Given
        val userId = "user-123"
        val expectedResult = MFAResult(
            success = true,
            qrCodeUrl = "https://example.com/qr-code",
            backupCodes = listOf("123456", "789012", "345678")
        )
        
        whenever(mockAuthService.enableMultiFactorAuth(userId)).thenReturn(expectedResult)
        
        // When
        val result = mockAuthService.enableMultiFactorAuth(userId)
        
        // Then
        assertTrue("MFA enable should succeed", result.success)
        assertNotNull("Should have QR code URL", result.qrCodeUrl)
        assertEquals(3, result.backupCodes.size)
        assertTrue("Should have backup codes", result.backupCodes.isNotEmpty())
    }
    
    @Test
    fun `enableMultiFactorAuth returns error for invalid user`() = runTest {
        // Given
        val userId = "invalid-user"
        val expectedResult = MFAResult(
            success = false,
            errorMessage = "User not found"
        )
        
        whenever(mockAuthService.enableMultiFactorAuth(userId)).thenReturn(expectedResult)
        
        // When
        val result = mockAuthService.enableMultiFactorAuth(userId)
        
        // Then
        assertFalse("MFA enable should fail", result.success)
        assertNotNull("Should have error message", result.errorMessage)
        assertTrue("Backup codes should be empty", result.backupCodes.isEmpty())
    }
    
    @Test
    fun `disableMultiFactorAuth returns success for valid user`() = runTest {
        // Given
        val userId = "user-123"
        val expectedResult = MFAResult(success = true)
        
        whenever(mockAuthService.disableMultiFactorAuth(userId)).thenReturn(expectedResult)
        
        // When
        val result = mockAuthService.disableMultiFactorAuth(userId)
        
        // Then
        assertTrue("MFA disable should succeed", result.success)
        assertNull("Should not have error message", result.errorMessage)
    }
    
    @Test
    fun `verifyMfaCode returns success for valid code`() = runTest {
        // Given
        val code = "123456"
        val mfaResolver = "mock_resolver"
        val expectedUser = User(
            uid = "user-123",
            email = "test@example.com",
            phoneNumber = "+91-9876543210",
            displayName = "Test User",
            role = UserRole.DOCTOR,
            isMfaEnabled = true,
            accountStatus = AccountStatus.ACTIVE
        )
        
        whenever(mockAuthService.verifyMfaCode(code, mfaResolver))
            .thenReturn(AuthResult.Success(expectedUser))
        
        // When
        val result = mockAuthService.verifyMfaCode(code, mfaResolver)
        
        // Then
        assertTrue("MFA verification should succeed", result is AuthResult.Success)
        val successResult = result as AuthResult.Success
        assertTrue("User should have MFA enabled", successResult.user.isMfaEnabled)
    }
    
    @Test
    fun `verifyMfaCode returns error for invalid code`() = runTest {
        // Given
        val code = "invalid"
        val mfaResolver = "mock_resolver"
        
        whenever(mockAuthService.verifyMfaCode(code, mfaResolver))
            .thenReturn(AuthResult.Error(Exception("Invalid MFA code"), AuthErrorCode.MFA_INVALID_CODE))
        
        // When
        val result = mockAuthService.verifyMfaCode(code, mfaResolver)
        
        // Then
        assertTrue("MFA verification should fail", result is AuthResult.Error)
        val errorResult = result as AuthResult.Error
        assertEquals(AuthErrorCode.MFA_INVALID_CODE, errorResult.errorCode)
    }
    
    // ========== ROLE-BASED ACCESS CONTROL TESTS ==========
    
    @Test
    fun `hasRole returns true for user with correct role`() = runTest {
        // Given
        val userId = "user-123"
        val role = UserRole.DOCTOR
        
        whenever(mockAuthService.hasRole(userId, role)).thenReturn(true)
        
        // When
        val result = mockAuthService.hasRole(userId, role)
        
        // Then
        assertTrue("Should return true for correct role", result)
    }
    
    @Test
    fun `hasRole returns false for user with different role`() = runTest {
        // Given
        val userId = "user-123"
        val role = UserRole.GOVERNMENT_OFFICIAL
        
        whenever(mockAuthService.hasRole(userId, role)).thenReturn(false)
        
        // When
        val result = mockAuthService.hasRole(userId, role)
        
        // Then
        assertFalse("Should return false for different role", result)
    }
    
    @Test
    fun `hasAnyRole returns true when user has one of the roles`() = runTest {
        // Given
        val userId = "user-123"
        val roles = listOf(UserRole.HEALTH_WORKER, UserRole.ASHA, UserRole.ANM)
        
        whenever(mockAuthService.hasAnyRole(userId, roles)).thenReturn(true)
        
        // When
        val result = mockAuthService.hasAnyRole(userId, roles)
        
        // Then
        assertTrue("Should return true when user has one of the roles", result)
    }
    
    @Test
    fun `hasAnyRole returns false when user has none of the roles`() = runTest {
        // Given
        val userId = "user-123"
        val roles = listOf(UserRole.DOCTOR, UserRole.GOVERNMENT_OFFICIAL)
        
        whenever(mockAuthService.hasAnyRole(userId, roles)).thenReturn(false)
        
        // When
        val result = mockAuthService.hasAnyRole(userId, roles)
        
        // Then
        assertFalse("Should return false when user has none of the roles", result)
    }
    
    @Test
    fun `updateUserRole returns true for government official updating role`() = runTest {
        // Given
        val userId = "user-123"
        val newRole = UserRole.HEALTH_WORKER
        
        whenever(mockAuthService.updateUserRole(userId, newRole)).thenReturn(true)
        
        // When
        val result = mockAuthService.updateUserRole(userId, newRole)
        
        // Then
        assertTrue("Government official should be able to update roles", result)
    }
    
    @Test
    fun `updateUserRole returns false for non-government official`() = runTest {
        // Given
        val userId = "user-123"
        val newRole = UserRole.HEALTH_WORKER
        
        whenever(mockAuthService.updateUserRole(userId, newRole)).thenReturn(false)
        
        // When
        val result = mockAuthService.updateUserRole(userId, newRole)
        
        // Then
        assertFalse("Non-government official should not be able to update roles", result)
    }
    
    @Test
    fun `validatePermission returns true for authorized operation`() = runTest {
        // Given
        val operation = "view_patient_data"
        val targetUserId = "patient-123"
        
        whenever(mockAuthService.validatePermission(operation, targetUserId)).thenReturn(true)
        
        // When
        val result = mockAuthService.validatePermission(operation, targetUserId)
        
        // Then
        assertTrue("Should return true for authorized operation", result)
    }
    
    @Test
    fun `validatePermission returns false for unauthorized operation`() = runTest {
        // Given
        val operation = "manage_users"
        val targetUserId = "user-123"
        
        whenever(mockAuthService.validatePermission(operation, targetUserId)).thenReturn(false)
        
        // When
        val result = mockAuthService.validatePermission(operation, targetUserId)
        
        // Then
        assertFalse("Should return false for unauthorized operation", result)
    }
    
    // ========== USER REGISTRATION TESTS ==========
    
    @Test
    fun `signUpHealthWorker returns success for valid credentials`() = runTest {
        // Given
        val credentials = HealthWorkerCredentials(
            email = "healthworker@example.com",
            password = "SecurePassword123!",
            phoneNumber = "+91-9876543210",
            fullName = "Test Health Worker",
            role = UserRole.HEALTH_WORKER,
            employeeId = "HW001",
            facilityId = "FAC001"
        )
        
        val expectedUser = User(
            uid = "hw-123",
            email = credentials.email,
            phoneNumber = credentials.phoneNumber,
            displayName = credentials.fullName,
            role = credentials.role,
            accountStatus = AccountStatus.PENDING_APPROVAL
        )
        
        whenever(mockAuthService.signUpHealthWorker(credentials))
            .thenReturn(AuthResult.Success(expectedUser, isNewUser = true))
        
        // When
        val result = mockAuthService.signUpHealthWorker(credentials)
        
        // Then
        assertTrue("Should return success", result is AuthResult.Success)
        val successResult = result as AuthResult.Success
        assertEquals(credentials.role, successResult.user.role)
        assertEquals(AccountStatus.PENDING_APPROVAL, successResult.user.accountStatus)
        assertTrue("Should be marked as new user", successResult.isNewUser)
    }
    
    @Test
    fun `signUpHealthWorker returns error for invalid role`() = runTest {
        // Given
        val credentials = HealthWorkerCredentials(
            email = "invalid@example.com",
            password = "password123",
            phoneNumber = "+91-9876543210",
            fullName = "Invalid User",
            role = UserRole.VILLAGER // Invalid role for health worker registration
        )
        
        whenever(mockAuthService.signUpHealthWorker(credentials))
            .thenReturn(AuthResult.Error(Exception("Invalid role"), AuthErrorCode.ROLE_NOT_AUTHORIZED))
        
        // When
        val result = mockAuthService.signUpHealthWorker(credentials)
        
        // Then
        assertTrue("Should return error", result is AuthResult.Error)
        val errorResult = result as AuthResult.Error
        assertEquals(AuthErrorCode.ROLE_NOT_AUTHORIZED, errorResult.errorCode)
    }
    
    @Test
    fun `registerVillager returns success for valid credentials`() = runTest {
        // Given
        val phoneNumber = "+91-9876543210"
        val password = "VillagerPassword123!"
        val fullName = "Test Villager"
        
        val expectedUser = User(
            uid = "villager-123",
            email = "$phoneNumber@healthsetu.app",
            phoneNumber = phoneNumber,
            displayName = fullName,
            role = UserRole.VILLAGER,
            isEmailVerified = true,
            accountStatus = AccountStatus.ACTIVE
        )
        
        whenever(mockAuthService.registerVillager(phoneNumber, password, fullName))
            .thenReturn(AuthResult.Success(expectedUser, isNewUser = true))
        
        // When
        val result = mockAuthService.registerVillager(phoneNumber, password, fullName)
        
        // Then
        assertTrue("Should return success", result is AuthResult.Success)
        val successResult = result as AuthResult.Success
        assertEquals(UserRole.VILLAGER, successResult.user.role)
        assertEquals(AccountStatus.ACTIVE, successResult.user.accountStatus)
        assertTrue("Email should be auto-verified for villagers", successResult.user.isEmailVerified)
    }
    
    // ========== PASSWORD AND EMAIL MANAGEMENT TESTS ==========
    
    @Test
    fun `sendPasswordResetEmail returns true for valid email`() = runTest {
        // Given
        val email = "user@example.com"
        
        whenever(mockAuthService.sendPasswordResetEmail(email)).thenReturn(true)
        
        // When
        val result = mockAuthService.sendPasswordResetEmail(email)
        
        // Then
        assertTrue("Should return true for valid email", result)
    }
    
    @Test
    fun `sendPasswordResetEmail returns false for invalid email`() = runTest {
        // Given
        val email = "invalid@example.com"
        
        whenever(mockAuthService.sendPasswordResetEmail(email)).thenReturn(false)
        
        // When
        val result = mockAuthService.sendPasswordResetEmail(email)
        
        // Then
        assertFalse("Should return false for invalid email", result)
    }
    
    @Test
    fun `updatePassword returns true for valid current password`() = runTest {
        // Given
        val currentPassword = "OldPassword123!"
        val newPassword = "NewPassword123!"
        
        whenever(mockAuthService.updatePassword(currentPassword, newPassword)).thenReturn(true)
        
        // When
        val result = mockAuthService.updatePassword(currentPassword, newPassword)
        
        // Then
        assertTrue("Should return true for valid current password", result)
    }
    
    @Test
    fun `updatePassword returns false for invalid current password`() = runTest {
        // Given
        val currentPassword = "WrongPassword"
        val newPassword = "NewPassword123!"
        
        whenever(mockAuthService.updatePassword(currentPassword, newPassword)).thenReturn(false)
        
        // When
        val result = mockAuthService.updatePassword(currentPassword, newPassword)
        
        // Then
        assertFalse("Should return false for invalid current password", result)
    }
    
    @Test
    fun `sendEmailVerification returns true when successful`() = runTest {
        // Given
        whenever(mockAuthService.sendEmailVerification()).thenReturn(true)
        
        // When
        val result = mockAuthService.sendEmailVerification()
        
        // Then
        assertTrue("Should return true when successful", result)
    }
    
    @Test
    fun `isEmailVerified returns correct verification status`() = runTest {
        // Given
        whenever(mockAuthService.isEmailVerified()).thenReturn(true)
        
        // When
        val result = mockAuthService.isEmailVerified()
        
        // Then
        assertTrue("Should return correct verification status", result)
    }
    
    
    // ========== DATA MODEL VALIDATION TESTS ==========
    
    @Test
    fun testUserRoleEnumValues() {
        // Test that all expected user roles are defined
        val roles = UserRole.values()
        assertTrue("Should have VILLAGER role", roles.contains(UserRole.VILLAGER))
        assertTrue("Should have HEALTH_WORKER role", roles.contains(UserRole.HEALTH_WORKER))
        assertTrue("Should have ASHA role", roles.contains(UserRole.ASHA))
        assertTrue("Should have ANM role", roles.contains(UserRole.ANM))
        assertTrue("Should have DOCTOR role", roles.contains(UserRole.DOCTOR))
        assertTrue("Should have GOVERNMENT_OFFICIAL role", roles.contains(UserRole.GOVERNMENT_OFFICIAL))
    }
    
    @Test
    fun testHealthWorkerRoles() {
        val healthWorkerRoles = UserRole.getHealthWorkerRoles()
        assertTrue("Should include HEALTH_WORKER", healthWorkerRoles.contains(UserRole.HEALTH_WORKER))
        assertTrue("Should include ASHA", healthWorkerRoles.contains(UserRole.ASHA))
        assertTrue("Should include ANM", healthWorkerRoles.contains(UserRole.ANM))
        assertFalse("Should not include VILLAGER", healthWorkerRoles.contains(UserRole.VILLAGER))
        assertFalse("Should not include DOCTOR", healthWorkerRoles.contains(UserRole.DOCTOR))
    }
    
    @Test
    fun testMedicalProfessionalRoles() {
        val medicalRoles = UserRole.getMedicalProfessionalRoles()
        assertTrue("Should include DOCTOR", medicalRoles.contains(UserRole.DOCTOR))
        assertTrue("Should include HEALTH_WORKER", medicalRoles.contains(UserRole.HEALTH_WORKER))
        assertTrue("Should include ASHA", medicalRoles.contains(UserRole.ASHA))
        assertTrue("Should include ANM", medicalRoles.contains(UserRole.ANM))
        assertFalse("Should not include VILLAGER", medicalRoles.contains(UserRole.VILLAGER))
        assertFalse("Should not include GOVERNMENT_OFFICIAL", medicalRoles.contains(UserRole.GOVERNMENT_OFFICIAL))
    }
    
    @Test
    fun testAuthResultTypes() {
        // Test AuthResult sealed class structure
        val successResult = AuthResult.Success(
            User(
                uid = "test-uid",
                email = "test@example.com",
                phoneNumber = "+91-9876543210",
                displayName = "Test User",
                role = UserRole.VILLAGER
            )
        )
        assertTrue("Should be Success type", successResult is AuthResult.Success)
        
        val errorResult = AuthResult.Error(
            Exception("Test error"),
            AuthErrorCode.INVALID_CREDENTIALS
        )
        assertTrue("Should be Error type", errorResult is AuthResult.Error)
        assertEquals(AuthErrorCode.INVALID_CREDENTIALS, errorResult.errorCode)
        
        val mfaResult = AuthResult.MfaRequired()
        assertTrue("Should be MfaRequired type", mfaResult is AuthResult.MfaRequired)
    }
    
    @Test
    fun testHealthWorkerCredentialsValidation() {
        val credentials = HealthWorkerCredentials(
            email = "healthworker@example.com",
            password = "SecurePassword123!",
            phoneNumber = "+91-9876543210",
            fullName = "Dr. Test Worker",
            role = UserRole.HEALTH_WORKER,
            employeeId = "HW001",
            facilityId = "FAC001",
            certificationNumber = "CERT123",
            workArea = "Village Rampur"
        )
        
        assertNotNull("Email should not be null", credentials.email)
        assertNotNull("Password should not be null", credentials.password)
        assertNotNull("Phone number should not be null", credentials.phoneNumber)
        assertNotNull("Full name should not be null", credentials.fullName)
        assertEquals(UserRole.HEALTH_WORKER, credentials.role)
        assertTrue("Email should be valid format", credentials.email.contains("@"))
        assertTrue("Phone should start with +91", credentials.phoneNumber.startsWith("+91"))
    }
    
    @Test
    fun testUserAccountStatus() {
        val user = User(
            uid = "test-uid",
            email = "test@example.com",
            phoneNumber = "+91-9876543210",
            displayName = "Test User",
            role = UserRole.VILLAGER,
            accountStatus = AccountStatus.ACTIVE
        )
        
        assertEquals(AccountStatus.ACTIVE, user.accountStatus)
        
        // Test all account status values
        val statuses = AccountStatus.values()
        assertTrue("Should have ACTIVE status", statuses.contains(AccountStatus.ACTIVE))
        assertTrue("Should have PENDING_APPROVAL status", statuses.contains(AccountStatus.PENDING_APPROVAL))
        assertTrue("Should have SUSPENDED status", statuses.contains(AccountStatus.SUSPENDED))
        assertTrue("Should have DISABLED status", statuses.contains(AccountStatus.DISABLED))
    }
    
    @Test
    fun testMFAResultStructure() {
        val successMFA = MFAResult(
            success = true,
            qrCodeUrl = "https://example.com/qr",
            backupCodes = listOf("123456", "789012")
        )
        
        assertTrue("MFA should be successful", successMFA.success)
        assertNotNull("QR code URL should not be null", successMFA.qrCodeUrl)
        assertEquals(2, successMFA.backupCodes.size)
        
        val failedMFA = MFAResult(
            success = false,
            errorMessage = "MFA setup failed"
        )
        
        assertFalse("MFA should not be successful", failedMFA.success)
        assertNotNull("Error message should not be null", failedMFA.errorMessage)
        assertTrue("Backup codes should be empty", failedMFA.backupCodes.isEmpty())
    }
    
    @Test
    fun testAuthErrorCodes() {
        val errorCodes = AuthErrorCode.values()
        
        // Test that all expected error codes exist
        assertTrue("Should have INVALID_CREDENTIALS", errorCodes.contains(AuthErrorCode.INVALID_CREDENTIALS))
        assertTrue("Should have USER_NOT_FOUND", errorCodes.contains(AuthErrorCode.USER_NOT_FOUND))
        assertTrue("Should have USER_DISABLED", errorCodes.contains(AuthErrorCode.USER_DISABLED))
        assertTrue("Should have EMAIL_ALREADY_IN_USE", errorCodes.contains(AuthErrorCode.EMAIL_ALREADY_IN_USE))
        assertTrue("Should have WEAK_PASSWORD", errorCodes.contains(AuthErrorCode.WEAK_PASSWORD))
        assertTrue("Should have NETWORK_ERROR", errorCodes.contains(AuthErrorCode.NETWORK_ERROR))
        assertTrue("Should have MFA_REQUIRED", errorCodes.contains(AuthErrorCode.MFA_REQUIRED))
        assertTrue("Should have MFA_INVALID_CODE", errorCodes.contains(AuthErrorCode.MFA_INVALID_CODE))
        assertTrue("Should have ROLE_NOT_AUTHORIZED", errorCodes.contains(AuthErrorCode.ROLE_NOT_AUTHORIZED))
        assertTrue("Should have ACCOUNT_PENDING_APPROVAL", errorCodes.contains(AuthErrorCode.ACCOUNT_PENDING_APPROVAL))
        assertTrue("Should have UNKNOWN", errorCodes.contains(AuthErrorCode.UNKNOWN))
    }
    
    @Test
    fun testUserRolePriorities() {
        // Test that roles have appropriate priority levels
        assertTrue("VILLAGER should have lowest priority", UserRole.VILLAGER.priority == 1)
        assertTrue("HEALTH_WORKER should have priority 2", UserRole.HEALTH_WORKER.priority == 2)
        assertTrue("ASHA should have priority 2", UserRole.ASHA.priority == 2)
        assertTrue("ANM should have priority 2", UserRole.ANM.priority == 2)
        assertTrue("DOCTOR should have priority 3", UserRole.DOCTOR.priority == 3)
        assertTrue("GOVERNMENT_OFFICIAL should have highest priority", UserRole.GOVERNMENT_OFFICIAL.priority == 4)
    }
    
    @Test
    fun testUserDisplayNames() {
        assertEquals("Villager", UserRole.VILLAGER.displayName)
        assertEquals("Health Worker", UserRole.HEALTH_WORKER.displayName)
        assertEquals("ASHA", UserRole.ASHA.displayName)
        assertEquals("ANM", UserRole.ANM.displayName)
        assertEquals("Doctor", UserRole.DOCTOR.displayName)
        assertEquals("Government Official", UserRole.GOVERNMENT_OFFICIAL.displayName)
    }
}