package com.example

import com.example.data.backup.BackupSerializer
import com.example.data.local.DailyLogEntity
import com.example.data.local.PeriodCycleEntity
import com.example.data.preferences.UserPreferences
import com.example.domain.CycleCalculator
import com.example.domain.CycleDate
import com.example.domain.CycleInsightsCalculator
import com.example.domain.CyclePhase
import com.example.domain.DayLogSummary
import com.example.domain.DischargeType
import com.example.domain.EnergyLevel
import com.example.domain.FlowIntensity
import com.example.domain.MoodType
import com.example.domain.PeriodSpan
import com.example.domain.SymptomType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CycleInsightsAndBackupTest {

    @Test
    fun `insights calculator computes averages, variation, phase symptoms, energy, discharge, and 30d adherence`() {
        val today = CycleDate(2026, 3, 25)
        val periods = listOf(
            PeriodSpan(1L, CycleDate(2026, 1, 1), CycleDate(2026, 1, 5)),
            PeriodSpan(2L, CycleDate(2026, 1, 29), CycleDate(2026, 2, 2)), // 28d cycle
            PeriodSpan(3L, CycleDate(2026, 2, 28), CycleDate(2026, 3, 4))  // 30d cycle
        )
        val snapshot = CycleCalculator.computeSnapshot(today, periods, 28, 5)

        val logs = mapOf(
            "2026-03-01" to DayLogSummary(
                date = CycleDate(2026, 3, 1),
                flow = FlowIntensity.MEDIUM,
                mood = MoodType.REFLECTIVE,
                symptoms = setOf(SymptomType.CRAMPS, SymptomType.FATIGUE),
                waterGlasses = 8,
                pillTaken = true,
                note = "",
                energy = EnergyLevel.LOW,
                discharge = null
            ),
            "2026-03-14" to DayLogSummary(
                date = CycleDate(2026, 3, 14),
                flow = FlowIntensity.NONE,
                mood = MoodType.ENERGETIC,
                symptoms = emptySet(),
                waterGlasses = 7,
                pillTaken = true,
                note = "",
                energy = EnergyLevel.HIGH,
                discharge = DischargeType.EGG_WHITE
            ),
            "2026-03-22" to DayLogSummary(
                date = CycleDate(2026, 3, 22),
                flow = FlowIntensity.NONE,
                mood = MoodType.SENSITIVE,
                symptoms = setOf(SymptomType.BLOATING),
                waterGlasses = 6,
                pillTaken = true,
                note = "",
                energy = EnergyLevel.STEADY,
                discharge = DischargeType.CREAMY
            )
        )

        val insights = CycleInsightsCalculator.computeInsights(
            today = today,
            periods = periods,
            dailyLogsByDate = logs,
            snapshot = snapshot,
            waterGoalGlasses = 8
        )

        assertEquals(29, insights.averageCycleLength)
        assertEquals(5, insights.averagePeriodLength)
        assertEquals(2, insights.cycleVariationDays)
        assertEquals(2, insights.cycleHistoryPoints.size)
        assertEquals(1, insights.hydrationGoalHitDays)
        assertEquals(3, insights.pillTakenDays)

        val menstrualSymptoms = insights.symptomCountsByPhase[CyclePhase.MENSTRUAL].orEmpty()
        assertTrue(menstrualSymptoms.any { it.label == SymptomType.CRAMPS.label && it.count == 1 })

        val menstrualEnergy = insights.energyCountsByPhase[CyclePhase.MENSTRUAL].orEmpty()
        assertTrue(menstrualEnergy.any { it.label == EnergyLevel.LOW.label && it.count == 1 })

        val ovulationDischarge = insights.dischargeCountsByPhase[CyclePhase.OVULATION].orEmpty()
        assertTrue(ovulationDischarge.any { it.label == DischargeType.EGG_WHITE.label && it.count == 1 })

        val lutealSymptoms = insights.symptomCountsByPhase[CyclePhase.LUTEAL].orEmpty()
        assertTrue(lutealSymptoms.any { it.label == SymptomType.BLOATING.label && it.count == 1 })

        val summary = CycleInsightsCalculator.formatClinicalSummary(today, snapshot, insights, periods)
        assertTrue(summary.contains("Average Cycle Length: 29 days"))
        assertTrue(summary.contains("Energy Pattern:"))
        assertTrue(summary.contains("Cervical Fluid:"))
    }

    @Test
    fun `backup serializer round-trips v2 periods, logs with energy and discharge, and preferences without pin secrets`() {
        val periods = listOf(
            PeriodCycleEntity(id = 1L, startDate = "2026-02-01", endDate = "2026-02-05")
        )
        val logs = listOf(
            DailyLogEntity(
                date = "2026-02-01",
                flow = FlowIntensity.HEAVY.name,
                mood = MoodType.CALM.name,
                symptomsCsv = "CRAMPS,FATIGUE",
                waterGlasses = 7,
                pillTaken = true,
                note = "Rest day",
                energy = EnergyLevel.LOW.name,
                discharge = DischargeType.CREAMY.name
            )
        )
        val prefs = UserPreferences(
            defaultCycleLength = 29,
            defaultPeriodLength = 5,
            waterGoalGlasses = 9,
            pillReminderEnabled = true,
            pillReminderHour = 9,
            pillReminderMinute = 15,
            pillReminderLabel = "Iron + Pill",
            onboardingCompleted = true,
            pinEnabled = true,
            pinHash = "secret_hash",
            pinSalt = "secret_salt",
            biometricEnabled = true
        )

        val json = BackupSerializer.encode(periods, logs, prefs, CycleDate(2026, 3, 1))
        assertTrue(!json.contains("secret_hash"))
        assertTrue(!json.contains("secret_salt"))
        assertTrue(!json.contains("biometricEnabled"))

        val decoded = BackupSerializer.decode(json).getOrThrow()
        assertEquals(2, decoded.schemaVersion)
        assertEquals(1, decoded.periods.size)
        assertEquals(1, decoded.dailyLogs.size)
        assertEquals(EnergyLevel.LOW.name, decoded.dailyLogs.first().energy)
        assertEquals(DischargeType.CREAMY.name, decoded.dailyLogs.first().discharge)
        assertEquals(29, decoded.preferences.defaultCycleLength)
        assertEquals(true, decoded.preferences.onboardingCompleted)
        assertEquals("Iron + Pill", decoded.preferences.pillReminderLabel)
    }

    @Test
    fun `backup serializer remains backward compatible with v1 backups`() {
        val v1Json = """
            {
              "schemaVersion": 1,
              "exportedAt": "2026-02-15",
              "periods": [{"startDate": "2026-02-01", "endDate": "2026-02-05"}],
              "dailyLogs": [{"date": "2026-02-01", "flow": "MEDIUM", "waterGlasses": 6, "pillTaken": true}],
              "preferences": {"defaultCycleLength": 28, "defaultPeriodLength": 5, "waterGoalGlasses": 8}
            }
        """.trimIndent()

        val decoded = BackupSerializer.decode(v1Json).getOrThrow()
        assertEquals(1, decoded.periods.size)
        assertEquals(1, decoded.dailyLogs.size)
        assertEquals(null, decoded.dailyLogs.first().energy)
        assertEquals(false, decoded.preferences.onboardingCompleted)
    }

    @Test
    fun `backup serializer rejects unsupported schema versions`() {
        val invalid = """{"schemaVersion": 99, "exportedAt": "2026-03-01"}"""
        assertTrue(BackupSerializer.decode(invalid).isFailure)
    }
}
