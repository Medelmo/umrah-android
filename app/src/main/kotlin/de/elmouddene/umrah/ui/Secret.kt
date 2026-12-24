package de.elmouddene.umrah.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import de.elmouddene.umrah.R
import de.elmouddene.umrah.core.InfoField
import de.elmouddene.umrah.core.Secrets
import de.elmouddene.umrah.core.TripEntry

/** Was gerade aufgedeckt ist. Liegt nur im Speicher: Nach Sperre, Neustart oder Wechsel des Bereichs ist alles wieder verborgen. */
class Reveal {
    private val open = mutableStateMapOf<String, Unit>()
    operator fun contains(key: String) = key in open
    fun set(keys: Collection<String>, on: Boolean) = keys.forEach { if (on) open[it] = Unit else open.remove(it) }
    fun toggle(key: String) = set(listOf(key), key !in open)
    fun hideAll() = open.clear()
}

val LocalReveal = staticCompositionLocalOf { Reveal() }

@Composable
fun EyeButton(shown: Boolean, what: String, onClick: () -> Unit) = IconButton(onClick, Modifier.size(48.dp)) {
    Ico(if (shown) R.drawable.ph_eye_slash else R.drawable.ph_eye, stringResource(if (shown) R.string.hide_item else R.string.reveal_item, what), tint = LocalPalette.current.highlight)
}

/** Steht der Text eines Eintrags im Gesundheitsblock? Ein eigenes "Anzeigen" nur fuer den Text sah aus, als waere sonst nichts da. */
fun textInFields(entry: TripEntry, fields: List<InfoField> = entry.fields) = Secrets.inText(entry) && fields.any { Secrets.of(entry, it) == Secrets.Kind.HEALTH }

/** Alle Angaben eines Eintrags. Nummern sind verdeckt, Gesundheit steht als ein Block ohne Einzelheiten da. */
@Composable
fun Fields(entry: TripEntry, fields: List<InfoField>, modifier: Modifier = Modifier) {
    val reveal = LocalReveal.current
    val health = fields.filter { Secrets.of(entry, it) == Secrets.Kind.HEALTH }
    val healthKey = "${entry.id}/health"
    fun key(f: InfoField) = "${entry.id}/${fields.indexOf(f)}"
    val keys = fields.filter { Secrets.of(entry, it) == Secrets.Kind.NUMBER }.map(::key) + if (health.isEmpty()) emptyList() else listOf(healthKey)
    val rows = ArrayList<@Composable () -> Unit>()
    fields.forEach { f ->
        when (Secrets.of(entry, f)) {
            Secrets.Kind.NONE -> rows += { FieldRow(f) }
            Secrets.Kind.NUMBER -> { val k = key(f); rows += { if (k in reveal) FieldRow(f) { reveal.toggle(k) } else HiddenRow(f.icon, f.label, Secrets.DOTS) { reveal.toggle(k) } } }
            Secrets.Kind.HEALTH -> if (f === health.first()) {
                rows += { HealthRow(health.size, healthKey in reveal) { reveal.toggle(healthKey) } }
                if (healthKey in reveal && textInFields(entry, fields)) rows += {
                    Text(entry.text, Modifier.fillMaxWidth().padding(16.dp, 12.dp), style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Content), color = LocalPalette.current.muted)
                }
                if (healthKey in reveal) health.forEach { h -> rows += { FieldRow(h) } }
            }
        }
    }
    Column(modifier) {
        if (keys.size > 1 || health.isNotEmpty()) {
            val all = keys.all { it in reveal }
            TextButton({ reveal.set(keys, !all) }, Modifier.align(Alignment.End).touch()) {
                Ico(if (all) R.drawable.ph_eye_slash else R.drawable.ph_eye, size = 20.dp)
                Text(stringResource(if (all) R.string.hide_all else R.string.reveal_all), Modifier.padding(start = 8.dp))
            }
        }
        Group(rows = rows)
    }
}

@Composable
private fun HealthRow(count: Int, shown: Boolean, onToggle: () -> Unit) {
    val title = stringResource(R.string.health)
    if (!shown) HiddenRow("heart", title, pluralStringResource(R.plurals.hidden_count, count, count), dots = false, onToggle)
    else Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onToggle).heightIn(min = 60.dp).padding(start = 16.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Ico(fieldIcon("heart"), size = 28.dp, tint = LocalPalette.current.highlight)
        Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
        EyeButton(true, title, onToggle)
    }
}

/** Die ganze Zeile deckt auf, das Auge zeigt nur, dass es geht. */
@Composable
private fun HiddenRow(icon: String, label: String, placeholder: String, dots: Boolean = true, onReveal: () -> Unit) {
    val c = LocalPalette.current
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button, onClickLabel = stringResource(R.string.reveal), onClick = onReveal).heightIn(min = 60.dp).padding(start = 16.dp, end = 6.dp, top = 9.dp, bottom = 9.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Ico(fieldIcon(icon), size = 28.dp, tint = c.highlight)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(label, style = if (dots) MaterialTheme.typography.bodySmall else MaterialTheme.typography.titleSmall, color = if (dots) c.muted else c.ink)
            Text(placeholder, if (dots) Modifier.clearAndSetSemantics {} else Modifier, style = if (dots) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodySmall, color = c.muted)
        }
        EyeButton(false, label, onReveal)
    }
}

/** Freier Text einer Notiz oder Notfallkarte, bei Gesundheit erst nach einem Tipp. */
@Composable
fun SecretText(entry: TripEntry, content: @Composable () -> Unit) {
    if (!Secrets.inText(entry)) return content()
    val reveal = LocalReveal.current
    val shown = entry.id in reveal
    if (shown) content()
    TextButton({ reveal.toggle(entry.id) }, Modifier.touch()) {
        Ico(if (shown) R.drawable.ph_eye_slash else R.drawable.ph_eye, size = 20.dp)
        Text(stringResource(if (shown) R.string.hide else R.string.reveal), Modifier.padding(start = 8.dp))
    }
}
