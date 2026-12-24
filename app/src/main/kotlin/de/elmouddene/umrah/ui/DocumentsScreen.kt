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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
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
import androidx.compose.ui.unit.dp
import de.elmouddene.umrah.R
import de.elmouddene.umrah.core.DocCategory
import de.elmouddene.umrah.core.DocumentEntry
import de.elmouddene.umrah.core.DocumentSearch
import de.elmouddene.umrah.core.GuideScene

fun Modifier.touch() = heightIn(min = 52.dp)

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
    onPickFiles: () -> Unit, onTakePhoto: () -> Unit, onSettings: () -> Unit, onGuide: () -> Unit,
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

    Box(Modifier.fillMaxSize().safeDrawingPadding()) {
        LazyColumn(
            Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(key = "head") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(R.string.documents), Modifier.weight(1f).semantics { heading() },
                        style = MaterialTheme.typography.headlineLarge,
                    )
                    IconButton(onSettings) { Icon(Icons.Default.Settings, stringResource(R.string.settings)) }
                }
            }
            item(key = "band") { SignatureBand() }
            item(key = "guide") { GuideCard(onGuide) }
            if (documents.isEmpty()) {
                item(key = "empty") { EmptyState(onPickFiles, onTakePhoto) }
                return@LazyColumn
            }
            item(key = "search") {
                OutlinedTextField(
                    query, { query = it }, Modifier.fillMaxWidth(), singleLine = true,
                    placeholder = { Text(stringResource(R.string.search_hint)) },
                    leadingIcon = { Icon(Icons.Default.Search, null) },
                    trailingIcon = if (query.isEmpty()) null else {
                        { IconButton({ query = "" }) { Icon(Icons.Default.Clear, stringResource(R.string.clear_search)) } }
                    },
                )
            }
            item(key = "filters") {
                Column {
                    val used = documents.map { it.category }.distinct().sorted()
                    if (used.size > 1) ChipRow {
                        Chip(stringResource(R.string.all), category == null) { category = null }
                        used.forEach { c -> Chip(stringResource(c.label), category == c) { category = if (category == c) null else c } }
                    }
                    if (persons.size > 1) ChipRow {
                        persons.forEach { p -> Chip(p, activePerson == p) { person = if (activePerson == p) null else p } }
                    }
                }
            }
            if (shown.isEmpty()) item(key = "none") {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(stringResource(R.string.nothing_found), color = LocalPalette.current.muted)
                    TextButton({ query = ""; category = null; person = null }, Modifier.touch()) { Text(stringResource(R.string.show_all)) }
                }
            }
            items(shown, key = { it.id }) { DocumentRow(it, onShow, onEdit, onPin) }
        }
        if (documents.isNotEmpty()) AddButton(onPickFiles, onTakePhoto, Modifier.align(Alignment.BottomEnd).padding(18.dp))
    }
}

@Composable
private fun DocumentRow(doc: DocumentEntry, onShow: (DocumentEntry) -> Unit, onEdit: (DocumentEntry) -> Unit, onPin: (DocumentEntry) -> Unit) {
    val c = LocalPalette.current
    var menu by remember { mutableStateOf(false) }
    Surface(color = c.surface, shape = MaterialTheme.shapes.medium) {
        Row(
            Modifier.fillMaxWidth().clickable(onClickLabel = stringResource(R.string.show), role = Role.Button) { onShow(doc) }
                .heightIn(min = 72.dp).padding(start = 16.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(doc.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(
                    listOf(doc.person, stringResource(doc.category.label)).filter { it.isNotBlank() }.joinToString(" · "),
                    style = MaterialTheme.typography.bodyMedium, color = c.muted,
                )
                if (doc.note.isNotBlank()) Text(doc.note, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            if (doc.pinned) Icon(Icons.Default.Star, stringResource(R.string.pinned), tint = c.accent)
            Box {
                IconButton({ menu = true }) { Icon(Icons.Default.MoreVert, stringResource(R.string.more_for, doc.title)) }
                DropdownMenu(menu, { menu = false }) {
                    DropdownMenuItem(
                        { Text(stringResource(if (doc.pinned) R.string.unpin else R.string.pin)) }, { menu = false; onPin(doc) },
                        leadingIcon = { Icon(Icons.Default.Star, null) },
                    )
                    DropdownMenuItem({ Text(stringResource(R.string.edit)) }, { menu = false; onEdit(doc) }, leadingIcon = { Icon(Icons.Default.Edit, null) })
                }
            }
        }
    }
}

@Composable
private fun GuideCard(onGuide: () -> Unit) {
    val c = LocalPalette.current
    Surface(color = c.surface, shape = MaterialTheme.shapes.medium) {
        Row(
            Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onGuide).padding(12.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            SceneThumb(GuideScene.KAABA, Modifier.size(96.dp, 75.dp))
            Text(stringResource(R.string.guide_title), style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
private fun EmptyState(onPickFiles: () -> Unit, onTakePhoto: () -> Unit) {
    Column(Modifier.padding(top = 20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(stringResource(R.string.empty_title), style = MaterialTheme.typography.titleLarge)
        Text(stringResource(R.string.empty_body), style = MaterialTheme.typography.bodyLarge, color = LocalPalette.current.muted)
        Button(onPickFiles, Modifier.fillMaxWidth().touch()) { Text(stringResource(R.string.pick_file)) }
        TextButton(onTakePhoto, Modifier.fillMaxWidth().touch()) { Text(stringResource(R.string.take_photo)) }
    }
}

@Composable
private fun AddButton(onPickFiles: () -> Unit, onTakePhoto: () -> Unit, modifier: Modifier) {
    var menu by remember { mutableStateOf(false) }
    Box(modifier) {
        ExtendedFloatingActionButton(
            { Text(stringResource(R.string.add)) }, { Icon(Icons.Default.Add, null) }, { menu = true },
            containerColor = LocalPalette.current.accent, contentColor = LocalPalette.current.onAccent,
        )
        DropdownMenu(menu, { menu = false }) {
            DropdownMenuItem({ Text(stringResource(R.string.pick_file)) }, { menu = false; onPickFiles() })
            DropdownMenuItem({ Text(stringResource(R.string.take_photo)) }, { menu = false; onTakePhoto() })
        }
    }
}

@Composable
fun ChipRow(content: @Composable () -> Unit) =
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) { content() }

@Composable
fun Chip(text: String, selected: Boolean, onClick: () -> Unit) =
    FilterChip(selected, onClick, { Text(text, style = MaterialTheme.typography.labelLarge) }, Modifier.heightIn(min = 48.dp), shape = MaterialTheme.shapes.small)

data class EditValues(val title: String = "", val person: String = "", val category: DocCategory = DocCategory.OTHER, val note: String = "")

@Composable
fun EditScreen(
    heading: String, initial: EditValues, persons: List<String>, onSave: (EditValues) -> Unit, onCancel: () -> Unit, onDelete: (() -> Unit)? = null,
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
        Text(heading, Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineLarge)
        OutlinedTextField(title, { title = it }, Modifier.fillMaxWidth(), singleLine = true, label = { Text(stringResource(R.string.field_title)) })
        Text(stringResource(R.string.field_category), style = MaterialTheme.typography.titleMedium)
        ChipRow { DocCategory.entries.forEach { c -> Chip(stringResource(c.label), category == c) { category = c } } }
        OutlinedTextField(person, { person = it }, Modifier.fillMaxWidth(), singleLine = true, label = { Text(stringResource(R.string.field_person)) })
        if (persons.isNotEmpty()) ChipRow { persons.forEach { p -> Chip(p, person == p) { person = p } } }
        OutlinedTextField(note, { note = it }, Modifier.fillMaxWidth(), minLines = 2, label = { Text(stringResource(R.string.field_note)) })
        Button({ onSave(EditValues(title, person, category, note)) }, Modifier.fillMaxWidth().touch(), enabled = title.isNotBlank()) {
            Text(stringResource(R.string.save))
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
