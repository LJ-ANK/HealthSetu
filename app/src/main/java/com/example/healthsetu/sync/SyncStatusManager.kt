package com.example.healthsetu.sync

import android.content.Context
import android.widget.Toast
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import com.example.healthsetu.R
import com.example.healthsetu.components.ConflictResolutionDialog
import com.example.healthsetu.components.OfflineBannerView
import com.example.healthsetu.components.SyncStatusView
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Manager class for coordinating sync status UI components
 * Handles sync status updates, offline notifications, and conflict resolution
 * Requirements: 8.5
 */
@Singleton
class SyncStatusManager @Inject constructor(
    private val syncManager: SyncManager,
    private val connectivityMonitor: ConnectivityMonitor
) {

    private var syncStatusView: SyncStatusView? = null
    private var offlineBannerView: OfflineBannerView? = null
    private var context: Context? = null
    private var lifecycleOwner: LifecycleOwner? = null

    /**
     * Initialize sync status monitoring for an activity
     * @param activity The activity to monitor sync status for
     * @param syncStatusView Optional sync status view to update
     * @param offlineBannerView Optional offline banner view to update
     */
    fun initialize(
        activity: FragmentActivity,
        syncStatusView: SyncStatusView? = null,
        offlineBannerView: OfflineBannerView? = null
    ) {
        this.context = activity
        this.lifecycleOwner = activity
        this.syncStatusView = syncStatusView
        this.offlineBannerView = offlineBannerView

        setupSyncStatusObserver()
        setupOfflineBannerHandling()
        setupManualSyncTrigger()
    }

    /**
     * Setup sync status observer to update UI components
     */
    private fun setupSyncStatusObserver() {
        lifecycleOwner?.lifecycleScope?.launch {
            // Combine sync status and connectivity status
            combine(
                syncManager.observeSyncStatus(),
                connectivityMonitor.observeConnectivity()
            ) { syncStatus, connectivityStatus ->
                Pair(syncStatus, connectivityStatus)
            }.collect { (syncStatus, connectivityStatus) ->
                updateSyncStatusUI(syncStatus, connectivityStatus)
            }
        }
    }

    /**
     * Setup offline banner handling
     */
    private fun setupOfflineBannerHandling() {
        offlineBannerView?.setOnRetryClickListener {
            retrySync()
        }

        lifecycleOwner?.lifecycleScope?.launch {
            connectivityMonitor.observeConnectivity().collect { connectivityStatus ->
                val syncStatus = syncManager.getSyncStatus()
                offlineBannerView?.updateConnectivityStatus(
                    connectivityStatus, 
                    syncStatus.pendingOperations
                )

                // Show connection restored message when coming back online
                if (connectivityStatus.isConnected && 
                    syncStatus.pendingOperations > 0) {
                    offlineBannerView?.showConnectionRestored()
                    
                    // Trigger automatic sync
                    lifecycleOwner?.lifecycleScope?.launch {
                        try {
                            syncManager.syncAllPendingChanges()
                        } catch (e: Exception) {
                            offlineBannerView?.showSyncFailed()
                        }
                    }
                }
            }
        }
    }

    /**
     * Setup manual sync trigger
     */
    private fun setupManualSyncTrigger() {
        syncStatusView?.setOnSyncClickListener {
            triggerManualSync()
        }
    }

    /**
     * Update sync status UI components
     */
    private fun updateSyncStatusUI(syncStatus: SyncStatus, connectivityStatus: ConnectivityStatus) {
        // Update sync status view
        syncStatusView?.updateSyncStatus(syncStatus)

        // Update offline banner
        offlineBannerView?.updateConnectivityStatus(connectivityStatus, syncStatus.pendingOperations)
    }

    /**
     * Trigger manual sync
     */
    private fun triggerManualSync() {
        val context = this.context ?: return
        
        lifecycleOwner?.lifecycleScope?.launch {
            try {
                if (!connectivityMonitor.isConnected()) {
                    showOfflineMessage()
                    return@launch
                }

                showSyncInProgress()
                val result = syncManager.syncAllPendingChanges()
                
                if (result.success) {
                    showSyncSuccess(result)
                } else {
                    showSyncError(result)
                }
            } catch (e: Exception) {
                showSyncError(null, e.message)
            }
        }
    }

    /**
     * Retry failed sync operations
     */
    private fun retrySync() {
        val context = this.context ?: return
        
        lifecycleOwner?.lifecycleScope?.launch {
            try {
                if (!connectivityMonitor.isConnected()) {
                    showOfflineMessage()
                    return@launch
                }

                val result = syncManager.retryFailedOperations()
                
                if (result.success) {
                    showSyncSuccess(result)
                } else {
                    showSyncError(result)
                }
            } catch (e: Exception) {
                showSyncError(null, e.message)
            }
        }
    }

    /**
     * Show conflict resolution dialog
     */
    fun showConflictResolution(conflicts: List<DataConflict>) {
        val activity = context as? FragmentActivity ?: return
        
        if (conflicts.isEmpty()) return
        
        // Show dialog for first conflict (handle one at a time)
        val conflict = conflicts.first()
        val dialog = ConflictResolutionDialog.newInstance(conflict)
        
        dialog.setOnResolutionSelectedListener { strategy ->
            lifecycleOwner?.lifecycleScope?.launch {
                try {
                    val resolution = syncManager.resolveConflicts(listOf(conflict))
                    if (resolution.resolvedConflicts > 0) {
                        showConflictResolved()
                        
                        // Handle remaining conflicts if any
                        val remainingConflicts = conflicts.drop(1) + resolution.manualResolutionRequired
                        if (remainingConflicts.isNotEmpty()) {
                            showConflictResolution(remainingConflicts)
                        }
                    } else {
                        showConflictResolutionFailed()
                    }
                } catch (e: Exception) {
                    showConflictResolutionFailed(e.message)
                }
            }
        }
        
        dialog.show(activity.supportFragmentManager, "conflict_resolution")
    }

    /**
     * Show offline message
     */
    private fun showOfflineMessage() {
        val context = this.context ?: return
        Toast.makeText(context, R.string.offline_mode_title, Toast.LENGTH_SHORT).show()
    }

    /**
     * Show sync in progress message
     */
    private fun showSyncInProgress() {
        val context = this.context ?: return
        Toast.makeText(context, R.string.sync_in_progress, Toast.LENGTH_SHORT).show()
    }

    /**
     * Show sync success message
     */
    private fun showSyncSuccess(result: SyncResult) {
        val context = this.context ?: return
        val message = if (result.failedOperations > 0) {
            context.getString(R.string.sync_completed_with_errors, result.failedOperations)
        } else {
            context.getString(R.string.sync_completed)
        }
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    }

    /**
     * Show sync error message
     */
    private fun showSyncError(result: SyncResult?, errorMessage: String? = null) {
        val context = this.context ?: return
        val message = errorMessage ?: context.getString(R.string.sync_failed)
        Toast.makeText(context, message, Toast.LENGTH_LONG).show()
    }

    /**
     * Show conflict resolved message
     */
    private fun showConflictResolved() {
        val context = this.context ?: return
        Toast.makeText(context, R.string.conflict_resolved, Toast.LENGTH_SHORT).show()
    }

    /**
     * Show conflict resolution failed message
     */
    private fun showConflictResolutionFailed(errorMessage: String? = null) {
        val context = this.context ?: return
        val message = errorMessage ?: context.getString(R.string.conflict_resolution_failed)
        Toast.makeText(context, message, Toast.LENGTH_LONG).show()
    }

    /**
     * Show data saved offline notification
     */
    fun showDataSavedOffline() {
        val context = this.context ?: return
        Toast.makeText(context, R.string.offline_data_saved, Toast.LENGTH_SHORT).show()
    }

    /**
     * Show snackbar with sync action
     */
    fun showSyncSnackbar(view: android.view.View, message: String) {
        Snackbar.make(view, message, Snackbar.LENGTH_LONG)
            .setAction(R.string.sync_now) {
                triggerManualSync()
            }
            .show()
    }

    /**
     * Cleanup resources
     */
    fun cleanup() {
        syncStatusView = null
        offlineBannerView = null
        context = null
        lifecycleOwner = null
    }
}