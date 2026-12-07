package com.example.domain

import kotlin.math.roundToInt

data class CycleLengthPoint(
    val label: String,
    val startDateReadable: String,
    val cycleLengthDays: Int,
    val periodLengthDays: Int?
)

data class LabelCount(
    val label: String,
    val count: Int,
    val fraction: Float
)

data class CycleInsightsSummary(
    val totalLoggedPeriods: Int,
    val averageCycleLength: Int?,
    val averagePeriodLength: Int?,
    val cycleVariationDays: Int?,
    val cycleRegularityNote: String?,
    val cycleHistoryPoints: List<CycleLengthPoint>,
    val symptomCountsByPhase: Map<CyclePhase?, List<LabelCount>>,
    val moodCountsByPhase: Map<CyclePhase?, List<LabelCount>>,
    val energyCountsByPhase: Map<CyclePhase?, List<LabelCount>>,
    val dischargeCountsByPhase: Map<CyclePhase?, List<LabelCount>>,
    val hydrationGoalHitDays: Int,
    val pillTakenDays: Int,
    val loggedDaysLast30: Int
)

object CycleInsightsCalculator {

    fun computeInsights(
        today: CycleDate,
        periods: List<PeriodSpan>,
        dailyLogsByDate: Map<String, DayLogSummary>,
        snapshot: CycleSnapshot,
        waterGoalGlasses: Int
    ): CycleInsightsSummary {
        val sortedPeriods = periods.sortedBy { it.startDate }

        val cyclePoints = sortedPeriods.zipWithNext { current, next ->
            val len = current.startDate.daysUntil(next.startDate)
            if (len in 18..50) {
                val flowDays = current.endDate?.let { current.startDate.daysUntil(it) + 1 }
                    ?.takeIf { it in 1..12 }
                CycleLengthPoint(
                    label = "${current.startDate.shortMonthName()} ${current.startDate.day}",
                    startDateReadable = current.startDate.formattedReadable(),
                    cycleLengthDays = len,
                    periodLengthDays = flowDays
                )
            } else {
                null
            }
        }.filterNotNull()

        val recentCyclePoints = cyclePoints.takeLast(8)
        val averageCycleLength = if (cyclePoints.isNotEmpty()) {
            cyclePoints.map { it.cycleLengthDays }.average().roundToInt()
        } else {
            null
        }

        val cycleVariationDays = if (cyclePoints.size >= 2) {
            val maxLen = cyclePoints.maxOf { it.cycleLengthDays }
            val minLen = cyclePoints.minOf { it.cycleLengthDays }
            maxLen - minLen
        } else if (cyclePoints.size == 1) {
            0
        } else {
            null
        }

        val cycleRegularityNote = when {
            cycleVariationDays == null -> null
            cycleVariationDays > 7 ->
                "Cycle lengths varied by $cycleVariationDays days across logged starts; prediction dates may shift naturally."
            cyclePoints.size >= 2 ->
                "Cycles fall within a steady ±${cycleVariationDays}d range."
            else -> null
        }

        val periodLengths = sortedPeriods.mapNotNull { span ->
            span.endDate?.let { span.startDate.daysUntil(it) + 1 }
        }.filter { it in 1..12 }

        val averagePeriodLength = if (periodLengths.isNotEmpty()) {
            periodLengths.average().roundToInt()
        } else {
            null
        }

        // Group symptoms, moods, energy, and discharge across All Phases (null) + each individual CyclePhase
        val phaseBucketsSymptoms = mutableMapOf<CyclePhase?, MutableMap<SymptomType, Int>>()
        val phaseBucketsMoods = mutableMapOf<CyclePhase?, MutableMap<MoodType, Int>>()
        val phaseBucketsEnergy = mutableMapOf<CyclePhase?, MutableMap<EnergyLevel, Int>>()
        val phaseBucketsDischarge = mutableMapOf<CyclePhase?, MutableMap<DischargeType, Int>>()
        val phaseFilterKeys: List<CyclePhase?> = listOf(null) + CyclePhase.entries
        phaseFilterKeys.forEach { key ->
            phaseBucketsSymptoms[key] = mutableMapOf()
            phaseBucketsMoods[key] = mutableMapOf()
            phaseBucketsEnergy[key] = mutableMapOf()
            phaseBucketsDischarge[key] = mutableMapOf()
        }

        dailyLogsByDate.values.forEach { log ->
            val (_, phase) = CycleCalculator.phaseForDate(log.date, sortedPeriods, snapshot)
            val targetKeys: List<CyclePhase?> = if (phase != null) listOf(null, phase) else listOf(null)

            log.symptoms.forEach { symptom ->
                targetKeys.forEach { bucketKey ->
                    val map = phaseBucketsSymptoms.getValue(bucketKey)
                    map[symptom] = (map[symptom] ?: 0) + 1
                }
            }

            log.mood?.let { mood ->
                targetKeys.forEach { bucketKey ->
                    val map = phaseBucketsMoods.getValue(bucketKey)
                    map[mood] = (map[mood] ?: 0) + 1
                }
            }

            log.energy?.let { energy ->
                targetKeys.forEach { bucketKey ->
                    val map = phaseBucketsEnergy.getValue(bucketKey)
                    map[energy] = (map[energy] ?: 0) + 1
                }
            }

            log.discharge?.let { discharge ->
                targetKeys.forEach { bucketKey ->
                    val map = phaseBucketsDischarge.getValue(bucketKey)
                    map[discharge] = (map[discharge] ?: 0) + 1
                }
            }
        }

        val symptomCountsByPhase = toFrequencyMap(phaseBucketsSymptoms, maxItems = 6) { it.label }
        val moodCountsByPhase = toFrequencyMap(phaseBucketsMoods, maxItems = 5) { it.label }
        val energyCountsByPhase = toFrequencyMap(phaseBucketsEnergy, maxItems = 3) { it.label }
        val dischargeCountsByPhase = toFrequencyMap(phaseBucketsDischarge, maxItems = 5) { it.label }

        // Trailing 30-day wellness adherence
        val windowStart = today.plusDays(-29)
        val safeGoal = waterGoalGlasses.coerceAtLeast(1)
        var hydrationHits = 0
        var pillHits = 0
        var loggedDaysLast30 = 0

        dailyLogsByDate.values.forEach { log ->
            if (log.date >= windowStart && log.date <= today) {
                if (log.waterGlasses >= safeGoal) hydrationHits++
                if (log.pillTaken) pillHits++
                if (log.flow != FlowIntensity.NONE ||
                    log.mood != null ||
                    log.energy != null ||
                    log.discharge != null ||
                    log.symptoms.isNotEmpty() ||
                    log.waterGlasses > 0 ||
                    log.pillTaken ||
                    log.note.isNotBlank()
                ) {
                    loggedDaysLast30++
                }
            }
        }

        return CycleInsightsSummary(
            totalLoggedPeriods = sortedPeriods.size,
            averageCycleLength = averageCycleLength,
            averagePeriodLength = averagePeriodLength,
            cycleVariationDays = cycleVariationDays,
            cycleRegularityNote = cycleRegularityNote,
            cycleHistoryPoints = recentCyclePoints,
            symptomCountsByPhase = symptomCountsByPhase,
            moodCountsByPhase = moodCountsByPhase,
            energyCountsByPhase = energyCountsByPhase,
            dischargeCountsByPhase = dischargeCountsByPhase,
            hydrationGoalHitDays = hydrationHits,
            pillTakenDays = pillHits,
            loggedDaysLast30 = loggedDaysLast30
        )
    }

    private fun <T> toFrequencyMap(
        buckets: Map<CyclePhase?, Map<T, Int>>,
        maxItems: Int,
        labelOf: (T) -> String
    ): Map<CyclePhase?, List<LabelCount>> {
        return buckets.mapValues { (_, counts) ->
            val sorted = counts.entries
                .sortedWith(compareByDescending<Map.Entry<T, Int>> { it.value }.thenBy { labelOf(it.key) })
                .take(maxItems)
            val topCount = sorted.firstOrNull()?.value?.coerceAtLeast(1) ?: 1
            sorted.map { (item, count) ->
                LabelCount(
                    label = labelOf(item),
                    count = count,
                    fraction = count.toFloat() / topCount.toFloat()
                )
            }
        }
    }

    fun formatClinicalSummary(
        today: CycleDate,
        snapshot: CycleSnapshot,
        insights: CycleInsightsSummary,
        periods: List<PeriodSpan>
    ): String {
        val sortedDesc = periods.sortedByDescending { it.startDate }
        return buildString {
            appendLine("AuraCycle Health Summary (${today.formattedReadable()})")
            appendLine("----------------------------------------")
            if (snapshot.hasHistory) {
                appendLine("Current Cycle Day: Day ${snapshot.currentCycleDay} (${snapshot.currentPhase.shortLabel})")
                snapshot.nextPeriodStart?.let { appendLine("Estimated Next Period: ${it.formattedReadable()}") }
            }
            insights.averageCycleLength?.let { appendLine("Average Cycle Length: $it days") }
            insights.averagePeriodLength?.let { appendLine("Average Period Duration: $it days") }
            insights.cycleVariationDays?.let { appendLine("Cycle Variation: ±$it days") }

            if (sortedDesc.isNotEmpty()) {
                appendLine()
                appendLine("Recent Cycles (Latest ${sortedDesc.take(6).size}):")
                sortedDesc.take(6).forEachIndexed { idx, span ->
                    val range = if (span.endDate != null) {
                        "${span.startDate.formattedReadable()} - ${span.endDate.formattedReadable()}"
                    } else {
                        "Started ${span.startDate.formattedReadable()} (Ongoing)"
                    }
                    val duration = span.endDate?.let { " (${span.startDate.daysUntil(it) + 1}d)" } ?: ""
                    appendLine("${idx + 1}. $range$duration")
                }
            }

            val topSymptoms = insights.symptomCountsByPhase[null].orEmpty().take(5)
            if (topSymptoms.isNotEmpty()) {
                appendLine()
                appendLine("Frequent Symptoms: ${topSymptoms.joinToString(", ") { "${it.label} (${it.count}x)" }}")
            }

            val topMoods = insights.moodCountsByPhase[null].orEmpty().take(4)
            if (topMoods.isNotEmpty()) {
                appendLine("Common Moods: ${topMoods.joinToString(", ") { "${it.label} (${it.count}x)" }}")
            }

            val topEnergy = insights.energyCountsByPhase[null].orEmpty().take(3)
            if (topEnergy.isNotEmpty()) {
                appendLine("Energy Pattern: ${topEnergy.joinToString(", ") { "${it.label} (${it.count}x)" }}")
            }

            val topDischarge = insights.dischargeCountsByPhase[null].orEmpty().take(4)
            if (topDischarge.isNotEmpty()) {
                appendLine("Cervical Fluid: ${topDischarge.joinToString(", ") { "${it.label} (${it.count}x)" }}")
            }
        }.trim()
    }
}
