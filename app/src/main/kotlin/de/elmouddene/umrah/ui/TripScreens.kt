package de.elmouddene.umrah.ui

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import de.elmouddene.umrah.R
import de.elmouddene.umrah.core.DocumentEntry
import de.elmouddene.umrah.core.EntryKind
import de.elmouddene.umrah.core.Plan
import de.elmouddene.umrah.core.TripEntry
import de.elmouddene.umrah.core.itemsOf
import de.elmouddene.umrah.core.of
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID

fun newEntry(kind: EntryKind, all: List<TripEntry>, parent: String = "", title: String = "") =
    TripEntry(UUID.randomUUID().toString(), kind, parent = parent, title = title, rank = (all.filter { it.kind == kind && it.parent == parent }.maxOfOrNull { it.rank } ?: -1) + 1)

@Composable
fun isArabic() = LocalConfiguration.current.locales[0].language == "ar"

/** Wochentag in der App-Sprache, Zahlen immer 0-9. */
@Composable
private fun LocalDate.label(): String = format(DateTimeFormatter.ofPattern("EEEE, dd.MM.yyyy", if (isArabic()) Locale.forLanguageTag("ar") else Locale.GERMAN))

// --- Bausteine ---

@Composable
private fun Screen(title: String, onBack: (() -> Unit)? = null, onAdd: (() -> Unit)? = null, @StringRes addLabel: Int = R.string.add, content: LazyListScope.() -> Unit) {
    Box(Modifier.fillMaxSize().safeDrawingPadding()) {
        LazyColumn(
            Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 14.dp, bottom = if (onAdd != null) 100.dp else 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(key = "head") {
                Row(Modifier.heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (onBack != null) IconButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back)) }
                    Text(title, Modifier.weight(1f).semantics { heading() }, style = MaterialTheme.typography.headlineLarge)
                }
            }
            item(key = "band") { SignatureBand() }
            content()
        }
        if (onAdd != null) ExtendedFloatingActionButton(
            { Text(stringResource(addLabel)) }, { Icon(Icons.Default.Add, null) }, onAdd, Modifier.align(Alignment.BottomEnd).padding(18.dp),
            containerColor = LocalPalette.current.accent, contentColor = LocalPalette.current.onAccent,
        )
    }
}

@Composable
private fun Card(onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) =
    Surface(color = LocalPalette.current.surface, shape = MaterialTheme.shapes.medium) {
        Column(
            Modifier.fillMaxWidth().then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier).heightIn(min = 64.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically), content = content,
        )
    }

@Composable
private fun Section(text: String) = Text(text, Modifier.padding(top = 10.dp).semantics { heading() }, style = MaterialTheme.typography.titleLarge)

@Composable
private fun Muted(text: String, modifier: Modifier = Modifier) = Text(text, modifier, style = MaterialTheme.typography.bodyMedium, color = LocalPalette.current.muted)

private fun Context.open(intent: Intent) = try { startActivity(intent) } catch (_: ActivityNotFoundException) { }

/** Oeffnet nur die Telefon-App mit der Nummer. Angerufen wird erst, wenn man dort tippt. */
private fun Context.dial(phone: String) = open(Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", phone.filter { it.isDigit() || it == '+' }, null)))
private fun Context.map(place: String) = open(Intent(Intent.ACTION_VIEW, ("geo:0,0?q=" + Uri.encode(place)).toUri()))

// --- Heute ---

@Composable
fun TodayScreen(
    entries: List<TripEntry>, documents: List<DocumentEntry>, today: LocalDate, onShow: (DocumentEntry) -> Unit, onEdit: (TripEntry) -> Unit, onSave: (TripEntry) -> Unit,
    onGuide: () -> Unit, onEmergency: () -> Unit, onList: (String) -> Unit, onAddPlan: () -> Unit,
) {
    val next = Plan.next(entries, today)
    val pinned = documents.filter { it.pinned }
    val lists = entries.of(EntryKind.LIST).map { l -> l to entries.itemsOf(l.id).count { !it.done } }.filter { it.second > 0 }
    val started = lists.filter { (l, _) -> entries.itemsOf(l.id).any { it.done } }
    Screen(stringResource(R.string.today)) {
        item(key = "date") { Muted(today.label()) }
        item(key = "next") { Section(stringResource(R.string.next_up)) }
        if (next.isEmpty()) item(key = "noplan") {
            Card {
                Muted(stringResource(R.string.plan_empty_today))
                TextButton(onAddPlan) { Text(stringResource(R.string.plan_add)) }
            }
        }
        items(next, key = { "p" + it.id }) { e ->
            Plan.date(e)?.takeIf { it != today }?.let { Muted(it.label(), Modifier.padding(bottom = 4.dp)) }
            PlanRow(e, onEdit, onSave)
        }
        item(key = "docs") { Section(stringResource(R.string.show_quickly)) }
        if (pinned.isEmpty()) item(key = "nopins") { Card { Muted(stringResource(R.string.pin_hint)) } }
        items(pinned, key = { "d" + it.id }) { d ->
            Button({ onShow(d) }, Modifier.fillMaxWidth().touch(), shape = MaterialTheme.shapes.medium) {
                Text(listOf(d.title, d.person).filter { it.isNotBlank() }.joinToString(" · "), maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
        if (started.isNotEmpty()) {
            item(key = "lists") { Section(stringResource(R.string.lists_running)) }
            items(started, key = { "l" + it.first.id }) { (l, open) -> ListRow(l, entries, open, onList) }
        }
        item(key = "guide") { Column(Modifier.padding(top = 10.dp)) { GuideCard(onGuide) } }
        item(key = "sos") { EmergencyButton(onEmergency) }
    }
}

@Composable
fun EmergencyButton(onClick: () -> Unit) {
    val c = LocalPalette.current
    Button(onClick, Modifier.fillMaxWidth().touch(), colors = ButtonDefaults.buttonColors(c.warn, if (c.warn.isLight()) Color.Black else Color.White)) {
        Text(stringResource(R.string.emergency))
    }
}

private fun Color.isLight() = red * .3f + green * .59f + blue * .11f > .5f

// --- Plan ---

@Composable
fun PlanScreen(entries: List<TripEntry>, today: LocalDate, onEdit: (TripEntry) -> Unit, onSave: (TripEntry) -> Unit, onAdd: () -> Unit) {
    val days = Plan.byDay(entries)
    Screen(stringResource(R.string.plan), onAdd = onAdd) {
        if (days.isEmpty()) item(key = "empty") { Muted(stringResource(R.string.plan_empty), Modifier.padding(top = 12.dp)) }
        days.forEach { (day, list) ->
            item(key = "day$day") { Section(if (day == null) stringResource(R.string.no_date) else if (day == today) stringResource(R.string.today_is, day.label()) else day.label()) }
            items(list, key = { it.id }) { PlanRow(it, onEdit, onSave) }
        }
        if (days.isNotEmpty()) item(key = "local") { Muted(stringResource(R.string.local_time_note)) }
    }
}

@Composable
private fun PlanRow(e: TripEntry, onEdit: (TripEntry) -> Unit, onSave: (TripEntry) -> Unit) {
    val context = LocalContext.current
    Surface(color = LocalPalette.current.surface, shape = MaterialTheme.shapes.medium) {
        Row(Modifier.fillMaxWidth().heightIn(min = 72.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).clickable(onClickLabel = stringResource(R.string.edit), role = Role.Button) { onEdit(e) }.padding(16.dp, 12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                if (e.time.isNotBlank()) Text(e.time, style = MaterialTheme.typography.titleLarge, color = LocalPalette.current.accent)
                Text(e.title(isArabic()), style = MaterialTheme.typography.titleMedium, textDecoration = if (e.done) TextDecoration.LineThrough else null)
                if (e.text.isNotBlank()) Muted(e.text)
                if (e.place.isNotBlank()) Text(
                    e.place, Modifier.clickable(onClickLabel = stringResource(R.string.open_map), role = Role.Button) { context.map(e.place) }.heightIn(min = 40.dp).padding(vertical = 8.dp),
                    style = MaterialTheme.typography.bodyMedium, color = LocalPalette.current.accent, textDecoration = TextDecoration.Underline,
                )
            }
            val label = stringResource(R.string.mark_done, e.title(isArabic()))
            Checkbox(e.done, { onSave(e.copy(done = it)) }, Modifier.padding(end = 8.dp).semantics { contentDescription = label })
        }
    }
}

// --- Listen ---

@Composable
fun ListsScreen(entries: List<TripEntry>, onOpen: (String) -> Unit, onAdd: () -> Unit) {
    Screen(stringResource(R.string.lists), onAdd = onAdd, addLabel = R.string.list_new) {
        items(entries.of(EntryKind.LIST), key = { it.id }) { l -> ListRow(l, entries, entries.itemsOf(l.id).count { !it.done }, onOpen) }
    }
}

@Composable
private fun ListRow(l: TripEntry, entries: List<TripEntry>, open: Int, onOpen: (String) -> Unit) {
    val total = entries.itemsOf(l.id).size
    val c = LocalPalette.current
    Card({ onOpen(l.id) }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(l.title(isArabic()), style = MaterialTheme.typography.titleMedium)
                Muted(if (total > 0 && open == 0) stringResource(R.string.list_done) else stringResource(R.string.list_progress, total - open, total))
                if (total > 0) LinearProgressIndicator({ (total - open) / total.toFloat() }, Modifier.fillMaxWidth(), color = c.accent, trackColor = c.surface2, drawStopIndicator = {})
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = c.muted)
        }
    }
}

@Composable
fun ListScreen(list: TripEntry, entries: List<TripEntry>, onBack: () -> Unit, onSave: (TripEntry) -> Unit, onEdit: (TripEntry) -> Unit) {
    val items = entries.itemsOf(list.id)
    var text by rememberSaveable { mutableStateOf("") }
    var askReset by remember { mutableStateOf(false) }
    val add = { if (text.isNotBlank()) { onSave(newEntry(EntryKind.ITEM, entries, list.id, text)); text = "" } }
    Screen(list.title(isArabic()), onBack) {
        item(key = "new") {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    text, { text = it }, Modifier.weight(1f), singleLine = true, label = { Text(stringResource(R.string.item_new)) },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done), keyboardActions = KeyboardActions { add() },
                )
                IconButton(add, enabled = text.isNotBlank()) { Icon(Icons.Default.Add, stringResource(R.string.add)) }
            }
        }
        items(items, key = { it.id }) { e ->
            Surface(color = LocalPalette.current.surface, shape = MaterialTheme.shapes.medium) {
                Row(Modifier.fillMaxWidth().heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
                    Row(
                        Modifier.weight(1f).toggleable(e.done, role = Role.Checkbox) { onSave(e.copy(done = it)) }.padding(14.dp, 10.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Checkbox(e.done, null)
                        Text(
                            e.title(isArabic()), style = MaterialTheme.typography.bodyLarge, textDecoration = if (e.done) TextDecoration.LineThrough else null,
                            color = if (e.done) LocalPalette.current.muted else LocalPalette.current.ink,
                        )
                    }
                    IconButton({ onEdit(e) }) { Icon(Icons.Default.Edit, stringResource(R.string.edit_item, e.title(isArabic())), tint = LocalPalette.current.muted) }
                }
            }
        }
        item(key = "actions") {
            Column {
                if (items.any { it.done }) TextButton({ askReset = true }, Modifier.touch()) { Text(stringResource(R.string.list_reset)) }
                TextButton({ onEdit(list) }, Modifier.touch()) { Text(stringResource(R.string.list_edit)) }
            }
        }
    }
    if (askReset) AlertDialog(
        onDismissRequest = { askReset = false }, title = { Text(stringResource(R.string.list_reset_ask)) },
        confirmButton = { TextButton({ askReset = false; items.filter { it.done }.forEach { onSave(it.copy(done = false)) } }) { Text(stringResource(R.string.list_reset)) } },
        dismissButton = { TextButton({ askReset = false }) { Text(stringResource(R.string.cancel)) } },
    )
}

// --- Mehr und Notizen ---

@Composable
fun MoreScreen(onNotes: () -> Unit, onEmergency: () -> Unit, onGuide: () -> Unit, onSettings: () -> Unit) = Screen(stringResource(R.string.more)) {
    item(key = "guide") { GuideCard(onGuide) }
    listOf(R.string.notes to onNotes, R.string.emergency to onEmergency, R.string.settings to onSettings).forEach { (label, go) ->
        item(key = label) { Card(go) { Text(stringResource(label), style = MaterialTheme.typography.titleMedium) } }
    }
}

@Composable
fun NotesScreen(entries: List<TripEntry>, onBack: () -> Unit, onEdit: (TripEntry) -> Unit, onAdd: () -> Unit) {
    val notes = entries.of(EntryKind.NOTE).sortedByDescending { it.updatedAt }
    Screen(stringResource(R.string.notes), onBack, onAdd) {
        if (notes.isEmpty()) item(key = "empty") { Muted(stringResource(R.string.notes_empty), Modifier.padding(top = 12.dp)) }
        items(notes, key = { it.id }) { n ->
            Card({ onEdit(n) }) {
                Text(n.title(isArabic()), style = MaterialTheme.typography.titleMedium)
                if (n.text.isNotBlank()) Text(n.text, style = MaterialTheme.typography.bodyMedium, maxLines = 6, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

// --- Notfall ---

private class Number(val phone: String, @param:StringRes val label: Int)

/** 911 fuer Mekka und Medina: Saudi Press Agency, 02.12.2026. Uebrige Nummern: Zain KSA und hajinformation.com, abgerufen 24.12.2026. */
private val numbers = listOf(
    Number("911", R.string.sos_911), Number("997", R.string.sos_997), Number("998", R.string.sos_998), Number("999", R.string.sos_999), Number("937", R.string.sos_937),
)

/** Gesperrt ([onEdit] = null) sieht man nur die Rufnummern und die ausdruecklich freigegebenen Karten. */
@Composable
fun EmergencyScreen(contacts: List<TripEntry>, onBack: () -> Unit, onEdit: ((TripEntry) -> Unit)? = null, onAdd: (() -> Unit)? = null) {
    val context = LocalContext.current
    var big by rememberSaveable { mutableStateOf<String?>(null) }
    contacts.firstOrNull { it.id == big }?.let { BigCard(it) { big = null }; return }
    Screen(stringResource(R.string.emergency), onBack, onAdd, R.string.contact_add) {
        items(numbers, key = { it.phone }) { n ->
            Surface(color = LocalPalette.current.surface, shape = MaterialTheme.shapes.medium) {
                Row(
                    Modifier.fillMaxWidth().clickable(role = Role.Button) { context.dial(n.phone) }.heightIn(min = 64.dp).padding(16.dp, 10.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Text(n.phone, Modifier.widthIn(min = 60.dp), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text(stringResource(n.label), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                    Icon(Icons.Default.Call, stringResource(R.string.call), tint = LocalPalette.current.accent)
                }
            }
        }
        item(key = "note") { Muted(stringResource(R.string.sos_note)) }
        item(key = "cards") { Section(stringResource(R.string.contacts)) }
        if (contacts.isEmpty()) item(key = "none") { Muted(stringResource(if (onEdit == null) R.string.contacts_none_locked else R.string.contacts_empty)) }
        items(contacts, key = { it.id }) { e ->
            Card {
                Text(e.title(isArabic()), style = MaterialTheme.typography.titleMedium)
                if (e.text.isNotBlank()) Text(e.text, style = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Content))
                if (onEdit != null) Muted(stringResource(if (e.public) R.string.contact_public_on else R.string.contact_public_off))
                if (e.text.isNotBlank()) OutlinedButton({ big = e.id }, Modifier.fillMaxWidth().touch()) { Text(stringResource(R.string.show_big)) }
                if (e.phone.isNotBlank()) OutlinedButton({ context.dial(e.phone) }, Modifier.fillMaxWidth().touch()) { Text(stringResource(R.string.call_number, e.phone)) }
                if (onEdit != null) TextButton({ onEdit(e) }, Modifier.touch()) { Text(stringResource(R.string.edit)) }
            }
        }
    }
}

/** Zum Hinhalten, etwa fuer den Taxifahrer: schwarz auf weiss und so gross wie moeglich. */
@Composable
private fun BigCard(e: TripEntry, onClose: () -> Unit) {
    BackHandler(onBack = onClose)
    Column(Modifier.fillMaxSize().background(Color.White).safeDrawingPadding().padding(22.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), Arrangement.spacedBy(20.dp, Alignment.CenterVertically)) {
            Text(e.title(isArabic()), Modifier.fillMaxWidth(), color = Color.Black, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
            Text(e.text, Modifier.fillMaxWidth(), color = Color.Black, style = TextStyle(fontSize = 38.sp, lineHeight = 54.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, textDirection = TextDirection.Content))
        }
        Button(onClose, Modifier.fillMaxWidth().touch(), colors = ButtonDefaults.buttonColors(Color(0xFF111111), Color.White)) { Text(stringResource(R.string.done)) }
    }
}

// --- Bearbeiten ---

@Composable
fun EntryEditScreen(initial: TripEntry, isNew: Boolean, onSave: (TripEntry) -> Unit, onCancel: () -> Unit, onDelete: () -> Unit) {
    val arabic = isArabic()
    val context = LocalContext.current
    val shownTitle = initial.title(arabic)
    var title by rememberSaveable(initial.id) { mutableStateOf(shownTitle) }
    var text by rememberSaveable(initial.id) { mutableStateOf(initial.text) }
    var date by rememberSaveable(initial.id) { mutableStateOf(initial.date) }
    var time by rememberSaveable(initial.id) { mutableStateOf(initial.time) }
    var place by rememberSaveable(initial.id) { mutableStateOf(initial.place) }
    var phone by rememberSaveable(initial.id) { mutableStateOf(initial.phone) }
    var public by rememberSaveable(initial.id) { mutableStateOf(initial.public) }
    var askDelete by remember { mutableStateOf(false) }
    val kind = initial.kind
    Column(
        Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        val headline = when (kind) {
            EntryKind.PLAN -> R.string.kind_plan; EntryKind.LIST -> R.string.kind_list; EntryKind.ITEM -> R.string.kind_item
            EntryKind.NOTE -> R.string.kind_note; EntryKind.CONTACT -> R.string.kind_contact
        }
        Text(stringResource(headline), Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineLarge)
        OutlinedTextField(title, { title = it }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.field_title)) }, singleLine = kind != EntryKind.ITEM)
        if (kind == EntryKind.PLAN) {
            val d = Plan.date(initial.copy(date = date)); val t = Plan.time(initial.copy(time = time))
            Picker(stringResource(R.string.field_date), d?.label(), { date = "" }) {
                val s = d ?: LocalDate.now()
                DatePickerDialog(context, { _, y, m, day -> date = LocalDate.of(y, m + 1, day).toString() }, s.year, s.monthValue - 1, s.dayOfMonth).show()
            }
            Picker(stringResource(R.string.field_time), t?.toString(), { time = "" }) {
                val s = t ?: LocalTime.of(9, 0)
                TimePickerDialog(context, { _, h, m -> time = LocalTime.of(h, m).toString() }, s.hour, s.minute, true).show()
            }
            OutlinedTextField(place, { place = it }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.field_place)) })
        }
        if (kind != EntryKind.LIST && kind != EntryKind.ITEM) OutlinedTextField(
            text, { text = it }, Modifier.fillMaxWidth(), minLines = if (kind == EntryKind.NOTE) 6 else 3,
            label = { Text(stringResource(if (kind == EntryKind.CONTACT) R.string.field_address else R.string.field_note)) },
        )
        if (kind == EntryKind.CONTACT) {
            OutlinedTextField(
                phone, { phone = it }, Modifier.fillMaxWidth(), singleLine = true, label = { Text(stringResource(R.string.field_phone)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            )
            Row(
                Modifier.fillMaxWidth().toggleable(public, role = Role.Switch) { public = it }.touch(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.contact_public), style = MaterialTheme.typography.titleMedium)
                    Muted(stringResource(R.string.contact_public_body))
                }
                Switch(public, null)
            }
        }
        Button(
            {
                // Eine unveraenderte Vorlage bleibt eine Vorlage und folgt weiter der Sprache.
                val t = if (title.trim() == shownTitle) initial.title else title
                onSave(initial.copy(title = t, text = text, date = date, time = time, place = place, phone = phone, public = public))
            },
            Modifier.fillMaxWidth().touch(), enabled = title.isNotBlank(),
        ) { Text(stringResource(R.string.save)) }
        TextButton(onCancel, Modifier.fillMaxWidth().touch()) { Text(stringResource(R.string.cancel)) }
        if (!isNew) TextButton({ askDelete = true }, Modifier.fillMaxWidth().touch()) { Text(stringResource(R.string.delete), color = LocalPalette.current.warn) }
    }
    if (askDelete) AlertDialog(
        onDismissRequest = { askDelete = false }, title = { Text(stringResource(R.string.delete_title, shownTitle)) },
        text = if (kind == EntryKind.LIST) { { Text(stringResource(R.string.delete_list_body)) } } else null,
        confirmButton = { TextButton({ askDelete = false; onDelete() }) { Text(stringResource(R.string.delete)) } },
        dismissButton = { TextButton({ askDelete = false }) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
private fun Picker(label: String, value: String?, onClear: () -> Unit, onPick: () -> Unit) = Row(verticalAlignment = Alignment.CenterVertically) {
    OutlinedButton(onPick, Modifier.weight(1f).touch(), shape = MaterialTheme.shapes.small) { Text("$label: ${value ?: stringResource(R.string.open_value)}") }
    if (value != null) TextButton(onClear) { Text(stringResource(R.string.remove)) }
}
