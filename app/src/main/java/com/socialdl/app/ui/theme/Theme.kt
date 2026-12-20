package com.socialdl.app.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.socialdl.app.data.ThemeMode
import com.socialdl.app.data.ThemePalette

private val NavyLight = lightColorScheme(
    primary = Color(0xFF0F2942),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD6E4F5),
    onPrimaryContainer = Color(0xFF091D30),
    secondary = Color(0xFF1D4ED8),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDBEAFE),
    onSecondaryContainer = Color(0xFF1E3A8A),
    background = Color(0xFFF3F6FA),
    surface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFE5ECF4)
)

private val NavyDark = darkColorScheme(
    primary = Color(0xFF60A5FA),
    onPrimary = Color(0xFF061626),
    primaryContainer = Color(0xFF133354),
    onPrimaryContainer = Color(0xFFD6E4F5),
    secondary = Color(0xFF38BDF8),
    onSecondary = Color(0xFF062033),
    secondaryContainer = Color(0xFF0F2942),
    onSecondaryContainer = Color(0xFFBAE6FD),
    background = Color(0xFF071426),
    surface = Color(0xFF0D1F36),
    surfaceVariant = Color(0xFF152C49)
)

private val OceanLight = lightColorScheme(
    primary = Color(0xFF1D4ED8),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDBEAFE),
    onPrimaryContainer = Color(0xFF1E3A8A),
    secondary = Color(0xFF0284C7),
    onSecondary = Color.White,
    background = Color(0xFFF8FAFC),
    surface = Color.White
)

private val OceanDark = darkColorScheme(
    primary = Color(0xFF60A5FA),
    onPrimary = Color(0xFF0F172A),
    primaryContainer = Color(0xFF1E3A8A),
    onPrimaryContainer = Color(0xFFDBEAFE),
    secondary = Color(0xFF38BDF8),
    onSecondary = Color(0xFF082F49),
    background = Color(0xFF0B1120),
    surface = Color(0xFF111827)
)

private val EmeraldLight = lightColorScheme(
    primary = Color(0xFF0F766E),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCCFBF1),
    onPrimaryContainer = Color(0xFF134E4A),
    secondary = Color(0xFF059669),
    onSecondary = Color.White,
    background = Color(0xFFF3FAF8),
    surface = Color.White
)

private val EmeraldDark = darkColorScheme(
    primary = Color(0xFF2DD4BF),
    onPrimary = Color(0xFF042F2E),
    primaryContainer = Color(0xFF115E59),
    onPrimaryContainer = Color(0xFFCCFBF1),
    secondary = Color(0xFF34D399),
    onSecondary = Color(0xFF022C22),
    background = Color(0xFF061A19),
    surface = Color(0xFF0C2624)
)

private val AmethystLight = lightColorScheme(
    primary = Color(0xFF6D28D9),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFEDE9FE),
    onPrimaryContainer = Color(0xFF4C1D95),
    secondary = Color(0xFF9333EA),
    onSecondary = Color.White,
    background = Color(0xFFFAF8FF),
    surface = Color.White
)

private val AmethystDark = darkColorScheme(
    primary = Color(0xFFC4B5FD),
    onPrimary = Color(0xFF2E1065),
    primaryContainer = Color(0xFF4C1D95),
    onPrimaryContainer = Color(0xFFEDE9FE),
    secondary = Color(0xFFD8B4FE),
    onSecondary = Color(0xFF3B0764),
    background = Color(0xFF120B24),
    surface = Color(0xFF1C1333)
)

private val CrimsonLight = lightColorScheme(
    primary = Color(0xFFBE123C),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFE4E6),
    onPrimaryContainer = Color(0xFF881337),
    secondary = Color(0xFFE11D48),
    onSecondary = Color.White,
    background = Color(0xFFFFF8F9),
    surface = Color.White
)

private val CrimsonDark = darkColorScheme(
    primary = Color(0xFFFDA4AF),
    onPrimary = Color(0xFF4C0519),
    primaryContainer = Color(0xFF881337),
    onPrimaryContainer = Color(0xFFFFE4E6),
    secondary = Color(0xFFFB7185),
    onSecondary = Color(0xFF4C0519),
    background = Color(0xFF1D0A10),
    surface = Color(0xFF2B1018)
)

@Composable
fun SocialDownloaderTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    themePalette: ThemePalette = ThemePalette.NAVY,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val colorScheme: ColorScheme = when (themePalette) {
        ThemePalette.DYNAMIC -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            } else {
                if (darkTheme) NavyDark else NavyLight
            }
        }
        ThemePalette.NAVY -> if (darkTheme) NavyDark else NavyLight
        ThemePalette.OCEAN -> if (darkTheme) OceanDark else OceanLight
        ThemePalette.EMERALD -> if (darkTheme) EmeraldDark else EmeraldLight
        ThemePalette.AMETHYST -> if (darkTheme) AmethystDark else AmethystLight
        ThemePalette.CRIMSON -> if (darkTheme) CrimsonDark else CrimsonLight
    }

    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}
