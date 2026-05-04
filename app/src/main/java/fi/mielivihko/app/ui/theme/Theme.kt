package fi.mielivihko.app.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import fi.mielivihko.app.domain.ThemeMode
import fi.mielivihko.app.ui.theme.MielivihkoColors as MC

private val LightScheme = lightColorScheme(
    primary = MC.Accent, onPrimary = MC.OnAccent,
    primaryContainer = MC.AccentSoft, onPrimaryContainer = MC.OnBackgroundLight,
    background = MC.BackgroundLight, onBackground = MC.OnBackgroundLight,
    surface = MC.SurfaceLight, onSurface = MC.OnBackgroundLight,
    surfaceVariant = MC.SurfaceLight, onSurfaceVariant = MC.OnSurfaceVariantLight,
    outline = MC.OutlineLight,
    error = MC.Danger, onError = Color.White,
)

private val DarkScheme = darkColorScheme(
    primary = MC.Accent, onPrimary = MC.OnAccent,
    primaryContainer = MC.AccentSoft, onPrimaryContainer = MC.OnBackgroundDark,
    background = MC.BackgroundDark, onBackground = MC.OnBackgroundDark,
    surface = MC.SurfaceDark, onSurface = MC.OnBackgroundDark,
    surfaceVariant = MC.SurfaceDark, onSurfaceVariant = MC.OnSurfaceVariantDark,
    outline = MC.OutlineDark,
    error = MC.Danger, onError = Color.White,
)

@Composable
fun MielivihkoTheme(
    themeMode: ThemeMode = ThemeMode.AUTO,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val darkTheme = when (themeMode) {
        ThemeMode.AUTO -> systemDark
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }

    val ctx = LocalContext.current
    val baseColors = when {
        dynamicColor && Build.VERSION.SDK_INT >= 31 -> {
            if (darkTheme) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx)
        }
        darkTheme -> DarkScheme
        else -> LightScheme
    }

    // Säilytetään amber-aksentti JA brändin pintavärit silloinkin kun käyttäjä valitsee
    // Material You:n. Material You vaikuttaa vain secondary/tertiary-väreihin, joita
    // ei käytetä missään näkyvässä UI-elementissä.
    val colors = baseColors.copy(
        primary = MC.Accent,
        onPrimary = MC.OnAccent,
        primaryContainer = MC.AccentSoft,
        background = if (darkTheme) MC.BackgroundDark else MC.BackgroundLight,
        onBackground = if (darkTheme) MC.OnBackgroundDark else MC.OnBackgroundLight,
        surface = if (darkTheme) MC.SurfaceDark else MC.SurfaceLight,
        onSurface = if (darkTheme) MC.OnBackgroundDark else MC.OnBackgroundLight,
        surfaceVariant = if (darkTheme) MC.SurfaceDark else MC.SurfaceLight,
        onSurfaceVariant = if (darkTheme) MC.OnSurfaceVariantDark else MC.OnSurfaceVariantLight,
    )

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    MaterialTheme(
        colorScheme = colors,
        typography = MielivihkoTypography,
        content = content,
    )
}
