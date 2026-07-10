package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme =
  darkColorScheme(
    primary = IndigoPrimary,
    onPrimary = SlateDarkBg,
    secondary = CyanAccent,
    onSecondary = SlateDarkBg,
    tertiary = SecureGold,
    background = SlateDarkBg,
    surface = GlassBg,
    onBackground = TextLight,
    onSurface = TextLight,
    surfaceVariant = GlassBgStrong,
    onSurfaceVariant = TextLight
  )

private val LightColorScheme =
  lightColorScheme(
    primary = Purple40,
    secondary = Pink40,
    tertiary = SecureGold,
    background = Color(0xFFF8FAFC),
    surface = Color.White,
    onBackground = SlateDarkBg,
    onSurface = SlateDarkBg
  )

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = true, // Force dark theme by default for secure feeling
  dynamicColor: Boolean = false, // Disable dynamic colors to preserve our beautiful secure theme
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

  MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
}
