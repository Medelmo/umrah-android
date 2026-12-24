package de.elmouddene.umrah.core

import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.UUID
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

class UnsupportedDocumentException : Exception("only PDF, JPEG, PNG and WebP")
class DocumentTooLargeException : Exception("document exceeds the size limit")
class NewerVaultException(val schema: Int) : Exception("vault was written by a newer app version")

/**
 * Verschluesselter Dokumentenspeicher in einem privaten Ordner.
 * Jede Aenderung schreibt erst eine neue Datei und benennt sie dann um. Ein Absturz mittendrin laesst den alten Stand stehen.
 */
class DocumentVault(private val dir: File, private val sealer: Sealer, private val now: () -> Long = System::currentTimeMillis) {
    private val docs = File(dir, "docs")
    private val indexFile = File(dir, "index.sealed")
    private val previousFile = File(dir, "index.previous.sealed")
    private var index: VaultIndex

    /** true, wenn der aktuelle Index defekt war und der vorherige Stand benutzt wird. */
    val recovered: Boolean

    init {
        if (!docs.isDirectory && !docs.mkdirs()) throw IOException("cannot create vault folder")
        var usedPrevious = false
        index = when {
            indexFile.isFile -> try {
                readIndex(indexFile)
            } catch (e: SealBrokenException) {
                if (!previousFile.isFile) throw e
                readIndex(previousFile).also { usedPrevious = true }
            }
            previousFile.isFile -> readIndex(previousFile).also { usedPrevious = true }
            // Dateien ohne Index duerfen nie als leerer Tresor gelten, sonst waeren sie beim naechsten Speichern verwaist.
            docs.list().orEmpty().any { it.endsWith(SUFFIX) } -> throw SealBrokenException("index missing")
            else -> VaultIndex()
        }
        recovered = usedPrevious
    }

    @get:Synchronized
    val documents: List<DocumentEntry> get() = index.documents

    @Synchronized
    fun add(bytes: ByteArray, title: String, person: String = "", category: DocCategory = DocCategory.OTHER, note: String = ""): DocumentEntry {
        checkSize(bytes)
        val mime = MimeTypes.sniff(bytes) ?: throw UnsupportedDocumentException()
        val t = now()
        val entry = DocumentEntry(
            id = UUID.randomUUID().toString(), title = title.trim(), person = person.trim(), category = category, note = note.trim(),
            mimeType = mime, sizeBytes = bytes.size.toLong(), createdAt = t, updatedAt = t,
        )
        insert(entry, bytes)
        return entry
    }

    /** Uebernimmt einen Eintrag aus einem Reservepaket. Bei gleicher id gewinnt der neuere Stand. Liefert true bei Aenderung. */
    @Synchronized
    fun merge(entry: DocumentEntry, bytes: ByteArray): Boolean {
        requireId(entry.id)
        checkSize(bytes)
        val mime = MimeTypes.sniff(bytes) ?: throw UnsupportedDocumentException()
        val old = index.documents.firstOrNull { it.id == entry.id }
        if (old != null && old.updatedAt >= entry.updatedAt) return false
        insert(entry.copy(mimeType = mime, sizeBytes = bytes.size.toLong()), bytes)
        return true
    }

    @Synchronized
    fun update(entry: DocumentEntry): DocumentEntry {
        val old = find(entry.id)
        val updated = entry.copy(
            title = entry.title.trim(), person = entry.person.trim(), note = entry.note.trim(),
            mimeType = old.mimeType, sizeBytes = old.sizeBytes, createdAt = old.createdAt, updatedAt = now(),
        )
        writeIndex(index.copy(documents = index.documents.map { if (it.id == entry.id) updated else it }))
        return updated
    }

    @Synchronized
    fun read(id: String): ByteArray {
        find(id)
        return sealer.open(fileOf(id).readBytes(), docContext(id))
    }

    @Synchronized
    fun delete(id: String) {
        find(id)
        writeIndex(index.copy(documents = index.documents.filterNot { it.id == id }))
        fileOf(id).delete()
    }

    private fun insert(entry: DocumentEntry, bytes: ByteArray) {
        writeAtomically(fileOf(entry.id), sealer.seal(bytes, docContext(entry.id)))
        writeIndex(index.copy(documents = index.documents.filterNot { it.id == entry.id } + entry))
    }

    private fun find(id: String) = index.documents.firstOrNull { it.id == id } ?: throw NoSuchElementException("unknown document")
    private fun fileOf(id: String) = File(docs, requireId(id) + SUFFIX)
    private fun docContext(id: String) = "doc:$id"

    private fun readIndex(file: File): VaultIndex {
        val text = sealer.open(file.readBytes(), INDEX_CONTEXT).decodeToString()
        val parsed = try {
            json.decodeFromString(VaultIndex.serializer(), text)
        } catch (e: SerializationException) {
            throw SealBrokenException("index not readable", e)
        }
        if (parsed.schema > VaultIndex.CURRENT_SCHEMA) throw NewerVaultException(parsed.schema)
        return parsed
    }

    private fun writeIndex(next: VaultIndex) {
        val sealed = sealer.seal(json.encodeToString(VaultIndex.serializer(), next).toByteArray(), INDEX_CONTEXT)
        // Den bisherigen Stand nur sichern, wenn er lesbar ist (nach einer Wiederherstellung ist er es nicht).
        if (indexFile.isFile && runCatching { readIndex(indexFile) }.isSuccess) {
            writeAtomically(previousFile, indexFile.readBytes())
        }
        writeAtomically(indexFile, sealed)
        index = next
    }

    private fun writeAtomically(target: File, bytes: ByteArray) {
        val tmp = File(target.parentFile, target.name + ".tmp")
        FileOutputStream(tmp).use { it.write(bytes); it.fd.sync() }
        Files.move(tmp.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
    }

    companion object {
        const val MAX_BYTES = 30 * 1024 * 1024
        private const val SUFFIX = ".sealed"
        private const val INDEX_CONTEXT = "index"
        internal val json = Json { ignoreUnknownKeys = true; encodeDefaults = true; coerceInputValues = true }

        internal fun requireId(id: String): String {
            require(runCatching { UUID.fromString(id).toString() == id }.getOrDefault(false)) { "invalid id" }
            return id
        }

        private fun checkSize(bytes: ByteArray) {
            if (bytes.size > MAX_BYTES) throw DocumentTooLargeException()
        }
    }
}
