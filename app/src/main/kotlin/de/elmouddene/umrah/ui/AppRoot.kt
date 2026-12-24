package de.elmouddene.umrah.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.unit.dp
import de.elmouddene.umrah.R
import de.elmouddene.umrah.core.EntryKind
import de.elmouddene.umrah.core.ImportBundle
import de.elmouddene.umrah.core.LockGate
import de.elmouddene.umrah.core.TripCodec
import de.elmouddene.umrah.core.TripEntry
import de.elmouddene.umrah.core.of
import java.time.LocalDate

@Composable
fun AppRoot(
    s: UiState, vm: AppViewModel, onUnlock: () -> Unit, onOpenSecuritySettings: () -> Unit, onPickFiles: () -> Unit, onTakePhoto: () -> Unit,
) {
    var editing by rememberSaveable { mutableStateOf<String?>(null) }
    var settings by rememberSaveable { mutableStateOf(false) }
    var guide by rememberSaveable { mutableStateOf(false) }
    var emergency by rememberSaveable { mutableStateOf(false) }
    var notes by rememberSaveable { mutableStateOf(false) }
    var detail by rememberSaveable { mutableStateOf<String?>(null) }
    var openList by rememberSaveable { mutableStateOf<String?>(null) }
    var tab by rememberSaveable { mutableStateOf(Tab.TODAY) }
    // Der bearbeitete Eintrag als Text, damit er Drehen und Prozessende uebersteht.
    var editEntry by rememberSaveable { mutableStateOf<String?>(null) }
    fun edit(e: TripEntry) { editEntry = TripCodec.encode(listOf(e)) }
    fun create(kind: EntryKind) = edit(newEntry(kind, s.entries))
    var guideStep by rememberSaveable { mutableStateOf<Int?>(null) }
    // Merkt sich je Bildschirm, wo man war (gescrollt, gesucht, gefiltert), auch hinter einem Dokument oder der Sperre.
    val places = rememberSaveableStateHolder()
    LaunchedEffect(detail) { if (detail == null) places.removeState("detail") }
    LaunchedEffect(openList) { if (openList == null) places.removeState("list") }
    LaunchedEffect(emergency) { if (!emergency) places.removeState("emergency") }
    LaunchedEffect(notes) { if (!notes) places.removeState("notes") }
    LaunchedEffect(settings) { if (!settings) places.removeState("settings") }
    val reveal = remember { Reveal() }
    val locked = s.gate == LockGate.State.LOCKED
    LaunchedEffect(locked, tab, detail, emergency, notes) { reveal.hideAll() }
    val snack = remember { SnackbarHostState() }
    val context = LocalContext.current
    val pickImport = rememberImport(s.vaultReady && s.gate == LockGate.State.OPEN, vm::needsPassword, vm::importFrom)
    LaunchedEffect(s.message) {
        val m = s.message ?: return@LaunchedEffect
        vm.messageShown()
        snack.showSnackbar(context.getString(m.text, *m.args.toTypedArray()))
    }

    CompositionLocalProvider(LocalReveal provides reveal) { Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        when {
            // Vor der Sperre: Der Leitfaden enthaelt nichts Persoenliches und muss beim Tawaf ohne Abfrage offen bleiben.
            guide && s.gate != LockGate.State.SHOWING && s.draft == null -> {
                BackHandler { if (guideStep != null) guideStep = null else guide = false }
                GuideScreen(guideStep, s.tawaf, s.sai, { guideStep = it }, vm::setTawaf, vm::setSai, onClose = { guide = false })
            }
            emergency && s.gate == LockGate.State.LOCKED -> {
                BackHandler { emergency = false }
                EmergencyScreen(s.publicContacts, onBack = { emergency = false })
            }
            !s.deviceSecure -> LockScreen(
                stringResource(R.string.no_lock_title), stringResource(R.string.no_lock_body), stringResource(R.string.open_settings), onEmergency = { emergency = true }, onAction = onOpenSecuritySettings,
            )
            s.gate == LockGate.State.LOCKED -> {
                LockScreen(stringResource(R.string.app_name), stringResource(R.string.locked_body), stringResource(R.string.unlock), onGuide = { guide = true }, onEmergency = { emergency = true }, onAction = onUnlock)
                LaunchedEffect(Unit) { onUnlock() }
            }
            s.showing != null -> ShowScreen(s.showing, onExit = { if (!vm.closeShown()) onUnlock() }) { vm.openPages(s.showing) }
            s.vaultBroken -> BrokenScreen(vm::restartVault)
            !s.vaultReady -> Unit
            s.draft != null -> {
                BackHandler { vm.discardDraft() }
                EditScreen(
                    heading = stringResource(R.string.add_title), initial = s.draft.guess.let { EditValues(it.title, it.person, it.category, it.note) },
                    persons = ImportBundle.persons(s.documents, s.entries), onSave = { vm.saveDraft(it) }, onCancel = vm::discardDraft, waiting = s.waiting, onSaveAll = { vm.saveDraft(it, all = true) },
                )
            }
            editing != null && s.documents.any { it.id == editing } -> {
                val doc = s.documents.first { it.id == editing }
                BackHandler { editing = null }
                EditScreen(
                    heading = stringResource(R.string.edit_title), initial = EditValues(doc.title, doc.person, doc.category, doc.note),
                    persons = ImportBundle.persons(s.documents, s.entries), onCancel = { editing = null },
                    onSave = { vm.update(doc.copy(title = it.title, person = it.person, category = it.category, note = it.note)); editing = null },
                    onDelete = { vm.delete(doc); editing = null },
                )
            }
            settings -> {
                BackHandler { settings = false }
                places.SaveableStateProvider("settings") { SettingsScreen(s.design, vm::setDesign, onBack = { settings = false }, onLock = vm::lockNow, onExport = vm::exportTo, onImport = pickImport) }
            }
            editEntry != null -> TripCodec.decode(editEntry).firstOrNull()?.let { e ->
                val isNew = s.entries.none { it.id == e.id }
                BackHandler { editEntry = null }
                EntryEditScreen(
                    e, isNew, onCancel = { editEntry = null },
                    onSave = { vm.save(it); editEntry = null; if (isNew && it.kind == EntryKind.LIST) openList = it.id },
                    onDelete = { vm.remove(e); editEntry = null; detail = null; if (e.kind == EntryKind.LIST) openList = null },
                )
            }
            detail != null && s.entries.any { it.id == detail && !it.deleted } -> {
                val e = s.entries.first { it.id == detail }
                BackHandler { detail = null }
                places.SaveableStateProvider("detail") { DetailScreen(e, s.documents, { detail = null }, { edit(e) }, vm::show, vm::save) }
            }
            emergency -> {
                BackHandler { emergency = false }
                places.SaveableStateProvider("emergency") { EmergencyScreen(s.entries.of(EntryKind.CONTACT), { emergency = false }, ::edit) { create(EntryKind.CONTACT) } }
            }
            notes -> {
                BackHandler { notes = false }
                places.SaveableStateProvider("notes") { NotesScreen(s.entries, { notes = false }, ::edit) { create(EntryKind.NOTE) } }
            }
            openList != null && s.entries.any { it.id == openList && !it.deleted } -> {
                BackHandler { openList = null }
                places.SaveableStateProvider("list") { ListScreen(s.entries.first { it.id == openList }, s.entries, { openList = null }, vm::save, ::edit) }
            }
            else -> {
                BackHandler(tab != Tab.TODAY) { tab = Tab.TODAY }
                Tabs(tab, { tab = it }) {
                    places.SaveableStateProvider(it) {
                        when (it) {
                            Tab.TODAY -> HomeScreen(
                                s.entries, s.documents, rememberNow(), vm::show, { detail = it.id }, vm::save, { openList = it }, { guide = true }, { emergency = true }, pickImport,
                            ) { create(EntryKind.PLAN) }
                            Tab.PLAN -> PlanScreen(s.entries, LocalDate.now(), { detail = it.id }, vm::save) { create(EntryKind.PLAN) }
                            Tab.DOCUMENTS -> DocumentsScreen(
                                s.documents, onShow = vm::show, onEdit = { editing = it.id }, onPin = { vm.update(it.copy(pinned = !it.pinned)) },
                                onPickFiles = onPickFiles, onTakePhoto = onTakePhoto,
                            )
                            Tab.LISTS -> ListsScreen(s.entries, { openList = it }) { create(EntryKind.LIST) }
                            Tab.FAMILY -> FamilyScreen(
                                s.entries, s.documents, vm::show, { detail = it.id }, ::edit, ::create, { emergency = true }, { notes = true }, { guide = true }, { settings = true },
                            )
                        }
                    }
                }
            }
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
    } }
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
