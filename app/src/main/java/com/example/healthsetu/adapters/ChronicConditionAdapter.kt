package com.example.healthsetu.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.healthsetu.R
import com.example.healthsetu.models.ChronicCondition
import com.example.healthsetu.models.ConditionSeverity
import com.example.healthsetu.models.ConditionStatus
import com.google.android.material.button.MaterialButton
import java.text.SimpleDateFormat
import java.util.*

/**
 * Adapter for displaying chronic conditions in a RecyclerView
 * Includes accessibility features like voice playback
 */
class ChronicConditionAdapter(
    private val onPlayClick: (ChronicCondition) -> Unit
) : RecyclerView.Adapter<ChronicConditionAdapter.ConditionViewHolder>() {

    private var conditions = listOf<ChronicCondition>()

    fun updateConditions(newConditions: List<ChronicCondition>) {
        conditions = newConditions
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ConditionViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_chronic_condition, parent, false)
        return ConditionViewHolder(view)
    }

    override fun onBindViewHolder(holder: ConditionViewHolder, position: Int) {
        holder.bind(conditions[position])
    }

    override fun getItemCount(): Int = conditions.size

    inner class ConditionViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val statusIndicator: View = itemView.findViewById(R.id.status_indicator)
        private val conditionName: TextView = itemView.findViewById(R.id.condition_name)
        private val conditionSeverity: TextView = itemView.findViewById(R.id.condition_severity)
        private val conditionStatus: TextView = itemView.findViewById(R.id.condition_status)
        private val conditionDiagnosedDate: TextView = itemView.findViewById(R.id.condition_diagnosed_date)
        private val btnPlayCondition: MaterialButton = itemView.findViewById(R.id.btn_play_condition)

        fun bind(condition: ChronicCondition) {
            conditionName.text = condition.name
            conditionSeverity.text = condition.severity.name.lowercase().replaceFirstChar { it.uppercase() }
            conditionStatus.text = condition.currentStatus.name.lowercase().replaceFirstChar { it.uppercase() }

            // Format diagnosed date
            condition.diagnosedDate?.let { timestamp ->
                val dateFormat = SimpleDateFormat("MMM yyyy", Locale.getDefault())
                val date = timestamp.toDate()
                conditionDiagnosedDate.text = "Diagnosed: ${dateFormat.format(date)}"
                conditionDiagnosedDate.visibility = View.VISIBLE
            } ?: run {
                conditionDiagnosedDate.visibility = View.GONE
            }

            // Set status indicator color based on condition status
            val statusColor = when (condition.currentStatus) {
                ConditionStatus.CRITICAL -> ContextCompat.getColor(itemView.context, R.color.accent_red)
                ConditionStatus.WORSENING -> ContextCompat.getColor(itemView.context, R.color.accent_orange)
                ConditionStatus.STABLE -> ContextCompat.getColor(itemView.context, R.color.health_blue)
                ConditionStatus.IMPROVING -> ContextCompat.getColor(itemView.context, R.color.success_green)
            }
            statusIndicator.setBackgroundColor(statusColor)

            // Set severity color
            val severityColor = when (condition.severity) {
                ConditionSeverity.SEVERE -> ContextCompat.getColor(itemView.context, R.color.accent_red)
                ConditionSeverity.MODERATE -> ContextCompat.getColor(itemView.context, R.color.accent_orange)
                ConditionSeverity.MILD -> ContextCompat.getColor(itemView.context, R.color.health_blue)
            }
            conditionSeverity.setTextColor(severityColor)

            // Set status color
            conditionStatus.setTextColor(statusColor)

            // Set up voice playback
            btnPlayCondition.setOnClickListener {
                onPlayClick(condition)
            }

            // Set content description for accessibility
            val diagnosedText = condition.diagnosedDate?.let { 
                val dateFormat = SimpleDateFormat("MMMM yyyy", Locale.getDefault())
                "diagnosed in ${dateFormat.format(it.toDate())}"
            } ?: "diagnosis date unknown"
            
            itemView.contentDescription = "Chronic condition: ${condition.name}, " +
                    "Severity: ${condition.severity.name}, " +
                    "Status: ${condition.currentStatus.name}, " +
                    diagnosedText
        }
    }
}