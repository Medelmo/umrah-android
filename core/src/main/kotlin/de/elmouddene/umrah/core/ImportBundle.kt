package de.elmouddene.umrah.core

import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream

/** Vorschlag fuer Titel, Person und Art aus dem Dateinamen. Was sonst noch im Namen steht (Jahr, Datum), wird zur Notiz. */
data class NameGuess(val title: String, val person: String, val category: DocCategory, val note: String = "") {
    companion object {
        private class Rule(val pattern: Regex, val title: String?, val category: DocCategory)
        private fun rule(p: String, title: String?, c: DocCategory) = Rule(Regex(p, RegexOption.IGNORE_CASE), title, c)

        // Reihenfolge zaehlt: "Mutterpass" und "Impfpass" vor "Reisepass".
        private val rules = listOf(
            rule("mutterpass", "Mutterpass", DocCategory.HEALTH), rule("impfpass|impfausweis", "Impfpass", DocCategory.HEALTH),
            rule("(e-?)?vis(um|a)\\b", "Visum", DocCategory.IDENTITY), rule("(deutscher |marokkanischer )?reisepass|passport", "Reisepass", DocCategory.IDENTITY),
            rule("personalausweis( DE\\b)?", "Personalausweis", DocCategory.IDENTITY), rule("\\b(cnie|cine|cin)\\b", "Marokkanische CNIE", DocCategory.IDENTITY),
            rule("führerschein|fuehrerschein|driving licen[cs]e", "Führerschein", DocCategory.IDENTITY), rule("aufenthalts(erlaubnis|titel)", "Aufenthaltserlaubnis", DocCategory.IDENTITY),
            rule("schwerbehindertenausweis", "Schwerbehindertenausweis", DocCategory.IDENTITY), rule("wertmarke", "Wertmarke", DocCategory.IDENTITY),
            rule("insurance|(reise|kranken)?versicherung", "Versicherung", DocCategory.INSURANCE),
            rule("bordkarte|boarding ?pass", "Bordkarte", DocCategory.TRAVEL), rule("e-?ticket", "E-Ticket", DocCategory.TRAVEL),
            rule("flug|zug|ticket|fahrkarte|flight|train", null, DocCategory.TRAVEL), rule("hotel|voucher|unterkunft", null, DocCategory.STAY),
            rule("arzt|rezept|medikament|befund", null, DocCategory.HEALTH),
        )

        fun of(fileName: String, persons: List<String>): NameGuess {
            val name = fileName.substringAfterLast('/').substringAfterLast('\\').replace(Regex("\\.[A-Za-z0-9]{2,4}$"), "").replace(Regex("[_\\s]+"), " ").trim()
            val person = persons.filter { it.isNotBlank() }.firstOrNull { name.contains(it, ignoreCase = true) }.orEmpty()
            val hit = rules.firstOrNull { it.pattern.containsMatchIn(name) }
            if (hit?.title == null) return NameGuess(name, person, hit?.category ?: DocCategory.OTHER)
            val rest = name.replace(hit.pattern, " ").let { if (person.isEmpty()) it else it.replace(person, " ", ignoreCase = true) }
            return NameGuess(hit.title, person, hit.category, rest.replace(Regex("\\s+"), " ").trim(' ', '-', ','))
        }
    }
}

/**
 * Liest ein Reservepaket oder eine ZIP-Datei ein. In der ZIP duerfen ein Reservepaket (.umrahpkg) und beliebig viele Scans liegen (PDF, JPG, PNG, WebP).
 * Scans bekommen ihre id aus dem Inhalt: Zweimal eingelesen gibt es sie trotzdem nur einmal.
 */
object ImportBundle {
    enum class Kind { PACKAGE, ZIP, ZIP_WITH_PACKAGE, UNKNOWN }
    data class Result(val documents: Int, val changed: Int, val entries: Int, val skipped: Int)

    private const val MAX_PACKAGE = 500L * 1024 * 1024
    private const val MAX_FILES = 500

    fun kind(open: () -> InputStream): Kind {
        val head = ByteArray(8)
        val n = open().use { it.readFill(head) }
        return when {
            n == 8 && String(head, Charsets.US_ASCII) == "UMRAHPKG" -> Kind.PACKAGE
            n >= 4 && head[0] == 0x50.toByte() && head[1] == 0x4B.toByte() -> {
                var pkg = false
                files(open) { e, _ -> if (isPackage(e)) pkg = true }
                if (pkg) Kind.ZIP_WITH_PACKAGE else Kind.ZIP
            }
            else -> Kind.UNKNOWN
        }
    }

    /** [scratch] ist ein Ordner fuer das (weiterhin verschluesselte) Paket aus der ZIP, es wird danach geloescht. */
    fun import(vault: DocumentVault, password: CharArray, scratch: File, now: Long = System.currentTimeMillis(), open: () -> InputStream): Result = when (kind(open)) {
        Kind.UNKNOWN -> throw BrokenPackageException("neither package nor zip")
        Kind.PACKAGE -> ReservePackage.import(vault, password, open).let { Result(it.total, it.changed, it.entries, 0) }
        Kind.ZIP, Kind.ZIP_WITH_PACKAGE -> zip(vault, password, scratch, now, open)
    }

    private fun zip(vault: DocumentVault, password: CharArray, scratch: File, now: Long, open: () -> InputStream): Result {
        var total = 0; var changed = 0; var entries = 0; var skipped = 0
        scratch.mkdirs()
        // Das Paket zuerst: Es bringt die Namen der Familie mit, und bei falschem Passwort wird gar nichts uebernommen.
        val packages = ArrayList<File>()
        try {
            files(open) { e, input ->
                if (isPackage(e)) File(scratch, "import-${packages.size}.tmp").also { packages += it }.outputStream().use { input.copyLimited(it, MAX_PACKAGE) }
            }
            packages.forEach { f -> ReservePackage.import(vault, password) { f.inputStream() }.let { total += it.total; changed += it.changed; entries += it.entries } }
        } finally {
            packages.forEach { it.delete() }
        }
        val persons = persons(vault)
        val known = vault.documents.mapTo(HashSet()) { it.id }
        files(open) { e, input ->
            if (isPackage(e)) return@files
            val out = ByteArrayOutputStream()
            val bytes = if (input.copyLimited(out, DocumentVault.MAX_BYTES.toLong(), strict = false)) out.toByteArray() else null
            val mime = bytes?.let(MimeTypes::sniff)
            if (bytes == null || mime == null) { skipped++; return@files }
            total++
            val id = UUID.nameUUIDFromBytes(bytes).toString()
            if (!known.add(id)) return@files
            val g = NameGuess.of(name(e), persons)
            if (vault.merge(DocumentEntry(id, g.title, g.person, g.category, g.note, mimeType = mime, sizeBytes = bytes.size.toLong(), createdAt = now, updatedAt = now), bytes)) changed++
        }
        return Result(total, changed, entries, skipped)
    }

    fun persons(vault: DocumentVault) = persons(vault.documents, vault.entries)
    fun persons(documents: List<DocumentEntry>, entries: List<TripEntry>): List<String> =
        (entries.of(EntryKind.PERSON).map { it.title } + documents.map { it.person }.sorted()).filter { it.isNotBlank() }.distinct()

    private fun isPackage(e: ZipEntry) = name(e).endsWith(".umrahpkg", ignoreCase = true)

    /** Aeltere Programme schreiben Umlaute ohne Kennzeichen als UTF-8. ISO-8859-1 kann nie scheitern, danach wird das repariert. */
    private fun name(e: ZipEntry): String {
        val raw = e.name
        if (raw.any { it.code > 255 }) return raw
        val utf8 = raw.toByteArray(Charsets.ISO_8859_1).decodeToString()
        return if ('\uFFFD' in utf8) raw else utf8
    }

    private inline fun files(open: () -> InputStream, each: (ZipEntry, InputStream) -> Unit) = open().use { input ->
        val zip = ZipInputStream(input.buffered(), Charsets.ISO_8859_1)
        var n = 0
        while (true) {
            val e = zip.nextEntry ?: break
            val short = name(e).substringAfterLast('/').substringAfterLast('\\')
            if (e.isDirectory || short.isEmpty() || short.startsWith(".") || name(e).startsWith("__MACOSX")) continue
            if (++n > MAX_FILES) throw BrokenPackageException("too many files")
            each(e, zip)
        }
    }

    private fun InputStream.readFill(b: ByteArray): Int { var n = 0; while (n < b.size) { val r = read(b, n, b.size - n); if (r < 0) break; n += r }; return n }

    /** Liefert false, wenn mehr als [max] kommt ([strict]: Fehler). */
    private fun InputStream.copyLimited(out: java.io.OutputStream, max: Long, strict: Boolean = true): Boolean {
        val buf = ByteArray(64 * 1024); var sum = 0L
        while (true) {
            val r = read(buf); if (r < 0) return true
            sum += r
            if (sum > max) { if (strict) throw BrokenPackageException("package too large"); return false }
            out.write(buf, 0, r)
        }
    }
}
