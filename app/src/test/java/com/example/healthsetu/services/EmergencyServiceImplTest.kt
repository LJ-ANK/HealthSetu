package com.example.healthsetu.services

import android.content.Context
import android.location.Location
import com.example.healthsetu.data.local.dao.EmergencyAlertDao
import com.example.healthsetu.data.local.dao.HealthCardDao
import com.example.healthsetu.data.local.dao.HealthRecordDao
import com.example.healthsetu.data.local.entities.EmergencyAlertEntity
import com.example.healthsetu.data.local.entities.HealthRecordEntity
import com.example.healthsetu.models.*
import com.google.firebase.firestore.FirebaseFirestore
import com.google.gson.Gson
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test
import org.junit.Assert.*
import org.mockito.Mock
import org.mockito.MockitoAnnotations
import org.mockito.kotlin.*

/**
 * Unit tests for EmergencyServiceImpl
 * Tests emergency SOS triggers, location capture, notifications, and facility finding
 * 
 * Requirements: 4.1, 4.2, 4.4
 */
class EmergencyServiceImplTest {
    
    @Mock
    private lateinit var context: Context
    
    @Mock
    private lateinit var firestore: FirebaseFirestore
    
    @Mock
    private lateinit var emergencyAlertDao: EmergencyAlertDao
    
    @Mock
    private lateinit var healthCardDao: HealthCardDao
    
    @Mock
    private lateinit var healthRecordDao: HealthRecordDao
    
    @Mock
    private lateinit var healthCardService: HealthCardService
    
    @Mock
    private lateinit var smsService: SMSService
    
    private lateinit var gson: Gson
    
    private lateinit var emergencyService: EmergencyServiceImpl
    
    @Before
    fun setUp() {
        MockitoAnnotations.openMocks(this)
        gson = Gson()
        // Note: EmergencyServiceImpl requires actual Android location services
        // In a real test, we would need to mock FusedLocationProviderClient
        // For now, we'll test the methods that don't require location services
    }
    
    @Test
    fun `getEmergencyMedicalInfo returns complete medical information`() = runTest {
        // Given
        val patientId = "patient_123"
        val profile = VillagerProfile(
            id = patientId,
            personalInfo = PersonalInfo(
                name = "राम कुमार",
                age = 45,
                gender = Gender.MALE,
                phoneNumber = "+919876543210",
                address = "Village Rampur"
            ),
            healthCard = HealthCard(
                cardId = "HC_123",
                bloodGroup = BloodGroup.B_POSITIVE,
                allergies = listOf(
                    Allergy(
                        name = "PENICILLIN",
                        severity = AllergySeverity.SEVERE,
                        reaction = "Rash"
                    )
                ),
                chronicConditions = listOf(
                    ChronicCondition(
                        name = "DIABETES",
                        severity = ConditionSeverity.MODERATE
                    )
                ),
                currentMedications = listOf(
                    Medication(
                        name = "INSULIN",
                        dosage = "10 units",
                        isEmergencyMedication = true,
                        prescribedBy = "Dr. Sharma"
                    )
                )
            ),
            emergencyContacts = listOf(
                EmergencyContact(
                    name = "सीता कुमार",
                    relationship = Relationship.SPOUSE,
                    phoneNumber = "+919876543211"
                )
            )
        )
        
        val healthRecord = HealthRecordEntity(
            recordId = "record_123",
            patientId = patientId,
            healthWorkerId = "hw_123",
            healthWorkerName = "Health Worker",
            visitDate = System.currentTimeMillis(),
            systolicBP = 140,
            diastolicBP = 90,
            bpMeasurementMethod = "MANUAL",
            heartRate = 78,
            temperature = 98.6,
            weight = 70.5,
            height = 170.0,
            bloodSugar = 180.0,
            oxygenSaturation = 98,
            respiratoryRate = 16,
            vitalSignsNotes = "",
            vitalSignsRecordedAt = System.currentTimeMillis(),
            symptoms = """["HEADACHE","FATIGUE"]""",
            diagnosis = "Uncontrolled Diabetes",
            treatment = "Medication adjustment",
            visitNotes = "",
            riskLevel = "HIGH",
            followUpRequired = true,
            followUpDate = null,
            prescriptions = "[]",
            labResults = "[]",
            needsSync = false,
            lastModified = System.currentTimeMillis(),
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis(),
            syncVersion = 1,
            isDeleted = false
        )
        
        whenever(healthCardService.getVillagerProfile(patientId))
            .thenReturn(Result.Success(profile))
        whenever(healthRecordDao.getLatestRecordForPatient(patientId))
            .thenReturn(healthRecord)
        
        // Create service with mocked dependencies
        val service = EmergencyServiceImpl(
            context,
            firestore,
            emergencyAlertDao,
            healthCardDao,
            healthRecordDao,
            healthCardService,
            smsService,
            gson
        )
        
        // When
        val result = service.getEmergencyMedicalInfo(patientId)
        
        // Then
        assertTrue("Result should be success", result is Result.Success)
        val medicalInfo = (result as Result.Success).data
        
        assertEquals("Patient ID should match", patientId, medicalInfo.patientId)
        assertEquals("Patient name should match", "राम कुमार", medicalInfo.patientName)
        assertEquals("Age should match", 45, medicalInfo.age)
        assertEquals("Gender should match", Gender.MALE, medicalInfo.gender)
        assertEquals("Blood group should match", BloodGroup.B_POSITIVE, medicalInfo.bloodGroup)
        
        // Verify allergies
        assertEquals("Should have 1 allergy", 1, medicalInfo.allergies.size)
        assertTrue("Should contain PENICILLIN allergy", medicalInfo.allergies.contains("PENICILLIN"))
        
        // Verify chronic conditions
        assertEquals("Should have 1 chronic condition", 1, medicalInfo.chronicConditions.size)
        assertTrue("Should contain DIABETES", medicalInfo.chronicConditions.contains("DIABETES"))
        
        // Verify emergency medications
        assertEquals("Should have 1 emergency medication", 1, medicalInfo.currentMedications.size)
        assertTrue("Should contain INSULIN", medicalInfo.currentMedications[0].contains("INSULIN"))
        
        // Verify emergency contacts
        assertEquals("Should have 1 emergency contact", 1, medicalInfo.emergencyContacts.size)
        assertEquals("Contact name should match", "सीता कुमार", medicalInfo.emergencyContacts[0].name)
        
        // Verify vital signs
        assertNotNull("Vital signs should not be null", medicalInfo.lastVitalSigns)
        assertEquals("Systolic BP should match", 140, medicalInfo.lastVitalSigns?.bloodPressure?.systolic)
        assertEquals("Diastolic BP should match", 90, medicalInfo.lastVitalSigns?.bloodPressure?.diastolic)
        assertEquals("Heart rate should match", 78, medicalInfo.lastVitalSigns?.heartRate)
    }
    
    @Test
    fun `getEmergencyMedicalInfo handles missing patient profile`() = runTest {
        // Given
        val patientId = "nonexistent_patient"
        
        whenever(healthCardService.getVillagerProfile(patientId))
            .thenReturn(Result.Success(null))
        
        val service = EmergencyServiceImpl(
            context,
            firestore,
            emergencyAlertDao,
            healthCardDao,
            healthRecordDao,
            healthCardService,
            smsService,
            gson
        )
        
        // When
        val result = service.getEmergencyMedicalInfo(patientId)
        
        // Then
        assertTrue("Result should be error", result is Result.Error)
        val error = result as Result.Error
        assertTrue("Error message should mention profile not found", 
            error.message.contains("profile not found", ignoreCase = true))
    }
    
    @Test
    fun `updateEmergencyStatus updates alert status correctly`() = runTest {
        // Given
        val alertId = "alert_123"
        val patientId = "patient_123"
        val responderId = "responder_456"
        val triggeredAt = System.currentTimeMillis()
        
        val existingEntity = EmergencyAlertEntity(
            alertId = alertId,
            patientId = patientId,
            latitude = 23.0225,
            longitude = 72.5714,
            locationAccuracy = 10f,
            emergencyType = "MEDICAL",
            medicalSummary = """{"patientId":"$patientId"}""",
            triggeredAt = triggeredAt,
            status = "ACTIVE",
            responderId = null,
            responseTime = null,
            resolutionTime = null,
            notes = null,
            needsSync = true,
            syncAttempts = 0,
            lastSyncAttempt = 0,
            isSynced = false
        )
        
        whenever(emergencyAlertDao.getById(alertId)).thenReturn(existingEntity)
        whenever(emergencyAlertDao.update(any())).thenReturn(1)
        
        // Mock Firestore
        val mockDocument = mock<com.google.firebase.firestore.DocumentReference>()
        val mockTask = mock<com.google.android.gms.tasks.Task<Void>>()
        whenever(firestore.collection(any())).thenReturn(mock())
        whenever(firestore.collection(any()).document(alertId)).thenReturn(mockDocument)
        whenever(mockDocument.update(any<Map<String, Any>>())).thenReturn(mockTask)
        
        val service = EmergencyServiceImpl(
            context,
            firestore,
            emergencyAlertDao,
            healthCardDao,
            healthRecordDao,
            healthCardService,
            smsService,
            gson
        )
        
        // When
        val result = service.updateEmergencyStatus(alertId, EmergencyStatus.RESPONDED, responderId)
        
        // Then
        assertTrue("Result should be success", result is Result.Success)
        val updatedAlert = (result as Result.Success).data
        
        assertEquals("Alert ID should match", alertId, updatedAlert.alertId)
        assertEquals("Status should be RESPONDED", EmergencyStatus.RESPONDED, updatedAlert.status)
        assertEquals("Responder ID should match", responderId, updatedAlert.responderId)
        assertNotNull("Response time should be set", updatedAlert.responseTime)
        
        // Verify DAO update was called
        verify(emergencyAlertDao).update(argThat { entity ->
            entity.status == "RESPONDED" && 
            entity.responderId == responderId &&
            entity.responseTime != null
        })
    }
    
    @Test
    fun `observeEmergencyAlerts returns flow of alerts for patient`() = runTest {
        // Given
        val patientId = "patient_123"
        val alertEntities = listOf(
            EmergencyAlertEntity(
                alertId = "alert_1",
                patientId = patientId,
                latitude = 23.0225,
                longitude = 72.5714,
                locationAccuracy = 10f,
                emergencyType = "CARDIAC",
                medicalSummary = """{"patientId":"$patientId"}""",
                triggeredAt = System.currentTimeMillis(),
                status = "ACTIVE",
                responderId = null,
                responseTime = null,
                resolutionTime = null,
                notes = null
            ),
            EmergencyAlertEntity(
                alertId = "alert_2",
                patientId = patientId,
                latitude = 23.0225,
                longitude = 72.5714,
                locationAccuracy = 10f,
                emergencyType = "MEDICAL",
                medicalSummary = """{"patientId":"$patientId"}""",
                triggeredAt = System.currentTimeMillis() - 86400000,
                status = "RESOLVED",
                responderId = "responder_123",
                responseTime = System.currentTimeMillis() - 86000000,
                resolutionTime = System.currentTimeMillis() - 85000000,
                notes = "Resolved successfully"
            )
        )
        
        whenever(emergencyAlertDao.observeByPatientId(patientId))
            .thenReturn(flowOf(alertEntities))
        
        val service = EmergencyServiceImpl(
            context,
            firestore,
            emergencyAlertDao,
            healthCardDao,
            healthRecordDao,
            healthCardService,
            smsService,
            gson
        )
        
        // When
        val flow = service.observeEmergencyAlerts(patientId)
        
        // Then
        flow.collect { alerts ->
            assertEquals("Should have 2 alerts", 2, alerts.size)
            assertEquals("First alert should be ACTIVE", EmergencyStatus.ACTIVE, alerts[0].status)
            assertEquals("Second alert should be RESOLVED", EmergencyStatus.RESOLVED, alerts[1].status)
        }
    }
    
    @Test
    fun `getEmergencyAlert returns alert by ID`() = runTest {
        // Given
        val alertId = "alert_123"
        val patientId = "patient_123"
        
        val alertEntity = EmergencyAlertEntity(
            alertId = alertId,
            patientId = patientId,
            latitude = 23.0225,
            longitude = 72.5714,
            locationAccuracy = 10f,
            emergencyType = "STROKE",
            medicalSummary = """{"patientId":"$patientId","patientName":"Test Patient"}""",
            triggeredAt = System.currentTimeMillis(),
            status = "ACTIVE",
            responderId = null,
            responseTime = null,
            resolutionTime = null,
            notes = "Suspected stroke"
        )
        
        whenever(emergencyAlertDao.getById(alertId)).thenReturn(alertEntity)
        
        val service = EmergencyServiceImpl(
            context,
            firestore,
            emergencyAlertDao,
            healthCardDao,
            healthRecordDao,
            healthCardService,
            smsService,
            gson
        )
        
        // When
        val result = service.getEmergencyAlert(alertId)
        
        // Then
        assertTrue("Result should be success", result is Result.Success)
        val alert = (result as Result.Success).data
        
        assertNotNull("Alert should not be null", alert)
        assertEquals("Alert ID should match", alertId, alert?.alertId)
        assertEquals("Patient ID should match", patientId, alert?.patientId)
        assertEquals("Emergency type should be STROKE", EmergencyType.STROKE, alert?.emergencyType)
        assertEquals("Status should be ACTIVE", EmergencyStatus.ACTIVE, alert?.status)
        assertEquals("Notes should match", "Suspected stroke", alert?.notes)
    }
    
    @Test
    fun `cancelEmergency updates status to CANCELLED`() = runTest {
        // Given
        val alertId = "alert_123"
        val reason = "False alarm"
        
        val existingEntity = EmergencyAlertEntity(
            alertId = alertId,
            patientId = "patient_123",
            latitude = 23.0225,
            longitude = 72.5714,
            locationAccuracy = 10f,
            emergencyType = "MEDICAL",
            medicalSummary = """{"patientId":"patient_123"}""",
            triggeredAt = System.currentTimeMillis(),
            status = "ACTIVE",
            responderId = null,
            responseTime = null,
            resolutionTime = null,
            notes = null
        )
        
        whenever(emergencyAlertDao.getById(alertId)).thenReturn(existingEntity)
        whenever(emergencyAlertDao.update(any())).thenReturn(1)
        
        // Mock Firestore
        val mockDocument = mock<com.google.firebase.firestore.DocumentReference>()
        val mockTask = mock<com.google.android.gms.tasks.Task<Void>>()
        whenever(firestore.collection(any())).thenReturn(mock())
        whenever(firestore.collection(any()).document(alertId)).thenReturn(mockDocument)
        whenever(mockDocument.update(any<Map<String, Any>>())).thenReturn(mockTask)
        
        val service = EmergencyServiceImpl(
            context,
            firestore,
            emergencyAlertDao,
            healthCardDao,
            healthRecordDao,
            healthCardService,
            smsService,
            gson
        )
        
        // When
        val result = service.cancelEmergency(alertId, reason)
        
        // Then
        assertTrue("Result should be success", result is Result.Success)
        
        // Verify DAO update was called with CANCELLED status
        verify(emergencyAlertDao).update(argThat { entity ->
            entity.status == "CANCELLED"
        })
    }
    
    @Test
    fun `trackEmergencyResponse calculates response time correctly`() = runTest {
        // Given
        val alertId = "alert_123"
        val triggeredAt = System.currentTimeMillis() - 600000 // 10 minutes ago
        val responseTime = System.currentTimeMillis() - 300000 // 5 minutes ago
        
        val alertEntity = EmergencyAlertEntity(
            alertId = alertId,
            patientId = "patient_123",
            latitude = 23.0225,
            longitude = 72.5714,
            locationAccuracy = 10f,
            emergencyType = "CARDIAC",
            medicalSummary = """{"patientId":"patient_123"}""",
            triggeredAt = triggeredAt,
            status = "RESPONDED",
            responderId = "responder_456",
            responseTime = responseTime,
            resolutionTime = null,
            notes = null
        )
        
        whenever(emergencyAlertDao.getById(alertId)).thenReturn(alertEntity)
        
        val service = EmergencyServiceImpl(
            context,
            firestore,
            emergencyAlertDao,
            healthCardDao,
            healthRecordDao,
            healthCardService,
            smsService,
            gson
        )
        
        // When
        val result = service.trackEmergencyResponse(alertId)
        
        // Then
        assertTrue("Result should be success", result is Result.Success)
        val tracking = (result as Result.Success).data
        
        assertEquals("Alert ID should match", alertId, tracking.emergencyAlertId)
        assertEquals("Status should be RESPONDED", EmergencyStatus.RESPONDED, tracking.status)
        assertEquals("Triggered at should match", triggeredAt, tracking.triggeredAt)
        assertEquals("Responded at should match", responseTime, tracking.respondedAt)
        assertNotNull("Response time in minutes should be calculated", tracking.responseTimeMinutes)
        assertEquals("Response time should be 5 minutes", 5, tracking.responseTimeMinutes)
    }
    
    @Test
    fun `getEmergencyHistory returns limited number of past emergencies`() = runTest {
        // Given
        val patientId = "patient_123"
        val limit = 5
        
        val alertEntities = (1..10).map { i ->
            EmergencyAlertEntity(
                alertId = "alert_$i",
                patientId = patientId,
                latitude = 23.0225,
                longitude = 72.5714,
                locationAccuracy = 10f,
                emergencyType = "MEDICAL",
                medicalSummary = """{"patientId":"$patientId"}""",
                triggeredAt = System.currentTimeMillis() - (i * 86400000L),
                status = if (i == 1) "ACTIVE" else "RESOLVED",
                responderId = if (i > 1) "responder_123" else null,
                responseTime = if (i > 1) System.currentTimeMillis() - (i * 86400000L) + 300000 else null,
                resolutionTime = if (i > 1) System.currentTimeMillis() - (i * 86400000L) + 600000 else null,
                notes = null
            )
        }.take(limit)
        
        whenever(emergencyAlertDao.getByPatientId(patientId, limit))
            .thenReturn(alertEntities)
        
        val service = EmergencyServiceImpl(
            context,
            firestore,
            emergencyAlertDao,
            healthCardDao,
            healthRecordDao,
            healthCardService,
            smsService,
            gson
        )
        
        // When
        val result = service.getEmergencyHistory(patientId, limit)
        
        // Then
        assertTrue("Result should be success", result is Result.Success)
        val history = (result as Result.Success).data
        
        assertEquals("Should return exactly $limit alerts", limit, history.size)
        assertEquals("First alert should be most recent", "alert_1", history[0].alertId)
        assertEquals("First alert should be ACTIVE", EmergencyStatus.ACTIVE, history[0].status)
    }
}
