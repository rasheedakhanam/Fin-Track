package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val DarkColorScheme =
  darkColorScheme(
    primary = VaultEmeraldDark,
    onPrimary = MidnightNavy,
    primaryContainer = VaultEmeraldContainerDark,
    onPrimaryContainer = VaultEmeraldContainer,
    secondary = AccentBlue,
    onSecondary = InkLight,
    background = ObsidianBg,
    onBackground = InkLight,
    surface = ObsidianSurface,
    onSurface = InkLight,
    surfaceVariant = ObsidianSurfaceVariant,
    onSurfaceVariant = InkLightMuted,
    outline = SlateBorderDark,
    error = ExpenseRed,
    onError = InkLight,
  )

private val LightColorScheme =
  lightColorScheme(
    primary = VaultEmerald,
    onPrimary = PureSurface,
    primaryContainer = VaultEmeraldContainer,
    onPrimaryContainer = MidnightNavy,
    secondary = AccentBlue,
    onSecondary = PureSurface,
    background = PorcelainBg,
    onBackground = InkPrimary,
    surface = PureSurface,
    onSurface = InkPrimary,
    surfaceVariant = PorcelainBg,
    onSurfaceVariant = InkSecondary,
    outline = SlateBorder,
    error = ExpenseRed,
    onError = PureSurface,
  )

private val FinTrackShapes =
  Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
  )

@Composable
fun FinTrackTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
  MaterialTheme(
    colorScheme = colorScheme,
    typography = Typography,
    shapes = FinTrackShapes,
    content = content,
  )
}
