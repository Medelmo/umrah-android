package de.elmouddene.umrah.core

import java.io.ByteArrayOutputStream
import java.nio.charset.Charset
import java.nio.file.Path
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.test.*
import org.junit.jupiter.api.io.TempDir

class ImportBundleTest {
    @TempDir lateinit var tmp: Path
    private val pw get() = "lange genug 1".toCharArray()
    private fun pdf(n: Int) = "%PDF-1.7 $n".toByteArray()
    private fun vault(n: String) = DocumentVault(tmp.resolve(n).toFile(), Sealer.fromBytes(Sealer.newKeyBytes())) { 1000 }
    private fun zip(charset: Charset = Charsets.UTF_8, vararg files: Pair<String, ByteArray>) =
        ByteArrayOutputStream().also { o -> ZipOutputStream(o, charset).use { z -> files.forEach { (n, b) -> z.putNextEntry(ZipEntry(n)); z.write(b); z.closeEntry() } } }.toByteArray()
    private fun packed(): ByteArray {
        val v = vault("src"); v.add(pdf(1), "Visum", "Yusuf")
        v.save(TripEntry("p", EntryKind.PERSON, title = "Yusuf"))
        return ByteArrayOutputStream().also { ReservePackage.export(v, pw, it, 1000) }.toByteArray()
    }
    private fun read(v: DocumentVault, b: ByteArray, p: CharArray = pw) = ImportBundle.import(v, p, tmp.resolve("scratch").toFile(), 5000) { b.inputStream() }

    @Test fun zipWithScansAndPackageArrivesCompleteAndOnlyOnce() {
        val z = zip(files = arrayOf("Scans/Deutscher Reisepass Yusuf .pdf" to pdf(2), "Umrah.umrahpkg" to packed(), "Führerschein.pdf" to pdf(3), "liesmich.txt" to "hallo".toByteArray(), "__MACOSX/._a.pdf" to pdf(4)))
        assertEquals(ImportBundle.Kind.ZIP_WITH_PACKAGE, ImportBundle.kind { z.inputStream() })
        val v = vault("a")
        assertEquals(ImportBundle.Result(3, 3, 1, 1), read(v, z))
        assertEquals(setOf("Visum" to "Yusuf", "Reisepass" to "Yusuf", "Führerschein" to ""), v.documents.map { it.title to it.person }.toSet())
        assertEquals(0, read(v, z).changed); assertEquals(3, v.documents.size)
        assertTrue(tmp.resolve("scratch").toFile().listFiles()!!.isEmpty())
    }

    @Test fun wrongPasswordTakesNothing() {
        val v = vault("b")
        assertFailsWith<WrongPasswordException> { read(v, zip(files = arrayOf("a.pdf" to pdf(2), "x.umrahpkg" to packed())), "falsch falsch".toCharArray()) }
        assertTrue(v.documents.isEmpty())
    }

    @Test fun plainZipOldNamesAndOtherFiles() {
        val v = vault("c"); val z = zip(Charsets.ISO_8859_1, "Führerschein.pdf" to pdf(3))
        assertEquals(ImportBundle.Kind.ZIP, ImportBundle.kind { z.inputStream() })
        read(v, z, CharArray(0)); assertEquals("Führerschein", v.documents.single().title)
        assertEquals(ImportBundle.Kind.PACKAGE, ImportBundle.kind { packed().inputStream() })
        assertFailsWith<BrokenPackageException> { read(v, "nichts davon".toByteArray()) }
    }

    @Test fun namesAreUnderstood() {
        val p = listOf("Yusuf", "Mariam")
        fun g(s: String) = NameGuess.of(s, p)
        assertEquals(NameGuess("Reisepass", "Mariam", DocCategory.IDENTITY, "Marokko 01.10.2030"), g("Reisepass Mariam Marokko 01.10.2030.pdf"))
        assertEquals(NameGuess("Marokkanische CNIE", "Yusuf", DocCategory.IDENTITY, "2032"), g("CINE_Yusuf_2032.pdf"))
        assertEquals(NameGuess("Schwerbehindertenausweis", "", DocCategory.IDENTITY, "2028"), g("Schwerbehindertenausweis2028.pdf"))
        assertEquals(NameGuess("Personalausweis", "Yusuf", DocCategory.IDENTITY), g("Personalausweis_DE_Yusuf.pdf"))
        assertEquals(NameGuess("Mutterpass", "", DocCategory.HEALTH, "2022"), g("Mutterpass 2022.pdf"))
        assertEquals(NameGuess("Visum", "Yusuf", DocCategory.IDENTITY), g("eVisa Yusuf.pdf"))
        assertEquals(NameGuess("Hotel Beispiel", "", DocCategory.STAY), g("Hotel Beispiel.pdf"))
        assertEquals(NameGuess("IMG 2041", "", DocCategory.OTHER), g("IMG_2041.jpg"))
    }
}
