package de.elmouddene.umrah.core

import kotlin.test.*

class GuideTest {
    private val arabic = Regex("[\\u0600-\\u06FF]")
    private val easternDigits = Regex("[\\u0660-\\u0669\\u06F0-\\u06F9]")
    private fun texts() = Guide.steps.flatMap { s -> listOf(s.title, s.short) + s.actions + s.tips.map { it.text } + s.duas.flatMap { listOf(it.occasion, it.source) } }

    @Test fun `steps are complete and in the order of the rites`() {
        assertEquals(listOf("ihram", "miqat", "haram", "tawaf", "maqam", "zamzam", "sai", "hair"), Guide.steps.map { it.id })
        Guide.steps.forEach { assertTrue(it.actions.isNotEmpty() && it.sources.isNotEmpty(), it.id) }
    }

    @Test fun `every text exists in both languages with western digits`() {
        texts().forEach {
            assertTrue(it.de.isNotBlank() && arabic.containsMatchIn(it.ar), it.de)
            assertFalse(easternDigits.containsMatchIn(it.ar), it.ar)
            assertFalse(arabic.containsMatchIn(it.de.replace("\uFDFA", "")), it.de)
        }
    }

    @Test fun `every dua has wording, transcription, meaning and source`() {
        val duas = Guide.steps.flatMap { it.duas }
        assertTrue(duas.size >= 7)
        duas.forEach {
            assertTrue(arabic.containsMatchIn(it.arabic) && it.latin.isNotBlank() && it.meaning.isNotBlank())
            assertTrue(it.source.de.isNotBlank())
        }
    }

    @Test fun `counter stays between 0 and 7`() {
        var c = RoundCounter(); assertEquals(c, c.back())
        repeat(9) { c = c.next() }
        assertTrue(c.complete); assertEquals(0, c.left); assertEquals(6, c.back().done)
        assertEquals(7, RoundCounter.of(99).done); assertEquals(0, RoundCounter.of(-3).done)
    }

    @Test fun `sai ends at marwa`() {
        assertFalse(RoundCounter(0).atMarwa); assertTrue(RoundCounter(1).atMarwa); assertFalse(RoundCounter(2).atMarwa)
        assertTrue(RoundCounter(RoundCounter.TOTAL).atMarwa)
    }
}
