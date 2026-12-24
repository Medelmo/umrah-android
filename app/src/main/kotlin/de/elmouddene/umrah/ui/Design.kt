@file:OptIn(ExperimentalTextApi::class)

package de.elmouddene.umrah.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.elmouddene.umrah.R

@Immutable
data class Palette(
    val bg: Color, val surface: Color, val surface2: Color, val ink: Color, val muted: Color,
    /** Hauptknopf und Auswahl. */
    val accent: Color, val onAccent: Color,
    /** Symbole und wichtige Zahlen. */
    val highlight: Color,
    /** Zarte Flaeche hinter Symbolen. */
    val tint: Color,
    val warn: Color, val warnBg: Color,
) {
    val line get() = surface2
}

private fun p(dark: Boolean, vararg v: Long): Palette {
    val c = v.map { Color(0xFF000000 or it) }
    val warn = if (dark) Color(0xFFFFB68A) else Color(0xFF8F3D0C)
    return Palette(c[0], c[1], c[2], c[3], c[4], c[5], c[6], c[7], c[8], warn, if (dark) Color(0xFF38210F) else Color(0xFFFCEBDC))
}

private fun variable(id: Int, vararg weights: Int) = FontFamily(
    weights.map { Font(id, FontWeight(it), variationSettings = FontVariation.Settings(FontVariation.weight(it))) },
)

private val Reem = variable(R.font.reem_kufi, 600, 700)
private val Messiri = variable(R.font.el_messiri, 600, 700)
private val Marhey = variable(R.font.marhey, 600, 700)
private val Ruqaa = FontFamily(Font(R.font.aref_ruqaa_bold, FontWeight.Bold))
private val Readex = variable(R.font.readex_pro, 400, 500, 600, 700)

/** Wo die Schlagzeile in der Szene Platz hat. */
enum class Headline { TOP, ARCH, BOTTOM }

/**
 * Eine Welt: Farben, Schrift, Himmel und eine eigene 3D-Szene (art/worlds). Sie aendert nur das Aussehen, nie Daten oder Bedienung.
 * Neue Welten: Szene rendern, hier eine Zeile ergaenzen, sonst nirgends.
 */
enum class DesignId(
    @param:StringRes val label: Int, @param:DrawableRes val day: Int, @param:DrawableRes val night: Int, val sky: List<Color>, val display: FontFamily,
    val headline: Headline, val radius: Dp, val light: Palette, val dark: Palette,
) {
    MEKKA(
        R.string.design_mekka, R.drawable.world_mekka_day, R.drawable.world_mekka_night, listOf(Color(0xFF3E7CC4), Color(0xFF9CC4E8), Color(0xFFF3E3CF)), Reem, Headline.TOP, 22.dp,
        p(false, 0xEEF0F3, 0xFFFFFF, 0xE1E4EA, 0x14161B, 0x555B67, 0x17181C, 0xF2C86B, 0x7B5A0F, 0xF6E7C1),
        p(true, 0x0F1116, 0x1A1D25, 0x2A2F3A, 0xF3F4F7, 0xABB2C0, 0xF2C86B, 0x221800, 0xF2C86B, 0x3A3018),
    ),
    MEDINA(
        R.string.design_medina, R.drawable.world_medina_day, R.drawable.world_medina_night, listOf(Color(0xFF5A62B8), Color(0xFFB9A6DA), Color(0xFFFAD2BE)), Reem, Headline.TOP, 28.dp,
        p(false, 0xEAF2EE, 0xFFFFFF, 0xD5E6DD, 0x0D211A, 0x476156, 0x0A5C3C, 0xFFFFFF, 0x0A5C3C, 0xCFEBDD),
        p(true, 0x08150F, 0x10231B, 0x1D3A2D, 0xEAF6EF, 0xA3C2B2, 0x7FD8AE, 0x04200F, 0x7FD8AE, 0x1A4431),
    ),
    FES(
        R.string.design_fes, R.drawable.world_fes_day, R.drawable.world_fes_night, listOf(Color(0xFF2F6FC0), Color(0xFF7DB4E6), Color(0xFFDCEBF7)), Messiri, Headline.ARCH, 16.dp,
        p(false, 0xEBF0FA, 0xFFFFFF, 0xD6E0F4, 0x0D1A38, 0x475577, 0x12409B, 0xFFFFFF, 0x0B6B68, 0xF9DFA8),
        p(true, 0x0A1122, 0x131D36, 0x22304F, 0xEEF3FD, 0xA9B8D6, 0x8FB4FF, 0x06183D, 0x6FD0CB, 0x4A3A12),
    ),
    WUESTE(
        R.string.design_wueste, R.drawable.world_wueste_day, R.drawable.world_wueste_night, listOf(Color(0xFF4B3F8F), Color(0xFFB667A0), Color(0xFFFFB184)), Ruqaa, Headline.TOP, 24.dp,
        p(false, 0xF8ECE9, 0xFFFFFF, 0xF0D9D2, 0x2C1218, 0x75505A, 0x93341C, 0xFFFFFF, 0x7A2350, 0xFAD5C2),
        p(true, 0x1B0E0E, 0x2A1818, 0x432828, 0xFBEFEA, 0xD2AFA6, 0xFFAE8A, 0x3A1206, 0xF5A6CB, 0x5A2A1E),
    ),
    LATERNEN(
        R.string.design_laternen, R.drawable.world_laternen_day, R.drawable.world_laternen_night, listOf(Color(0xFF120C26), Color(0xFF2B1C5A), Color(0xFF5B2E80)), Marhey, Headline.BOTTOM, 26.dp,
        p(false, 0xF4F0FB, 0xFFFFFF, 0xE3DAF3, 0x1D1433, 0x5D5178, 0x5A2D86, 0xFFFFFF, 0x8A4B00, 0xFCE3B8),
        p(true, 0x17112B, 0x251C42, 0x382B60, 0xF6F1FF, 0xBCB0DB, 0xFFB847, 0x2B1600, 0xFFB847, 0x4A2C6B),
    );

    companion object {
        val DEFAULT = MEKKA
        fun fromName(s: String?) = entries.firstOrNull { it.name == s } ?: DEFAULT
    }
}

val LocalPalette = staticCompositionLocalOf { DesignId.DEFAULT.light }
val LocalDesignId = staticCompositionLocalOf { DesignId.DEFAULT }

private fun body(size: TextUnit, line: TextUnit, w: Int = 400) = TextStyle(fontFamily = Readex, fontSize = size, lineHeight = line, fontWeight = FontWeight(w))
private fun typography(f: FontFamily): Typography {
    fun d(size: TextUnit, line: TextUnit) = TextStyle(fontFamily = f, fontSize = size, lineHeight = line, fontWeight = FontWeight.Bold)
    return Typography(
        displayLarge = d(80.sp, 80.sp), displayMedium = d(56.sp, 60.sp), displaySmall = d(40.sp, 48.sp),
        headlineLarge = d(34.sp, 44.sp), headlineMedium = d(28.sp, 38.sp), headlineSmall = d(24.sp, 32.sp),
        titleLarge = d(21.sp, 30.sp), titleMedium = body(17.sp, 23.sp, 600), titleSmall = body(15.sp, 20.sp, 600),
        bodyLarge = body(16.sp, 24.sp), bodyMedium = body(14.sp, 20.sp), bodySmall = body(13.sp, 18.sp),
        labelLarge = body(15.sp, 20.sp, 600), labelMedium = body(13.sp, 18.sp, 500), labelSmall = body(12.sp, 16.sp, 500),
    )
}

@Composable
fun UmrahTheme(design: DesignId, dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val c = if (dark) design.dark else design.light
    val base = if (dark) darkColorScheme() else lightColorScheme()
    val scheme = base.copy(
        primary = c.accent, onPrimary = c.onAccent, primaryContainer = c.accent, onPrimaryContainer = c.onAccent,
        secondaryContainer = c.accent, onSecondaryContainer = c.onAccent,
        background = c.bg, onBackground = c.ink, surface = c.bg, onSurface = c.ink, onSurfaceVariant = c.muted,
        surfaceVariant = c.surface2, surfaceContainerLowest = c.surface, surfaceContainerLow = c.surface, surfaceContainer = c.surface,
        surfaceContainerHigh = c.surface, surfaceContainerHighest = c.surface2, surfaceTint = c.surface,
        outline = c.muted, outlineVariant = c.line, error = c.warn, onError = c.bg, errorContainer = c.warnBg, onErrorContainer = c.warn,
    )
    val r = design.radius
    val shapes = Shapes(
        extraSmall = RoundedCornerShape(12.dp), small = RoundedCornerShape(14.dp), medium = RoundedCornerShape(r), large = RoundedCornerShape(r), extraLarge = RoundedCornerShape(r + 4.dp),
    )
    val type = remember(design) { typography(design.display) }
    CompositionLocalProvider(LocalPalette provides c, LocalDesignId provides design) {
        MaterialTheme(colorScheme = scheme, shapes = shapes, typography = type) {
            // Ohne das waeren Texte und Symbole ausserhalb von Karten immer schwarz, auch im Dunkelmodus.
            CompositionLocalProvider(LocalContentColor provides c.ink, LocalTextStyle provides type.bodyLarge, content = content)
        }
    }
}
