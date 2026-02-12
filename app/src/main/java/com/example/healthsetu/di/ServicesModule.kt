package com.example.healthsetu.di

import com.example.healthsetu.services.AnalyticsService
import com.example.healthsetu.services.AnalyticsServiceImpl
import com.example.healthsetu.services.ReportGenerationService
import com.example.healthsetu.services.ReportGenerationServiceImpl
import com.example.healthsetu.services.VaccinationTrackingService
import com.example.healthsetu.services.VaccinationTrackingServiceImpl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Hilt module for service interface bindings.
 * Binds AnalyticsService, VaccinationTrackingService, and ReportGenerationService to their implementations.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class ServicesModule {

    @Binds
    @Singleton
    abstract fun bindAnalyticsService(impl: AnalyticsServiceImpl): AnalyticsService

    @Binds
    @Singleton
    abstract fun bindVaccinationTrackingService(impl: VaccinationTrackingServiceImpl): VaccinationTrackingService

    @Binds
    @Singleton
    abstract fun bindReportGenerationService(impl: ReportGenerationServiceImpl): ReportGenerationService
}
