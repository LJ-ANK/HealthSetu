package com.example.healthsetu.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.healthsetu.R
import com.example.healthsetu.models.Allergy
import com.example.healthsetu.models.AllergySeverity
import com.google.android.material.button.MaterialButton

/**
 * Adapter for displaying allergies in a RecyclerView
 * Includes accessibility features like voice playback
 */
class AllergyAdapter(
    private val onPlayClick: (Allergy) -> Unit
) : RecyclerView.Adapter<AllergyAdapter.AllergyViewHolder>() {

    private var allergies = listOf<Allergy>()

    fun updateAllergies(newAllergies: List<Allergy>) {
        allergies = newAllergies
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AllergyViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_allergy, parent, false)
        return AllergyViewHolder(view)
    }

    override fun onBindViewHolder(holder: AllergyViewHolder, position: Int) {
        holder.bind(allergies[position])
    }

    override fun getItemCount(): Int = allergies.size

    inner class AllergyViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val severityIndicator: View = itemView.findViewById(R.id.severity_indicator)
        private val allergyName: TextView = itemView.findViewById(R.id.allergy_name)
        private val allergySeverity: TextView = itemView.findViewById(R.id.allergy_severity)
        private val allergyReaction: TextView = itemView.findViewById(R.id.allergy_reaction)
        private val btnPlayAllergy: MaterialButton = itemView.findViewById(R.id.btn_play_allergy)

        fun bind(allergy: Allergy) {
            allergyName.text = allergy.name
            allergySeverity.text = allergy.severity.name.lowercase().replaceFirstChar { it.uppercase() }
            
            // Show reaction if available
            if (allergy.reaction.isNotEmpty()) {
                allergyReaction.text = allergy.reaction
                allergyReaction.visibility = View.VISIBLE
            } else {
                allergyReaction.visibility = View.GONE
            }

            // Set severity indicator color
            val severityColor = when (allergy.severity) {
                AllergySeverity.LIFE_THREATENING -> ContextCompat.getColor(itemView.context, R.color.accent_red)
                AllergySeverity.SEVERE -> ContextCompat.getColor(itemView.context, R.color.accent_orange)
                AllergySeverity.MODERATE -> ContextCompat.getColor(itemView.context, R.color.accent_yellow)
                AllergySeverity.MILD -> ContextCompat.getColor(itemView.context, R.color.success_green)
            }
            severityIndicator.setBackgroundColor(severityColor)

            // Set severity text color
            allergySeverity.setTextColor(severityColor)

            // Set up voice playback
            btnPlayAllergy.setOnClickListener {
                onPlayClick(allergy)
            }

            // Set content description for accessibility
            itemView.contentDescription = "Allergy: ${allergy.name}, Severity: ${allergy.severity.name}, Reaction: ${allergy.reaction}"
        }
    }
}