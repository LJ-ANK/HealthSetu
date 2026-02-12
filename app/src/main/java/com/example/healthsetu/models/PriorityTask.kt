package com.example.healthsetu.models

import com.google.firebase.Timestamp

/**
 * Data model for priority tasks displayed on health worker home screen
 */
data class PriorityTask(
    val id: String = "",
    val taskType: TaskType = TaskType.HOME_VISIT,
    val patientId: String = "",
    val patientName: String = "",
    val description: String = "",
    val dueDate: Timestamp = Timestamp.now(),
    val isCompleted: Boolean = false,
    val priority: Priority = Priority.MEDIUM
)

enum class TaskType {
    HOME_VISIT,
    VACCINATION,
    FOLLOW_UP,
    SCREENING,
    MEDICINE_DELIVERY,
    OTHER
}

enum class Priority {
    LOW,
    MEDIUM,
    HIGH,
    URGENT
}
