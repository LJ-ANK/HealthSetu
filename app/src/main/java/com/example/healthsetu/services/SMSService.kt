package com.example.healthsetu.services

import android.location.Location

/**
 * Service interface for SMS operations
 * Provides SMS fallback functionality for emergency alerts when network connectivity is poor
 * 
 * Requirement 4.5: SMS fallback for poor connectivity
 */
interface SMSService {
    
    /**
     * Sends emergency alert via SMS
     * Compresses emergency data to fit SMS constraints
     * 
     * @param emergencyAlertId The ID of the emergency alert
     * @param medicalInfo Emergency medical information
     * @param location Current location
     * @param phoneNumbers List of phone numbers to send SMS to
     * @return Result containing SMS delivery status
     */
    suspend fun sendEmergencyAlert(
        emergencyAlertId: String,
        medicalInfo: EmergencyMedicalInfo,
        location: Location?,  // Nullable - location is optional
        phoneNumbers: List<String>
    ): Result<SMSDeliveryResult>
    
    /**
     * Sends location via SMS
     * Includes GPS coordinates and optional address
     * 
     * @param location Current location
     * @param phoneNumbers List of phone numbers to send SMS to
     * @param additionalInfo Optional additional information
     * @return Result containing SMS delivery status
     */
    suspend fun sendLocationSMS(
        location: Location,
        phoneNumbers: List<String>,
        additionalInfo: String? = null
    ): Result<SMSDeliveryResult>
    
    /**
     * Compresses emergency data for SMS transmission
     * Uses abbreviations and compact format to fit 160 character limit
     * 
     * @param medicalInfo Emergency medical information
     * @param location Current location
     * @param emergencyType Type of emergency
     * @return Compressed SMS message
     */
    fun compressEmergencyData(
        medicalInfo: EmergencyMedicalInfo,
        location: Location?,  // Nullable - location is optional
        emergencyType: String
    ): String
    
    /**
     * Tracks SMS delivery status
     * Monitors sent, delivered, and failed messages
     * 
     * @param messageIds List of message IDs to track
     * @return Result containing delivery tracking information
     */
    suspend fun trackSMSDelivery(messageIds: List<String>): Result<SMSTrackingInfo>
    
    /**
     * Checks if SMS permission is granted
     * 
     * @return True if SMS permission is granted
     */
    fun hasSMSPermission(): Boolean
    
    /**
     * Validates phone numbers for SMS sending
     * 
     * @param phoneNumbers List of phone numbers to validate
     * @return List of valid phone numbers
     */
    fun validatePhoneNumbers(phoneNumbers: List<String>): List<String>
}

/**
 * SMS delivery result containing detailed status information
 */
data class SMSDeliveryResult(
    val totalSent: Int,
    val delivered: Int,
    val pending: Int,
    val failed: Int,
    val messageIds: List<String>,
    val failedNumbers: List<String> = emptyList(),
    val timestamp: Long = System.currentTimeMillis()
)

/**
 * SMS tracking information for delivery confirmation
 */
data class SMSTrackingInfo(
    val messageIds: List<String>,
    val deliveryStatus: Map<String, SMSStatus>,
    val lastUpdated: Long
)

/**
 * SMS delivery status for individual messages
 */
enum class SMSStatus {
    SENT,
    DELIVERED,
    FAILED,
    PENDING
}
