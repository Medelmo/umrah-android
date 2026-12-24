package de.elmouddene.umrah.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import de.elmouddene.umrah.R
import de.elmouddene.umrah.core.DocCategory
import de.elmouddene.umrah.core.DocumentEntry
import de.elmouddene.umrah.core.DocumentSearch
import de.elmouddene.umrah.core.Secrets

@get:StringRes
val DocCategory.label: Int
    get() = when (this) {
        DocCategory.IDENTITY -> R.string.cat_identity
        DocCategory.TRAVEL -> R.string.cat_travel
        DocCategory.STAY -> R.string.cat_stay
        DocCategory.HEALTH -> R.string.cat_health
        DocCategory.INSURANCE -> R.string.cat_insurance
        DocCategory.OTHER -> R.string.cat_other
    }

fun List<DocumentEntry>.persons() = map { it.person }.filter { it.isNotBlank() }.distinct().sorted()

@Composable
fun DocumentsScreen(
    documents: List<DocumentEntry>, onShow: (DocumentEntry) -> Unit, onEdit: (DocumentEntry) -> Unit, onPin: (DocumentEntry) -> Unit,
    onPickFiles: () -> Unit, onTakePhoto: () -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf<DocCategory?>(null) }
    var person by rememberSaveable { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val persons = documents.persons()
    val activePerson = person?.takeIf { it in persons }
    val shown = remember(documents, query, category, activePerson, context) {
        DocumentSearch.filter(documents, query, activePerson, category) { context.getString(it.category.label) }
    }

    Screen(stringResource(R.string.documents), fab = if (documents.isEmpty()) null else { m -> AddButton(onPickFiles, onTakePhoto, m) }) {
        if (documents.isEmpty()) {
            item(key = "empty") { EmptyState(onPickFiles, onTakePhoto) }
            return@Screen
        }
        item(key = "search") {
            OutlinedTextField(
                query, { query = it }, Modifier.side().fillMaxWidth(), singleLine = true, shape = CircleShape,
                placeholder = { Text(stringResource(R.string.search_hint)) },
                leadingIcon = { Ico(R.drawable.ph_magnifying_glass, size = 22.dp) },
                trailingIcon = if (query.isEmpty()) null else {
                    { IconButton({ query = "" }) { Ico(R.drawable.ph_x, stringResource(R.string.clear_search), size = 20.dp) } }
                },
            )
        }
        item(key = "filters") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val used = documents.map { it.category }.distinct().sorted()
                if (persons.size > 1) ChipRow(18.dp) {
                    Chip(stringResource(R.string.all), activePerson == null) { person = null }
                    persons.forEach { p -> Chip(p, activePerson == p) { person = if (activePerson == p) null else p } }
                }
                if (used.size > 1) ChipRow(18.dp) { used.forEach { c -> Chip(stringResource(c.label), category == c) { category = if (category == c) null else c } } }
            }
        }
        if (shown.isEmpty()) item(key = "none") {
            Column(Modifier.side(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Muted(stringResource(R.string.nothing_found))
                TextButton({ query = ""; category = null; person = null }, Modifier.touch()) { Text(stringResource(R.string.show_all)) }
            }
        }
        items(shown, key = { it.id }) { DocumentRow(it, onShow, onEdit, onPin) }
    }
}

@Composable
private fun DocumentRow(doc: DocumentEntry, onShow: (DocumentEntry) -> Unit, onEdit: (DocumentEntry) -> Unit, onPin: (DocumentEntry) -> Unit) {
    val c = LocalPalette.current
    var menu by remember { mutableStateOf(false) }
    val reveal = LocalReveal.current
    val hidden = Secrets.note(doc)
    val open = "doc/${doc.id}" in reveal
    Surface(Modifier.side(), color = c.surface, shape = MaterialTheme.shapes.medium) {
        Row(
            Modifier.fillMaxWidth().clickable(onClickLabel = stringResource(R.string.show), role = Role.Button) { onShow(doc) }
                .heightIn(min = 76.dp).padding(start = 14.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Badge(doc.category.icon)
            Column(Modifier.weight(1f)) {
                Text(doc.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(
                    listOf(doc.person, stringResource(doc.category.label)).filter { it.isNotBlank() }.joinToString(", "),
                    style = MaterialTheme.typography.bodyMedium, color = c.muted,
                )
                if (doc.note.isNotBlank()) Text(if (open) doc.note else hidden, style = MaterialTheme.typography.bodySmall, color = c.muted, maxLines = if (open) 8 else 2, overflow = TextOverflow.Ellipsis)
            }
            if (hidden != doc.note) EyeButton(open, doc.title) { reveal.toggle("doc/${doc.id}") }
            if (doc.pinned) Ico(R.drawable.ph_push_pin, stringResource(R.string.pinned), size = 20.dp, tint = c.highlight)
            Box {
                IconButton({ menu = true }, Modifier.size(48.dp)) { Ico(R.drawable.ph_dots_three_vertical, stringResource(R.string.more_for, doc.title), tint = c.muted) }
                DropdownMenu(menu, { menu = false }) {
                    DropdownMenuItem(
                        { Text(stringResource(if (doc.pinned) R.string.unpin else R.string.pin)) }, { menu = false; onPin(doc) },
                        leadingIcon = { Ico(R.drawable.ph_push_pin) },
                    )
                    DropdownMenuItem({ Text(stringResource(R.string.edit)) }, { menu = false; onEdit(doc) }, leadingIcon = { Ico(R.drawable.ph_pencil_simple) })
                }
            }
        }
    }
}

@Composable
private fun EmptyState(onPickFiles: () -> Unit, onTakePhoto: () -> Unit) = Card(Modifier.side(), pad = PaddingValues(18.dp)) {
    Badge(R.drawable.ph_files, Modifier.padding(bottom = 6.dp), 56.dp)
    Text(stringResource(R.string.empty_title), style = MaterialTheme.typography.titleLarge)
    Muted(stringResource(R.string.empty_body))
    Button(onPickFiles, Modifier.fillMaxWidth().padding(top = 10.dp).touch()) { Text(stringResource(R.string.pick_file)) }
    TextButton(onTakePhoto, Modifier.fillMaxWidth().touch()) { Text(stringResource(R.string.take_photo)) }
}

@Composable
private fun AddButton(onPickFiles: () -> Unit, onTakePhoto: () -> Unit, modifier: Modifier) {
    var menu by remember { mutableStateOf(false) }
    Box(modifier) {
        Fab(stringResource(R.string.add), Modifier) { menu = true }
        DropdownMenu(menu, { menu = false }) {
            DropdownMenuItem({ Text(stringResource(R.string.pick_file)) }, { menu = false; onPickFiles() }, leadingIcon = { Ico(R.drawable.ph_file_plus) })
            DropdownMenuItem({ Text(stringResource(R.string.take_photo)) }, { menu = false; onTakePhoto() }, leadingIcon = { Ico(R.drawable.ph_camera) })
        }
    }
}

@Composable
fun ChipRow(side: Dp = 0.dp, content: @Composable () -> Unit) =
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = side), horizontalArrangement = Arrangement.spacedBy(8.dp)) { content() }

@Composable
fun Chip(text: String, selected: Boolean, onClick: () -> Unit) =
    FilterChip(selected, onClick, { Text(text, style = MaterialTheme.typography.labelLarge) }, Modifier.heightIn(min = 48.dp), shape = CircleShape,
        colors = FilterChipDefaults.filterChipColors(containerColor = LocalPalette.current.surface, labelColor = LocalPalette.current.ink, selectedContainerColor = LocalPalette.current.accent, selectedLabelColor = LocalPalette.current.onAccent),
        border = null)

data class EditValues(val title: String = "", val person: String = "", val category: DocCategory = DocCategory.OTHER, val note: String = "")

@Composable
fun EditScreen(
    heading: String, initial: EditValues, persons: List<String>, onSave: (EditValues) -> Unit, onCancel: () -> Unit, onDelete: (() -> Unit)? = null,
    /** Weitere wartende Dateien. Sie lassen sich mit ihren Vorschlaegen auf einmal uebernehmen. */
    waiting: Int = 0, onSaveAll: ((EditValues) -> Unit)? = null,
) {
    var title by rememberSaveable(initial.title) { mutableStateOf(initial.title) }
    var person by rememberSaveable(initial.person) { mutableStateOf(initial.person) }
    var category by rememberSaveable(initial.category) { mutableStateOf(initial.category) }
    var note by rememberSaveable(initial.note) { mutableStateOf(initial.note) }
    var askDelete by remember { mutableStateOf(false) }
    Column(
        Modifier.fillMaxSize().background(LocalPalette.current.bg).safeDrawingPadding().verticalScroll(rememberScrollState()).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(heading, Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineMedium)
        OutlinedTextField(title, { title = it }, Modifier.fillMaxWidth(), singleLine = true, label = { Text(stringResource(R.string.field_title)) })
        Text(stringResource(R.string.field_category), style = MaterialTheme.typography.titleMedium)
        ChipRow { DocCategory.entries.forEach { c -> Chip(stringResource(c.label), category == c) { category = c } } }
        OutlinedTextField(person, { person = it }, Modifier.fillMaxWidth(), singleLine = true, label = { Text(stringResource(R.string.field_person)) })
        if (persons.isNotEmpty()) ChipRow { persons.forEach { p -> Chip(p, person == p) { person = p } } }
        OutlinedTextField(note, { note = it }, Modifier.fillMaxWidth(), minLines = 2, label = { Text(stringResource(R.string.field_note)) })
        Button({ onSave(EditValues(title, person, category, note)) }, Modifier.fillMaxWidth().touch(), enabled = title.isNotBlank()) {
            Text(stringResource(R.string.save))
        }
        if (waiting > 0 && onSaveAll != null) OutlinedButton({ onSaveAll(EditValues(title, person, category, note)) }, Modifier.fillMaxWidth().touch(), enabled = title.isNotBlank()) {
            Text(stringResource(R.string.save_all, waiting + 1))
        }
        TextButton(onCancel, Modifier.fillMaxWidth().touch()) { Text(stringResource(R.string.cancel)) }
        if (onDelete != null) TextButton({ askDelete = true }, Modifier.fillMaxWidth().touch()) {
            Text(stringResource(R.string.delete), color = LocalPalette.current.warn)
        }
    }
    if (askDelete && onDelete != null) AlertDialog(
        onDismissRequest = { askDelete = false },
        title = { Text(stringResource(R.string.delete_title, initial.title)) },
        text = { Text(stringResource(R.string.delete_body)) },
        confirmButton = { TextButton({ askDelete = false; onDelete() }) { Text(stringResource(R.string.delete)) } },
        dismissButton = { TextButton({ askDelete = false }) { Text(stringResource(R.string.cancel)) } },
    )
}
