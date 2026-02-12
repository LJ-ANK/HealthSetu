package com.example.healthsetu.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.healthsetu.R
import com.example.healthsetu.models.Notification
import com.example.healthsetu.models.NotificationType
import java.text.SimpleDateFormat
import java.util.Locale

/**
 * Adapter for displaying notifications in RecyclerView
 */
class NotificationAdapter(
    private val onNotificationClick: (Notification) -> Unit
) : RecyclerView.Adapter<NotificationAdapter.NotificationViewHolder>() {

    private val notifications = mutableListOf<Notification>()

    fun updateNotifications(newNotifications: List<Notification>) {
        notifications.clear()
        notifications.addAll(newNotifications)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): NotificationViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_notification, parent, false)
        return NotificationViewHolder(view)
    }

    override fun onBindViewHolder(holder: NotificationViewHolder, position: Int) {
        holder.bind(notifications[position])
    }

    override fun getItemCount(): Int = notifications.size

    inner class NotificationViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val iconImageView: ImageView = itemView.findViewById(R.id.notificationIcon)
        private val titleTextView: TextView = itemView.findViewById(R.id.notificationTitle)
        private val messageTextView: TextView = itemView.findViewById(R.id.notificationMessage)
        private val timeTextView: TextView = itemView.findViewById(R.id.notificationTime)
        private val unreadIndicator: View = itemView.findViewById(R.id.unreadIndicator)

        fun bind(notification: Notification) {
            titleTextView.text = notification.title
            messageTextView.text = notification.message
            
            // Set icon based on notification type
            iconImageView.setImageResource(NotificationType.getIcon(notification.type))
            
            // Format timestamp
            val dateFormat = SimpleDateFormat("MMM dd, hh:mm a", Locale.getDefault())
            timeTextView.text = notification.createdAt?.toDate()?.let { dateFormat.format(it) } ?: "Just now"
            
            // Show/hide unread indicator
            unreadIndicator.visibility = if (notification.isRead) View.GONE else View.VISIBLE
            
            // Set background for unread notifications
            itemView.setBackgroundResource(
                if (notification.isRead) 
                    android.R.color.white 
                else 
                    R.color.unread_notification_bg
            )
            
            itemView.setOnClickListener {
                onNotificationClick(notification)
            }
        }
    }
}
