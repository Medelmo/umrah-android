package de.elmouddene.umrah.ui

import android.app.Application
import android.app.KeyguardManager
import android.content.Context
import android.net.Uri
import android.os.SystemClock
import android.provider.OpenableColumns
import androidx.annotation.StringRes
import androidx.core.content.edit
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import de.elmouddene.umrah.R
import de.elmouddene.umrah.core.BrokenPackageException
import de.elmouddene.umrah.core.DocCategory
import de.elmouddene.umrah.core.DocumentEntry
import de.elmouddene.umrah.core.DocumentTooLargeException
import de.elmouddene.umrah.core.DocumentVault
import de.elmouddene.umrah.core.EntryKind
import de.elmouddene.umrah.core.LockGate
import de.elmouddene.umrah.core.MimeTypes
import de.elmouddene.umrah.core.ReservePackage
import de.elmouddene.umrah.core.RoundCounter
import de.elmouddene.umrah.core.Templates
import de.elmouddene.umrah.core.TripCodec
import de.elmouddene.umrah.core.TripEntry
import de.elmouddene.umrah.core.UnsupportedDocumentException
import de.elmouddene.umrah.core.WrongPasswordException
import de.elmouddene.umrah.core.of
import de.elmouddene.umrah.data.PageSource
import de.elmouddene.umrah.data.PasswordProtectedException
import de.elmouddene.umrah.data.UnreadableDocumentException
import de.elmouddene.umrah.data.VaultHolder
import java.io.File
import java.io.IOException
import java.io.InputStream
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Eine gepruefte Datei, die noch Titel und Person bekommt. */
class Draft(val bytes: ByteArray, val mimeType: String, val suggestedTitle: String)

data class Message(@param:StringRes val text: Int, val args: List<Any> = emptyList())

data class UiState(
    val gate: LockGate.State = LockGate.State.LOCKED,
    val deviceSecure: Boolean = true,
    val vaultReady: Boolean = false,
    val vaultBroken: Boolean = false,
    val documents: List<DocumentEntry> = emptyList(),
    val draft: Draft? = null,
    val showing: DocumentEntry? = null,
    val busy: Boolean = false,
    val design: DesignId = DesignId.DEFAULT,
    val message: Message? = null,
    val tawaf: RoundCounter = RoundCounter(),
    val sai: RoundCounter = RoundCounter(),
    val entries: List<TripEntry> = emptyList(),
    /** Freigegebene Notfallkarten, auch bei gesperrter App sichtbar. */
    val publicContacts: List<TripEntry> = emptyList(),
)

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val prefs = app.getSharedPreferences("settings", Context.MODE_PRIVATE)
    private val holder = VaultHolder(app.noBackupFilesDir)
    private val gate = LockGate()
    private var vault: DocumentVault? = null
    private val incoming = ArrayDeque<Uri>()

    private val _state = MutableStateFlow(
        UiState(
            design = DesignId.fromName(prefs.getString("design", null)),
            tawaf = RoundCounter.of(prefs.getInt("tawaf", 0)), sai = RoundCounter.of(prefs.getInt("sai", 0)),
            publicContacts = TripCodec.decode(prefs.getString("public_contacts", null)),
        ),
    )
    val state: StateFlow<UiState> = _state.asStateFlow()

    /** Zieldatei der Kamera. Liegt nur bis zum Import im Cache. */
    val cameraFile = File(app.cacheDir, "camera/photo.jpg")

    init { cameraFile.delete() }

    // --- Sperre ---

    fun onVisible() {
        gate.appVisible(SystemClock.elapsedRealtime())
        val secure = getApplication<Application>().getSystemService(KeyguardManager::class.java).isDeviceSecure
        if (!secure) gate.lock()
        publishGate(secure)
    }

    fun onHidden() = gate.appHidden(SystemClock.elapsedRealtime())

    fun onUnlocked() {
        gate.unlocked()
        publishGate(_state.value.deviceSecure)
        if (vault == null) openVault { holder.open() } else nextIncoming()
    }

    fun lockNow() { gate.lock(); publishGate(_state.value.deviceSecure) }

    private fun publishGate(secure: Boolean) = _state.update {
        it.copy(gate = gate.state, deviceSecure = secure, showing = if (gate.state == LockGate.State.SHOWING) it.showing else null)
    }

    // --- Tresor ---

    private fun openVault(open: () -> DocumentVault) = work {
        val opened = try {
            withContext(Dispatchers.IO) { open().also { it.seed(Templates.entries) } }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            _state.update { it.copy(vaultBroken = true) }
            return@work
        }
        vault = opened
        _state.update { it.copy(vaultReady = true, vaultBroken = false, documents = opened.documents) }
        publishEntries(opened)
        if (opened.recovered) say(R.string.msg_recovered)
        nextIncoming()
    }

    fun restartVault() = openVault { holder.setAsideAndRestart(System.currentTimeMillis()) }

    // --- Import ---

    fun enqueue(uris: List<Uri>) { incoming.addAll(uris); nextIncoming() }

    private fun nextIncoming() {
        val s = _state.value
        if (vault == null || s.draft != null || s.busy || gate.state != LockGate.State.OPEN) return
        val uri = incoming.removeFirstOrNull() ?: return
        work {
            try {
                val draft = withContext(Dispatchers.IO) { readDraft(uri) }
                _state.update { it.copy(draft = draft) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                say(
                    when (e) {
                        is UnsupportedDocumentException -> R.string.msg_unsupported
                        is DocumentTooLargeException -> R.string.msg_too_large
                        is PasswordProtectedException -> R.string.msg_pdf_password
                        is UnreadableDocumentException -> R.string.msg_unreadable
                        else -> R.string.msg_import_failed
                    },
                )
            }
        }.invokeOnCompletion { if (_state.value.draft == null) nextIncoming() }
    }

    private fun readDraft(uri: Uri): Draft {
        val app = getApplication<Application>()
        val fromCamera = uri.authority == app.packageName + ".files"
        val bytes = try {
            (app.contentResolver.openInputStream(uri) ?: throw IOException("no stream")).use { it.readLimited(DocumentVault.MAX_BYTES) }
        } finally {
            if (fromCamera) cameraFile.delete()
        }
        val mime = MimeTypes.sniff(bytes) ?: throw UnsupportedDocumentException()
        // Nur uebernehmen, was sich auch wirklich anzeigen laesst. Am Schalter ist es sonst zu spaet.
        PageSource.open(app, bytes, mime).use { it.render(0, 200).recycle() }
        val name = if (fromCamera) "" else runCatching {
            app.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        }.getOrNull().orEmpty()
        return Draft(bytes, mime, name.substringBeforeLast('.').replace('_', ' ').trim())
    }

    fun saveDraft(title: String, person: String, category: DocCategory, note: String) {
        val d = _state.value.draft ?: return
        change({ add(d.bytes, title, person, category, note) }) { _state.update { it.copy(draft = null) } }
    }

    fun discardDraft() { _state.update { it.copy(draft = null) }; nextIncoming() }

    // --- Dokumente ---

    fun update(entry: DocumentEntry) = change({ update(entry) })
    fun delete(entry: DocumentEntry) = change({ delete(entry.id) })

    private fun change(action: DocumentVault.() -> Unit, done: () -> Unit = {}) {
        val v = vault ?: return
        work {
            try {
                withContext(Dispatchers.IO) { v.action() }
                done()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                say(R.string.msg_save_failed)
            }
            _state.update { it.copy(documents = v.documents) }
        }.invokeOnCompletion { nextIncoming() }
    }

    // --- Plan, Listen, Notizen, Notfall ---

    fun save(entry: TripEntry) = changeEntries { save(entry) }
    fun remove(entry: TripEntry) = changeEntries { deleteEntry(entry.id) }

    /** Ohne Wartekreis, damit Abhaken sofort wirkt. Der Tresor selbst arbeitet eine Aenderung nach der anderen ab. */
    private fun changeEntries(action: DocumentVault.() -> Unit) {
        val v = vault ?: return
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) { v.action() }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                say(R.string.msg_save_failed)
            }
            publishEntries(v)
        }
    }

    private fun publishEntries(v: DocumentVault) {
        val all = v.entries
        val open = all.of(EntryKind.CONTACT).filter { it.public }
        if (open != _state.value.publicContacts) prefs.edit(commit = true) { putString("public_contacts", TripCodec.encode(open)) }
        _state.update { it.copy(entries = all, publicContacts = open) }
    }

    fun show(entry: DocumentEntry) {
        if (gate.state != LockGate.State.OPEN) return
        gate.startShowing()
        _state.update { it.copy(showing = entry, gate = gate.state) }
    }

    /** Laedt das gezeigte Dokument. Der Aufrufer schliesst die Quelle. */
    suspend fun openPages(entry: DocumentEntry): PageSource = withContext(Dispatchers.IO) {
        val v = checkNotNull(vault)
        PageSource.open(getApplication(), v.read(entry.id), entry.mimeType)
    }

    // --- Reservepaket ---

    fun exportTo(uri: Uri, password: CharArray) = work {
        val v = vault ?: return@work
        val resolver = getApplication<Application>().contentResolver
        try {
            withContext(Dispatchers.IO) {
                (resolver.openOutputStream(uri, "wt") ?: throw IOException("no stream")).use { ReservePackage.export(v, password, it) }
                // Gegenprobe: Das geschriebene Paket muss sich vollstaendig lesen lassen.
                ReservePackage.verify(password) { resolver.openInputStream(uri) ?: throw IOException("no stream") }
            }
            say(R.string.msg_exported, v.documents.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            say(R.string.msg_export_failed)
        } finally {
            password.fill('0')
        }
    }

    fun importFrom(uri: Uri, password: CharArray) = work {
        val v = vault ?: return@work
        val resolver = getApplication<Application>().contentResolver
        try {
            val r = withContext(Dispatchers.IO) {
                ReservePackage.import(v, password) { resolver.openInputStream(uri) ?: throw IOException("no stream") }
            }
            say(R.string.msg_imported, r.total, r.changed, r.entries)
        } catch (e: CancellationException) {
            throw e
        } catch (e: WrongPasswordException) {
            say(R.string.msg_wrong_password)
        } catch (e: BrokenPackageException) {
            say(R.string.msg_broken_package)
        } catch (e: Exception) {
            say(R.string.msg_import_failed)
        } finally {
            password.fill('0')
            _state.update { it.copy(documents = v.documents) }
            publishEntries(v)
        }
    }

    // --- Sonstiges ---

    fun setDesign(d: DesignId) { prefs.edit { putString("design", d.name) }; _state.update { it.copy(design = d) } }

    /** Die Zaehler ueberstehen auch einen Neustart des Handys. */
    fun setTawaf(c: RoundCounter) { prefs.edit(commit = true) { putInt("tawaf", c.done) }; _state.update { it.copy(tawaf = c) } }
    fun setSai(c: RoundCounter) { prefs.edit(commit = true) { putInt("sai", c.done) }; _state.update { it.copy(sai = c) } }

    fun messageShown() = _state.update { it.copy(message = null) }
    private fun say(@StringRes text: Int, vararg args: Any) = _state.update { it.copy(message = Message(text, args.toList())) }

    private fun work(block: suspend () -> Unit) = viewModelScope.launch {
        _state.update { it.copy(busy = true) }
        try { block() } finally { _state.update { it.copy(busy = false) } }
    }
}

private fun InputStream.readLimited(max: Int): ByteArray {
    val out = java.io.ByteArrayOutputStream()
    val buf = ByteArray(64 * 1024)
    while (true) {
        val n = read(buf)
        if (n < 0) return out.toByteArray()
        if (out.size() + n > max) throw DocumentTooLargeException()
        out.write(buf, 0, n)
    }
}
