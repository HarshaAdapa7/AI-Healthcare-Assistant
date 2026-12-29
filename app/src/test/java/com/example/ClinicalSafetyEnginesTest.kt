package com.example

import com.example.ai.DoctorVisitBriefGenerator
import com.example.ai.EmergencyTriageEngine
import com.example.ai.MedicationSafetyEngine
import com.example.ai.SafetySeverity
import com.example.ai.TriageLevel
import com.example.data.entity.AppointmentEntity
import com.example.data.entity.CheckupEntity
import com.example.data.entity.MedicationEntity
import com.example.data.model.AppLanguage
import com.example.data.model.ConsolidatedPatientHealthRecord
import com.example.data.model.ExtractedFinding
import com.example.data.model.PatientProfileSummary
import com.example.data.model.ScannedMedicalDoc
import com.example.reminder.AdherenceSummary
import org.junit.Assert.*
import org.junit.Test

class ClinicalSafetyEnginesTest {

    private fun med(id: Long, name: String, active: Boolean = true) = MedicationEntity(
        id = id,
        medicineName = name,
        dosage = "500mg",
        frequency = "DAILY",
        timeString = "08:00",
        startDate = "2026-12-01",
        endDate = "",
        isActive = active
    )

    @Test
    fun safetyShield_detectsPenicillinAllergyConflict() {
        val alerts = MedicationSafetyEngine.analyzeActiveMedications(
            medications = listOf(med(1, "Amoxicillin 500mg")),
            knownAllergies = listOf("Penicillin (Mild Rash)"),
            language = AppLanguage.ENGLISH
        )
        assertTrue(alerts.any { it.id == "allergy_penicillin" && it.severity == SafetySeverity.CRITICAL })
    }

    @Test
    fun safetyShield_detectsDuplicateParacetamolAcrossBrands() {
        val alerts = MedicationSafetyEngine.analyzeActiveMedications(
            medications = listOf(med(1, "Dolo 650"), med(2, "Crocin Pain Relief")),
            knownAllergies = emptyList(),
            language = AppLanguage.ENGLISH
        )
        assertTrue(alerts.any { it.id == "duplicate_paracetamol" && it.severity == SafetySeverity.HIGH })
    }

    @Test
    fun safetyShield_detectsAspirinIbuprofenAndDuplicateArbAndThyroidSpacing() {
        val alerts = MedicationSafetyEngine.analyzeActiveMedications(
            medications = listOf(
                med(1, "Ecosprin 75"),
                med(2, "Brufen 400"),
                med(3, "Telmisartan 40"),
                med(4, "Losartan 50"),
                med(5, "Thyronorm 50mcg"),
                med(6, "Pantoprazole 40")
            ),
            knownAllergies = emptyList(),
            language = AppLanguage.TELUGU
        )
        assertTrue(alerts.any { it.id == "bleeding_aspirin_nsaid" })
        assertTrue(alerts.any { it.id == "duplicate_arb" })
        assertTrue(alerts.any { it.id == "thyroid_ppi_spacing" })
    }

    @Test
    fun safetyShield_ignoresInactiveMedications() {
        val alerts = MedicationSafetyEngine.analyzeActiveMedications(
            medications = listOf(med(1, "Amoxicillin 500mg", active = false)),
            knownAllergies = listOf("Penicillin"),
            language = AppLanguage.ENGLISH
        )
        assertTrue(alerts.isEmpty())
    }

    @Test
    fun triageEngine_classifiesCriticalUrgentModerateAndMildAcrossLanguages() {
        val chest = EmergencyTriageEngine.assess("severe chest pain and difficulty breathing", AppLanguage.ENGLISH)
        assertNotNull(chest)
        assertEquals(TriageLevel.CRITICAL_CALL_108, chest!!.level)
        assertTrue(chest.shouldShowSosActions)
        assertTrue(chest.matchedRedFlags.size >= 2)

        val strokeTe = EmergencyTriageEngine.assess("పక్షవాతం లక్షణాలు మాట తడబడటం", AppLanguage.TELUGU)
        assertEquals(TriageLevel.CRITICAL_CALL_108, strokeTe?.level)

        val snakeHi = EmergencyTriageEngine.assess("सांप ने काटा है क्या करें", AppLanguage.HINDI)
        assertEquals(TriageLevel.CRITICAL_CALL_108, snakeHi?.level)

        val fracture = EmergencyTriageEngine.assess("possible arm fracture after fall", AppLanguage.ENGLISH)
        assertEquals(TriageLevel.URGENT_ER_NOW, fracture?.level)
        assertTrue(fracture?.shouldShowSosActions == true)

        val fever = EmergencyTriageEngine.assess("mild fever since morning", AppLanguage.ENGLISH)
        assertEquals(TriageLevel.SEE_DOCTOR_24H, fever?.level)
        assertFalse(fever?.shouldShowSosActions == true)

        val cut = EmergencyTriageEngine.assess("small cut on finger", AppLanguage.ENGLISH)
        assertEquals(TriageLevel.SELF_CARE_FIRST_AID, cut?.level)

        val unrelated = EmergencyTriageEngine.assess("remind me to drink water", AppLanguage.ENGLISH)
        assertNull(unrelated)
    }

    @Test
    fun visitBrief_includesAllergiesSafetyAlertsAdherenceAndFlaggedLabs() {
        val meds = listOf(med(1, "Amoxicillin 500mg"), med(2, "Dolo 650"))
        val allergies = listOf("Penicillin")
        val alerts = MedicationSafetyEngine.analyzeActiveMedications(meds, allergies)
        val record = ConsolidatedPatientHealthRecord(
            patientProfile = PatientProfileSummary("Test Patient", "+910000000000", "SIM 1", "B+", 34, "Female"),
            lastSyncTimestamp = "28 Dec 2026",
            syncSource = "Local",
            primaryDiagnosedConditions = listOf("Prediabetes"),
            activeMedicationsAndAlarms = emptyList(),
            consultedDoctorVisits = emptyList(),
            scannedMedicalReports = listOf(
                ScannedMedicalDoc(
                    id = "r1",
                    documentTitle = "Lipid & HbA1c",
                    category = "LAB_REPORT",
                    hospitalOrLabName = "City Lab",
                    prescribingDoctor = "Dr. Rao",
                    extractionDate = "20 Dec 2026",
                    clinicalDiagnosis = "Prediabetes",
                    findings = listOf(
                        ExtractedFinding("HbA1c", "5.8%", "< 5.7%", "ATTENTION"),
                        ExtractedFinding("HDL", "50", "> 40", "NORMAL")
                    ),
                    doctorAdvice = "Walk daily"
                )
            ),
            knownAllergies = allergies,
            aiMedicalAssistantContextSummary = ""
        )
        val adherence = AdherenceSummary(8, 2, 1, 9, 88, 4)
        val brief = DoctorVisitBriefGenerator.generate(
            record = record,
            medications = meds,
            appointments = listOf(AppointmentEntity(1, "Dr. Kumar", hospitalClinicName = "Skin Wellness", appointmentDate = "2026-12-30", appointmentTime = "10:00")),
            checkups = listOf(CheckupEntity(1, "HbA1c Retest", checkupDate = "2027-03-01", checkupTime = "09:00")),
            adherence = adherence,
            safetyAlerts = alerts,
            language = AppLanguage.ENGLISH
        )
        assertTrue(brief.contains("AAROGYASATHI"))
        assertTrue(brief.contains("Penicillin"))
        assertTrue(brief.contains("MEDICATION SAFETY ALERTS"))
        assertTrue(brief.contains("88%"))
        assertTrue(brief.contains("HbA1c = 5.8%"))
        assertFalse(brief.contains("HDL = 50"))
        assertTrue(brief.contains("Dr. Kumar"))
        assertTrue(brief.contains("HbA1c Retest"))
    }
}
