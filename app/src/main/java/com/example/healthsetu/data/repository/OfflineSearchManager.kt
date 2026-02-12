package com.example.healthsetu.data.repository

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.example.healthsetu.data.local.entities.VillagerEntity
import com.example.healthsetu.data.local.entities.HealthRecordEntity
import javax.inject.Inject
import javax.inject.Singleton
import java.text.Normalizer
import java.util.Locale

/**
 * Offline search and filtering manager
 * Provides advanced search capabilities for cached data
 */
@Singleton
class OfflineSearchManager @Inject constructor() {
    
    /**
     * Search villagers with fuzzy matching and multiple criteria
     */
    suspend fun searchVillagers(
        villagers: List<VillagerEntity>,
        query: String,
        searchCriteria: VillagerSearchCriteria = VillagerSearchCriteria()
    ): List<VillagerEntity> = withContext(Dispatchers.Default) {
        
        if (query.isBlank() && !searchCriteria.hasFilters()) {
            return@withContext villagers
        }
        
        val normalizedQuery = normalizeSearchText(query)
        
        villagers.filter { villager ->
            val matchesQuery = if (query.isBlank()) true else {
                val searchableText = buildVillagerSearchText(villager)
                fuzzyMatch(searchableText, normalizedQuery) || exactMatch(searchableText, normalizedQuery)
            }
            
            val matchesCriteria = matchesSearchCriteria(villager, searchCriteria)
            
            matchesQuery && matchesCriteria
        }.sortedWith(
            compareByDescending<VillagerEntity> { villager ->
                if (query.isBlank()) 0 else calculateRelevanceScore(villager, normalizedQuery)
            }.thenBy { it.name }
        )
    }
    
    /**
     * Search health records with medical-specific criteria
     */
    suspend fun searchHealthRecords(
        records: List<HealthRecordEntity>,
        query: String,
        searchCriteria: HealthRecordSearchCriteria = HealthRecordSearchCriteria()
    ): List<HealthRecordEntity> = withContext(Dispatchers.Default) {
        
        if (query.isBlank() && !searchCriteria.hasFilters()) {
            return@withContext records
        }
        
        val normalizedQuery = normalizeSearchText(query)
        
        records.filter { record ->
            val matchesQuery = if (query.isBlank()) true else {
                val searchableText = buildHealthRecordSearchText(record)
                fuzzyMatch(searchableText, normalizedQuery) || exactMatch(searchableText, normalizedQuery)
            }
            
            val matchesCriteria = matchesSearchCriteria(record, searchCriteria)
            
            matchesQuery && matchesCriteria
        }.sortedWith(
            compareByDescending<HealthRecordEntity> { record ->
                if (query.isBlank()) 0 else calculateHealthRecordRelevanceScore(record, normalizedQuery)
            }.thenByDescending { it.visitDate }
        )
    }
    
    /**
     * Filter villagers by multiple criteria
     */
    suspend fun filterVillagers(
        villagers: List<VillagerEntity>,
        filters: VillagerFilters
    ): List<VillagerEntity> = withContext(Dispatchers.Default) {
        
        villagers.filter { villager ->
            filters.ageRange?.let { (minAge, maxAge) ->
                if (villager.age !in minAge..maxAge) return@filter false
            }
            
            filters.gender?.let { gender ->
                if (villager.gender != gender) return@filter false
            }
            
            filters.village?.let { village ->
                if (!villager.village.equals(village, ignoreCase = true)) return@filter false
            }
            
            filters.district?.let { district ->
                if (!villager.district.equals(district, ignoreCase = true)) return@filter false
            }
            
            filters.isHighRisk?.let { isHighRisk ->
                if (villager.isHighRisk != isHighRisk) return@filter false
            }
            
            filters.createdBy?.let { createdBy ->
                if (villager.createdBy != createdBy) return@filter false
            }
            
            filters.dateRange?.let { (startDate, endDate) ->
                if (villager.createdAt !in startDate..endDate) return@filter false
            }
            
            true
        }
    }
    
    /**
     * Filter health records by medical criteria
     */
    suspend fun filterHealthRecords(
        records: List<HealthRecordEntity>,
        filters: HealthRecordFilters
    ): List<HealthRecordEntity> = withContext(Dispatchers.Default) {
        
        records.filter { record ->
            filters.riskLevels?.let { riskLevels ->
                if (record.riskLevel !in riskLevels) return@filter false
            }
            
            filters.symptoms?.let { symptoms ->
                if (!symptoms.any { symptom -> 
                    record.symptoms.contains(symptom, ignoreCase = true) 
                }) return@filter false
            }
            
            filters.dateRange?.let { (startDate, endDate) ->
                if (record.visitDate !in startDate..endDate) return@filter false
            }
            
            filters.followUpRequired?.let { required ->
                if (record.followUpRequired != required) return@filter false
            }
            
            filters.healthWorkerId?.let { workerId ->
                if (record.healthWorkerId != workerId) return@filter false
            }
            
            filters.vitalSignsRange?.let { vitalsRange ->
                if (!matchesVitalSignsRange(record, vitalsRange)) return@filter false
            }
            
            true
        }
    }
    
    /**
     * Normalize text for search (remove accents, lowercase, etc.)
     */
    private fun normalizeSearchText(text: String): String {
        return Normalizer.normalize(text, Normalizer.Form.NFD)
            .replace("\\p{InCombiningDiacriticalMarks}+".toRegex(), "")
            .lowercase(Locale.getDefault())
            .trim()
    }
    
    /**
     * Build searchable text from villager data
     */
    private fun buildVillagerSearchText(villager: VillagerEntity): String {
        return listOf(
            villager.name,
            villager.phoneNumber,
            villager.healthCardId,
            villager.village,
            villager.district,
            villager.address
        ).joinToString(" ").lowercase()
    }
    
    /**
     * Build searchable text from health record data
     */
    private fun buildHealthRecordSearchText(record: HealthRecordEntity): String {
        return listOf(
            record.diagnosis,
            record.treatment,
            record.symptoms,
            record.visitNotes,
            record.healthWorkerName
        ).joinToString(" ").lowercase()
    }
    
    /**
     * Fuzzy matching for search queries
     */
    private fun fuzzyMatch(text: String, query: String): Boolean {
        val words = query.split("\\s+".toRegex())
        return words.all { word ->
            text.contains(word) || 
            levenshteinDistance(text, word) <= maxOf(1, word.length / 3)
        }
    }
    
    /**
     * Exact matching for search queries
     */
    private fun exactMatch(text: String, query: String): Boolean {
        return text.contains(query)
    }
    
    /**
     * Calculate Levenshtein distance for fuzzy matching
     */
    private fun levenshteinDistance(s1: String, s2: String): Int {
        val len1 = s1.length
        val len2 = s2.length
        
        val dp = Array(len1 + 1) { IntArray(len2 + 1) }
        
        for (i in 0..len1) dp[i][0] = i
        for (j in 0..len2) dp[0][j] = j
        
        for (i in 1..len1) {
            for (j in 1..len2) {
                val cost = if (s1[i - 1] == s2[j - 1]) 0 else 1
                dp[i][j] = minOf(
                    dp[i - 1][j] + 1,      // deletion
                    dp[i][j - 1] + 1,      // insertion
                    dp[i - 1][j - 1] + cost // substitution
                )
            }
        }
        
        return dp[len1][len2]
    }
    
    /**
     * Calculate relevance score for villager search results
     */
    private fun calculateRelevanceScore(villager: VillagerEntity, query: String): Int {
        var score = 0
        
        // Exact name match gets highest score
        if (villager.name.lowercase().contains(query)) score += 100
        
        // Phone number match
        if (villager.phoneNumber.contains(query)) score += 80
        
        // Health card ID match
        if (villager.healthCardId.lowercase().contains(query)) score += 70
        
        // Location matches
        if (villager.village.lowercase().contains(query)) score += 50
        if (villager.district.lowercase().contains(query)) score += 40
        
        // High-risk patients get priority
        if (villager.isHighRisk) score += 20
        
        return score
    }
    
    /**
     * Calculate relevance score for health record search results
     */
    private fun calculateHealthRecordRelevanceScore(record: HealthRecordEntity, query: String): Int {
        var score = 0
        
        // Diagnosis match gets highest score
        if (record.diagnosis.lowercase().contains(query)) score += 100
        
        // Symptom match
        if (record.symptoms.lowercase().contains(query)) score += 80
        
        // Treatment match
        if (record.treatment.lowercase().contains(query)) score += 70
        
        // Visit notes match
        if (record.visitNotes.lowercase().contains(query)) score += 50
        
        // Risk level priority
        when (record.riskLevel) {
            "CRITICAL" -> score += 40
            "HIGH" -> score += 30
            "MEDIUM" -> score += 20
            else -> score += 10
        }
        
        return score
    }
    
    /**
     * Check if villager matches search criteria
     */
    private fun matchesSearchCriteria(villager: VillagerEntity, criteria: VillagerSearchCriteria): Boolean {
        criteria.ageRange?.let { (minAge, maxAge) ->
            if (villager.age !in minAge..maxAge) return false
        }
        
        criteria.gender?.let { gender ->
            if (villager.gender != gender) return false
        }
        
        criteria.isHighRisk?.let { isHighRisk ->
            if (villager.isHighRisk != isHighRisk) return false
        }
        
        return true
    }
    
    /**
     * Check if health record matches search criteria
     */
    private fun matchesSearchCriteria(record: HealthRecordEntity, criteria: HealthRecordSearchCriteria): Boolean {
        criteria.riskLevel?.let { riskLevel ->
            if (record.riskLevel != riskLevel) return false
        }
        
        criteria.followUpRequired?.let { required ->
            if (record.followUpRequired != required) return false
        }
        
        criteria.dateRange?.let { (startDate, endDate) ->
            if (record.visitDate !in startDate..endDate) return false
        }
        
        return true
    }
    
    /**
     * Check if record matches vital signs range criteria
     */
    private fun matchesVitalSignsRange(record: HealthRecordEntity, range: VitalSignsRange): Boolean {
        range.systolicBPRange?.let { (min, max) ->
            record.systolicBP?.let { bp ->
                if (bp !in min..max) return false
            }
        }
        
        range.heartRateRange?.let { (min, max) ->
            record.heartRate?.let { hr ->
                if (hr !in min..max) return false
            }
        }
        
        range.temperatureRange?.let { (min, max) ->
            record.temperature?.let { temp ->
                if (temp !in min..max) return false
            }
        }
        
        return true
    }
}

/**
 * Data classes for search and filter criteria
 */
data class VillagerSearchCriteria(
    val ageRange: Pair<Int, Int>? = null,
    val gender: String? = null,
    val isHighRisk: Boolean? = null
) {
    fun hasFilters(): Boolean = ageRange != null || gender != null || isHighRisk != null
}

data class HealthRecordSearchCriteria(
    val riskLevel: String? = null,
    val followUpRequired: Boolean? = null,
    val dateRange: Pair<Long, Long>? = null
) {
    fun hasFilters(): Boolean = riskLevel != null || followUpRequired != null || dateRange != null
}

data class VillagerFilters(
    val ageRange: Pair<Int, Int>? = null,
    val gender: String? = null,
    val village: String? = null,
    val district: String? = null,
    val isHighRisk: Boolean? = null,
    val createdBy: String? = null,
    val dateRange: Pair<Long, Long>? = null
)

data class HealthRecordFilters(
    val riskLevels: List<String>? = null,
    val symptoms: List<String>? = null,
    val dateRange: Pair<Long, Long>? = null,
    val followUpRequired: Boolean? = null,
    val healthWorkerId: String? = null,
    val vitalSignsRange: VitalSignsRange? = null
)

data class VitalSignsRange(
    val systolicBPRange: Pair<Int, Int>? = null,
    val diastolicBPRange: Pair<Int, Int>? = null,
    val heartRateRange: Pair<Int, Int>? = null,
    val temperatureRange: Pair<Double, Double>? = null,
    val bloodSugarRange: Pair<Double, Double>? = null
)