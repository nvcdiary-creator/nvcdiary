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

@Immutable
data class NvcExtendedColors(
  val isDark: Boolean,
  val cardSurface: Color,
  val cardElevated: Color,
  val cardBorder: Color,
  val inputSurface: Color,
  val navBarSurface: Color,
  val textSecondary: Color,
  val textMuted: Color,
  val tintIndigo: Color,
  val tintViolet: Color,
  val tintBlue: Color,
  val tintEmerald: Color,
  val tintTeal: Color,
  val tintAmber: Color,
  val tintRose: Color,
  val tintSlate: Color,
  val accentIndigo: Color,
  val accentViolet: Color,
  val accentBlue: Color,
  val accentEmerald: Color,
  val accentTeal: Color,
  val accentAmber: Color,
  val accentRose: Color,
  val accentMagenta: Color,
)

private val LightExtendedColors = NvcExtendedColors(
  isDark = false,
  cardSurface = LightCardSurface,
  cardElevated = LightCardElevated,
  cardBorder = LightCardBorder,
  inputSurface = LightInputSurface,
  navBarSurface = LightNavBar,
  textSecondary = LightTextSecondary,
  textMuted = LightTextMuted,
  tintIndigo = LightTintIndigo,
  tintViolet = LightTintViolet,
  tintBlue = LightTintBlue,
  tintEmerald = LightTintEmerald,
  tintTeal = LightTintTeal,
  tintAmber = LightTintAmber,
  tintRose = LightTintRose,
  tintSlate = LightTintSlate,
  accentIndigo = BrandIndigo,
  accentViolet = BrandViolet,
  accentBlue = StatusBlue,
  accentEmerald = StatusEmerald,
  accentTeal = BrandTeal,
  accentAmber = StatusAmber,
  accentRose = StatusRose,
  accentMagenta = StatusMagenta,
)

private val DarkExtendedColors = NvcExtendedColors(
  isDark = true,
  cardSurface = DarkCardSurface,
  cardElevated = DarkCardElevated,
  cardBorder = DarkCardBorder,
  inputSurface = DarkInputSurface,
  navBarSurface = DarkNavBar,
  textSecondary = DarkTextSecondary,
  textMuted = DarkTextMuted,
  tintIndigo = DarkTintIndigo,
  tintViolet = DarkTintViolet,
  tintBlue = DarkTintBlue,
  tintEmerald = DarkTintEmerald,
  tintTeal = DarkTintTeal,
  tintAmber = DarkTintAmber,
  tintRose = DarkTintRose,
  tintSlate = DarkTintSlate,
  accentIndigo = BrandIndigoLight,
  accentViolet = BrandVioletLight,
  accentBlue = StatusBlueLight,
  accentEmerald = StatusEmeraldLight,
  accentTeal = BrandTealLight,
  accentAmber = StatusAmberLight,
  accentRose = StatusRoseLight,
  accentMagenta = StatusMagentaLight,
)

val LocalNvcColors = staticCompositionLocalOf { LightExtendedColors }

private val LightColorScheme = lightColorScheme(
  primary = BrandIndigo,
  onPrimary = Color.White,
  primaryContainer = LightTintIndigo,
  onPrimaryContainer = Color(0xFF1E1B4B),
  secondary = BrandViolet,
  onSecondary = Color.White,
  secondaryContainer = LightTintViolet,
  onSecondaryContainer = Color(0xFF2E1065),
  tertiary = BrandTeal,
  onTertiary = Color.White,
  tertiaryContainer = LightTintTeal,
  onTertiaryContainer = Color(0xFF042F2E),
  background = LightBackground,
  onBackground = LightTextPrimary,
  surface = LightBackground,
  onSurface = LightTextPrimary,
  surfaceVariant = LightCardSurface,
  onSurfaceVariant = LightTextSecondary,
  surfaceContainer = LightCardSurface,
  surfaceContainerLow = Color(0xFFE8EDF5),
  surfaceContainerHigh = LightCardElevated,
  outline = LightCardBorder,
  outlineVariant = Color(0xFFCBD5E1),
  error = StatusRose,
  onError = Color.White,
)

private val DarkColorScheme = darkColorScheme(
  primary = BrandIndigoLight,
  onPrimary = Color(0xFF0F172A),
  primaryContainer = DarkTintIndigo,
  onPrimaryContainer = Color(0xFFE0E7FF),
  secondary = BrandVioletLight,
  onSecondary = Color(0xFF0F172A),
  secondaryContainer = DarkTintViolet,
  onSecondaryContainer = Color(0xFFEDE9FE),
  tertiary = BrandTealLight,
  onTertiary = Color(0xFF042F2E),
  tertiaryContainer = DarkTintTeal,
  onTertiaryContainer = Color(0xFFCCFBF1),
  background = DarkBackground,
  onBackground = DarkTextPrimary,
  surface = DarkBackground,
  onSurface = DarkTextPrimary,
  surfaceVariant = DarkCardSurface,
  onSurfaceVariant = DarkTextSecondary,
  surfaceContainer = DarkCardSurface,
  surfaceContainerLow = Color(0xFF141C2B),
  surfaceContainerHigh = DarkCardElevated,
  outline = DarkCardBorder,
  outlineVariant = Color(0xFF283548),
  error = StatusRoseLight,
  onError = Color(0xFF4C0519),
)

private val NvcShapes = Shapes(
  small = RoundedCornerShape(10.dp),
  medium = RoundedCornerShape(16.dp),
  large = RoundedCornerShape(22.dp),
  extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun NvcDiaryTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
  val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors

  CompositionLocalProvider(LocalNvcColors provides extendedColors) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = AppTypography,
      shapes = NvcShapes,
      content = content,
    )
  }
}

object NvcTheme {
  val colors: NvcExtendedColors
    @Composable get() = LocalNvcColors.current
}
