package com.example.healthsetu.sync

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.healthsetu.R
import com.example.healthsetu.components.OfflineBannerView
import com.example.healthsetu.components.SyncStatusView
import com.google.android.material.floatingactionbutton.FloatingActionButton
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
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
        
        try {
            // Check if dependencies are injected properly
            if (!::syncStatusManager.isInitialized) {
                android.util.Log.e("SyncStatusActivity", "SyncStatusManager not injected")
                Toast.makeText(this, "Error: Sync manager not available", Toast.LENGTH_LONG).show()
                finish()
                return
            }
            
            if (!::syncManager.isInitialized) {
                android.util.Log.e("SyncStatusActivity", "SyncManager not injected")
                Toast.makeText(this, "Error: Sync service not available", Toast.LENGTH_LONG).show()
                finish()
                return
            }
            
            setContentView(R.layout.activity_sync_status_demo)

            initializeViews()
            setupSyncStatusManager()
            setupFloatingActionButton()
            
            // Setup toolbar
            supportActionBar?.title = "Sync Status"
            supportActionBar?.setDisplayHomeAsUpEnabled(true)
        } catch (e: Exception) {
            android.util.Log.e("SyncStatusActivity", "Error in onCreate", e)
            Toast.makeText(this, "Error initializing sync status: ${e.message}", Toast.LENGTH_LONG).show()
            finish()
        }
    }

    private fun initializeViews() {
        try {
            syncStatusView = findViewById(R.id.syncStatusView)
            offlineBannerView = findViewById(R.id.offlineBannerView)
            fabSyncTrigger = findViewById(R.id.fabSyncTrigger)
            
            // Verify views are not null
            if (syncStatusView == null) {
                throw IllegalStateException("syncStatusView not found in layout")
            }
            if (offlineBannerView == null) {
                throw IllegalStateException("offlineBannerView not found in layout")
            }
            if (fabSyncTrigger == null) {
                throw IllegalStateException("fabSyncTrigger not found in layout")
            }
        } catch (e: Exception) {
            android.util.Log.e("SyncStatusActivity", "Error initializing views", e)
            throw e
        }
    }

    private fun setupSyncStatusManager() {
        try {
            // Initialize sync status manager with UI components
            syncStatusManager.initialize(
                activity = this,
                syncStatusView = syncStatusView,
                offlineBannerView = offlineBannerView
            )
        } catch (e: Exception) {
            android.util.Log.e("SyncStatusActivity", "Error setting up sync status manager", e)
            Toast.makeText(this, "Sync status manager initialization failed", Toast.LENGTH_SHORT).show()
        }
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
                
                // Add timeout to prevent indefinite waiting
                val result = withTimeoutOrNull(60000) { // 60 second timeout
                    syncManager.syncAllPendingChanges()
                }
                
                // Handle result
                if (result == null) {
                    // Timeout occurred
                    syncStatusManager.showSyncSnackbar(
                        fabSyncTrigger,
                        "Sync timeout - please try again"
                    )
                } else if (result.success) {
                    syncStatusManager.showSyncSnackbar(
                        fabSyncTrigger,
                        getString(R.string.sync_completed)
                    )
                } else {
                    // Check if offline
                    val errorMsg = result.errors.firstOrNull()?.errorMessage
                    val message = if (errorMsg?.contains("offline", ignoreCase = true) == true) {
                        "Cannot sync: device is offline"
                    } else {
                        getString(R.string.sync_failed)
                    }
                    
                    syncStatusManager.showSyncSnackbar(
                        fabSyncTrigger,
                        message
                    )
                }
            } catch (e: Exception) {
                android.util.Log.e("SyncStatusActivity", "Error during manual sync", e)
                syncStatusManager.showSyncSnackbar(
                    fabSyncTrigger,
                    "Sync failed: ${e.message ?: "Unknown error"}"
                )
            } finally {
                fabSyncTrigger.isEnabled = true
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        try {
            syncStatusManager.cleanup()
        } catch (e: Exception) {
            android.util.Log.e("SyncStatusActivity", "Error in cleanup", e)
        }
    }
    
    override fun onSupportNavigateUp(): Boolean {
        onBackPressedDispatcher.onBackPressed()
        return true
    }
}