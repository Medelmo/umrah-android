package de.elmouddene.umrah.ui

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import de.elmouddene.umrah.BuildConfig
import de.elmouddene.umrah.R
import de.elmouddene.umrah.core.ReservePackage

@Composable
fun SettingsScreen(
    design: DesignId, onDesign: (DesignId) -> Unit, onBack: () -> Unit, onLock: () -> Unit, onExport: (Uri, CharArray) -> Unit, onImport: () -> Unit,
) {
    // Das Passwort bleibt bewusst nur im Speicher und wird nie gesichert.
    var exportPassword by remember { mutableStateOf<String?>(null) }
    var askExport by remember { mutableStateOf(false) }
    val create = rememberSaver { uri ->
        val pw = exportPassword
        exportPassword = null
        if (uri != null && pw != null) onExport(uri, pw.toCharArray())
    }

    StatusIcons(white = false)
    Column(
        Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        BackHeader(stringResource(R.string.settings), onBack)
        Section(stringResource(R.string.design), Modifier.side())
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 18.dp).selectableGroup(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            DesignId.entries.forEach { d -> WorldCard(d, design == d) { onDesign(d) } }
        }

        Section(stringResource(R.string.language), Modifier.side())
        val current = appLanguage()
        ChipRow(18.dp) {
            listOf("" to stringResource(R.string.lang_system), "de" to "Deutsch", "ar" to "العربية").forEach { (tag, name) -> Chip(name, current == tag) { setAppLanguage(tag) } }
        }

        Section(stringResource(R.string.reserve), Modifier.side())
        Muted(stringResource(R.string.reserve_body), Modifier.side().padding(start = 4.dp))
        Group(Modifier.side(), listOf(
            { LinkRow(R.drawable.ph_package, stringResource(R.string.reserve_import), stringResource(R.string.reserve_import_sub), onClick = onImport) },
            { LinkRow(R.drawable.ph_shield_check, stringResource(R.string.reserve_export), stringResource(R.string.reserve_export_sub)) { askExport = true } },
        ))

        Section(stringResource(R.string.security), Modifier.side())
        Group(Modifier.side(), listOf({ LinkRow(R.drawable.ph_lock_key, stringResource(R.string.lock_now), onClick = onLock) }))
        Muted(stringResource(R.string.version, BuildConfig.VERSION_NAME), Modifier.side().padding(start = 4.dp, top = 6.dp))
    }

    if (askExport) PasswordDialog(R.string.reserve_export, repeat = true, onDismiss = { askExport = false }) {
        askExport = false
        exportPassword = it
        create("umrah-reserve.umrahpkg")
    }
}

/** Kleine Vorschau der ganzen Welt: Himmel, Szene und die eigene Schrift. */
@Composable
private fun WorldCard(d: DesignId, on: Boolean, onClick: () -> Unit) {
    val c = LocalPalette.current
    Surface(
        Modifier.width(150.dp), color = c.surface, shape = RoundedCornerShape(d.radius), border = if (on) BorderStroke(3.dp, c.accent) else null,
    ) {
        Column(Modifier.selectable(on, role = Role.RadioButton, onClick = onClick)) {
            Box(Modifier.fillMaxWidth().height(170.dp).background(Brush.verticalGradient(d.sky))) {
                Image(painterResource(d.day), null, Modifier.align(Alignment.BottomCenter).size(150.dp))
            }
            Row(Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(d.label), Modifier.weight(1f), style = MaterialTheme.typography.titleLarge.copy(fontFamily = d.display))
                if (on) Ico(R.drawable.ph_check_circle, tint = c.highlight)
            }
        }
    }
}

/** Dateiauswahl und Passwort. Eine ZIP nur mit Scans braucht keins. */
@Composable
fun rememberImport(ready: Boolean, needsPassword: suspend (Uri) -> Boolean, onImport: (Uri, CharArray) -> Unit): () -> Unit {
    var picked by remember { mutableStateOf<Uri?>(null) }
    var ask by remember { mutableStateOf<Uri?>(null) }
    val open = rememberOpener { picked = it }
    LaunchedEffect(picked, ready) {
        // Dauert die Auswahl laenger als die Schonfrist, wartet die Datei, bis wieder entsperrt ist.
        val uri = picked?.takeIf { ready } ?: return@LaunchedEffect
        if (needsPassword(uri)) ask = uri else onImport(uri, CharArray(0))
        picked = null
    }
    ask?.takeIf { ready }?.let { uri -> PasswordDialog(R.string.reserve_import, repeat = false, onDismiss = { ask = null }) { ask = null; onImport(uri, it.toCharArray()) } }
    return open
}

@Composable
private fun PasswordDialog(title: Int, repeat: Boolean, onDismiss: () -> Unit, onDone: (String) -> Unit) {
    var a by remember { mutableStateOf("") }
    var b by remember { mutableStateOf("") }
    val options = KeyboardOptions(keyboardType = KeyboardType.Password, autoCorrectEnabled = false)
    val ok = if (repeat) a.length >= ReservePackage.MIN_PASSWORD && a == b else a.isNotEmpty()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(stringResource(if (repeat) R.string.password_new_body else R.string.password_body, ReservePackage.MIN_PASSWORD))
                OutlinedTextField(
                    a, { a = it }, singleLine = true, label = { Text(stringResource(R.string.password)) },
                    visualTransformation = PasswordVisualTransformation(), keyboardOptions = options,
                )
                if (repeat) OutlinedTextField(
                    b, { b = it }, singleLine = true, label = { Text(stringResource(R.string.password_repeat)) },
                    visualTransformation = PasswordVisualTransformation(), keyboardOptions = options, isError = b.isNotEmpty() && a != b,
                    supportingText = if (b.isNotEmpty() && a != b) { { Text(stringResource(R.string.password_mismatch)) } } else null,
                )
            }
        },
        confirmButton = { TextButton({ onDone(a) }, enabled = ok) { Text(stringResource(R.string.next)) } },
        dismissButton = { TextButton(onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}
