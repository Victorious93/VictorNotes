package ai.victorious.notes.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** Victorious Framework fleet palette. Dark only for now; no white backgrounds anywhere. */
object Neon {
    val Background = Color(0xFF0B0F1A)
    val Surface = Color(0xFF121829)
    val SurfaceHigh = Color(0xFF1A2238)
    val Cyan = Color(0xFF00E5FF)
    val Magenta = Color(0xFFFF2BD6)
    val Text = Color(0xFFE6F7FF)
    val TextDim = Color(0xFF8FA3BF)
    val Danger = Color(0xFFFF5C7A)
    val Ok = Color(0xFF3DFFB0)
}

private val scheme = darkColorScheme(
    primary = Neon.Cyan,
    onPrimary = Neon.Background,
    primaryContainer = Color(0xFF003A44),
    onPrimaryContainer = Neon.Cyan,
    secondary = Neon.Magenta,
    onSecondary = Neon.Background,
    secondaryContainer = Color(0xFF4A0B3F),
    onSecondaryContainer = Neon.Magenta,
    tertiary = Neon.Ok,
    background = Neon.Background,
    onBackground = Neon.Text,
    surface = Neon.Surface,
    onSurface = Neon.Text,
    surfaceVariant = Neon.SurfaceHigh,
    onSurfaceVariant = Neon.TextDim,
    surfaceContainer = Neon.Surface,
    surfaceContainerHigh = Neon.SurfaceHigh,
    surfaceContainerHighest = Neon.SurfaceHigh,
    surfaceContainerLow = Neon.Background,
    surfaceContainerLowest = Neon.Background,
    outline = Color(0xFF2A3A5C),
    outlineVariant = Color(0xFF1F2A44),
    error = Neon.Danger,
    onError = Neon.Background,
)

@Composable
fun VictorNotesTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = scheme, typography = Typography(), content = content)
}
