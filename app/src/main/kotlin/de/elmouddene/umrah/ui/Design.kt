package de.elmouddene.umrah.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.elmouddene.umrah.R

@Immutable
data class Palette(
    val bg: Color, val surface: Color, val surface2: Color, val ink: Color, val muted: Color, val line: Color,
    val accent: Color, val onAccent: Color, val warn: Color, val warnBg: Color,
)

private fun p(vararg v: Long): Palette {
    val c = v.map { Color(0xFF000000 or it) }
    return Palette(c[0], c[1], c[2], c[3], c[4], c[5], c[6], c[7], c[8], c[9])
}

/** Ein Design aendert nur das Aussehen, nie Daten oder Bedienung. Neue Designs: hier ergaenzen, sonst nirgends. */
enum class DesignId(@param:StringRes val label: Int, val light: Palette, val dark: Palette, val radius: Dp) {
    MARMOR(
        R.string.design_marmor,
        p(0xF4F2EC, 0xFFFFFF, 0xE9E4D8, 0x1B1813, 0x5A5347, 0xDDD6C6, 0x1F6B4D, 0xFFFFFF, 0x8F3D0C, 0xFCEBDC),
        p(0x14120E, 0x211E18, 0x302B22, 0xF5F1E6, 0xB9B09F, 0x3A342A, 0x7FD0AB, 0x0C2018, 0xFFB68A, 0x38210F), 20.dp,
    ),
    FAHRPLAN(
        R.string.design_fahrplan,
        p(0xEEF1F5, 0xFFFFFF, 0xDFE5EC, 0x101820, 0x4B5866, 0xCFD7E0, 0x0B5FAE, 0xFFFFFF, 0x8F3D0C, 0xFCEBDC),
        p(0x0C1016, 0x181E27, 0x263040, 0xF0F4F9, 0xA9B6C5, 0x2D3847, 0x84BFFF, 0x04182C, 0xFFB68A, 0x38210F), 10.dp,
    ),
    STAPEL(
        R.string.design_stapel,
        p(0xFFFFFF, 0xF3F3F6, 0xE3E3E9, 0x15161A, 0x555865, 0xDCDCE3, 0x8A2F4D, 0xFFFFFF, 0x8F3D0C, 0xFCEBDC),
        p(0x101114, 0x1D1E23, 0x2D2F36, 0xF4F4F7, 0xB0B3BF, 0x34363E, 0xFFABC3, 0x3A0618, 0xFFB68A, 0x38210F), 22.dp,
    ),
    ABREISSBLOCK(
        R.string.design_abreissblock,
        p(0xDFE8E6, 0xFFFFFF, 0xCDDBD8, 0x14201F, 0x455755, 0xC2D1CE, 0xB3261E, 0xFFFFFF, 0x8F3D0C, 0xFCEBDC),
        p(0x111A19, 0x1D2827, 0x2C3A38, 0xEEF6F4, 0xA8BAB7, 0x354643, 0xFFACA5, 0x480602, 0xFFB68A, 0x38210F), 6.dp,
    ),
    BOGEN(
        R.string.design_bogen,
        p(0xE3EFE8, 0xFFFFFF, 0xCBE0D4, 0x0E261C, 0x3F5A4E, 0xBCD5C7, 0x7A5312, 0xFFFFFF, 0x8F3D0C, 0xFCEBDC),
        p(0x0B1A14, 0x142A21, 0x214034, 0xEEF8F2, 0xA9C5B7, 0x2A4D3F, 0xECC77C, 0x2B1C02, 0xFFB68A, 0x38210F), 24.dp,
    );

    companion object {
        val DEFAULT = MARMOR
        fun fromName(s: String?) = entries.firstOrNull { it.name == s } ?: DEFAULT
    }
}

val LocalPalette = staticCompositionLocalOf { DesignId.DEFAULT.light }
val LocalDesignId = staticCompositionLocalOf { DesignId.DEFAULT }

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
        extraSmall = RoundedCornerShape(r / 2), small = RoundedCornerShape(r / 2), medium = RoundedCornerShape(r),
        large = RoundedCornerShape(r), extraLarge = RoundedCornerShape(r),
    )
    val type = Typography().run {
        copy(
            headlineLarge = headlineLarge.copy(fontWeight = FontWeight.Bold),
            titleLarge = titleLarge.copy(fontWeight = FontWeight.Bold),
            titleMedium = TextStyle(fontSize = 18.sp, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold),
            bodyLarge = TextStyle(fontSize = 17.sp, lineHeight = 24.sp),
            bodyMedium = TextStyle(fontSize = 15.sp, lineHeight = 21.sp),
            labelLarge = TextStyle(fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold),
        )
    }
    CompositionLocalProvider(LocalPalette provides c, LocalDesignId provides design) {
        MaterialTheme(colorScheme = scheme, shapes = shapes, typography = type) {
            // Ohne das waeren Texte und Symbole ausserhalb von Karten immer schwarz, auch im Dunkelmodus.
            CompositionLocalProvider(LocalContentColor provides c.ink, content = content)
        }
    }
}

private val Kiswa = Color(0xFF1B1813)
private val Gold = Color(0xFFE0B968)

/** Das Erkennungszeichen des Designs als schmales Band ueber der Liste. Reine Zierde, wird nicht vorgelesen. */
@Composable
fun SignatureBand(design: DesignId = LocalDesignId.current, modifier: Modifier = Modifier) {
    val c = LocalPalette.current
    Canvas(modifier.fillMaxWidth().height(36.dp)) {
        when (design) {
            DesignId.MARMOR -> kiswa()
            DesignId.FAHRPLAN -> line(c)
            DesignId.STAPEL -> stack()
            DesignId.ABREISSBLOCK -> pad(c)
            DesignId.BOGEN -> arches(c)
        }
    }
}

private fun DrawScope.kiswa() {
    drawRoundRect(Kiswa, cornerRadius = CornerRadius(10.dp.toPx()))
    val s = 1.5.dp.toPx()
    drawLine(Gold, Offset(0f, 7.dp.toPx()), Offset(size.width, 7.dp.toPx()), s)
    drawLine(Gold, Offset(0f, size.height - 7.dp.toPx()), Offset(size.width, size.height - 7.dp.toPx()), s)
    val n = (size.width / 22.dp.toPx()).toInt().coerceAtLeast(1)
    val w = size.width / n
    val h = 6.dp.toPx()
    repeat(n) { i ->
        val x = w * (i + .5f)
        val y = size.height / 2
        drawPath(Path().apply { moveTo(x - w * .4f, y); lineTo(x, y - h); lineTo(x + w * .4f, y); lineTo(x, y + h); close() }, Gold)
    }
}

private fun DrawScope.line(c: Palette) {
    val y = size.height / 2
    val r = 8.dp.toPx()
    drawLine(c.accent, Offset(r, y), Offset(size.width - r, y), 5.dp.toPx())
    repeat(5) { i ->
        val o = Offset(r + (size.width - 2 * r) * i / 4, y)
        drawCircle(c.accent, r, o)
        if (i > 0) drawCircle(c.bg, r * .55f, o)
    }
}

private fun DrawScope.stack() {
    listOf(0xFF27457A, 0xFF1F5F48, 0xFF8A2F4D).forEachIndexed { i, col ->
        val top = i * 10.dp.toPx()
        drawRoundRect(Color(col), Offset(0f, top), Size(size.width, size.height - top), CornerRadius(12.dp.toPx()))
    }
}

private fun DrawScope.pad(c: Palette) {
    drawRect(c.accent, size = Size(size.width, size.height - 6.dp.toPx()))
    val step = 16.dp.toPx()
    var x = step / 2
    while (x < size.width) { drawCircle(c.bg, 5.dp.toPx(), Offset(x, size.height - 6.dp.toPx())); x += step }
}

private fun DrawScope.arches(c: Palette) {
    val n = 9
    val w = size.width / n
    repeat(n) { i ->
        val inset = 2.dp.toPx()
        val l = i * w + inset
        val rad = (w - 2 * inset) / 2
        val path = Path().apply {
            moveTo(l, size.height); lineTo(l, rad)
            arcTo(Rect(l, 0f, l + 2 * rad, 2 * rad), 180f, 180f, false)
            lineTo(l + 2 * rad, size.height); close()
        }
        drawPath(path, if (i % 2 == 0) Color(0xFF14573D) else c.surface2)
        drawPath(path, Gold, style = Stroke(1.5.dp.toPx()))
    }
}
