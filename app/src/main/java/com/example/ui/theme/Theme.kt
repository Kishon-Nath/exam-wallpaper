package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val BrutalAmoledColorScheme = darkColorScheme(
    primary = AmoledColors.CrimsonPrimaryButton,
    onPrimary = AmoledColors.TextWhite,
    primaryContainer = AmoledColors.TodayCellFill,
    onPrimaryContainer = AmoledColors.CrimsonHero,
    secondary = AmoledColors.AmberPaper,
    onSecondary = AmoledColors.PureBlack,
    tertiary = AmoledColors.CrimsonLoss,
    onTertiary = AmoledColors.TextWhite,
    background = AmoledColors.PureBlack,
    onBackground = AmoledColors.TextWhite,
    surface = AmoledColors.PureBlack,
    onSurface = AmoledColors.TextWhite,
    surfaceVariant = AmoledColors.TelemetryFill,
    onSurfaceVariant = AmoledColors.TextMuted,
    outline = AmoledColors.TelemetryBorder,
    outlineVariant = AmoledColors.PastCellBorder,
    error = AmoledColors.CrimsonHero,
    onError = AmoledColors.TextWhite
)

@Composable
fun ExamCountdownTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = BrutalAmoledColorScheme,
        typography = AppTypography,
        content = content
    )
}
