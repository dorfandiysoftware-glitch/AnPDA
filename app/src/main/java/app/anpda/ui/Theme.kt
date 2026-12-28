package app.anpda.ui

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val Black = Color.Black

private fun ColorScheme.amoled(): ColorScheme = copy(
    background = Black,
    surface = Black,
    surfaceDim = Black,
    surfaceBright = Color(0xFF1E1E1E),
    surfaceContainerLowest = Black,
    surfaceContainerLow = Color(0xFF0A0A0A),
    surfaceContainer = Color(0xFF111111),
    surfaceContainerHigh = Color(0xFF181818),
    surfaceContainerHighest = Color(0xFF202020),
)

private val FallbackDark = darkColorScheme(primary = Color(0xFFAAC7FF), primaryContainer = Color(0xFF1B3F73))
private val FallbackLight = lightColorScheme(primary = Color(0xFF2A5DA8))

@Composable
fun AnPdaTheme(content: @Composable () -> Unit) {
    val ctx = LocalContext.current
    val dark = isSystemInDarkTheme()
    val dyn = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val scheme = if (dark) (if (dyn) dynamicDarkColorScheme(ctx) else FallbackDark).amoled()
    else if (dyn) dynamicLightColorScheme(ctx) else FallbackLight
    MaterialExpressiveTheme(colorScheme = scheme, motionScheme = MotionScheme.expressive(), content = content)
}
