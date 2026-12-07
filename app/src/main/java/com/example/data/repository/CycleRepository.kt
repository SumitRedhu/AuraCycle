package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.backup.AuraCycleBackup
import com.example.data.backup.BackupSerializer
import com.example.data.local.AuraCycleDao
import com.example.data.local.AuraCycleDatabase
import com.example.data.local.DailyLogEntity
import com.example.data.local.PeriodCycleEntity
import com.example.data.preferences.UserPreferences
import com.example.data.preferences.UserPreferencesRepository
import com.example.domain.CycleDate
import com.example.domain.DayLogSummary
import com.example.domain.DischargeType
import com.example.domain.EnergyLevel
import com.example.domain.FlowIntensity
import com.example.domain.MoodType
import com.example.domain.PeriodSpan
import com.example.domain.SymptomType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class CycleRepository(
    private val database: AuraCycleDatabase,
    private val prefsRepo: UserPreferencesRepository
) {
    private val dao: AuraCycleDao = database.auraCycleDao()

    val periodsFlow: Flow<List<PeriodSpan>> = dao.observePeriods().map { list ->
        list.mapNotNull { it.toDomainOrNull() }
    }

    val dailyLogsFlow: Flow<Map<String, DayLogSummary>> = dao.observeAllDailyLogs().map { list ->
        list.mapNotNull { it.toDomainOrNull() }.associateBy { it.date.toIsoString() }
    }

    val preferencesFlow: Flow<UserPreferences> = prefsRepo.preferencesFlow

    suspend fun getCurrentPreferences(): UserPreferences = prefsRepo.getCurrentPreferences()

    suspend fun startPeriod(date: CycleDate) {
        val existing = dao.getAllPeriods().mapNotNull { it.toDomainOrNull() }
        val covering = existing.firstOrNull { span ->
            val end = span.endDate ?: span.startDate.plusDays(6)
            date >= span.startDate && date <= end
        }
        if (covering != null) return

        existing.filter { it.endDate == null && it.startDate < date }.forEach { openSpan ->
            dao.updatePeriod(
                PeriodCycleEntity(
                    id = openSpan.id,
                    startDate = openSpan.startDate.toIsoString(),
                    endDate = openSpan.startDate.plusDays(4).toIsoString()
                )
            )
        }

        dao.insertPeriod(
            PeriodCycleEntity(
                startDate = date.toIsoString(),
                endDate = null
            )
        )

        val iso = date.toIsoString()
        val log = dao.getDailyLog(iso)
        if (log == null) {
            dao.upsertDailyLog(DailyLogEntity(date = iso, flow = FlowIntensity.MEDIUM.name))
        } else if (FlowIntensity.fromName(log.flow) == FlowIntensity.NONE) {
            dao.upsertDailyLog(log.copy(flow = FlowIntensity.MEDIUM.name))
        }
    }

    suspend fun endPeriod(periodId: Long, startDate: CycleDate, endDate: CycleDate) {
        val clampedEnd = if (endDate < startDate) startDate else endDate
        dao.updatePeriod(
            PeriodCycleEntity(
                id = periodId,
                startDate = startDate.toIsoString(),
                endDate = clampedEnd.toIsoString()
            )
        )
    }

    suspend fun updatePeriodRange(periodId: Long, startDate: CycleDate, endDate: CycleDate?) {
        val safeEnd = endDate?.let { if (it < startDate) startDate else it }
        dao.updatePeriod(
            PeriodCycleEntity(
                id = periodId,
                startDate = startDate.toIsoString(),
                endDate = safeEnd?.toIsoString()
            )
        )
    }

    suspend fun deletePeriod(periodId: Long) {
        dao.deletePeriodById(periodId)
    }

    suspend fun togglePeriodDay(date: CycleDate) {
        val all = dao.getAllPeriods().mapNotNull { it.toDomainOrNull() }
        val matching = all.firstOrNull { span ->
            val effectiveEnd = span.endDate ?: span.startDate.plusDays(4)
            date >= span.startDate && date <= effectiveEnd
        }

        if (matching == null) {
            startPeriod(date)
        } else if (date == matching.startDate && (matching.endDate == null || matching.endDate == matching.startDate)) {
            dao.deletePeriodById(matching.id)
            val iso = date.toIsoString()
            val log = dao.getDailyLog(iso)
            if (log != null) {
                dao.upsertDailyLog(log.copy(flow = FlowIntensity.NONE.name))
            }
        } else if (date == matching.startDate) {
            dao.updatePeriod(
                PeriodCycleEntity(
                    id = matching.id,
                    startDate = matching.startDate.plusDays(1).toIsoString(),
                    endDate = matching.endDate?.toIsoString()
                )
            )
        } else {
            dao.updatePeriod(
                PeriodCycleEntity(
                    id = matching.id,
                    startDate = matching.startDate.toIsoString(),
                    endDate = date.plusDays(-1).toIsoString()
                )
            )
        }
    }

    suspend fun saveDailyLog(
        date: CycleDate,
        flow: FlowIntensity,
        mood: MoodType?,
        symptoms: Set<SymptomType>,
        waterGlasses: Int,
        pillTaken: Boolean,
        note: String,
        energy: EnergyLevel? = null,
        discharge: DischargeType? = null
    ) {
        val iso = date.toIsoString()
        dao.upsertDailyLog(
            DailyLogEntity(
                date = iso,
                flow = flow.name,
                mood = mood?.name,
                symptomsCsv = SymptomType.toCsv(symptoms),
                waterGlasses = waterGlasses.coerceIn(0, 20),
                pillTaken = pillTaken,
                note = note.take(400),
                energy = energy?.name,
                discharge = discharge?.name
            )
        )
        if (flow != FlowIntensity.NONE) {
            val all = dao.getAllPeriods().mapNotNull { it.toDomainOrNull() }
            val covered = all.any { span ->
                val end = span.endDate ?: span.startDate.plusDays(6)
                date >= span.startDate && date <= end
            }
            if (!covered) {
                val adjacentPrev = all.firstOrNull { span ->
                    val end = span.endDate ?: span.startDate
                    end.daysUntil(date) == 1 && span.startDate.daysUntil(date) <= 10
                }
                if (adjacentPrev != null) {
                    dao.updatePeriod(
                        PeriodCycleEntity(
                            id = adjacentPrev.id,
                            startDate = adjacentPrev.startDate.toIsoString(),
                            endDate = date.toIsoString()
                        )
                    )
                } else {
                    dao.insertPeriod(PeriodCycleEntity(startDate = iso, endDate = null))
                }
            }
        }
    }

    suspend fun adjustWater(date: CycleDate, delta: Int) {
        val iso = date.toIsoString()
        val current = dao.getDailyLog(iso) ?: DailyLogEntity(date = iso)
        val updated = (current.waterGlasses + delta).coerceIn(0, 20)
        dao.upsertDailyLog(current.copy(waterGlasses = updated))
    }

    suspend fun togglePillTaken(date: CycleDate) {
        val iso = date.toIsoString()
        val current = dao.getDailyLog(iso) ?: DailyLogEntity(date = iso)
        dao.upsertDailyLog(current.copy(pillTaken = !current.pillTaken))
    }

    suspend fun updateCycleSettings(cycleLength: Int, periodLength: Int, waterGoal: Int) {
        prefsRepo.updateCycleSettings(cycleLength, periodLength, waterGoal)
    }

    suspend fun updatePillReminder(enabled: Boolean, hour: Int, minute: Int, label: String) {
        prefsRepo.updatePillReminder(enabled, hour, minute, label)
    }

    suspend fun completeOnboarding(
        lastPeriodStart: CycleDate?,
        cycleLength: Int,
        periodLength: Int
    ) {
        val currentPrefs = prefsRepo.getCurrentPreferences()
        prefsRepo.updateCycleSettings(cycleLength, periodLength, currentPrefs.waterGoalGlasses)
        if (lastPeriodStart != null) {
            val today = CycleDate.today()
            val expectedEnd = lastPeriodStart.plusDays(periodLength.coerceIn(2, 10) - 1)
            val resolvedEnd = if (expectedEnd < today) expectedEnd else null
            val existing = dao.getAllPeriods().mapNotNull { it.toDomainOrNull() }
            val alreadyCovers = existing.any { it.startDate == lastPeriodStart }
            if (!alreadyCovers) {
                dao.insertPeriod(
                    PeriodCycleEntity(
                        startDate = lastPeriodStart.toIsoString(),
                        endDate = resolvedEnd?.toIsoString()
                    )
                )
            }
        }
        prefsRepo.setOnboardingCompleted(true)
    }

    suspend fun skipOnboarding() {
        prefsRepo.setOnboardingCompleted(true)
    }

    suspend fun setPin(pin: String) {
        prefsRepo.setPin(pin)
    }

    suspend fun setBiometricEnabled(enabled: Boolean) {
        prefsRepo.setBiometricEnabled(enabled)
    }

    suspend fun disablePin() {
        prefsRepo.disablePin()
    }

    suspend fun exportBackupJson(): String {
        val periods = dao.getAllPeriods()
        val logs = dao.getAllDailyLogs()
        val prefs = prefsRepo.getCurrentPreferences()
        return BackupSerializer.encode(periods, logs, prefs)
    }

    suspend fun restoreBackup(backup: AuraCycleBackup) {
        database.withTransaction {
            dao.deleteAllPeriods()
            dao.deleteAllDailyLogs()
            dao.insertPeriods(
                backup.periods.map {
                    PeriodCycleEntity(startDate = it.startDate, endDate = it.endDate)
                }
            )
            dao.upsertDailyLogs(
                backup.dailyLogs.map {
                    DailyLogEntity(
                        date = it.date,
                        flow = FlowIntensity.fromName(it.flow).name,
                        mood = MoodType.fromNameOrNull(it.mood)?.name,
                        symptomsCsv = SymptomType.toCsv(SymptomType.parseCsv(it.symptomsCsv)),
                        waterGlasses = it.waterGlasses.coerceIn(0, 20),
                        pillTaken = it.pillTaken,
                        note = it.note.take(400),
                        energy = EnergyLevel.fromNameOrNull(it.energy)?.name,
                        discharge = DischargeType.fromNameOrNull(it.discharge)?.name
                    )
                }
            )
        }
        prefsRepo.restorePreferences(
            defaultCycleLength = backup.preferences.defaultCycleLength,
            defaultPeriodLength = backup.preferences.defaultPeriodLength,
            waterGoalGlasses = backup.preferences.waterGoalGlasses,
            pillReminderEnabled = backup.preferences.pillReminderEnabled,
            pillReminderHour = backup.preferences.pillReminderHour,
            pillReminderMinute = backup.preferences.pillReminderMinute,
            pillReminderLabel = backup.preferences.pillReminderLabel,
            onboardingCompleted = backup.preferences.onboardingCompleted || backup.periods.isNotEmpty()
        )
    }
}
