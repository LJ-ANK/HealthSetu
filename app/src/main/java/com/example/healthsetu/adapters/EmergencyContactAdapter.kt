package com.example.healthsetu.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.healthsetu.R
import com.example.healthsetu.models.EmergencyContact
import com.example.healthsetu.models.Relationship
import com.google.android.material.button.MaterialButton

/**
 * Adapter for displaying emergency contacts in a RecyclerView
 * Includes call functionality for quick emergency access
 */
class EmergencyContactAdapter(
    private val onCallClick: (EmergencyContact) -> Unit
) : RecyclerView.Adapter<EmergencyContactAdapter.ContactViewHolder>() {

    private var contacts = listOf<EmergencyContact>()

    fun updateContacts(newContacts: List<EmergencyContact>) {
        contacts = newContacts
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ContactViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_emergency_contact, parent, false)
        return ContactViewHolder(view)
    }

    override fun onBindViewHolder(holder: ContactViewHolder, position: Int) {
        holder.bind(contacts[position])
    }

    override fun getItemCount(): Int = contacts.size

    inner class ContactViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val contactName: TextView = itemView.findViewById(R.id.contact_name)
        private val contactRelationship: TextView = itemView.findViewById(R.id.contact_relationship)
        private val contactPhone: TextView = itemView.findViewById(R.id.contact_phone)
        private val btnCallContact: MaterialButton = itemView.findViewById(R.id.btn_call_contact)

        fun bind(contact: EmergencyContact) {
            contactName.text = contact.name
            contactRelationship.text = formatRelationship(contact.relationship)
            contactPhone.text = contact.phoneNumber

            // Set up call button
            btnCallContact.setOnClickListener {
                onCallClick(contact)
            }

            // Set content description for accessibility
            itemView.contentDescription = "Emergency contact: ${contact.name}, " +
                    "Relationship: ${formatRelationship(contact.relationship)}, " +
                    "Phone: ${contact.phoneNumber}"
        }

        private fun formatRelationship(relationship: Relationship): String {
            return when (relationship) {
                Relationship.SPOUSE -> "Spouse"
                Relationship.PARENT -> "Parent"
                Relationship.CHILD -> "Child"
                Relationship.SIBLING -> "Sibling"
                Relationship.RELATIVE -> "Relative"
                Relationship.FRIEND -> "Friend"
                Relationship.NEIGHBOR -> "Neighbor"
                Relationship.OTHER -> "Other"
            }
        }
    }
}