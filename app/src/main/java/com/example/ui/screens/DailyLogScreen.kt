package com.example.ui.screens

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.CycleCalculator
import com.example.domain.CycleDate
import com.example.domain.DischargeType
import com.example.domain.EnergyLevel
import com.example.domain.FlowIntensity
import com.example.domain.MoodType
import com.example.domain.SymptomType
import com.example.ui.theme.LocalAuraColors
import com.example.ui.viewmodel.AuraCycleUiState
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DailyLogScreen(
    uiState: AuraCycleUiState,
    onSelectDate: (CycleDate) -> Unit,
    onSaveLog: (
        date: CycleDate,
        flow: FlowIntensity,
        mood: MoodType?,
        symptoms: Set<SymptomType>,
        waterGlasses: Int,
        pillTaken: Boolean,
        note: String,
        energy: EnergyLevel?,
        discharge: DischargeType?,
        feedback: String?
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    val selectedDate = uiState.selectedDate
    val existing = uiState.dailyLogsByDate[selectedDate.toIsoString()]
    val auraColors = LocalAuraColors.current
    val (cycleDay, cyclePhase) = CycleCalculator.phaseForDate(
        date = selectedDate,
        periods = uiState.periods,
        snapshot = uiState.snapshot
    )

    var flow by remember(selectedDate) { mutableStateOf(existing?.flow ?: FlowIntensity.NONE) }
    var mood by remember(selectedDate) { mutableStateOf(existing?.mood) }
    var energy by remember(selectedDate) { mutableStateOf(existing?.energy) }
    var discharge by remember(selectedDate) { mutableStateOf(existing?.discharge) }
    var symptoms by remember(selectedDate) { mutableStateOf(existing?.symptoms ?: emptySet()) }
    var waterGlasses by remember(selectedDate) { mutableIntStateOf(existing?.waterGlasses ?: 0) }
    var pillTaken by remember(selectedDate) { mutableStateOf(existing?.pillTaken ?: false) }
    var note by remember(selectedDate) { mutableStateOf(existing?.note ?: "") }
    var noteEdited by remember(selectedDate) { mutableStateOf(false) }

    // Keep local state synchronized if updated from Today screen
    LaunchedEffect(existing) {
        if (existing != null) {
            flow = existing.flow
            mood = existing.mood
            energy = existing.energy
            discharge = existing.discharge
            symptoms = existing.symptoms
            waterGlasses = existing.waterGlasses
            pillTaken = existing.pillTaken
            if (!noteEdited) note = existing.note
        }
    }

    fun persistInstant(feedback: String? = null) {
        onSaveLog(
            selectedDate,
            flow,
            mood,
            symptoms,
            waterGlasses,
            pillTaken,
            note,
            energy,
            discharge,
            feedback
        )
    }

    // Debounced auto-save for typed personal notes so tab switches never lose edits
    LaunchedEffect(selectedDate, note, noteEdited) {
        if (noteEdited) {
            delay(650L)
            persistInstant()
            noteEdited = false
        }
    }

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
            // Date Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Daily Check-In",
                        style = MaterialTheme.typography.headlineMedium
                    )
                    if (selectedDate != uiState.today) {
                        TextButton(
                            onClick = { onSelectDate(uiState.today) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("log_jump_today_button")
                        ) {
                            Text("Today")
                        }
                    }
                }
            }

            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { onSelectDate(selectedDate.plusDays(-1)) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("log_prev_day_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                contentDescription = "Previous day"
                            )
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = if (selectedDate == uiState.today) {
                                    "Today, ${selectedDate.formattedReadable()}"
                                } else {
                                    selectedDate.formattedReadable()
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (cycleDay != null && cyclePhase != null) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Surface(
                                    color = auraColors.containerFor(cyclePhase),
                                    shape = MaterialTheme.shapes.small
                                ) {
                                    Text(
                                        text = "Cycle Day $cycleDay • ${cyclePhase.shortLabel}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = auraColors.onContainerFor(cyclePhase),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }

                        IconButton(
                            onClick = { onSelectDate(selectedDate.plusDays(1)) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("log_next_day_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "Next day"
                            )
                        }
                    }
                }
            }

            // Flow Intensity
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
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.WaterDrop,
                                contentDescription = null,
                                tint = auraColors.menstrualAccent
                            )
                            Text(
                                text = "Period Flow",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FlowIntensity.entries.forEach { option ->
                                val selected = flow == option
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        flow = option
                                        persistInstant()
                                    },
                                    label = { Text(option.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = auraColors.menstrualContainer,
                                        selectedLabelColor = auraColors.menstrualOnContainer
                                    ),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("flow_chip_${option.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            }

            // Mood Selector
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
                        Text(
                            text = "Mood",
                            style = MaterialTheme.typography.titleMedium
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MoodType.entries.forEach { option ->
                                val selected = mood == option
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        mood = if (selected) null else option
                                        persistInstant()
                                    },
                                    label = { Text(option.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = auraColors.lutealContainer,
                                        selectedLabelColor = auraColors.lutealOnContainer
                                    ),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("mood_chip_${option.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            }

            // Energy Level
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
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Bolt,
                                contentDescription = null,
                                tint = auraColors.follicularAccent
                            )
                            Text(
                                text = "Energy Level",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            EnergyLevel.entries.forEach { option ->
                                val selected = energy == option
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        energy = if (selected) null else option
                                        persistInstant()
                                    },
                                    label = { Text(option.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = auraColors.follicularContainer,
                                        selectedLabelColor = auraColors.follicularOnContainer
                                    ),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("energy_chip_${option.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            }

            // Cervical Fluid / Discharge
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
                        Text(
                            text = "Cervical Fluid",
                            style = MaterialTheme.typography.titleMedium
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            DischargeType.entries.forEach { option ->
                                val selected = discharge == option
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        discharge = if (selected) null else option
                                        persistInstant()
                                    },
                                    label = { Text(option.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = auraColors.waterContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onSurface
                                    ),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("discharge_chip_${option.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            }

            // Symptoms Selector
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
                        Text(
                            text = "Symptoms & Body Cues",
                            style = MaterialTheme.typography.titleMedium
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SymptomType.entries.forEach { symptom ->
                                val selected = symptom in symptoms
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        symptoms = if (selected) symptoms - symptom else symptoms + symptom
                                        persistInstant()
                                    },
                                    label = { Text(symptom.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = auraColors.ovulationContainer,
                                        selectedLabelColor = auraColors.ovulationOnContainer
                                    ),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("symptom_chip_${symptom.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            }

            // Water & Pill Card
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
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Water Intake",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "$waterGlasses / ${uiState.preferences.waterGoalGlasses} glasses (${waterGlasses * 250} ml)",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = {
                                        if (waterGlasses > 0) {
                                            waterGlasses -= 1
                                            persistInstant()
                                        }
                                    },
                                    enabled = waterGlasses > 0,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("log_water_minus")
                                ) {
                                    Icon(Icons.Filled.Remove, contentDescription = "Decrease water")
                                }
                                Text(
                                    text = "$waterGlasses",
                                    style = MaterialTheme.typography.titleLarge,
                                    modifier = Modifier.padding(horizontal = 8.dp)
                                )
                                IconButton(
                                    onClick = {
                                        if (waterGlasses < 20) {
                                            waterGlasses += 1
                                            persistInstant()
                                        }
                                    },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("log_water_plus")
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = "Increase water")
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Medication,
                                    contentDescription = null,
                                    tint = auraColors.follicularAccent
                                )
                                Column {
                                    Text(
                                        text = uiState.preferences.pillReminderLabel,
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = if (pillTaken) "Taken on this day" else "Not yet marked",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = pillTaken,
                                onCheckedChange = {
                                    pillTaken = it
                                    persistInstant()
                                },
                                modifier = Modifier.testTag("log_pill_switch")
                            )
                        }
                    }
                }
            }

            // Personal Note & Explicit Save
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
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Personal Note",
                            style = MaterialTheme.typography.titleMedium
                        )
                        OutlinedTextField(
                            value = note,
                            onValueChange = {
                                if (it.length <= 400) {
                                    note = it
                                    noteEdited = true
                                }
                            },
                            placeholder = { Text("Energy, sleep, cravings, or gentle reminders...") },
                            minLines = 3,
                            maxLines = 5,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("log_note_input")
                        )
                        Button(
                            onClick = {
                                noteEdited = false
                                persistInstant("Daily log saved for ${selectedDate.formattedReadable()}")
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("save_daily_log_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Save Daily Log")
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}
