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
import com.example.healthsetu.data.local.converters.HealthRecordConverters

/**
 * Room database for HealthSetu application
 * Implements offline-first architecture with encryption for sensitive health data
 * Updated to include comprehensive health record models
 */
@Database(
    entities = [
        VillagerEntity::class,
        HealthCardEntity::class,
        HealthRecordEntity::class,
        MedicalHistoryEntity::class,
        SyncQueueEntity::class,
        EmergencyAlertEntity::class,
        VaccinationRecordEntity::class
    ],
    version = 2, // Incremented version for new entities
    exportSchema = false
)
@TypeConverters(DatabaseConverters::class, HealthRecordConverters::class)
abstract class HealthSetuDatabase : RoomDatabase() {
    
    // DAOs
    abstract fun villagerDao(): VillagerDao
    abstract fun healthCardDao(): HealthCardDao
    abstract fun healthRecordDao(): HealthRecordDao
    abstract fun medicalHistoryDao(): MedicalHistoryDao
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
                MIGRATION_1_2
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
            
            try {
                // Enable foreign key constraints
                // Note: PRAGMA statements are configuration commands, not queries
                db.execSQL("PRAGMA foreign_keys=ON")
                
                // Optimize database performance
                db.execSQL("PRAGMA journal_mode=WAL")
                db.execSQL("PRAGMA synchronous=NORMAL")
                db.execSQL("PRAGMA cache_size=10000")
                db.execSQL("PRAGMA temp_store=MEMORY")
            } catch (e: Exception) {
                // Log error but don't crash - PRAGMA statements are optional optimizations
                android.util.Log.w("HealthSetuDatabase", "Failed to set PRAGMA statements: ${e.message}")
            }
        }
        
        /**
         * Create additional custom indexes for performance optimization
         */
        private fun createCustomIndexes(db: SupportSQLiteDatabase) {
            try {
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
                
                // Health records by risk level and follow-up
                db.execSQL("""
                    CREATE INDEX IF NOT EXISTS idx_health_records_risk_followup 
                    ON health_records(risk_level, follow_up_required, follow_up_date, is_deleted)
                """)
                
                // Medical history by patient and condition
                db.execSQL("""
                    CREATE INDEX IF NOT EXISTS idx_medical_history_patient_condition 
                    ON medical_history(patient_id, condition, entry_date, is_deleted)
                """)
                
                // Medical history chronic conditions
                db.execSQL("""
                    CREATE INDEX IF NOT EXISTS idx_medical_history_chronic 
                    ON medical_history(is_chronic_condition, outcome, entry_date, is_deleted)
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
                
                android.util.Log.d("HealthSetuDatabase", "Custom indexes created successfully")
            } catch (e: Exception) {
                // Log error but don't crash - indexes are performance optimizations
                android.util.Log.e("HealthSetuDatabase", "Failed to create custom indexes: ${e.message}", e)
            }
        }
    }
}

/**
 * Database migrations
 */

// Migration from version 1 to 2 - Add comprehensive health record models
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(database: SupportSQLiteDatabase) {
        // Update health_records table with new fields
        database.execSQL("""
            ALTER TABLE health_records ADD COLUMN health_worker_name TEXT NOT NULL DEFAULT ''
        """)
        
        database.execSQL("""
            ALTER TABLE health_records ADD COLUMN height REAL
        """)
        
        database.execSQL("""
            ALTER TABLE health_records ADD COLUMN respiratory_rate INTEGER
        """)
        
        database.execSQL("""
            ALTER TABLE health_records ADD COLUMN bp_measurement_method TEXT
        """)
        
        database.execSQL("""
            ALTER TABLE health_records ADD COLUMN vital_signs_notes TEXT
        """)
        
        database.execSQL("""
            ALTER TABLE health_records ADD COLUMN vital_signs_recorded_at INTEGER
        """)
        
        database.execSQL("""
            ALTER TABLE health_records ADD COLUMN prescriptions TEXT NOT NULL DEFAULT '[]'
        """)
        
        database.execSQL("""
            ALTER TABLE health_records ADD COLUMN lab_results TEXT NOT NULL DEFAULT '[]'
        """)
        
        // Make diagnosis and treatment non-nullable with default values
        database.execSQL("""
            UPDATE health_records SET diagnosis = '' WHERE diagnosis IS NULL
        """)
        
        database.execSQL("""
            UPDATE health_records SET treatment = '' WHERE treatment IS NULL
        """)
        
        database.execSQL("""
            UPDATE health_records SET visit_notes = '' WHERE visit_notes IS NULL
        """)
        
        // Create medical_history table
        database.execSQL("""
            CREATE TABLE IF NOT EXISTS medical_history (
                entryId TEXT PRIMARY KEY NOT NULL,
                patient_id TEXT NOT NULL,
                entry_date INTEGER NOT NULL,
                condition TEXT NOT NULL,
                treatment TEXT NOT NULL,
                doctor TEXT NOT NULL,
                hospital TEXT NOT NULL,
                outcome TEXT NOT NULL,
                notes TEXT NOT NULL,
                documents TEXT NOT NULL,
                is_chronic_condition INTEGER NOT NULL DEFAULT 0,
                created_at INTEGER NOT NULL,
                updated_at INTEGER NOT NULL,
                needs_sync INTEGER NOT NULL DEFAULT 0,
                last_modified INTEGER NOT NULL,
                is_deleted INTEGER NOT NULL DEFAULT 0,
                sync_version INTEGER NOT NULL DEFAULT 1,
                FOREIGN KEY(patient_id) REFERENCES villagers(id) ON DELETE CASCADE
            )
        """)
        
        // Create indexes for medical_history
        database.execSQL("""
            CREATE INDEX IF NOT EXISTS index_medical_history_patient_id ON medical_history(patient_id)
        """)
        
        database.execSQL("""
            CREATE INDEX IF NOT EXISTS index_medical_history_entry_date ON medical_history(entry_date)
        """)
        
        database.execSQL("""
            CREATE INDEX IF NOT EXISTS index_medical_history_condition ON medical_history(condition)
        """)
        
        database.execSQL("""
            CREATE INDEX IF NOT EXISTS index_medical_history_is_chronic_condition ON medical_history(is_chronic_condition)
        """)
        
        database.execSQL("""
            CREATE INDEX IF NOT EXISTS index_medical_history_outcome ON medical_history(outcome)
        """)
        
        // Add new indexes for health_records
        database.execSQL("""
            CREATE INDEX IF NOT EXISTS index_health_records_follow_up_required ON health_records(follow_up_required)
        """)
        
        database.execSQL("""
            CREATE INDEX IF NOT EXISTS index_health_records_follow_up_date ON health_records(follow_up_date)
        """)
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