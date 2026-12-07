package com.example.domain

import kotlin.math.roundToInt

data class PeriodSpan(
    val id: Long,
    val startDate: CycleDate,
    val endDate: CycleDate?
)

data class DayLogSummary(
    val date: CycleDate,
    val flow: FlowIntensity,
    val mood: MoodType?,
    val symptoms: Set<SymptomType>,
    val waterGlasses: Int,
    val pillTaken: Boolean,
    val note: String,
    val energy: EnergyLevel? = null,
    val discharge: DischargeType? = null
)

enum class CalendarDayMarker {
    NONE,
    LOGGED_PERIOD,
    PREDICTED_PERIOD,
    FERTILE_WINDOW,
    OVULATION_DAY
}

data class CycleSnapshot(
    val today: CycleDate,
    val hasHistory: Boolean,
    val effectiveCycleLength: Int,
    val effectivePeriodLength: Int,
    val currentCycleDay: Int,
    val currentPhase: CyclePhase,
    val activePeriod: PeriodSpan?,
    val latestPeriodStart: CycleDate?,
    val nextPeriodStart: CycleDate?,
    val daysUntilNextPeriod: Int?,
    val ovulationDate: CycleDate?,
    val fertileStart: CycleDate?,
    val fertileEnd: CycleDate?,
    val isInFertileWindow: Boolean,
    val menstrualEndDay: Int,
    val follicularEndDay: Int,
    val ovulationDayNumber: Int
)

object CycleCalculator {

    fun computeSnapshot(
        today: CycleDate,
        periods: List<PeriodSpan>,
        defaultCycleLength: Int,
        defaultPeriodLength: Int
    ): CycleSnapshot {
        val sortedPeriods = periods.sortedBy { it.startDate }
        val safeDefaultCycle = defaultCycleLength.coerceIn(21, 45)
        val safeDefaultPeriod = defaultPeriodLength.coerceIn(2, 10)

        // Compute average cycle length from consecutive period starts when >= 2 periods exist
        val cycleDiffs = sortedPeriods.zipWithNext { a, b ->
            a.startDate.daysUntil(b.startDate)
        }.filter { it in 18..50 }

        val effectiveCycleLength = if (cycleDiffs.isNotEmpty()) {
            cycleDiffs.average().roundToInt().coerceIn(21, 45)
        } else {
            safeDefaultCycle
        }

        // Compute average period duration from completed periods
        val completedDurations = sortedPeriods.mapNotNull { span ->
            span.endDate?.let { end -> span.startDate.daysUntil(end) + 1 }
        }.filter { it in 1..12 }

        val effectivePeriodLength = if (completedDurations.isNotEmpty()) {
            completedDurations.average().roundToInt().coerceIn(2, 10)
        } else {
            safeDefaultPeriod
        }

        val activePeriod = sortedPeriods.lastOrNull { span ->
            val daysSinceStart = span.startDate.daysUntil(today)
            (span.endDate == null && daysSinceStart in 0..11) ||
                (span.endDate != null && today >= span.startDate && today <= span.endDate)
        }

        val latestPeriod = sortedPeriods.lastOrNull { it.startDate <= today } ?: sortedPeriods.lastOrNull()

        val menstrualEndDay = effectivePeriodLength.coerceIn(2, 10)
        val ovulationDayNumber = (effectiveCycleLength - 14).coerceAtLeast(menstrualEndDay + 2)
        val follicularEndDay = (ovulationDayNumber - 2).coerceAtLeast(menstrualEndDay + 1)
        val ovulationEndDay = (ovulationDayNumber + 1).coerceAtMost(effectiveCycleLength - 2)

        if (latestPeriod == null) {
            return CycleSnapshot(
                today = today,
                hasHistory = false,
                effectiveCycleLength = effectiveCycleLength,
                effectivePeriodLength = effectivePeriodLength,
                currentCycleDay = 1,
                currentPhase = CyclePhase.FOLLICULAR,
                activePeriod = null,
                latestPeriodStart = null,
                nextPeriodStart = null,
                daysUntilNextPeriod = null,
                ovulationDate = null,
                fertileStart = null,
                fertileEnd = null,
                isInFertileWindow = false,
                menstrualEndDay = menstrualEndDay,
                follicularEndDay = follicularEndDay,
                ovulationDayNumber = ovulationDayNumber
            )
        }

        val rawDaysSinceStart = latestPeriod.startDate.daysUntil(today) + 1
        val cycleDay = if (rawDaysSinceStart < 1) {
            1
        } else if (rawDaysSinceStart > effectiveCycleLength) {
            ((rawDaysSinceStart - 1) % effectiveCycleLength) + 1
        } else {
            rawDaysSinceStart
        }

        val currentCycleStart = if (rawDaysSinceStart > effectiveCycleLength) {
            val completedCycles = (rawDaysSinceStart - 1) / effectiveCycleLength
            latestPeriod.startDate.plusDays(completedCycles * effectiveCycleLength)
        } else {
            latestPeriod.startDate
        }

        val isOngoingMenstrual = activePeriod != null && today >= activePeriod.startDate &&
            (activePeriod.endDate == null || today <= activePeriod.endDate)

        val currentPhase = when {
            isOngoingMenstrual -> CyclePhase.MENSTRUAL
            cycleDay <= menstrualEndDay && latestPeriod.endDate == null -> CyclePhase.MENSTRUAL
            cycleDay <= follicularEndDay -> CyclePhase.FOLLICULAR
            cycleDay <= ovulationEndDay -> CyclePhase.OVULATION
            else -> CyclePhase.LUTEAL
        }

        val nextPeriodStart = currentCycleStart.plusDays(effectiveCycleLength)
        val daysUntilNextPeriod = today.daysUntil(nextPeriodStart)
        val ovulationDate = currentCycleStart.plusDays(ovulationDayNumber - 1)
        val fertileStart = ovulationDate.plusDays(-5)
        val fertileEnd = ovulationDate.plusDays(1)
        val isInFertileWindow = today >= fertileStart && today <= fertileEnd

        return CycleSnapshot(
            today = today,
            hasHistory = true,
            effectiveCycleLength = effectiveCycleLength,
            effectivePeriodLength = effectivePeriodLength,
            currentCycleDay = cycleDay,
            currentPhase = currentPhase,
            activePeriod = activePeriod,
            latestPeriodStart = latestPeriod.startDate,
            nextPeriodStart = nextPeriodStart,
            daysUntilNextPeriod = daysUntilNextPeriod,
            ovulationDate = ovulationDate,
            fertileStart = fertileStart,
            fertileEnd = fertileEnd,
            isInFertileWindow = isInFertileWindow,
            menstrualEndDay = menstrualEndDay,
            follicularEndDay = follicularEndDay,
            ovulationDayNumber = ovulationDayNumber
        )
    }

    fun markerForDate(
        date: CycleDate,
        periods: List<PeriodSpan>,
        dailyLogsByDate: Map<String, DayLogSummary>,
        snapshot: CycleSnapshot
    ): CalendarDayMarker {
        // 1. Check explicit logged flow or logged period spans
        val log = dailyLogsByDate[date.toIsoString()]
        if (log != null && log.flow != FlowIntensity.NONE) {
            return CalendarDayMarker.LOGGED_PERIOD
        }

        for (span in periods) {
            val end = span.endDate ?: span.startDate.plusDays(snapshot.effectivePeriodLength - 1)
            if (date >= span.startDate && date <= end) {
                return CalendarDayMarker.LOGGED_PERIOD
            }
        }

        val anchorStart = snapshot.latestPeriodStart ?: return CalendarDayMarker.NONE
        if (date < anchorStart) return CalendarDayMarker.NONE

        // Project across future cycles (up to 6 months ahead)
        val cycleLen = snapshot.effectiveCycleLength
        val periodLen = snapshot.effectivePeriodLength
        val daysFromAnchor = anchorStart.daysUntil(date)
        val cycleIndex = daysFromAnchor / cycleLen
        if (cycleIndex < 0 || cycleIndex > 12) return CalendarDayMarker.NONE

        val projectedCycleStart = anchorStart.plusDays(cycleIndex * cycleLen)
        val dayInProjectedCycle = projectedCycleStart.daysUntil(date) + 1
        val ovulationDay = snapshot.ovulationDayNumber

        return when {
            cycleIndex >= 1 && dayInProjectedCycle in 1..periodLen -> CalendarDayMarker.PREDICTED_PERIOD
            dayInProjectedCycle == ovulationDay -> CalendarDayMarker.OVULATION_DAY
            dayInProjectedCycle in (ovulationDay - 5)..(ovulationDay + 1) -> CalendarDayMarker.FERTILE_WINDOW
            else -> CalendarDayMarker.NONE
        }
    }

    fun phaseForDate(
        date: CycleDate,
        periods: List<PeriodSpan>,
        snapshot: CycleSnapshot
    ): Pair<Int?, CyclePhase?> {
        val sorted = periods.sortedBy { it.startDate }
        val prior = sorted.lastOrNull { it.startDate <= date } ?: return null to null
        val diff = prior.startDate.daysUntil(date) + 1
        val cycleLen = snapshot.effectiveCycleLength
        val cycleDay = ((diff - 1) % cycleLen) + 1
        val end = prior.endDate
        val inLoggedPeriod = if (end != null) {
            date >= prior.startDate && date <= end
        } else {
            diff in 1..snapshot.effectivePeriodLength
        }
        val phase = when {
            inLoggedPeriod -> CyclePhase.MENSTRUAL
            cycleDay <= snapshot.menstrualEndDay -> CyclePhase.MENSTRUAL
            cycleDay <= snapshot.follicularEndDay -> CyclePhase.FOLLICULAR
            cycleDay <= snapshot.ovulationDayNumber + 1 -> CyclePhase.OVULATION
            else -> CyclePhase.LUTEAL
        }
        return cycleDay to phase
    }
}
