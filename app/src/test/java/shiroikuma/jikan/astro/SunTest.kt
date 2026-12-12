package shiroikuma.jikan.astro

import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SunTest {
    private fun at(iso: String) = Instant.parse(iso).toEpochMilli()

    @Test fun quickAltitudeFollowsTheExactOne() {
        val places = listOf(35.68 to 139.77, 50.08 to 14.43, -33.87 to 151.21, 69.65 to 18.96, 0.0 to 0.0, -77.85 to 166.67)
        var worst = 0.0
        for (year in listOf(2000, 2026, 2050)) for (month in 1..12) for (hour in listOf(0, 5, 11, 17, 22)) {
            val t = ZonedDateTime.of(year, month, 11, hour, 20, 0, 0, ZoneId.of("UTC")).toInstant().toEpochMilli()
            for ((lat, lon) in places) worst = maxOf(worst, abs(Sun.altitude(t, lat, lon) - Sun.altitudeExact(t, lat, lon)))
        }
        assertTrue("worst difference $worst°", worst < 0.05)
    }

    @Test fun subsolarPointAtTheSolstices() {
        assertEquals(23.44, Sun.subsolar(at("2026-06-21T08:24:00Z"))[0], 0.02)
        assertEquals(-23.44, Sun.subsolar(at("2026-12-21T20:50:00Z"))[0], 0.02)
    }

    /** 国立天文台 暦計算室, 東京 (35°39′29″N 139°44′28″E), 2026-01-01: 日の出 6:51, 日の入り 16:38 JST. */
    @Test fun tokyoNewYearsDay() {
        val lat = 35.6581; val lon = 139.7411
        val midnight = at("2025-12-31T15:00:00Z")
        val rise = Sun.nextRise(midnight, lat, lon)!!
        val set = Sun.nextSet(midnight, lat, lon)!!
        assertEquals(at("2025-12-31T21:51:00Z").toDouble(), rise.toDouble(), 60_000.0)
        assertEquals(at("2026-01-01T07:38:00Z").toDouble(), set.toDouble(), 60_000.0)
    }

    @Test fun polarNightAndMidnightSun() {
        // Tromsø: no sunrise within a day at the winter solstice, no sunset at the summer one.
        assertNull(Sun.nextRise(at("2026-12-21T00:00:00Z"), 69.65, 18.96))
        assertNull(Sun.nextSet(at("2026-06-21T00:00:00Z"), 69.65, 18.96))
        assertNotNull(Sun.nextRise(at("2026-03-20T00:00:00Z"), 69.65, 18.96))
    }
}
