package com.example.healthsetu.data.local

import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import android.content.Context
import net.sqlcipher.database.SQLiteDatabase
import net.sqlcipher.database.SupportFactory
import com.example.healthsetu.data.local.entities.*
import com.example.healthsetu.data.local.dao.*
import com.example.healthsetu.data.local.converters.DatabaseConverters

/**
 * Room database for HealthSetu application
 * Implements offline-first architecture with encryption for sensitive health data
 */
@Database(
    entities = [
        VillagerEntity::class,
        HealthCardEntity::class,
        HealthRecordEntity::class,
        SyncQueueEntity::class,
        EmergencyAlertEntity::class,
        VaccinationRecordEntity::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(DatabaseConverters::class)
abstract class HealthSetuDatabase : RoomDatabase() {
    
    // DAOs
    abstract fun villagerDao(): VillagerDao
    abstract fun healthCardDao(): HealthCardDao
    abstract fun healthRecordDao(): HealthRecordDao
    abstract fun syncQueueDao(): SyncQueueDao
    abstract fun emergencyAlertDao(): EmergencyAlertDao
    abstract fun vaccinationRecordDao(): VaccinationRecordDao
    
    companion object {
        const val DATABASE_NAME = "healthsetu_database"
        private const val DATABASE_PASSPHRASE = "healthsetu_secure_key_2024"
        
        @Volatile
        private var INSTANCE: HealthSetuDatabase? = null
        
        /**
         * Get database instance with encryption enabled
         */
        fun getDatabase(context: Context): HealthSetuDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = buildDatabase(context)
                INSTANCE = instance
                instance
            }
        }
        
        /**
         * Build encrypted database instance
         */
        private fun buildDatabase(context: Context): HealthSetuDatabase {
            // Create encrypted database using SQLCipher
            val passphrase = SQLiteDatabase.getBytes(DATABASE_PASSPHRASE.toCharArray())
            val factory = SupportFactory(passphrase)
            
            return Room.databaseBuilder(
                context.applicationContext,
                HealthSetuDatabase::class.java,
                DATABASE_NAME
            )
                .openHelperFactory(factory) // Enable encryption
                .addMigrations(*getAllMigrations()) // Add all migrations
                .addCallback(DatabaseCallback()) // Add database callback
                .fallbackToDestructiveMigration() // For development only - remove in production
                .build()
        }
        
        /**
         * Get all database migrations
         */
        private fun getAllMigrations(): Array<Migration> {
            return arrayOf(
                // Future migrations will be added here
                // MIGRATION_1_2,
                // MIGRATION_2_3,
                // etc.
            )
        }
        
        /**
         * Clear database instance (for testing)
         */
        fun clearInstance() {
            INSTANCE = null
        }
    }
    
    /**
     * Database callback for initialization and cleanup
     */
    private class DatabaseCallback : RoomDatabase.Callback() {
        
        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)
            // Database created - can add initial data here if needed
            
            // Create indexes for better performance
            createCustomIndexes(db)
        }
        
        override fun onOpen(db: SupportSQLiteDatabase) {
            super.onOpen(db)
            // Database opened - can perform maintenance tasks here
            
            // Enable foreign key constraints
            db.execSQL("PRAGMA foreign_keys=ON")
            
            // Optimize database performance
            db.execSQL("PRAGMA journal_mode=WAL")
            db.execSQL("PRAGMA synchronous=NORMAL")
            db.execSQL("PRAGMA cache_size=10000")
            db.execSQL("PRAGMA temp_store=MEMORY")
        }
        
        /**
         * Create additional custom indexes for performance optimization
         */
        private fun createCustomIndexes(db: SupportSQLiteDatabase) {
            // Composite indexes for common query patterns
            
            // Villager search optimization
            db.execSQL("""
                CREATE INDEX IF NOT EXISTS idx_villagers_search 
                ON villagers(name, phone_number, health_card_id, is_deleted)
            """)
            
            // Health records by patient and date
            db.execSQL("""
                CREATE INDEX IF NOT EXISTS idx_health_records_patient_date 
                ON health_records(patient_id, visit_date, is_deleted)
            """)
            
            // Emergency alerts by status and time
            db.execSQL("""
                CREATE INDEX IF NOT EXISTS idx_emergency_alerts_status_time 
                ON emergency_alerts(status, triggered_at)
            """)
            
            // Vaccination records by patient and due date
            db.execSQL("""
                CREATE INDEX IF NOT EXISTS idx_vaccination_patient_due 
                ON vaccination_records(patient_id, due_date, status, is_deleted)
            """)
            
            // Sync queue priority and timestamp
            db.execSQL("""
                CREATE INDEX IF NOT EXISTS idx_sync_queue_priority_time 
                ON sync_queue(priority, timestamp, retry_count)
            """)
            
            // High-risk patients index
            db.execSQL("""
                CREATE INDEX IF NOT EXISTS idx_villagers_high_risk 
                ON villagers(is_high_risk, updated_at, is_deleted)
            """)
            
            // Health records risk level index
            db.execSQL("""
                CREATE INDEX IF NOT EXISTS idx_health_records_risk 
                ON health_records(risk_level, visit_date, is_deleted)
            """)
        }
    }
}

/**
 * Future migration examples (to be implemented as needed)
 */

// Example migration from version 1 to 2
/*
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(database: SupportSQLiteDatabase) {
        // Add new column to villagers table
        database.execSQL("ALTER TABLE villagers ADD COLUMN new_field TEXT")
        
        // Create new table
        database.execSQL("""
            CREATE TABLE IF NOT EXISTS new_table (
                id TEXT PRIMARY KEY NOT NULL,
                data TEXT NOT NULL
            )
        """)
    }
}
*/

// Example migration from version 2 to 3
/*
val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(database: SupportSQLiteDatabase) {
        // Modify existing table structure
        database.execSQL("DROP INDEX IF EXISTS old_index")
        database.execSQL("CREATE INDEX new_index ON table_name(column_name)")
    }
}
*/