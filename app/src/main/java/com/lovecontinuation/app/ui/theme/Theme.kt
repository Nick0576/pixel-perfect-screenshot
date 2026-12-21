package com.lovecontinuation.app.ui.theme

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

val Pink40 = Color(0xFFE8709A)
val Pink80 = Color(0xFFFFB3C8)
val PinkGrey10 = Color(0xFF43202E)
val PinkGrey90 = Color(0xFFFFE3EE)

// Love Continuation palette: pastel pink, cream white, soft lavender, warm peach.
val CreamWhite = Color(0xFFFFF9F6)
val SoftLavender = Color(0xFFB9A6E3)
val WarmPeach = Color(0xFFF7B98A)

private val LightColors = lightColorScheme(
    primary = Pink40,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFDCE7),
    onPrimaryContainer = Color(0xFF3E001A),
    secondary = SoftLavender,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFECE4FF),
    onSecondaryContainer = Color(0xFF241A3F),
    tertiary = WarmPeach,
    onTertiary = Color(0xFF3B2100),
    tertiaryContainer = Color(0xFFFFE3CC),
    onTertiaryContainer = Color(0xFF2A1700),
    background = CreamWhite,
    onBackground = Color(0xFF23191C),
    surface = Color(0xFFFFFDFC),
    onSurface = Color(0xFF23191C),
    surfaceVariant = Color(0xFFF4E3E9),
    onSurfaceVariant = Color(0xFF54434A),
    outline = Color(0xFF877079),
    error = Color(0xFFB3261E),
    onError = Color.White
)

private val DarkColors = darkColorScheme(
    primary = Pink80,
    onPrimary = Color(0xFF5C112E),
    primaryContainer = Color(0xFF7F2447),
    onPrimaryContainer = Color(0xFFFFDCE7),
    secondary = Color(0xFFCDBBF0),
    onSecondary = Color(0xFF2C2347),
    secondaryContainer = Color(0xFF443A5E),
    onSecondaryContainer = Color(0xFFECE4FF),
    tertiary = Color(0xFFF2C79E),
    onTertiary = Color(0xFF43290A),
    tertiaryContainer = Color(0xFF5F3F1B),
    onTertiaryContainer = Color(0xFFFFE3CC),
    background = Color(0xFF1E191B),
    onBackground = Color(0xFFEDE0E3),
    surface = Color(0xFF241F21),
    onSurface = Color(0xFFEDE0E3),
    surfaceVariant = Color(0xFF54434A),
    onSurfaceVariant = Color(0xFFD8C2C8),
    outline = Color(0xFFA28C93),
    error = Color(0xFFF2B8B5),
    onError = Color(0xFF601410)
)

@Composable
fun LoveContinuationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColors
        else -> LightColors
    }
    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}
