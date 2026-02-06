package com.example.healthsetu.sync

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test
import org.junit.Assert.*
import org.mockito.Mock
import org.mockito.MockitoAnnotations
import org.mockito.kotlin.*

/**
 * Unit tests for ConnectivityMonitor
 * Tests network connectivity detection and monitoring
 */
class ConnectivityMonitorTest {
    
    @Mock
    private lateinit var context: Context
    
    @Mock
    private lateinit var connectivityManager: ConnectivityManager
    
    @Mock
    private lateinit var network: Network
    
    @Mock
    private lateinit var networkCapabilities: NetworkCapabilities
    
    private lateinit var connectivityMonitor: ConnectivityMonitor
    
    @Before
    fun setup() {
        MockitoAnnotations.openMocks(this)
        
        whenever(context.getSystemService(Context.CONNECTIVITY_SERVICE))
            .thenReturn(connectivityManager)
        
        connectivityMonitor = ConnectivityMonitor(context)
    }
    
    @Test
    fun `getCurrentConnectivityStatus should return connected status for WiFi`() {
        // Given
        whenever(connectivityManager.activeNetwork).thenReturn(network)
        whenever(connectivityManager.getNetworkCapabilities(network)).thenReturn(networkCapabilities)
        whenever(networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET))
            .thenReturn(true)
        whenever(networkCapabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI))
            .thenReturn(true)
        whenever(connectivityManager.isActiveNetworkMetered).thenReturn(false)
        
        // When
        val status = connectivityMonitor.getCurrentConnectivityStatus()
        
        // Then
        assertTrue(status.isConnected)
        assertEquals(ConnectionType.WIFI, status.connectionType)
        assertFalse(status.isMetered)
    }
    
    @Test
    fun `getCurrentConnectivityStatus should return connected status for cellular`() {
        // Given
        whenever(connectivityManager.activeNetwork).thenReturn(network)
        whenever(connectivityManager.getNetworkCapabilities(network)).thenReturn(networkCapabilities)
        whenever(networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET))
            .thenReturn(true)
        whenever(networkCapabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR))
            .thenReturn(true)
        whenever(connectivityManager.isActiveNetworkMetered).thenReturn(true)
        
        // When
        val status = connectivityMonitor.getCurrentConnectivityStatus()
        
        // Then
        assertTrue(status.isConnected)
        assertEquals(ConnectionType.CELLULAR, status.connectionType)
        assertTrue(status.isMetered)
    }
    
    @Test
    fun `getCurrentConnectivityStatus should return disconnected status when no network`() {
        // Given
        whenever(connectivityManager.activeNetwork).thenReturn(null)
        
        // When
        val status = connectivityMonitor.getCurrentConnectivityStatus()
        
        // Then
        assertFalse(status.isConnected)
        assertEquals(ConnectionType.NONE, status.connectionType)
    }
    
    @Test
    fun `getCurrentConnectivityStatus should return ethernet connection type`() {
        // Given
        whenever(connectivityManager.activeNetwork).thenReturn(network)
        whenever(connectivityManager.getNetworkCapabilities(network)).thenReturn(networkCapabilities)
        whenever(networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET))
            .thenReturn(true)
        whenever(networkCapabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET))
            .thenReturn(true)
        whenever(connectivityManager.isActiveNetworkMetered).thenReturn(false)
        
        // When
        val status = connectivityMonitor.getCurrentConnectivityStatus()
        
        // Then
        assertTrue(status.isConnected)
        assertEquals(ConnectionType.ETHERNET, status.connectionType)
        assertFalse(status.isMetered)
    }
    
    @Test
    fun `isConnected should return true when internet capability is available`() {
        // Given
        whenever(connectivityManager.activeNetwork).thenReturn(network)
        whenever(connectivityManager.getNetworkCapabilities(network)).thenReturn(networkCapabilities)
        whenever(networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET))
            .thenReturn(true)
        
        // When
        val isConnected = connectivityMonitor.isConnected()
        
        // Then
        assertTrue(isConnected)
    }
    
    @Test
    fun `isConnected should return false when no internet capability`() {
        // Given
        whenever(connectivityManager.activeNetwork).thenReturn(network)
        whenever(connectivityManager.getNetworkCapabilities(network)).thenReturn(networkCapabilities)
        whenever(networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET))
            .thenReturn(false)
        
        // When
        val isConnected = connectivityMonitor.isConnected()
        
        // Then
        assertFalse(isConnected)
    }
    
    @Test
    fun `isMeteredConnection should return true for cellular`() {
        // Given
        whenever(connectivityManager.activeNetwork).thenReturn(network)
        whenever(connectivityManager.getNetworkCapabilities(network)).thenReturn(networkCapabilities)
        whenever(networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET))
            .thenReturn(true)
        whenever(networkCapabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR))
            .thenReturn(true)
        whenever(connectivityManager.isActiveNetworkMetered).thenReturn(true)
        
        // When
        val isMetered = connectivityMonitor.isMeteredConnection()
        
        // Then
        assertTrue(isMetered)
    }
    
    @Test
    fun `isWiFiConnected should return true for WiFi connection`() {
        // Given
        whenever(connectivityManager.activeNetwork).thenReturn(network)
        whenever(connectivityManager.getNetworkCapabilities(network)).thenReturn(networkCapabilities)
        whenever(networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET))
            .thenReturn(true)
        whenever(networkCapabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI))
            .thenReturn(true)
        
        // When
        val isWiFi = connectivityMonitor.isWiFiConnected()
        
        // Then
        assertTrue(isWiFi)
    }
    
    @Test
    fun `isWiFiConnected should return false for cellular connection`() {
        // Given
        whenever(connectivityManager.activeNetwork).thenReturn(network)
        whenever(connectivityManager.getNetworkCapabilities(network)).thenReturn(networkCapabilities)
        whenever(networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET))
            .thenReturn(true)
        whenever(networkCapabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR))
            .thenReturn(true)
        whenever(networkCapabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI))
            .thenReturn(false)
        
        // When
        val isWiFi = connectivityMonitor.isWiFiConnected()
        
        // Then
        assertFalse(isWiFi)
    }
    
    @Test
    fun `getNetworkQuality should return EXCELLENT for WiFi`() {
        // Given
        whenever(connectivityManager.activeNetwork).thenReturn(network)
        whenever(connectivityManager.getNetworkCapabilities(network)).thenReturn(networkCapabilities)
        whenever(networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET))
            .thenReturn(true)
        whenever(networkCapabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI))
            .thenReturn(true)
        
        // When
        val quality = connectivityMonitor.getNetworkQuality()
        
        // Then
        assertEquals(NetworkQuality.EXCELLENT, quality)
    }
    
    @Test
    fun `getNetworkQuality should return EXCELLENT for Ethernet`() {
        // Given
        whenever(connectivityManager.activeNetwork).thenReturn(network)
        whenever(connectivityManager.getNetworkCapabilities(network)).thenReturn(networkCapabilities)
        whenever(networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET))
            .thenReturn(true)
        whenever(networkCapabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET))
            .thenReturn(true)
        
        // When
        val quality = connectivityMonitor.getNetworkQuality()
        
        // Then
        assertEquals(NetworkQuality.EXCELLENT, quality)
    }
    
    @Test
    fun `getNetworkQuality should return GOOD for unmetered cellular`() {
        // Given
        whenever(connectivityManager.activeNetwork).thenReturn(network)
        whenever(connectivityManager.getNetworkCapabilities(network)).thenReturn(networkCapabilities)
        whenever(networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET))
            .thenReturn(true)
        whenever(networkCapabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR))
            .thenReturn(true)
        whenever(connectivityManager.isActiveNetworkMetered).thenReturn(false)
        
        // When
        val quality = connectivityMonitor.getNetworkQuality()
        
        // Then
        assertEquals(NetworkQuality.GOOD, quality)
    }
    
    @Test
    fun `getNetworkQuality should return POOR for metered cellular`() {
        // Given
        whenever(connectivityManager.activeNetwork).thenReturn(network)
        whenever(connectivityManager.getNetworkCapabilities(network)).thenReturn(networkCapabilities)
        whenever(networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET))
            .thenReturn(true)
        whenever(networkCapabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR))
            .thenReturn(true)
        whenever(connectivityManager.isActiveNetworkMetered).thenReturn(true)
        
        // When
        val quality = connectivityMonitor.getNetworkQuality()
        
        // Then
        assertEquals(NetworkQuality.POOR, quality)
    }
    
    @Test
    fun `getNetworkQuality should return NO_CONNECTION when disconnected`() {
        // Given
        whenever(connectivityManager.activeNetwork).thenReturn(null)
        
        // When
        val quality = connectivityMonitor.getNetworkQuality()
        
        // Then
        assertEquals(NetworkQuality.NO_CONNECTION, quality)
    }
}