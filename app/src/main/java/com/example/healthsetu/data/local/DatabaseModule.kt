package com.example.healthsetu.data.local

import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import com.example.healthsetu.data.local.dao.*
import javax.inject.Singleton

/**
 * Hilt module for providing database dependencies
 * Configures Room database and DAOs for dependency injection
 */
@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    
    /**
     * Provides the main HealthSetu database instance
     */
    @Provides
    @Singleton
    fun provideHealthSetuDatabase(@ApplicationContext context: Context): HealthSetuDatabase {
        return HealthSetuDatabase.getDatabase(context)
    }
    
    /**
     * Provides VillagerDao
     */
    @Provides
    fun provideVillagerDao(database: HealthSetuDatabase): VillagerDao {
        return database.villagerDao()
    }
    
    /**
     * Provides HealthCardDao
     */
    @Provides
    fun provideHealthCardDao(database: HealthSetuDatabase): HealthCardDao {
        return database.healthCardDao()
    }
    
    /**
     * Provides HealthRecordDao
     */
    @Provides
    fun provideHealthRecordDao(database: HealthSetuDatabase): HealthRecordDao {
        return database.healthRecordDao()
    }
    
    /**
     * Provides SyncQueueDao
     */
    @Provides
    fun provideSyncQueueDao(database: HealthSetuDatabase): SyncQueueDao {
        return database.syncQueueDao()
    }
    
    /**
     * Provides EmergencyAlertDao
     */
    @Provides
    fun provideEmergencyAlertDao(database: HealthSetuDatabase): EmergencyAlertDao {
        return database.emergencyAlertDao()
    }
    
    /**
     * Provides VaccinationRecordDao
     */
    @Provides
    fun provideVaccinationRecordDao(database: HealthSetuDatabase): VaccinationRecordDao {
        return database.vaccinationRecordDao()
    }
    
    /**
     * Provides MedicalHistoryDao
     */
    @Provides
    fun provideMedicalHistoryDao(database: HealthSetuDatabase): MedicalHistoryDao {
        return database.medicalHistoryDao()
    }
}