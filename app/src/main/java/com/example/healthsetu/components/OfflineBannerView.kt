package com.example.healthsetu.components

import android.content.Context
import android.util.AttributeSet
import android.view.LayoutInflater
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.example.healthsetu.R
import com.example.healthsetu.sync.ConnectivityStatus

/**
 * Custom view component for displaying offline mode banner
 * Shows when device is offline and provides retry functionality
 * Requirements: 8.5
 */
class OfflineBannerView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : LinearLayout(context, attrs, defStyleAttr) {

    private val tvOfflineMessage: TextView
    private val btnRetrySync: Button
    private var onRetryClickListener: (() -> Unit)? = null

    init {
        LayoutInflater.from(context).inflate(R.layout.view_offline_banner, this, true)
        
        tvOfflineMessage = findViewById(R.id.tvOfflineMessage)
        btnRetrySync = findViewById(R.id.btnRetrySync)
        
        btnRetrySync.setOnClickListener {
            onRetryClickListener?.invoke()
        }
    }

    /**
     * Update banner visibility based on connectivity status
     * @param connectivityStatus Current connectivity information
     * @param pendingOperations Number of operations waiting to sync
     */
    fun updateConnectivityStatus(connectivityStatus: ConnectivityStatus, pendingOperations: Int = 0) {
        if (!connectivityStatus.isConnected) {
            showOfflineBanner(pendingOperations)
        } else {
            hideBanner()
        }
    }

    /**
     * Show offline banner with appropriate message
     */
    private fun showOfflineBanner(pendingOperations: Int) {
        visibility = View.VISIBLE
        
        val message = if (pendingOperations > 0) {
            context.getString(R.string.offline_mode_message) + " ($pendingOperations pending)"
        } else {
            context.getString(R.string.offline_mode_message)
        }
        
        tvOfflineMessage.text = message
        
        // Animate banner appearance
        alpha = 0f
        animate()
            .alpha(1f)
            .setDuration(300)
            .start()
    }

    /**
     * Hide the offline banner
     */
    private fun hideBanner() {
        if (visibility == View.VISIBLE) {
            animate()
                .alpha(0f)
                .setDuration(300)
                .withEndAction {
                    visibility = View.GONE
                }
                .start()
        }
    }

    /**
     * Show connection restored message temporarily
     */
    fun showConnectionRestored() {
        visibility = View.VISIBLE
        
        // Change background to success color temporarily
        setBackgroundColor(ContextCompat.getColor(context, R.color.success_green))
        tvOfflineMessage.text = context.getString(R.string.connection_restored)
        btnRetrySync.visibility = View.GONE
        
        // Hide after 3 seconds
        postDelayed({
            hideBanner()
            // Reset background and button visibility
            setBackgroundColor(ContextCompat.getColor(context, R.color.accent_orange))
            btnRetrySync.visibility = View.VISIBLE
        }, 3000)
    }

    /**
     * Show sync failed message temporarily
     */
    fun showSyncFailed() {
        visibility = View.VISIBLE
        
        // Change background to error color temporarily
        setBackgroundColor(ContextCompat.getColor(context, R.color.accent_red))
        tvOfflineMessage.text = context.getString(R.string.sync_failed)
        
        // Reset to orange after 3 seconds
        postDelayed({
            setBackgroundColor(ContextCompat.getColor(context, R.color.accent_orange))
            tvOfflineMessage.text = context.getString(R.string.offline_mode_message)
        }, 3000)
    }

    /**
     * Set retry click listener
     */
    fun setOnRetryClickListener(listener: () -> Unit) {
        onRetryClickListener = listener
    }

    /**
     * Force show banner for testing
     */
    fun forceShow(message: String? = null) {
        visibility = View.VISIBLE
        tvOfflineMessage.text = message ?: context.getString(R.string.offline_mode_message)
    }

    /**
     * Force hide banner
     */
    fun forceHide() {
        visibility = View.GONE
    }
}