package com.example.healthsetu.sync

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Build
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import javax.inject.Inject
import javax.inject.Singleton

/**
 * ConnectivityMonitor for tracking network connectivity changes
 * Provides real-time connectivity status updates for automatic sync triggers
 * Requirements: 8.5
 */
@Singleton
class ConnectivityMonitor @Inject constructor(
    private val context: Context
) {
    
    private val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    
    /**
     * Observe network connectivity changes
     * @return Flow of ConnectivityStatus updates
     */
    fun observeConnectivity(): Flow<ConnectivityStatus> = callbackFlow {
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                super.onAvailable(network)
                val status = getCurrentConnectivityStatus()
                trySend(status)
            }
            
            override fun onLost(network: Network) {
                super.onLost(network)
                val status = getCurrentConnectivityStatus()
                trySend(status)
            }
            
            override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
                super.onCapabilitiesChanged(network, networkCapabilities)
                val status = getCurrentConnectivityStatus()
                trySend(status)
            }
        }
        
        // Register network callback
        val networkRequest = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()
        
        connectivityManager.registerNetworkCallback(networkRequest, callback)
        
        // Send initial status
        val initialStatus = getCurrentConnectivityStatus()
        trySend(initialStatus)
        
        awaitClose {
            connectivityManager.unregisterNetworkCallback(callback)
        }
    }.distinctUntilChanged()
    
    /**
     * Get current connectivity status
     * @return ConnectivityStatus with current network information
     */
    fun getCurrentConnectivityStatus(): ConnectivityStatus {
        val activeNetwork = connectivityManager.activeNetwork
        val networkCapabilities = activeNetwork?.let { 
            connectivityManager.getNetworkCapabilities(it) 
        }
        
        val isConnected = networkCapabilities?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
        val connectionType = getConnectionType(networkCapabilities)
        val isMetered = isConnectionMetered(networkCapabilities)
        
        return ConnectivityStatus(
            isConnected = isConnected,
            connectionType = connectionType,
            isMetered = isMetered,
            timestamp = System.currentTimeMillis()
        )
    }
    
    /**
     * Check if device is currently connected to internet
     * @return true if connected, false otherwise
     */
    fun isConnected(): Boolean {
        return getCurrentConnectivityStatus().isConnected
    }
    
    /**
     * Check if current connection is metered (cellular data)
     * @return true if metered, false otherwise
     */
    fun isMeteredConnection(): Boolean {
        return getCurrentConnectivityStatus().isMetered
    }
    
    /**
     * Check if device has WiFi connection
     * @return true if connected via WiFi, false otherwise
     */
    fun isWiFiConnected(): Boolean {
        return getCurrentConnectivityStatus().connectionType == ConnectionType.WIFI
    }
    
    /**
     * Get connection type from network capabilities
     */
    private fun getConnectionType(networkCapabilities: NetworkCapabilities?): ConnectionType {
        return when {
            networkCapabilities == null -> ConnectionType.NONE
            networkCapabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> ConnectionType.WIFI
            networkCapabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> ConnectionType.CELLULAR
            networkCapabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> ConnectionType.ETHERNET
            else -> ConnectionType.NONE
        }
    }
    
    /**
     * Check if connection is metered
     */
    private fun isConnectionMetered(networkCapabilities: NetworkCapabilities?): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            connectivityManager.isActiveNetworkMetered
        } else {
            // For older versions, assume cellular is metered
            networkCapabilities?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true
        }
    }
    
    /**
     * Check network quality for sync operations
     * @return NetworkQuality indicating connection strength
     */
    fun getNetworkQuality(): NetworkQuality {
        val status = getCurrentConnectivityStatus()
        
        return when {
            !status.isConnected -> NetworkQuality.NO_CONNECTION
            status.connectionType == ConnectionType.WIFI -> NetworkQuality.EXCELLENT
            status.connectionType == ConnectionType.ETHERNET -> NetworkQuality.EXCELLENT
            status.connectionType == ConnectionType.CELLULAR && !status.isMetered -> NetworkQuality.GOOD
            status.connectionType == ConnectionType.CELLULAR && status.isMetered -> NetworkQuality.POOR
            else -> NetworkQuality.UNKNOWN
        }
    }
}

/**
 * Network quality levels for sync optimization
 */
enum class NetworkQuality {
    NO_CONNECTION,
    POOR,      // Metered cellular
    GOOD,      // Unmetered cellular
    EXCELLENT, // WiFi or Ethernet
    UNKNOWN
}