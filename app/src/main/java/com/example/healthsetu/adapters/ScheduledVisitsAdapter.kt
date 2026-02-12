package com.example.healthsetu.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.healthsetu.R
import com.example.healthsetu.ScheduledVisit
import com.example.healthsetu.VisitPriority
import com.example.healthsetu.VisitStatus
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import java.text.SimpleDateFormat
import java.util.*

/**
 * Adapter for displaying scheduled visits in the visit scheduler
 * Provides options to edit, delete, and complete visits
 * Requirements: 2.3
 */
class ScheduledVisitsAdapter(
    private val onEditClick: (ScheduledVisit) -> Unit,
    private val onDeleteClick: (ScheduledVisit) -> Unit,
    private val onCompleteClick: (ScheduledVisit) -> Unit
) : RecyclerView.Adapter<ScheduledVisitsAdapter.ScheduledVisitViewHolder>() {

    private var visits = listOf<ScheduledVisit>()

    fun updateVisits(newVisits: List<ScheduledVisit>) {
        visits = newVisits
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ScheduledVisitViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_scheduled_visit, parent, false)
        return ScheduledVisitViewHolder(view)
    }

    override fun onBindViewHolder(holder: ScheduledVisitViewHolder, position: Int) {
        holder.bind(visits[position])
    }

    override fun getItemCount(): Int = visits.size

    inner class ScheduledVisitViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val visitCard: MaterialCardView = itemView.findViewById(R.id.visitCard)
        private val priorityIndicator: View = itemView.findViewById(R.id.priorityIndicator)
        private val visitTypeText: TextView = itemView.findViewById(R.id.visitTypeText)
        private val visitPurposeText: TextView = itemView.findViewById(R.id.visitPurposeText)
        private val visitDateTimeText: TextView = itemView.findViewById(R.id.visitDateTimeText)
        private val priorityBadge: TextView = itemView.findViewById(R.id.priorityBadge)
        private val statusBadge: TextView = itemView.findViewById(R.id.statusBadge)
        private val reminderIcon: ImageView = itemView.findViewById(R.id.reminderIcon)
        private val visitNotesText: TextView = itemView.findViewById(R.id.visitNotesText)
        private val btnEditVisit: MaterialButton = itemView.findViewById(R.id.btnEditVisit)
        private val btnDeleteVisit: MaterialButton = itemView.findViewById(R.id.btnDeleteVisit)
        private val btnCompleteVisit: MaterialButton = itemView.findViewById(R.id.btnCompleteVisit)

        fun bind(visit: ScheduledVisit) {
            // Basic visit information
            visitTypeText.text = visit.visitType
            visitPurposeText.text = visit.purpose

            // Date and time formatting
            visit.scheduledDateTime?.let { timestamp ->
                val dateFormat = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
                val timeFormat = SimpleDateFormat("hh:mm a", Locale.getDefault())
                val date = timestamp.toDate()
                
                visitDateTimeText.text = "${dateFormat.format(date)} at ${timeFormat.format(date)}"
                
                // Check if visit is overdue
                val now = System.currentTimeMillis()
                if (date.time < now && visit.status == VisitStatus.SCHEDULED) {
                    visitDateTimeText.setTextColor(
                        ContextCompat.getColor(itemView.context, R.color.accent_red)
                    )
                } else {
                    visitDateTimeText.setTextColor(
                        ContextCompat.getColor(itemView.context, R.color.text_primary)
                    )
                }
            }

            // Priority indicator and badge
            setupPriorityIndicators(visit.priority)

            // Status badge
            setupStatusBadge(visit.status)

            // Reminder indicator
            if (visit.reminderEnabled) {
                reminderIcon.visibility = View.VISIBLE
                reminderIcon.setColorFilter(
                    ContextCompat.getColor(itemView.context, R.color.health_blue)
                )
            } else {
                reminderIcon.visibility = View.GONE
            }

            // Visit notes
            if (visit.notes.isNotEmpty()) {
                visitNotesText.text = visit.notes
                visitNotesText.visibility = View.VISIBLE
            } else {
                visitNotesText.visibility = View.GONE
            }

            // Action buttons based on status
            setupActionButtons(visit)

            // Click listeners
            btnEditVisit.setOnClickListener {
                onEditClick(visit)
            }

            btnDeleteVisit.setOnClickListener {
                onDeleteClick(visit)
            }

            btnCompleteVisit.setOnClickListener {
                onCompleteClick(visit)
            }

            // Accessibility
            setupAccessibility(visit)
        }

        private fun setupPriorityIndicators(priority: VisitPriority) {
            val (color, text, visibility) = when (priority) {
                VisitPriority.URGENT -> Triple(
                    R.color.accent_red,
                    "URGENT",
                    View.VISIBLE
                )
                VisitPriority.HIGH -> Triple(
                    R.color.accent_orange,
                    "HIGH",
                    View.VISIBLE
                )
                VisitPriority.NORMAL -> Triple(
                    R.color.success_green,
                    "NORMAL",
                    View.GONE // Hide normal priority badge
                )
            }

            priorityIndicator.setBackgroundColor(
                ContextCompat.getColor(itemView.context, color)
            )

            if (visibility == View.VISIBLE) {
                priorityBadge.text = text
                priorityBadge.setBackgroundColor(
                    ContextCompat.getColor(itemView.context, color)
                )
                priorityBadge.visibility = visibility
            } else {
                priorityBadge.visibility = View.GONE
            }
        }

        private fun setupStatusBadge(status: VisitStatus) {
            val (color, text) = when (status) {
                VisitStatus.SCHEDULED -> Pair(R.color.health_blue, "Scheduled")
                VisitStatus.IN_PROGRESS -> Pair(R.color.accent_yellow, "In Progress")
                VisitStatus.COMPLETED -> Pair(R.color.success_green, "Completed")
                VisitStatus.CANCELLED -> Pair(R.color.text_secondary, "Cancelled")
                VisitStatus.MISSED -> Pair(R.color.accent_red, "Missed")
            }

            statusBadge.text = text
            statusBadge.setBackgroundColor(
                ContextCompat.getColor(itemView.context, color)
            )
        }

        private fun setupActionButtons(visit: ScheduledVisit) {
            when (visit.status) {
                VisitStatus.SCHEDULED -> {
                    btnEditVisit.visibility = View.VISIBLE
                    btnDeleteVisit.visibility = View.VISIBLE
                    btnCompleteVisit.visibility = View.VISIBLE
                    btnCompleteVisit.text = "Complete"
                }
                VisitStatus.IN_PROGRESS -> {
                    btnEditVisit.visibility = View.GONE
                    btnDeleteVisit.visibility = View.VISIBLE
                    btnCompleteVisit.visibility = View.VISIBLE
                    btnCompleteVisit.text = "Complete"
                }
                VisitStatus.COMPLETED -> {
                    btnEditVisit.visibility = View.GONE
                    btnDeleteVisit.visibility = View.VISIBLE
                    btnCompleteVisit.visibility = View.GONE
                }
                VisitStatus.CANCELLED, VisitStatus.MISSED -> {
                    btnEditVisit.visibility = View.GONE
                    btnDeleteVisit.visibility = View.VISIBLE
                    btnCompleteVisit.visibility = View.GONE
                }
            }
        }

        private fun setupAccessibility(visit: ScheduledVisit) {
            val priorityText = when (visit.priority) {
                VisitPriority.URGENT -> "Urgent priority"
                VisitPriority.HIGH -> "High priority"
                VisitPriority.NORMAL -> "Normal priority"
            }

            val statusText = when (visit.status) {
                VisitStatus.SCHEDULED -> "Scheduled"
                VisitStatus.IN_PROGRESS -> "In progress"
                VisitStatus.COMPLETED -> "Completed"
                VisitStatus.CANCELLED -> "Cancelled"
                VisitStatus.MISSED -> "Missed"
            }

            val reminderText = if (visit.reminderEnabled) {
                "Reminder enabled"
            } else {
                "No reminder"
            }

            val dateTimeText = visit.scheduledDateTime?.let { timestamp ->
                val dateFormat = SimpleDateFormat("MMMM dd, yyyy 'at' hh:mm a", Locale.getDefault())
                "scheduled for ${dateFormat.format(timestamp.toDate())}"
            } ?: "no date set"

            visitCard.contentDescription = "$priorityText visit. ${visit.visitType} for ${visit.purpose}. " +
                    "$statusText, $dateTimeText. $reminderText"

            btnEditVisit.contentDescription = "Edit ${visit.visitType} visit"
            btnDeleteVisit.contentDescription = "Delete ${visit.visitType} visit"
            btnCompleteVisit.contentDescription = "Complete ${visit.visitType} visit"
        }
    }
}