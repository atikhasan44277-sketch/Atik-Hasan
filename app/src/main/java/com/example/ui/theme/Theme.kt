package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private val DarkColorScheme =
  darkColorScheme(
    primary = Color(0xFF8AB2FF),
    onPrimary = NavyPrimary,
    primaryContainer = NavyRoyal,
    onPrimaryContainer = Color.White,
    secondary = Color(0xFF5CE09B),
    onSecondary = Color(0xFF00391D),
    secondaryContainer = Color(0xFF0D4E2C),
    onSecondaryContainer = ExpressContainer,
    tertiary = Color(0xFFAEC8FF),
    onTertiary = NavyPrimary,
    tertiaryContainer = NavyRoyal,
    onTertiaryContainer = NavySoft,
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceHigh,
    onSurfaceVariant = DarkMutedInk,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    surfaceContainerLowest = DarkBackground,
    surfaceContainerLow = DarkSurfaceLow,
    surfaceContainer = DarkSurface,
    surfaceContainerHigh = DarkSurfaceHigh,
    surfaceContainerHighest = Color(0xFF233F78),
    error = ErrorDark,
  )

private val LightColorScheme =
  lightColorScheme(
    primary = NavyPrimary,
    onPrimary = Color.White,
    primaryContainer = NavySoft,
    onPrimaryContainer = NavyPrimary,
    secondary = ExpressGreen,
    onSecondary = Color.White,
    secondaryContainer = ExpressContainer,
    onSecondaryContainer = ExpressOnContainer,
    tertiary = NavyBright,
    onTertiary = Color.White,
    tertiaryContainer = NavyLightTint,
    onTertiaryContainer = NavyPrimary,
    background = LightBackground,
    onBackground = NavyPrimary,
    surface = LightSurface,
    onSurface = NavyPrimary,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = NavyMutedInk,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
    surfaceContainerLowest = LightSurface,
    surfaceContainerLow = Color(0xFFF9FBFF),
    surfaceContainer = LightBackground,
    surfaceContainerHigh = LightSurfaceVariant,
    surfaceContainerHighest = Color(0xFFDFE5F2),
    error = ErrorLight,
  )

val TtsShapes =
  Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(26.dp),
  )

@Composable
fun TtsKsaTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  dynamicColor: Boolean = false,
  content: @Composable () -> Unit,
) {
  val colorScheme =
    when {
      dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
        val context = LocalContext.current
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
      }
      darkTheme -> DarkColorScheme
      else -> LightColorScheme
    }

  MaterialTheme(
    colorScheme = colorScheme,
    typography = Typography,
    shapes = TtsShapes,
    content = content,
  )
}
