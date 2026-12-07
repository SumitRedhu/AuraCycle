package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.backup.AuraCycleBackup
import com.example.data.backup.BackupSerializer
import com.example.data.local.AuraCycleDatabase
import com.example.data.preferences.PinHasher
import com.example.data.preferences.UserPreferences
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.CycleRepository
import com.example.domain.CycleCalculator
import com.example.domain.CycleDate
import com.example.domain.CycleInsightsCalculator
import com.example.domain.CycleInsightsSummary
import com.example.domain.CyclePhase
import com.example.domain.CycleSnapshot
import com.example.domain.DayLogSummary
import com.example.domain.DischargeType
import com.example.domain.EnergyLevel
import com.example.domain.FlowIntensity
import com.example.domain.MoodType
import com.example.domain.PeriodSpan
import com.example.domain.SymptomType
import com.example.notifications.PillReminderScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class AuraCycleUiState(
    val isReady: Boolean = false,
    val today: CycleDate = CycleDate.today(),
    val selectedDate: CycleDate = CycleDate.today(),
    val visibleMonthYear: Pair<Int, Int> = CycleDate.today().year to CycleDate.today().month,
    val periods: List<PeriodSpan> = emptyList(),
    val dailyLogsByDate: Map<String, DayLogSummary> = emptyMap(),
    val preferences: UserPreferences = UserPreferences(),
    val snapshot: CycleSnapshot = CycleCalculator.computeSnapshot(
        today = CycleDate.today(),
        periods = emptyList(),
        defaultCycleLength = 28,
        defaultPeriodLength = 5
    ),
    val insights: CycleInsightsSummary = CycleInsightsCalculator.computeInsights(
        today = CycleDate.today(),
        periods = emptyList(),
        dailyLogsByDate = emptyMap(),
        snapshot = CycleCalculator.computeSnapshot(
            today = CycleDate.today(),
            periods = emptyList(),
            defaultCycleLength = 28,
            defaultPeriodLength = 5
        ),
        waterGoalGlasses = 8
    ),
    val selectedPhaseTab: CyclePhase = CyclePhase.FOLLICULAR,
    val selectedInsightsPhase: CyclePhase? = null,
    val selectedCycleBarIndex: Int? = null,
    val showOnboarding: Boolean = false,
    val pendingRestoreBackup: AuraCycleBackup? = null,
    val isLocked: Boolean = false,
    val pinEntry: String = "",
    val pinError: String? = null,
    val statusMessage: String? = null
)

class AuraCycleViewModel @JvmOverloads constructor(
    application: Application
) : AndroidViewModel(application) {

    private val repository = CycleRepository(
        database = AuraCycleDatabase.getInstance(application),
        prefsRepo = UserPreferencesRepository(application)
    )

    private data class EphemeralUiState(
        val selectedDate: CycleDate = CycleDate.today(),
        val visibleYear: Int = CycleDate.today().year,
        val visibleMonth: Int = CycleDate.today().month,
        val selectedPhaseOverride: CyclePhase? = null,
        val selectedInsightsPhase: CyclePhase? = null,
        val selectedCycleBarIndex: Int? = null,
        val pendingRestoreBackup: AuraCycleBackup? = null,
        val unlockedSession: Boolean = false,
        val pinEntry: String = "",
        val pinError: String? = null,
        val statusMessage: String? = null
    )

    private val ephemeralState = MutableStateFlow(EphemeralUiState())

    init {
        viewModelScope.launch(Dispatchers.IO) {
            val prefs = repository.getCurrentPreferences()
            if (prefs.pillReminderEnabled) {
                PillReminderScheduler.scheduleDailyReminder(
                    context = getApplication(),
                    hour = prefs.pillReminderHour,
                    minute = prefs.pillReminderMinute,
                    label = prefs.pillReminderLabel
                )
            }
        }
    }

    val uiState: StateFlow<AuraCycleUiState> = combine(
        repository.periodsFlow,
        repository.dailyLogsFlow,
        repository.preferencesFlow,
        ephemeralState
    ) { periods, logs, prefs, local ->
        val today = CycleDate.today()
        val snapshot = CycleCalculator.computeSnapshot(
            today = today,
            periods = periods,
            defaultCycleLength = prefs.defaultCycleLength,
            defaultPeriodLength = prefs.defaultPeriodLength
        )
        val insights = CycleInsightsCalculator.computeInsights(
            today = today,
            periods = periods,
            dailyLogsByDate = logs,
            snapshot = snapshot,
            waterGoalGlasses = prefs.waterGoalGlasses
        )
        val shouldLock = prefs.pinEnabled && !local.unlockedSession
        val showOnboarding = !prefs.onboardingCompleted && periods.isEmpty()
        AuraCycleUiState(
            isReady = true,
            today = today,
            selectedDate = local.selectedDate,
            visibleMonthYear = local.visibleYear to local.visibleMonth,
            periods = periods,
            dailyLogsByDate = logs,
            preferences = prefs,
            snapshot = snapshot,
            insights = insights,
            selectedPhaseTab = local.selectedPhaseOverride ?: snapshot.currentPhase,
            selectedInsightsPhase = local.selectedInsightsPhase,
            selectedCycleBarIndex = local.selectedCycleBarIndex,
            showOnboarding = showOnboarding,
            pendingRestoreBackup = local.pendingRestoreBackup,
            isLocked = shouldLock,
            pinEntry = local.pinEntry,
            pinError = local.pinError,
            statusMessage = local.statusMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = AuraCycleUiState()
    )

    fun selectPhaseTab(phase: CyclePhase) {
        ephemeralState.update { it.copy(selectedPhaseOverride = phase) }
    }

    fun selectInsightsPhase(phase: CyclePhase?) {
        ephemeralState.update { it.copy(selectedInsightsPhase = phase) }
    }

    fun selectCycleBar(index: Int) {
        ephemeralState.update { state ->
            val next = if (state.selectedCycleBarIndex == index) null else index
            state.copy(selectedCycleBarIndex = next)
        }
    }

    fun selectDate(date: CycleDate) {
        ephemeralState.update {
            it.copy(
                selectedDate = date,
                visibleYear = date.year,
                visibleMonth = date.month
            )
        }
    }

    fun shiftMonth(deltaMonths: Int) {
        ephemeralState.update { state ->
            var month = state.visibleMonth + deltaMonths
            var year = state.visibleYear
            while (month > 12) {
                month -= 12
                year += 1
            }
            while (month < 1) {
                month += 12
                year -= 1
            }
            state.copy(visibleYear = year, visibleMonth = month)
        }
    }

    fun jumpToToday() {
        val today = CycleDate.today()
        ephemeralState.update {
            it.copy(
                selectedDate = today,
                visibleYear = today.year,
                visibleMonth = today.month
            )
        }
    }

    fun startPeriodOnDate(date: CycleDate) {
        viewModelScope.launch {
            repository.startPeriod(date)
            showMessage("Period logged from ${date.formattedReadable()}")
        }
    }

    fun endActivePeriod(span: PeriodSpan, endDate: CycleDate) {
        viewModelScope.launch {
            repository.endPeriod(span.id, span.startDate, endDate)
            showMessage("Period ended on ${endDate.formattedReadable()}")
        }
    }

    fun togglePeriodOnDate(date: CycleDate) {
        viewModelScope.launch {
            repository.togglePeriodDay(date)
        }
    }

    fun updatePeriodRange(periodId: Long, startDate: CycleDate, endDate: CycleDate?) {
        viewModelScope.launch {
            repository.updatePeriodRange(periodId, startDate, endDate)
            showMessage("Cycle dates updated")
        }
    }

    fun deletePeriod(periodId: Long) {
        viewModelScope.launch {
            repository.deletePeriod(periodId)
            showMessage("Cycle entry removed")
        }
    }

    fun saveDailyLog(
        date: CycleDate,
        flow: FlowIntensity,
        mood: MoodType?,
        symptoms: Set<SymptomType>,
        waterGlasses: Int,
        pillTaken: Boolean,
        note: String,
        energy: EnergyLevel?,
        discharge: DischargeType?,
        feedback: String? = null
    ) {
        viewModelScope.launch {
            repository.saveDailyLog(
                date = date,
                flow = flow,
                mood = mood,
                symptoms = symptoms,
                waterGlasses = waterGlasses,
                pillTaken = pillTaken,
                note = note,
                energy = energy,
                discharge = discharge
            )
            if (feedback != null) showMessage(feedback)
        }
    }

    fun adjustWater(date: CycleDate, delta: Int) {
        viewModelScope.launch {
            repository.adjustWater(date, delta)
        }
    }

    fun togglePillTaken(date: CycleDate) {
        viewModelScope.launch {
            repository.togglePillTaken(date)
        }
    }

    fun updateCycleSettings(cycleLength: Int, periodLength: Int, waterGoal: Int) {
        viewModelScope.launch {
            repository.updateCycleSettings(cycleLength, periodLength, waterGoal)
        }
    }

    fun updatePillReminder(enabled: Boolean, hour: Int, minute: Int, label: String) {
        viewModelScope.launch {
            val cleanLabel = label.trim().ifBlank { "Daily Pill" }
            repository.updatePillReminder(enabled, hour, minute, cleanLabel)
            val app = getApplication<Application>()
            if (enabled) {
                PillReminderScheduler.scheduleDailyReminder(app, hour, minute, cleanLabel)
                showMessage("Daily reminder set for %02d:%02d".format(hour, minute))
            } else {
                PillReminderScheduler.cancelDailyReminder(app)
                showMessage("Pill reminder paused")
            }
        }
    }

    fun sendTestPillNotification(label: String) {
        val app = getApplication<Application>()
        PillReminderScheduler.postNotification(app, label.ifBlank { "Daily Pill" })
        showMessage("Test reminder sent")
    }

    fun exportBackupToUri(uri: Uri) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val json = repository.exportBackupJson()
                    val resolver = getApplication<Application>().contentResolver
                    resolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    } ?: error("Unable to open backup destination")
                }
            }
            result.fold(
                onSuccess = { showMessage("Backup exported safely") },
                onFailure = { showMessage("Could not export backup: ${it.localizedMessage ?: "error"}") }
            )
        }
    }

    fun prepareRestoreFromUri(uri: Uri) {
        viewModelScope.launch {
            val parsed = withContext(Dispatchers.IO) {
                runCatching {
                    val resolver = getApplication<Application>().contentResolver
                    val raw = resolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                        it.readText()
                    } ?: error("Unable to read backup file")
                    BackupSerializer.decode(raw).getOrThrow()
                }
            }
            parsed.fold(
                onSuccess = { backup ->
                    ephemeralState.update { it.copy(pendingRestoreBackup = backup) }
                },
                onFailure = { err ->
                    showMessage("Invalid backup file: ${err.localizedMessage ?: "unsupported format"}")
                }
            )
        }
    }

    fun confirmRestoreBackup() {
        val backup = uiState.value.pendingRestoreBackup ?: return
        viewModelScope.launch {
            val result = runCatching { repository.restoreBackup(backup) }
            ephemeralState.update { it.copy(pendingRestoreBackup = null, selectedCycleBarIndex = null) }
            result.fold(
                onSuccess = {
                    val app = getApplication<Application>()
                    val prefs = backup.preferences
                    if (prefs.pillReminderEnabled) {
                        PillReminderScheduler.scheduleDailyReminder(
                            app,
                            prefs.pillReminderHour,
                            prefs.pillReminderMinute,
                            prefs.pillReminderLabel
                        )
                    } else {
                        PillReminderScheduler.cancelDailyReminder(app)
                    }
                    showMessage("Restored ${backup.periods.size} cycles & ${backup.dailyLogs.size} logs")
                },
                onFailure = {
                    showMessage("Restore failed: ${it.localizedMessage ?: "error"}")
                }
            )
        }
    }

    fun dismissRestoreBackup() {
        ephemeralState.update { it.copy(pendingRestoreBackup = null) }
    }

    fun completeOnboarding(lastPeriodStart: CycleDate?, cycleLength: Int, periodLength: Int) {
        viewModelScope.launch {
            repository.completeOnboarding(lastPeriodStart, cycleLength, periodLength)
            if (lastPeriodStart != null) {
                showMessage("Cycle wheel ready from ${lastPeriodStart.formattedReadable()}")
            }
        }
    }

    fun skipOnboarding() {
        viewModelScope.launch {
            repository.skipOnboarding()
        }
    }

    fun setPin(pin: String) {
        viewModelScope.launch {
            repository.setPin(pin)
            ephemeralState.update {
                it.copy(
                    unlockedSession = true,
                    pinEntry = "",
                    pinError = null,
                    statusMessage = "4-digit PIN lock enabled"
                )
            }
        }
    }

    fun setBiometricEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setBiometricEnabled(enabled)
            showMessage(if (enabled) "Fingerprint unlock enabled" else "Fingerprint unlock turned off")
        }
    }

    fun disablePin() {
        viewModelScope.launch {
            repository.disablePin()
            ephemeralState.update {
                it.copy(
                    unlockedSession = false,
                    pinEntry = "",
                    pinError = null,
                    statusMessage = "PIN lock removed"
                )
            }
        }
    }

    fun lockAppNow() {
        if (uiState.value.preferences.pinEnabled) {
            ephemeralState.update {
                it.copy(unlockedSession = false, pinEntry = "", pinError = null)
            }
        }
    }

    fun unlockWithBiometrics() {
        ephemeralState.update {
            it.copy(unlockedSession = true, pinEntry = "", pinError = null)
        }
    }

    fun onBiometricError(message: String) {
        ephemeralState.update {
            it.copy(pinError = message)
        }
    }

    fun buildClinicalSummaryText(): String {
        val state = uiState.value
        return CycleInsightsCalculator.formatClinicalSummary(
            today = state.today,
            snapshot = state.snapshot,
            insights = state.insights,
            periods = state.periods
        )
    }

    fun onPinDigitPressed(digit: Char) {
        val currentState = uiState.value
        val currentEntry = currentState.pinEntry
        if (currentEntry.length >= 4) return

        val nextEntry = currentEntry + digit
        if (nextEntry.length < 4) {
            ephemeralState.update { it.copy(pinEntry = nextEntry, pinError = null) }
        } else {
            val valid = PinHasher.verify(
                pin = nextEntry,
                salt = currentState.preferences.pinSalt,
                expectedHash = currentState.preferences.pinHash
            )
            if (valid) {
                ephemeralState.update {
                    it.copy(unlockedSession = true, pinEntry = "", pinError = null)
                }
            } else {
                ephemeralState.update {
                    it.copy(pinEntry = "", pinError = "Incorrect PIN. Try again.")
                }
            }
        }
    }

    fun onPinBackspace() {
        ephemeralState.update {
            it.copy(
                pinEntry = it.pinEntry.dropLast(1),
                pinError = null
            )
        }
    }

    fun clearStatusMessage() {
        ephemeralState.update { it.copy(statusMessage = null) }
    }

    private fun showMessage(msg: String) {
        ephemeralState.update { it.copy(statusMessage = msg) }
    }
}
