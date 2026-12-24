package de.elmouddene.umrah.core

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer

/** ITEM gehoert ueber [TripEntry.parent] zu einer LIST. Alle anderen stehen fuer sich. PERSON und INFO (Wohnung, Geld, Internet) leben von [TripEntry.fields]. */
@Serializable
enum class EntryKind { PLAN, LIST, ITEM, NOTE, CONTACT, PERSON, INFO }

/** Eine Angabe mit Bezeichnung, etwa "Reisepass" und seine Nummer. [note] ist der kleine Zusatz darunter, [open] heisst: noch zu klaeren. */
@Serializable
data class InfoField(val label: String, val value: String = "", val note: String = "", val icon: String = "", val open: Boolean = false)

/**
 * Ein Eintrag aus Plan, Listen, Notizen oder Notfallkarte. Eine gemeinsame Form haelt Speichern, Uebertragen und Erweitern einfach.
 * Vorlagen haben einen leeren [title]: Der Text kommt dann aus [Templates] und folgt der App-Sprache, bis ihn jemand aendert.
 */
@Serializable
data class TripEntry(
    val id: String,
    val kind: EntryKind,
    val parent: String = "",
    val title: String = "",
    val text: String = "",
    /** ISO-Datum und Uhrzeit am Ort des Geschehens, ohne Zeitzone. Leer = offen. */
    val date: String = "",
    val time: String = "",
    val place: String = "",
    val phone: String = "",
    /** Art fuer Symbol und Darstellung, siehe [EntryType]. Unbekanntes bleibt erhalten und bekommt das allgemeine Symbol. */
    val type: String = "",
    /** Ende, etwa Ankunft oder Check-out. */
    val endDate: String = "",
    val endTime: String = "",
    val from: String = "",
    val to: String = "",
    /** Name aus [City]: Ab diesem Eintrag ist die Familie dort. */
    val city: String = "",
    val fields: List<InfoField> = emptyList(),
    /** ids zugehoeriger Dokumente. */
    val docs: List<String> = emptyList(),
    val done: Boolean = false,
    /** Nur CONTACT: ohne Entsperren sichtbar. Muss ausdruecklich eingeschaltet werden. */
    val public: Boolean = false,
    val rank: Int = 0,
    /** Geloeschte bleiben leer erhalten, damit ein altes Reservepaket sie nicht zurueckbringt. */
    val deleted: Boolean = false,
    val updatedAt: Long = 0,
) {
    fun title(arabic: Boolean) = title.ifBlank { Templates.text(id)?.get(arabic).orEmpty() }
}

/** Arten von Eintraegen. Eine neue Art braucht nur diese Zeile und ein Symbol in der App. */
enum class EntryType { FLIGHT, TRAIN, TAXI, HOTEL, MOSQUE, FOOD, VISIT, HEALTH, HELP, TASK, HOME, MONEY, PHONE, LUGGAGE, INFO;
    companion object { fun of(e: TripEntry) = entries.firstOrNull { it.name == e.type } }
}

object TripCodec {
    private val serializer = ListSerializer(TripEntry.serializer())
    fun encode(entries: List<TripEntry>) = DocumentVault.json.encodeToString(serializer, entries)
    fun decode(s: String?): List<TripEntry> = if (s.isNullOrBlank()) emptyList() else runCatching { DocumentVault.json.decodeFromString(serializer, s) }.getOrDefault(emptyList())
}

fun List<TripEntry>.of(kind: EntryKind) = filter { it.kind == kind && !it.deleted }.sortedWith(compareBy({ it.rank }, { it.updatedAt }, { it.id }))
/** Gesundheitsthemen mit dem Namen einer Person im Titel, etwa "Impfungen Kind 1". Sie gehoeren zur Person statt in die allgemeine Liste. */
fun List<TripEntry>.healthOf(person: String): List<TripEntry> {
    if (person.isBlank()) return emptyList()
    val name = Regex("(?<![\\p{L}\\p{N}])" + Regex.escape(person.trim()) + "(?![\\p{L}\\p{N}])", RegexOption.IGNORE_CASE)
    return of(EntryKind.INFO).filter { EntryType.of(it) == EntryType.HEALTH && name.containsMatchIn(it.title) }
}
fun List<TripEntry>.itemsOf(listId: String) = of(EntryKind.ITEM).filter { it.parent == listId }

object Plan {
    fun date(e: TripEntry): LocalDate? = runCatching { LocalDate.parse(e.date) }.getOrNull()
    fun time(e: TripEntry): LocalTime? = runCatching { LocalTime.parse(e.time) }.getOrNull()

    /** Nach Tag und Uhrzeit. Ohne Uhrzeit steht ein Eintrag am Anfang des Tages, ohne Datum ganz am Ende (Schluessel null). */
    fun byDay(entries: List<TripEntry>): List<Pair<LocalDate?, List<TripEntry>>> = entries.of(EntryKind.PLAN)
        .sortedWith(compareBy(nullsLast<LocalDate>()) { e: TripEntry -> date(e) }.thenBy(nullsFirst<LocalTime>()) { time(it) }.thenBy { it.rank })
        .groupBy { date(it) }.toList()

    /** Die naechsten offenen Termine ab heute. Ein nicht abgehakter Termin von heute bleibt stehen, auch wenn die Uhrzeit vorbei ist. */
    fun next(entries: List<TripEntry>, today: LocalDate, max: Int = 3): List<TripEntry> =
        byDay(entries).filter { (d, _) -> d != null && d >= today }.flatMap { it.second }.filterNot { it.done }.take(max)

    /** Offene Termine fuer die Startseite. Heute zaehlt die Uhr: Ein Termin faellt nach seinem Ende weg, ohne Ende nach zwei Stunden. */
    fun upcoming(entries: List<TripEntry>, now: LocalDateTime): List<TripEntry> = next(entries, now.toLocalDate(), Int.MAX_VALUE).filter { e ->
        val start = time(e)?.let { date(e)!!.atTime(it) } ?: return@filter EntryType.of(e) != EntryType.TASK
        val end = runCatching { LocalDate.parse(e.endDate.ifBlank { e.date }).atTime(LocalTime.parse(e.endTime)) }.getOrNull() ?: start
        EntryType.of(e) != EntryType.TASK && now < (if (EntryType.of(e) == EntryType.HOTEL) start else end).plusHours(if (end == start || EntryType.of(e) == EntryType.HOTEL) 2 else 0)
    }

    /** Offene Aufgaben: erst mit Datum, auch ueberfaellige, dann die ohne. */
    fun tasks(entries: List<TripEntry>): List<TripEntry> = byDay(entries).flatMap { it.second }.filter { !it.done && EntryType.of(it) == EntryType.TASK }
}
