package de.elmouddene.umrah.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import de.elmouddene.umrah.R
import de.elmouddene.umrah.core.DocumentEntry
import de.elmouddene.umrah.core.EntryKind
import de.elmouddene.umrah.core.EntryType
import de.elmouddene.umrah.core.Secrets
import de.elmouddene.umrah.core.TripEntry
import de.elmouddene.umrah.core.healthOf
import de.elmouddene.umrah.core.of

/** Jede Person mit ihren Angaben und Dokumenten, darunter Wohnung und alles Uebrige. */
@Composable
fun FamilyScreen(
    entries: List<TripEntry>, documents: List<DocumentEntry>, onShow: (DocumentEntry) -> Unit, onOpen: (TripEntry) -> Unit, onEdit: (TripEntry) -> Unit, onAdd: (EntryKind) -> Unit,
    onEmergency: () -> Unit, onNotes: () -> Unit, onGuide: () -> Unit, onSettings: () -> Unit,
) {
    val people = entries.of(EntryKind.PERSON)
    val health = people.associate { it.id to entries.healthOf(it.title) }
    val infos = entries.of(EntryKind.INFO) - health.values.flatten().toSet()
    var chosen by rememberSaveable { mutableStateOf<String?>(null) }
    val person = people.firstOrNull { it.id == chosen } ?: people.firstOrNull()
    Screen(stringResource(R.string.family)) {
        if (people.isEmpty()) item(key = "nobody") {
            Card(Modifier.side(), pad = PaddingValues(18.dp)) {
                Text(stringResource(R.string.family_empty_title), style = MaterialTheme.typography.titleLarge)
                Muted(stringResource(R.string.family_empty_body))
                TextButton({ onAdd(EntryKind.PERSON) }, Modifier.touch()) { Text(stringResource(R.string.person_add)) }
            }
        }
        if (person != null) {
            item(key = "people") {
                LazyRow(contentPadding = PaddingValues(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(people, key = { it.id }) { p -> Avatar(p.title, p.id == person.id) { chosen = p.id } }
                }
            }
            item(key = "person") {
                AnimatedContent(person, transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(120)) }, contentKey = { it.id }, label = "person") { p ->
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        val own = documents.filter { it.person.isNotBlank() && it.person.equals(p.title, ignoreCase = true) }
                        if (own.isNotEmpty()) LazyRow(contentPadding = PaddingValues(horizontal = 18.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) { items(own, key = { it.id }) { DocTile(it, onShow) } }
                        val topics = health[p.id].orEmpty()
                        if (topics.isNotEmpty()) Group(Modifier.side(), topics.map { e -> { LinkRow(EntryType.of(e).icon, e.title(isArabic()), pluralStringResource(R.plurals.info_count, e.fields.size, e.fields.size)) { onOpen(e) } } })
                        if (p.text.isNotBlank() && !textInFields(p)) Column(Modifier.side().padding(start = 4.dp)) { SecretText(p) { Muted(p.text) } }
                        if (p.fields.isNotEmpty()) Fields(p, p.fields, Modifier.side())
                        Row(Modifier.side()) {
                            TextButton({ onEdit(p) }, Modifier.touch()) { Text(stringResource(R.string.edit_item, p.title)) }
                            TextButton({ onAdd(EntryKind.PERSON) }, Modifier.touch()) { Text(stringResource(R.string.person_add)) }
                        }
                    }
                }
            }
        }
        item(key = "homehead") { Section(stringResource(R.string.home_and_more), Modifier.side()) }
        if (infos.isNotEmpty()) item(key = "infos") {
            Group(Modifier.side(), infos.map { e -> { LinkRow(EntryType.of(e).icon, e.title(isArabic()), if (Secrets.inText(e)) "" else e.text.lineSequence().first()) { onOpen(e) } } })
        }
        item(key = "addinfo") { TextButton({ onAdd(EntryKind.INFO) }, Modifier.side().touch()) { Ico(R.drawable.ph_plus, size = 20.dp); Text(stringResource(R.string.info_add), Modifier.padding(start = 8.dp)) } }
        item(key = "links") {
            Group(Modifier.side(), listOf(
                { LinkRow(R.drawable.ph_first_aid, stringResource(R.string.emergency), stringResource(R.string.emergency_sub), onClick = onEmergency) },
                { LinkRow(R.drawable.ph_book_open, stringResource(R.string.guide_title), onClick = onGuide) },
                { LinkRow(R.drawable.ph_note_pencil, stringResource(R.string.notes), onClick = onNotes) },
                { LinkRow(R.drawable.ph_palette, stringResource(R.string.settings), stringResource(R.string.settings_sub), onClick = onSettings) },
            ))
        }
    }
}

@Composable
private fun Avatar(name: String, on: Boolean, onClick: () -> Unit) {
    val c = LocalPalette.current
    val bg by animateColorAsState(if (on) c.accent else c.surface2, label = "avatar")
    Column(
        Modifier.clip(MaterialTheme.shapes.small).selectable(on, role = Role.Tab, onClick = onClick).widthIn(min = 80.dp).heightIn(min = 96.dp).padding(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(Modifier.size(60.dp).background(bg, CircleShape), contentAlignment = Alignment.Center) {
            // "Kind 1" wird zu K1, ein Vorname zu seinem Anfangsbuchstaben.
            Text(name.take(1).uppercase() + name.takeLastWhile { it.isDigit() }, color = if (on) c.onAccent else c.ink, style = MaterialTheme.typography.headlineSmall)
        }
        Text(name, style = if (on) MaterialTheme.typography.labelLarge else MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
