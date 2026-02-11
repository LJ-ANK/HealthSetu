package com.example.healthsetu.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.healthsetu.R
import com.example.healthsetu.services.HealthcareFacility

/**
 * Adapter for displaying healthcare facilities in RecyclerView
 */
class HealthcareFacilityAdapter(
    private val onCallClick: (HealthcareFacility) -> Unit,
    private val onDirectionsClick: (HealthcareFacility) -> Unit
) : ListAdapter<HealthcareFacility, HealthcareFacilityAdapter.ViewHolder>(DiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_healthcare_facility, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val nameText: TextView = itemView.findViewById(R.id.facilityName)
        private val typeText: TextView = itemView.findViewById(R.id.facilityType)
        private val distanceText: TextView = itemView.findViewById(R.id.facilityDistance)
        private val addressText: TextView = itemView.findViewById(R.id.facilityAddress)
        private val servicesText: TextView = itemView.findViewById(R.id.facilityServices)
        private val callButton: Button = itemView.findViewById(R.id.callFacilityButton)
        private val directionsButton: Button = itemView.findViewById(R.id.directionsButton)

        fun bind(facility: HealthcareFacility) {
            nameText.text = facility.name
            typeText.text = facility.type.name.replace("_", " ")
            distanceText.text = String.format("%.1f km away • ~%d min", facility.distanceKm, facility.estimatedTimeMinutes)
            addressText.text = facility.address

            // Build services text
            val services = mutableListOf<String>()
            if (facility.hasEmergencyServices) services.add("Emergency")
            if (facility.hasAmbulance) services.add("Ambulance")
            if (facility.specialties.isNotEmpty()) {
                services.addAll(facility.specialties.take(2))
            }
            servicesText.text = if (services.isNotEmpty()) {
                "Services: ${services.joinToString(", ")}"
            } else {
                "General healthcare"
            }

            callButton.setOnClickListener { onCallClick(facility) }
            directionsButton.setOnClickListener { onDirectionsClick(facility) }
        }
    }

    private class DiffCallback : DiffUtil.ItemCallback<HealthcareFacility>() {
        override fun areItemsTheSame(oldItem: HealthcareFacility, newItem: HealthcareFacility): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: HealthcareFacility, newItem: HealthcareFacility): Boolean {
            return oldItem == newItem
        }
    }
}
