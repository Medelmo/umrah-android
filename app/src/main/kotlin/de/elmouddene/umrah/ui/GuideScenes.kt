package de.elmouddene.umrah.ui

import android.animation.ValueAnimator
import android.content.res.AssetManager
import android.graphics.BitmapFactory
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.elmouddene.umrah.R
import de.elmouddene.umrah.core.GuideScene
import kotlin.math.floor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.withContext

/** Das 3D-Bild eines Schritts. Tawaf und Sa'i zeigen den Weg als laufende Spur, die Kaaba laesst sich drehen. */
@Composable
fun Scene(scene: GuideScene, modifier: Modifier = Modifier, returnLeg: Boolean = false) = when (scene) {
    GuideScene.IHRAM -> Still(R.drawable.guide_ihram, R.string.scene_ihram, modifier)
    GuideScene.MIQAT -> Still(R.drawable.guide_miqat, R.string.scene_miqat, modifier)
    GuideScene.ZAMZAM -> Still(R.drawable.guide_zamzam, R.string.scene_zamzam, modifier)
    GuideScene.HAIR -> Still(R.drawable.guide_hair, R.string.scene_hair, modifier)
    GuideScene.KAABA -> TurningKaaba(modifier)
    GuideScene.TAWAF -> PathScene(
        R.drawable.guide_tawaf, R.string.scene_tawaf, 1080f / 840f, ScenePaths.tawaf, ScenePaths.tawafMarks,
        listOf(R.string.mark_stone, R.string.mark_door, R.string.mark_hijr, R.string.mark_yemeni, R.string.mark_maqam), 9000, modifier,
    )
    GuideScene.SAI -> PathScene(
        R.drawable.guide_sai, R.string.scene_sai, 1080f / 400f, if (returnLeg) ScenePaths.saiBack else ScenePaths.saiOut, ScenePaths.saiMarks,
        listOf(R.string.mark_safa, R.string.mark_green, R.string.mark_marwa), 5000, modifier,
    )
}

/** Kleines Standbild fuer die Uebersicht. */
@Composable
fun SceneThumb(scene: GuideScene, modifier: Modifier = Modifier) {
    val res = when (scene) {
        GuideScene.IHRAM -> R.drawable.guide_ihram
        GuideScene.MIQAT -> R.drawable.guide_miqat
        GuideScene.ZAMZAM -> R.drawable.guide_zamzam
        GuideScene.HAIR -> R.drawable.guide_hair
        GuideScene.SAI -> R.drawable.guide_sai
        GuideScene.KAABA, GuideScene.TAWAF -> R.drawable.guide_tawaf
    }
    Image(painterResource(res), null, modifier, contentScale = ContentScale.Fit)
}

@Composable
private fun Still(@DrawableRes image: Int, @StringRes text: Int, modifier: Modifier) =
    Image(painterResource(image), stringResource(text), modifier.fillMaxWidth(), contentScale = ContentScale.FillWidth)

private val Trail = Color(0xFFB3261E)
private val Mark = Color(0xFF1B1813)

@Composable
private fun PathScene(
    @DrawableRes image: Int, @StringRes text: Int, ratio: Float, path: FloatArray, marks: List<Offset>, labels: List<Int>, millis: Int, modifier: Modifier,
) {
    val progress by rememberInfiniteTransition(label = "path").animateFloat(
        0f, 1f, infiniteRepeatable(tween(millis, delayMillis = 600, easing = LinearEasing), RepeatMode.Restart), label = "progress",
    )
    val measurer = rememberTextMeasurer()
    val description = stringResource(text)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(Modifier.fillMaxWidth().aspectRatio(ratio).semantics { contentDescription = description }) {
            Image(painterResource(image), null, Modifier.matchParentSize(), contentScale = ContentScale.FillBounds)
            // progress wird erst beim Zeichnen gelesen, damit pro Bild nur diese Ebene neu entsteht.
            Canvas(Modifier.matchParentSize()) {
                trail(path, progress)
                marks.forEachIndexed { i, m -> badge(measurer, i + 1, Offset(m.x * size.width, m.y * size.height)) }
            }
        }
        labels.forEachIndexed { i, label ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Canvas(Modifier.size(22.dp)) { badge(measurer, i + 1, center) }
                Text(stringResource(label), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

/** Zeichnet den Weg bis [progress]. Verdeckte Stuecke hinter der Kaaba erscheinen nur schwach. */
private fun DrawScope.trail(path: FloatArray, progress: Float) {
    val n = path.size / 3
    fun at(i: Int) = Offset(path[3 * i] * size.width, path[3 * i + 1] * size.height)
    fun visible(i: Int) = path[3 * i + 2] > 0f
    val pos = progress * (n - 1)
    val last = floor(pos).toInt().coerceAtMost(n - 2)
    val width = size.width * .011f
    for (i in 0 until n - 1) drawLine(Trail.copy(alpha = if (visible(i) && visible(i + 1)) .22f else .07f), at(i), at(i + 1), width * .7f, StrokeCap.Round)
    for (i in 0..last) {
        val end = if (i == last) at(i) + (at(i + 1) - at(i)) * (pos - last) else at(i + 1)
        drawLine(Trail.copy(alpha = if (visible(i) && visible(i + 1)) 1f else .16f), at(i), end, width, StrokeCap.Round)
    }
    val head = at(last) + (at(last + 1) - at(last)) * (pos - last)
    val alpha = if (visible(last)) 1f else .3f
    drawCircle(Color.White.copy(alpha = alpha), width * 1.9f, head)
    drawCircle(Trail.copy(alpha = alpha), width * 1.35f, head)
}

private fun DrawScope.badge(measurer: TextMeasurer, number: Int, at: Offset) {
    val r = 11.dp.toPx()
    drawCircle(Color.White, r, at)
    drawCircle(Mark, r - 1.5.dp.toPx(), at)
    val t = measurer.measure(number.toString(), TextStyle(Color.White, 12.sp, FontWeight.Bold))
    drawText(t, topLeft = Offset(at.x - t.size.width / 2f, at.y - t.size.height / 2f))
}

private const val FRAMES = 36

/** 36 gerenderte Ansichten. Beim Oeffnen eine Umdrehung, danach dreht der Finger. */
@Composable
private fun TurningKaaba(modifier: Modifier) {
    val assets = LocalContext.current.assets
    var angle by remember { mutableFloatStateOf(0f) } // in Bildern, beliebig gross
    var touched by remember { mutableStateOf(false) }
    var frame by remember { mutableStateOf<ImageBitmap?>(null) }
    val description = stringResource(R.string.scene_kaaba)
    LaunchedEffect(Unit) {
        snapshotFlow { Math.floorMod(angle.toInt(), FRAMES) }.distinctUntilChanged().collect { i ->
            withContext(Dispatchers.IO) { assets.frame(i) }?.let { frame = it }
        }
    }
    LaunchedEffect(Unit) {
        // Wer Animationen abgeschaltet hat, bekommt das Standbild und dreht selbst.
        if (ValueAnimator.areAnimatorsEnabled()) repeat(FRAMES) { if (!touched) { delay(75); angle += 1f } }
    }
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.fillMaxWidth().aspectRatio(1.15f).semantics { contentDescription = description }.pointerInput(Unit) {
                detectHorizontalDragGestures(onDragStart = { touched = true }) { change, dx ->
                    change.consume()
                    angle += dx / size.width * FRAMES * .8f
                }
            },
            contentAlignment = Alignment.Center,
        ) { frame?.let { Image(it, null, Modifier.matchParentSize(), contentScale = ContentScale.Fit) } }
        Text(stringResource(R.string.drag_to_turn), style = MaterialTheme.typography.bodyMedium, color = LocalPalette.current.muted)
    }
}

private fun AssetManager.frame(i: Int): ImageBitmap? =
    open("kaaba/%02d.webp".format(java.util.Locale.ROOT, i)).use { BitmapFactory.decodeStream(it) }?.asImageBitmap()
