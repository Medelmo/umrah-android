package de.elmouddene.umrah.core

import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.EOFException
import java.io.InputStream
import java.io.OutputStream
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import kotlinx.serialization.Serializable

class WrongPasswordException : Exception("wrong password or damaged package")
class BrokenPackageException(message: String) : Exception(message)

/**
 * Reservepaket: alle Dokumente, Plan, Listen und Notizen in einer Datei, verschluesselt mit einem Passwort (PBKDF2-HMAC-SHA256, AES-256-GCM).
 * Aufbau: Magic, Version, Iterationen, Salt, Inhaltsverzeichnis, dann je Dokument ein Block. Jeder Block ist einzeln geprueft
 * und an seine id gebunden. Im Speicher liegt immer nur ein Dokument.
 */
object ReservePackage {
    const val MIN_PASSWORD = 10
    private const val ITERATIONS = 600_000
    private const val VERSION = 1
    private const val SALT = 16
    private const val OVERHEAD = 64
    private const val MAX_MANIFEST = 8 * 1024 * 1024
    private val MAGIC = "UMRAHPKG".toByteArray(Charsets.US_ASCII)

    @Serializable
    private data class Manifest(val documents: List<DocumentEntry>, val entries: List<TripEntry> = emptyList())

    data class ImportResult(val total: Int, val changed: Int, val entries: Int = 0)

    fun export(vault: DocumentVault, password: CharArray, out: OutputStream) = export(vault, password, out, ITERATIONS)

    internal fun export(vault: DocumentVault, password: CharArray, out: OutputStream, iterations: Int) {
        require(password.size >= MIN_PASSWORD) { "password too short" }
        val salt = ByteArray(SALT).also(SecureRandom()::nextBytes)
        val sealer = derive(password, salt, iterations)
        val docs = vault.documents
        DataOutputStream(out).apply {
            write(MAGIC); writeByte(VERSION); writeInt(iterations); write(salt)
            block(sealer.seal(DocumentVault.json.encodeToString(Manifest.serializer(), Manifest(docs, vault.entries)).toByteArray(), "manifest"))
            docs.forEach { block(sealer.seal(vault.read(it.id), "doc:${it.id}")) }
            flush()
        }
    }

    /** Liest das ganze Paket zur Kontrolle, ohne etwas zu uebernehmen. Liefert die Zahl der Dokumente. */
    fun verify(password: CharArray, open: () -> InputStream): Int = open().use { walk(it, password, null) { _, _ -> }.second.documents.size }

    /** Prueft erst das ganze Paket ([openAgain] liefert den Datenstrom neu) und uebernimmt danach. Nichts wird halb eingelesen. */
    fun import(vault: DocumentVault, password: CharArray, openAgain: () -> InputStream): ImportResult {
        var sealer: Sealer? = null
        openAgain().use { input -> walk(input, password, null) { _, _ -> }.also { sealer = it.first } }
        var changed = 0
        val manifest = openAgain().use { input ->
            walk(input, password, sealer) { entry, bytes -> if (vault.merge(entry, bytes)) changed++ }.second
        }
        return ImportResult(manifest.documents.size, changed, vault.mergeEntries(manifest.entries))
    }

    private fun walk(input: InputStream, password: CharArray, known: Sealer?, each: (DocumentEntry, ByteArray) -> Unit): Pair<Sealer, Manifest> {
        try {
            val data = DataInputStream(input.buffered())
            if (!ByteArray(MAGIC.size).also(data::readFully).contentEquals(MAGIC)) throw BrokenPackageException("not a package")
            if (data.readUnsignedByte() != VERSION) throw BrokenPackageException("unknown package version")
            val iterations = data.readInt()
            if (iterations !in 1_000..5_000_000) throw BrokenPackageException("bad header")
            val salt = ByteArray(SALT).also(data::readFully)
            val sealer = known ?: derive(password, salt, iterations)
            val manifestBytes = try {
                sealer.open(data.block(MAX_MANIFEST), "manifest")
            } catch (e: SealBrokenException) {
                throw WrongPasswordException()
            }
            val manifest = DocumentVault.json.decodeFromString(Manifest.serializer(), manifestBytes.decodeToString())
            manifest.documents.forEach { entry ->
                DocumentVault.requireId(entry.id)
                val bytes = sealer.open(data.block(DocumentVault.MAX_BYTES + OVERHEAD), "doc:${entry.id}")
                if (MimeTypes.sniff(bytes) == null) throw BrokenPackageException("unsupported content")
                each(entry, bytes)
            }
            return sealer to manifest
        } catch (e: EOFException) {
            throw BrokenPackageException("package is incomplete")
        } catch (e: SealBrokenException) {
            throw BrokenPackageException("package is damaged")
        }
    }

    private fun DataOutputStream.block(b: ByteArray) { writeInt(b.size); write(b) }

    private fun DataInputStream.block(max: Int): ByteArray {
        val n = readInt()
        if (n !in 1..max) throw BrokenPackageException("bad block")
        return ByteArray(n).also(::readFully)
    }

    private fun derive(password: CharArray, salt: ByteArray, iterations: Int): Sealer {
        val spec = PBEKeySpec(password, salt, iterations, 256)
        try {
            return Sealer.fromBytes(SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded)
        } finally {
            spec.clearPassword()
        }
    }
}
