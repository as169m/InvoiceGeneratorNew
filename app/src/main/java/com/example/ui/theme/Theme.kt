package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.example.domain.model.AccentPreset
import com.example.domain.model.ThemePreference

@Composable
fun InvoiceStudioTheme(
    themePreference: ThemePreference = ThemePreference.SYSTEM,
    accentPreset: AccentPreset = AccentPreset.ROYAL_BLUE,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themePreference) {
        ThemePreference.SYSTEM -> isSystemInDarkTheme()
        ThemePreference.LIGHT -> false
        ThemePreference.DARK -> true
    }

    val primaryColor = Color(accentPreset.primaryHex)
    val secondaryColor = Color(accentPreset.secondaryHex)

    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = primaryColor,
            onPrimary = Color.White,
            primaryContainer = primaryColor.copy(alpha = 0.22f),
            onPrimaryContainer = Color(0xFFDBEAFE),
            secondary = secondaryColor,
            onSecondary = Color.White,
            secondaryContainer = secondaryColor.copy(alpha = 0.22f),
            onSecondaryContainer = Color(0xFFEDE9FE),
            background = DarkBackground,
            onBackground = DarkTextPrimary,
            surface = DarkSurface,
            onSurface = DarkTextPrimary,
            surfaceVariant = DarkSurfaceVariant,
            onSurfaceVariant = DarkTextSecondary,
            outline = DarkOutline,
            outlineVariant = Color(0xFF1E293B),
            error = FinanceError,
            onError = Color.White,
            errorContainer = FinanceErrorDarkBg,
            onErrorContainer = Color(0xFFFCA5A5)
        )
    } else {
        lightColorScheme(
            primary = primaryColor,
            onPrimary = Color.White,
            primaryContainer = primaryColor.copy(alpha = 0.12f),
            onPrimaryContainer = primaryColor,
            secondary = secondaryColor,
            onSecondary = Color.White,
            secondaryContainer = secondaryColor.copy(alpha = 0.12f),
            onSecondaryContainer = secondaryColor,
            background = LightBackground,
            onBackground = LightTextPrimary,
            surface = LightSurface,
            onSurface = LightTextPrimary,
            surfaceVariant = LightSurfaceVariant,
            onSurfaceVariant = LightTextSecondary,
            outline = LightOutline,
            outlineVariant = Color(0xFFF1F5F9),
            error = FinanceError,
            onError = Color.White,
            errorContainer = FinanceErrorBg,
            onErrorContainer = FinanceError
        )
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = InvoiceStudioTypography,
        content = content
    )
}
