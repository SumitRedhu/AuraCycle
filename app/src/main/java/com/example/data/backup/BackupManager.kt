package com.example.data.backup

import com.example.data.local.DailyLogEntity
import com.example.data.local.PeriodCycleEntity
import com.example.data.preferences.UserPreferences
import com.example.domain.CycleDate
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class BackupPeriod(
    val startDate: String,
    val endDate: String? = null
)

@Serializable
data class BackupDailyLog(
    val date: String,
    val flow: String,
    val mood: String? = null,
    val symptomsCsv: String = "",
    val waterGlasses: Int = 0,
    val pillTaken: Boolean = false,
    val note: String = "",
    val energy: String? = null,
    val discharge: String? = null
)

@Serializable
data class BackupPreferences(
    val defaultCycleLength: Int = 28,
    val defaultPeriodLength: Int = 5,
    val waterGoalGlasses: Int = 8,
    val pillReminderEnabled: Boolean = false,
    val pillReminderHour: Int = 8,
    val pillReminderMinute: Int = 30,
    val pillReminderLabel: String = "Daily Pill",
    val onboardingCompleted: Boolean = false
)

@Serializable
data class AuraCycleBackup(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val exportedAt: String,
    val periods: List<BackupPeriod> = emptyList(),
    val dailyLogs: List<BackupDailyLog> = emptyList(),
    val preferences: BackupPreferences = BackupPreferences()
) {
    companion object {
        const val CURRENT_SCHEMA_VERSION = 2
    }
}

object BackupSerializer {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encode(
        periods: List<PeriodCycleEntity>,
        dailyLogs: List<DailyLogEntity>,
        preferences: UserPreferences,
        exportedAtDate: CycleDate = CycleDate.today()
    ): String {
        val payload = AuraCycleBackup(
            schemaVersion = AuraCycleBackup.CURRENT_SCHEMA_VERSION,
            exportedAt = exportedAtDate.toIsoString(),
            periods = periods.map { BackupPeriod(startDate = it.startDate, endDate = it.endDate) },
            dailyLogs = dailyLogs.map {
                BackupDailyLog(
                    date = it.date,
                    flow = it.flow,
                    mood = it.mood,
                    symptomsCsv = it.symptomsCsv,
                    waterGlasses = it.waterGlasses,
                    pillTaken = it.pillTaken,
                    note = it.note,
                    energy = it.energy,
                    discharge = it.discharge
                )
            },
            preferences = BackupPreferences(
                defaultCycleLength = preferences.defaultCycleLength,
                defaultPeriodLength = preferences.defaultPeriodLength,
                waterGoalGlasses = preferences.waterGoalGlasses,
                pillReminderEnabled = preferences.pillReminderEnabled,
                pillReminderHour = preferences.pillReminderHour,
                pillReminderMinute = preferences.pillReminderMinute,
                pillReminderLabel = preferences.pillReminderLabel,
                onboardingCompleted = preferences.onboardingCompleted
            )
        )
        return json.encodeToString(payload)
    }

    fun decode(rawJson: String): Result<AuraCycleBackup> = runCatching {
        val parsed = json.decodeFromString<AuraCycleBackup>(rawJson)
        require(parsed.schemaVersion in 1..AuraCycleBackup.CURRENT_SCHEMA_VERSION) {
            "Unsupported backup schema version ${parsed.schemaVersion}."
        }
        val validPeriods = parsed.periods.filter { p ->
            CycleDate.parseOrNull(p.startDate) != null &&
                (p.endDate == null || CycleDate.parseOrNull(p.endDate) != null)
        }
        val validLogs = parsed.dailyLogs.filter { l ->
            CycleDate.parseOrNull(l.date) != null
        }
        parsed.copy(periods = validPeriods, dailyLogs = validLogs)
    }
}
