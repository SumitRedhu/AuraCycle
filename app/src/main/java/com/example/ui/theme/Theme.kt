package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.domain.CyclePhase

@Immutable
data class AuraSemanticColors(
    val menstrualAccent: Color,
    val menstrualContainer: Color,
    val menstrualOnContainer: Color,
    val follicularAccent: Color,
    val follicularContainer: Color,
    val follicularOnContainer: Color,
    val ovulationAccent: Color,
    val ovulationContainer: Color,
    val ovulationOnContainer: Color,
    val lutealAccent: Color,
    val lutealContainer: Color,
    val lutealOnContainer: Color,
    val waterAccent: Color,
    val waterContainer: Color
) {
    fun accentFor(phase: CyclePhase): Color = when (phase) {
        CyclePhase.MENSTRUAL -> menstrualAccent
        CyclePhase.FOLLICULAR -> follicularAccent
        CyclePhase.OVULATION -> ovulationAccent
        CyclePhase.LUTEAL -> lutealAccent
    }

    fun containerFor(phase: CyclePhase): Color = when (phase) {
        CyclePhase.MENSTRUAL -> menstrualContainer
        CyclePhase.FOLLICULAR -> follicularContainer
        CyclePhase.OVULATION -> ovulationContainer
        CyclePhase.LUTEAL -> lutealContainer
    }

    fun onContainerFor(phase: CyclePhase): Color = when (phase) {
        CyclePhase.MENSTRUAL -> menstrualOnContainer
        CyclePhase.FOLLICULAR -> follicularOnContainer
        CyclePhase.OVULATION -> ovulationOnContainer
        CyclePhase.LUTEAL -> lutealOnContainer
    }
}

val LocalAuraColors = staticCompositionLocalOf {
    AuraSemanticColors(
        menstrualAccent = TerracottaPrimary,
        menstrualContainer = TerracottaContainer,
        menstrualOnContainer = OnTerracottaContainer,
        follicularAccent = SageSecondary,
        follicularContainer = SageContainer,
        follicularOnContainer = OnSageContainer,
        ovulationAccent = HoneyTertiary,
        ovulationContainer = HoneyContainer,
        ovulationOnContainer = OnHoneyContainer,
        lutealAccent = LavenderLuteal,
        lutealContainer = LavenderContainer,
        lutealOnContainer = OnLavenderContainer,
        waterAccent = WaterTeal,
        waterContainer = WaterTealContainer
    )
}

private val LightColorScheme = lightColorScheme(
    primary = TerracottaPrimary,
    onPrimary = Color.White,
    primaryContainer = TerracottaContainer,
    onPrimaryContainer = OnTerracottaContainer,
    secondary = SageSecondary,
    onSecondary = Color.White,
    secondaryContainer = SageContainer,
    onSecondaryContainer = OnSageContainer,
    tertiary = HoneyTertiary,
    onTertiary = Color.White,
    tertiaryContainer = HoneyContainer,
    onTertiaryContainer = OnHoneyContainer,
    background = IvoryBackground,
    onBackground = PlumInk,
    surface = IvoryBackground,
    onSurface = PlumInk,
    surfaceVariant = LinenSurface,
    onSurfaceVariant = MutedPlumInk,
    surfaceContainerLow = BlushCard,
    surfaceContainer = LinenSurface,
    outline = SoftRoseOutline
)

private val DarkColorScheme = darkColorScheme(
    primary = TerracottaDark,
    onPrimary = Color(0xFF42121A),
    primaryContainer = TerracottaDarkContainer,
    onPrimaryContainer = Color(0xFFFFDADE),
    secondary = SageDark,
    onSecondary = Color(0xFF0E2B1C),
    secondaryContainer = SageDarkContainer,
    onSecondaryContainer = Color(0xFFD5F2E0),
    tertiary = HoneyDark,
    onTertiary = Color(0xFF3E2405),
    tertiaryContainer = HoneyDarkContainer,
    onTertiaryContainer = Color(0xFFFFE5C7),
    background = VelvetPlumBackground,
    onBackground = CreamInk,
    surface = VelvetPlumBackground,
    onSurface = CreamInk,
    surfaceVariant = VelvetSurface,
    onSurfaceVariant = MutedCreamInk,
    surfaceContainerLow = VelvetSurface,
    surfaceContainer = VelvetCard,
    outline = VelvetOutline
)

private val AuraShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp)
)

@Composable
fun AuraCycleTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val semanticColors = if (darkTheme) {
        AuraSemanticColors(
            menstrualAccent = TerracottaDark,
            menstrualContainer = TerracottaDarkContainer,
            menstrualOnContainer = Color(0xFFFFDADE),
            follicularAccent = SageDark,
            follicularContainer = SageDarkContainer,
            follicularOnContainer = Color(0xFFD5F2E0),
            ovulationAccent = HoneyDark,
            ovulationContainer = HoneyDarkContainer,
            ovulationOnContainer = Color(0xFFFFE5C7),
            lutealAccent = LavenderDark,
            lutealContainer = LavenderDarkContainer,
            lutealOnContainer = Color(0xFFEDE2FA),
            waterAccent = Color(0xFF7EC5DE),
            waterContainer = Color(0xFF1D3E4B)
        )
    } else {
        AuraSemanticColors(
            menstrualAccent = TerracottaPrimary,
            menstrualContainer = TerracottaContainer,
            menstrualOnContainer = OnTerracottaContainer,
            follicularAccent = SageSecondary,
            follicularContainer = SageContainer,
            follicularOnContainer = OnSageContainer,
            ovulationAccent = HoneyTertiary,
            ovulationContainer = HoneyContainer,
            ovulationOnContainer = OnHoneyContainer,
            lutealAccent = LavenderLuteal,
            lutealContainer = LavenderContainer,
            lutealOnContainer = OnLavenderContainer,
            waterAccent = WaterTeal,
            waterContainer = WaterTealContainer
        )
    }

    CompositionLocalProvider(LocalAuraColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AuraTypography,
            shapes = AuraShapes,
            content = content
        )
    }
}
