package shiroikuma.jikan.jtext

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

class JapaneseTextTest {

    @Test fun numerals() {
        assertEquals("〇", JapaneseText.numeral(0))
        assertEquals("一", JapaneseText.numeral(1))
        assertEquals("十", JapaneseText.numeral(10))
        assertEquals("十二", JapaneseText.numeral(12))
        assertEquals("二十", JapaneseText.numeral(20))
        assertEquals("五十九", JapaneseText.numeral(59))
        assertEquals("百", JapaneseText.numeral(100))
        assertEquals("百五", JapaneseText.numeral(105))
        assertEquals("三百六十五", JapaneseText.numeral(365))
        assertEquals("千", JapaneseText.numeral(1000))
        assertEquals("二千二十六", JapaneseText.numeral(2026))
        assertEquals("九千九百九十九", JapaneseText.numeral(9999))
        assertEquals("10000", JapaneseText.numeral(10000))
        assertEquals("二〇二六", JapaneseText.digitByDigit(2026))
    }

    @Test fun clockReadings() {
        assertEquals("午前六時四十五分", JapaneseText.clock(LocalTime.of(6, 45)))
        assertEquals("午後二時五十三分", JapaneseText.clock(LocalTime.of(14, 53)))
        assertEquals("午前九時半", JapaneseText.clock(LocalTime.of(9, 30)))
        assertEquals("午前九時", JapaneseText.clock(LocalTime.of(9, 0)))
        assertEquals("正午", JapaneseText.clock(LocalTime.of(12, 0)))
        assertEquals("正午半", JapaneseText.clock(LocalTime.of(12, 30)))
        assertEquals("正子", JapaneseText.clock(LocalTime.of(0, 0)))
        assertEquals("正子半", JapaneseText.clock(LocalTime.of(0, 30)))
        assertEquals("午前十二時五分", JapaneseText.clock(LocalTime.of(0, 5)))
        assertEquals("午後十二時五分", JapaneseText.clock(LocalTime.of(12, 5)))
        assertEquals("午後十一時五十九分", JapaneseText.clock(LocalTime.of(23, 59)))
    }

    @Test fun clockWithSecondsKeepsItsShape() {
        assertEquals("午後十二時〇分〇秒", JapaneseText.clock(LocalTime.of(12, 0, 0), seconds = true))
        assertEquals("午前九時三十分七秒", JapaneseText.clock(LocalTime.of(9, 30, 7), seconds = true))
    }

    @Test fun clockInAZone() {
        // 2026-12-11 23:00 UTC is 08:00 on the 12th in Tokyo and 18:00 on the 11th in New York
        val instant = Instant.parse("2026-12-11T23:00:00Z")
        assertEquals("午前八時", JapaneseText.clock(instant, ZoneId.of("Asia/Tokyo")))
        assertEquals("午後六時", JapaneseText.clock(instant, ZoneId.of("America/New_York")))
        assertEquals("午前四時半", JapaneseText.clock(instant, ZoneId.of("Asia/Kolkata")))
    }

    @Test fun clock24() {
        assertEquals("十四時五十三分", JapaneseText.clock24(LocalTime.of(14, 53)))
        assertEquals("零時五分", JapaneseText.clock24(LocalTime.of(0, 5)))
        assertEquals("七時", JapaneseText.clock24(LocalTime.of(7, 0)))
        assertEquals("七時〇分九秒", JapaneseText.clock24(LocalTime.of(7, 0, 9), seconds = true))
    }

    @Test fun durations() {
        assertEquals("零秒", JapaneseText.duration(0))
        assertEquals("六秒", JapaneseText.duration(6))
        assertEquals("三分半", JapaneseText.duration(210))
        assertEquals("六分四十三秒", JapaneseText.duration(403))
        assertEquals("一時間半", JapaneseText.duration(5400))
        assertEquals("一時間", JapaneseText.duration(3600))
        assertEquals("二時間五分", JapaneseText.duration(7500))
        assertEquals("一時間三十分五秒", JapaneseText.duration(5405))
    }

    @Test fun dates() {
        val d = LocalDate.of(2026, 12, 12)
        assertEquals("十二月十二日", JapaneseText.monthDay(d))
        assertEquals("二千二十六年十二月十二日（土曜日）", JapaneseText.westernDate(d))
        assertEquals("二〇二六年十二月十二日", JapaneseText.westernDate(d, withWeekday = false, digitYear = true))
        assertEquals("令和八年十二月十二日（土曜日）", JapaneseText.imperialDate(d))
    }

    @Test fun eraBoundaries() {
        assertEquals("令和元年五月一日", JapaneseText.imperialDate(LocalDate.of(2019, 5, 1), false))
        assertEquals("平成三十一年四月三十日", JapaneseText.imperialDate(LocalDate.of(2019, 4, 30), false))
        assertEquals("平成元年一月八日", JapaneseText.imperialDate(LocalDate.of(1989, 1, 8), false))
        assertEquals("昭和六十四年一月七日", JapaneseText.imperialDate(LocalDate.of(1989, 1, 7), false))
        assertEquals("昭和元年十二月二十五日", JapaneseText.imperialDate(LocalDate.of(1926, 12, 25), false))
        assertEquals("大正十五年十二月二十四日", JapaneseText.imperialDate(LocalDate.of(1926, 12, 24), false))
        assertEquals("大正元年七月三十日", JapaneseText.imperialDate(LocalDate.of(1912, 7, 30), false))
        assertEquals("明治四十五年七月二十九日", JapaneseText.imperialDate(LocalDate.of(1912, 7, 29), false))
        assertEquals("明治六年一月一日", JapaneseText.imperialDate(LocalDate.of(1873, 1, 1), false))
        assertNull(JapaneseText.imperialDate(LocalDate.of(1872, 12, 31), false))
    }
}
