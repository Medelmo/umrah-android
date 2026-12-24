package de.elmouddene.umrah.ui

import androidx.annotation.StringRes
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.absolutePadding
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import de.elmouddene.umrah.R
import de.elmouddene.umrah.core.City
import de.elmouddene.umrah.core.DocumentEntry
import de.elmouddene.umrah.core.EntryKind
import de.elmouddene.umrah.core.EntryType
import de.elmouddene.umrah.core.Journey
import de.elmouddene.umrah.core.Light
import de.elmouddene.umrah.core.Plan
import de.elmouddene.umrah.core.Prayer
import de.elmouddene.umrah.core.Secrets
import de.elmouddene.umrah.core.TripEntry
import de.elmouddene.umrah.core.itemsOf
import de.elmouddene.umrah.core.of
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import kotlin.math.PI
import kotlin.math.sin
import kotlinx.coroutines.delay

/** Die Uhrzeit, jede Minute neu. */
@Composable
fun rememberNow(): Instant {
    val now by produceState(Instant.now()) { while (true) { delay(60_000 - System.currentTimeMillis() % 60_000); value = Instant.now() } }
    return now
}

@Composable
private fun City.name() = label.get(isArabic())

@Composable
fun HomeScreen(
    entries: List<TripEntry>, documents: List<DocumentEntry>, now: Instant, onShow: (DocumentEntry) -> Unit, onOpen: (TripEntry) -> Unit, onSave: (TripEntry) -> Unit,
    onList: (String) -> Unit, onGuide: () -> Unit, onEmergency: () -> Unit, onImport: () -> Unit, onAddPlan: () -> Unit,
) {
    StatusIcons(white = true)
    val journey = remember(entries, now) { Journey.at(entries, now) }
    val today = now.atZone(journey.city.zone).toLocalDate()
    val upcoming = Plan.upcoming(entries, now.atZone(journey.city.zone).toLocalDateTime())
    val next = upcoming.firstOrNull()
    val later = upcoming.drop(1).take(2)
    val tasks = Plan.tasks(entries).take(5)
    val pinned = documents.filter { it.pinned }
    val lists = entries.of(EntryKind.LIST).map { l -> l to entries.itemsOf(l.id) }.filter { (_, i) -> i.any { it.done } && i.any { !it.done } }
    val state = rememberLazyListState()
    LazyColumn(Modifier.fillMaxSize(), state, contentPadding = PaddingValues(bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item(key = "hero") { Hero(journey, now) { if (state.firstVisibleItemIndex == 0) state.firstVisibleItemScrollOffset else 0 } }
        item(key = "prayer") { PrayerCard(journey.city, now) }
        if (next != null) item(key = "next") { NextTicket(next, documents, today, onShow) { onOpen(next) } }
        else if (journey.phase == Journey.Phase.NONE) item(key = "start") { Start(onImport, onAddPlan) }
        if (later.isNotEmpty()) item(key = "later") {
            Group(Modifier.side(), later.map { e -> { LinkRow(EntryType.of(e).icon, e.title(isArabic()), whenText(e, today)) { onOpen(e) } } })
        }
        if (pinned.isNotEmpty()) item(key = "pinned") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Section(stringResource(R.string.at_hand), Modifier.side())
                LazyRow(contentPadding = PaddingValues(horizontal = 18.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(pinned, key = { it.id }) { DocTile(it, onShow) }
                }
            }
        }
        if (tasks.isNotEmpty()) {
            item(key = "tasks") { Section(stringResource(R.string.to_do), Modifier.side()) }
            item(key = "tasklist") { Group(Modifier.side(), tasks.map { t -> { TaskRow(t, today, onSave) } }) }
        }
        if (lists.isNotEmpty()) {
            item(key = "lists") { Section(stringResource(R.string.lists_running), Modifier.side()) }
            items(lists, key = { "l" + it.first.id }) { (l, i) -> ListCard(l, i, Modifier.side()) { onList(l.id) } }
        }
        item(key = "guide") { GuideCard(Modifier.side().padding(top = 10.dp), onGuide) }
        item(key = "sos") { EmergencyButton(Modifier.side(), onEmergency) }
    }
}

@Composable
fun whenText(e: TripEntry, today: LocalDate): String = listOfNotNull(Plan.date(e)?.relative(today), e.time.takeIf { it.isNotBlank() }).joinToString(", ")

// --- Himmel und Szene ---

private val stars = java.util.Random(7).let { r -> List(70) { Triple(r.nextFloat(), r.nextFloat() * r.nextFloat(), r.nextFloat()) } }

private fun DesignId.sky(light: Light): List<Color> = when {
    this == DesignId.LATERNEN -> sky
    light == Light.NIGHT -> listOf(Color(0xFF070B1F), lerp(sky[0], Color(0xFF0A1030), .72f), lerp(sky[1], Color(0xFF1A2048), .62f))
    light == Light.DAWN -> listOf(lerp(sky[0], Color(0xFF3F4F9A), .5f), Color(0xFFB497C6), Color(0xFFFFD3AA))
    light == Light.DUSK -> listOf(lerp(sky[0], Color(0xFF38306F), .7f), Color(0xFFB0608F), Color(0xFFFFB27E))
    else -> sky
}

/** Himmel mit Sternen, Sonne oder Mond und die Szene der Welt. [scroll] verschiebt sie leicht gegen den Inhalt. */
@Composable
fun Scenery(light: Light, sun: Float, modifier: Modifier = Modifier, scroll: () -> Int = { 0 }) {
    val d = LocalDesignId.current
    val motion = remember { motionOn() }
    val rise = remember(d) { Animatable(if (motion) 0f else 1f) }
    LaunchedEffect(d) { rise.animateTo(1f, tween(900, easing = FastOutSlowInEasing)) }
    val twinkle = if (motion) rememberInfiniteTransition(label = "stars").animateFloat(0f, 1f, infiniteRepeatable(tween(6000, easing = LinearEasing), RepeatMode.Restart), label = "t") else null
    BoxWithConstraints(modifier.clipToBounds()) {
        val w = maxWidth
        Crossfade(light, animationSpec = tween(700), label = "light") { l ->
            Box(Modifier.fillMaxSize()) {
                Canvas(Modifier.fillMaxSize()) {
                    drawRect(Brush.verticalGradient(0f to d.sky(l)[0], .52f to d.sky(l)[1], .88f to d.sky(l)[2]))
                    val night = l == Light.NIGHT || d == DesignId.LATERNEN
                    if (night) {
                        val t = twinkle?.value ?: .3f
                        stars.forEach { (x, y, s) ->
                            val a = .35f + .6f * (.5f + .5f * sin((t + s) * 2 * PI.toFloat() * (1 + (s * 2).toInt())))
                            drawCircle(Color.White.copy(alpha = a * (1 - y)), (.6f + 1.1f * s).dp.toPx(), Offset(x * size.width, y * size.height * .75f))
                        }
                    }
                    if (d.headline != Headline.ARCH) {
                        val x = .62f + .26f * sun
                        val at = Offset(x * size.width, size.height * (.20f - .06f * sin(PI.toFloat() * sun)))
                        if (night) moon(at) else sun(at)
                    }
                }
                val move = Modifier.fillMaxWidth().align(Alignment.BottomCenter).graphicsLayer { translationY = scroll() * .35f + (1 - rise.value) * 40.dp.toPx(); alpha = rise.value }
                // Bildbreite = Breite, hoechstens so hoch wie das Handy es erlaubt. Auf breiten Bildschirmen bleibt die Szene mittig.
                val side = min(w, 560.dp)
                Box(move, contentAlignment = Alignment.BottomCenter) {
                    if (l != Light.NIGHT) Image(painterResource(d.day), null, Modifier.size(side), contentScale = ContentScale.Fit)
                    if (l != Light.DAY) Image(painterResource(d.night), null, Modifier.size(side), contentScale = ContentScale.Fit, alpha = if (l == Light.NIGHT) 1f else .55f)
                }
            }
        }
    }
}

private fun DrawScope.sun(at: Offset) {
    val r = 22.dp.toPx()
    drawCircle(Brush.radialGradient(listOf(Color(0x99FFF3CF), Color(0x00FFF3CF)), at, r * 3.4f), r * 3.4f, at)
    drawCircle(Color(0xFFFFF6DC), r, at)
}

private fun DrawScope.moon(at: Offset) {
    val r = 19.dp.toPx()
    drawCircle(Brush.radialGradient(listOf(Color(0x55DDE6FF), Color(0x00DDE6FF)), at, r * 3f), r * 3f, at)
    val full = Path().apply { addOval(androidx.compose.ui.geometry.Rect(at, r)) }
    val cut = Path().apply { addOval(androidx.compose.ui.geometry.Rect(at + Offset(r * .55f, -r * .28f), r * .92f)) }
    drawPath(Path().apply { op(full, cut, PathOperation.Difference) }, Color(0xFFFFF4D6))
}

@Composable
private fun Hero(j: Journey, now: Instant, scroll: () -> Int) = BoxWithConstraints(Modifier.fillMaxWidth()) {
    val d = LocalDesignId.current
    val light = remember(j.city, now) { Journey.light(j.city, now) }
    val sun = remember(j.city, now) { Journey.day(j.city, now).progress(now) }
    val h = min(maxWidth * 1.05f, 470.dp)
    Box(Modifier.fillMaxWidth().height(h)) {
        Scenery(light, sun, Modifier.fillMaxSize(), scroll)
        val inset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        val place = when (d.headline) {
            Headline.TOP -> Modifier.align(AbsoluteAlignment.TopLeft).absolutePadding(left = 24.dp, top = inset + 14.dp)
            Headline.ARCH -> Modifier.align(Alignment.TopCenter).padding(top = h - min(this@BoxWithConstraints.maxWidth, 560.dp) * .77f)
            Headline.BOTTOM -> Modifier.align(AbsoluteAlignment.BottomLeft).absolutePadding(left = 24.dp, bottom = 46.dp)
        }
        val center = d.headline == Headline.ARCH
        val (big, small) = when (j.phase) {
            Journey.Phase.NONE -> stringResource(R.string.app_name) to stringResource(R.string.hero_empty)
            Journey.Phase.BEFORE -> j.days.toString() to pluralStringResource(R.plurals.days_until, j.days, j.target.name())
            Journey.Phase.DURING -> stringResource(R.string.day_n, j.days) to stringResource(R.string.in_city, j.city.name())
            Journey.Phase.AFTER -> stringResource(R.string.hero_after) to stringResource(R.string.hero_after_sub)
        }
        // Leichter Schatten: Weiss bleibt auch vor hellem Himmel lesbar.
        val shadow = Shadow(Color(0x66000000), Offset(0f, 2f), 14f)
        val number = big.length <= 3
        Column(place.semantics(mergeDescendants = true) { heading() }, horizontalAlignment = if (center) Alignment.CenterHorizontally else AbsoluteAlignment.Left, verticalArrangement = Arrangement.spacedBy(if (number) (-6).dp else 2.dp)) {
            Text(big, color = Color.White, style = (if (number) MaterialTheme.typography.displayLarge else if (center || big.length > 6 || j.phase == Journey.Phase.NONE) MaterialTheme.typography.displaySmall else MaterialTheme.typography.displayMedium).let { it.copy(shadow = shadow, lineHeight = it.fontSize * (if (number) .9f else 1.05f), lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None)) })
            Text(small, Modifier.width(170.dp), color = Color.White, style = MaterialTheme.typography.titleMedium.copy(shadow = shadow, textAlign = if (center) TextAlign.Center else TextAlign.Left))
        }
        SheetEdge(Modifier.align(Alignment.BottomCenter), 28.dp)
    }
}

// --- Gebetszeiten ---

@Composable
private fun PrayerCard(here: City, now: Instant) {
    val c = LocalPalette.current
    var chosen by rememberSaveable { mutableStateOf<City?>(null) }
    val city = chosen ?: here
    val day = remember(city, now) { Journey.day(city, now) }
    val (next, at) = remember(city, now) { Journey.nextPrayer(city, now) }
    val left = Duration.between(now, at).toMinutes().toInt() + 1
    // Zwischen zwei Gebeten wandert der Punkt gleichmaessig, damit alle fuenf Zeiten Platz haben.
    val target = remember(day, now) {
        val t = Prayer.entries.map { day.times.getValue(it).epochSecond.toFloat() - now.epochSecond }
        val i = t.indexOfLast { it <= 0 }
        when { i < 0 -> 0f; i == t.lastIndex -> 1f; else -> (i + -t[i] / (t[i + 1] - t[i])) / t.lastIndex }
    }
    val pos = remember(city) { Animatable(if (motionOn()) 0f else target) }
    LaunchedEffect(target) { pos.animateTo(target, tween(1100, easing = FastOutSlowInEasing)) }
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Column(Modifier.side()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            val span = if (left >= 60) stringResource(R.string.span_h_m, left / 60, left % 60) else stringResource(R.string.span_m, left)
            Text(stringResource(R.string.prayer_in, next.label.get(isArabic()), span), Modifier.weight(1f).padding(start = 4.dp), style = MaterialTheme.typography.titleLarge)
            val cities = listOf(here, City.MAKKAH, City.MADINAH).distinct()
            Row(
                Modifier.clickable(role = Role.Button, onClickLabel = stringResource(R.string.other_city)) { chosen = cities[(cities.indexOf(city) + 1) % cities.size] }.heightIn(min = 48.dp).padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) { Ico(R.drawable.ph_map_pin, size = 18.dp, tint = c.highlight); Text(city.name(), style = MaterialTheme.typography.labelMedium, color = c.muted) }
        }
        Canvas(Modifier.fillMaxWidth().height(58.dp)) {
            fun at(t: Float): Offset { val x = (.1f + .8f * t) * size.width; return Offset(if (rtl) size.width - x else x, size.height - 8.dp.toPx() - sin(PI.toFloat() * (.08f + .84f * t)) * (size.height - 22.dp.toPx())) }
            fun curve(to: Float) = Path().apply { val n = 48; for (i in 0..n) { val o = at(to * i / n); if (i == 0) moveTo(o.x, o.y) else lineTo(o.x, o.y) } }
            val line = Stroke(5.dp.toPx(), cap = StrokeCap.Round)
            drawPath(curve(1f), c.surface2, style = line)
            if (pos.value > 0f) drawPath(curve(pos.value), c.highlight, style = line)
            repeat(5) { i -> val past = i / 4f <= pos.value; drawCircle(if (past) c.highlight else c.muted, 6.dp.toPx(), at(i / 4f)); if (!past) drawCircle(c.surface, 4.dp.toPx(), at(i / 4f)) }
            drawCircle(c.highlight.copy(alpha = .2f), 15.dp.toPx(), at(pos.value)); drawCircle(c.highlight, 8.dp.toPx(), at(pos.value))
        }
        Row {
            Prayer.entries.forEach { p ->
                val on = p == next
                Column(Modifier.weight(1f).semantics(mergeDescendants = true) {}, horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(day.clock(p), style = if (on) MaterialTheme.typography.labelLarge else MaterialTheme.typography.bodyMedium)
                    Text(p.label.get(isArabic()), style = MaterialTheme.typography.labelSmall, color = if (on) c.ink else c.muted)
                }
            }
        }
        Muted(stringResource(R.string.prayer_note), Modifier.padding(start = 4.dp, top = 6.dp, bottom = 6.dp))
    }
}

// --- Naechster Termin als Ticket ---

@Composable
fun NextTicket(e: TripEntry, documents: List<DocumentEntry>, today: LocalDate, onShow: (DocumentEntry) -> Unit, onOpen: () -> Unit) {
    val c = LocalPalette.current
    val doc = e.docs.firstNotNullOfOrNull { id -> documents.firstOrNull { it.id == id } }
    Ticket(
        Modifier.side(), onOpen,
        top = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.next_up_at, whenText(e, today)), Modifier.weight(1f), style = MaterialTheme.typography.labelMedium)
                Ico(EntryType.of(e).icon, size = 26.dp)
            }
            if (e.from.isNotBlank() && e.to.isNotBlank()) Route(e) else Text(e.title(isArabic()), style = MaterialTheme.typography.headlineMedium)
            if (e.from.isNotBlank() && e.to.isNotBlank()) Text(e.title(isArabic()), style = MaterialTheme.typography.titleSmall)
        },
        bottom = {
            val hint = e.fields.firstOrNull { it.value.isNotBlank() && Secrets.of(e, it) == Secrets.Kind.NONE }?.let { "${it.label}: ${it.value}" } ?: e.text.lineSequence().first().ifBlank { e.place }
            Text(hint, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Button({ if (doc != null) onShow(doc) else onOpen() }, colors = ButtonDefaults.buttonColors(c.onAccent, c.accent), modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(if (doc != null) R.string.show_ticket else R.string.details), style = MaterialTheme.typography.labelLarge)
            }
        },
    )
}

/** Karte mit Abriss. Die Kerben links und rechts zeigen den Hintergrund. */
@Composable
fun Ticket(modifier: Modifier, onClick: () -> Unit, top: @Composable () -> Unit, bottom: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit) {
    val c = LocalPalette.current
    Surface(modifier, color = c.accent, contentColor = c.onAccent, shape = MaterialTheme.shapes.medium) {
        Column(Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick)) {
            Column(Modifier.padding(start = 18.dp, end = 18.dp, top = 15.dp, bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) { top() }
            Canvas(Modifier.fillMaxWidth().height(18.dp)) {
                val r = 9.dp.toPx(); val y = size.height / 2
                drawCircle(c.bg, r, Offset(0f, y)); drawCircle(c.bg, r, Offset(size.width, y))
                drawLine(c.onAccent.copy(alpha = .45f), Offset(r * 2, y), Offset(size.width - r * 2, y), 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 6.dp.toPx())))
            }
            Row(Modifier.padding(start = 18.dp, end = 12.dp, top = 6.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), content = bottom)
        }
    }
}

/** Von, nach und dazwischen das Verkehrsmittel, das einmal die Strecke entlangfaehrt. */
@Composable
fun Route(e: TripEntry) {
    val n = maxOf(e.from.length, e.to.length)
    val style = MaterialTheme.typography.headlineLarge.let { if (n <= 5) it.copy(fontSize = 36.sp) else if (n <= 8) it.copy(fontSize = 26.sp, lineHeight = 36.sp) else it.copy(fontSize = 20.sp, lineHeight = 28.sp) }
    val go = remember(e.id) { Animatable(if (motionOn()) 0f else .5f) }
    LaunchedEffect(e.id) { go.animateTo(.5f, tween(1500, 300, FastOutSlowInEasing)) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column {
            Text(e.from, style = style, maxLines = 1)
            if (e.time.isNotBlank()) Text(e.time, style = MaterialTheme.typography.labelLarge)
        }
        BoxWithConstraints(Modifier.weight(1f).height(40.dp).padding(horizontal = 10.dp), contentAlignment = Alignment.CenterStart) {
            val color = androidx.compose.material3.LocalContentColor.current
            Canvas(Modifier.fillMaxWidth().height(4.dp)) {
                drawLine(color.copy(alpha = .5f), Offset(0f, size.height / 2), Offset(size.width, size.height / 2), 2.dp.toPx(), StrokeCap.Round, PathEffect.dashPathEffect(floatArrayOf(1f, 7.dp.toPx())))
            }
            val w = maxWidth
            val sign = if (LocalLayoutDirection.current == LayoutDirection.Rtl) -1 else 1
            Box(Modifier.graphicsLayer { translationX = sign * go.value * (w - 28.dp).toPx() }.background(LocalPalette.current.accent)) { Ico(EntryType.of(e).icon, size = 28.dp) }
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(e.to, style = style, maxLines = 1)
            if (e.endTime.isNotBlank()) Text(e.endTime, style = MaterialTheme.typography.labelLarge)
        }
    }
}

// --- Uebrige Karten ---

/** Ohne Daten: der eine Schritt, der die App fuellt. */
@Composable
private fun Start(onImport: () -> Unit, onAddPlan: () -> Unit) = Card(Modifier.side(), pad = PaddingValues(18.dp)) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Badge(R.drawable.ph_package, size = 52.dp)
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.start_title), style = MaterialTheme.typography.titleLarge)
            Muted(stringResource(R.string.start_body))
        }
    }
    Button(onImport, Modifier.fillMaxWidth().padding(top = 10.dp).touch()) { Text(stringResource(R.string.start_action)) }
    androidx.compose.material3.TextButton(onAddPlan, Modifier.fillMaxWidth().touch()) { Text(stringResource(R.string.plan_add)) }
}

@Composable
fun DocTile(d: DocumentEntry, onShow: (DocumentEntry) -> Unit) = Surface(color = LocalPalette.current.surface, shape = MaterialTheme.shapes.medium) {
    Column(
        Modifier.width(132.dp).clickable(onClickLabel = stringResource(R.string.show), role = Role.Button) { onShow(d) }.heightIn(min = 128.dp).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Badge(d.category.icon, Modifier.padding(bottom = 8.dp), 42.dp)
        Text(d.title, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
        if (d.person.isNotBlank()) Text(d.person, style = MaterialTheme.typography.bodySmall, color = LocalPalette.current.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun TaskRow(t: TripEntry, today: LocalDate, onSave: (TripEntry) -> Unit) = Row(
    Modifier.fillMaxWidth().toggleable(t.done, role = Role.Checkbox) { onSave(t.copy(done = it)) }.heightIn(min = 60.dp).padding(16.dp, 8.dp),
    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
) {
    Tick(t.done)
    Column(Modifier.weight(1f)) {
        Text(t.title(isArabic()), style = MaterialTheme.typography.titleSmall)
        val sub = if (Plan.date(t) != null) stringResource(R.string.until, whenText(t, today)) else t.text
        if (sub.isNotBlank()) Text(sub, style = MaterialTheme.typography.bodySmall, color = LocalPalette.current.muted)
    }
}

@Composable
fun ListCard(l: TripEntry, items: List<TripEntry>, modifier: Modifier = Modifier, onOpen: () -> Unit) = Card(modifier, onOpen, PaddingValues(16.dp, 12.dp)) {
    val done = items.count { it.done }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Ring(done, items.size)
        Column(Modifier.weight(1f)) {
            Text(l.title(isArabic()), style = MaterialTheme.typography.titleMedium)
            Muted(if (items.isNotEmpty() && done == items.size) stringResource(R.string.list_done) else stringResource(R.string.list_progress, done, items.size))
        }
        Ico(R.drawable.ph_caret_right, size = 18.dp, tint = LocalPalette.current.muted)
    }
}

@Composable
fun GuideCard(modifier: Modifier = Modifier, onGuide: () -> Unit) = Surface(modifier, color = LocalPalette.current.surface, shape = MaterialTheme.shapes.medium) {
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onGuide).padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        SceneThumb(de.elmouddene.umrah.core.GuideScene.KAABA, Modifier.size(104.dp, 81.dp))
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.guide_title), style = MaterialTheme.typography.titleLarge)
            Muted(stringResource(R.string.guide_sub))
        }
    }
}

@Composable
fun EmergencyButton(modifier: Modifier = Modifier, onClick: () -> Unit) {
    val c = LocalPalette.current
    Button(onClick, modifier.fillMaxWidth().touch(), colors = ButtonDefaults.buttonColors(c.warnBg, c.warn)) {
        Ico(R.drawable.ph_first_aid, size = 24.dp)
        Text(stringResource(R.string.emergency), Modifier.padding(start = 10.dp), style = MaterialTheme.typography.labelLarge)
    }
}
