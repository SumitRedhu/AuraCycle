package com.example.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.filled.AutoGraph
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.CycleLengthPoint
import com.example.domain.CyclePhase
import com.example.domain.LabelCount
import com.example.ui.theme.LocalAuraColors
import com.example.ui.viewmodel.AuraCycleUiState

@Composable
fun InsightsScreen(
    uiState: AuraCycleUiState,
    onSelectPhaseFilter: (CyclePhase?) -> Unit,
    onSelectCycleBar: (Int) -> Unit,
    onShareSummary: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenDailyLog: () -> Unit,
    modifier: Modifier = Modifier
) {
    val insights = uiState.insights
    val auraColors = LocalAuraColors.current
    val selectedPhase = uiState.selectedInsightsPhase
    val symptomList = insights.symptomCountsByPhase[selectedPhase].orEmpty()
    val moodList = insights.moodCountsByPhase[selectedPhase].orEmpty()
    val energyList = insights.energyCountsByPhase[selectedPhase].orEmpty()
    val dischargeList = insights.dischargeCountsByPhase[selectedPhase].orEmpty()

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
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Cycle Insights",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Patterns across your logged cycles and check-ins",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedButton(
                        onClick = onShareSummary,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("insights_share_summary_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Share")
                    }
                }
            }

            // Cycle Overview Strip
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OverviewStatCard(
                        label = "Avg Cycle",
                        value = insights.averageCycleLength?.let { "${it}d" } ?: "--",
                        containerColor = auraColors.menstrualContainer,
                        contentColor = auraColors.menstrualOnContainer,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("insights_avg_cycle_card")
                    )
                    OverviewStatCard(
                        label = "Avg Period",
                        value = insights.averagePeriodLength?.let { "${it}d" } ?: "--",
                        containerColor = auraColors.follicularContainer,
                        contentColor = auraColors.follicularOnContainer,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("insights_avg_period_card")
                    )
                    OverviewStatCard(
                        label = "Variation",
                        value = insights.cycleVariationDays?.let { "±${it}d" } ?: "--",
                        containerColor = auraColors.lutealContainer,
                        contentColor = auraColors.lutealOnContainer,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("insights_variation_card")
                    )
                }
            }

            // Cycle Length Trend Chart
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
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AutoGraph,
                                    contentDescription = null,
                                    tint = auraColors.menstrualAccent
                                )
                                Text(
                                    text = "Cycle Length Trend",
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                            Text(
                                text = "Typical 21–35d",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (insights.cycleHistoryPoints.isEmpty()) {
                            EmptyInsightsBlock(
                                icon = Icons.Filled.CalendarMonth,
                                title = "Need at least 2 period starts",
                                subtitle = "Log two or more period start dates in Calendar to chart your cycle length trend.",
                                actionLabel = "Open Calendar",
                                onAction = onOpenCalendar,
                                buttonTag = "insights_empty_calendar_cta"
                            )
                        } else {
                            CycleTrendBarChart(
                                points = insights.cycleHistoryPoints,
                                selectedIndex = uiState.selectedCycleBarIndex,
                                onSelectBar = onSelectCycleBar
                            )

                            val inspected = uiState.selectedCycleBarIndex?.let { idx ->
                                insights.cycleHistoryPoints.getOrNull(idx)
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                val caption = if (inspected != null) {
                                    val flowNote = inspected.periodLengthDays?.let { " • $it-day flow" } ?: ""
                                    "Cycle started ${inspected.startDateReadable}: ${inspected.cycleLengthDays} days$flowNote"
                                } else {
                                    "Tap any cycle bar to inspect start date and duration."
                                }
                                Text(
                                    text = caption,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }

                            insights.cycleRegularityNote?.let { note ->
                                Text(
                                    text = note,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Symptom & Mood Phase Breakdown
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
                        Text(
                            text = "Symptoms & Mood by Phase",
                            style = MaterialTheme.typography.titleMedium
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = selectedPhase == null,
                                onClick = { onSelectPhaseFilter(null) },
                                label = { Text("All") },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("insights_phase_all")
                            )
                            CyclePhase.entries.forEach { phase ->
                                val selected = selectedPhase == phase
                                FilterChip(
                                    selected = selected,
                                    onClick = { onSelectPhaseFilter(phase) },
                                    label = { Text(phase.shortLabel) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = auraColors.containerFor(phase),
                                        selectedLabelColor = auraColors.onContainerFor(phase)
                                    ),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("insights_phase_${phase.name.lowercase()}")
                                )
                            }
                        }

                        if (symptomList.isEmpty() && moodList.isEmpty() && energyList.isEmpty() && dischargeList.isEmpty()) {
                            EmptyInsightsBlock(
                                icon = Icons.Filled.EditNote,
                                title = "No check-ins for this phase yet",
                                subtitle = "Record symptoms, energy, fluid, and moods in Daily Log to uncover phase patterns over time.",
                                actionLabel = "Log Today",
                                onAction = onOpenDailyLog,
                                buttonTag = "insights_empty_log_cta"
                            )
                        } else {
                            if (symptomList.isNotEmpty()) {
                                Text(
                                    text = "Top Symptoms",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                FrequencyBarsList(
                                    items = symptomList,
                                    barColor = selectedPhase?.let { auraColors.accentFor(it) }
                                        ?: auraColors.ovulationAccent
                                )
                            }

                            if (moodList.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Top Moods",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                FrequencyBarsList(
                                    items = moodList,
                                    barColor = auraColors.lutealAccent
                                )
                            }

                            if (energyList.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Energy Levels",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                FrequencyBarsList(
                                    items = energyList,
                                    barColor = auraColors.follicularAccent
                                )
                            }

                            if (dischargeList.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Cervical Fluid",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                FrequencyBarsList(
                                    items = dischargeList,
                                    barColor = auraColors.waterAccent
                                )
                            }
                        }
                    }
                }
            }

            // 30-Day Habit Adherence Rings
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
                        Text(
                            text = "Last 30 Days Consistency",
                            style = MaterialTheme.typography.titleMedium
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            AdherenceRingCard(
                                title = "Hydration Goal",
                                count = insights.hydrationGoalHitDays,
                                total = 30,
                                subtitle = "${insights.hydrationGoalHitDays} / 30 days",
                                accentColor = auraColors.waterAccent,
                                trackColor = auraColors.waterContainer,
                                icon = Icons.Filled.WaterDrop,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("insights_hydration_ring")
                            )

                            AdherenceRingCard(
                                title = "Pill Check-Ins",
                                count = insights.pillTakenDays,
                                total = 30,
                                subtitle = "${insights.pillTakenDays} / 30 days",
                                accentColor = auraColors.follicularAccent,
                                trackColor = auraColors.follicularContainer,
                                icon = Icons.Filled.Medication,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("insights_pill_ring")
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun OverviewStatCard(
    label: String,
    value: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = containerColor),
        shape = MaterialTheme.shapes.medium,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = contentColor,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = contentColor.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CycleTrendBarChart(
    points: List<CycleLengthPoint>,
    selectedIndex: Int?,
    onSelectBar: (Int) -> Unit
) {
    val auraColors = LocalAuraColors.current
    val outlineColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
    val typicalBandColor = auraColors.follicularContainer.copy(alpha = 0.45f)
    val maxDay = maxOf(40, (points.maxOfOrNull { it.cycleLengthDays } ?: 35) + 4)

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(176.dp)
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 18.dp, bottom = 26.dp)
            ) {
                val chartHeight = size.height
                val y21 = chartHeight * (1f - (21f / maxDay.toFloat()))
                val y35 = chartHeight * (1f - (35f / maxDay.toFloat()))

                // Subtle typical 21–35 day reference band
                drawRect(
                    color = typicalBandColor,
                    topLeft = Offset(0f, y35),
                    size = Size(size.width, (y21 - y35).coerceAtLeast(2f))
                )

                val dashEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
                drawLine(
                    color = outlineColor,
                    start = Offset(0f, y21),
                    end = Offset(size.width, y21),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = dashEffect
                )
                drawLine(
                    color = outlineColor,
                    start = Offset(0f, y35),
                    end = Offset(size.width, y35),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = dashEffect
                )
            }

            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                points.forEachIndexed { index, point ->
                    val isSelected = selectedIndex == index
                    val targetFraction = (point.cycleLengthDays.toFloat() / maxDay.toFloat()).coerceIn(0.15f, 1f)
                    val animatedFraction by animateFloatAsState(
                        targetValue = targetFraction,
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        label = "cycle_bar_$index"
                    )
                    val inTypicalRange = point.cycleLengthDays in 21..35
                    val barColor = when {
                        isSelected -> MaterialTheme.colorScheme.primary
                        inTypicalRange -> auraColors.menstrualAccent.copy(alpha = 0.78f)
                        else -> auraColors.ovulationAccent
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSelectBar(index) }
                            .semantics {
                                contentDescription = "Cycle starting ${point.startDateReadable}, ${point.cycleLengthDays} days"
                            }
                            .testTag("insights_cycle_bar_$index"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom
                    ) {
                        Text(
                            text = "${point.cycleLengthDays}d",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            Canvas(
                                modifier = Modifier
                                    .width(24.dp)
                                    .fillMaxHeight(animatedFraction)
                            ) {
                                drawRoundRect(
                                    color = barColor,
                                    cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx())
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = point.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FrequencyBarsList(
    items: List<LabelCount>,
    barColor: Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items.forEach { item ->
            val animatedWidth by animateFloatAsState(
                targetValue = item.fraction.coerceIn(0.08f, 1f),
                animationSpec = spring(stiffness = Spring.StiffnessLow),
                label = "freq_${item.label}"
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${item.count}x",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(animatedWidth)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(barColor)
                    )
                }
            }
        }
    }
}

@Composable
private fun AdherenceRingCard(
    title: String,
    count: Int,
    total: Int,
    subtitle: String,
    accentColor: Color,
    trackColor: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier
) {
    val pct = ((count.toFloat() / total.coerceAtLeast(1)) * 100f).toInt().coerceIn(0, 100)
    val animatedSweep by animateFloatAsState(
        targetValue = (count.toFloat() / total.coerceAtLeast(1)).coerceIn(0f, 1f) * 360f,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "ring_$title"
    )

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.medium,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier.size(84.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize().padding(6.dp)) {
                    val strokePx = 8.dp.toPx()
                    drawArc(
                        color = trackColor,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = accentColor,
                        startAngle = -90f,
                        sweepAngle = animatedSweep,
                        useCenter = false,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )
                }
                Text(
                    text = "$pct%",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun EmptyInsightsBlock(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String,
    onAction: () -> Unit,
    buttonTag: String
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(32.dp)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        FilledTonalButton(
            onClick = onAction,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag(buttonTag)
        ) {
            Text(actionLabel)
        }
    }
}
