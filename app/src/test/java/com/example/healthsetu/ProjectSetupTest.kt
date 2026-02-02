package com.example.healthsetu

import org.junit.Test
import org.junit.Assert.*

/**
 * Unit tests to verify project setup and configuration
 */
class ProjectSetupTest {
    
    @Test
    fun `verify build config constants are accessible`() {
        // Test that BuildConfig is properly generated
        assertNotNull("BuildConfig should be accessible", BuildConfig.APPLICATION_ID)
        assertEquals("Application ID should match", "com.example.healthsetu", BuildConfig.APPLICATION_ID)
        
        // Test that build variants are properly configured
        assertTrue("Build config should have project ID field", 
            BuildConfig::class.java.declaredFields.any { it.name == "FIREBASE_PROJECT_ID" })
        assertTrue("Build config should have logging field", 
            BuildConfig::class.java.declaredFields.any { it.name == "ENABLE_LOGGING" })
    }
    
    @Test
    fun `verify application class exists`() {
        // Test that HealthSetuApplication class can be instantiated
        val application = HealthSetuApplication()
        assertNotNull("Application class should be instantiable", application)
    }
    
    @Test
    fun `verify kotlin version compatibility`() {
        // Test that we're using a compatible Kotlin version
        val kotlinVersion = KotlinVersion.CURRENT
        assertTrue("Kotlin version should be 1.9 or higher", 
            kotlinVersion >= KotlinVersion(1, 9, 0))
    }
}