package shiroikuma.jikan.astro

import java.io.File
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SkyTest {
    private fun start(date: LocalDate, zone: String) = date.atStartOfDay(ZoneId.of(zone)).toInstant().toEpochMilli()

    // 東京の日出入 of 暦要項 2026 (国立天文台, fetched 2026-12-12), every tenth day of the year, given in whole minutes
    // for 139°44′28.9″E 35°39′29.2″N: within a minute and a half of each.
    @Test fun tokyo2026AgainstRekiyoko() {
        val lines = File("src/test/resources/astro/tokyo_2026.tsv").readLines().filter { it.isNotBlank() }
        assertEquals(37, lines.size)
        val lat = 35.0 + 39 / 60.0 + 29.1572 / 3600; val lon = 139.0 + 44 / 60.0 + 28.8869 / 3600
        for (line in lines) {
            val (d, rise, set) = line.split('\t')
            val from = start(LocalDate.parse(d), "Asia/Tokyo")
            fun off(found: Long?, clock: String): Double { assertNotNull(d, found); return abs(found!! - (from + LocalTime.parse(clock).toSecondOfDay() * 1000L)) / 1000.0 }
            assertTrue("$d rise", off(Sky.riseSet(false, from, lat, lon, true), rise) <= 90)
            assertTrue("$d set", off(Sky.riseSet(false, from, lat, lon, false), set) <= 90)
        }
    }

    // A town far north, Tromsø (69.65°N 18.96°E): no sunrise on the day of the December solstice, no sunset on that
    // of June. In December the sun still comes within 7°21′40″ of the horizon, so the unequal hours have a dawn and a
    // dusk there; in June it never goes that deep, and they have none.
    @Test fun highLatitude() {
        val lat = 69.65; val lon = 18.96
        val december = start(LocalDate.of(2026, 12, 21), "Europe/Oslo"); val june = start(LocalDate.of(2026, 6, 21), "Europe/Oslo")
        assertNull(Sky.riseSet(false, december, lat, lon, true))
        assertNull(Sky.riseSet(false, june, lat, lon, false))
        val dawn = Sky.sunAt(december, lat, lon, -(7 + 21 / 60.0 + 40 / 3600.0), true); val dusk = Sky.sunAt(december, lat, lon, -(7 + 21 / 60.0 + 40 / 3600.0), false)
        assertNotNull(dawn); assertNotNull(dusk)
        assertTrue((dusk!! - dawn!!) in 1..6 * 3_600_000L)
        assertNull(Sky.sunAt(june, lat, lon, -(7 + 21 / 60.0 + 40 / 3600.0), true))
    }
}
