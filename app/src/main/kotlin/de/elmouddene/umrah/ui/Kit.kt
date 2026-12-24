package de.elmouddene.umrah.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import de.elmouddene.umrah.R
import de.elmouddene.umrah.core.InfoField
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

fun Modifier.touch() = heightIn(min = 52.dp)

@Composable
fun isArabic() = LocalConfiguration.current.locales[0].language == "ar"

@Composable
private fun LocalDate.pattern(p: String): String = format(DateTimeFormatter.ofPattern(p, if (isArabic()) Locale.forLanguageTag("ar") else Locale.GERMAN))

/** Wochentag in der App-Sprache, Zahlen immer 0-9. */
@Composable
fun LocalDate.label() = pattern("EEEE, dd.MM.yyyy")
@Composable
fun LocalDate.short() = pattern("EEEE, dd.MM.")

/** Heute, morgen oder Datum. */
@Composable
fun LocalDate.relative(today: LocalDate): String = when (this) {
    today -> stringResource(R.string.today)
    today.plusDays(1) -> stringResource(R.string.tomorrow)
    else -> short()
}

// --- Bildschirm ---

/** Hauptbereiche tragen den Himmel und die Szene ihrer Welt, Unterseiten nur einen Titel mit Zurueck. */
@Composable
fun Screen(
    title: String, onBack: (() -> Unit)? = null, onAdd: (() -> Unit)? = null, @StringRes addLabel: Int = R.string.add, gap: Dp = 10.dp,
    fab: (@Composable (Modifier) -> Unit)? = null, content: LazyListScope.() -> Unit,
) {
    StatusIcons(white = onBack == null)
    Box(Modifier.fillMaxSize()) {
        val top = if (onBack != null) WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 8.dp else 0.dp
        LazyColumn(
            Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)),
            contentPadding = PaddingValues(top = top, bottom = if (onAdd != null || fab != null) 104.dp else 28.dp), verticalArrangement = Arrangement.spacedBy(gap),
        ) {
            item(key = "head") { if (onBack == null) SkyHeader(title) else BackHeader(title, onBack) }
            content()
        }
        val corner = Modifier.align(Alignment.BottomEnd).windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)).padding(18.dp)
        if (fab != null) fab(corner) else if (onAdd != null) Fab(stringResource(addLabel), corner, onAdd)
    }
}

/** Seitenrand fuer Listeneintraege. Nur die Kopfszene geht bis an den Rand. */
fun Modifier.side() = padding(horizontal = 18.dp)

@Composable
fun BackHeader(title: String, onBack: () -> Unit) = Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(start = 6.dp, end = 18.dp), verticalAlignment = Alignment.CenterVertically) {
    IconButton(onBack, Modifier.size(52.dp)) { Ico(R.drawable.ph_arrow_left, stringResource(R.string.back)) }
    Text(title, Modifier.weight(1f).padding(start = 4.dp).semantics { heading() }, style = MaterialTheme.typography.headlineMedium)
}

@Composable
private fun SkyHeader(title: String) {
    val d = LocalDesignId.current
    val c = LocalPalette.current
    val dark = c.bg.red < .3f
    val top = if (dark) lerp(d.sky[0], c.bg, .45f) else d.sky[0]
    val inset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    Box(Modifier.fillMaxWidth().height(inset + 132.dp).background(Brush.verticalGradient(listOf(top, lerp(top, d.sky[1], if (dark) .1f else .3f))))) {
        // Nur der obere Teil der Szene schaut hinter der Karte hervor.
        Box(Modifier.align(Alignment.BottomEnd).padding(end = 6.dp).size(168.dp, 118.dp).clip(androidx.compose.ui.graphics.RectangleShape)) {
            Image(painterResource(if (dark) d.night else d.day), null, Modifier.fillMaxSize(), contentScale = ContentScale.FillWidth, alignment = Alignment.TopCenter)
        }
        Text(
            title, Modifier.align(Alignment.BottomStart).padding(start = 22.dp, bottom = 38.dp).semantics { heading() }, color = Color.White,
            style = MaterialTheme.typography.headlineLarge.copy(shadow = Shadow(Color(0x66000000), Offset(0f, 2f), 12f)), maxLines = 1,
        )
        SheetEdge(Modifier.align(Alignment.BottomCenter))
    }
}

/** Abgerundete Oberkante des Inhalts, die ueber die Szene greift. */
@Composable
fun SheetEdge(modifier: Modifier = Modifier, height: Dp = 24.dp) {
    val bg = LocalPalette.current.bg
    Canvas(modifier.fillMaxWidth().height(height)) { drawRoundRect(bg, size = Size(size.width, size.height * 3), cornerRadius = CornerRadius(30.dp.toPx())) }
}

@Composable
fun Fab(text: String, modifier: Modifier, onClick: () -> Unit) = ExtendedFloatingActionButton(
    { Text(text, style = MaterialTheme.typography.labelLarge) }, { Ico(R.drawable.ph_plus) }, onClick, modifier,
    shape = CircleShape, containerColor = LocalPalette.current.accent, contentColor = LocalPalette.current.onAccent,
)

// --- Bausteine ---

@Composable
fun Card(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, pad: PaddingValues = PaddingValues(16.dp, 14.dp), content: @Composable ColumnScope.() -> Unit) =
    Surface(modifier, color = LocalPalette.current.surface, shape = MaterialTheme.shapes.medium) {
        Column(
            Modifier.fillMaxWidth().then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier).heightIn(min = 56.dp).padding(pad),
            verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically), content = content,
        )
    }

@Composable
fun Section(text: String, modifier: Modifier = Modifier) = Text(text, modifier.padding(start = 4.dp, top = 14.dp).semantics { heading() }, style = MaterialTheme.typography.titleLarge)

@Composable
fun Muted(text: String, modifier: Modifier = Modifier) = Text(text, modifier, style = MaterialTheme.typography.bodyMedium, color = LocalPalette.current.muted)

/** Symbol auf zarter Flaeche. */
@Composable
fun Badge(@DrawableRes icon: Int, modifier: Modifier = Modifier, size: Dp = 44.dp, on: Boolean = false) {
    val c = LocalPalette.current
    Box(modifier.size(size).background(if (on) c.accent else c.tint, CircleShape), contentAlignment = Alignment.Center) { Ico(icon, size = size * .56f, tint = if (on) c.onAccent else c.highlight) }
}

@Composable
fun Hairline(start: Dp = 0.dp) = HorizontalDivider(Modifier.padding(start = start), color = LocalPalette.current.line)

/** Zeile zum Weitergehen, fuer Gruppen in einer Karte. */
@Composable
fun LinkRow(@DrawableRes icon: Int, text: String, sub: String = "", warn: Boolean = false, onClick: () -> Unit) {
    val c = LocalPalette.current
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).heightIn(min = 60.dp).padding(16.dp, 8.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Ico(icon, size = 28.dp, tint = if (warn) c.warn else c.highlight)
        Column(Modifier.weight(1f)) {
            Text(text, style = MaterialTheme.typography.titleSmall, color = if (warn) c.warn else c.ink)
            if (sub.isNotBlank()) Text(sub, style = MaterialTheme.typography.bodySmall, color = c.muted, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        Ico(R.drawable.ph_caret_right, size = 18.dp, tint = c.muted)
    }
}

/** Mehrere Zeilen in einer Karte mit Trennlinien. */
@Composable
fun Group(modifier: Modifier = Modifier, rows: List<@Composable () -> Unit>) = Surface(modifier, color = LocalPalette.current.surface, shape = MaterialTheme.shapes.medium) {
    Column(Modifier.fillMaxWidth()) { rows.forEachIndexed { i, r -> if (i > 0) Hairline(58.dp); r() } }
}

@Composable
fun OpenMark() = Text(
    stringResource(R.string.open_value), Modifier.background(LocalPalette.current.warnBg, CircleShape).padding(10.dp, 3.dp), color = LocalPalette.current.warn, style = MaterialTheme.typography.labelMedium,
)

/** Eine Angabe: antippen kopiert sie. Aufgedeckte ([onHide]) lassen sich wieder verbergen. Telefonnummern und Adressen haben zusaetzlich ihre eigene Taste. */
@Composable
fun FieldRow(f: InfoField, onHide: (() -> Unit)? = null) {
    val c = LocalPalette.current
    val context = LocalContext.current
    val copyable = f.value.isNotBlank()
    Row(
        Modifier.fillMaxWidth().then(if (copyable) Modifier.clickable(onClickLabel = stringResource(R.string.copy)) { context.copy(f.label, f.value) } else Modifier)
            .heightIn(min = 60.dp).padding(start = 16.dp, end = 6.dp, top = 9.dp, bottom = 9.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Ico(fieldIcon(f.icon), size = 28.dp, tint = c.highlight)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(f.label, style = MaterialTheme.typography.bodySmall, color = c.muted)
            if (f.value.isNotBlank()) Text(f.value, style = MaterialTheme.typography.titleSmall.copy(textDirection = TextDirection.ContentOrLtr))
            if (f.open) OpenMark()
            if (f.note.isNotBlank()) Text(f.note, style = MaterialTheme.typography.bodySmall, color = c.muted)
        }
        when {
            onHide != null -> EyeButton(true, f.label, onHide)
            !copyable -> Unit
            f.icon == "phone" -> IconButton({ context.dial(f.value) }, Modifier.size(48.dp)) { Ico(R.drawable.ph_phone, stringResource(R.string.call_number, f.value.ltr()), tint = c.highlight) }
            f.icon == "map" -> IconButton({ context.map(f.value) }, Modifier.size(48.dp)) { Ico(R.drawable.ph_map_pin, stringResource(R.string.open_map), tint = c.highlight) }
            else -> Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) { Ico(R.drawable.ph_copy, size = 19.dp, tint = c.muted) }
        }
    }
}

/** Haelt Telefonnummern auch im arabischen Satz in der richtigen Reihenfolge. */
fun String.ltr() = "\u2066$this\u2069"

/** Haken, der sich beim Antippen selbst zeichnet. Bedient wird die ganze Zeile. */
@Composable
fun Tick(done: Boolean, modifier: Modifier = Modifier, size: Dp = 28.dp) {
    val c = LocalPalette.current
    val p by animateFloatAsState(if (done) 1f else 0f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMediumLow), label = "tick")
    val fill by animateColorAsState(if (done) c.accent else c.surface, label = "fill")
    val edge by animateColorAsState(if (done) c.accent else c.muted, label = "edge")
    Canvas(modifier.size(size)) {
        val r = this.size.minDimension / 2
        drawCircle(fill, r * (.92f + .08f * p))
        drawCircle(edge, r - 1.dp.toPx(), style = Stroke(2.dp.toPx()))
        val t = p.coerceIn(0f, 1f)
        if (t > .05f) {
            val a = Offset(r * .56f, r * 1.05f); val b = Offset(r * .88f, r * 1.36f); val e = Offset(r * 1.46f, r * .7f)
            val k = (t / .4f).coerceAtMost(1f); val l = ((t - .4f) / .6f).coerceIn(0f, 1f)
            val path = Path().apply {
                moveTo(a.x, a.y); lineTo(a.x + (b.x - a.x) * k, a.y + (b.y - a.y) * k)
                if (l > 0f) lineTo(b.x + (e.x - b.x) * l, b.y + (e.y - b.y) * l)
            }
            drawPath(path, c.onAccent, style = Stroke(2.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

/** Fortschritt als Ring mit Zahl der offenen Punkte. */
@Composable
fun Ring(done: Int, total: Int, modifier: Modifier = Modifier, size: Dp = 48.dp) {
    val c = LocalPalette.current
    val p by animateFloatAsState(if (total == 0) 0f else done / total.toFloat(), label = "ring")
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size)) {
            val w = 5.dp.toPx(); val s = Size(this.size.width - w, this.size.height - w)
            drawArc(c.surface2, 0f, 360f, false, Offset(w / 2, w / 2), s, style = Stroke(w))
            if (p > 0f) drawArc(c.highlight, -90f, 360f * p, false, Offset(w / 2, w / 2), s, style = Stroke(w, cap = StrokeCap.Round))
        }
        if (total > 0 && done == total) Ico(R.drawable.ph_check_circle, size = 24.dp, tint = c.highlight)
        else Text((total - done).toString(), style = MaterialTheme.typography.labelLarge)
    }
}
