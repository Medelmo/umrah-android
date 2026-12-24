package de.elmouddene.umrah.core

import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.file.Path
import kotlin.test.*
import org.junit.jupiter.api.io.TempDir

private val pdf = "%PDF-1.7 test".toByteArray()
private val png = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 1, 2)
private val pass get() = "lange genug 1".toCharArray()

class CoreTest {
    @TempDir lateinit var tmp: Path
    private val key = Sealer.newKeyBytes()
    private var clock = 1000L
    private fun dir(n: String = "a") = File(tmp.toFile(), n)
    private fun vault(n: String = "a", k: ByteArray = key) = DocumentVault(dir(n), Sealer.fromBytes(k)) { clock }

    @Test fun `document survives reopening`() {
        val e = vault().add(pdf, " Visum ", "Kind 1", DocCategory.IDENTITY)
        val v = vault()
        assertEquals("Visum", v.documents.single().title)
        assertContentEquals(pdf, v.read(e.id))
    }

    @Test fun `nothing readable on disk`() {
        vault().add(pdf + "GEHEIM".toByteArray(), "Reisepass", "Mama")
        dir().walk().filter { it.isFile }.forEach { f ->
            val t = String(f.readBytes(), Charsets.ISO_8859_1)
            listOf("GEHEIM", "Reisepass", "Mama", "%PDF").forEach { assertFalse(it in t, "$it in ${f.name}") }
            assertFalse("Reisepass" in f.name)
        }
    }

    @Test fun `wrong key is refused and does not reset the vault`() {
        vault().add(pdf, "A")
        assertFailsWith<SealBrokenException> { vault(k = Sealer.newKeyBytes()) }
        assertEquals(1, vault().documents.size)
    }

    @Test fun `swapped files are detected`() {
        val v = vault(); val a = v.add(pdf, "A"); val b = v.add(png, "B")
        File(dir(), "docs/${a.id}.sealed").copyTo(File(dir(), "docs/${b.id}.sealed"), overwrite = true)
        assertFailsWith<SealBrokenException> { v.read(b.id) }
    }

    @Test fun `damaged index falls back to previous state and heals`() {
        val v = vault(); v.add(pdf, "A"); v.add(pdf, "B")
        File(dir(), "index.sealed").writeBytes(ByteArray(80))
        val r = vault()
        assertTrue(r.recovered); assertEquals(listOf("A"), r.documents.map { it.title })
        r.add(png, "C")
        val h = vault()
        assertFalse(h.recovered); assertEquals(listOf("A", "C"), h.documents.map { it.title })
    }

    @Test fun `missing index with files is an error, not an empty vault`() {
        vault().add(pdf, "A")
        dir().listFiles()!!.filter { it.isFile }.forEach { it.delete() }
        assertFailsWith<SealBrokenException> { vault() }
    }

    @Test fun `update keeps file facts, delete removes the file`() {
        val v = vault(); val a = v.add(pdf, "A"); clock = 2000
        val u = v.update(a.copy(title = "Neu", mimeType = "x/y", sizeBytes = 1, createdAt = 5))
        assertEquals(MimeTypes.PDF, u.mimeType); assertEquals(1000, u.createdAt); assertEquals(2000, u.updatedAt)
        v.delete(a.id)
        assertEquals(0, File(dir(), "docs").list()!!.size); assertTrue(vault().documents.isEmpty())
    }

    @Test fun `unsupported and oversized files are refused`() {
        assertFailsWith<UnsupportedDocumentException> { vault().add("hallo".toByteArray(), "A") }
        assertFailsWith<DocumentTooLargeException> { vault().add(pdf.copyOf(DocumentVault.MAX_BYTES + 1), "A") }
        assertTrue(vault().documents.isEmpty())
    }

    private fun pack(v: DocumentVault) = ByteArrayOutputStream().also { ReservePackage.export(v, pass, it, 1000) }.toByteArray()

    @Test fun `reserve package moves everything to a second phone`() {
        val v = vault(); val a = v.add(pdf, "Visum", "Kind"); v.add(png, "Foto")
        val p = pack(v)
        assertFalse("Visum" in String(p, Charsets.ISO_8859_1))
        val w = vault("b", Sealer.newKeyBytes())
        assertEquals(ReservePackage.ImportResult(2, 2), ReservePackage.import(w, pass) { p.inputStream() })
        assertEquals(v.documents, w.documents); assertContentEquals(pdf, w.read(a.id))
        assertEquals(0, ReservePackage.import(w, pass) { p.inputStream() }.changed)
    }

    @Test fun `verify reads the whole package and notices damage and wrong passwords`() {
        val v = vault(); v.add(pdf, "Visum"); v.add(png, "Foto"); val p = pack(v)
        assertEquals(2, ReservePackage.verify(pass) { p.inputStream() })
        assertFailsWith<WrongPasswordException> { ReservePackage.verify("ganz falsch 1".toCharArray()) { p.inputStream() } }
        assertFailsWith<BrokenPackageException> { ReservePackage.verify(pass) { p.copyOf(p.size - 5).inputStream() } }
    }

    @Test fun `import keeps the newer local version and unrelated documents`() {
        val v = vault(); val a = v.add(pdf, "Alt"); val p = pack(v)
        clock = 9000; v.update(a.copy(title = "Neu")); v.add(png, "Extra")
        assertEquals(0, ReservePackage.import(v, pass) { p.inputStream() }.changed)
        assertEquals(setOf("Neu", "Extra"), v.documents.map { it.title }.toSet())
    }

    @Test fun `broken packages change nothing`() {
        val v = vault(); v.add(pdf, "A"); v.add(png, "B"); val p = pack(v)
        val w = vault("b")
        assertFailsWith<WrongPasswordException> { ReservePackage.import(w, "falsches passwort".toCharArray()) { p.inputStream() } }
        assertFailsWith<BrokenPackageException> { ReservePackage.import(w, pass) { p.copyOf(p.size - 5).inputStream() } }
        assertFailsWith<BrokenPackageException> { ReservePackage.import(w, pass) { p.clone().also { it[it.size - 1]++ }.inputStream() } }
        assertFailsWith<BrokenPackageException> { ReservePackage.import(w, pass) { "irgendwas anderes".toByteArray().inputStream() } }
        assertTrue(w.documents.isEmpty())
        assertFailsWith<IllegalArgumentException> { ReservePackage.export(v, "kurz".toCharArray(), ByteArrayOutputStream()) }
    }

    @Test fun `real iteration count round trip`() {
        val v = vault(); v.add(pdf, "A")
        val p = ByteArrayOutputStream().also { ReservePackage.export(v, pass, it) }.toByteArray()
        assertEquals(1, ReservePackage.import(vault("b"), pass) { p.inputStream() }.changed)
    }

    @Test fun `search ignores case, umlauts and arabic variants`() {
        val v = vault()
        v.add(pdf, "Rückflug", "Papa"); v.add(pdf, "تأشيرة", "Mama"); v.add(pdf, "Hotel", "Alle", DocCategory.STAY)
        fun s(q: String) = DocumentSearch.filter(v.documents, q).map { it.title }
        assertEquals(listOf("Rückflug"), s("RUECKFLUG papa")); assertEquals(listOf("Rückflug"), s("rück"))
        assertEquals(listOf("تأشيرة"), s("تاشيره")); assertEquals(emptyList(), s("hotel papa"))
        assertEquals(listOf("Hotel"), DocumentSearch.filter(v.documents, category = DocCategory.STAY).map { it.title })
    }

    @Test fun `pinned documents come first`() {
        val v = vault(); v.add(pdf, "A"); v.update(v.add(pdf, "Z").copy(pinned = true))
        assertEquals("Z", DocumentSearch.filter(v.documents).first().title)
    }

    @Test fun `lock gate`() {
        val g = LockGate(60_000)
        assertEquals(LockGate.State.LOCKED, g.state)
        g.unlocked(); g.appHidden(0); g.appVisible(59_999); assertEquals(LockGate.State.OPEN, g.state)
        g.appHidden(0); g.appVisible(60_000); assertEquals(LockGate.State.LOCKED, g.state)
        assertFailsWith<IllegalStateException> { g.startShowing(0) }
        g.unlocked(); g.startShowing(0); g.appHidden(0); g.appVisible(999_999); assertEquals(LockGate.State.SHOWING, g.state)
    }

    @Test fun `closing a document soon needs no unlock`() {
        val g = LockGate(60_000)
        assertEquals(false, g.stopShowing(0))
        g.unlocked(); g.startShowing(1_000)
        // Kurz in einer anderen App gewesen: zaehlt mit, setzt die Frist aber nicht zurueck.
        g.appHidden(2_000); g.appVisible(30_000)
        assertEquals(true, g.stopShowing(60_999)); assertEquals(LockGate.State.OPEN, g.state)
        g.startShowing(100_000)
        assertEquals(false, g.stopShowing(160_000)); assertEquals(LockGate.State.SHOWING, g.state)
        g.unlocked(); assertEquals(LockGate.State.OPEN, g.state)
        g.lock(); assertEquals(false, g.stopShowing(0)); assertEquals(LockGate.State.LOCKED, g.state)
    }
}
