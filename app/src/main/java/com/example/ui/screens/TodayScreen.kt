package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.CycleDate
import com.example.domain.CyclePhase
import com.example.domain.FlowIntensity
import com.example.ui.components.CycleWheel
import com.example.ui.theme.LocalAuraColors
import com.example.ui.viewmodel.AuraCycleUiState

@Composable
fun TodayScreen(
    uiState: AuraCycleUiState,
    onStartPeriodToday: () -> Unit,
    onEndActivePeriod: () -> Unit,
    onCompleteOnboarding: (lastPeriodStart: CycleDate?, cycleLength: Int, periodLength: Int) -> Unit,
    onSkipOnboarding: () -> Unit,
    onSelectPhaseTab: (CyclePhase) -> Unit,
    onAdjustWater: (Int) -> Unit,
    onTogglePillTaken: () -> Unit,
    onOpenDailyLog: () -> Unit,
    onOpenCalendar: () -> Unit,
    onLockApp: () -> Unit,
    modifier: Modifier = Modifier
) {
    val snapshot = uiState.snapshot
    val todayLog = uiState.dailyLogsByDate[uiState.today.toIsoString()]
    val waterGlasses = todayLog?.waterGlasses ?: 0
    val waterGoal = uiState.preferences.waterGoalGlasses
    val pillTaken = todayLog?.pillTaken ?: false
    val auraColors = LocalAuraColors.current

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "AuraCycle",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = uiState.today.formattedReadable(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (uiState.preferences.pinEnabled) {
                        IconButton(
                            onClick = onLockApp,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("lock_now_icon_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = stringResource(R.string.lock_app_cd),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            if (uiState.showOnboarding) {
                item {
                    OnboardingSetupCard(
                        today = uiState.today,
                        defaultCycleLength = uiState.preferences.defaultCycleLength,
                        defaultPeriodLength = uiState.preferences.defaultPeriodLength,
                        onSave = onCompleteOnboarding,
                        onSkip = onSkipOnboarding
                    )
                }
            }

            // Hero Cycle Wheel Card
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ),
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CycleWheel(snapshot = snapshot)

                        Spacer(modifier = Modifier.height(12.dp))

                        if (!snapshot.hasHistory) {
                            Text(
                                text = stringResource(R.string.empty_cycle_cta),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp)
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            val activePeriod = snapshot.activePeriod
                            if (activePeriod != null && activePeriod.endDate == null) {
                                Button(
                                    onClick = onEndActivePeriod,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = auraColors.menstrualAccent
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("end_period_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.WaterDrop,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("End Period")
                                }
                            } else {
                                Button(
                                    onClick = onStartPeriodToday,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = auraColors.menstrualAccent
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("log_period_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.WaterDrop,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Log Period")
                                }
                            }

                            FilledTonalButton(
                                onClick = onOpenDailyLog,
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("quick_daily_log_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Edit,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Log Today")
                            }
                        }
                    }
                }
            }

            // Prediction & Fertility Summary Row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val nextPeriodText = snapshot.nextPeriodStart?.formattedReadable() ?: "Log period"
                    val daysText = snapshot.daysUntilNextPeriod?.let { days ->
                        if (days == 0) "Expected today" else "In $days days"
                    } ?: "Awaiting history"

                    MetricHighlightCard(
                        title = "Next Period",
                        primaryValue = nextPeriodText,
                        secondaryValue = daysText,
                        containerColor = auraColors.menstrualContainer,
                        contentColor = auraColors.menstrualOnContainer,
                        icon = Icons.Filled.WaterDrop,
                        onClick = onOpenCalendar,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("next_period_card")
                    )

                    val fertileValue = when {
                        !snapshot.hasHistory -> "Not predicted"
                        snapshot.isInFertileWindow -> "Active Now"
                        snapshot.fertileStart != null -> snapshot.fertileStart.formattedReadable()
                        else -> "Cycle tracking"
                    }
                    val ovulationText = snapshot.ovulationDate?.let {
                        "Ovulation ${it.shortMonthName()} ${it.day}"
                    } ?: "Avg ${snapshot.effectiveCycleLength}d cycle"

                    MetricHighlightCard(
                        title = "Fertile Window",
                        primaryValue = fertileValue,
                        secondaryValue = ovulationText,
                        containerColor = if (snapshot.isInFertileWindow) {
                            auraColors.ovulationContainer
                        } else {
                            auraColors.follicularContainer
                        },
                        contentColor = if (snapshot.isInFertileWindow) {
                            auraColors.ovulationOnContainer
                        } else {
                            auraColors.follicularOnContainer
                        },
                        icon = Icons.Outlined.WbSunny,
                        onClick = onOpenCalendar,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("fertile_window_card")
                    )
                }
            }

            // 4 Cycle Phases Explorer
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "The 4 Cycle Phases",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CyclePhase.entries.forEach { phase ->
                            val selected = uiState.selectedPhaseTab == phase
                            val phaseAccent = auraColors.accentFor(phase)
                            val phaseContainer = auraColors.containerFor(phase)
                            val isCurrent = snapshot.hasHistory && snapshot.currentPhase == phase

                            FilterChip(
                                selected = selected,
                                onClick = { onSelectPhaseTab(phase) },
                                label = {
                                    Text(
                                        text = if (isCurrent) "${phase.shortLabel} • Now" else phase.shortLabel
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = phaseContainer,
                                    selectedLabelColor = auraColors.onContainerFor(phase)
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    selectedBorderColor = phaseAccent
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("phase_chip_${phase.name.lowercase()}")
                            )
                        }
                    }

                    val activePhase = uiState.selectedPhaseTab
                    val phaseContainer = auraColors.containerFor(activePhase)
                    val phaseOnContainer = auraColors.onContainerFor(activePhase)
                    val phaseAccent = auraColors.accentFor(activePhase)

                    val dayWindowText = when (activePhase) {
                        CyclePhase.MENSTRUAL -> "Days 1–${snapshot.menstrualEndDay}"
                        CyclePhase.FOLLICULAR -> "Days ${snapshot.menstrualEndDay + 1}–${snapshot.follicularEndDay}"
                        CyclePhase.OVULATION -> "Days ${snapshot.follicularEndDay + 1}–${snapshot.ovulationDayNumber + 1}"
                        CyclePhase.LUTEAL -> "Days ${snapshot.ovulationDayNumber + 2}–${snapshot.effectiveCycleLength}"
                    }

                    OutlinedCard(
                        colors = CardDefaults.outlinedCardColors(
                            containerColor = phaseContainer.copy(alpha = 0.55f)
                        ),
                        border = BorderStroke(1.dp, phaseAccent.copy(alpha = 0.45f)),
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Spa,
                                        contentDescription = null,
                                        tint = phaseAccent
                                    )
                                    Text(
                                        text = activePhase.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = phaseOnContainer
                                    )
                                }
                                Surface(
                                    color = phaseContainer,
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text(
                                        text = dayWindowText,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = phaseOnContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            Text(
                                text = activePhase.summary,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = activePhase.bodyInsight,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Surface(
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.8f),
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Care focus: ${activePhase.selfCareTip}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = phaseOnContainer,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Hydration & Pill Quick Cards
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = auraColors.waterContainer.copy(alpha = 0.65f)
                    ),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Daily Hydration",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "$waterGlasses of $waterGoal glasses (${waterGlasses * 250} ml)",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                IconButton(
                                    onClick = { onAdjustWater(-1) },
                                    enabled = waterGlasses > 0,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("water_minus_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Remove,
                                        contentDescription = "Remove one glass of water"
                                    )
                                }
                                FilledTonalButton(
                                    onClick = { onAdjustWater(1) },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("water_plus_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Add,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("1 Glass")
                                }
                            }
                        }

                        val progress = (waterGlasses.toFloat() / waterGoal.coerceAtLeast(1)).coerceIn(0f, 1f)
                        LinearProgressIndicator(
                            progress = { progress },
                            color = auraColors.waterAccent,
                            trackColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(CircleShape)
                        )
                    }
                }
            }

            // Pill Reminder Check-In Card
            item {
                Card(
                    onClick = onTogglePillTaken,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("today_pill_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                color = if (pillTaken) {
                                    auraColors.follicularContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainer
                                },
                                shape = CircleShape,
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.Medication,
                                        contentDescription = null,
                                        tint = if (pillTaken) {
                                            auraColors.follicularAccent
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = uiState.preferences.pillReminderLabel,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                val reminderNote = if (uiState.preferences.pillReminderEnabled) {
                                    "Scheduled at %02d:%02d • %s".format(
                                        uiState.preferences.pillReminderHour,
                                        uiState.preferences.pillReminderMinute,
                                        if (pillTaken) "Taken today" else "Tap to mark taken"
                                    )
                                } else {
                                    if (pillTaken) "Marked taken today" else "Tap to check off today's pill"
                                }
                                Text(
                                    text = reminderNote,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Icon(
                            imageVector = if (pillTaken) {
                                Icons.Filled.CheckCircle
                            } else {
                                Icons.Outlined.RadioButtonUnchecked
                            },
                            contentDescription = if (pillTaken) "Pill taken" else "Mark pill taken",
                            tint = if (pillTaken) {
                                auraColors.follicularAccent
                            } else {
                                MaterialTheme.colorScheme.outline
                            },
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            }

            // Today's Flow, Mood & Symptoms Summary
            item {
                Card(
                    onClick = onOpenDailyLog,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("today_symptoms_summary_card")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Favorite,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "Today's Body & Mood",
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                            Text(
                                text = "Edit",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        if (todayLog == null || (todayLog.flow == FlowIntensity.NONE && todayLog.mood == null && todayLog.energy == null && todayLog.discharge == null && todayLog.symptoms.isEmpty() && todayLog.note.isBlank())) {
                            Text(
                                text = "Nothing logged yet for today. Tap to record flow, mood, energy, or symptoms.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            val summaryParts = buildList {
                                if (todayLog.flow != FlowIntensity.NONE) add("Flow: ${todayLog.flow.label}")
                                if (todayLog.mood != null) add("Mood: ${todayLog.mood.label}")
                                if (todayLog.energy != null) add("Energy: ${todayLog.energy.label}")
                                if (todayLog.discharge != null) add("Fluid: ${todayLog.discharge.label}")
                                if (todayLog.symptoms.isNotEmpty()) {
                                    add("Symptoms: ${todayLog.symptoms.joinToString(", ") { it.label }}")
                                }
                            }
                            if (summaryParts.isNotEmpty()) {
                                Text(
                                    text = summaryParts.joinToString("  •  "),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            if (todayLog.note.isNotBlank()) {
                                Text(
                                    text = "\"${todayLog.note}\"",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun MetricHighlightCard(
    title: String,
    primaryValue: String,
    secondaryValue: String,
    containerColor: androidx.compose.ui.graphics.Color,
    contentColor: androidx.compose.ui.graphics.Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = containerColor),
        shape = MaterialTheme.shapes.medium,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = contentColor
                )
            }
            Text(
                text = primaryValue,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = contentColor
            )
            Text(
                text = secondaryValue,
                style = MaterialTheme.typography.bodyMedium,
                color = contentColor.copy(alpha = 0.82f)
            )
        }
    }
}

@Composable
private fun OnboardingSetupCard(
    today: CycleDate,
    defaultCycleLength: Int,
    defaultPeriodLength: Int,
    onSave: (lastPeriodStart: CycleDate?, cycleLength: Int, periodLength: Int) -> Unit,
    onSkip: () -> Unit
) {
    val auraColors = LocalAuraColors.current
    var startDate by remember(today) { mutableStateOf(today.plusDays(-7)) }
    var cycleLength by remember(defaultCycleLength) { mutableIntStateOf(defaultCycleLength) }
    var periodLength by remember(defaultPeriodLength) { mutableIntStateOf(defaultPeriodLength) }

    OutlinedCard(
        colors = CardDefaults.outlinedCardColors(
            containerColor = auraColors.menstrualContainer.copy(alpha = 0.45f)
        ),
        border = BorderStroke(1.dp, auraColors.menstrualAccent.copy(alpha = 0.35f)),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("onboarding_setup_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Quick Cycle Setup",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Share your last period start to personalize your wheel right away.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(
                    onClick = onSkip,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("onboarding_skip_button")
                ) {
                    Text("Skip")
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { startDate = startDate.plusDays(-1) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("onboarding_date_prev")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = "Earlier start date"
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "Last Period Started",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = startDate.formattedReadable(),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(
                        onClick = {
                            if (startDate < today) startDate = startDate.plusDays(1)
                        },
                        enabled = startDate < today,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("onboarding_date_next")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Later start date"
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CompactStepperPill(
                    label = "Cycle",
                    valueText = "${cycleLength}d",
                    canDecrease = cycleLength > 21,
                    canIncrease = cycleLength < 45,
                    onDecrease = { cycleLength -= 1 },
                    onIncrease = { cycleLength += 1 },
                    tagPrefix = "onboarding_cycle",
                    modifier = Modifier.weight(1f)
                )
                CompactStepperPill(
                    label = "Period",
                    valueText = "${periodLength}d",
                    canDecrease = periodLength > 2,
                    canIncrease = periodLength < 10,
                    onDecrease = { periodLength -= 1 },
                    onIncrease = { periodLength += 1 },
                    tagPrefix = "onboarding_period",
                    modifier = Modifier.weight(1f)
                )
            }

            Button(
                onClick = { onSave(startDate, cycleLength, periodLength) },
                colors = ButtonDefaults.buttonColors(containerColor = auraColors.menstrualAccent),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("onboarding_save_button")
            ) {
                Text("Personalize My Wheel")
            }
        }
    }
}

@Composable
private fun CompactStepperPill(
    label: String,
    valueText: String,
    canDecrease: Boolean,
    canIncrease: Boolean,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
    tagPrefix: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
        shape = MaterialTheme.shapes.medium,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onDecrease,
                enabled = canDecrease,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("${tagPrefix}_minus")
            ) {
                Icon(Icons.Filled.Remove, contentDescription = "Decrease $label")
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = valueText,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
            IconButton(
                onClick = onIncrease,
                enabled = canIncrease,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("${tagPrefix}_plus")
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Increase $label")
            }
        }
    }
}
