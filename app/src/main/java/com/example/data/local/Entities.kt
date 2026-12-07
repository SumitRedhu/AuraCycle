package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.domain.CycleDate
import com.example.domain.DayLogSummary
import com.example.domain.DischargeType
import com.example.domain.EnergyLevel
import com.example.domain.FlowIntensity
import com.example.domain.MoodType
import com.example.domain.PeriodSpan
import com.example.domain.SymptomType

@Entity(tableName = "period_cycles")
data class PeriodCycleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val startDate: String,
    val endDate: String? = null
) {
    fun toDomainOrNull(): PeriodSpan? {
        val start = CycleDate.parseOrNull(startDate) ?: return null
        val end = CycleDate.parseOrNull(endDate)
        return PeriodSpan(id = id, startDate = start, endDate = end)
    }
}

@Entity(tableName = "daily_logs")
data class DailyLogEntity(
    @PrimaryKey val date: String,
    val flow: String = FlowIntensity.NONE.name,
    val mood: String? = null,
    val symptomsCsv: String = "",
    val waterGlasses: Int = 0,
    val pillTaken: Boolean = false,
    val note: String = "",
    val energy: String? = null,
    val discharge: String? = null
) {
    fun toDomainOrNull(): DayLogSummary? {
        val parsed = CycleDate.parseOrNull(date) ?: return null
        return DayLogSummary(
            date = parsed,
            flow = FlowIntensity.fromName(flow),
            mood = MoodType.fromNameOrNull(mood),
            symptoms = SymptomType.parseCsv(symptomsCsv),
            waterGlasses = waterGlasses,
            pillTaken = pillTaken,
            note = note,
            energy = EnergyLevel.fromNameOrNull(energy),
            discharge = DischargeType.fromNameOrNull(discharge)
        )
    }
}
