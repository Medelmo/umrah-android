package de.elmouddene.umrah.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.elmouddene.umrah.R
import de.elmouddene.umrah.core.Bi
import de.elmouddene.umrah.core.Dua
import de.elmouddene.umrah.core.Guide
import de.elmouddene.umrah.core.GuideScene
import de.elmouddene.umrah.core.GuideStep
import de.elmouddene.umrah.core.RoundCounter
import de.elmouddene.umrah.core.Tip

@Composable
private fun Bi.text() = get(arabic = LocalConfiguration.current.locales[0].language == "ar")

@get:StringRes
private val Tip.Kind.label: Int
    get() = when (this) {
        Tip.Kind.WHEELCHAIR -> R.string.tip_wheelchair
        Tip.Kind.CHILDREN -> R.string.tip_children
        Tip.Kind.WOMEN -> R.string.tip_women
        Tip.Kind.SCHOOLS -> R.string.tip_schools
        Tip.Kind.GOOD_TO_KNOW -> R.string.tip_general
    }

/** Der Leitfaden braucht keine Entsperrung. Er zeigt nichts Persoenliches, und beim Tawaf stoert jede Abfrage. */
@Composable
fun GuideScreen(
    step: Int?, tawaf: RoundCounter, sai: RoundCounter, onStep: (Int?) -> Unit, onTawaf: (RoundCounter) -> Unit, onSai: (RoundCounter) -> Unit,
    onClose: (() -> Unit)? = null,
) {
    if (step == null) Overview(tawaf, sai, onStep, onClose)
    else key(step) { StepScreen(step, tawaf, sai, onStep, onTawaf, onSai) }
}

@Composable
private fun Overview(tawaf: RoundCounter, sai: RoundCounter, onStep: (Int) -> Unit, onClose: (() -> Unit)?) {
    val c = LocalPalette.current
    LazyColumn(
        Modifier.fillMaxSize().safeDrawingPadding(), contentPadding = PaddingValues(18.dp, 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(key = "head") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (onClose != null) IconButton(onClose) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back)) }
                Text(stringResource(R.string.guide_title), Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineLarge)
            }
        }
        item(key = "band") { SignatureBand() }
        itemsIndexed(Guide.steps, key = { _, s -> s.id }) { i, s ->
            Surface(color = c.surface, shape = MaterialTheme.shapes.medium) {
                Row(
                    Modifier.fillMaxWidth().clickable(role = Role.Button) { onStep(i) }.heightIn(min = 96.dp).padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    SceneThumb(s.scene, Modifier.size(84.dp, 66.dp))
                    Column(Modifier.weight(1f)) {
                        Text("${i + 1}. ${s.title.text()}", style = MaterialTheme.typography.titleMedium)
                        Text(s.short.text(), style = MaterialTheme.typography.bodyMedium, color = c.muted)
                        val count = when (s.scene) { GuideScene.TAWAF -> tawaf; GuideScene.SAI -> sai; else -> null }
                        if (count != null && count.done > 0) Text(
                            stringResource(R.string.rounds_of, count.done, RoundCounter.TOTAL), style = MaterialTheme.typography.labelLarge, color = c.accent,
                        )
                    }
                }
            }
        }
        item(key = "note") { Text(stringResource(R.string.guide_note), style = MaterialTheme.typography.bodyMedium, color = c.muted) }
    }
}

@Composable
private fun StepScreen(
    index: Int, tawaf: RoundCounter, sai: RoundCounter, onStep: (Int?) -> Unit, onTawaf: (RoundCounter) -> Unit, onSai: (RoundCounter) -> Unit,
) {
    val s = Guide.steps[index]
    val c = LocalPalette.current
    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        Row(Modifier.padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton({ onStep(null) }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back)) }
            Text(stringResource(R.string.step_of, index + 1, Guide.steps.size), style = MaterialTheme.typography.labelLarge, color = c.muted)
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 18.dp).padding(bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(s.title.text(), Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineLarge)
            Text(s.short.text(), style = MaterialTheme.typography.bodyLarge, color = c.muted)
            Scene(s.scene, returnLeg = s.scene == GuideScene.SAI && sai.atMarwa && !sai.complete)
            when (s.scene) {
                GuideScene.TAWAF -> Counter(tawaf, onTawaf, R.string.round_done, if (tawaf.complete) stringResource(R.string.tawaf_complete) else stringResource(R.string.round_now, tawaf.done + 1))
                GuideScene.SAI -> Counter(
                    sai, onSai, R.string.lap_done,
                    if (sai.complete) stringResource(R.string.sai_complete)
                    else stringResource(if (sai.atMarwa) R.string.lap_to_safa else R.string.lap_to_marwa, sai.done + 1),
                )
                else -> Unit
            }
            Details(s)
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (index > 0) OutlinedButton({ onStep(index - 1) }, Modifier.weight(1f).touch()) { Text(stringResource(R.string.previous)) }
            val last = index == Guide.steps.lastIndex
            Button({ onStep(if (last) null else index + 1) }, Modifier.weight(1f).touch()) { Text(stringResource(if (last) R.string.done else R.string.next)) }
        }
    }
}

@Composable
private fun Details(s: GuideStep) {
    val c = LocalPalette.current
    Head(R.string.what_to_do)
    s.actions.forEachIndexed { i, a ->
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("${i + 1}.", Modifier.widthIn(min = 24.dp), softWrap = false, style = MaterialTheme.typography.titleMedium, color = c.accent)
            Text(a.text(), style = MaterialTheme.typography.bodyLarge)
        }
    }
    if (s.duas.isNotEmpty()) Head(R.string.duas)
    s.duas.forEach { DuaCard(it) }
    if (s.tips.isNotEmpty()) Head(R.string.good_to_know)
    s.tips.forEach { t ->
        Surface(color = c.surface, shape = MaterialTheme.shapes.medium) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(stringResource(t.kind.label), style = MaterialTheme.typography.labelLarge, color = c.accent)
                Text(t.text.text(), style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
    Text(stringResource(R.string.sources, s.sources.joinToString(", ")), style = MaterialTheme.typography.bodyMedium, color = c.muted)
}

@Composable
private fun Head(@StringRes text: Int) =
    Text(stringResource(text), Modifier.padding(top = 10.dp).semantics { heading() }, style = MaterialTheme.typography.titleLarge)

private val ArabicStyle = TextStyle(
    fontSize = 26.sp, lineHeight = 46.sp, textAlign = TextAlign.Right, textDirection = TextDirection.Rtl, localeList = LocaleList("ar"),
)

@Composable
private fun DuaCard(d: Dua) {
    val c = LocalPalette.current
    val arabicUi = LocalConfiguration.current.locales[0].language == "ar"
    Surface(color = c.surface, shape = MaterialTheme.shapes.medium) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(d.occasion.text(), style = MaterialTheme.typography.labelLarge, color = c.accent)
            Text(d.arabic, Modifier.fillMaxWidth(), style = ArabicStyle)
            if (!arabicUi) {
                Text(d.latin, style = MaterialTheme.typography.bodyLarge, fontStyle = FontStyle.Italic)
                Text(d.meaning, style = MaterialTheme.typography.bodyLarge)
            }
            Text(d.source.text(), style = MaterialTheme.typography.bodyMedium, color = c.muted)
        }
    }
}

/** Zaehler mit grosser Taste, damit er im Gedraenge ohne Hinsehen zu treffen ist. Der Bildschirm bleibt dabei an. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Counter(count: RoundCounter, onChange: (RoundCounter) -> Unit, @StringRes action: Int, status: String) {
    val c = LocalPalette.current
    val haptic = LocalHapticFeedback.current
    val view = LocalView.current
    var askReset by remember { mutableStateOf(false) }
    DisposableEffect(Unit) { view.keepScreenOn = true; onDispose { view.keepScreenOn = false } }
    Surface(color = c.surface, shape = MaterialTheme.shapes.medium) {
        Column(Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(150.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.matchParentSize()) {
                    val w = 12.dp.toPx()
                    val gap = 8f
                    val sweep = 360f / RoundCounter.TOTAL - gap
                    repeat(RoundCounter.TOTAL) { i ->
                        drawArc(
                            if (i < count.done) c.accent else c.line, -90f + gap / 2 + i * (sweep + gap), sweep, false,
                            Offset(w / 2, w / 2), Size(size.width - w, size.height - w), style = Stroke(w, cap = StrokeCap.Butt),
                        )
                    }
                }
                Text(count.done.toString(), style = TextStyle(c.ink, 60.sp, FontWeight.Bold))
            }
            Text(status, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
            if (!count.complete) Button(
                { haptic.performHapticFeedback(HapticFeedbackType.LongPress); onChange(count.next()) }, Modifier.fillMaxWidth().heightIn(min = 76.dp),
            ) { Text(stringResource(action), style = MaterialTheme.typography.titleLarge) }
            if (count.done > 0) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
                TextButton({ onChange(count.back()) }, Modifier.touch()) { Text(stringResource(R.string.round_undo)) }
                TextButton({ askReset = true }, Modifier.touch()) { Text(stringResource(R.string.round_reset)) }
            }
        }
    }
    if (askReset) AlertDialog(
        onDismissRequest = { askReset = false },
        title = { Text(stringResource(R.string.round_reset_ask)) },
        confirmButton = { TextButton({ askReset = false; onChange(RoundCounter()) }) { Text(stringResource(R.string.round_reset)) } },
        dismissButton = { TextButton({ askReset = false }) { Text(stringResource(R.string.cancel)) } },
    )
}
