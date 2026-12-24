package de.elmouddene.umrah.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import de.elmouddene.umrah.R
import de.elmouddene.umrah.core.LockGate

@Composable
fun AppRoot(
    s: UiState, vm: AppViewModel, onUnlock: () -> Unit, onOpenSecuritySettings: () -> Unit, onPickFiles: () -> Unit, onTakePhoto: () -> Unit,
) {
    var editing by rememberSaveable { mutableStateOf<String?>(null) }
    var settings by rememberSaveable { mutableStateOf(false) }
    var guide by rememberSaveable { mutableStateOf(false) }
    var guideStep by rememberSaveable { mutableStateOf<Int?>(null) }
    val snack = remember { SnackbarHostState() }
    val context = LocalContext.current
    LaunchedEffect(s.message) {
        val m = s.message ?: return@LaunchedEffect
        vm.messageShown()
        snack.showSnackbar(context.getString(m.text, *m.args.toTypedArray()))
    }

    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        when {
            // Vor der Sperre: Der Leitfaden enthaelt nichts Persoenliches und muss beim Tawaf ohne Abfrage offen bleiben.
            guide && s.gate != LockGate.State.SHOWING && s.draft == null -> {
                BackHandler { if (guideStep != null) guideStep = null else guide = false }
                GuideScreen(guideStep, s.tawaf, s.sai, { guideStep = it }, vm::setTawaf, vm::setSai, onClose = { guide = false })
            }
            !s.deviceSecure -> LockScreen(
                stringResource(R.string.no_lock_title), stringResource(R.string.no_lock_body), stringResource(R.string.open_settings), onAction = onOpenSecuritySettings,
            )
            s.gate == LockGate.State.LOCKED -> {
                LockScreen(stringResource(R.string.app_name), stringResource(R.string.locked_body), stringResource(R.string.unlock), onGuide = { guide = true }, onAction = onUnlock)
                LaunchedEffect(Unit) { onUnlock() }
            }
            s.showing != null -> ShowScreen(s.showing, onExit = onUnlock) { vm.openPages(s.showing) }
            s.vaultBroken -> BrokenScreen(vm::restartVault)
            !s.vaultReady -> Unit
            s.draft != null -> {
                BackHandler { vm.discardDraft() }
                EditScreen(
                    heading = stringResource(R.string.add_title), initial = EditValues(title = s.draft.suggestedTitle),
                    persons = s.documents.persons(), onSave = { vm.saveDraft(it.title, it.person, it.category, it.note) }, onCancel = vm::discardDraft,
                )
            }
            editing != null && s.documents.any { it.id == editing } -> {
                val doc = s.documents.first { it.id == editing }
                BackHandler { editing = null }
                EditScreen(
                    heading = stringResource(R.string.edit_title), initial = EditValues(doc.title, doc.person, doc.category, doc.note),
                    persons = s.documents.persons(), onCancel = { editing = null },
                    onSave = { vm.update(doc.copy(title = it.title, person = it.person, category = it.category, note = it.note)); editing = null },
                    onDelete = { vm.delete(doc); editing = null },
                )
            }
            settings -> {
                BackHandler { settings = false }
                SettingsScreen(s.design, s.documents.size, vm::setDesign, onBack = { settings = false }, onLock = vm::lockNow, onExport = vm::exportTo, onImport = vm::importFrom)
            }
            else -> DocumentsScreen(
                s.documents, onShow = vm::show, onEdit = { editing = it.id }, onPin = { vm.update(it.copy(pinned = !it.pinned)) },
                onPickFiles = onPickFiles, onTakePhoto = onTakePhoto, onSettings = { settings = true }, onGuide = { guide = true },
            )
        }
        if (s.busy && s.gate == LockGate.State.OPEN) {
            Box(
                Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background.copy(alpha = .6f)).pointerInput(Unit) {
                    awaitPointerEventScope { while (true) awaitPointerEvent().changes.forEach { it.consume() } }
                },
                contentAlignment = Alignment.Center,
            ) { CircularProgressIndicator() }
        }
        SnackbarHost(snack, Modifier.align(Alignment.BottomCenter).safeDrawingPadding().padding(bottom = 72.dp))
    }
}

@Composable
fun LockScreen(title: String, body: String, action: String, onGuide: (() -> Unit)? = null, onAction: () -> Unit) {
    Column(
        Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(28.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterVertically), horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        SignatureBand(modifier = Modifier.width(220.dp))
        Text(title, style = MaterialTheme.typography.headlineLarge, textAlign = TextAlign.Center)
        Text(body, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center, color = LocalPalette.current.muted)
        Button(onAction, Modifier.touch()) { Text(action) }
        if (onGuide != null) TextButton(onGuide, Modifier.touch()) { Text(stringResource(R.string.guide_open_locked)) }
    }
}

@Composable
private fun BrokenScreen(onRestart: () -> Unit) {
    var ask by remember { mutableStateOf(false) }
    LockScreen(stringResource(R.string.broken_title), stringResource(R.string.broken_body), stringResource(R.string.broken_action)) { ask = true }
    if (ask) AlertDialog(
        onDismissRequest = { ask = false },
        title = { Text(stringResource(R.string.broken_ask_title)) },
        text = { Text(stringResource(R.string.broken_ask_body)) },
        confirmButton = { TextButton({ ask = false; onRestart() }) { Text(stringResource(R.string.broken_action)) } },
        dismissButton = { TextButton({ ask = false }) { Text(stringResource(R.string.cancel)) } },
    )
}
