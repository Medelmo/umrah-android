package de.elmouddene.umrah.core

import java.text.Normalizer

/** Suche ohne Ruecksicht auf Gross/Klein, Umlaute, Akzente und arabische Schreibvarianten. Alle Woerter muessen vorkommen. */
object DocumentSearch {
    fun filter(
        docs: List<DocumentEntry>, query: String = "", person: String? = null, category: DocCategory? = null,
        extra: (DocumentEntry) -> String = { "" },
    ): List<DocumentEntry> {
        val words = fold(query).split(' ').filter { it.isNotEmpty() }
        return docs.filter { d ->
            (person == null || d.person == person) && (category == null || d.category == category) && run {
                val hay = fold((listOf(d.title, d.person, d.note, extra(d)) + d.tags + d.fields.values).joinToString(" "))
                words.all { it in hay }
            }
        }.sortedWith(compareByDescending<DocumentEntry> { it.pinned }.thenBy { it.category }.thenBy { fold(it.title) }.thenBy { fold(it.person) })
    }

    internal fun fold(s: String): String =
        Normalizer.normalize(s.lowercase().replace("ä", "ae").replace("ö", "oe").replace("ü", "ue").replace("ß", "ss"), Normalizer.Form.NFD)
            .replace(marks, "").replace('أ', 'ا').replace('إ', 'ا').replace('آ', 'ا').replace('ى', 'ي').replace('ة', 'ه')
            .replace(spaces, " ").trim()

    private val marks = Regex("[\\p{Mn}\\u0640]")
    private val spaces = Regex("\\s+")
}
