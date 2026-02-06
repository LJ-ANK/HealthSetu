package com.example.healthsetu.components

import android.content.Context
import android.util.AttributeSet
import android.view.LayoutInflater
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.example.healthsetu.R
import com.example.healthsetu.sync.SyncStatus

/**
 * Custom view component for displaying sync status with visual indicators
 * Shows current sync state, pending operations, and connectivity status
 * Requirements: 8.5
 */
class SyncStatusView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : LinearLayout(context, attrs, defStyleAttr) {

    private val ivSyncIcon: ImageView
    private val tvSyncStatus: TextView
    private val pbSyncProgress: ProgressBar

    init {
        LayoutInflater.from(context).inflate(R.layout.view_sync_status_indicator, this, true)
        
        ivSyncIcon = findViewById(R.id.ivSyncIcon)
        tvSyncStatus = findViewById(R.id.tvSyncStatus)
        pbSyncProgress = findViewById(R.id.pbSyncProgress)
    }

    /**
     * Update the sync status display
     * @param syncStatus Current sync status information
     */
    fun updateSyncStatus(syncStatus: SyncStatus) {
        when {
            !syncStatus.isConnected -> {
                showOfflineStatus()
            }
            syncStatus.isSyncing -> {
                showSyncingStatus()
            }
            syncStatus.failedOperations > 0 -> {
                showErrorStatus(syncStatus.failedOperations)
            }
            syncStatus.pendingOperations > 0 -> {
                showPendingStatus(syncStatus.pendingOperations)
            }
            else -> {
                showSyncedStatus(syncStatus.lastSyncTimestamp)
            }
        }
    }

    /**
     * Show offline status
     */
    private fun showOfflineStatus() {
        ivSyncIcon.setImageResource(R.drawable.ic_offline)
        ivSyncIcon.setColorFilter(ContextCompat.getColor(context, R.color.accent_orange))
        tvSyncStatus.text = context.getString(R.string.sync_status_offline)
        tvSyncStatus.setTextColor(ContextCompat.getColor(context, R.color.accent_orange))
        pbSyncProgress.visibility = GONE
        ivSyncIcon.visibility = VISIBLE
    }

    /**
     * Show syncing in progress status
     */
    private fun showSyncingStatus() {
        ivSyncIcon.visibility = GONE
        pbSyncProgress.visibility = VISIBLE
        tvSyncStatus.text = context.getString(R.string.sync_status_syncing)
        tvSyncStatus.setTextColor(ContextCompat.getColor(context, R.color.health_green))
    }

    /**
     * Show error status with failed operation count
     */
    private fun showErrorStatus(failedCount: Int) {
        ivSyncIcon.setImageResource(R.drawable.ic_sync_error)
        ivSyncIcon.setColorFilter(ContextCompat.getColor(context, R.color.accent_red))
        tvSyncStatus.text = context.getString(R.string.failed_operations, failedCount)
        tvSyncStatus.setTextColor(ContextCompat.getColor(context, R.color.accent_red))
        pbSyncProgress.visibility = GONE
        ivSyncIcon.visibility = VISIBLE
    }

    /**
     * Show pending sync status with operation count
     */
    private fun showPendingStatus(pendingCount: Int) {
        ivSyncIcon.setImageResource(R.drawable.ic_sync_status)
        ivSyncIcon.setColorFilter(ContextCompat.getColor(context, R.color.accent_yellow))
        tvSyncStatus.text = context.getString(R.string.pending_operations, pendingCount)
        tvSyncStatus.setTextColor(ContextCompat.getColor(context, R.color.accent_yellow))
        pbSyncProgress.visibility = GONE
        ivSyncIcon.visibility = VISIBLE
    }

    /**
     * Show synced status with last sync time
     */
    private fun showSyncedStatus(lastSyncTimestamp: Long) {
        ivSyncIcon.setImageResource(R.drawable.ic_sync_success)
        ivSyncIcon.setColorFilter(ContextCompat.getColor(context, R.color.success_green))
        
        val syncTimeText = if (lastSyncTimestamp > 0) {
            val timeAgo = getTimeAgoString(lastSyncTimestamp)
            context.getString(R.string.last_sync, timeAgo)
        } else {
            context.getString(R.string.never_synced)
        }
        
        tvSyncStatus.text = syncTimeText
        tvSyncStatus.setTextColor(ContextCompat.getColor(context, R.color.success_green))
        pbSyncProgress.visibility = GONE
        ivSyncIcon.visibility = VISIBLE
    }

    /**
     * Get human-readable time ago string
     */
    private fun getTimeAgoString(timestamp: Long): String {
        val now = System.currentTimeMillis()
        val diff = now - timestamp
        
        return when {
            diff < 60_000 -> "Just now"
            diff < 3600_000 -> "${diff / 60_000}m ago"
            diff < 86400_000 -> "${diff / 3600_000}h ago"
            else -> "${diff / 86400_000}d ago"
        }
    }

    /**
     * Set click listener for manual sync trigger
     */
    fun setOnSyncClickListener(listener: OnClickListener?) {
        setOnClickListener(listener)
    }
}