package com.example.healthsetu.services

import android.location.Location
import com.example.healthsetu.models.*
import kotlinx.coroutines.flow.Flow

/**
 * Service interface for emergency operations
 * Provides methods for SOS triggers, location sharing, emergency notifications,
 * and healthcare facility finding
 * 
 * Requirements: 4.1, 4.2, 4.4
 */
interface EmergencyService {
    
    /**
     * Triggers an emergency SOS alert
     * Captures current location and shares critical medical information
     * 
     * @param patientId The ID of the patient triggering the emergency
     * @param emergencyType The type of emergency (MEDICAL, CARDIAC, etc.)
     * @param additionalNotes Optional notes about the emergency
     * @return Result containing the emergency response with alert ID and status
     * 
     * Requirement 4.1: Captures GPS location and shares with emergency network
     */
    suspend fun triggerSOS(
        patientId: String,
        emergencyType: EmergencyType,
        additionalNotes: String? = null
    ): Result<EmergencyResponse>
    
    /**
     * Gets the current GPS location
     * 
     * @return Result containing the current location (can be null if unavailable)
     * 
     * Requirement 4.1: GPS location capture (optional for emergency)
     */
    suspend fun getCurrentLocation(): Result<Location?>
    
    /**
     * Shares emergency medical information with responders
     * Includes blood group, allergies, current medications, and chronic conditions
     * 
     * @param patientId The ID of the patient
     * @return Result containing the medical summary
     * 
     * Requirement 4.2: Automatically sends critical medical information
     */
    suspend fun getEmergencyMedicalInfo(patientId: String): Result<EmergencyMedicalInfo>
    
    /**
     * Notifies emergency contacts about the emergency
     * Sends SMS and push notifications to all emergency contacts
     * 
     * @param emergencyAlertId The ID of the emergency alert
     * @param patientId The ID of the patient
     * @param location The location of the emergency
     * @return Result containing notification status
     * 
     * Requirement 4.2: Notifies emergency contacts
     */
    suspend fun notifyEmergencyContacts(
        emergencyAlertId: String,
        patientId: String,
        location: Location
    ): Result<NotificationResult>
    
    /**
     * Notifies nearby health workers about the emergency
     * 
     * @param emergencyAlertId The ID of the emergency alert
     * @param location The location of the emergency
     * @param radius The search radius in kilometers (default: 10km)
     * @return Result containing list of notified health workers
     * 
     * Requirement 4.2: Notifies nearby health workers
     */
    suspend fun notifyNearbyHealthWorkers(
        emergencyAlertId: String,
        location: Location,
        radius: Double = 10.0
    ): Result<List<String>>
    
    /**
     * Finds the nearest healthcare facilities
     * Returns hospitals, PHCs, and clinics sorted by distance
     * 
     * @param location The current location
     * @param maxResults Maximum number of results to return (default: 5)
     * @return Result containing list of healthcare facilities with distances
     * 
     * Requirement 4.4: Provides directions to nearest healthcare facility
     */
    suspend fun findNearestHealthcareFacilities(
        location: Location,
        maxResults: Int = 5
    ): Result<List<HealthcareFacility>>
    
    /**
     * Gets directions to a healthcare facility
     * 
     * @param fromLocation Starting location
     * @param facilityId The ID of the healthcare facility
     * @return Result containing directions and estimated time
     * 
     * Requirement 4.4: Provides directions to healthcare facility
     */
    suspend fun getDirectionsToFacility(
        fromLocation: Location,
        facilityId: String
    ): Result<DirectionsInfo>
    
    /**
     * Updates the status of an emergency alert
     * 
     * @param emergencyAlertId The ID of the emergency alert
     * @param status The new status
     * @param responderId Optional ID of the responder
     * @return Result containing updated emergency alert
     */
    suspend fun updateEmergencyStatus(
        emergencyAlertId: String,
        status: EmergencyStatus,
        responderId: String? = null
    ): Result<EmergencyAlert>
    
    /**
     * Gets an emergency alert by ID
     * 
     * @param emergencyAlertId The ID of the emergency alert
     * @return Result containing the emergency alert
     */
    suspend fun getEmergencyAlert(emergencyAlertId: String): Result<EmergencyAlert?>
    
    /**
     * Observes emergency alerts for a patient
     * 
     * @param patientId The ID of the patient
     * @return Flow of emergency alerts
     */
    fun observeEmergencyAlerts(patientId: String): Flow<List<EmergencyAlert>>
    
    /**
     * Gets active emergency alerts in an area
     * 
     * @param location The center location
     * @param radius The search radius in kilometers
     * @return Result containing list of active emergency alerts
     */
    suspend fun getActiveEmergenciesInArea(
        location: Location,
        radius: Double
    ): Result<List<EmergencyAlert>>
    
    /**
     * Cancels an emergency alert
     * 
     * @param emergencyAlertId The ID of the emergency alert
     * @param reason Optional reason for cancellation
     * @return Result indicating success or failure
     */
    suspend fun cancelEmergency(
        emergencyAlertId: String,
        reason: String? = null
    ): Result<Unit>
    
    /**
     * Sends emergency data via SMS fallback
     * Used when network connectivity is poor
     * 
     * @param emergencyAlertId The ID of the emergency alert
     * @param phoneNumbers List of phone numbers to send SMS to
     * @return Result containing SMS delivery status
     * 
     * Requirement 4.5: SMS fallback for poor connectivity
     */
    suspend fun sendEmergencySMS(
        emergencyAlertId: String,
        phoneNumbers: List<String>
    ): Result<SMSDeliveryStatus>
    
    /**
     * Tracks emergency response time
     * 
     * @param emergencyAlertId The ID of the emergency alert
     * @return Result containing response tracking information
     */
    suspend fun trackEmergencyResponse(emergencyAlertId: String): Result<ResponseTracking>
    
    /**
     * Gets emergency history for a patient
     * 
     * @param patientId The ID of the patient
     * @param limit Maximum number of records to return
     * @return Result containing list of past emergencies
     */
    suspend fun getEmergencyHistory(
        patientId: String,
        limit: Int = 10
    ): Result<List<EmergencyAlert>>
}

/**
 * Emergency response data containing alert ID and initial status
 */
data class EmergencyResponse(
    val alertId: String,
    val status: EmergencyStatus,
    val location: Location?,  // Nullable - location is optional
    val timestamp: Long,
    val notifiedContacts: Int,
    val notifiedHealthWorkers: Int,
    val nearestFacility: HealthcareFacility?
)

/**
 * Emergency medical information for responders
 */
data class EmergencyMedicalInfo(
    val patientId: String,
    val patientName: String,
    val age: Int,
    val gender: Gender,
    val bloodGroup: BloodGroup,
    val allergies: List<String>,
    val chronicConditions: List<String>,
    val currentMedications: List<String>,
    val emergencyContacts: List<EmergencyContact>,
    val lastVitalSigns: VitalSigns?,
    val criticalNotes: String?
)

/**
 * Emergency alert data
 */
data class EmergencyAlert(
    val alertId: String,
    val patientId: String,
    val location: Location?,  // Nullable - location is optional
    val emergencyType: EmergencyType,
    val medicalSummary: EmergencyMedicalInfo,
    val triggeredAt: Long,
    val status: EmergencyStatus,
    val responderId: String?,
    val responseTime: Long?,
    val resolutionTime: Long?,
    val notes: String?
)

/**
 * Healthcare facility information
 */
data class HealthcareFacility(
    val id: String,
    val name: String,
    val type: FacilityType,
    val location: Location,
    val address: String,
    val phoneNumber: String,
    val distanceKm: Double,
    val estimatedTimeMinutes: Int,
    val hasEmergencyServices: Boolean,
    val hasAmbulance: Boolean,
    val specialties: List<String>
)

/**
 * Directions information
 */
data class DirectionsInfo(
    val facilityId: String,
    val facilityName: String,
    val distanceKm: Double,
    val estimatedTimeMinutes: Int,
    val routeDescription: String,
    val mapUrl: String?
)

/**
 * Notification result
 */
data class NotificationResult(
    val totalContacts: Int,
    val successfulNotifications: Int,
    val failedNotifications: Int,
    val notificationIds: List<String>
)

/**
 * SMS delivery status
 */
data class SMSDeliveryStatus(
    val totalSent: Int,
    val delivered: Int,
    val pending: Int,
    val failed: Int,
    val messageIds: List<String>
)

/**
 * Response tracking information
 */
data class ResponseTracking(
    val emergencyAlertId: String,
    val status: EmergencyStatus,
    val triggeredAt: Long,
    val respondedAt: Long?,
    val resolvedAt: Long?,
    val responseTimeMinutes: Int?,
    val responderName: String?,
    val responderPhone: String?
)

/**
 * Emergency types
 */
enum class EmergencyType {
    MEDICAL,
    CARDIAC,
    STROKE,
    ACCIDENT,
    BREATHING,
    UNCONSCIOUS,
    BLEEDING,
    POISONING,
    PREGNANCY,
    CHILD_EMERGENCY,
    OTHER
}

/**
 * Emergency status
 */
enum class EmergencyStatus {
    ACTIVE,
    RESPONDED,
    RESOLVED,
    CANCELLED
}

/**
 * Healthcare facility types
 */
enum class FacilityType {
    HOSPITAL,
    PRIMARY_HEALTH_CENTER,
    COMMUNITY_HEALTH_CENTER,
    CLINIC,
    DISPENSARY,
    AMBULANCE_SERVICE
}
