package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val CalculatorDarkColorScheme = darkColorScheme(
    primary = KeypadOperatorOrange,
    onPrimary = TextPrimary,
    primaryContainer = KeypadOperatorOrangePressed,
    onPrimaryContainer = OledBlack,
    secondary = KeypadFunctionBg,
    onSecondary = TextPrimary,
    secondaryContainer = KeypadDigitBg,
    onSecondaryContainer = TextPrimary,
    tertiary = AccentCyan,
    onTertiary = OledBlack,
    background = OledBlack,
    onBackground = TextPrimary,
    surface = SurfaceElevated,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceCard,
    onSurfaceVariant = TextSecondary,
    surfaceContainerHigh = SurfaceCardHigh,
    outline = DividerSubtle,
    error = AccentRed,
    onError = TextPrimary
)

@Composable
fun SamsungCalculatorTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = CalculatorDarkColorScheme,
        typography = AppTypography,
        content = content
    )
}
