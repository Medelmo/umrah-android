package de.elmouddene.umrah.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import de.elmouddene.umrah.R
import de.elmouddene.umrah.core.Light

enum class Tab(@param:StringRes val label: Int, @param:DrawableRes val icon: Int) {
    TODAY(R.string.today, R.drawable.ph_house_line), PLAN(R.string.plan, R.drawable.ph_path), DOCUMENTS(R.string.documents, R.drawable.ph_identification_card),
    LISTS(R.string.lists, R.drawable.ph_check_circle), FAMILY(R.string.family, R.drawable.ph_users_three),
}

@Composable
fun Tabs(selected: Tab, onSelect: (Tab) -> Unit, content: @Composable (Tab) -> Unit) {
    val c = LocalPalette.current
    Scaffold(
        containerColor = c.bg, contentColor = c.ink, contentWindowInsets = WindowInsets(0),
        bottomBar = {
            NavigationBar(containerColor = c.surface, tonalElevation = 0.dp) {
                Tab.entries.forEach { t ->
                    NavigationBarItem(
                        t == selected, { onSelect(t) }, { Ico(t.icon, size = 26.dp) },
                        label = { Text(stringResource(t.label), maxLines = 1, softWrap = false, style = MaterialTheme.typography.labelSmall) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = c.onAccent, indicatorColor = c.accent, selectedTextColor = c.ink, unselectedIconColor = c.muted, unselectedTextColor = c.muted,
                        ),
                    )
                }
            }
        },
    ) { pad ->
        AnimatedContent(
            selected, Modifier.padding(pad).consumeWindowInsets(pad), label = "tab",
            transitionSpec = { (fadeIn(tween(240, 60)) + slideInVertically(tween(300)) { it / 40 }) togetherWith fadeOut(tween(90)) },
        ) { content(it) }
    }
}

/** Startbild und Sperre: die Welt der Familie, darunter nur das Noetige. */
@Composable
fun LockScreen(title: String, body: String, action: String, onGuide: (() -> Unit)? = null, onEmergency: (() -> Unit)? = null, onAction: () -> Unit) {
    val d = LocalDesignId.current
    StatusIcons(white = true)
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Box(Modifier.fillMaxWidth().aspectRatio(.86f)) {
            Scenery(if (LocalPalette.current.bg.red < .3f) Light.NIGHT else Light.DAY, .5f, Modifier.fillMaxSize())
            SheetEdge(Modifier.align(Alignment.BottomCenter), 28.dp)
        }
        Column(
            Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)).padding(horizontal = 28.dp).padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(title, Modifier.semantics { heading() }, style = if (title.length <= 8) MaterialTheme.typography.displayMedium else MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
            Text(body, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center, color = LocalPalette.current.muted)
            Button(onAction, Modifier.fillMaxWidth().padding(top = 6.dp).heightIn(min = 58.dp)) { Ico(R.drawable.ph_lock_key, size = 22.dp); Text(action, Modifier.padding(start = 10.dp)) }
            if (onGuide != null) TextButton(onGuide, Modifier.touch()) { Ico(R.drawable.ph_book_open, size = 20.dp); Text(stringResource(R.string.guide_open_locked), Modifier.padding(start = 8.dp)) }
            if (onEmergency != null) EmergencyButton(onClick = onEmergency)
        }
    }
}
