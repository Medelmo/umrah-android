package de.elmouddene.umrah.core

import de.elmouddene.umrah.core.Secrets.Kind.HEALTH
import de.elmouddene.umrah.core.Secrets.Kind.NONE
import de.elmouddene.umrah.core.Secrets.Kind.NUMBER
import kotlin.test.Test
import kotlin.test.assertEquals

class SecretsTest {
    private val person = TripEntry("p", EntryKind.PERSON, title = "Papa")
    private val info = TripEntry("i", EntryKind.INFO, title = "Wohnung")
    private fun kind(label: String, value: String, icon: String, e: TripEntry = person, note: String = "") = Secrets.of(e, InfoField(label, value, note, icon))

    @Test fun `identity numbers are hidden, dates and names are not`() {
        assertEquals(NUMBER, kind("Reisepass Nummer", "X0000001", "id"))
        assertEquals(NUMBER, kind("Visum", "6000000000", "globe"))
        assertEquals(NUMBER, kind("Reiseversicherung", "Beispiel, Police 1234567890", "shield"))
        assertEquals(NUMBER, kind("Geburtsdatum", "01.01.1990", "cake"))
        assertEquals(NUMBER, kind("Stromzähler", "1EMH0000000000", "hash", info))
        assertEquals(NONE, kind("Krankenkasse", "Beispielkasse seit 01.01.2020", "shield"))
        assertEquals(NONE, kind("Geburtsort", "Musterstadt", "globe"))
        assertEquals(NONE, kind("Visum gültig", "01.01.2030 bis 01.01.2031", "date"))
        assertEquals(NONE, kind("Familienstand", "verheiratet", "heart"))
    }

    @Test fun `illness and medicine are hidden, also when still empty`() {
        assertEquals(HEALTH, kind("Beispielmittel", "2 × täglich", "syringe"))
        assertEquals(HEALTH, kind("Blutgruppe", "", "blood"))
        assertEquals(HEALTH, kind("Allergien", "keine", ""))
        assertEquals(HEALTH, kind("Körpergröße", "175 cm", "scale"))
        assertEquals(HEALTH, kind("Leber-Sprechstunde", "0000 0000000", "phone", info))
        assertEquals(NONE, kind("Kinderarzt", "0000 000000", "phone", info))
        assertEquals(NONE, kind("Kinderzahnarzt", "Praxis Beispiel", "health", info))
        assertEquals(NONE, kind("Akku", "Modell ABC12345", "info", info.copy(type = "LUGGAGE")))
        assertEquals(NONE, kind("Maße Rollstuhl", "60 cm", "scale", info))
    }

    @Test fun `what is needed at the counter stays visible`() {
        val flight = TripEntry("f", EntryKind.PLAN, title = "Flug")
        assertEquals(NONE, kind("Ticketnummern", "0650000000000", "ticket", flight))
        assertEquals(NONE, kind("Rollstuhlhilfe", "bestätigt", "wheelchair", flight))
        assertEquals(NONE, kind("Buchungsnummer", "250000000", "hash", flight))
        assertEquals(NONE, kind("Notfallnummer", "8000000000", "phone"))
        assertEquals("Ticket 0650000000000", Secrets.note(doc(DocCategory.TRAVEL, "Ticket 0650000000000")))
    }

    @Test fun `document notes keep the date`() {
        assertEquals("Nummer ••••••, gültig bis 17.09.2027", Secrets.note(doc(DocCategory.IDENTITY, "Nummer 6000000000, gültig bis 17.09.2027")))
    }

    @Test fun `a year tells two health documents apart, words stay hidden`() {
        assertEquals("2022", Secrets.note(doc(DocCategory.HEALTH, "2022")))
        assertEquals(Secrets.DOTS, Secrets.note(doc(DocCategory.HEALTH, "Beispiel 2022")))
        assertEquals(Secrets.DOTS, Secrets.note(doc(DocCategory.HEALTH, "6000000000")))
    }

    @Test fun `texts about health are hidden`() {
        assertEquals(true, Secrets.inText(TripEntry("c", EntryKind.CONTACT, title = "Gesundheit Papa", text = "Beispiel")))
        assertEquals(true, Secrets.inText(TripEntry("c", EntryKind.CONTACT, title = "Karte", text = "Medication: example")))
        assertEquals(true, Secrets.inText(TripEntry("c", EntryKind.CONTACT, title = "Karte", text = "الدواء: مثال")))
        assertEquals(false, Secrets.inText(TripEntry("c", EntryKind.CONTACT, title = "Hotel", text = "فندق المثال، مكة المكرمة")))
        assertEquals(false, Secrets.inText(TripEntry("n", EntryKind.NOTE, title = "Treffpunkt", text = "Vor Tor 79")))
    }

    private fun doc(c: DocCategory, note: String) = DocumentEntry("d", "Titel", "Papa", c, note, mimeType = MimeTypes.PDF, sizeBytes = 1, createdAt = 0, updatedAt = 0)
}
