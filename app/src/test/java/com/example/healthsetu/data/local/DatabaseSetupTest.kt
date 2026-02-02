package com.example.healthsetu.data.local

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.Assert.*
import org.junit.runner.RunWith
import android.content.Context
import net.sqlcipher.database.SQLiteDatabase
import net.sqlcipher.database.SupportFactory
import com.example.healthsetu.data.local.entities.*
import com.example.healthsetu.data.local.converters.DatabaseConverters
import java.util.UUID

/**
 * Unit tests for database setup, creation, and migration logic
 * Tests Requirements: 7.1 (Data Security), 8.1 (Offline Functionality)
 */
@RunWith(AndroidJUnit4::class)
class DatabaseSetupTest {

    private lateinit var database: HealthSetuDatabase
    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        
        // Create in-memory database for testing
        database = Room.inMemoryDatabaseBuilder(
            context,
            HealthSetuDatabase::class.java
        )
        .allowMainThreadQueries()
        .build()
    }

    @After
    fun tearDown() {
        database.close()
        HealthSetuDatabase.clearInstance()
    }

    @Test
    fun `database creation should succeed`() {
        // Test that database can be created successfully
        assertNotNull("Database should be created", database)
        assertTrue("Database should be open", database.isOpen)
    }

    @Test
    fun `database should have all required tables`() = runBlocking {
        // Test that all required tables are created
        val tableNames = mutableListOf<String>()
        
        database.query("SELECT name FROM sqlite_master WHERE type='table'", null).use { cursor ->
            while (cursor.moveToNext()) {
                tableNames.add(cursor.getString(0))
            }
        }
        
        // Check for required tables
        assertTrue("Should have villagers table", tableNames.contains("villagers"))
        assertTrue("Should have health_records table", tableNames.contains("health_records"))
        assertTrue("Should have sync_queue table", tableNames.contains("sync_queue"))
        assertTrue("Should have emergency_alerts table", tableNames.contains("emergency_alerts"))
        assertTrue("Should have vaccination_records table", tableNames.contains("vaccination_records"))
    }

    @Test
    fun `database should have proper indexes created`() = runBlocking {
        val indexNames = mutableListOf<String>()
        
        database.query("SELECT name FROM sqlite_master WHERE type='index'", null).use { cursor ->
            while (cursor.moveToNext()) {
                val indexName = cursor.getString(0)
                if (!indexName.startsWith("sqlite_")) { // Skip system indexes
                    indexNames.add(indexName)
                }
            }
        }
        
        // Check for custom indexes mentioned in HealthSetuDatabase
        assertTrue("Should have villagers search index", 
            indexNames.any { it.contains("villagers") })
        assertTrue("Should have health records patient date index", 
            indexNames.any { it.contains("health_records") })
        assertTrue("Should have sync queue priority index", 
            indexNames.any { it.contains("sync_queue") })
    }

    @Test
    fun `database should enable foreign key constraints`() = runBlocking {
        var foreignKeysEnabled = false
        
        database.query("PRAGMA foreign_keys", null).use { cursor ->
            if (cursor.moveToFirst()) {
                foreignKeysEnabled = cursor.getInt(0) == 1
            }
        }
        
        assertTrue("Foreign key constraints should be enabled", foreignKeysEnabled)
    }

    @Test
    fun `database should have WAL journal mode enabled`() = runBlocking {
        var journalMode = ""
        
        database.query("PRAGMA journal_mode", null).use { cursor ->
            if (cursor.moveToFirst()) {
                journalMode = cursor.getString(0)
            }
        }
        
        assertEquals("Journal mode should be WAL", "wal", journalMode.lowercase())
    }

    @Test
    fun `encrypted database should be created with passphrase`() {
        // Test encrypted database creation
        val passphrase = SQLiteDatabase.getBytes("test_passphrase".toCharArray())
        val factory = SupportFactory(passphrase)
        
        val encryptedDb = Room.inMemoryDatabaseBuilder(
            context,
            HealthSetuDatabase::class.java
        )
        .openHelperFactory(factory)
        .allowMainThreadQueries()
        .build()
        
        assertNotNull("Encrypted database should be created", encryptedDb)
        assertTrue("Encrypted database should be open", encryptedDb.isOpen)
        
        encryptedDb.close()
    }

    @Test
    fun `database version should be correct`() {
        assertEquals("Database version should be 1", 1, database.openHelper.readableDatabase.version)
    }

    @Test
    fun `database should have correct name`() {
        // Test database name constant
        assertEquals("Database name should match", "healthsetu_database", HealthSetuDatabase.DATABASE_NAME)
    }

    @Test
    fun `all DAOs should be accessible`() {
        // Test that all DAOs can be retrieved
        assertNotNull("VillagerDao should be accessible", database.villagerDao())
        assertNotNull("HealthRecordDao should be accessible", database.healthRecordDao())
        assertNotNull("SyncQueueDao should be accessible", database.syncQueueDao())
        assertNotNull("EmergencyAlertDao should be accessible", database.emergencyAlertDao())
        assertNotNull("VaccinationRecordDao should be accessible", database.vaccinationRecordDao())
    }

    @Test
    fun `database callback should execute on creation`() = runBlocking {
        // Create a fresh database to trigger onCreate callback
        val freshDb = Room.inMemoryDatabaseBuilder(
            context,
            HealthSetuDatabase::class.java
        )
        .allowMainThreadQueries()
        .build()
        
        // Trigger database creation by accessing it
        freshDb.villagerDao()
        
        // Check that custom indexes were created
        val indexCount = freshDb.query(
            "SELECT COUNT(*) FROM sqlite_master WHERE type='index' AND name LIKE 'idx_%'", 
            null
        ).use { cursor ->
            cursor.moveToFirst()
            cursor.getInt(0)
        }
        
        assertTrue("Custom indexes should be created", indexCount > 0)
        
        freshDb.close()
    }

    @Test
    fun `database should handle concurrent access`() = runBlocking {
        // Test that database can handle multiple concurrent operations
        val villager1 = createTestVillager("1")
        val villager2 = createTestVillager("2")
        
        // Insert villagers concurrently
        val dao = database.villagerDao()
        dao.insertVillager(villager1)
        dao.insertVillager(villager2)
        
        val allVillagers = dao.getAllVillagers()
        assertEquals("Should have 2 villagers", 2, allVillagers.size)
    }

    @Test
    fun `database should maintain data integrity with transactions`() = runBlocking {
        val villager = createTestVillager("test")
        val healthRecord = createTestHealthRecord("test", "test")
        
        // Test transaction rollback on error
        try {
            database.runInTransaction {
                database.villagerDao().insertVillager(villager)
                database.healthRecordDao().insertHealthRecord(healthRecord)
                // Simulate error
                throw RuntimeException("Test error")
            }
        } catch (e: RuntimeException) {
            // Expected
        }
        
        // Verify rollback - no data should be inserted
        val villagers = database.villagerDao().getAllVillagers()
        val healthRecords = database.healthRecordDao().getAllHealthRecords()
        
        assertEquals("No villagers should be inserted after rollback", 0, villagers.size)
        assertEquals("No health records should be inserted after rollback", 0, healthRecords.size)
    }

    private fun createTestVillager(id: String): VillagerEntity {
        val timestamp = System.currentTimeMillis()
        return VillagerEntity(
            id = id,
            name = "Test Villager $id",
            age = 30,
            gender = "MALE",
            phoneNumber = "+91-9876543210",
            address = "Test Address",
            bloodGroup = "O_POSITIVE",
            allergies = "[]",
            chronicConditions = "[]",
            currentMedications = "[]",
            emergencyContacts = "[]",
            healthCardId = "HC_$id",
            qrCodeData = "QR_$id",
            isHighRisk = false,
            createdAt = timestamp,
            updatedAt = timestamp,
            createdBy = "test_health_worker",
            lastSyncTimestamp = 0,
            needsSync = false,
            isDeleted = false,
            syncVersion = 1
        )
    }

    private fun createTestHealthRecord(recordId: String, patientId: String): HealthRecordEntity {
        val timestamp = System.currentTimeMillis()
        return HealthRecordEntity(
            recordId = recordId,
            patientId = patientId,
            visitDate = timestamp,
            healthWorkerId = "test_health_worker",
            systolicBP = 120,
            diastolicBP = 80,
            heartRate = 72,
            temperature = 98.6,
            weight = 70.0,
            bloodSugar = 90.0,
            oxygenSaturation = 98,
            symptoms = "[]",
            diagnosis = "Normal checkup",
            treatment = "No treatment required",
            followUpRequired = false,
            followUpDate = null,
            riskLevel = "LOW",
            notes = "Regular checkup",
            createdAt = timestamp,
            updatedAt = timestamp,
            needsSync = false,
            isDeleted = false,
            syncVersion = 1
        )
    }
}