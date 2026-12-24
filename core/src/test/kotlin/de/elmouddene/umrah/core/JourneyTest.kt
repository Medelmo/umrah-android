package de.elmouddene.umrah.core

import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class JourneyTest {
    private fun stop(id: String, date: String, time: String, city: City) = TripEntry(id, EntryKind.PLAN, title = id, date = date, time = time, city = city.name)
    private val trip = listOf(
        stop("a", "2030-05-01", "15:10", City.MUNICH), stop("b", "2030-05-01", "22:25", City.JEDDAH), stop("c", "2030-05-02", "01:00", City.MAKKAH),
        stop("d", "2030-05-06", "12:00", City.MADINAH), stop("e", "2030-05-10", "18:40", City.BAMBERG),
    )
    private fun at(s: String) = Journey.at(trip, Instant.parse(s))

    @Test fun countsDownThenDaysThenAfter() {
        assertEquals(Journey(Journey.Phase.BEFORE, 11, City.BAMBERG, City.MAKKAH), at("2030-04-20T10:00:00Z"))
        assertEquals(Journey(Journey.Phase.DURING, 1, City.BAMBERG, City.MAKKAH), at("2030-05-01T06:00:00Z"))
        assertEquals(Journey(Journey.Phase.DURING, 3, City.MAKKAH, City.MAKKAH), at("2030-05-03T10:00:00Z"))
        assertEquals(City.MADINAH, at("2030-05-06T09:00:00Z").city)
        assertEquals(Journey.Phase.AFTER, at("2030-05-12T09:00:00Z").phase)
        assertEquals(Journey.Phase.NONE, Journey.at(emptyList(), Instant.EPOCH).phase)
    }

    @Test fun prayerTimesFollowTheSunInMakkah() {
        val d = PrayerDay(City.MAKKAH, LocalDate.of(2027, 1, 20))
        println("Mekka 20.01.2027: " + Prayer.entries.joinToString { "${it.name} ${d.clock(it)}" })
        assertEquals(Prayer.entries.toList(), d.times.entries.sortedBy { it.value }.map { it.key })
        // Umm al-Qura: Ischa genau 90 Minuten nach Maghrib.
        assertTrue(abs(Duration.between(d.times[Prayer.MAGHRIB], d.times[Prayer.ISHA]).toMinutes() - 90) <= 1)
        assertEquals(0f, d.progress(d.times.getValue(Prayer.FAJR))); assertEquals(1f, d.progress(d.times.getValue(Prayer.ISHA)))
    }

    @Test fun afterIshaComesTomorrowsFajr() {
        val (p, t) = Journey.nextPrayer(City.MAKKAH, Instant.parse("2027-01-20T20:00:00Z"))
        assertEquals(Prayer.FAJR, p); assertEquals(LocalDate.of(2027, 1, 21), t.atZone(City.MAKKAH.zone).toLocalDate())
        assertEquals(Light.NIGHT, Journey.light(City.MAKKAH, Instant.parse("2027-01-20T20:00:00Z")))
        assertEquals(Light.DAY, Journey.light(City.MAKKAH, Instant.parse("2027-01-20T09:00:00Z")))
    }

    @Test fun oldPackagesWithoutNewFieldsStillRead() {
        val e = TripCodec.decode("""[{"id":"x","kind":"PLAN","title":"Alt","date":"2030-05-01"}]""").single()
        assertEquals("", e.type); assertTrue(e.fields.isEmpty())
        val p = TripEntry("p", EntryKind.PERSON, title = "Papa", fields = listOf(InfoField("Reisepass", "X0000001", "bis 01.05.2034")))
        assertEquals(p, TripCodec.decode(TripCodec.encode(listOf(p))).single())
    }
}
