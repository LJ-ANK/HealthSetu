package com.example.healthsetu.models

/**
 * Indian Immunization Guidelines based on Universal Immunization Programme (UIP)
 * and Indian Academy of Pediatrics (IAP) recommendations
 * 
 * This object provides comprehensive vaccination schedules for Indian children
 * following government guidelines and best practices
 */
object IndianImmunizationGuidelines {
    
    /**
     * Gets all vaccination guidelines for routine immunization
     */
    fun getAllGuidelines(): List<IndianImmunizationGuideline> {
        return listOf(
            getBCGGuideline(),
            getHepatitisBGuideline(),
            getOPVGuideline(),
            getIPVGuideline(),
            getDPTGuideline(),
            getPentavalentGuideline(),
            getRotavirusGuideline(),
            getPCVGuideline(),
            getMMRGuideline(),
            getJapaneseEncephalitisGuideline(),
            getVitaminAGuideline(),
            getTyphoidGuideline(),
            getHepatitisAGuideline(),
            getVaricellaGuideline(),
            getHPVGuideline(),
            getTdapGuideline()
        )
    }
    
    /**
     * Gets guidelines for a specific vaccine
     */
    fun getGuidelineForVaccine(vaccineName: String): IndianImmunizationGuideline? {
        return getAllGuidelines().find { 
            it.vaccineName.equals(vaccineName, ignoreCase = true) 
        }
    }
    
    /**
     * Gets vaccines due at a specific age (in months)
     */
    fun getVaccinesDueAtAge(ageInMonths: Int): List<IndianImmunizationGuideline> {
        return getAllGuidelines().filter { it.isDueForAge(ageInMonths) }
    }
    
    /**
     * Gets routine immunization vaccines (government-provided)
     */
    fun getRoutineImmunizationVaccines(): List<IndianImmunizationGuideline> {
        return getAllGuidelines().filter { 
            it.isGovernmentProvided && !it.isOptional 
        }
    }
    
    /**
     * Gets optional vaccines (not in UIP)
     */
    fun getOptionalVaccines(): List<IndianImmunizationGuideline> {
        return getAllGuidelines().filter { it.isOptional }
    }

    // BCG - Bacillus Calmette-Guérin (Tuberculosis)
    private fun getBCGGuideline() = IndianImmunizationGuideline(
        vaccineName = "BCG",
        vaccineCategory = VaccineCategory.ROUTINE_IMMUNIZATION,
        ageAtDose = listOf(
            VaccineAgeSchedule(0, AgeUnit.BIRTH, "At birth or as early as possible")
        ),
        totalDoses = 1,
        description = "Protects against severe forms of tuberculosis in children",
        diseasesPrevented = listOf("Tuberculosis", "TB Meningitis", "Miliary TB"),
        contraindications = listOf(
            "Immunodeficiency disorders",
            "HIV infection with symptoms",
            "Active skin infections at injection site"
        ),
        sideEffects = listOf(
            "Local ulceration at injection site",
            "Regional lymphadenitis",
            "Keloid formation"
        ),
        isOptional = false,
        isGovernmentProvided = true
    )
    
    // Hepatitis B
    private fun getHepatitisBGuideline() = IndianImmunizationGuideline(
        vaccineName = "Hepatitis B",
        vaccineCategory = VaccineCategory.ROUTINE_IMMUNIZATION,
        ageAtDose = listOf(
            VaccineAgeSchedule(0, AgeUnit.BIRTH, "At birth"),
            VaccineAgeSchedule(6, AgeUnit.WEEKS, "6 weeks"),
            VaccineAgeSchedule(10, AgeUnit.WEEKS, "10 weeks"),
            VaccineAgeSchedule(14, AgeUnit.WEEKS, "14 weeks")
        ),
        totalDoses = 4,
        description = "Protects against Hepatitis B virus infection",
        diseasesPrevented = listOf("Hepatitis B", "Liver cirrhosis", "Liver cancer"),
        contraindications = listOf("Severe allergic reaction to previous dose"),
        sideEffects = listOf("Mild fever", "Soreness at injection site"),
        isOptional = false,
        isGovernmentProvided = true
    )
    
    // OPV - Oral Polio Vaccine
    private fun getOPVGuideline() = IndianImmunizationGuideline(
        vaccineName = "OPV",
        vaccineCategory = VaccineCategory.ROUTINE_IMMUNIZATION,
        ageAtDose = listOf(
            VaccineAgeSchedule(0, AgeUnit.BIRTH, "At birth"),
            VaccineAgeSchedule(6, AgeUnit.WEEKS, "6 weeks"),
            VaccineAgeSchedule(10, AgeUnit.WEEKS, "10 weeks"),
            VaccineAgeSchedule(14, AgeUnit.WEEKS, "14 weeks")
        ),
        totalDoses = 4,
        boosterDoses = listOf(
            VaccineAgeSchedule(16, AgeUnit.MONTHS, "16-18 months")
        ),
        description = "Protects against poliomyelitis",
        diseasesPrevented = listOf("Poliomyelitis", "Paralytic polio"),
        contraindications = listOf(
            "Immunodeficiency",
            "Severe diarrhea",
            "Vomiting"
        ),
        sideEffects = listOf("Rare: Vaccine-associated paralytic polio"),
        isOptional = false,
        isGovernmentProvided = true
    )
    
    // IPV - Inactivated Polio Vaccine
    private fun getIPVGuideline() = IndianImmunizationGuideline(
        vaccineName = "IPV",
        vaccineCategory = VaccineCategory.ROUTINE_IMMUNIZATION,
        ageAtDose = listOf(
            VaccineAgeSchedule(6, AgeUnit.WEEKS, "6 weeks"),
            VaccineAgeSchedule(14, AgeUnit.WEEKS, "14 weeks")
        ),
        totalDoses = 2,
        description = "Injectable polio vaccine for enhanced protection",
        diseasesPrevented = listOf("Poliomyelitis"),
        contraindications = listOf("Severe allergic reaction to previous dose"),
        sideEffects = listOf("Mild soreness at injection site"),
        isOptional = false,
        isGovernmentProvided = true
    )
    
    // DPT - Diphtheria, Pertussis, Tetanus
    private fun getDPTGuideline() = IndianImmunizationGuideline(
        vaccineName = "DPT",
        vaccineCategory = VaccineCategory.ROUTINE_IMMUNIZATION,
        ageAtDose = listOf(
            VaccineAgeSchedule(6, AgeUnit.WEEKS, "6 weeks"),
            VaccineAgeSchedule(10, AgeUnit.WEEKS, "10 weeks"),
            VaccineAgeSchedule(14, AgeUnit.WEEKS, "14 weeks")
        ),
        totalDoses = 3,
        boosterDoses = listOf(
            VaccineAgeSchedule(16, AgeUnit.MONTHS, "16-18 months"),
            VaccineAgeSchedule(5, AgeUnit.YEARS, "5-6 years")
        ),
        description = "Protects against diphtheria, pertussis (whooping cough), and tetanus",
        diseasesPrevented = listOf("Diphtheria", "Pertussis", "Tetanus"),
        contraindications = listOf(
            "Encephalopathy within 7 days of previous dose",
            "Progressive neurological disorder"
        ),
        sideEffects = listOf(
            "Fever",
            "Local swelling and redness",
            "Irritability",
            "Rare: Seizures"
        ),
        isOptional = false,
        isGovernmentProvided = true
    )

    // Pentavalent - DPT + Hep B + Hib
    private fun getPentavalentGuideline() = IndianImmunizationGuideline(
        vaccineName = "Pentavalent",
        vaccineCategory = VaccineCategory.ROUTINE_IMMUNIZATION,
        ageAtDose = listOf(
            VaccineAgeSchedule(6, AgeUnit.WEEKS, "6 weeks"),
            VaccineAgeSchedule(10, AgeUnit.WEEKS, "10 weeks"),
            VaccineAgeSchedule(14, AgeUnit.WEEKS, "14 weeks")
        ),
        totalDoses = 3,
        description = "Combined vaccine protecting against 5 diseases",
        diseasesPrevented = listOf(
            "Diphtheria", "Pertussis", "Tetanus", 
            "Hepatitis B", "Haemophilus influenzae type b"
        ),
        contraindications = listOf("Severe allergic reaction to previous dose"),
        sideEffects = listOf("Fever", "Local swelling", "Irritability"),
        isOptional = false,
        isGovernmentProvided = true
    )
    
    // Rotavirus
    private fun getRotavirusGuideline() = IndianImmunizationGuideline(
        vaccineName = "Rotavirus",
        vaccineCategory = VaccineCategory.ROUTINE_IMMUNIZATION,
        ageAtDose = listOf(
            VaccineAgeSchedule(6, AgeUnit.WEEKS, "6 weeks"),
            VaccineAgeSchedule(10, AgeUnit.WEEKS, "10 weeks"),
            VaccineAgeSchedule(14, AgeUnit.WEEKS, "14 weeks")
        ),
        totalDoses = 3,
        description = "Protects against rotavirus gastroenteritis",
        diseasesPrevented = listOf("Rotavirus diarrhea", "Severe gastroenteritis"),
        contraindications = listOf(
            "Severe combined immunodeficiency",
            "History of intussusception"
        ),
        sideEffects = listOf("Mild diarrhea", "Irritability"),
        isOptional = false,
        isGovernmentProvided = true
    )
    
    // PCV - Pneumococcal Conjugate Vaccine
    private fun getPCVGuideline() = IndianImmunizationGuideline(
        vaccineName = "PCV",
        vaccineCategory = VaccineCategory.ROUTINE_IMMUNIZATION,
        ageAtDose = listOf(
            VaccineAgeSchedule(6, AgeUnit.WEEKS, "6 weeks"),
            VaccineAgeSchedule(14, AgeUnit.WEEKS, "14 weeks")
        ),
        totalDoses = 2,
        boosterDoses = listOf(
            VaccineAgeSchedule(9, AgeUnit.MONTHS, "9-12 months")
        ),
        description = "Protects against pneumococcal diseases",
        diseasesPrevented = listOf(
            "Pneumonia", "Meningitis", "Sepsis", 
            "Otitis media", "Sinusitis"
        ),
        contraindications = listOf("Severe allergic reaction to previous dose"),
        sideEffects = listOf("Fever", "Local redness", "Irritability"),
        isOptional = false,
        isGovernmentProvided = true
    )
    
    // MMR - Measles, Mumps, Rubella
    private fun getMMRGuideline() = IndianImmunizationGuideline(
        vaccineName = "MMR",
        vaccineCategory = VaccineCategory.ROUTINE_IMMUNIZATION,
        ageAtDose = listOf(
            VaccineAgeSchedule(9, AgeUnit.MONTHS, "9 months (Measles)"),
            VaccineAgeSchedule(15, AgeUnit.MONTHS, "15-18 months (MMR)")
        ),
        totalDoses = 2,
        boosterDoses = listOf(
            VaccineAgeSchedule(5, AgeUnit.YEARS, "4-6 years")
        ),
        description = "Protects against measles, mumps, and rubella",
        diseasesPrevented = listOf("Measles", "Mumps", "Rubella"),
        contraindications = listOf(
            "Pregnancy",
            "Severe immunodeficiency",
            "Recent blood transfusion"
        ),
        sideEffects = listOf(
            "Fever",
            "Mild rash",
            "Temporary joint pain"
        ),
        isOptional = false,
        isGovernmentProvided = true
    )
    
    // Japanese Encephalitis
    private fun getJapaneseEncephalitisGuideline() = IndianImmunizationGuideline(
        vaccineName = "Japanese Encephalitis",
        vaccineCategory = VaccineCategory.ROUTINE_IMMUNIZATION,
        ageAtDose = listOf(
            VaccineAgeSchedule(9, AgeUnit.MONTHS, "9-12 months")
        ),
        totalDoses = 1,
        boosterDoses = listOf(
            VaccineAgeSchedule(2, AgeUnit.YEARS, "16-24 months")
        ),
        description = "Protects against Japanese Encephalitis virus",
        diseasesPrevented = listOf("Japanese Encephalitis"),
        contraindications = listOf("Severe allergic reaction to previous dose"),
        sideEffects = listOf("Fever", "Headache", "Local soreness"),
        isOptional = false,
        isGovernmentProvided = true
    )
    
    // Vitamin A (supplementation)
    private fun getVitaminAGuideline() = IndianImmunizationGuideline(
        vaccineName = "Vitamin A",
        vaccineCategory = VaccineCategory.ROUTINE_IMMUNIZATION,
        ageAtDose = listOf(
            VaccineAgeSchedule(9, AgeUnit.MONTHS, "9 months"),
            VaccineAgeSchedule(18, AgeUnit.MONTHS, "18 months"),
            VaccineAgeSchedule(2, AgeUnit.YEARS, "2-5 years (every 6 months)")
        ),
        totalDoses = 9,
        description = "Vitamin A supplementation for immunity and vision",
        diseasesPrevented = listOf("Vitamin A deficiency", "Night blindness", "Xerophthalmia"),
        contraindications = listOf("Hypervitaminosis A"),
        sideEffects = listOf("Rare: Nausea", "Headache"),
        isOptional = false,
        isGovernmentProvided = true
    )

    // Typhoid (Optional)
    private fun getTyphoidGuideline() = IndianImmunizationGuideline(
        vaccineName = "Typhoid",
        vaccineCategory = VaccineCategory.OPTIONAL,
        ageAtDose = listOf(
            VaccineAgeSchedule(2, AgeUnit.YEARS, "2 years and above")
        ),
        totalDoses = 1,
        boosterDoses = listOf(
            VaccineAgeSchedule(3, AgeUnit.YEARS, "Every 3 years")
        ),
        description = "Protects against typhoid fever",
        diseasesPrevented = listOf("Typhoid fever"),
        contraindications = listOf("Severe allergic reaction to previous dose"),
        sideEffects = listOf("Fever", "Headache", "Local soreness"),
        isOptional = true,
        isGovernmentProvided = false
    )
    
    // Hepatitis A (Optional)
    private fun getHepatitisAGuideline() = IndianImmunizationGuideline(
        vaccineName = "Hepatitis A",
        vaccineCategory = VaccineCategory.OPTIONAL,
        ageAtDose = listOf(
            VaccineAgeSchedule(1, AgeUnit.YEARS, "12 months"),
            VaccineAgeSchedule(18, AgeUnit.MONTHS, "18 months")
        ),
        totalDoses = 2,
        description = "Protects against Hepatitis A virus",
        diseasesPrevented = listOf("Hepatitis A", "Liver infection"),
        contraindications = listOf("Severe allergic reaction to previous dose"),
        sideEffects = listOf("Mild fever", "Local soreness"),
        isOptional = true,
        isGovernmentProvided = false
    )
    
    // Varicella (Chickenpox) - Optional
    private fun getVaricellaGuideline() = IndianImmunizationGuideline(
        vaccineName = "Varicella",
        vaccineCategory = VaccineCategory.OPTIONAL,
        ageAtDose = listOf(
            VaccineAgeSchedule(15, AgeUnit.MONTHS, "15 months"),
            VaccineAgeSchedule(5, AgeUnit.YEARS, "4-6 years")
        ),
        totalDoses = 2,
        description = "Protects against chickenpox",
        diseasesPrevented = listOf("Varicella (Chickenpox)", "Shingles"),
        contraindications = listOf(
            "Pregnancy",
            "Immunodeficiency",
            "Recent blood transfusion"
        ),
        sideEffects = listOf("Mild rash", "Fever", "Local soreness"),
        isOptional = true,
        isGovernmentProvided = false
    )
    
    // HPV - Human Papillomavirus (for girls)
    private fun getHPVGuideline() = IndianImmunizationGuideline(
        vaccineName = "HPV",
        vaccineCategory = VaccineCategory.OPTIONAL,
        ageAtDose = listOf(
            VaccineAgeSchedule(9, AgeUnit.YEARS, "9-14 years (girls)"),
            VaccineAgeSchedule(9, AgeUnit.YEARS, "6 months after first dose")
        ),
        totalDoses = 2,
        description = "Protects against human papillomavirus and cervical cancer",
        diseasesPrevented = listOf(
            "Cervical cancer",
            "Genital warts",
            "Other HPV-related cancers"
        ),
        contraindications = listOf("Pregnancy", "Severe allergic reaction"),
        sideEffects = listOf("Pain at injection site", "Headache", "Fever"),
        isOptional = true,
        isGovernmentProvided = false
    )
    
    // Tdap - Tetanus, Diphtheria, Pertussis (adolescent/adult)
    private fun getTdapGuideline() = IndianImmunizationGuideline(
        vaccineName = "Tdap",
        vaccineCategory = VaccineCategory.ROUTINE_IMMUNIZATION,
        ageAtDose = listOf(
            VaccineAgeSchedule(10, AgeUnit.YEARS, "10 years")
        ),
        totalDoses = 1,
        boosterDoses = listOf(
            VaccineAgeSchedule(16, AgeUnit.YEARS, "16 years")
        ),
        description = "Booster for tetanus, diphtheria, and pertussis",
        diseasesPrevented = listOf("Tetanus", "Diphtheria", "Pertussis"),
        contraindications = listOf("Severe allergic reaction to previous dose"),
        sideEffects = listOf("Local soreness", "Mild fever"),
        isOptional = false,
        isGovernmentProvided = true
    )
}
