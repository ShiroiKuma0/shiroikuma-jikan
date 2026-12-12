package shiroikuma.jikan.koyomi

import java.time.ZonedDateTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import shiroikuma.jikan.astro.Sky

class FuteijiTest {
    private val h = 3_600_000L

    // A day from 6:00 to 18:00: every part is two hours, as at an equinox in the tables.
    @Test fun equalDayBellsFallOnEvenHours() = assertEquals(listOf(6L, 8, 10, 12, 14, 16), Futeiji.bells(6 * h, 18 * h).map { it / h })

    @Test fun noonIsNineAndTheMiddleOfUma() {
        val m = Futeiji.at(12 * h, 6 * h, 18 * h, night = false)
        assertEquals(9, m.bell); assertEquals("昼九つ", m.bellName); assertEquals("午", m.signName); assertEquals(3, m.quarter)
    }

    // With the bell in the middle, 午 runs from 11:00 to 13:00: 11:10 is its first quarter, 10:50 the last of 巳.
    @Test fun signChangesHalfwayBetweenBells() {
        val late = Futeiji.at(11 * h + 600_000, 6 * h, 18 * h, night = false)
        assertEquals("午", late.signName); assertEquals(1, late.quarter); assertEquals(4, late.bell)
        val early = Futeiji.at(10 * h + 50 * 60_000, 6 * h, 18 * h, night = false)
        assertEquals("巳", early.signName); assertEquals(4, early.quarter)
    }

    @Test fun bellAsStartKeepsTheSignForTheWholePart() {
        val m = Futeiji.at(13 * h + 50 * 60_000, 6 * h, 18 * h, night = false, bellIsStart = true)
        assertEquals("午", m.signName); assertEquals(4, m.quarter)
    }

    // 丑三つ: with a night from 18:00 to 6:00 and the bell in the middle, 丑 runs from 1:00 to 3:00 and its third quarter from 2:00 to 2:30.
    @Test fun ushiMitsu() {
        val m = Futeiji.at(24 * h + 2 * h + 600_000, 18 * h, 30 * h, night = true)
        assertEquals("丑", m.signName); assertEquals(3, m.quarter); assertEquals("夜八つ", m.bellName)
    }

    @Test fun midnightIsNineAndNe() {
        val m = Futeiji.at(24 * h, 18 * h, 30 * h, night = true)
        assertEquals(9, m.bell); assertEquals("子", m.signName)
    }

    // A summer day of 15 hours: parts of 2 h 30 min by day and 1 h 30 min by night.
    @Test fun unequalParts() {
        assertEquals(2.5 * h, Futeiji.at(10 * h, 4 * h + h / 2, 19 * h + h / 2, night = false).unitMillis, 1.0)
        assertEquals(1.5 * h, Futeiji.at(22 * h, 19 * h + h / 2, 28 * h + h / 2, night = true).unitMillis, 1.0)
    }

    // 明け六つ in Tokyo at the March equinox: the sun 7°21′40″ below the horizon is a little over half an hour before sunrise.
    @Test fun dawnInTokyoIsAboutHalfAnHourBeforeSunrise() {
        val start = ZonedDateTime.of(2026, 3, 20, 0, 0, 0, 0, ZoneId.of("Asia/Tokyo")).toInstant().toEpochMilli()
        val dawn = Sky.sunAt(start, 35.6895, 139.6917, Futeiji.ALTITUDE, rising = true)!!
        val rise = Sky.riseSet(false, start, 35.6895, 139.6917, rising = true)!!
        val minutes = (rise - dawn) / 60_000
        assertTrue("minutes before sunrise: $minutes", minutes in 28..40)
    }

    // The full moon of 2026-03-03 (11:38 UTC in 国立天文台's 暦要項, 20:38 JST) and the December solstice of 2026 (2026-12-21 20:50 UTC, 22日 5:50 JST).
    @Test fun fullMoonAndSolsticeAgainstThePublishedTimes() {
        val from = ZonedDateTime.of(2026, 2, 25, 0, 0, 0, 0, ZoneId.of("UTC")).toInstant().toEpochMilli()
        val full = Sky.nextMoonPhase(from, 180.0)!!
        val published = ZonedDateTime.of(2026, 3, 3, 11, 38, 0, 0, ZoneId.of("UTC")).toInstant().toEpochMilli()
        assertTrue("full moon off by ${(full - published) / 60_000} min", kotlin.math.abs(full - published) < 2 * 60_000)
        val solstice = ZonedDateTime.of(2026, 12, 21, 20, 50, 0, 0, ZoneId.of("UTC")).toInstant().toEpochMilli()
        assertTrue("solstice off by ${(Sky.seasonsOf(2026)[3] - solstice) / 60_000} min", kotlin.math.abs(Sky.seasonsOf(2026)[3] - solstice) < 2 * 60_000)
    }
}
