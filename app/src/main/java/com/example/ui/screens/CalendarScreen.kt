package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.domain.CalendarDayMarker
import com.example.domain.CycleCalculator
import com.example.domain.CycleDate
import com.example.domain.FlowIntensity
import com.example.domain.PeriodSpan
import com.example.ui.theme.LocalAuraColors
import com.example.ui.viewmodel.AuraCycleUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CalendarScreen(
    uiState: AuraCycleUiState,
    onShiftMonth: (Int) -> Unit,
    onJumpToToday: () -> Unit,
    onSelectDate: (CycleDate) -> Unit,
    onTogglePeriodDay: (CycleDate) -> Unit,
    onOpenDailyLogForDate: (CycleDate) -> Unit,
    onUpdatePeriodRange: (periodId: Long, startDate: CycleDate, endDate: CycleDate?) -> Unit,
    onDeletePeriod: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val (year, month) = uiState.visibleMonthYear
    val firstOfMonth = CycleDate(year, month, 1)
    val daysInMonth = CycleDate.daysInMonth(year, month)
    val leadingBlanks = firstOfMonth.dayOfWeekIso() - 1 // 0..6 (Mon..Sun)
    val monthHeader = firstOfMonth.formattedMonthYear()
    val auraColors = LocalAuraColors.current

    var editingPeriod by remember { mutableStateOf<PeriodSpan?>(null) }
    var deletingPeriod by remember { mutableStateOf<PeriodSpan?>(null) }

    val selectedDate = uiState.selectedDate
    val selectedMarker = CycleCalculator.markerForDate(
        date = selectedDate,
        periods = uiState.periods,
        dailyLogsByDate = uiState.dailyLogsByDate,
        snapshot = uiState.snapshot
    )
    val (selectedCycleDay, selectedPhase) = CycleCalculator.phaseForDate(
        date = selectedDate,
        periods = uiState.periods,
        snapshot = uiState.snapshot
    )
    val selectedLog = uiState.dailyLogsByDate[selectedDate.toIsoString()]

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
                    Text(
                        text = "Period & Fertility",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    TextButton(
                        onClick = onJumpToToday,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("calendar_today_button")
                    ) {
                        Text("Today")
                    }
                }
            }

            // Month Card
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ),
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = { onShiftMonth(-1) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("calendar_prev_month")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                    contentDescription = "Previous month"
                                )
                            }

                            Text(
                                text = monthHeader,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            IconButton(
                                onClick = { onShiftMonth(1) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("calendar_next_month")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = "Next month"
                                )
                            }
                        }

                        // Weekday Header
                        Row(modifier = Modifier.fillMaxWidth()) {
                            listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun").forEach { label ->
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        // Grid Weeks
                        val totalCells = leadingBlanks + daysInMonth
                        val rows = (totalCells + 6) / 7
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            for (rowIndex in 0 until rows) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    for (colIndex in 0 until 7) {
                                        val cellIndex = rowIndex * 7 + colIndex
                                        val dayNumber = cellIndex - leadingBlanks + 1
                                        if (dayNumber in 1..daysInMonth) {
                                            val cellDate = CycleDate(year, month, dayNumber)
                                            val marker = CycleCalculator.markerForDate(
                                                date = cellDate,
                                                periods = uiState.periods,
                                                dailyLogsByDate = uiState.dailyLogsByDate,
                                                snapshot = uiState.snapshot
                                            )
                                            val log = uiState.dailyLogsByDate[cellDate.toIsoString()]
                                            val hasLogDetails = log != null && (
                                                log.mood != null ||
                                                    log.symptoms.isNotEmpty() ||
                                                    log.waterGlasses > 0 ||
                                                    log.pillTaken ||
                                                    log.note.isNotBlank()
                                                )

                                            CalendarDayCell(
                                                dayNumber = dayNumber,
                                                marker = marker,
                                                isToday = cellDate == uiState.today,
                                                isSelected = cellDate == selectedDate,
                                                hasLogDetails = hasLogDetails,
                                                onClick = { onSelectDate(cellDate) },
                                                modifier = Modifier.weight(1f)
                                            )
                                        } else {
                                            Spacer(modifier = Modifier.weight(1f).height(48.dp))
                                        }
                                    }
                                }
                            }
                        }

                        // Legend
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(top = 4.dp)
                        ) {
                            LegendItem("Period", auraColors.menstrualAccent)
                            LegendItem("Predicted", auraColors.menstrualContainer)
                            LegendItem("Fertile", auraColors.follicularContainer)
                            LegendItem("Ovulation", auraColors.ovulationAccent)
                        }
                    }
                }
            }

            // Selected Date Detail Card
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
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
                                    text = selectedDate.formattedReadable(),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                val subtitle = buildString {
                                    if (selectedCycleDay != null && selectedPhase != null) {
                                        append("Cycle Day $selectedCycleDay • ${selectedPhase.shortLabel}")
                                    } else {
                                        append("No cycle history prior to this date")
                                    }
                                    when (selectedMarker) {
                                        CalendarDayMarker.LOGGED_PERIOD -> append(" • Period day")
                                        CalendarDayMarker.PREDICTED_PERIOD -> append(" • Predicted period")
                                        CalendarDayMarker.FERTILE_WINDOW -> append(" • Fertile window")
                                        CalendarDayMarker.OVULATION_DAY -> append(" • Peak ovulation day")
                                        CalendarDayMarker.NONE -> Unit
                                    }
                                }
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (selectedLog != null && (selectedLog.flow != FlowIntensity.NONE || selectedLog.mood != null || selectedLog.energy != null || selectedLog.discharge != null || selectedLog.symptoms.isNotEmpty() || selectedLog.waterGlasses > 0 || selectedLog.pillTaken || selectedLog.note.isNotBlank())) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (selectedLog.flow != FlowIntensity.NONE) {
                                        Text(
                                            text = "Flow: ${selectedLog.flow.label}",
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                    }
                                    if (selectedLog.mood != null) {
                                        Text(
                                            text = "Mood: ${selectedLog.mood.label}",
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                    }
                                    if (selectedLog.energy != null || selectedLog.discharge != null) {
                                        val cues = buildList {
                                            selectedLog.energy?.let { add("Energy: ${it.label}") }
                                            selectedLog.discharge?.let { add("Fluid: ${it.label}") }
                                        }
                                        Text(
                                            text = cues.joinToString(" • "),
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                    }
                                    if (selectedLog.symptoms.isNotEmpty()) {
                                        Text(
                                            text = "Symptoms: ${selectedLog.symptoms.joinToString(", ") { it.label }}",
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                    }
                                    if (selectedLog.waterGlasses > 0 || selectedLog.pillTaken) {
                                        val extras = buildList {
                                            if (selectedLog.waterGlasses > 0) add("${selectedLog.waterGlasses} glasses water")
                                            if (selectedLog.pillTaken) add("Pill taken")
                                        }
                                        Text(
                                            text = extras.joinToString(" • "),
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                    }
                                    if (selectedLog.note.isNotBlank()) {
                                        Text(
                                            text = "\"${selectedLog.note}\"",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            val isPeriodDay = selectedMarker == CalendarDayMarker.LOGGED_PERIOD
                            Button(
                                onClick = { onTogglePeriodDay(selectedDate) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = auraColors.menstrualAccent
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("calendar_toggle_period_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.WaterDrop,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (isPeriodDay) "Unmark Period" else "Mark Period")
                            }

                            FilledTonalButton(
                                onClick = { onOpenDailyLogForDate(selectedDate) },
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("calendar_open_log_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Edit,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Log Details")
                            }
                        }
                    }
                }
            }

            // Logged Cycle History
            item {
                Text(
                    text = "Cycle History",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            if (uiState.periods.isEmpty()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "No periods logged yet. Tap any date above and select \"Mark Period\" to build your cycle history.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                val descending = uiState.periods.sortedByDescending { it.startDate }
                itemsIndexed(descending, key = { _, item -> item.id }) { index, span ->
                    val nextNewer = descending.getOrNull(index - 1)
                    val cycleLen = nextNewer?.let { span.startDate.daysUntil(it.startDate) }
                    val periodDays = span.endDate?.let { span.startDate.daysUntil(it) + 1 }

                    Card(
                        onClick = { editingPeriod = span },
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        ),
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("period_history_card_${span.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                val rangeLabel = if (span.endDate != null) {
                                    "${span.startDate.formattedReadable()} – ${span.endDate.formattedReadable()}"
                                } else {
                                    "Started ${span.startDate.formattedReadable()} (Ongoing)"
                                }
                                Text(
                                    text = rangeLabel,
                                    style = MaterialTheme.typography.titleMedium
                                )
                                val meta = buildList {
                                    if (periodDays != null) add("$periodDays days flow")
                                    if (cycleLen != null) add("$cycleLen day cycle")
                                    add("Tap to edit dates")
                                }
                                Text(
                                    text = meta.joinToString(" • "),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = { deletingPeriod = span },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("delete_period_${span.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteOutline,
                                    contentDescription = "Delete period entry",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }

    val spanToEdit = editingPeriod
    if (spanToEdit != null) {
        PeriodRangeEditorDialog(
            span = spanToEdit,
            onDismiss = { editingPeriod = null },
            onSave = { newStart, newEnd ->
                editingPeriod = null
                onUpdatePeriodRange(spanToEdit.id, newStart, newEnd)
            }
        )
    }

    val spanToDelete = deletingPeriod
    if (spanToDelete != null) {
        AlertDialog(
            onDismissRequest = { deletingPeriod = null },
            title = { Text("Remove Cycle Entry?") },
            text = {
                Text(
                    "Remove the period starting ${spanToDelete.startDate.formattedReadable()} from your cycle history?"
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        deletingPeriod = null
                        onDeletePeriod(spanToDelete.id)
                    },
                    modifier = Modifier.testTag("confirm_delete_period_button")
                ) {
                    Text("Remove", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { deletingPeriod = null },
                    modifier = Modifier.testTag("cancel_delete_period_button")
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun PeriodRangeEditorDialog(
    span: PeriodSpan,
    onDismiss: () -> Unit,
    onSave: (CycleDate, CycleDate?) -> Unit
) {
    var startDate by remember(span.id) { mutableStateOf(span.startDate) }
    var isOngoing by remember(span.id) { mutableStateOf(span.endDate == null) }
    var endDate by remember(span.id) {
        mutableStateOf(span.endDate ?: span.startDate.plusDays(4))
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Cycle Dates") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                DateStepRow(
                    label = "Start Date",
                    date = startDate,
                    onStep = { delta ->
                        val nextStart = startDate.plusDays(delta)
                        startDate = nextStart
                        if (endDate < nextStart) endDate = nextStart
                    },
                    tagPrefix = "edit_period_start"
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Period still ongoing",
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Switch(
                        checked = isOngoing,
                        onCheckedChange = { isOngoing = it },
                        modifier = Modifier.testTag("edit_period_ongoing_switch")
                    )
                }

                if (!isOngoing) {
                    DateStepRow(
                        label = "End Date",
                        date = endDate,
                        canStepBack = endDate > startDate,
                        onStep = { delta ->
                            val candidate = endDate.plusDays(delta)
                            endDate = if (candidate < startDate) startDate else candidate
                        },
                        tagPrefix = "edit_period_end"
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(startDate, if (isOngoing) null else endDate) },
                modifier = Modifier.testTag("save_period_range_button")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun DateStepRow(
    label: String,
    date: CycleDate,
    canStepBack: Boolean = true,
    onStep: (Int) -> Unit,
    tagPrefix: String
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.small,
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
                onClick = { onStep(-1) },
                enabled = canStepBack,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("${tagPrefix}_minus")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = "Earlier $label"
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = date.formattedReadable(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
            IconButton(
                onClick = { onStep(1) },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("${tagPrefix}_plus")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Later $label"
                )
            }
        }
    }
}

@Composable
private fun CalendarDayCell(
    dayNumber: Int,
    marker: CalendarDayMarker,
    isToday: Boolean,
    isSelected: Boolean,
    hasLogDetails: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val auraColors = LocalAuraColors.current

    val bgColor = when (marker) {
        CalendarDayMarker.LOGGED_PERIOD -> auraColors.menstrualAccent
        CalendarDayMarker.PREDICTED_PERIOD -> auraColors.menstrualContainer
        CalendarDayMarker.FERTILE_WINDOW -> auraColors.follicularContainer
        CalendarDayMarker.OVULATION_DAY -> auraColors.ovulationContainer
        CalendarDayMarker.NONE -> Color.Transparent
    }

    val textColor = when (marker) {
        CalendarDayMarker.LOGGED_PERIOD -> Color.White
        CalendarDayMarker.PREDICTED_PERIOD -> auraColors.menstrualOnContainer
        CalendarDayMarker.FERTILE_WINDOW -> auraColors.follicularOnContainer
        CalendarDayMarker.OVULATION_DAY -> auraColors.ovulationOnContainer
        CalendarDayMarker.NONE -> MaterialTheme.colorScheme.onSurface
    }

    val borderModifier = when {
        isSelected -> Modifier.border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(14.dp))
        marker == CalendarDayMarker.OVULATION_DAY -> Modifier.border(
            1.5.dp,
            auraColors.ovulationAccent,
            RoundedCornerShape(14.dp)
        )
        isToday -> Modifier.border(1.5.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
        else -> Modifier
    }

    Box(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(bgColor)
            .then(borderModifier)
            .clickable(onClick = onClick)
            .testTag("calendar_day_$dayNumber"),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = dayNumber.toString(),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (isToday || isSelected || marker != CalendarDayMarker.NONE) {
                    FontWeight.SemiBold
                } else {
                    FontWeight.Normal
                },
                color = textColor
            )
            if (hasLogDetails || marker == CalendarDayMarker.OVULATION_DAY) {
                Spacer(modifier = Modifier.height(2.dp))
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                marker == CalendarDayMarker.LOGGED_PERIOD -> Color.White
                                marker == CalendarDayMarker.OVULATION_DAY -> auraColors.ovulationAccent
                                else -> MaterialTheme.colorScheme.primary
                            }
                        )
                )
            }
        }
    }
}

@Composable
private fun LegendItem(label: String, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(12.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
