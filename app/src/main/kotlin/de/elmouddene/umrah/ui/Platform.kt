package de.elmouddene.umrah.ui

import android.animation.ValueAnimator
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PersistableBundle
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.net.toUri
import androidx.core.os.LocaleListCompat
import androidx.core.view.WindowCompat
import java.time.LocalDate
import java.time.LocalTime

// Alles, was direkt mit Android spricht. Die Bildschirme selbst bleiben reines Compose.

private fun Context.open(intent: Intent) = try { startActivity(intent) } catch (_: ActivityNotFoundException) { }

/** Oeffnet nur die Telefon-App mit der Nummer. Angerufen wird erst, wenn man dort tippt. */
fun Context.dial(phone: String) = open(Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", phone.filter { it.isDigit() || it == '+' }, null)))
fun Context.map(place: String) = open(Intent(Intent.ACTION_VIEW, ("geo:0,0?q=" + Uri.encode(place)).toUri()))

/** Als vertraulich markiert, damit Android den Inhalt nicht in der Vorschau zeigt. */
fun Context.copy(label: String, value: String) {
    val clip = ClipData.newPlainText(label, value)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) clip.description.extras = PersistableBundle().apply { putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true) }
    getSystemService(ClipboardManager::class.java).setPrimaryClip(clip)
}

fun Context.pickDate(start: LocalDate, onPick: (LocalDate) -> Unit) =
    DatePickerDialog(this, { _, y, m, d -> onPick(LocalDate.of(y, m + 1, d)) }, start.year, start.monthValue - 1, start.dayOfMonth).show()

fun Context.pickTime(start: LocalTime, onPick: (LocalTime) -> Unit) =
    TimePickerDialog(this, { _, h, m -> onPick(LocalTime.of(h, m)) }, start.hour, start.minute, true).show()

/** Falsch, wenn Animationen auf dem Handy abgeschaltet sind. */
fun motionOn() = ValueAnimator.areAnimatorsEnabled()

/** Symbole der Statusleiste: weiss ueber dem Himmel, sonst passend zum Hintergrund. */
@Composable
fun StatusIcons(white: Boolean) {
    val window = LocalActivity.current?.window ?: return
    val view = LocalView.current
    DisposableEffect(white, window) {
        WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !white
        onDispose { }
    }
}

@Composable
fun KeepScreenOn() {
    val view = LocalView.current
    DisposableEffect(Unit) { view.keepScreenOn = true; onDispose { view.keepScreenOn = false } }
}

@Composable
fun rememberSaver(onUri: (Uri?) -> Unit): (String) -> Unit {
    val l = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { onUri(it) }
    return { l.launch(it) }
}

@Composable
fun rememberOpener(onUri: (Uri?) -> Unit): () -> Unit {
    val l = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { onUri(it) }
    return { l.launch(arrayOf("*/*")) }
}

fun appLanguage() = AppCompatDelegate.getApplicationLocales().toLanguageTags().substringBefore('-')
fun setAppLanguage(tag: String) = AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag))
