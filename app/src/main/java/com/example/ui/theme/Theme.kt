package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.core.FontScaleOption
import com.example.core.ThemeMode

private val LightColorScheme = lightColorScheme(
    primary = SphereTealPrimary,
    onPrimary = Color.White,
    primaryContainer = SphereTealContainerLight,
    onPrimaryContainer = Color(0xFF04302D),
    secondary = SphereCobalt,
    onSecondary = Color.White,
    secondaryContainer = SphereCobaltContainerLight,
    onSecondaryContainer = Color(0xFF0E2352),
    tertiary = SphereCoral,
    onTertiary = Color.White,
    tertiaryContainer = SphereCoralContainerLight,
    onTertiaryContainer = Color(0xFF471804),
    background = PearlBackground,
    onBackground = InkDark,
    surface = PearlSurface,
    onSurface = InkDark,
    surfaceVariant = PearlSurfaceVariant,
    onSurfaceVariant = InkMuted,
    outline = PearlOutline,
    error = DangerCrimson,
    onError = Color.White
)

private val DarkColorScheme = darkColorScheme(
    primary = SphereTealDark,
    onPrimary = Color(0xFF022825),
    primaryContainer = SphereTealContainerDark,
    onPrimaryContainer = Color(0xFFC5F4EE),
    secondary = SphereCobaltDark,
    onSecondary = Color(0xFF061A42),
    secondaryContainer = SphereCobaltContainerDark,
    onSecondaryContainer = Color(0xFFDBE7FF),
    tertiary = SphereCoralDark,
    onTertiary = Color(0xFF3A1303),
    tertiaryContainer = SphereCoralContainerDark,
    onTertiaryContainer = Color(0xFFFFE1D2),
    background = MidnightBackground,
    onBackground = MistLight,
    surface = MidnightSurface,
    onSurface = MistLight,
    surfaceVariant = MidnightSurfaceVariant,
    onSurfaceVariant = MistMuted,
    outline = MidnightOutline,
    error = Color(0xFFFF6B6B),
    onError = Color(0xFF3B0505)
)

private val AmoledColorScheme = DarkColorScheme.copy(
    background = AmoledBackground,
    surface = AmoledSurface,
    surfaceVariant = AmoledSurfaceVariant,
    outline = Color(0xFF20323A)
)

val ConnectSphereShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun ConnectSphereTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    fontScaleOption: FontScaleOption = FontScaleOption.NORMAL,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val colorScheme = when (themeMode) {
        ThemeMode.LIGHT -> LightColorScheme
        ThemeMode.DARK -> DarkColorScheme
        ThemeMode.AMOLED -> AmoledColorScheme
        ThemeMode.SYSTEM -> if (systemDark) DarkColorScheme else LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = buildConnectSphereTypography(fontScaleOption.multiplier),
        shapes = ConnectSphereShapes,
        content = content
    )
}
