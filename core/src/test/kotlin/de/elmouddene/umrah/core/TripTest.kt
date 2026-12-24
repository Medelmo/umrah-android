package de.elmouddene.umrah.core

import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.file.Files
import java.time.LocalDate
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class TripTest {
    private val root = Files.createTempDirectory("trip").toFile()
    private var clock = 1000L
    private val key = Sealer.newKeyBytes()
    private val pass = "langes passwort".toCharArray()
    private fun vault(name: String = "a") = DocumentVault(File(root, name), Sealer.fromBytes(key.clone())) { clock }
    private fun pack(v: DocumentVault) = ByteArrayOutputStream().also { ReservePackage.export(v, pass, it, 1000) }.toByteArray()
    private fun plan(id: String, date: String = "", time: String = "", done: Boolean = false) = TripEntry(id, EntryKind.PLAN, title = id, date = date, time = time, done = done)

    @AfterTest fun clean() { root.deleteRecursively() }

    @Test fun `entries survive reopening and stay unreadable on disk`() {
        vault().save(TripEntry("n", EntryKind.NOTE, title = " Treffpunkt ", text = "GEHEIM"))
        assertEquals("Treffpunkt", vault().entries.single().title)
        File(root, "a").walk().filter { it.isFile }.forEach { assertFalse("GEHEIM" in String(it.readBytes(), Charsets.ISO_8859_1)) }
    }

    @Test fun `templates have both languages and unique ids`() {
        val ids = Templates.entries.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
        Templates.entries.forEach { e ->
            val t = assertNotNull(Templates.text(e.id))
            assertTrue(t.de.isNotBlank() && t.ar.isNotBlank())
            assertTrue(t.ar.none { it in '٠'..'٩' }, "Ziffern 0-9: ${t.ar}")
        }
        assertEquals(10, Templates.entries.of(EntryKind.LIST).size)
        Templates.entries.of(EntryKind.LIST).forEach { assertTrue(Templates.entries.itemsOf(it.id).size >= 4) }
    }

    @Test fun `template text follows the language until edited`() {
        val v = vault(); v.seed(Templates.entries)
        val e = v.entries.first { it.id == "tpl-docs-1" }
        assertEquals("Reisepässe", e.title(false)); assertEquals("جوازات السفر", e.title(true))
        assertEquals("4 Pässe", v.save(e.copy(title = "4 Pässe")).title(true))
    }

    @Test fun `seeding again keeps ticks, edits and deletions`() {
        val v = vault(); v.seed(Templates.entries)
        v.save(v.entries.first { it.id == "tpl-meds-1" }.copy(done = true))
        v.deleteEntry("tpl-food")
        vault().seed(Templates.entries)
        val e = vault().entries
        assertTrue(e.first { it.id == "tpl-meds-1" }.done)
        assertTrue(e.of(EntryKind.LIST).none { it.id == "tpl-food" }); assertTrue(e.itemsOf("tpl-food").isEmpty())
        assertEquals(Templates.entries.size, e.size)
    }

    @Test fun `deleting wipes the content`() {
        val v = vault(); v.save(TripEntry("c", EntryKind.CONTACT, title = "Hotel", text = "Adresse", phone = "1", public = true))
        v.deleteEntry("c")
        val e = vault().entries.single()
        assertEquals("", e.title + e.text + e.phone); assertTrue(e.deleted); assertFalse(e.public)
    }

    @Test fun `package carries entries, newer wins, deleted stays deleted`() {
        val a = vault("a"); val b = vault("b")
        a.seed(Templates.entries); b.seed(Templates.entries)
        a.save(TripEntry("n1", EntryKind.NOTE, title = "eins")); a.save(TripEntry("n2", EntryKind.NOTE, title = "zwei"))
        val p = pack(a)
        assertEquals(2, ReservePackage.import(b, pass) { p.inputStream() }.entries)
        assertEquals(0, ReservePackage.import(b, pass) { p.inputStream() }.entries)
        clock = 2000
        b.deleteEntry("n1"); b.save(b.entries.first { it.id == "n2" }.copy(title = "neu"))
        assertEquals(0, ReservePackage.import(b, pass) { p.inputStream() }.entries)
        assertEquals(listOf("neu"), b.entries.of(EntryKind.NOTE).map { it.title })
        val back = pack(b)
        ReservePackage.import(a, pass) { back.inputStream() }
        assertEquals(listOf("neu"), a.entries.of(EntryKind.NOTE).map { it.title })
    }

    @Test fun `timestamp grows even when the clock goes back`() {
        val v = vault(); val a = v.save(TripEntry("x", EntryKind.NOTE)); clock = 5
        assertTrue(v.save(a.copy(title = "b")).updatedAt > a.updatedAt)
    }

    @Test fun `plan is ordered by day and time`() {
        val days = Plan.byDay(listOf(plan("offen"), plan("b", "2030-05-02", "09:00"), plan("c", "2030-05-02"), plan("a", "2030-05-01", "23:00"), plan("d", "2030-05-02", "14:00"), plan("kaputt", "morgen")))
        assertEquals(listOf(LocalDate.of(2030, 5, 1), LocalDate.of(2030, 5, 2), null), days.map { it.first })
        assertEquals(listOf("c", "b", "d"), days[1].second.map { it.id })
        assertEquals(setOf("offen", "kaputt"), days[2].second.map { it.id }.toSet())
    }

    @Test fun `start page follows the clock and keeps tasks apart`() {
        fun p(id: String, type: EntryType, date: String = "", time: String = "", end: String = "", done: Boolean = false) =
            TripEntry(id, EntryKind.PLAN, title = id, type = type.name, date = date, time = time, endTime = end, done = done)
        val e = listOf(
            p("zug", EntryType.TRAIN, "2030-05-02", "08:00", "10:00"), p("melden", EntryType.HELP, "2030-05-02", "10:30"), p("flug", EntryType.FLIGHT, "2030-05-02", "15:00", "22:00"),
            p("hotel", EntryType.HOTEL, "2030-05-02", "22:00").copy(endDate = "2030-05-06", endTime = "12:00"),
            p("ohne", EntryType.TASK), p("alt", EntryType.TASK, "2030-04-01"), p("fertig", EntryType.TASK, done = true),
        )
        fun at(h: Int, m: Int = 0, day: Int = 2) = Plan.upcoming(e, LocalDate.of(2030, 5, day).atTime(h, m)).map { it.id }
        assertEquals(listOf("zug", "melden", "flug", "hotel"), at(9))
        assertEquals(listOf("melden", "flug", "hotel"), at(11))
        assertEquals(listOf("flug", "hotel"), at(21, 59))
        assertEquals(listOf("hotel"), at(23))
        assertEquals(emptyList<String>(), at(1, day = 3))
        assertEquals(listOf("alt", "ohne"), Plan.tasks(e).map { it.id })
    }

    @Test fun `next shows open entries from today on`() {
        val e = listOf(plan("gestern", "2030-05-01"), plan("erledigt", "2030-05-02", done = true), plan("heute", "2030-05-02", "08:00"), plan("morgen", "2030-05-03"), plan("offen"))
        assertEquals(listOf("heute", "morgen"), Plan.next(e, LocalDate.of(2030, 5, 2)).map { it.id })
    }

    @Test fun `health topics belong to the person named in the title`() {
        fun info(title: String, type: String = "HEALTH") = TripEntry(title, EntryKind.INFO, title = title, type = type)
        val e = listOf(info("Impfungen Kind 1"), info("Impfungen Kind 12"), info("Impfungen Papa"), info("Unsere Ärzte"), info("Papas Arbeit", "INFO"), info("Papa Handy", "PHONE"), info("Allergien Papa").copy(deleted = true))
        assertEquals(listOf("Impfungen Kind 1"), e.healthOf("Kind 1").map { it.title })
        assertEquals(listOf("Impfungen Papa"), e.healthOf(" papa ").map { it.title })
        assertEquals(emptyList<TripEntry>(), e.healthOf(" "))
        assertEquals(emptyList<TripEntry>(), e.healthOf("Arzt"))
    }

    @Test fun `codec returns empty for damaged text`() {
        val e = listOf(TripEntry("c", EntryKind.CONTACT, title = "Hotel"))
        assertEquals(e, TripCodec.decode(TripCodec.encode(e)))
        assertTrue(TripCodec.decode("{kaputt").isEmpty()); assertTrue(TripCodec.decode(null).isEmpty())
    }
}
