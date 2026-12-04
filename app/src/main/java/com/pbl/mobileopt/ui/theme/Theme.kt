package com.pbl.mobileopt.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val LightColors =
    lightColorScheme(
        primary = TealPrimary,
        onPrimary = TealOnPrimary,
        primaryContainer = TealPrimaryContainer,
        onPrimaryContainer = TealOnPrimaryContainer,
        secondary = BlueSecondary,
        onSecondary = BlueOnSecondary,
        secondaryContainer = BlueSecondaryContainer,
        onSecondaryContainer = BlueOnSecondaryContainer,
        background = NeutralBackground,
        onBackground = NeutralOnSurface,
        surface = NeutralSurface,
        onSurface = NeutralOnSurface,
    )

private val DarkColors =
    darkColorScheme(
        primary = TealPrimaryContainer,
        onPrimary = TealOnPrimaryContainer,
        secondary = BlueSecondaryContainer,
        onSecondary = BlueOnSecondaryContainer,
    )

/**
 * App theme. Dark theme is supported; dynamic color is used on Android 12+
 * where available, falling back to the brand palette (ADR-005 minSdk 26).
 */
@Composable
fun MobileOptTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme =
        when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                val context = LocalContext.current
                if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            }
            darkTheme -> DarkColors
            else -> LightColors
        }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        content = content,
    )
}
