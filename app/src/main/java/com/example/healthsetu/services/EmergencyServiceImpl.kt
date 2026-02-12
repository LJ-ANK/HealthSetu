package com.example.healthsetu.services

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import androidx.core.content.ContextCompat
import com.example.healthsetu.data.local.dao.EmergencyAlertDao
import com.example.healthsetu.data.local.dao.HealthCardDao
import com.example.healthsetu.data.local.dao.HealthRecordDao
import com.example.healthsetu.data.local.entities.EmergencyAlertEntity
import com.example.healthsetu.models.*
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.GeoPoint
import com.google.firebase.messaging.FirebaseMessaging
import com.google.gson.Gson
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.TimeoutCancellationException
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Implementation of EmergencyService
 * Handles emergency SOS triggers, location capture, notifications, and facility finding
 * 
 * Requirements: 4.1, 4.2, 4.4
 */
@Singleton
class EmergencyServiceImpl @Inject constructor(
    private val context: Context,
    private val firestore: FirebaseFirestore,
    private val emergencyAlertDao: EmergencyAlertDao,
    private val healthCardDao: HealthCardDao,
    private val healthRecordDao: HealthRecordDao,
    private val healthCardService: HealthCardService,
    private val smsService: SMSService,
    private val gson: Gson
) : EmergencyService {
    
    private val fusedLocationClient: FusedLocationProviderClient =
        LocationServices.getFusedLocationProviderClient(context)
    
    companion object {
        private const val COLLECTION_EMERGENCIES = "emergencies"
        private const val COLLECTION_FACILITIES = "healthcare_facilities"
        private const val COLLECTION_USERS = "users"
        private const val EMERGENCY_SMS_PREFIX = "HEALTHSETU EMERGENCY"
    }
    
    /**
     * Triggers an emergency SOS alert
     * Requirement 4.1: Captures GPS location and shares with emergency network
     * Requirement 4.2: Automatically sends critical medical information
     */
    override suspend fun triggerSOS(
        patientId: String,
        emergencyType: EmergencyType,
        additionalNotes: String?
    ): Result<EmergencyResponse> {
        return try {
            android.util.Log.d("EmergencyService", "Triggering SOS for patient: $patientId")
            
            // Get current location (can be null)
            val locationResult = getCurrentLocation()
            val location = if (locationResult is Result.Success) {
                locationResult.data
            } else {
                android.util.Log.w("EmergencyService", "Location unavailable, continuing without it")
                null
            }
            
            // Get emergency medical information
            val medicalInfoResult = getEmergencyMedicalInfo(patientId)
            if (medicalInfoResult is Result.Error) {
                return Result.Error(
                    medicalInfoResult.exception,
                    "Failed to get medical info: ${medicalInfoResult.message}"
                )
            }
            val medicalInfo = (medicalInfoResult as Result.Success).data
            
            // Create emergency alert
            val alertId = UUID.randomUUID().toString()
            val timestamp = System.currentTimeMillis()
            
            val emergencyAlert = EmergencyAlert(
                alertId = alertId,
                patientId = patientId,
                location = location,
                emergencyType = emergencyType,
                medicalSummary = medicalInfo,
                triggeredAt = timestamp,
                status = EmergencyStatus.ACTIVE,
                responderId = null,
                responseTime = null,
                resolutionTime = null,
                notes = additionalNotes
            )
            
            // Save to local database
            val entity = emergencyAlert.toEntity()
            emergencyAlertDao.insert(entity)
            
            // Save to Firestore
            saveEmergencyToFirestore(emergencyAlert)
            
            // Notify emergency contacts (location optional)
            val contactNotificationResult = if (location != null) {
                notifyEmergencyContacts(alertId, patientId, location)
            } else {
                android.util.Log.w("EmergencyService", "Skipping contact notification due to no location")
                Result.Success(NotificationResult(
                    totalContacts = 0,
                    successfulNotifications = 0,
                    failedNotifications = 0,
                    notificationIds = emptyList()
                ))
            }
            val notifiedContacts = if (contactNotificationResult is Result.Success) {
                contactNotificationResult.data.successfulNotifications
            } else 0
            
            // Notify nearby health workers (location optional)
            val healthWorkerNotificationResult = if (location != null) {
                notifyNearbyHealthWorkers(alertId, location)
            } else {
                android.util.Log.w("EmergencyService", "Skipping health worker notification due to no location")
                Result.Success(emptyList())
            }
            val notifiedHealthWorkers = if (healthWorkerNotificationResult is Result.Success) {
                healthWorkerNotificationResult.data.size
            } else 0
            
            // Find nearest facility (location optional)
            val facilitiesResult = if (location != null) {
                findNearestHealthcareFacilities(location, 1)
            } else {
                android.util.Log.w("EmergencyService", "Skipping facility search due to no location")
                Result.Success(emptyList())
            }
            val nearestFacility = if (facilitiesResult is Result.Success && facilitiesResult.data.isNotEmpty()) {
                facilitiesResult.data.first()
            } else null
            
            // Send SMS fallback if available
            val emergencyContacts = medicalInfo.emergencyContacts
            if (emergencyContacts.isNotEmpty()) {
                val phoneNumbers = emergencyContacts.map { it.phoneNumber }
                sendEmergencySMS(alertId, phoneNumbers)
            }
            
            android.util.Log.d("EmergencyService", "SOS triggered successfully! Alert ID: $alertId")
            
            val response = EmergencyResponse(
                alertId = alertId,
                status = EmergencyStatus.ACTIVE,
                location = location,
                timestamp = timestamp,
                notifiedContacts = notifiedContacts,
                notifiedHealthWorkers = notifiedHealthWorkers,
                nearestFacility = nearestFacility
            )
            
            Result.Success(response)
        } catch (e: Exception) {
            android.util.Log.e("EmergencyService", "Failed to trigger SOS", e)
            Result.Error(e, "Failed to trigger SOS: ${e.message}")
        }
    }
    
    /**
     * Gets the current GPS location
     * Requirement 4.1: GPS location capture
     */
    override suspend fun getCurrentLocation(): Result<Location?> {
        return try {
            // Check location permission
            if (ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.ACCESS_FINE_LOCATION
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                android.util.Log.w("EmergencyService", "Location permission not granted, returning null location")
                // Return null location instead of error - location is optional
                return Result.Success(null)
            }
            
            try {
                // Get current location with high accuracy
                val cancellationTokenSource = CancellationTokenSource()
                val location = withTimeout(5000) {
                    fusedLocationClient.getCurrentLocation(
                        Priority.PRIORITY_HIGH_ACCURACY,
                        cancellationTokenSource.token
                    ).await()
                }
                
                if (location != null) {
                    android.util.Log.d("EmergencyService", "Got current location: ${location.latitude}, ${location.longitude}")
                    return Result.Success(location)
                }
            } catch (e: TimeoutCancellationException) {
                android.util.Log.w("EmergencyService", "Location request timed out, trying last location")
            } catch (e: Exception) {
                android.util.Log.w("EmergencyService", "Failed to get current location: ${e.message}, trying last location")
            }
            
            // Fallback to last known location
            try {
                val lastLocation = withTimeout(2000) {
                    fusedLocationClient.lastLocation.await()
                }
                if (lastLocation != null) {
                    android.util.Log.d("EmergencyService", "Got last known location: ${lastLocation.latitude}, ${lastLocation.longitude}")
                    return Result.Success(lastLocation)
                }
            } catch (e: Exception) {
                android.util.Log.w("EmergencyService", "Failed to get last location: ${e.message}")
            }
            
            // No location available - return null instead of error
            // Emergency can still be sent without location
            android.util.Log.w("EmergencyService", "No location available, continuing without location")
            Result.Success(null)
            
        } catch (e: Exception) {
            android.util.Log.e("EmergencyService", "Exception in getCurrentLocation", e)
            // Return null location instead of error - location is optional
            Result.Success(null)
        }
    }
    
    /**
     * Gets emergency medical information
     * Requirement 4.2: Automatically sends critical medical information
     */
    override suspend fun getEmergencyMedicalInfo(patientId: String): Result<EmergencyMedicalInfo> {
        return try {
            // Get villager profile
            val profileResult = healthCardService.getVillagerProfile(patientId)
            if (profileResult is Result.Error) {
                return Result.Error(
                    profileResult.exception,
                    "Failed to get patient profile: ${profileResult.message}"
                )
            }
            val profile = (profileResult as Result.Success).data
                ?: return Result.Error(
                    Exception("Profile not found"),
                    "Patient profile not found"
                )
            
            // Get latest health record for vital signs
            val latestRecord = healthRecordDao.getLatestRecordForPatient(patientId)
            val vitalSigns = latestRecord?.let { record ->
                VitalSigns(
                    bloodPressure = if (record.systolicBP != null && record.diastolicBP != null) {
                        BloodPressure(record.systolicBP, record.diastolicBP)
                    } else null,
                    heartRate = record.heartRate,
                    temperature = record.temperature,
                    weight = record.weight,
                    bloodSugar = null,
                    oxygenSaturation = null,
                    respiratoryRate = null,
                    recordedAt = null,
                    notes = ""
                )
            }
            
            // Extract critical information
            val medicalInfo = EmergencyMedicalInfo(
                patientId = patientId,
                patientName = profile.personalInfo.name,
                age = profile.personalInfo.age,
                gender = profile.personalInfo.gender,
                bloodGroup = profile.healthCard.bloodGroup,
                allergies = profile.healthCard.allergies.map { it.name },
                chronicConditions = profile.healthCard.chronicConditions.map { it.name },
                currentMedications = profile.healthCard.currentMedications
                    .filter { it.isEmergencyMedication }
                    .map { "${it.name} (${it.dosage})" },
                emergencyContacts = profile.emergencyContacts,
                lastVitalSigns = vitalSigns,
                criticalNotes = buildCriticalNotes(profile, vitalSigns)
            )
            
            Result.Success(medicalInfo)
        } catch (e: Exception) {
            Result.Error(e, "Failed to get emergency medical info: ${e.message}")
        }
    }
    
    /**
     * Notifies emergency contacts
     * Requirement 4.2: Notifies emergency contacts
     */
    override suspend fun notifyEmergencyContacts(
        emergencyAlertId: String,
        patientId: String,
        location: Location
    ): Result<NotificationResult> {
        return try {
            val profileResult = healthCardService.getVillagerProfile(patientId)
            if (profileResult is Result.Error) {
                return Result.Error(
                    profileResult.exception,
                    "Failed to get patient profile"
                )
            }
            
            val profile = (profileResult as Result.Success).data
                ?: return Result.Error(Exception("Profile not found"), "Patient profile not found")
            
            val emergencyContacts = profile.emergencyContacts
            var successCount = 0
            var failCount = 0
            val notificationIds = mutableListOf<String>()
            
            for (contact in emergencyContacts) {
                try {
                    // Send FCM notification if user has the app
                    val notificationId = sendPushNotification(
                        contact.phoneNumber,
                        "Emergency Alert",
                        "${profile.personalInfo.name} has triggered an emergency SOS. Location: ${location.latitude}, ${location.longitude}"
                    )
                    notificationIds.add(notificationId)
                    successCount++
                } catch (e: Exception) {
                    failCount++
                }
            }
            
            Result.Success(
                NotificationResult(
                    totalContacts = emergencyContacts.size,
                    successfulNotifications = successCount,
                    failedNotifications = failCount,
                    notificationIds = notificationIds
                )
            )
        } catch (e: Exception) {
            Result.Error(e, "Failed to notify emergency contacts: ${e.message}")
        }
    }
    
    /**
     * Notifies nearby health workers
     * Requirement 4.2: Notifies nearby health workers
     */
    override suspend fun notifyNearbyHealthWorkers(
        emergencyAlertId: String,
        location: Location,
        radius: Double
    ): Result<List<String>> {
        return try {
            // Query Firestore for health workers in the area
            val geoPoint = GeoPoint(location.latitude, location.longitude)
            
            // Note: This is a simplified implementation
            // In production, use GeoFirestore or similar for proper geospatial queries
            val healthWorkers = firestore.collection(COLLECTION_USERS)
                .whereEqualTo("role", "health_worker")
                .whereEqualTo("isActive", true)
                .get()
                .await()
            
            val notifiedWorkers = mutableListOf<String>()
            
            for (document in healthWorkers.documents) {
                try {
                    val workerId = document.id
                    // Send notification
                    sendPushNotification(
                        workerId,
                        "Emergency Alert Nearby",
                        "Emergency alert triggered in your area. Alert ID: $emergencyAlertId"
                    )
                    notifiedWorkers.add(workerId)
                } catch (e: Exception) {
                    // Continue with other workers
                }
            }
            
            Result.Success(notifiedWorkers)
        } catch (e: Exception) {
            Result.Error(e, "Failed to notify health workers: ${e.message}")
        }
    }
    
    /**
     * Finds nearest healthcare facilities
     * Requirement 4.4: Provides directions to nearest healthcare facility
     */
    override suspend fun findNearestHealthcareFacilities(
        location: Location,
        maxResults: Int
    ): Result<List<HealthcareFacility>> {
        return try {
            // Query Firestore for healthcare facilities
            val facilities = firestore.collection(COLLECTION_FACILITIES)
                .get()
                .await()
            
            val facilitiesList = facilities.documents.mapNotNull { document ->
                try {
                    val geoPoint = document.getGeoPoint("location")
                    if (geoPoint != null) {
                        val facilityLocation = Location("").apply {
                            latitude = geoPoint.latitude
                            longitude = geoPoint.longitude
                        }
                        
                        val distance = location.distanceTo(facilityLocation) / 1000.0 // Convert to km
                        val estimatedTime = (distance / 40.0 * 60).toInt() // Assume 40 km/h average speed
                        
                        HealthcareFacility(
                            id = document.id,
                            name = document.getString("name") ?: "",
                            type = FacilityType.valueOf(
                                document.getString("type") ?: "HOSPITAL"
                            ),
                            location = facilityLocation,
                            address = document.getString("address") ?: "",
                            phoneNumber = document.getString("phoneNumber") ?: "",
                            distanceKm = distance,
                            estimatedTimeMinutes = estimatedTime,
                            hasEmergencyServices = document.getBoolean("hasEmergencyServices") ?: false,
                            hasAmbulance = document.getBoolean("hasAmbulance") ?: false,
                            specialties = (document.get("specialties") as? List<*>)
                                ?.mapNotNull { it as? String } ?: emptyList()
                        )
                    } else null
                } catch (e: Exception) {
                    null
                }
            }
            
            // Sort by distance and take top results
            val sortedFacilities = facilitiesList
                .sortedBy { it.distanceKm }
                .take(maxResults)
            
            Result.Success(sortedFacilities)
        } catch (e: Exception) {
            Result.Error(e, "Failed to find healthcare facilities: ${e.message}")
        }
    }
    
    /**
     * Gets directions to a healthcare facility
     * Requirement 4.4: Provides directions to healthcare facility
     */
    override suspend fun getDirectionsToFacility(
        fromLocation: Location,
        facilityId: String
    ): Result<DirectionsInfo> {
        return try {
            val facilityDoc = firestore.collection(COLLECTION_FACILITIES)
                .document(facilityId)
                .get()
                .await()
            
            if (!facilityDoc.exists()) {
                return Result.Error(
                    Exception("Facility not found"),
                    "Healthcare facility not found"
                )
            }
            
            val geoPoint = facilityDoc.getGeoPoint("location")
                ?: return Result.Error(
                    Exception("Location not available"),
                    "Facility location not available"
                )
            
            val facilityLocation = Location("").apply {
                latitude = geoPoint.latitude
                longitude = geoPoint.longitude
            }
            
            val distance = fromLocation.distanceTo(facilityLocation) / 1000.0
            val estimatedTime = (distance / 40.0 * 60).toInt()
            
            val directionsInfo = DirectionsInfo(
                facilityId = facilityId,
                facilityName = facilityDoc.getString("name") ?: "",
                distanceKm = distance,
                estimatedTimeMinutes = estimatedTime,
                routeDescription = "Navigate to ${facilityDoc.getString("address")}",
                mapUrl = "https://www.google.com/maps/dir/?api=1&destination=${geoPoint.latitude},${geoPoint.longitude}"
            )
            
            Result.Success(directionsInfo)
        } catch (e: Exception) {
            Result.Error(e, "Failed to get directions: ${e.message}")
        }
    }
    
    override suspend fun updateEmergencyStatus(
        emergencyAlertId: String,
        status: EmergencyStatus,
        responderId: String?
    ): Result<EmergencyAlert> {
        return try {
            val entity = emergencyAlertDao.getById(emergencyAlertId)
                ?: return Result.Error(
                    Exception("Alert not found"),
                    "Emergency alert not found"
                )
            
            val timestamp = System.currentTimeMillis()
            val updatedEntity = entity.copy(
                status = status.name,
                responderId = responderId,
                responseTime = if (status == EmergencyStatus.RESPONDED) timestamp else entity.responseTime,
                resolutionTime = if (status == EmergencyStatus.RESOLVED) timestamp else entity.resolutionTime,
                needsSync = true
            )
            
            emergencyAlertDao.update(updatedEntity)
            
            // Update Firestore
            firestore.collection(COLLECTION_EMERGENCIES)
                .document(emergencyAlertId)
                .update(
                    mapOf(
                        "status" to status.name,
                        "responderId" to responderId,
                        "responseTime" to (updatedEntity.responseTime ?: 0),
                        "resolutionTime" to (updatedEntity.resolutionTime ?: 0)
                    )
                )
                .await()
            
            Result.Success(updatedEntity.toEmergencyAlert())
        } catch (e: Exception) {
            Result.Error(e, "Failed to update emergency status: ${e.message}")
        }
    }
    
    override suspend fun getEmergencyAlert(emergencyAlertId: String): Result<EmergencyAlert?> {
        return try {
            val entity = emergencyAlertDao.getById(emergencyAlertId)
            Result.Success(entity?.toEmergencyAlert())
        } catch (e: Exception) {
            Result.Error(e, "Failed to get emergency alert: ${e.message}")
        }
    }
    
    override fun observeEmergencyAlerts(patientId: String): Flow<List<EmergencyAlert>> {
        return emergencyAlertDao.observeByPatientId(patientId)
            .map { entities -> entities.map { it.toEmergencyAlert() } }
    }
    
    override suspend fun getActiveEmergenciesInArea(
        location: Location,
        radius: Double
    ): Result<List<EmergencyAlert>> {
        return try {
            val activeAlerts = emergencyAlertDao.getActiveAlerts()
            
            val alertsInArea = activeAlerts.filter { entity ->
                // Skip if location is not available
                if (entity.latitude == null || entity.longitude == null) {
                    false
                } else {
                    val alertLocation = Location("").apply {
                        latitude = entity.latitude
                        longitude = entity.longitude
                    }
                    val distance = location.distanceTo(alertLocation) / 1000.0
                    distance <= radius
                }
            }
            
            Result.Success(alertsInArea.map { it.toEmergencyAlert() })
        } catch (e: Exception) {
            Result.Error(e, "Failed to get active emergencies: ${e.message}")
        }
    }
    
    override suspend fun cancelEmergency(
        emergencyAlertId: String,
        reason: String?
    ): Result<Unit> {
        return try {
            updateEmergencyStatus(emergencyAlertId, EmergencyStatus.CANCELLED, null)
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Error(e, "Failed to cancel emergency: ${e.message}")
        }
    }
    
    /**
     * Sends emergency data via SMS fallback
     * Requirement 4.5: SMS fallback for poor connectivity
     */
    override suspend fun sendEmergencySMS(
        emergencyAlertId: String,
        phoneNumbers: List<String>
    ): Result<SMSDeliveryStatus> {
        return try {
            val alertResult = getEmergencyAlert(emergencyAlertId)
            if (alertResult is Result.Error) {
                return Result.Error(
                    alertResult.exception,
                    "Failed to get emergency alert"
                )
            }
            
            val alert = (alertResult as Result.Success).data
                ?: return Result.Error(
                    Exception("Alert not found"),
                    "Emergency alert not found"
                )
            
            // Use SMSService to send emergency alert
            val smsResult = smsService.sendEmergencyAlert(
                emergencyAlertId = emergencyAlertId,
                medicalInfo = alert.medicalSummary,
                location = alert.location,
                phoneNumbers = phoneNumbers
            )
            
            when (smsResult) {
                is Result.Success -> {
                    val deliveryResult = smsResult.data
                    Result.Success(
                        SMSDeliveryStatus(
                            totalSent = deliveryResult.totalSent,
                            delivered = deliveryResult.delivered,
                            pending = deliveryResult.pending,
                            failed = deliveryResult.failed,
                            messageIds = deliveryResult.messageIds
                        )
                    )
                }
                is Result.Error -> {
                    Result.Error(smsResult.exception, smsResult.message)
                }
            }
        } catch (e: Exception) {
            Result.Error(e, "Failed to send emergency SMS: ${e.message}")
        }
    }
    
    override suspend fun trackEmergencyResponse(emergencyAlertId: String): Result<ResponseTracking> {
        return try {
            val entity = emergencyAlertDao.getById(emergencyAlertId)
                ?: return Result.Error(
                    Exception("Alert not found"),
                    "Emergency alert not found"
                )
            
            val responseTimeMinutes = if (entity.responseTime != null) {
                ((entity.responseTime - entity.triggeredAt) / 60000).toInt()
            } else null
            
            val tracking = ResponseTracking(
                emergencyAlertId = emergencyAlertId,
                status = EmergencyStatus.valueOf(entity.status),
                triggeredAt = entity.triggeredAt,
                respondedAt = entity.responseTime,
                resolvedAt = entity.resolutionTime,
                responseTimeMinutes = responseTimeMinutes,
                responderName = null, // Would need to fetch from user profile
                responderPhone = null
            )
            
            Result.Success(tracking)
        } catch (e: Exception) {
            Result.Error(e, "Failed to track emergency response: ${e.message}")
        }
    }
    
    override suspend fun getEmergencyHistory(
        patientId: String,
        limit: Int
    ): Result<List<EmergencyAlert>> {
        return try {
            val entities = emergencyAlertDao.getByPatientId(patientId, limit)
            Result.Success(entities.map { it.toEmergencyAlert() })
        } catch (e: Exception) {
            Result.Error(e, "Failed to get emergency history: ${e.message}")
        }
    }
    
    // Helper methods
    
    private suspend fun saveEmergencyToFirestore(alert: EmergencyAlert) {
        try {
            val data = mutableMapOf<String, Any?>(
                "alertId" to alert.alertId,
                "patientId" to alert.patientId
            )
            
            // Only add location if available
            if (alert.location != null) {
                data["location"] = GeoPoint(alert.location.latitude, alert.location.longitude)
            }
            
            data.putAll(mapOf(
                "emergencyType" to alert.emergencyType.name,
                "medicalSummary" to gson.toJson(alert.medicalSummary),
                "triggeredAt" to alert.triggeredAt,
                "status" to alert.status.name,
                "notes" to alert.notes
            ))
            
            firestore.collection(COLLECTION_EMERGENCIES)
                .document(alert.alertId)
                .set(data)
                .await()
        } catch (e: Exception) {
            // Log error but don't fail the operation
        }
    }
    
    private fun buildCriticalNotes(profile: VillagerProfile, vitalSigns: VitalSigns?): String {
        val notes = mutableListOf<String>()
        
        if (profile.healthCard.allergies.any { it.severity == AllergySeverity.LIFE_THREATENING }) {
            notes.add("CRITICAL ALLERGIES")
        }
        
        if (profile.healthCard.chronicConditions.any { it.currentStatus == ConditionStatus.CRITICAL }) {
            notes.add("CRITICAL CHRONIC CONDITIONS")
        }
        
        if (vitalSigns?.isAbnormal() == true) {
            notes.add("ABNORMAL VITAL SIGNS")
        }
        
        return notes.joinToString("; ")
    }
    
    private suspend fun sendPushNotification(
        recipientId: String,
        title: String,
        message: String
    ): String {
        // Note: FCM device-to-device messaging should be done via Cloud Functions or FCM HTTP v1 API.
        // This implementation queues the notification for server-side processing.
        val notificationId = UUID.randomUUID().toString()
        
        try {
            // Store notification request in Firestore for Cloud Function to process
            val notificationData = mapOf(
                "notificationId" to notificationId,
                "recipientId" to recipientId,
                "title" to title,
                "message" to message,
                "timestamp" to System.currentTimeMillis(),
                "status" to "pending"
            )
            
            firestore.collection("notification_queue")
                .document(notificationId)
                .set(notificationData)
                .await()
            
            android.util.Log.d("EmergencyService", 
                "Notification queued for $recipientId: $title - $message")
        } catch (e: Exception) {
            android.util.Log.e("EmergencyService", "Error queuing notification", e)
        }
        
        return notificationId
    }
    
    // Extension functions
    
    private fun EmergencyAlertEntity.toEmergencyAlert(): EmergencyAlert {
        val medicalSummary = try {
            gson.fromJson(medicalSummary, EmergencyMedicalInfo::class.java)
        } catch (e: Exception) {
            // Return empty medical summary if parsing fails
            EmergencyMedicalInfo(
                patientId = patientId,
                patientName = "",
                age = 0,
                gender = Gender.OTHER,
                bloodGroup = BloodGroup.UNKNOWN,
                allergies = emptyList(),
                chronicConditions = emptyList(),
                currentMedications = emptyList(),
                emergencyContacts = emptyList(),
                lastVitalSigns = null,
                criticalNotes = null
            )
        }
        
        // Create location only if lat/long are available
        val location = if (this@toEmergencyAlert.latitude != null && this@toEmergencyAlert.longitude != null) {
            Location("").apply {
                latitude = this@toEmergencyAlert.latitude
                longitude = this@toEmergencyAlert.longitude
                accuracy = this@toEmergencyAlert.locationAccuracy ?: 0f
            }
        } else {
            null
        }
        
        return EmergencyAlert(
            alertId = alertId,
            patientId = patientId,
            location = location,
            emergencyType = EmergencyType.valueOf(emergencyType),
            medicalSummary = medicalSummary,
            triggeredAt = triggeredAt,
            status = EmergencyStatus.valueOf(status),
            responderId = responderId,
            responseTime = responseTime,
            resolutionTime = resolutionTime,
            notes = notes
        )
    }
    
    private fun EmergencyAlert.toEntity(): EmergencyAlertEntity {
        return EmergencyAlertEntity(
            alertId = alertId,
            patientId = patientId,
            latitude = location?.latitude,
            longitude = location?.longitude,
            locationAccuracy = location?.accuracy,
            emergencyType = emergencyType.name,
            medicalSummary = gson.toJson(medicalSummary),
            triggeredAt = triggeredAt,
            status = status.name,
            responderId = responderId,
            responseTime = responseTime,
            resolutionTime = resolutionTime,
            notes = notes,
            needsSync = true,
            syncAttempts = 0,
            lastSyncAttempt = 0,
            isSynced = false
        )
    }
}
