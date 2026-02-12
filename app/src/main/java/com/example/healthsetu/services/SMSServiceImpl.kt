package com.example.healthsetu.services

import android.Manifest
import android.app.Activity
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.location.Location
import android.os.Build
import android.telephony.SmsManager
import androidx.core.content.ContextCompat
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeout
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

/**
 * Implementation of SMSService
 * Handles SMS sending, compression, and delivery tracking for emergency alerts
 * 
 * Requirement 4.5: SMS fallback for poor connectivity
 */
@Singleton
class SMSServiceImpl @Inject constructor(
    private val context: Context
) : SMSService {
    
    companion object {
        private const val SMS_SENT_ACTION = "com.example.healthsetu.SMS_SENT"
        private const val SMS_DELIVERED_ACTION = "com.example.healthsetu.SMS_DELIVERED"
        private const val SMS_MAX_LENGTH = 160
        private const val EMERGENCY_PREFIX = "HEALTHSETU EMRG"
        private const val TIMEOUT_MS = 30000L // 30 seconds
    }
    
    // Track SMS delivery status
    private val deliveryTracking = ConcurrentHashMap<String, SMSStatus>()
    private val deliveryChannels = ConcurrentHashMap<String, Channel<SMSStatus>>()
    
    private val sentReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val messageId = intent?.getStringExtra("messageId") ?: return
            
            when (resultCode) {
                Activity.RESULT_OK -> {
                    deliveryTracking[messageId] = SMSStatus.SENT
                    deliveryChannels[messageId]?.trySend(SMSStatus.SENT)
                }
                else -> {
                    deliveryTracking[messageId] = SMSStatus.FAILED
                    deliveryChannels[messageId]?.trySend(SMSStatus.FAILED)
                }
            }
        }
    }
    
    private val deliveredReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val messageId = intent?.getStringExtra("messageId") ?: return
            
            when (resultCode) {
                Activity.RESULT_OK -> {
                    deliveryTracking[messageId] = SMSStatus.DELIVERED
                    deliveryChannels[messageId]?.trySend(SMSStatus.DELIVERED)
                }
                else -> {
                    deliveryTracking[messageId] = SMSStatus.FAILED
                    deliveryChannels[messageId]?.trySend(SMSStatus.FAILED)
                }
            }
        }
    }
    
    init {
        // Register broadcast receivers for SMS delivery tracking
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(
                sentReceiver,
                IntentFilter(SMS_SENT_ACTION),
                Context.RECEIVER_NOT_EXPORTED
            )
            context.registerReceiver(
                deliveredReceiver,
                IntentFilter(SMS_DELIVERED_ACTION),
                Context.RECEIVER_NOT_EXPORTED
            )
        } else {
            context.registerReceiver(sentReceiver, IntentFilter(SMS_SENT_ACTION))
            context.registerReceiver(deliveredReceiver, IntentFilter(SMS_DELIVERED_ACTION))
        }
    }
    
    /**
     * Sends emergency alert via SMS
     * Requirement 4.5: SMS gateway integration for emergency alerts
     */
    override suspend fun sendEmergencyAlert(
        emergencyAlertId: String,
        medicalInfo: EmergencyMedicalInfo,
        location: Location?,  // Nullable - location is optional
        phoneNumbers: List<String>
    ): Result<SMSDeliveryResult> {
        return try {
            if (!hasSMSPermission()) {
                return Result.Error(
                    SecurityException("SMS permission not granted"),
                    "SMS permission is required for emergency alerts"
                )
            }
            
            val validNumbers = validatePhoneNumbers(phoneNumbers)
            if (validNumbers.isEmpty()) {
                return Result.Error(
                    IllegalArgumentException("No valid phone numbers"),
                    "No valid phone numbers provided"
                )
            }
            
            // Compress emergency data for SMS transmission
            val compressedMessage = compressEmergencyData(
                medicalInfo,
                location,
                "EMERGENCY"
            )
            
            val smsManager = getSmsManager()
            val messageIds = mutableListOf<String>()
            val failedNumbers = mutableListOf<String>()
            var sentCount = 0
            var deliveredCount = 0
            
            for (phoneNumber in validNumbers) {
                try {
                    val messageId = UUID.randomUUID().toString()
                    messageIds.add(messageId)
                    
                    // Initialize tracking
                    deliveryTracking[messageId] = SMSStatus.PENDING
                    deliveryChannels[messageId] = Channel(1)
                    
                    // Send SMS with delivery tracking
                    val result = sendSMSWithTracking(
                        smsManager,
                        phoneNumber,
                        compressedMessage,
                        messageId
                    )
                    
                    if (result) {
                        sentCount++
                        // Check if delivered
                        if (deliveryTracking[messageId] == SMSStatus.DELIVERED) {
                            deliveredCount++
                        }
                    } else {
                        failedNumbers.add(phoneNumber)
                    }
                } catch (e: Exception) {
                    failedNumbers.add(phoneNumber)
                }
            }
            
            val pendingCount = sentCount - deliveredCount
            val failedCount = validNumbers.size - sentCount
            
            Result.Success(
                SMSDeliveryResult(
                    totalSent = sentCount,
                    delivered = deliveredCount,
                    pending = pendingCount,
                    failed = failedCount,
                    messageIds = messageIds,
                    failedNumbers = failedNumbers
                )
            )
        } catch (e: Exception) {
            Result.Error(e, "Failed to send emergency alert: ${e.message}")
        }
    }
    
    /**
     * Sends location via SMS
     * Requirement 4.5: SMS-based location sharing
     */
    override suspend fun sendLocationSMS(
        location: Location,
        phoneNumbers: List<String>,
        additionalInfo: String?
    ): Result<SMSDeliveryResult> {
        return try {
            if (!hasSMSPermission()) {
                return Result.Error(
                    SecurityException("SMS permission not granted"),
                    "SMS permission is required"
                )
            }
            
            val validNumbers = validatePhoneNumbers(phoneNumbers)
            if (validNumbers.isEmpty()) {
                return Result.Error(
                    IllegalArgumentException("No valid phone numbers"),
                    "No valid phone numbers provided"
                )
            }
            
            // Format location message
            val locationMessage = buildLocationMessage(location, additionalInfo)
            
            val smsManager = getSmsManager()
            val messageIds = mutableListOf<String>()
            val failedNumbers = mutableListOf<String>()
            var sentCount = 0
            var deliveredCount = 0
            
            for (phoneNumber in validNumbers) {
                try {
                    val messageId = UUID.randomUUID().toString()
                    messageIds.add(messageId)
                    
                    deliveryTracking[messageId] = SMSStatus.PENDING
                    deliveryChannels[messageId] = Channel(1)
                    
                    val result = sendSMSWithTracking(
                        smsManager,
                        phoneNumber,
                        locationMessage,
                        messageId
                    )
                    
                    if (result) {
                        sentCount++
                        if (deliveryTracking[messageId] == SMSStatus.DELIVERED) {
                            deliveredCount++
                        }
                    } else {
                        failedNumbers.add(phoneNumber)
                    }
                } catch (e: Exception) {
                    failedNumbers.add(phoneNumber)
                }
            }
            
            Result.Success(
                SMSDeliveryResult(
                    totalSent = sentCount,
                    delivered = deliveredCount,
                    pending = sentCount - deliveredCount,
                    failed = validNumbers.size - sentCount,
                    messageIds = messageIds,
                    failedNumbers = failedNumbers
                )
            )
        } catch (e: Exception) {
            Result.Error(e, "Failed to send location SMS: ${e.message}")
        }
    }
    
    /**
     * Compresses emergency data for SMS transmission
     * Requirement 4.5: Emergency data compression for SMS transmission
     */
    override fun compressEmergencyData(
        medicalInfo: EmergencyMedicalInfo,
        location: Location?,  // Nullable - location is optional
        emergencyType: String
    ): String {
        val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
        val time = timeFormat.format(Date())
        
        // Build compressed message using abbreviations
        val parts = mutableListOf<String>()
        
        // Header
        parts.add("$EMERGENCY_PREFIX $emergencyType")
        
        // Patient info (abbreviated)
        parts.add("Pt:${medicalInfo.patientName.take(15)}")
        parts.add("Age:${medicalInfo.age}")
        parts.add("Sex:${medicalInfo.gender.name.first()}")
        
        // Critical medical info
        parts.add("BG:${medicalInfo.bloodGroup.name.replace("_", "")}")
        
        // Allergies (if any)
        if (medicalInfo.allergies.isNotEmpty()) {
            val allergiesStr = medicalInfo.allergies.take(2).joinToString(",") { it.take(8) }
            parts.add("Allg:$allergiesStr")
        }
        
        // Chronic conditions (if any)
        if (medicalInfo.chronicConditions.isNotEmpty()) {
            val conditionsStr = medicalInfo.chronicConditions.take(2).joinToString(",") { it.take(8) }
            parts.add("Cond:$conditionsStr")
        }
        
        // Current medications (if any)
        if (medicalInfo.currentMedications.isNotEmpty()) {
            val medsStr = medicalInfo.currentMedications.take(2).joinToString(",") { it.take(10) }
            parts.add("Meds:$medsStr")
        }
        
        // Location (GPS coordinates) - only if available
        if (location != null) {
            parts.add("Loc:${String.format("%.4f", location.latitude)},${String.format("%.4f", location.longitude)}")
            // Google Maps link (shortened)
            parts.add("Map:maps.google.com/?q=${location.latitude},${location.longitude}")
        } else {
            parts.add("Loc:UNAVAILABLE")
        }
        
        // Time
        parts.add("Time:$time")
        
        // Join parts and ensure it fits SMS limit
        var message = parts.joinToString(" | ")
        
        // If message is too long, progressively remove less critical info
        if (message.length > SMS_MAX_LENGTH * 2) {
            // Remove medications
            message = parts.filterNot { it.startsWith("Meds:") }.joinToString(" | ")
        }
        
        if (message.length > SMS_MAX_LENGTH * 2) {
            // Remove conditions
            message = parts.filterNot { it.startsWith("Cond:") || it.startsWith("Meds:") }
                .joinToString(" | ")
        }
        
        return message
    }
    
    /**
     * Tracks SMS delivery status
     * Requirement 4.5: SMS delivery confirmation tracking
     */
    override suspend fun trackSMSDelivery(messageIds: List<String>): Result<SMSTrackingInfo> {
        return try {
            val deliveryStatus = mutableMapOf<String, SMSStatus>()
            
            for (messageId in messageIds) {
                val status = deliveryTracking[messageId] ?: SMSStatus.PENDING
                deliveryStatus[messageId] = status
            }
            
            Result.Success(
                SMSTrackingInfo(
                    messageIds = messageIds,
                    deliveryStatus = deliveryStatus,
                    lastUpdated = System.currentTimeMillis()
                )
            )
        } catch (e: Exception) {
            Result.Error(e, "Failed to track SMS delivery: ${e.message}")
        }
    }
    
    override fun hasSMSPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.SEND_SMS
        ) == PackageManager.PERMISSION_GRANTED
    }
    
    override fun validatePhoneNumbers(phoneNumbers: List<String>): List<String> {
        val phoneRegex = Regex("^\\+?[1-9]\\d{1,14}$") // E.164 format
        val indianPhoneRegex = Regex("^(\\+91)?[6-9]\\d{9}$") // Indian format
        
        return phoneNumbers.filter { number ->
            val cleaned = number.replace("\\s".toRegex(), "").replace("-", "")
            phoneRegex.matches(cleaned) || indianPhoneRegex.matches(cleaned)
        }
    }
    
    // Helper methods
    
    private fun getSmsManager(): SmsManager {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(SmsManager::class.java)
        } else {
            @Suppress("DEPRECATION")
            SmsManager.getDefault()
        }
    }
    
    private suspend fun sendSMSWithTracking(
        smsManager: SmsManager,
        phoneNumber: String,
        message: String,
        messageId: String
    ): Boolean = suspendCancellableCoroutine { continuation ->
        try {
            val sentIntent = PendingIntent.getBroadcast(
                context,
                messageId.hashCode(),
                Intent(SMS_SENT_ACTION).apply {
                    putExtra("messageId", messageId)
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            
            val deliveredIntent = PendingIntent.getBroadcast(
                context,
                messageId.hashCode(),
                Intent(SMS_DELIVERED_ACTION).apply {
                    putExtra("messageId", messageId)
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            
            // Split message if needed
            val parts = smsManager.divideMessage(message)
            
            if (parts.size == 1) {
                smsManager.sendTextMessage(
                    phoneNumber,
                    null,
                    message,
                    sentIntent,
                    deliveredIntent
                )
            } else {
                val sentIntents = ArrayList<PendingIntent>()
                val deliveredIntents = ArrayList<PendingIntent>()
                
                for (i in parts.indices) {
                    sentIntents.add(sentIntent)
                    deliveredIntents.add(deliveredIntent)
                }
                
                smsManager.sendMultipartTextMessage(
                    phoneNumber,
                    null,
                    parts,
                    sentIntents,
                    deliveredIntents
                )
            }
            
            continuation.resume(true)
        } catch (e: Exception) {
            deliveryTracking[messageId] = SMSStatus.FAILED
            continuation.resume(false)
        }
    }
    
    private fun buildLocationMessage(location: Location, additionalInfo: String?): String {
        val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
        val time = timeFormat.format(Date())
        
        val parts = mutableListOf<String>()
        parts.add("$EMERGENCY_PREFIX LOC")
        parts.add("GPS:${String.format("%.6f", location.latitude)},${String.format("%.6f", location.longitude)}")
        parts.add("Acc:${location.accuracy.toInt()}m")
        parts.add("Time:$time")
        
        if (additionalInfo != null && additionalInfo.isNotEmpty()) {
            parts.add("Info:${additionalInfo.take(50)}")
        }
        
        parts.add("Map:maps.google.com/?q=${location.latitude},${location.longitude}")
        
        return parts.joinToString(" | ")
    }
    
    fun cleanup() {
        try {
            context.unregisterReceiver(sentReceiver)
            context.unregisterReceiver(deliveredReceiver)
        } catch (e: Exception) {
            // Receiver might not be registered
        }
        deliveryChannels.values.forEach { it.close() }
        deliveryChannels.clear()
        deliveryTracking.clear()
    }
}
