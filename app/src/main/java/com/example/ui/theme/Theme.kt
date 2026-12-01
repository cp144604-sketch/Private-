package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val PrivateDarkColorScheme =
  darkColorScheme(
    primary = VaultPurple,
    onPrimary = TextPrimary,
    primaryContainer = VaultPurpleMuted,
    onPrimaryContainer = VaultPurpleBright,
    secondary = VaultFlame,
    onSecondary = TextPrimary,
    secondaryContainer = VaultSurfaceElevated,
    onSecondaryContainer = TextPrimary,
    tertiary = VaultCyan,
    onTertiary = VaultBlack,
    background = VaultBlack,
    onBackground = TextPrimary,
    surface = VaultSurface,
    onSurface = TextPrimary,
    surfaceVariant = VaultSurfaceElevated,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = VaultBlack,
    surfaceContainerLow = VaultSurface,
    surfaceContainer = VaultSurface,
    surfaceContainerHigh = VaultSurfaceElevated,
    surfaceContainerHighest = VaultSurfaceHighest,
    outline = VaultBorder,
    outlineVariant = VaultBorder,
    error = VaultRose,
    onError = TextPrimary,
  )

private val PrivateShapes =
  Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp),
  )

@Composable
fun PrivateVaultTheme(
  isGujarati: Boolean = false,
  content: @Composable () -> Unit,
) {
  MaterialTheme(
    colorScheme = PrivateDarkColorScheme,
    typography = buildVaultTypography(isGujarati = isGujarati),
    shapes = PrivateShapes,
    content = content,
  )
}
