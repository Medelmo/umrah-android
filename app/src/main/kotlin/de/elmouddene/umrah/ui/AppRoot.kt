package de.elmouddene.umrah.ui

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBox
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import de.elmouddene.umrah.R
import de.elmouddene.umrah.core.EntryKind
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
    var openList by rememberSaveable { mutableStateOf<String?>(null) }
    var tab by rememberSaveable { mutableStateOf(Tab.TODAY) }
    // Der bearbeitete Eintrag als Text, damit er Drehen und Prozessende uebersteht.
    var editEntry by rememberSaveable { mutableStateOf<String?>(null) }
    fun edit(e: TripEntry) { editEntry = TripCodec.encode(listOf(e)) }
    fun create(kind: EntryKind) = edit(newEntry(kind, s.entries))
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
            editEntry != null -> TripCodec.decode(editEntry).firstOrNull()?.let { e ->
                val isNew = s.entries.none { it.id == e.id }
                BackHandler { editEntry = null }
                EntryEditScreen(
                    e, isNew, onCancel = { editEntry = null },
                    onSave = { vm.save(it); editEntry = null; if (isNew && it.kind == EntryKind.LIST) openList = it.id },
                    onDelete = { vm.remove(e); editEntry = null; if (e.kind == EntryKind.LIST) openList = null },
                )
            }
            emergency -> {
                BackHandler { emergency = false }
                EmergencyScreen(s.entries.of(EntryKind.CONTACT), { emergency = false }, ::edit) { create(EntryKind.CONTACT) }
            }
            notes -> {
                BackHandler { notes = false }
                NotesScreen(s.entries, { notes = false }, ::edit) { create(EntryKind.NOTE) }
            }
            openList != null && s.entries.any { it.id == openList && !it.deleted } -> {
                BackHandler { openList = null }
                ListScreen(s.entries.first { it.id == openList }, s.entries, { openList = null }, vm::save, ::edit)
            }
            else -> {
                BackHandler(tab != Tab.TODAY) { tab = Tab.TODAY }
                Tabs(tab, { tab = it }) {
                    when (tab) {
                        Tab.TODAY -> TodayScreen(
                            s.entries, s.documents, LocalDate.now(), vm::show, ::edit, vm::save, onGuide = { guide = true }, onEmergency = { emergency = true },
                            onList = { openList = it }, onAddPlan = { create(EntryKind.PLAN) },
                        )
                        Tab.PLAN -> PlanScreen(s.entries, LocalDate.now(), ::edit, vm::save) { create(EntryKind.PLAN) }
                        Tab.DOCUMENTS -> DocumentsScreen(
                            s.documents, onShow = vm::show, onEdit = { editing = it.id }, onPin = { vm.update(it.copy(pinned = !it.pinned)) },
                            onPickFiles = onPickFiles, onTakePhoto = onTakePhoto,
                        )
                        Tab.LISTS -> ListsScreen(s.entries, { openList = it }) { create(EntryKind.LIST) }
                        Tab.MORE -> MoreScreen({ notes = true }, { emergency = true }, { guide = true }, { settings = true })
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
    }
}

enum class Tab(@param:StringRes val label: Int, val icon: ImageVector) {
    TODAY(R.string.today, Icons.Default.Home), PLAN(R.string.plan, Icons.Default.DateRange), DOCUMENTS(R.string.documents, Icons.Default.AccountBox),
    LISTS(R.string.lists, Icons.Default.CheckCircle), MORE(R.string.more, Icons.Default.Menu),
}

@Composable
fun Tabs(selected: Tab, onSelect: (Tab) -> Unit, content: @Composable () -> Unit) {
    val c = LocalPalette.current
    Scaffold(
        containerColor = c.bg, contentColor = c.ink, contentWindowInsets = WindowInsets(0),
        bottomBar = {
            NavigationBar(containerColor = c.surface) {
                Tab.entries.forEach { t ->
                    NavigationBarItem(
                        t == selected, { onSelect(t) }, { Icon(t.icon, null) },
                        label = { Text(stringResource(t.label), maxLines = 1, softWrap = false, style = MaterialTheme.typography.labelSmall) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = c.onAccent, indicatorColor = c.accent, selectedTextColor = c.ink, unselectedIconColor = c.muted, unselectedTextColor = c.muted,
                        ),
                    )
                }
            }
        },
    ) { pad -> Box(Modifier.padding(pad).consumeWindowInsets(pad)) { content() } }
}

@Composable
fun LockScreen(title: String, body: String, action: String, onGuide: (() -> Unit)? = null, onEmergency: (() -> Unit)? = null, onAction: () -> Unit) {
    Column(
        Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(28.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterVertically), horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        SignatureBand(modifier = Modifier.width(220.dp))
        Text(title, style = MaterialTheme.typography.headlineLarge, textAlign = TextAlign.Center)
        Text(body, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center, color = LocalPalette.current.muted)
        Button(onAction, Modifier.touch()) { Text(action) }
        if (onGuide != null) TextButton(onGuide, Modifier.touch()) { Text(stringResource(R.string.guide_open_locked)) }
        if (onEmergency != null) TextButton(onEmergency, Modifier.touch()) { Text(stringResource(R.string.emergency), color = LocalPalette.current.warn) }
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
