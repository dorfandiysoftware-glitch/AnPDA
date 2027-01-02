package app.anpda.ui

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/** Visual styles: the default Material 3 Expressive, a translucent "liquid glass" look and a flat Metro (Windows Phone) look. */
object Style {
    const val MATERIAL = "material"
    const val GLASS = "glass"
    const val METRO = "metro"
}

/** Current look, set by [AnPdaTheme] before any screen is composed (the whole tree is rebuilt when it changes). */
object Look {
    var style: String = Style.MATERIAL
    var dark: Boolean = true

    /** Corner shape for a card/sheet of nominal radius [n] dp: rounder for glass, square for Metro. */
    fun shape(n: Int): Shape = when (style) {
        Style.METRO -> RectangleShape
        Style.GLASS -> RoundedCornerShape((n * 5 / 4).dp)
        else -> RoundedCornerShape(n.dp)
    }
}

/** Soft colored light behind everything so the translucent glass panels have something to show. */
fun Modifier.glassBackdrop(dark: Boolean): Modifier = drawBehind {
    val w = size.width
    val h = size.height
    drawRect(if (dark) Color(0xFF0A0D1C) else Color(0xFFEAF0FF))
    fun blob(c: Color, cx: Float, cy: Float, r: Float) =
        drawRect(Brush.radialGradient(listOf(c, Color.Transparent), center = Offset(cx * w, cy * h), radius = r * w), size = size)
    if (dark) {
        blob(Color(0x995B3CC4), 0.05f, 0.08f, 0.9f)
        blob(Color(0x800FA3B1), 0.95f, 0.85f, 0.9f)
        blob(Color(0x66D13F8F), 0.9f, 0.3f, 0.6f)
    } else {
        blob(Color(0x88B39DFF), 0.05f, 0.08f, 0.9f)
        blob(Color(0x8862D6E0), 0.95f, 0.85f, 0.9f)
        blob(Color(0x66FFA6D2), 0.9f, 0.3f, 0.6f)
    }
}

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

/** Translucent panels over [glassBackdrop]; menus and dialogs (High/Highest) stay nearly opaque so text remains readable. */
private fun ColorScheme.glass(dark: Boolean): ColorScheme =
    if (dark) copy(
        background = Color.Transparent,
        surface = Color.Transparent,
        surfaceDim = Color.Transparent,
        surfaceContainerLowest = Color(0x14FFFFFF),
        surfaceContainerLow = Color(0x1AFFFFFF),
        surfaceContainer = Color(0x26FFFFFF),
        surfaceContainerHigh = Color(0xE61E2238),
        surfaceContainerHighest = Color(0xF0262A44),
        primary = Color(0xFFB8C7FF), onPrimary = Color(0xFF0B1650),
        primaryContainer = Color(0x4D8FA8FF), onPrimaryContainer = Color(0xFFE4E9FF),
        onSurface = Color(0xFFF2F4FF), onSurfaceVariant = Color(0xFFC6CAE0),
    ) else copy(
        background = Color.Transparent,
        surface = Color.Transparent,
        surfaceDim = Color.Transparent,
        surfaceContainerLowest = Color(0x66FFFFFF),
        surfaceContainerLow = Color(0x80FFFFFF),
        surfaceContainer = Color(0x99FFFFFF),
        surfaceContainerHigh = Color(0xF2F4F6FF),
        surfaceContainerHighest = Color(0xF8FFFFFF),
        primary = Color(0xFF3F51B5), onPrimary = Color.White,
        primaryContainer = Color(0x66B8C7FF), onPrimaryContainer = Color(0xFF0B1650),
    )

private val MetroBlue = Color(0xFF1BA1E2)

private fun metroScheme(dark: Boolean): ColorScheme = if (dark) darkColorScheme(
    primary = MetroBlue, onPrimary = Color.White, primaryContainer = MetroBlue, onPrimaryContainer = Color.White,
    secondary = Color(0xFFA4C400), tertiary = Color(0xFFF0A30A),
    background = Black, onBackground = Color.White, surface = Black, onSurface = Color.White, onSurfaceVariant = Color(0xFFBDBDBD),
    surfaceContainerLowest = Black, surfaceContainerLow = Color(0xFF151515), surfaceContainer = Color(0xFF1F1F1F),
    surfaceContainerHigh = Color(0xFF2B2B2B), surfaceContainerHighest = Color(0xFF363636),
    outline = Color(0xFF6B6B6B), outlineVariant = Color(0xFF3A3A3A),
) else lightColorScheme(
    primary = MetroBlue, onPrimary = Color.White, primaryContainer = MetroBlue, onPrimaryContainer = Color.White,
    secondary = Color(0xFF60A917), tertiary = Color(0xFFF0A30A),
    background = Color.White, onBackground = Color.Black, surface = Color.White, onSurface = Color.Black, onSurfaceVariant = Color(0xFF555555),
    surfaceContainerLowest = Color.White, surfaceContainerLow = Color(0xFFF2F2F2), surfaceContainer = Color(0xFFE6E6E6),
    surfaceContainerHigh = Color(0xFFDADADA), surfaceContainerHighest = Color(0xFFCFCFCF),
)

private val Square = RoundedCornerShape(0.dp)
private val MetroShapes = Shapes(Square, Square, Square, Square, Square)

/** Segoe-like: thin large headings. */
private fun metroTypography(): Typography {
    val d = Typography()
    fun androidx.compose.ui.text.TextStyle.light() = copy(fontWeight = FontWeight.Light)
    return d.copy(
        displayLarge = d.displayLarge.light(), displayMedium = d.displayMedium.light(), displaySmall = d.displaySmall.light(),
        headlineLarge = d.headlineLarge.light(), headlineMedium = d.headlineMedium.light(), headlineSmall = d.headlineSmall.light(),
        titleLarge = d.titleLarge.light(), titleMedium = d.titleMedium.light(),
    )
}

private val FallbackDark = darkColorScheme(primary = Color(0xFFAAC7FF), primaryContainer = Color(0xFF1B3F73))
private val FallbackLight = lightColorScheme(primary = Color(0xFF2A5DA8))

@Composable
fun AnPdaTheme(mode: String = "system", amoled: Boolean = true, dynamicColor: Boolean = true, style: String = Style.MATERIAL, content: @Composable () -> Unit) {
    val ctx = LocalContext.current
    val dark = when (mode) { "dark" -> true; "light" -> false; else -> isSystemInDarkTheme() }
    Look.style = style
    Look.dark = dark
    val dyn = dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val darkScheme = if (dyn) dynamicDarkColorScheme(ctx) else FallbackDark
    val base = if (dark) (if (amoled) darkScheme.amoled() else darkScheme)
    else if (dyn) dynamicLightColorScheme(ctx) else FallbackLight
    val scheme = when (style) {
        Style.GLASS -> base.glass(dark)
        Style.METRO -> metroScheme(dark)
        else -> base
    }
    if (style == Style.METRO) MaterialExpressiveTheme(colorScheme = scheme, shapes = MetroShapes, typography = metroTypography(), motionScheme = MotionScheme.standard(), content = content)
    else MaterialExpressiveTheme(colorScheme = scheme, motionScheme = MotionScheme.expressive(), content = content)
}
