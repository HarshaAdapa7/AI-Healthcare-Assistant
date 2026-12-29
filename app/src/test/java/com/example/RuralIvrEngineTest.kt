package com.example

import com.example.ai.ivr.IvrContextSnapshot
import com.example.ai.ivr.IvrMenuState
import com.example.ai.ivr.IvrSideEffect
import com.example.ai.ivr.RuralIvrEngine
import com.example.data.model.AppLanguage
import com.example.data.model.Hospital
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RuralIvrEngineTest {

    private val sampleHospitals = listOf(
        Hospital(
            id = "h1",
            name = "Private Care Clinic",
            type = "Private",
            address = "Main Rd",
            latitude = 17.72,
            longitude = 83.31,
            phoneNumber = "0891-111111",
            isGovernment = false,
            isPrivate = true,
            hasEmergencyCare = true,
            distanceMeters = 500f
        ),
        Hospital(
            id = "h2",
            name = "King George Hospital",
            type = "Government Hospital",
            address = "Maharani Peta",
            latitude = 17.70,
            longitude = 83.30,
            phoneNumber = "0891-2564891",
            isGovernment = true,
            isPrivate = false,
            hasEmergencyCare = true,
            distanceMeters = 1800f
        )
    )

    private fun ctx(lang: AppLanguage = AppLanguage.ENGLISH) = IvrContextSnapshot(
        language = lang,
        hospitals = sampleHospitals,
        activeMedicationCount = 2,
        activeMedicationNames = listOf("Metformin", "Amlodipine"),
        upcomingAppointmentCount = 1,
        nextAppointmentSummary = "Dr. Kumar on 2026-12-30 09:30",
        tomorrowDate = "2026-12-30"
    )

    @Test
    fun bookingFlow_createsAppointmentAndSmsReceipt() {
        val start = RuralIvrEngine.startCall(ctx())
        assertEquals(IvrMenuState.MAIN_MENU, start.nextState)

        val dept = RuralIvrEngine.handleKey("1", start.nextState, ctx())
        assertEquals(IvrMenuState.BOOK_SPECIALTY, dept.nextState)

        val slot = RuralIvrEngine.handleKey("2", dept.nextState, ctx())
        assertEquals(IvrMenuState.BOOK_SLOT, slot.nextState)
        assertEquals("Pediatrics", slot.selectedSpecialty)

        val confirmed = RuralIvrEngine.handleKey("1", slot.nextState, ctx().copy(selectedSpecialty = slot.selectedSpecialty))
        assertEquals(IvrMenuState.BOOK_CONFIRMED, confirmed.nextState)
        assertTrue(confirmed.sideEffect is IvrSideEffect.BookAppointment)
        val fx = confirmed.sideEffect as IvrSideEffect.BookAppointment
        assertEquals("Pediatrics", fx.specialty)
        assertEquals("King George Hospital", fx.hospitalName)
        assertEquals("09:30", fx.time)
        assertTrue(fx.token.startsWith("AS-"))
        assertNotNull(confirmed.smsReceipt)
        assertTrue(confirmed.smsReceipt!!.contains(fx.token))
    }

    @Test
    fun medicationReminderFlow_readsActiveMedsAndCreatesDailyAlarm() {
        val menu = RuralIvrEngine.handleKey("2", IvrMenuState.MAIN_MENU, ctx())
        assertEquals(IvrMenuState.MED_REMINDER_MENU, menu.nextState)
        assertTrue(menu.spokenPrompt.contains("Metformin"))

        val done = RuralIvrEngine.handleKey("2", menu.nextState, ctx())
        assertEquals(IvrMenuState.BOOK_CONFIRMED, done.nextState)
        val fx = done.sideEffect as IvrSideEffect.CreateMedicationReminder
        assertEquals("20:30", fx.timeString)
        assertNotNull(done.smsReceipt)
    }

    @Test
    fun nearestHospital_prefersGovernmentAndDialsOnKey1() {
        val info = RuralIvrEngine.handleKey("3", IvrMenuState.MAIN_MENU, ctx())
        assertEquals(IvrMenuState.HOSPITAL_RESULT, info.nextState)
        assertTrue(info.spokenPrompt.contains("King George Hospital"))

        val dial = RuralIvrEngine.handleKey("1", info.nextState, ctx())
        val fx = dial.sideEffect as IvrSideEffect.DialPhone
        assertEquals("0891-2564891", fx.phoneNumber)
    }

    @Test
    fun emergencyEscalation_viaVoiceAndDtmf_dials108() {
        val viaVoice = RuralIvrEngine.handleVoiceCommand("severe chest pain help", IvrMenuState.MAIN_MENU, ctx())
        assertEquals(IvrMenuState.EMERGENCY_HOLD, viaVoice.nextState)

        val dial108 = RuralIvrEngine.handleKey("1", viaVoice.nextState, ctx())
        assertEquals("108", (dial108.sideEffect as IvrSideEffect.DialPhone).phoneNumber)

        val sosSms = RuralIvrEngine.handleKey("2", viaVoice.nextState, ctx())
        assertTrue(sosSms.sideEffect is IvrSideEffect.TriggerSosSms)
    }

    @Test
    fun languageCycle_supportsEnglishTeluguHindi() {
        val toTe = RuralIvrEngine.handleKey("9", IvrMenuState.MAIN_MENU, ctx(AppLanguage.ENGLISH))
        assertEquals(AppLanguage.TELUGU, (toTe.sideEffect as IvrSideEffect.SwitchLanguage).language)
        assertTrue(toTe.spokenPrompt.contains("తెలుగు"))

        val toHi = RuralIvrEngine.handleKey("9", IvrMenuState.MAIN_MENU, ctx(AppLanguage.TELUGU))
        assertEquals(AppLanguage.HINDI, (toHi.sideEffect as IvrSideEffect.SwitchLanguage).language)
        assertTrue(toHi.spokenPrompt.contains("हिंदी"))

        val toEn = RuralIvrEngine.handleKey("9", IvrMenuState.MAIN_MENU, ctx(AppLanguage.HINDI))
        assertEquals(AppLanguage.ENGLISH, (toEn.sideEffect as IvrSideEffect.SwitchLanguage).language)
        assertTrue(toEn.spokenPrompt.contains("English"))
    }

    @Test
    fun checkupBackInvalidAndHangupWorkCleanly() {
        val visits = RuralIvrEngine.handleKey("5", IvrMenuState.MAIN_MENU, ctx())
        assertEquals(IvrMenuState.APPOINTMENTS_INFO, visits.nextState)
        assertTrue(visits.spokenPrompt.contains("Dr. Kumar"))

        val booked = RuralIvrEngine.handleKey("1", visits.nextState, ctx())
        assertTrue(booked.sideEffect is IvrSideEffect.CreateCheckupReminder)

        val back = RuralIvrEngine.handleKey("*", IvrMenuState.BOOK_SLOT, ctx())
        assertEquals(IvrMenuState.MAIN_MENU, back.nextState)

        val invalid = RuralIvrEngine.handleKey("7", IvrMenuState.MAIN_MENU, ctx())
        assertEquals(IvrMenuState.MAIN_MENU, invalid.nextState)

        val ended = RuralIvrEngine.handleKey("#", IvrMenuState.MAIN_MENU, ctx())
        assertEquals(IvrMenuState.ENDED, ended.nextState)
        assertTrue(ended.sideEffect is IvrSideEffect.EndCall)
    }
}
