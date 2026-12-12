package shiroikuma.jikan.koyomi

import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import shiroikuma.jikan.astro.Sky

class KoyomiTest {
    private val jst = ZoneId.of("Asia/Tokyo")
    private fun at(y: Int, mo: Int, d: Int, h: Int, mi: Int) = LocalDateTime.of(y, mo, d, h, mi).atZone(jst).toInstant().toEpochMilli()
    private fun day(y: Int, m: Int, d: Int) = LocalDate.of(y, m, d)

    // 国立天文台 暦要項, 令和8年 (2026), 二十四節気: every one of the 24, to the published minute.
    @Test fun sekki2026AgainstRekiyoko() {
        val published = listOf(at(2026, 1, 5, 17, 23), at(2026, 1, 20, 10, 45), at(2026, 2, 4, 5, 2), at(2026, 2, 19, 0, 52), at(2026, 3, 5, 22, 59), at(2026, 3, 20, 23, 46),
            at(2026, 4, 5, 3, 40), at(2026, 4, 20, 10, 39), at(2026, 5, 5, 20, 49), at(2026, 5, 21, 9, 37), at(2026, 6, 6, 0, 48), at(2026, 6, 21, 17, 25),
            at(2026, 7, 7, 10, 57), at(2026, 7, 23, 4, 13), at(2026, 8, 7, 20, 43), at(2026, 8, 23, 11, 19), at(2026, 9, 7, 23, 41), at(2026, 9, 23, 9, 5),
            at(2026, 10, 8, 15, 29), at(2026, 10, 23, 18, 38), at(2026, 11, 7, 18, 52), at(2026, 11, 22, 16, 23), at(2026, 12, 7, 11, 53), at(2026, 12, 22, 5, 50))
        Koyomi.sekki(2026).forEachIndexed { i, t -> assertTrue("${Koyomi.SEKKI[i]} off by ${(t - published[i]) / 1000} s", abs(t - published[i]) <= 90_000) }
    }

    // 暦要項 令和7年 (2025): the four whose minute lies close to midnight decide a calendar day.
    @Test fun sekki2025NearMidnight() {
        val s = Koyomi.sekki(2025)
        assertTrue(abs(s[2] - at(2025, 2, 3, 23, 10)) <= 90_000)      // 立春 on February 3rd, hence 節分 on the 2nd
        assertTrue(abs(s[23] - at(2025, 12, 22, 0, 3)) <= 90_000)     // 冬至 three minutes into the 22nd
        assertEquals(2, Koyomi.sekkiOn(day(2025, 2, 3).toEpochDay()))
        assertEquals(23, Koyomi.sekkiOn(day(2025, 12, 22).toEpochDay()))
    }

    // 暦要項 令和8年 (2026), 朔弦望: the thirteen 朔, to the published minute.
    @Test fun newMoons2026AgainstRekiyoko() {
        val published = listOf(at(2026, 1, 19, 4, 52), at(2026, 2, 17, 21, 1), at(2026, 3, 19, 10, 23), at(2026, 4, 17, 20, 52), at(2026, 5, 17, 5, 1), at(2026, 6, 15, 11, 54),
            at(2026, 7, 14, 18, 44), at(2026, 8, 13, 2, 37), at(2026, 9, 11, 12, 27), at(2026, 10, 11, 0, 50), at(2026, 11, 9, 16, 2), at(2026, 12, 9, 9, 52))
        var from = at(2026, 1, 1, 0, 0)
        published.forEach { p -> val t = Sky.nextMoonPhase(from, 0.0)!!; assertTrue("朔 off by ${(t - p) / 1000} s", abs(t - p) <= 90_000); from = t + 86_400_000 }
    }

    // The first day of 旧暦 in Japan. 2027 and 2028 are a day later than in China, because 朔 falls just after midnight in Japan.
    @Test fun lunarNewYearInJapan() {
        listOf(day(2020, 1, 25), day(2021, 2, 12), day(2022, 2, 1), day(2023, 1, 22), day(2024, 2, 10), day(2025, 1, 29), day(2026, 2, 17), day(2027, 2, 7), day(2028, 1, 27), day(2029, 2, 13), day(2030, 2, 3)).forEach {
            assertEquals("$it", Koyomi.Kyureki(it.year, 1, false, 1, Koyomi.kyureki(it).monthLength), Koyomi.kyureki(it))
            val eve = Koyomi.kyureki(it.minusDays(1))
            assertEquals("eve of $it", 12, eve.month); assertEquals(it.year - 1, eve.year)
        }
    }

    // Leap months of 旧暦 in Japan; 2012 (閏3月) and 2017 (閏5月) differ from the Chinese calendar, 2033 is the 天保暦's hard case.
    @Test fun leapMonths() {
        val expected = mapOf(2001 to 4, 2004 to 2, 2006 to 7, 2009 to 5, 2012 to 3, 2014 to 9, 2017 to 5, 2020 to 4, 2023 to 2, 2025 to 6, 2028 to 5, 2031 to 3, 2033 to 11, 2036 to 6, 2039 to 5)
        for (year in 2000..2040) {
            val leaps = HashSet<Int>()
            var d = day(year, 1, 1).plusMonths(1)
            // Every day from February of the year to January of the next, by the year 旧暦 counts with.
            while (d.isBefore(day(year + 1, 3, 1))) { val k = Koyomi.kyureki(d); if (k.leap && k.year == year) leaps += k.month; d = d.plusDays(1) }
            assertEquals("$year", setOfNotNull(expected[year]), leaps)
        }
    }

    // Months are 29 or 30 days and follow each other without a gap, over 1900–2050.
    @Test fun monthsAreWhole() {
        var d = day(1900, 2, 1)
        var before = Koyomi.kyureki(d)
        while (d.year <= 2050) {
            d = d.plusDays(1)
            val k = Koyomi.kyureki(d)
            assertTrue("$d $k", k.monthLength == 29 || k.monthLength == 30)
            if (k.day == 1) assertEquals("$d", before.monthLength, before.day) else assertEquals("$d", before.day + 1, k.day)
            if (k.day == 1 && !k.leap) assertEquals("$d", before.month % 12 + 1, k.month)
            if (k.day == 1 && k.leap) assertEquals("$d", before.month, k.month)
            before = k
        }
    }

    // 六曜 starts anew with each month: 先勝 on 1月1日, 友引 on 2月1日 … 赤口 on 6月1日.
    @Test fun rokuyo() {
        assertEquals("先勝", Koyomi.ROKUYO[Koyomi.rokuyo(Koyomi.kyureki(day(2026, 2, 17)))])
        assertEquals("先勝", Koyomi.ROKUYO[Koyomi.rokuyo(Koyomi.kyureki(day(2025, 1, 1)))])     // 旧暦 12月2日
        assertEquals("友引", Koyomi.ROKUYO[Koyomi.rokuyo(Koyomi.kyureki(day(2026, 3, 19)))])    // 旧暦 2月1日
    }

    @Test fun kanshi() {
        assertEquals("戊午", Koyomi.kanshiName(Koyomi.dayKanshi(day(2000, 1, 1).toEpochDay())))
        assertEquals("甲子", Koyomi.kanshiName(Koyomi.yearKanshi(1984)))
        assertEquals("丙午", Koyomi.kanshiName(Koyomi.yearKanshi(2026)))
    }

    @Test fun tenshabi2026() {
        val found = (0 until 365).map { day(2026, 1, 1).plusDays(it.toLong()) }.filter { Koyomi.isTenshabi(it.toEpochDay()) }
        assertEquals(listOf(day(2026, 3, 5), day(2026, 5, 4), day(2026, 5, 20), day(2026, 7, 19), day(2026, 10, 1), day(2026, 12, 16)), found)
    }

    // 立春 2026 begins 東風解凍; 冬至 begins 乃東生.
    @Test fun ko() {
        assertEquals("東風解凍", Koyomi.KO[Koyomi.koOf(day(2026, 2, 4).toEpochDay())])
        assertEquals("鶏始乳", Koyomi.KO[Koyomi.koOf(day(2026, 2, 3).toEpochDay())])
        assertEquals("乃東生", Koyomi.KO[Koyomi.koOf(day(2026, 12, 22).toEpochDay())])
        assertEquals(72, Koyomi.KO.toSet().size)
    }

    // The law's rules against the table, for every year the present set of holidays has been in force without an exception.
    @Test fun holidaysByLawMatchTheTable() {
        val table = Holidays.parse(File("src/main/assets/holidays_jp.tsv").readText())
        for (year in 2022..2050) {
            val expected = table.filterKeys { it.year == year }.mapValues { it.value.replace("体育の日（スポーツの日）", "スポーツの日") }.toSortedMap()
            assertEquals("$year", expected, Holidays.byLaw(year).toSortedMap())
        }
    }

    // 十二直 by the table of 国立天文台's 暦Wiki: 建 where the day's branch is the 節月's. 立春 2026 (2月4日) opens 寅月;
    // the first 寅 day in it is 建, the day after 除, and on the day of a 節 the 直 of the day before is repeated.
    @Test fun choku() {
        var d = day(2026, 2, 4).toEpochDay()
        while (Koyomi.dayBranch(d) != 2) d++
        assertEquals("建", Koyomi.CHOKU[Koyomi.choku(d)]); assertEquals("除", Koyomi.CHOKU[Koyomi.choku(d + 1)]); assertEquals("閉", Koyomi.CHOKU[Koyomi.choku(d - 1)])
        for (term in listOf(day(2026, 3, 5), day(2026, 4, 5), day(2026, 8, 7), day(2026, 12, 7))) assertEquals("$term", Koyomi.choku(term.toEpochDay() - 1), Koyomi.choku(term.toEpochDay()))
        assertEquals(0, Koyomi.setsugetsu(day(2026, 2, 4).toEpochDay())); assertEquals(11, Koyomi.setsugetsu(day(2026, 2, 3).toEpochDay()))
    }

    // The days of 2026 on which 天赦日 and 一粒万倍日 fall together; and 三隣亡 never falls on other branches than 亥, 寅, 午.
    @Test fun manbaibiAndSanrinbo() {
        listOf(day(2026, 3, 5), day(2026, 7, 19), day(2026, 12, 16)).forEach { assertTrue("$it", Koyomi.isManbaibi(it.toEpochDay())) }
        val year = (0 until 365).map { day(2026, 1, 1).toEpochDay() + it }
        assertTrue(year.count { Koyomi.isManbaibi(it) } in 55..65)      // two branches in twelve, about sixty days a year
        assertTrue(year.count { Koyomi.isSanrinbo(it) } in 26..34)
        assertTrue(year.filter { Koyomi.isSanrinbo(it) }.all { Koyomi.dayBranch(it) in setOf(11, 2, 6) })
    }

    @Test fun nengoList() {
        val list = Koyomi.parseNengo(File("src/main/assets/eras_jp.tsv").readText())
        assertEquals(248, list.size)
        fun from(name: String) = list.first { it.name == name }.from
        assertEquals(645, from("大化")); assertEquals(701, from("大宝")); assertEquals(729, from("天平")); assertEquals(1334, from("建武"))
        assertEquals(1467, from("応仁")); assertEquals(1573, from("天正")); assertEquals(1688, from("元禄")); assertEquals(1865, from("慶応")); assertEquals(2019, from("令和"))
        assertTrue(list.all { it.to == 0 || it.to >= it.from })
    }

    // A whole year against a published calendar (bestcalendar.jp, 2026, fetched 2026-12-12): 六曜 of every day,
    // and every 一粒万倍日, 不成就日, 天赦日, 寅の日, 巳の日 and 己巳の日 — no day more and no day less.
    @Test fun year2026AgainstAPublishedCalendar() {
        val lines = File("src/test/resources/koyomi/chu_2026.tsv").readLines().filter { it.isNotBlank() }
        assertEquals(365, lines.size)
        for (line in lines) {
            val (date, rokuyo, rest) = line.split('\t').let { Triple(it[0], it[1], it.getOrElse(2) { "" }.split(',')) }
            val day = LocalDate.parse(date).toEpochDay()
            val k = Koyomi.kyureki(day)
            assertEquals(date, rokuyo, Koyomi.ROKUYO[Koyomi.rokuyo(k)])
            assertEquals("$date 一粒万倍日", "一粒万倍日" in rest, Koyomi.isManbaibi(day))
            assertEquals("$date 不成就日", "不成就日" in rest, Koyomi.isFujojubi(k))
            assertEquals("$date 天赦日", "天赦日" in rest, Koyomi.isTenshabi(day))
            assertEquals("$date 寅の日", "寅の日" in rest, Koyomi.dayBranch(day) == 2)
            assertEquals("$date 巳の日", "巳の日" in rest || "己巳の日" in rest, Koyomi.dayBranch(day) == 5)
            assertEquals("$date 己巳の日", "己巳の日" in rest, Koyomi.dayKanshi(day) == 5)
        }
        // 三隣亡 of 2026 as published (calend.jp and others, found 2026-12-12): 33 days.
        val sanrinbo = "1/4 1/8 1/20 2/1 2/6 2/18 3/2 3/5 3/17 3/29 4/14 4/26 5/13 5/25 6/9 6/21 7/3 7/7 7/19 7/31 8/17 8/29 9/13 9/25 10/7 10/11 10/23 11/4 11/9 11/21 12/3 12/18 12/30"
            .split(' ').map { it.split('/').let { (m, d) -> day(2026, m.toInt(), d.toInt()) } }.toSet()
        assertEquals(33, sanrinbo.size)
        assertEquals(sanrinbo, (0 until 365).map { day(2026, 1, 1).plusDays(it.toLong()) }.filter { Koyomi.isSanrinbo(it.toEpochDay()) }.toSet())
    }

    // The table reaches back to 1955: nine holidays a year then, 成人の日 on 15 January, and nothing before.
    @Test fun holidaysFrom1955() {
        val table = Holidays.parse(File("src/main/assets/holidays_jp.tsv").readText())
        assertEquals(9, table.keys.count { it.year == 1955 })
        assertEquals("成人の日", Holidays.on(day(1960, 1, 15), table))
        // Before the table: the law of 20 July 1948, three days in its first year and nine from the next.
        assertEquals("元日", Holidays.on(day(1954, 1, 1), table))
        assertEquals(null, Holidays.on(day(1948, 5, 3), table)); assertEquals(null, Holidays.on(day(1947, 11, 3), table))
        assertEquals(3, Holidays.early(1948).size); assertEquals(9, Holidays.early(1950).size)
        // The equinox days found the same way are those of the table in every year it has from 1955 to 1989.
        for (year in 1955..1989) {
            val seasons = Sky.seasonsOf(year)
            assertEquals("$year", "春分の日", table[LocalDate.ofEpochDay(Koyomi.jstDay(seasons[0]))]); assertEquals("$year", "秋分の日", table[LocalDate.ofEpochDay(Koyomi.jstDay(seasons[2]))])
        }
        assertEquals(Holidays.TABLE_FIRST, table.keys.minOf { it.year })
    }

    // Every word of the lists has a reading, and the 72 候 stand in the order of the code's own list.
    @Test fun lists() {
        assertEquals(72, Jiten.KO.size)
        assertEquals("はるかぜこおりをとく", Jiten.KO[0].reading)
        assertEquals("にわとりはじめてとやにつく", Jiten.KO[71].reading)
        assertEquals("さわしかのつのおつる", Jiten.KO[64].reading)
        // The twelve bells with the readings a published table gives (omoitsuki-cho.com, 昔の時刻の呼び方一覧, fetched 2026-12-12).
        assertEquals("明け六つ（あけむつ） 朝五つ（あさいつつ） 昼四つ（ひるよつ） 昼九つ（ひるここのつ） 昼八つ（ひるやつ） 夕七つ（ゆうななつ） 暮れ六つ（くれむつ） 宵五つ（よいいつつ） 夜四つ（よるよつ） 夜九つ（よるここのつ） 夜八つ（よるやつ） 暁七つ（あかつきななつ）",
            Jiten.BELLS.joinToString(" ") { it.kanji + "（" + it.reading + "）" })
        listOf(Jiten.MONTHS, Jiten.SIGNS, Jiten.BELLS, Jiten.ROKUYO, Jiten.STEMS, Jiten.BRANCHES, Jiten.SEKKI, Jiten.CHOKU, Jiten.KO).forEach { list -> assertTrue(list.all { it.reading.isNotEmpty() && it.note("ja").isNotEmpty() && it.note("en").isNotEmpty() && it.note("cs").isNotEmpty() }) }
    }
}
