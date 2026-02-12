package com.example.healthsetu.models

import com.google.firebase.Timestamp

/**
 * Medicine Delivery Models
 * Requirements: 2.5 - Medicine Distribution Tracking
 */

/**
 * Represents a medicine delivery record
 */
data class MedicineDelivery(
    val id: String = "",
    val patientId: String = "",
    val patientName: String = "",
    val medicineName: String = "",
    val quantity: Int = 0,
    val dosage: String = "",
    val duration: String = "",
    val deliveredBy: String = "", // Health worker ID
    val deliveryDate: Timestamp = Timestamp.now(),
    val notes: String = "",
    val syncStatus: SyncStatus = SyncStatus.PENDING
) {
    /**
     * Validate delivery record
     */
    fun isValid(): Boolean {
        return patientId.isNotBlank() &&
                medicineName.isNotBlank() &&
                quantity > 0 &&
                dosage.isNotBlank() &&
                deliveredBy.isNotBlank()
    }
    
    /**
     * Get formatted delivery info
     */
    fun getFormattedInfo(): String {
        return "$medicineName - $quantity units\nDosage: $dosage\nDuration: $duration"
    }
}

/**
 * Common medicines list for quick selection
 */
object CommonMedicines {
    val medicines = listOf(
        // Pain Relief
        "Paracetamol 500mg",
        "Ibuprofen 400mg",
        "Aspirin 75mg",
        
        // Antibiotics
        "Amoxicillin 500mg",
        "Azithromycin 500mg",
        "Ciprofloxacin 500mg",
        
        // Diabetes
        "Metformin 500mg",
        "Glimepiride 1mg",
        "Insulin (Various)",
        
        // Hypertension
        "Amlodipine 5mg",
        "Atenolol 50mg",
        "Losartan 50mg",
        
        // Cholesterol
        "Atorvastatin 10mg",
        "Rosuvastatin 10mg",
        
        // Gastric
        "Omeprazole 20mg",
        "Ranitidine 150mg",
        "Pantoprazole 40mg",
        
        // Vitamins & Supplements
        "Vitamin D3 60K IU",
        "Calcium + Vitamin D",
        "Iron Tablets (Ferrous Sulfate)",
        "Folic Acid 5mg",
        "Multivitamin",
        
        // Maternal Health
        "Folic Acid (Pregnancy)",
        "Iron + Folic Acid",
        "Calcium (Pregnancy)",
        
        // Child Health
        "ORS (Oral Rehydration Solution)",
        "Zinc Tablets",
        "Vitamin A Drops",
        "Deworming Tablets",
        
        // Other Common
        "Antihistamine (Cetirizine)",
        "Cough Syrup",
        "Antacid",
        "Eye Drops",
        "Antiseptic Cream"
    )
    
    /**
     * Get medicines by category
     */
    fun getMedicinesByCategory(category: MedicineCategory): List<String> {
        return when (category) {
            MedicineCategory.PAIN_RELIEF -> medicines.filter { 
                it.contains("Paracetamol") || it.contains("Ibuprofen") || it.contains("Aspirin")
            }
            MedicineCategory.ANTIBIOTICS -> medicines.filter { 
                it.contains("Amoxicillin") || it.contains("Azithromycin") || it.contains("Ciprofloxacin")
            }
            MedicineCategory.DIABETES -> medicines.filter { 
                it.contains("Metformin") || it.contains("Glimepiride") || it.contains("Insulin")
            }
            MedicineCategory.HYPERTENSION -> medicines.filter { 
                it.contains("Amlodipine") || it.contains("Atenolol") || it.contains("Losartan")
            }
            MedicineCategory.VITAMINS -> medicines.filter { 
                it.contains("Vitamin") || it.contains("Calcium") || it.contains("Iron") || it.contains("Folic")
            }
            MedicineCategory.MATERNAL -> medicines.filter { 
                it.contains("Pregnancy") || it.contains("Folic Acid") || it.contains("Iron + Folic")
            }
            MedicineCategory.CHILD_HEALTH -> medicines.filter { 
                it.contains("ORS") || it.contains("Zinc") || it.contains("Deworming")
            }
            MedicineCategory.ALL -> medicines
        }
    }
}

/**
 * Medicine categories for filtering
 */
enum class MedicineCategory(val displayName: String) {
    ALL("All Medicines"),
    PAIN_RELIEF("Pain Relief"),
    ANTIBIOTICS("Antibiotics"),
    DIABETES("Diabetes"),
    HYPERTENSION("Hypertension"),
    VITAMINS("Vitamins & Supplements"),
    MATERNAL("Maternal Health"),
    CHILD_HEALTH("Child Health");
    
    companion object {
        fun getDisplayNames(): List<String> = values().map { it.displayName }
        
        fun fromDisplayName(name: String): MedicineCategory? {
            return values().find { it.displayName == name }
        }
    }
}

/**
 * Dosage frequency options
 */
object DosageFrequency {
    val frequencies = listOf(
        "Once daily",
        "Twice daily",
        "Three times daily",
        "Four times daily",
        "Every 4 hours",
        "Every 6 hours",
        "Every 8 hours",
        "Every 12 hours",
        "As needed",
        "Before meals",
        "After meals",
        "At bedtime"
    )
}

/**
 * Duration options
 */
object TreatmentDuration {
    val durations = listOf(
        "3 days",
        "5 days",
        "7 days",
        "10 days",
        "14 days",
        "1 month",
        "2 months",
        "3 months",
        "6 months",
        "Ongoing"
    )
}
