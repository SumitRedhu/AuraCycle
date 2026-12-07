package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.domain.CyclePhase
import com.example.domain.CycleSnapshot
import com.example.ui.theme.LocalAuraColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun CycleWheel(
    snapshot: CycleSnapshot,
    modifier: Modifier = Modifier
) {
    val auraColors = LocalAuraColors.current
    val totalDays = snapshot.effectiveCycleLength.coerceAtLeast(21)

    val menstrualDays = snapshot.menstrualEndDay.toFloat()
    val follicularDays = (snapshot.follicularEndDay - snapshot.menstrualEndDay).coerceAtLeast(1).toFloat()
    val ovulationDays = ((snapshot.ovulationDayNumber + 1) - snapshot.follicularEndDay).coerceAtLeast(1).toFloat()
    val lutealDays = (totalDays - (snapshot.ovulationDayNumber + 1)).coerceAtLeast(1).toFloat()

    val targetProgress = if (snapshot.hasHistory) {
        ((snapshot.currentCycleDay - 0.5f) / totalDays.toFloat()).coerceIn(0f, 1f)
    } else {
        0.05f
    }

    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "cycle_wheel_progress"
    )

    val activeAccent = auraColors.accentFor(snapshot.currentPhase)
    val activeContainer = auraColors.containerFor(snapshot.currentPhase)
    val activeOnContainer = auraColors.onContainerFor(snapshot.currentPhase)
    val surfaceBg = MaterialTheme.colorScheme.surfaceContainerLow

    val description = if (snapshot.hasHistory) {
        "Cycle day ${snapshot.currentCycleDay} of $totalDays, ${snapshot.currentPhase.title}"
    } else {
        "Cycle wheel ready, log your period to begin tracking"
    }

    Box(
        modifier = modifier
            .size(252.dp)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(14.dp)) {
            val strokePx = 22.dp.toPx()
            val diameter = size.minDimension - strokePx
            val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
            val arcSize = Size(diameter, diameter)
            val gapDeg = 5f
            val availableDeg = 360f - (gapDeg * 4f)

            val segments = listOf(
                CyclePhase.MENSTRUAL to (menstrualDays / totalDays) * availableDeg,
                CyclePhase.FOLLICULAR to (follicularDays / totalDays) * availableDeg,
                CyclePhase.OVULATION to (ovulationDays / totalDays) * availableDeg,
                CyclePhase.LUTEAL to (lutealDays / totalDays) * availableDeg
            )

            // Soft inner halo
            drawCircle(
                color = surfaceBg,
                radius = (diameter - strokePx) / 2f
            )

            var startAngle = -90f + gapDeg / 2f
            segments.forEach { (phase, sweep) ->
                val isCurrent = snapshot.hasHistory && phase == snapshot.currentPhase
                val baseColor = auraColors.accentFor(phase)
                val segColor = if (isCurrent) baseColor else baseColor.copy(alpha = 0.28f)

                drawArc(
                    color = segColor,
                    startAngle = startAngle,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(
                        width = if (isCurrent) strokePx * 1.12f else strokePx * 0.85f,
                        cap = StrokeCap.Round
                    )
                )
                startAngle += sweep + gapDeg
            }

            // Current day marker bead along the ring
            if (snapshot.hasHistory) {
                val angleRad = (-90f + animatedProgress * 360f) * (PI / 180.0)
                val radius = diameter / 2f
                val cx = size.width / 2f + (radius * cos(angleRad)).toFloat()
                val cy = size.height / 2f + (radius * sin(angleRad)).toFloat()

                drawCircle(
                    color = Color.White,
                    radius = 10.dp.toPx(),
                    center = Offset(cx, cy)
                )
                drawCircle(
                    color = activeAccent,
                    radius = 6.dp.toPx(),
                    center = Offset(cx, cy)
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 32.dp)
        ) {
            Surface(
                color = activeContainer,
                shape = CircleShape
            ) {
                Text(
                    text = if (snapshot.hasHistory) snapshot.currentPhase.shortLabel.uppercase() else "WELCOME",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = activeOnContainer,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = if (snapshot.hasHistory) "Day ${snapshot.currentCycleDay}" else "AuraCycle",
                style = MaterialTheme.typography.displayMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(4.dp))

            val subtext = when {
                !snapshot.hasHistory -> "Tap Log Period to start"
                snapshot.activePeriod != null -> "Period active"
                snapshot.isInFertileWindow -> "Fertile window"
                snapshot.daysUntilNextPeriod != null && snapshot.daysUntilNextPeriod >= 0 ->
                    "${snapshot.daysUntilNextPeriod}d to next period"
                else -> "Cycle tracking"
            }

            Text(
                text = subtext,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}
