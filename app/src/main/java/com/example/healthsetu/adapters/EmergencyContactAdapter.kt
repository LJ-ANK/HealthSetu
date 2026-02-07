package com.example.healthsetu.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.healthsetu.R
import com.example.healthsetu.models.EmergencyContact

/**
 * Adapter for displaying emergency contacts in RecyclerView
 */
class EmergencyContactAdapter(
    private val onCallClick: (EmergencyContact) -> Unit,
    private val onEditClick: (EmergencyContact) -> Unit,
    private val onDeleteClick: (EmergencyContact) -> Unit
) : ListAdapter<EmergencyContact, EmergencyContactAdapter.ViewHolder>(DiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_emergency_contact, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val nameText: TextView = itemView.findViewById(R.id.contactName)
        private val relationshipText: TextView = itemView.findViewById(R.id.contactRelationship)
        private val phoneText: TextView = itemView.findViewById(R.id.contactPhone)
        private val callButton: ImageButton = itemView.findViewById(R.id.callButton)
        private val editButton: ImageButton = itemView.findViewById(R.id.editButton)
        private val deleteButton: ImageButton = itemView.findViewById(R.id.deleteButton)

        fun bind(contact: EmergencyContact) {
            nameText.text = contact.name
            relationshipText.text = contact.relationship.name.replace("_", " ")
            phoneText.text = contact.phoneNumber

            callButton.setOnClickListener { onCallClick(contact) }
            editButton.setOnClickListener { onEditClick(contact) }
            deleteButton.setOnClickListener { onDeleteClick(contact) }
        }
    }

    private class DiffCallback : DiffUtil.ItemCallback<EmergencyContact>() {
        override fun areItemsTheSame(oldItem: EmergencyContact, newItem: EmergencyContact): Boolean {
            return oldItem.phoneNumber == newItem.phoneNumber
        }

        override fun areContentsTheSame(oldItem: EmergencyContact, newItem: EmergencyContact): Boolean {
            return oldItem == newItem
        }
    }
}
