package de.elmouddene.umrah.ui

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.pluralStringResource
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
import de.elmouddene.umrah.R
import de.elmouddene.umrah.core.City
import de.elmouddene.umrah.core.DocumentEntry
import de.elmouddene.umrah.core.EntryKind
import de.elmouddene.umrah.core.EntryType
import de.elmouddene.umrah.core.InfoField
import de.elmouddene.umrah.core.Plan
import de.elmouddene.umrah.core.TripCodec
import de.elmouddene.umrah.core.Secrets
import de.elmouddene.umrah.core.TripEntry
import de.elmouddene.umrah.core.itemsOf
import de.elmouddene.umrah.core.of
import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.ChronoUnit
import java.util.UUID

fun newEntry(kind: EntryKind, all: List<TripEntry>, parent: String = "", title: String = "") =
    TripEntry(UUID.randomUUID().toString(), kind, parent = parent, title = title, rank = (all.filter { it.kind == kind && it.parent == parent }.maxOfOrNull { it.rank } ?: -1) + 1)

// --- Reise ---

@Composable
fun PlanScreen(entries: List<TripEntry>, today: LocalDate, onOpen: (TripEntry) -> Unit, onSave: (TripEntry) -> Unit, onAdd: () -> Unit) {
    val days = Plan.byDay(entries)
    Screen(stringResource(R.string.plan), onAdd = onAdd, gap = 0.dp) {
        if (days.isEmpty()) item(key = "empty") { Muted(stringResource(R.string.plan_empty), Modifier.side()) }
        days.forEach { (day, list) ->
            item(key = "day$day") {
                Row(Modifier.side().padding(top = 10.dp, bottom = 12.dp, start = 4.dp).semantics(mergeDescendants = true) { heading() }, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(day?.short() ?: stringResource(R.string.no_date), style = MaterialTheme.typography.titleLarge)
                    if (day == today) Text(
                        stringResource(R.string.today), Modifier.background(LocalPalette.current.accent, MaterialTheme.shapes.small).padding(10.dp, 3.dp),
                        color = LocalPalette.current.onAccent, style = MaterialTheme.typography.labelMedium,
                    )
                }
            }
            items(list, key = { it.id }) { Stop(it, last = it.id == days.last().second.last().id, onOpen, onSave) }
        }
        if (days.isNotEmpty()) item(key = "local") { Muted(stringResource(R.string.local_time_note), Modifier.side().padding(top = 8.dp)) }
    }
}

/** Station auf der Reiselinie. Das Symbol links hakt ab, die Karte oeffnet alle Angaben. */
@Composable
private fun Stop(e: TripEntry, last: Boolean, onOpen: (TripEntry) -> Unit, onSave: (TripEntry) -> Unit) {
    val c = LocalPalette.current
    val title = e.title(isArabic())
    val label = stringResource(R.string.mark_done, title)
    Row(Modifier.side().fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.width(48.dp).fillMaxHeight()) {
            if (!last) Box(Modifier.align(Alignment.TopCenter).padding(top = 24.dp).width(3.dp).fillMaxHeight().background(c.surface2))
            Box(
                Modifier.size(48.dp).toggleable(e.done, role = Role.Checkbox) { onSave(e.copy(done = it)) }.semantics { contentDescription = label }, contentAlignment = Alignment.Center,
            ) { if (e.done) Tick(true, size = 44.dp) else Badge(EntryType.of(e).icon) }
        }
        Card(Modifier.weight(1f).padding(bottom = 12.dp), { onOpen(e) }, PaddingValues(16.dp, 12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, color = if (e.done) c.muted else c.ink)
                if (e.time.isNotBlank()) Text(e.time, style = MaterialTheme.typography.titleMedium, color = c.highlight)
            }
            if (e.from.isNotBlank() && e.to.isNotBlank()) Muted(
                stringResource(R.string.from_to, e.from, e.to) + if (e.endTime.isNotBlank()) ", " + stringResource(R.string.arrival, e.endTime) else "",
            )
            nights(e)?.let { Muted(it) }
            if (e.text.isNotBlank() && !Secrets.inText(e)) Text(e.text, style = MaterialTheme.typography.bodyMedium, color = c.muted, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (e.fields.any { it.open }) OpenMark()
        }
    }
}

@Composable
private fun nights(e: TripEntry): String? {
    val a = Plan.date(e); val b = runCatching { LocalDate.parse(e.endDate) }.getOrNull()
    val n = if (a == null || b == null) 0 else ChronoUnit.DAYS.between(a, b).toInt()
    return if (n <= 0 || EntryType.of(e) != EntryType.HOTEL) null else pluralStringResource(R.plurals.nights_until, n, n, b!!.short())
}

// --- Alle Angaben zu einem Eintrag ---

@Composable
fun DetailScreen(e: TripEntry, documents: List<DocumentEntry>, onBack: () -> Unit, onEdit: () -> Unit, onShow: (DocumentEntry) -> Unit, onSave: (TripEntry) -> Unit) {
    val context = LocalContext.current
    val docs = e.docs.mapNotNull { id -> documents.firstOrNull { it.id == id } }
    Screen(e.title(isArabic()), onBack) {
        if (e.kind == EntryKind.PLAN) item(key = "top") {
            Card(Modifier.side(), pad = PaddingValues(18.dp, 16.dp)) {
                val d = Plan.date(e)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Badge(EntryType.of(e).icon, size = 52.dp)
                    Column(Modifier.weight(1f)) {
                        Text(d?.label() ?: stringResource(R.string.no_date), style = MaterialTheme.typography.titleMedium)
                        val time = listOfNotNull(e.time.ifBlank { null }, e.endTime.ifBlank { null }?.let { stringResource(R.string.arrival, it) }.takeIf { e.to.isNotBlank() }).joinToString(", ")
                        if (time.isNotBlank()) Muted(time)
                        nights(e)?.let { Muted(it) }
                    }
                }
                if (e.from.isNotBlank() && e.to.isNotBlank()) Text(stringResource(R.string.from_to, e.from, e.to), Modifier.padding(top = 8.dp), style = MaterialTheme.typography.titleLarge)
            }
        }
        items(docs, key = { it.id }) { d ->
            Button({ onShow(d) }, Modifier.side().fillMaxWidth().heightIn(min = 56.dp)) {
                Ico(d.category.icon); Text(listOf(d.title, d.person).filter { it.isNotBlank() }.joinToString(", "), Modifier.padding(start = 10.dp), maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
        if (e.text.isNotBlank() && !textInFields(e)) item(key = "text") { Card(Modifier.side()) { SecretText(e) { Text(e.text, style = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Content)) } } }
        val rows = listOfNotNull(
            e.place.ifBlank { null }?.let { InfoField(stringOf(R.string.field_place, context), it, icon = "map") }, e.phone.ifBlank { null }?.let { InfoField(stringOf(R.string.field_phone, context), it, icon = "phone") },
        ) + e.fields
        if (rows.isNotEmpty()) item(key = "fields") { Fields(e, rows, Modifier.side()) }
        item(key = "actions") {
            Row(Modifier.side().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onEdit, Modifier.weight(1f).touch()) { Ico(R.drawable.ph_pencil_simple, size = 20.dp); Text(stringResource(R.string.edit), Modifier.padding(start = 8.dp)) }
                if (e.kind == EntryKind.PLAN) OutlinedButton({ onSave(e.copy(done = !e.done)) }, Modifier.weight(1f).touch()) { Text(stringResource(if (e.done) R.string.reopen else R.string.done)) }
            }
        }
    }
}

private fun stringOf(@StringRes id: Int, context: android.content.Context) = context.getString(id)

// --- Listen ---

@Composable
fun ListsScreen(entries: List<TripEntry>, onOpen: (String) -> Unit, onAdd: () -> Unit) {
    Screen(stringResource(R.string.lists), onAdd = onAdd, addLabel = R.string.list_new) {
        items(entries.of(EntryKind.LIST), key = { it.id }) { l -> ListCard(l, entries.itemsOf(l.id), Modifier.side()) { onOpen(l.id) } }
    }
}

@Composable
fun ListScreen(list: TripEntry, entries: List<TripEntry>, onBack: () -> Unit, onSave: (TripEntry) -> Unit, onEdit: (TripEntry) -> Unit) {
    val items = entries.itemsOf(list.id)
    val c = LocalPalette.current
    val haptic = LocalHapticFeedback.current
    var text by rememberSaveable { mutableStateOf("") }
    var askReset by remember { mutableStateOf(false) }
    val add = { if (text.isNotBlank()) { onSave(newEntry(EntryKind.ITEM, entries, list.id, text)); text = "" } }
    Screen(list.title(isArabic()), onBack) {
        item(key = "sum") {
            Row(Modifier.side(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                val done = items.count { it.done }
                Ring(done, items.size, size = 56.dp)
                Text(if (items.isNotEmpty() && done == items.size) stringResource(R.string.list_done) else stringResource(R.string.list_progress, done, items.size), style = MaterialTheme.typography.titleMedium)
            }
        }
        item(key = "new") {
            Row(Modifier.side(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    text, { text = it }, Modifier.weight(1f), singleLine = true, label = { Text(stringResource(R.string.item_new)) },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done), keyboardActions = KeyboardActions { add() }, shape = MaterialTheme.shapes.small,
                )
                IconButton(add, Modifier.size(52.dp), enabled = text.isNotBlank()) { Ico(R.drawable.ph_plus, stringResource(R.string.add)) }
            }
        }
        if (items.isNotEmpty()) item(key = "items") {
            Group(Modifier.side(), items.map { e -> {
                Row(Modifier.fillMaxWidth().heightIn(min = 60.dp), verticalAlignment = Alignment.CenterVertically) {
                    Row(
                        Modifier.weight(1f).toggleable(e.done, role = Role.Checkbox) { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); onSave(e.copy(done = it)) }
                            .heightIn(min = 60.dp).padding(start = 16.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Tick(e.done)
                        Text(e.title(isArabic()), style = MaterialTheme.typography.bodyLarge, textDecoration = if (e.done) TextDecoration.LineThrough else null, color = if (e.done) c.muted else c.ink)
                    }
                    IconButton({ onEdit(e) }, Modifier.size(48.dp)) { Ico(R.drawable.ph_pencil_simple, stringResource(R.string.edit_item, e.title(isArabic())), size = 20.dp, tint = c.muted) }
                }
            } })
        }
        item(key = "actions") {
            Column(Modifier.side()) {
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

// --- Notizen ---

@Composable
fun NotesScreen(entries: List<TripEntry>, onBack: () -> Unit, onEdit: (TripEntry) -> Unit, onAdd: () -> Unit) {
    val notes = entries.of(EntryKind.NOTE).sortedByDescending { it.updatedAt }
    Screen(stringResource(R.string.notes), onBack, onAdd) {
        if (notes.isEmpty()) item(key = "empty") { Muted(stringResource(R.string.notes_empty), Modifier.side()) }
        items(notes, key = { it.id }) { n ->
            Card(Modifier.side(), { onEdit(n) }) {
                Text(n.title(isArabic()), style = MaterialTheme.typography.titleMedium)
                if (n.text.isNotBlank()) SecretText(n) { Text(n.text, style = MaterialTheme.typography.bodyMedium, maxLines = 6, overflow = TextOverflow.Ellipsis) }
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
        item(key = "main") {
            Surface({ context.dial(numbers[0].phone) }, Modifier.side(), color = LocalPalette.current.warn, contentColor = LocalPalette.current.bg, shape = MaterialTheme.shapes.medium) {
                Row(Modifier.fillMaxWidth().padding(20.dp, 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text(numbers[0].phone, style = MaterialTheme.typography.displayMedium)
                    Text(stringResource(numbers[0].label), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                    Ico(R.drawable.ph_phone, stringResource(R.string.call), size = 32.dp)
                }
            }
        }
        item(key = "numbers") {
            Group(Modifier.side(), numbers.drop(1).map { n -> {
                Row(
                    Modifier.fillMaxWidth().clickable(role = Role.Button) { context.dial(n.phone) }.heightIn(min = 60.dp).padding(16.dp, 8.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Text(n.phone, Modifier.widthIn(min = 54.dp), style = MaterialTheme.typography.headlineSmall)
                    Text(stringResource(n.label), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                    Ico(R.drawable.ph_phone, stringResource(R.string.call), tint = LocalPalette.current.highlight)
                }
            } })
        }
        item(key = "note") { Muted(stringResource(R.string.sos_note), Modifier.side().padding(start = 4.dp)) }
        item(key = "cards") { Section(stringResource(R.string.contacts), Modifier.side()) }
        if (contacts.isEmpty()) item(key = "none") { Muted(stringResource(if (onEdit == null) R.string.contacts_none_locked else R.string.contacts_empty), Modifier.side().padding(start = 4.dp)) }
        items(contacts, key = { it.id }) { e ->
            Card(Modifier.side()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(e.title(isArabic()), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                    if (onEdit != null) IconButton({ onEdit(e) }, Modifier.size(48.dp)) { Ico(R.drawable.ph_pencil_simple, stringResource(R.string.edit_item, e.title(isArabic())), size = 20.dp, tint = LocalPalette.current.muted) }
                }
                // Gesperrt sind nur freigegebene Karten da. Die sollen Helfer sofort lesen koennen.
                val body = @Composable { Text(e.text, Modifier.fillMaxWidth(), style = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Content)) }
                if (e.text.isNotBlank()) if (onEdit == null) body() else SecretText(e, body)
                if (onEdit != null && e.public) Muted(stringResource(R.string.contact_public_on))
                if (e.text.isNotBlank()) OutlinedButton({ big = e.id }, Modifier.fillMaxWidth().touch()) { Text(stringResource(R.string.show_big)) }
                if (e.phone.isNotBlank()) OutlinedButton({ context.dial(e.phone) }, Modifier.fillMaxWidth().touch()) { Ico(R.drawable.ph_phone, size = 20.dp); Text(stringResource(R.string.call_number, e.phone.ltr()), Modifier.padding(start = 8.dp)) }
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
    // Weitere Angaben als ein Text, damit sie Drehen und Prozessende ueberstehen.
    var extra by rememberSaveable(initial.id) { mutableStateOf(TripCodec.encode(listOf(initial))) }
    val x = TripCodec.decode(extra).firstOrNull() ?: initial
    fun change(e: TripEntry) { extra = TripCodec.encode(listOf(e)) }
    var askDelete by remember { mutableStateOf(false) }
    val kind = initial.kind
    Column(
        Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        val headline = when (kind) {
            EntryKind.PLAN -> R.string.kind_plan; EntryKind.LIST -> R.string.kind_list; EntryKind.ITEM -> R.string.kind_item
            EntryKind.NOTE -> R.string.kind_note; EntryKind.CONTACT -> R.string.kind_contact
            EntryKind.PERSON -> R.string.kind_person; EntryKind.INFO -> R.string.kind_info
        }
        Text(stringResource(headline), Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineLarge)
        OutlinedTextField(title, { title = it }, Modifier.fillMaxWidth(), label = { Text(stringResource(if (kind == EntryKind.PERSON) R.string.field_name else R.string.field_title)) }, singleLine = kind != EntryKind.ITEM)
        if (kind == EntryKind.PLAN || kind == EntryKind.INFO) ChipRow {
            EntryType.entries.forEach { t -> Chip(stringResource(t.label), x.type == t.name) { change(x.copy(type = if (x.type == t.name) "" else t.name)) } }
        }
        if (kind == EntryKind.PLAN) {
            val d = Plan.date(initial.copy(date = date)); val t = Plan.time(initial.copy(time = time))
            val travel = x.type in setOf("FLIGHT", "TRAIN", "TAXI") || x.from.isNotBlank() || x.to.isNotBlank()
            Picker(stringResource(R.string.field_date), d?.label(), { date = "" }) { context.pickDate(d ?: LocalDate.now()) { date = it.toString() } }
            Picker(stringResource(R.string.field_time), t?.toString(), { time = "" }) { context.pickTime(t ?: LocalTime.of(9, 0)) { time = it.toString() } }
            if (travel) {
                OutlinedTextField(x.from, { change(x.copy(from = it)) }, Modifier.fillMaxWidth(), singleLine = true, label = { Text(stringResource(R.string.field_from)) })
                OutlinedTextField(x.to, { change(x.copy(to = it)) }, Modifier.fillMaxWidth(), singleLine = true, label = { Text(stringResource(R.string.field_to)) })
                Picker(stringResource(R.string.field_arrival), x.endTime.ifBlank { null }, { change(x.copy(endTime = "")) }) {
                    context.pickTime(runCatching { LocalTime.parse(x.endTime) }.getOrDefault(LocalTime.of(12, 0))) { change(x.copy(endTime = it.toString())) }
                }
            }
            if (x.type == "HOTEL") {
                val end = runCatching { LocalDate.parse(x.endDate) }.getOrNull()
                Picker(stringResource(R.string.field_until), end?.label(), { change(x.copy(endDate = "")) }) { context.pickDate(end ?: d ?: LocalDate.now()) { change(x.copy(endDate = it.toString())) } }
            }
            Text(stringResource(R.string.field_city), style = MaterialTheme.typography.titleMedium)
            ChipRow { City.entries.forEach { p -> Chip(p.label.get(arabic), x.city == p.name) { change(x.copy(city = if (x.city == p.name) "" else p.name)) } } }
            OutlinedTextField(place, { place = it }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.field_place)) })
        }
        if (kind != EntryKind.LIST && kind != EntryKind.ITEM) OutlinedTextField(
            text, { text = it }, Modifier.fillMaxWidth(), minLines = if (kind == EntryKind.NOTE) 6 else 3,
            label = { Text(stringResource(if (kind == EntryKind.CONTACT) R.string.field_address else R.string.field_note)) },
        )
        if (kind == EntryKind.PLAN || kind == EntryKind.PERSON || kind == EntryKind.INFO) FieldEditor(x.fields) { change(x.copy(fields = it)) }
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
                onSave(x.copy(title = t, text = text, date = date, time = time, place = place, phone = phone, public = public, fields = x.fields.filter { it.label.isNotBlank() || it.value.isNotBlank() }))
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

/** Beliebig viele eigene Angaben: Bezeichnung und Wert. */
@Composable
private fun FieldEditor(fields: List<InfoField>, onChange: (List<InfoField>) -> Unit) {
    fun set(i: Int, f: InfoField) = onChange(fields.mapIndexed { n, old -> if (n == i) f else old })
    Text(stringResource(R.string.more_fields), Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
    fields.forEachIndexed { i, f ->
        Card(pad = PaddingValues(14.dp, 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(f.label, { set(i, f.copy(label = it)) }, Modifier.weight(1f), singleLine = true, label = { Text(stringResource(R.string.field_label)) })
                IconButton({ onChange(fields.filterIndexed { n, _ -> n != i }) }, Modifier.size(48.dp)) { Ico(R.drawable.ph_trash, stringResource(R.string.remove_field, f.label), size = 22.dp, tint = LocalPalette.current.muted) }
            }
            // Wer einen Wert eintraegt, hat die offene Frage geklaert.
            OutlinedTextField(f.value, { set(i, f.copy(value = it, open = f.open && it.isBlank())) }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.field_value)) })
        }
    }
    OutlinedButton({ onChange(fields + InfoField("")) }, Modifier.fillMaxWidth().touch()) { Ico(R.drawable.ph_plus, size = 20.dp); Text(stringResource(R.string.add_field), Modifier.padding(start = 8.dp)) }
}
