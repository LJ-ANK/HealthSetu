package com.example.healthsetu.di

import android.content.Context
import com.example.healthsetu.auth.*
import com.example.healthsetu.firebase.FirebaseManager
import com.example.healthsetu.services.*
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Hilt module for application-level dependencies
 * This module provides dependencies that have application-level scope
 */
@Module
@InstallIn(SingletonComponent::class)
object AppModule {
    
    /**
     * Provides application context
     * This can be used by other dependencies that need context
     */
    @Provides
    @Singleton
    fun provideApplicationContext(@ApplicationContext context: Context): Context {
        return context
    }
    
    /**
     * Provides authentication service implementation
     */
    @Provides
    @Singleton
    fun provideAuthenticationService(@ApplicationContext context: Context): AuthenticationService {
        return FirebaseAuthenticationService(context)
    }
    
    /**
     * Provides secure storage service for credentials and tokens
     */
    @Provides
    @Singleton
    fun provideSecureStorageService(@ApplicationContext context: Context): SecureStorageService {
        return SecureStorageService(context)
    }
    
    /**
     * Provides token refresh service for automatic token management
     */
    @Provides
    @Singleton
    fun provideTokenRefreshService(
        @ApplicationContext context: Context,
        secureStorageService: SecureStorageService
    ): TokenRefreshService {
        return TokenRefreshService(context, secureStorageService)
    }
    
    /**
     * Provides user profile service implementation
     */
    @Provides
    @Singleton
    fun provideUserProfileService(
        @ApplicationContext context: Context,
        secureStorageService: SecureStorageService
    ): UserProfileService {
        return FirebaseUserProfileService(context, secureStorageService)
    }
    
    /**
     * Provides health card service implementation
     */
    @Provides
    @Singleton
    fun provideHealthCardService(
        villagerDao: com.example.healthsetu.data.local.dao.VillagerDao,
        healthCardDao: com.example.healthsetu.data.local.dao.HealthCardDao,
        qrCodeScannerService: QRCodeScannerService
    ): HealthCardService {
        return HealthCardServiceImpl(villagerDao, healthCardDao, qrCodeScannerService)
    }
    
    /**
     * Provides QR code scanner service
     */
    @Provides
    @Singleton
    fun provideQRCodeScannerService(): QRCodeScannerService {
        return QRCodeScannerService()
    }
    
    /**
     * Provides health records service implementation
     */
    @Provides
    @Singleton
    fun provideHealthRecordsService(
        healthRecordDao: com.example.healthsetu.data.local.dao.HealthRecordDao,
        villagerDao: com.example.healthsetu.data.local.dao.VillagerDao
    ): HealthRecordsService {
        return HealthRecordsServiceImpl(healthRecordDao, villagerDao)
    }
    
    /**
     * Provides Firebase Manager singleton instance
     */
    @Provides
    @Singleton
    fun provideFirebaseManager(): FirebaseManager {
        return FirebaseManager.getInstance()
    }
    
    /**
     * Provides SMS service for emergency alerts
     * Note: SMSServiceImpl has @Inject constructor, so Hilt can create it
     */
    @Provides
    @Singleton
    fun provideSMSService(
        @ApplicationContext context: Context
    ): SMSService {
        return SMSServiceImpl(context)
    }
    
    /**
     * Provides Gson instance for JSON serialization
     */
    @Provides
    @Singleton
    fun provideGson(): com.google.gson.Gson {
        return com.google.gson.Gson()
    }
    
    /**
     * Provides Firestore instance
     */
    @Provides
    @Singleton
    fun provideFirestore(): com.google.firebase.firestore.FirebaseFirestore {
        return com.google.firebase.firestore.FirebaseFirestore.getInstance()
    }
    
    /**
     * Provides Firebase Storage instance
     */
    @Provides
    @Singleton
    fun provideFirebaseStorage(): com.google.firebase.storage.FirebaseStorage {
        return com.google.firebase.storage.FirebaseStorage.getInstance()
    }
    
    /**
     * Provides emergency service implementation
     */
    @Provides
    @Singleton
    fun provideEmergencyService(
        @ApplicationContext context: Context,
        firestore: com.google.firebase.firestore.FirebaseFirestore,
        emergencyAlertDao: com.example.healthsetu.data.local.dao.EmergencyAlertDao,
        healthCardDao: com.example.healthsetu.data.local.dao.HealthCardDao,
        healthRecordDao: com.example.healthsetu.data.local.dao.HealthRecordDao,
        healthCardService: HealthCardService,
        smsService: SMSService,
        gson: com.google.gson.Gson
    ): EmergencyService {
        return EmergencyServiceImpl(
            context,
            firestore,
            emergencyAlertDao,
            healthCardDao,
            healthRecordDao,
            healthCardService,
            smsService,
            gson
        )
    }
    
    // Additional dependencies will be added here as we implement other tasks
    // For example: Room database, repositories, etc.
}