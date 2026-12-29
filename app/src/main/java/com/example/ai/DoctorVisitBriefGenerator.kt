package com.example.ai

import com.example.data.entity.AppointmentEntity
import com.example.data.entity.CheckupEntity
import com.example.data.entity.MedicationEntity
import com.example.data.model.AppLanguage
import com.example.data.model.ConsolidatedPatientHealthRecord
import com.example.reminder.AdherenceSummary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Generates a concise, clinically structured 1-page Visit Brief ready to share
 * with a physician via WhatsApp, Email, or Print — combining local Room data,
 * adherence compliance, flagged labs, and live MedicationSafetyEngine alerts.
 */
object DoctorVisitBriefGenerator {

    fun generate(
        record: ConsolidatedPatientHealthRecord?,
        medications: List<MedicationEntity>,
        appointments: List<AppointmentEntity>,
        checkups: List<CheckupEntity>,
        adherence: AdherenceSummary,
        safetyAlerts: List<MedicationSafetyAlert>,
        language: AppLanguage = AppLanguage.ENGLISH
    ): String {
        val dateStr = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US).format(Date())
        val profile = record?.patientProfile
        val name = profile?.fullName?.ifBlank { "Patient" } ?: "Patient"
        val ageGender = if (profile != null && profile.age > 0) "${profile.age}y / ${profile.gender}" else "N/A"
        val blood = profile?.bloodGroup?.ifBlank { "N/A" } ?: "N/A"
        val phone = profile?.activePhoneNumber?.ifBlank { "N/A" } ?: "N/A"
        val allergies = record?.knownAllergies.orEmpty()
        val conditions = record?.primaryDiagnosedConditions.orEmpty()
        val activeMeds = medications.filter { it.isActive }

        val flaggedFindings = record?.scannedMedicalReports.orEmpty()
            .flatMap { doc ->
                doc.findings
                    .filter { !it.status.equals("NORMAL", ignoreCase = true) }
                    .map { f -> "${doc.documentTitle}: ${f.testOrMetricName} = ${f.measuredValue} (Ref: ${f.normalReferenceRange}) [${f.status}]" }
            }

        return buildString {
            appendLine("========================================")
            appendLine("AAROGYASATHI — CLINICAL VISIT BRIEF")
            appendLine("Generated: $dateStr")
            appendLine("========================================")
            appendLine()
            appendLine("PATIENT")
            appendLine("• Name: $name ($ageGender)")
            appendLine("• Blood Group: $blood | Phone: $phone")
            appendLine("• Known Allergies: ${if (allergies.isEmpty()) "None recorded" else allergies.joinToString(", ")}")
            if (conditions.isNotEmpty()) {
                appendLine("• Conditions: ${conditions.joinToString(", ")}")
            }
            appendLine()

            if (safetyAlerts.isNotEmpty()) {
                appendLine("⚠ MEDICATION SAFETY ALERTS (${safetyAlerts.size})")
                safetyAlerts.forEach { alert ->
                    appendLine("• [${alert.severity.name}] ${alert.title}: ${alert.summary}")
                }
                appendLine()
            }

            appendLine("ACTIVE MEDICATIONS (${activeMeds.size})")
            if (activeMeds.isEmpty()) {
                appendLine("• None currently scheduled.")
            } else {
                activeMeds.forEach { m ->
                    appendLine("• ${m.medicineName} — ${m.dosage} | ${m.frequency} @ ${m.timeString}")
                }
            }
            appendLine()

            appendLine("ADHERENCE SUMMARY")
            appendLine("• Compliance: ${adherence.compliancePercent}% (${adherence.completedCount} taken / ${adherence.missedCount} missed / ${adherence.pendingCount} upcoming)")
            appendLine("• Current Streak: ${adherence.currentStreakDays} day(s)")
            appendLine()

            if (flaggedFindings.isNotEmpty()) {
                appendLine("FLAGGED LAB / REPORT FINDINGS (${flaggedFindings.size})")
                flaggedFindings.take(8).forEach { appendLine("• $it") }
                appendLine()
            }

            val upcomingAppts = appointments.filter { !it.isCompleted }.take(3)
            if (upcomingAppts.isNotEmpty()) {
                appendLine("UPCOMING APPOINTMENTS")
                upcomingAppts.forEach { a ->
                    appendLine("• ${a.appointmentDate} ${a.appointmentTime} — ${a.doctorName} (${a.hospitalClinicName})")
                }
                appendLine()
            }

            val upcomingCheckups = checkups.filter { !it.isCompleted }.take(3)
            if (upcomingCheckups.isNotEmpty()) {
                appendLine("UPCOMING CHECKUPS")
                upcomingCheckups.forEach { c ->
                    appendLine("• ${c.checkupDate} ${c.checkupTime} — ${c.checkupType}")
                }
                appendLine()
            }

            val disclaimer = when (language) {
                AppLanguage.TELUGU -> "గమనిక: ఇది వైద్యుడితో పంచుకోవడానికి తయారు చేసిన నాన్-డయాగ్నస్టిక్ సారాంశం."
                AppLanguage.HINDI -> "नोट: यह डॉक्टर के साथ साझा करने हेतु गैर-निदान स्वास्थ्य सारांश है।"
                AppLanguage.ENGLISH -> "Note: Non-diagnostic patient-compiled summary generated by AarogyaSathi to support physician consultation."
            }
            appendLine(disclaimer)
        }.trim()
    }
}
