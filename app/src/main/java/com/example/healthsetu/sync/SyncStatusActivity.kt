package com.example.healthsetu.sync

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.healthsetu.R
import com.example.healthsetu.components.OfflineBannerView
import com.example.healthsetu.components.SyncStatusView
import com.google.android.material.floatingactionbutton.FloatingActionButton
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Example activity demonstrating sync status UI components integration
 * Shows how to use SyncStatusView, OfflineBannerView, and manual sync triggers
 * Requirements: 8.5
 */
@AndroidEntryPoint
class SyncStatusActivity : AppCompatActivity() {

    @Inject
    lateinit var syncStatusManager: SyncStatusManager

    @Inject
    lateinit var syncManager: SyncManager

    private lateinit var syncStatusView: SyncStatusView
    private lateinit var offlineBannerView: OfflineBannerView
    private lateinit var fabSyncTrigger: FloatingActionButton

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_sync_status_demo)

        initializeViews()
        setupSyncStatusManager()
        setupFloatingActionButton()
    }

    private fun initializeViews() {
        syncStatusView = findViewById(R.id.syncStatusView)
        offlineBannerView = findViewById(R.id.offlineBannerView)
        fabSyncTrigger = findViewById(R.id.fabSyncTrigger)
    }

    private fun setupSyncStatusManager() {
        // Initialize sync status manager with UI components
        syncStatusManager.initialize(
            activity = this,
            syncStatusView = syncStatusView,
            offlineBannerView = offlineBannerView
        )
    }

    private fun setupFloatingActionButton() {
        fabSyncTrigger.setOnClickListener {
            triggerManualSync()
        }
    }

    private fun triggerManualSync() {
        lifecycleScope.launch {
            try {
                // Show sync in progress
                fabSyncTrigger.isEnabled = false
                
                // Trigger sync
                val result = syncManager.syncAllPendingChanges()
                
                // Handle result
                if (result.success) {
                    syncStatusManager.showSyncSnackbar(
                        fabSyncTrigger,
                        getString(R.string.sync_completed)
                    )
                } else {
                    syncStatusManager.showSyncSnackbar(
                        fabSyncTrigger,
                        getString(R.string.sync_failed)
                    )
                }
            } catch (e: Exception) {
                syncStatusManager.showSyncSnackbar(
                    fabSyncTrigger,
                    "Sync failed: ${e.message}"
                )
            } finally {
                fabSyncTrigger.isEnabled = true
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        syncStatusManager.cleanup()
    }
}