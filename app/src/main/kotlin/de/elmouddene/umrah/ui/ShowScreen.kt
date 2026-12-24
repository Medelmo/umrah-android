package de.elmouddene.umrah.ui

import android.graphics.Bitmap
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import de.elmouddene.umrah.R
import de.elmouddene.umrah.core.DocumentEntry
import de.elmouddene.umrah.data.PageSource
import kotlin.math.max
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

private sealed interface Load {
    data object Busy : Load
    data object Failed : Load
    data class Ready(val pages: PageSource, val lock: Mutex) : Load
}

/** Zeigt genau ein Dokument, hell und gross. Ob der Weg zurueck ein Entsperren braucht, entscheidet [onExit]. */
@Composable
fun ShowScreen(doc: DocumentEntry, onExit: () -> Unit, open: suspend () -> PageSource) {
    BackHandler(onBack = onExit)
    BrightScreen()
    val load by produceState<Load>(Load.Busy, doc.id) {
        val pages = try {
            open()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            value = Load.Failed
            return@produceState
        }
        val lock = Mutex()
        try {
            value = Load.Ready(pages, lock)
            awaitCancellation()
        } finally {
            // Erst schliessen, wenn keine Seite mehr gezeichnet wird.
            withContext(NonCancellable + Dispatchers.IO) { lock.withLock { pages.close() } }
        }
    }
    // Immer schwarz auf weiss, unabhaengig von Design und Dunkelmodus: So lesen Scanner am besten.
    Column(
        Modifier.fillMaxSize().background(Color.White).safeDrawingPadding().padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            listOf(doc.title, doc.person).filter { it.isNotBlank() }.joinToString(" · "), Modifier.semantics { heading() },
            style = MaterialTheme.typography.titleLarge, color = Color.Black, maxLines = 2, overflow = TextOverflow.Ellipsis,
        )
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            when (val l = load) {
                Load.Busy -> CircularProgressIndicator(color = Color.Black)
                Load.Failed -> Text(stringResource(R.string.show_failed), color = Color.Black, style = MaterialTheme.typography.bodyLarge)
                is Load.Ready -> Pages(l, doc.title)
            }
        }
        Button(
            onExit, Modifier.fillMaxWidth().touch(),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF111111), contentColor = Color.White),
        ) { Text(stringResource(R.string.show_exit)) }
    }
}

@Composable
private fun Pages(l: Load.Ready, title: String) {
    val count = l.pages.pageCount
    val pager = rememberPagerState { count }
    var zoomed by remember { mutableStateOf(false) }
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        HorizontalPager(pager, Modifier.weight(1f).fillMaxWidth(), userScrollEnabled = !zoomed, pageSpacing = 12.dp) { i ->
            ZoomPage(l, i, stringResource(R.string.page_of_title, title, i + 1, count), active = pager.currentPage == i) { zoomed = it }
        }
        if (count > 1) Text(stringResource(R.string.page_of, pager.currentPage + 1, count), color = Color.Black, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun ZoomPage(l: Load.Ready, index: Int, description: String, active: Boolean, onZoomed: (Boolean) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize().clipToBounds(), contentAlignment = Alignment.Center) {
        val w = constraints.maxWidth
        val h = constraints.maxHeight
        val bitmap by produceState<Bitmap?>(null, l, index, w) {
            value = withContext(Dispatchers.IO) { l.lock.withLock { runCatching { l.pages.render(index, w * 2) }.getOrNull() } }
        }
        var scale by remember { mutableFloatStateOf(1f) }
        var offset by remember { mutableStateOf(Offset.Zero) }
        fun apply(newScale: Float, newOffset: Offset) {
            scale = newScale.coerceIn(1f, 6f)
            val mx = max(0f, w * (scale - 1) / 2)
            val my = max(0f, h * (scale - 1) / 2)
            offset = Offset(newOffset.x.coerceIn(-mx, mx), newOffset.y.coerceIn(-my, my))
        }
        LaunchedEffect(active) { if (!active) apply(1f, Offset.Zero) }
        LaunchedEffect(scale > 1f, active) { if (active) onZoomed(scale > 1f) }
        val transform = rememberTransformableState { zoom, pan, _ -> apply(scale * zoom, offset * zoom + pan) }
        when (val b = bitmap) {
            null -> CircularProgressIndicator(color = Color.Black)
            else -> Image(
                b.asImageBitmap(), description,
                Modifier.fillMaxSize()
                    .pointerInput(Unit) { detectTapGestures(onDoubleTap = { if (scale > 1f) apply(1f, Offset.Zero) else apply(2.5f, Offset.Zero) }) }
                    .transformable(transform, canPan = { scale > 1f })
                    .graphicsLayer { scaleX = scale; scaleY = scale; translationX = offset.x; translationY = offset.y },
            )
        }
    }
}

/** Volle Helligkeit und kein Abschalten, solange ein Dokument gezeigt wird. */
@Composable
private fun BrightScreen() {
    val window = LocalActivity.current?.window ?: return
    DisposableEffect(window) {
        val before = window.attributes.screenBrightness
        window.attributes = window.attributes.apply { screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_FULL }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            window.attributes = window.attributes.apply { screenBrightness = before }
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }
}
