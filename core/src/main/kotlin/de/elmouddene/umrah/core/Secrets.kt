package de.elmouddene.umrah.core

/**
 * Entscheidet, welche Angaben erst nach einem Tipp auf das Auge zu sehen sind. Es gibt dafuer kein eigenes Feld in den Daten:
 * So gilt es auch fuer alles, was schon eingelesen ist oder von Hand dazukommt.
 */
object Secrets {
    /** HEALTH verbirgt auch die Bezeichnung, denn "Metformin" sagt schon alles. NUMBER verbirgt nur den Wert. */
    enum class Kind { NONE, NUMBER, HEALTH }

    private val healthIcons = setOf("health", "heart", "syringe", "blood")
    private val bodyIcons = setOf("wheelchair", "scale")
    private val idIcons = setOf("id", "cake")
    private val openIcons = setOf("phone", "mobile", "mail", "map", "money", "time", "date")
    private val health = Regex(
        "gesundheit(?!skarte)|krank(?!enkasse|enversicher)|diagnos|medika|medikation|allerg|blutgruppe|blutdruck|hochdruck|diabet|hepat|impfung|therapie|behinder|pflegegrad|beschwerden|leber|gastro|onkolog|krebs|psych|asthma|schwanger|" +
            "health|disease|illness|medication|blood type|vaccin|disabilit|صح[ةي]|مرض|أمراض|دواء|أدوية|حساسية|فصيلة|سكري|لقاح|إعاقة",
        RegexOption.IGNORE_CASE,
    )
    private val harmless = Regex("familienstand|marital|الحالة|arzt|ärzt|praxis|doctor|طبيب", RegexOption.IGNORE_CASE)
    private val token = Regex("[\\p{L}\\p{N}]+")

    /** Nummer von Ausweis, Visum oder Police: mindestens 6 Zeichen am Stueck, davon 4 Ziffern. Datum und Telefon mit Trennzeichen fallen nicht darunter. */
    private fun isNumber(word: String) = word.length >= 6 && word.count { it.isDigit() } >= 4

    fun of(entry: TripEntry, f: InfoField): Kind = when {
        entry.kind == EntryKind.PLAN -> if ((f.icon == "id" || f.icon == "shield" || f.icon == "globe") && hasNumber(f.value)) Kind.NUMBER else Kind.NONE
        health.containsMatchIn(f.label) -> Kind.HEALTH
        harmless.containsMatchIn(f.label) -> Kind.NONE
        f.icon in healthIcons || (entry.kind == EntryKind.PERSON && f.icon in bodyIcons) -> Kind.HEALTH
        f.icon in idIcons && f.value.any { it.isDigit() } -> Kind.NUMBER
        // Typbezeichnungen von Geraeten sehen aus wie Nummern.
        f.icon !in openIcons && EntryType.of(entry) != EntryType.LUGGAGE && (hasNumber(f.value) || hasNumber(f.note)) -> Kind.NUMBER
        else -> Kind.NONE
    }

    fun hasNumber(text: String) = token.findAll(text).any { isNumber(it.value) }

    /** Freier Text einer Notiz oder Notfallkarte. */
    fun inText(entry: TripEntry) = entry.text.isNotBlank() && (health.containsMatchIn(entry.title) || health.containsMatchIn(entry.text) || (entry.kind == EntryKind.NOTE && hasNumber(entry.text)))

    /** Notiz an einem Dokument: Nur die Nummer wird ersetzt, "gueltig bis" bleibt lesbar. Tickets und Buchungen braucht man am Schalter. */
    fun note(d: DocumentEntry) = when (d.category) {
        DocCategory.IDENTITY, DocCategory.INSURANCE -> token.replace(d.note) { if (isNumber(it.value)) DOTS else it.value }
        // Jahr oder Datum verraet nichts und unterscheidet zwei Mutterpaesse.
        DocCategory.HEALTH -> if (d.note.none { it.isLetter() } && !hasNumber(d.note)) d.note else DOTS
        else -> d.note
    }

    const val DOTS = "••••••"
}
