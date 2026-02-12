package com.example.healthsetu.models

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.ServerTimestamp
import com.google.gson.annotations.SerializedName
import java.util.UUID

/**
 * Notification model for user notifications
 */
data class Notification(
    @DocumentId
    val id: String = UUID.randomUUID().toString(),
    val userId: String = "",
    val title: String = "",
    val message: String = "",
    val type: NotificationType = NotificationType.GENERAL,
    val isRead: Boolean = false,
    @ServerTimestamp
    val createdAt: Timestamp? = null,
    val actionUrl: String? = null,
    val metadata: Map<String, String> = emptyMap()
) {
    /**
     * Validates notification data
     */
    fun validate(): ValidationResult {
        val errors = mutableListOf<String>()
        
        if (userId.isBlank()) {
            errors.add("User ID is required")
        }
        
        if (title.isBlank()) {
            errors.add("Notification title is required")
        }
        
        if (message.isBlank()) {
            errors.add("Notification message is required")
        }
        
        return ValidationResult(errors.isEmpty(), errors)
    }
}

/**
 * Notification type enum
 */
enum class NotificationType {
    @SerializedName("HEALTH_ALERT") HEALTH_ALERT,
    @SerializedName("APPOINTMENT") APPOINTMENT,
    @SerializedName("MEDICINE_REMINDER") MEDICINE_REMINDER,
    @SerializedName("VACCINATION_DUE") VACCINATION_DUE,
    @SerializedName("FOLLOW_UP") FOLLOW_UP,
    @SerializedName("GENERAL") GENERAL;
    
    companion object {
        fun getDisplayName(type: NotificationType): String {
            return when (type) {
                HEALTH_ALERT -> "Health Alert"
                APPOINTMENT -> "Appointment"
                MEDICINE_REMINDER -> "Medicine Reminder"
                VACCINATION_DUE -> "Vaccination Due"
                FOLLOW_UP -> "Follow-up Required"
                GENERAL -> "General"
            }
        }
        
        fun getIcon(type: NotificationType): Int {
            return when (type) {
                HEALTH_ALERT -> android.R.drawable.ic_dialog_alert
                APPOINTMENT -> android.R.drawable.ic_menu_my_calendar
                MEDICINE_REMINDER -> android.R.drawable.ic_menu_agenda
                VACCINATION_DUE -> android.R.drawable.ic_menu_add
                FOLLOW_UP -> android.R.drawable.ic_menu_recent_history
                GENERAL -> android.R.drawable.ic_dialog_info
            }
        }
    }
}

/**
 * Notification summary for displaying counts
 */
data class NotificationSummary(
    val totalCount: Int = 0,
    val unreadCount: Int = 0,
    val healthAlertCount: Int = 0,
    val appointmentCount: Int = 0,
    val medicineReminderCount: Int = 0
)
