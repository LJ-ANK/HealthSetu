package com.example.healthsetu.sync

import android.content.Context
import com.google.gson.Gson
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Dagger Hilt module for sync-related dependencies
 * Provides singleton instances of sync manager and related services
 */
@Module
@InstallIn(SingletonComponent::class)
object SyncModule {
    
    @Provides
    @Singleton
    fun provideConnectivityMonitor(
        @ApplicationContext context: Context
    ): ConnectivityMonitor {
        return ConnectivityMonitor(context)
    }
    
    @Provides
    @Singleton
    fun provideConflictResolver(
        gson: Gson
    ): ConflictResolver {
        return ConflictResolver(gson)
    }
    
    @Provides
    @Singleton
    fun provideSyncManager(
        syncManagerImpl: SyncManagerImpl
    ): SyncManager {
        return syncManagerImpl
    }
    
    @Provides
    @Singleton
    fun provideGson(): Gson {
        return Gson()
    }
}