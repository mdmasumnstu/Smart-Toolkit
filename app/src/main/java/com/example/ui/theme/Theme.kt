package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private val DarkColorScheme = darkColorScheme(
    primary = BlueDarkPrimary,
    onPrimary = Slate950,
    primaryContainer = Color(0xFF1E3A8A),
    onPrimaryContainer = Color(0xFFDBEAFE),
    secondary = BlueDarkSecondary,
    onSecondary = Slate950,
    secondaryContainer = Color(0xFF155E75),
    onSecondaryContainer = Color(0xFFCFFAFE),
    tertiary = BlueDarkTertiary,
    onTertiary = Slate950,
    tertiaryContainer = Color(0xFF4C1D95),
    onTertiaryContainer = Color(0xFFEDE9FE),
    background = Slate950,
    onBackground = Color(0xFFF8FAFC),
    surface = Slate800,
    onSurface = Color(0xFFF8FAFC),
    surfaceVariant = Slate700,
    onSurfaceVariant = Color(0xFFCBD5E1),
    surfaceContainerLow = Slate900,
    surfaceContainer = Slate800,
    surfaceContainerHigh = Slate700,
    outline = Color(0xFF475C87),
    outlineVariant = Color(0xFF2B3D63)
)

private val LightColorScheme = lightColorScheme(
    primary = BluePrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDBEAFE),
    onPrimaryContainer = Color(0xFF1E3A8A),
    secondary = BlueSecondary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFCFFAFE),
    onSecondaryContainer = Color(0xFF0E7490),
    tertiary = BlueTertiary,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFEDE9FE),
    onTertiaryContainer = Color(0xFF5B21B6),
    background = Slate50,
    onBackground = Color(0xFF0F172A),
    surface = Color(0xFFFCFDFF),
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Slate100,
    onSurfaceVariant = Color(0xFF475569),
    surfaceContainerLow = Color(0xFFF6F9FE),
    surfaceContainer = Color(0xFFFCFDFF),
    surfaceContainerHigh = Slate100,
    outline = Color(0xFF94A3B8),
    outlineVariant = Slate200
)

@Composable
fun studioCardBorder(alpha: Float = 0.72f): BorderStroke {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val borderColor = MaterialTheme.colorScheme.outlineVariant.copy(
        alpha = if (isDark) alpha * 0.9f else alpha
    )
    return BorderStroke(1.dp, borderColor)
}

@Composable
fun colorfulCardBorder(accent: Color, alpha: Float = 0.34f): BorderStroke {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    return BorderStroke(1.dp, accent.copy(alpha = if (isDark) alpha * 1.35f else alpha))
}

@Composable
fun colorfulCardBrush(
    primaryAccent: Color,
    secondaryAccent: Color = primaryAccent
): Brush {
    val surface = MaterialTheme.colorScheme.surface
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val startBlend = lerp(surface, primaryAccent, if (isDark) 0.24f else 0.14f)
    val midBlend = lerp(surface, secondaryAccent, if (isDark) 0.14f else 0.08f)
    val endBlend = lerp(surface, secondaryAccent, if (isDark) 0.09f else 0.03f)
    return Brush.linearGradient(listOf(startBlend, midBlend, endBlend))
}

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
}
