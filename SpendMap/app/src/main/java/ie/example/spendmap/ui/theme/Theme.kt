
package ie.example.spendmap.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

// SpendMap light theme
private val LightColorScheme = lightColorScheme(
    primary = SpendMapGreen,
    onPrimary = SpendMapSurface,

    secondary = SpendMapGreenDark,
    onSecondary = SpendMapSurface,

    tertiary = SpendMapOrange,
    onTertiary = SpendMapText,

    // Soft green backgrounds for grouped content and highlighted sections.
    primaryContainer = androidx.compose.ui.graphics.Color(0xFFDCEFE3),
    onPrimaryContainer = androidx.compose.ui.graphics.Color(0xFF173D28),

    secondaryContainer = androidx.compose.ui.graphics.Color(0xFFE5F1E8),
    onSecondaryContainer = androidx.compose.ui.graphics.Color(0xFF244B32),

    tertiaryContainer = androidx.compose.ui.graphics.Color(0xFFE1EDE3),

    background = SpendMapBackground,
    onBackground = SpendMapText,

    surface = SpendMapSurface,
    onSurface = SpendMapText,

    surfaceVariant = SpendMapGreenLight,
    onSurfaceVariant = SpendMapTextSecondary,

    // Soft red is reserved for errors, such as going over the budget.
    error = SpendMapRed,
    onError = SpendMapSurface,
    errorContainer = androidx.compose.ui.graphics.Color(0xFFFCE8E6),
    onErrorContainer = androidx.compose.ui.graphics.Color(0xFF7F1D1D)
)

// SpendMap dark theme
private val DarkColorScheme = darkColorScheme(
    primary = SpendMapGreen,
    onPrimary = SpendMapSurface,

    secondary = SpendMapGreenLight,
    onSecondary = SpendMapDarkBackground,

    tertiary = SpendMapOrange,
    onTertiary = SpendMapDarkBackground,

    // Dark green container backgrounds with lighter readable text.
    primaryContainer = androidx.compose.ui.graphics.Color(0xFF244B35),
    onPrimaryContainer = androidx.compose.ui.graphics.Color(0xFFD8F0DF),

    secondaryContainer = androidx.compose.ui.graphics.Color(0xFF2D4937),
    onSecondaryContainer = androidx.compose.ui.graphics.Color(0xFFDCEBDD),

    tertiaryContainer = androidx.compose.ui.graphics.Color(0xFF355441),

    background = SpendMapDarkBackground,
    onBackground = SpendMapDarkText,

    surface = SpendMapDarkSurface,
    onSurface = SpendMapDarkText,

    surfaceVariant = SpendMapGreenDark,
    onSurfaceVariant = SpendMapGreenLight,

    // A darker red background keeps error messages readable in dark mode.
    error = SpendMapRed,
    onError = SpendMapSurface,
    errorContainer = androidx.compose.ui.graphics.Color(0xFF5C2626),
    onErrorContainer = androidx.compose.ui.graphics.Color(0xFFFFDAD6)
)

@Composable
fun SpendMapTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    // Select the colour scheme based on the current theme.
    val colorScheme = if (darkTheme) {
        DarkColorScheme
    } else {
        LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
