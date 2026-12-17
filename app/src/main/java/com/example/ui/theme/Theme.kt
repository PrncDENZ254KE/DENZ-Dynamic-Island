package com.example.ui.theme

import android.os.Build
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

private val CapsuleDarkColorScheme = darkColorScheme(
    primary = CyanPulse,
    onPrimary = Color(0xFF00242C),
    primaryContainer = CyanContainer,
    onPrimaryContainer = Color(0xFFA5F3FC),
    secondary = IndigoGlow,
    onSecondary = Color(0xFF111536),
    secondaryContainer = IndigoContainer,
    onSecondaryContainer = Color(0xFFE0E7FF),
    tertiary = EmeraldLive,
    onTertiary = Color(0xFF00281C),
    tertiaryContainer = EmeraldContainer,
    onTertiaryContainer = Color(0xFFA7F3D0),
    error = CoralAlert,
    onError = Color(0xFF3D0612),
    errorContainer = CoralContainer,
    onErrorContainer = Color(0xFFFFD5DC),
    background = ObsidianCanvas,
    onBackground = InkPrimary,
    surface = ObsidianSurface,
    onSurface = InkPrimary,
    surfaceVariant = ObsidianSurfaceElevated,
    onSurfaceVariant = InkSecondary,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceElevated,
    surfaceContainerHigh = ObsidianSurfaceHighest,
    outline = ObsidianBorder,
    outlineVariant = Color(0xFF1D2433)
)

private val CapsuleLightColorScheme = lightColorScheme(
    primary = StudioLightPrimary,
    onPrimary = Color.White,
    primaryContainer = StudioLightPrimaryContainer,
    onPrimaryContainer = Color(0xFF075985),
    secondary = StudioLightSecondary,
    onSecondary = Color.White,
    secondaryContainer = StudioLightSecondaryContainer,
    onSecondaryContainer = Color(0xFF312E81),
    tertiary = Color(0xFF059669),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFD1FAE5),
    onTertiaryContainer = Color(0xFF065F46),
    error = Color(0xFFE11D48),
    onError = Color.White,
    errorContainer = Color(0xFFFFE4E6),
    onErrorContainer = Color(0xFF881337),
    background = StudioLightCanvas,
    onBackground = StudioLightInk,
    surface = StudioLightSurface,
    onSurface = StudioLightInk,
    surfaceVariant = StudioLightSurfaceVariant,
    onSurfaceVariant = StudioLightInkSecondary,
    surfaceContainerLow = StudioLightSurface,
    surfaceContainer = Color(0xFFF1F5FB),
    surfaceContainerHigh = StudioLightSurfaceVariant,
    outline = Color(0xFFCBD5E1),
    outlineVariant = Color(0xFFE2E8F0)
)

val CapsuleShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp)
)

@Composable
fun CapsuleTheme(
    darkTheme: Boolean = true,
    useDynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> CapsuleDarkColorScheme
        else -> CapsuleLightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = CapsuleTypography,
        shapes = CapsuleShapes,
        content = content
    )
}
