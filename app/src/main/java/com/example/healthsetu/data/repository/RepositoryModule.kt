package com.example.healthsetu.data.repository

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Dagger Hilt module for repository dependencies
 * Provides repository implementations for dependency injection
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    
    @Binds
    @Singleton
    abstract fun bindVillagerRepository(
        villagerRepositoryImpl: VillagerRepositoryImpl
    ): VillagerRepository
    
    @Binds
    @Singleton
    abstract fun bindHealthRecordRepository(
        healthRecordRepositoryImpl: HealthRecordRepositoryImpl
    ): HealthRecordRepository
}