package de.elmouddene.umrah.core

import java.time.LocalDate
import java.time.LocalTime
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer

/** ITEM gehoert ueber [TripEntry.parent] zu einer LIST. Alle anderen stehen fuer sich. */
@Serializable
enum class EntryKind { PLAN, LIST, ITEM, NOTE, CONTACT }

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

object TripCodec {
    private val serializer = ListSerializer(TripEntry.serializer())
    fun encode(entries: List<TripEntry>) = DocumentVault.json.encodeToString(serializer, entries)
    fun decode(s: String?): List<TripEntry> = if (s.isNullOrBlank()) emptyList() else runCatching { DocumentVault.json.decodeFromString(serializer, s) }.getOrDefault(emptyList())
}

fun List<TripEntry>.of(kind: EntryKind) = filter { it.kind == kind && !it.deleted }.sortedWith(compareBy({ it.rank }, { it.updatedAt }, { it.id }))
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
}
