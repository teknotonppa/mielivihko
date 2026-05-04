package fi.mielivihko.app.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import fi.mielivihko.app.ui.theme.MielivihkoColors as MC

private val LightScheme = lightColorScheme(
    primary = MC.Accent,
    onPrimary = MC.OnAccent,
    primaryContainer = MC.Accent.copy(alpha = 0.12f),
    onPrimaryContainer = MC.OnBackgroundLight,
    background = MC.BackgroundLight,
    onBackground = MC.OnBackgroundLight,
    surface = MC.SurfaceLight,
    onSurface = MC.OnBackgroundLight,
    surfaceVariant = MC.SurfaceLight,
    onSurfaceVariant = MC.OnSurfaceVariantLight,
    outline = MC.OutlineLight,
    error = MC.Danger,
    onError = Color.White,
)

private val DarkScheme = darkColorScheme(
    primary = MC.Accent,
    onPrimary = MC.OnAccent,
    primaryContainer = MC.Accent.copy(alpha = 0.18f),
    onPrimaryContainer = MC.OnBackgroundDark,
    background = MC.BackgroundDark,
    onBackground = MC.OnBackgroundDark,
    surface = MC.SurfaceDark,
    onSurface = MC.OnBackgroundDark,
    surfaceVariant = MC.SurfaceDark,
    onSurfaceVariant = MC.OnSurfaceVariantDark,
    outline = MC.OutlineDark,
    error = MC.Danger,
    onError = Color.White,
)

@Composable
fun MielivihkoTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colors = if (darkTheme) DarkScheme else LightScheme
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
