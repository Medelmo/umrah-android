package de.elmouddene.umrah.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.os.LocaleListCompat
import de.elmouddene.umrah.BuildConfig
import de.elmouddene.umrah.R
import de.elmouddene.umrah.core.ReservePackage

@Composable
fun SettingsScreen(
    design: DesignId, documentCount: Int, onDesign: (DesignId) -> Unit, onBack: () -> Unit, onLock: () -> Unit,
    onExport: (Uri, CharArray) -> Unit, onImport: (Uri, CharArray) -> Unit,
) {
    // Das Passwort bleibt bewusst nur im Speicher und wird nie gesichert.
    var exportPassword by remember { mutableStateOf<String?>(null) }
    var askExport by remember { mutableStateOf(false) }
    var importUri by remember { mutableStateOf<Uri?>(null) }
    val create = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        val pw = exportPassword
        exportPassword = null
        if (uri != null && pw != null) onExport(uri, pw.toCharArray())
    }
    val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { importUri = it }

    Column(
        Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back)) }
            Text(stringResource(R.string.settings), Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineLarge)
        }

        Section(R.string.design)
        DesignId.entries.forEach { d ->
            Surface(color = LocalPalette.current.surface, shape = MaterialTheme.shapes.medium) {
                Row(
                    Modifier.fillMaxWidth().selectable(design == d, role = Role.RadioButton) { onDesign(d) }.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    RadioButton(design == d, null)
                    Text(stringResource(d.label), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                    SignatureBand(d, Modifier.width(110.dp))
                }
            }
        }

        Section(R.string.language)
        val current = AppCompatDelegate.getApplicationLocales().toLanguageTags().substringBefore('-')
        ChipRow {
            listOf("" to stringResource(R.string.lang_system), "de" to "Deutsch", "ar" to "العربية").forEach { (tag, name) ->
                Chip(name, current == tag) { AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag)) }
            }
        }

        Section(R.string.reserve)
        Text(stringResource(R.string.reserve_body), style = MaterialTheme.typography.bodyLarge, color = LocalPalette.current.muted)
        Button({ askExport = true }, Modifier.fillMaxWidth().touch(), enabled = documentCount > 0) { Text(stringResource(R.string.reserve_export)) }
        OutlinedButton({ open.launch(arrayOf("*/*")) }, Modifier.fillMaxWidth().touch()) { Text(stringResource(R.string.reserve_import)) }

        Section(R.string.security)
        OutlinedButton(onLock, Modifier.fillMaxWidth().touch()) { Text(stringResource(R.string.lock_now)) }
        Text(stringResource(R.string.version, BuildConfig.VERSION_NAME), style = MaterialTheme.typography.bodyMedium, color = LocalPalette.current.muted)
    }

    if (askExport) PasswordDialog(R.string.reserve_export, repeat = true, onDismiss = { askExport = false }) {
        askExport = false
        exportPassword = it
        create.launch("umrah-reserve.umrahpkg")
    }
    importUri?.let { uri ->
        PasswordDialog(R.string.reserve_import, repeat = false, onDismiss = { importUri = null }) { importUri = null; onImport(uri, it.toCharArray()) }
    }
}

@Composable
private fun Section(title: Int) =
    Text(stringResource(title), Modifier.padding(top = 14.dp).semantics { heading() }, style = MaterialTheme.typography.titleLarge)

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
