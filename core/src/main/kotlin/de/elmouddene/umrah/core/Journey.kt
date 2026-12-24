package de.elmouddene.umrah.core

import com.batoulapps.adhan.CalculationMethod
import com.batoulapps.adhan.Coordinates
import com.batoulapps.adhan.PrayerTimes
import com.batoulapps.adhan.data.DateComponents
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/** Orte der Reise mit Koordinaten fuer Gebetszeiten und Tageslicht. */
enum class City(val label: Bi, val latitude: Double, val longitude: Double, zone: String) {
    BAMBERG(Bi("Bamberg", "بامبرغ"), 49.8988, 10.9028, "Europe/Berlin"),
    MUNICH(Bi("München", "ميونخ"), 48.1372, 11.5756, "Europe/Berlin"),
    JEDDAH(Bi("Dschidda", "جدة"), 21.5433, 39.1728, "Asia/Riyadh"),
    MAKKAH(Bi("Mekka", "مكة"), 21.4225, 39.8262, "Asia/Riyadh"),
    MADINAH(Bi("Medina", "المدينة"), 24.4672, 39.6112, "Asia/Riyadh");

    val zone: ZoneId = ZoneId.of(zone)
    val saudi get() = zone.id == "Asia/Riyadh"

    companion object { fun of(name: String) = entries.firstOrNull { it.name == name } }
}

enum class Prayer(val label: Bi) {
    FAJR(Bi("Fadschr", "الفجر")), DHUHR(Bi("Dhuhr", "الظهر")), ASR(Bi("Asr", "العصر")), MAGHRIB(Bi("Maghrib", "المغرب")), ISHA(Bi("Ischa", "العشاء"))
}

/** Gebetszeiten eines Tages, offline berechnet. Vor Ort zaehlt der Gebetsruf, er kann um Minuten abweichen. */
class PrayerDay(val city: City, val date: LocalDate) {
    private val raw = PrayerTimes(
        Coordinates(city.latitude, city.longitude), DateComponents(date.year, date.monthValue, date.dayOfMonth),
        // Saudi-Arabien rechnet amtlich nach Umm al-Qura (Ischa 90 Minuten nach Maghrib), Europa meist nach der Muslim World League.
        (if (city.saudi) CalculationMethod.UMM_AL_QURA else CalculationMethod.MUSLIM_WORLD_LEAGUE).parameters,
    )
    val sunrise: Instant = raw.sunrise.toInstant()
    val times: Map<Prayer, Instant> = mapOf(
        Prayer.FAJR to raw.fajr, Prayer.DHUHR to raw.dhuhr, Prayer.ASR to raw.asr, Prayer.MAGHRIB to raw.maghrib, Prayer.ISHA to raw.isha,
    ).mapValues { it.value.toInstant() }

    fun clock(p: Prayer): String = times.getValue(p).atZone(city.zone).toLocalTime().truncatedTo(ChronoUnit.MINUTES).toString()

    /** Fortschritt zwischen Fadschr (0) und Ischa (1). */
    fun progress(at: Instant): Float {
        val a = times.getValue(Prayer.FAJR).epochSecond; val b = times.getValue(Prayer.ISHA).epochSecond
        return ((at.epochSecond - a).toFloat() / (b - a)).coerceIn(0f, 1f)
    }
}

enum class Light { DAWN, DAY, DUSK, NIGHT }

/** Wo die Familie gerade ist und was auf der Startseite oben steht. */
data class Journey(val phase: Phase, val days: Int, val city: City, val target: City) {
    enum class Phase { NONE, BEFORE, DURING, AFTER }

    companion object {
        fun at(entries: List<TripEntry>, now: Instant): Journey {
            val stops = entries.of(EntryKind.PLAN).mapNotNull { e ->
                val c = City.of(e.city) ?: return@mapNotNull null
                val d = Plan.date(e) ?: return@mapNotNull null
                Triple(d.atTime(Plan.time(e) ?: LocalTime.NOON).atZone(c.zone).toInstant(), d, c)
            }.sortedBy { it.first }
            val here = stops.lastOrNull { it.first <= now }?.third ?: City.BAMBERG
            val target = stops.firstOrNull { it.third == City.MAKKAH }?.third ?: stops.firstOrNull { it.third.saudi }?.third ?: City.MAKKAH
            val start = stops.firstOrNull() ?: return Journey(Phase.NONE, 0, here, target)
            val today = now.atZone(here.zone).toLocalDate()
            val end = stops.last().second
            return when {
                today < start.second -> Journey(Phase.BEFORE, ChronoUnit.DAYS.between(today, start.second).toInt(), here, target)
                today > end -> Journey(Phase.AFTER, ChronoUnit.DAYS.between(end, today).toInt(), here, target)
                else -> Journey(Phase.DURING, ChronoUnit.DAYS.between(start.second, today).toInt() + 1, here, target)
            }
        }

        fun day(city: City, now: Instant) = PrayerDay(city, now.atZone(city.zone).toLocalDate())

        /** Das naechste Gebet, nach Ischa das Fadschr des naechsten Tages. */
        fun nextPrayer(city: City, now: Instant): Pair<Prayer, Instant> {
            val today = day(city, now)
            return today.times.entries.firstOrNull { it.value > now }?.toPair()
                ?: (Prayer.FAJR to PrayerDay(city, today.date.plusDays(1)).times.getValue(Prayer.FAJR))
        }

        fun light(city: City, now: Instant): Light {
            val d = day(city, now); val sunset = d.times.getValue(Prayer.MAGHRIB)
            return when {
                now < d.sunrise.minus(50, ChronoUnit.MINUTES) || now > sunset.plus(40, ChronoUnit.MINUTES) -> Light.NIGHT
                now < d.sunrise.plus(40, ChronoUnit.MINUTES) -> Light.DAWN
                now > sunset.minus(50, ChronoUnit.MINUTES) -> Light.DUSK
                else -> Light.DAY
            }
        }
    }
}
