package shiroikuma.jikan.koyomi

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SumoTest {
    private fun titles(y: Int, m: Int, d: Int) = Sumo.on(LocalDate.of(y, m, d)).map { it.title }

    // 日本相撲協会 年間日程表: 令和9年一月場所, 1月10日（日）〜24日（日）, 番付発表 12月21日（月）.
    @Test fun hatsuBasho2027() {
        assertEquals(listOf("初場所番付発表"), titles(2026, 12, 21))
        assertEquals(listOf("初場所初日"), titles(2027, 1, 10))
        assertEquals(listOf("初場所二日"), titles(2027, 1, 11))
        assertEquals(listOf("初場所七日"), titles(2027, 1, 16))
        assertEquals(listOf("初場所中日"), titles(2027, 1, 17))
        assertEquals(listOf("初場所九日"), titles(2027, 1, 18))
        assertEquals(listOf("初場所十四日"), titles(2027, 1, 23))
        assertEquals(listOf("初場所千秋楽"), titles(2027, 1, 24))
        assertEquals(listOf("初場所土俵祭"), titles(2027, 1, 9))
        assertTrue(titles(2027, 1, 25).isEmpty())
    }

    @Test fun theOtherFiveOf2027() {
        assertEquals("春場所初日", titles(2027, 3, 14).first())
        assertEquals("春場所千秋楽", titles(2027, 3, 28).first())
        assertEquals("夏場所初日", titles(2027, 5, 9).first())
        assertEquals("名古屋場所中日", titles(2027, 7, 18).first())
        assertEquals("秋場所千秋楽", titles(2027, 9, 26).first())
        assertEquals("九州場所初日", titles(2027, 11, 14).first())
        assertEquals("九州場所千秋楽", titles(2027, 11, 28).first())
    }

    // A day of a tournament comes before the sale of the next one on the same day.
    @Test fun twoOnOneDay() {
        assertEquals(listOf("夏場所七日", "名古屋場所前売り開始"), titles(2027, 5, 15))
    }

    // Every tournament begins and ends on a Sunday and has fifteen days, each with a reading and a description in three languages.
    @Test fun shape() {
        val days = Sumo.all().values.flatten().filter { it.title.endsWith("初日") || it.title.endsWith("千秋楽") }
        assertEquals(26, days.size)
        days.forEach { assertEquals(it.title, DayOfWeek.SUNDAY, it.date.dayOfWeek) }
        Sumo.all().values.flatten().forEach { e -> listOf("ja", "en", "cs").forEach { l -> assertTrue(e.title + " " + l, e.description(l).size >= 2 && e.description(l).all { it.isNotBlank() }) } }
        assertEquals(listOf("初日", "二日", "三日", "四日", "五日", "六日", "七日", "中日", "九日", "十日", "十一日", "十二日", "十三日", "十四日", "千秋楽"), (1..15).map { Sumo.dayName(it) })
    }

    @Test fun description() {
        val ja = Sumo.on(LocalDate.of(2027, 1, 17)).single().description("ja")
        assertEquals("令和九年一月場所（初場所）", ja[0])
        assertEquals("八日目（全十五日）", ja[1])
        assertEquals("Day 8 of 15 — the middle day", Sumo.on(LocalDate.of(2027, 1, 17)).single().description("en")[1])
    }

    // What the association's pages of 2026-11 to 2027-03 list, as saved on 2026-12-13.
    @Test fun thePagesOfTheAssociation() {
        assertEquals(listOf("九州場所千秋楽"), titles(2026, 11, 22))
        assertEquals(listOf("初場所前売り開始", "冬巡業：飯塚市"), titles(2026, 12, 5))
        assertEquals(listOf("冬巡業：うるま市"), titles(2026, 12, 19))
        assertEquals(listOf("冬巡業：うるま市"), titles(2026, 12, 20))
        assertEquals(listOf("遠藤引退北陣襲名披露大相撲"), titles(2027, 1, 30))
        assertEquals(listOf("春場所前売り開始", "第59回 NHK福祉大相撲"), titles(2027, 2, 6))
        assertEquals(listOf("日本大相撲トーナメント 第五十一回大会"), titles(2027, 2, 7))
        assertEquals(listOf("春場所番付発表"), titles(2027, 3, 1))
        assertEquals(listOf("春場所土俵祭"), titles(2027, 3, 13))
        val tour = Sumo.on(LocalDate.of(2026, 12, 13)).single()
        assertEquals("https://shizuoka-sumo.com/", tour.link)
        assertEquals(listOf("場所：草薙総合運動場", "問い合わせ先：大相撲静岡場所実行委員会（平日9:00～17:00）", "TEL:090-1752-7600"), tour.description("ja"))
        assertTrue(Sumo.on(LocalDate.of(2027, 3, 13)).single().description("ja").contains("会場：エディオンアリーナ大阪（大阪府立体育会館）"))
    }

    // The markup of a monthly page: a row of one day with a link, a row of several days, a row that is only a name.
    @Test fun aPageIsRead() {
        val html = """<h2 class=mdTtl2><span class=txt1>相撲カレンダー</span></h2><ul class=mdNav5><li class=next><a href=x>01月</a></li></ul>
            <table class="mdTable4 type6"><tbody><tr><th>日付</th><th>内容</th><th>備考</th></tr>
            <tr><td> 12月05日(<font color=#0000ff>土</font>) </td><td><img src="/img/a.gif" alt=""> <a href="/IrohaKyokaiInformation/detail?id=1&amp;x=2" target=_blank>第1回　何か &amp; 大相撲</a> </td>
            <td> 場所：国技館<br>
            TEL:03-0000-0000<br><a href=/x>詳しくはこちら</a> </td></tr>
            <tr><td> 12月31日(木)～<br>01月02日(土) </td><td><img src='data:image/svg+xml,<svg xmlns="http://www.w3.org/2000/svg"><rect/></svg>' style="x"> 何かの会 </td><td> </td></tr>
            <tr><td> 12月21日(月) </td><td> 一月場所番付発表 </td><td> </td></tr></table>"""
        assertTrue(SumoPage.isSchedule(html))
        assertTrue(!SumoPage.isSchedule("<html><h1>URLに誤りがあります</h1></html>"))
        // The page names its own month by where its arrows lead, whatever address was asked for.
        assertEquals(null, SumoPage.monthOf(html))
        val arrows = "<ul class=mdNav5> <li class=prev>\n <a href=https://sumo.or.jp/IrohaEventSchedule/index/2026-11>\n<span>11月</span></a></li><li class=now><span>12月</span></li>" +
            "<li class=\"next\"> <a href=\"https://sumo.or.jp/IrohaEventSchedule/index/2027-01\"><span>01月</span></a></li></ul>"
        assertEquals(YearMonth.of(2026, 12), SumoPage.monthOf(arrows))
        assertTrue(SumoPage.hasNext(arrows))
        // As the pages are when saved: attributes after the class, and the canonical address in the head.
        assertEquals(YearMonth.of(2027, 1), SumoPage.monthOf("<li class=prev style=width:160px>\n <a href=https://sumo.or.jp/IrohaEventSchedule/index/2026-12> <span>12月</span></a></li>"))
        assertEquals(YearMonth.of(2026, 11), SumoPage.monthOf("<li class=prev style=width:160px></li><li class=now><span>11月</span></li><li class=next style=width:160px>\n <a href=https://sumo.or.jp/IrohaEventSchedule/index/2026-12>"))
        assertEquals(YearMonth.of(2027, 3), SumoPage.monthOf("<link rel=canonical href=https://sumo.or.jp/IrohaEventSchedule/index/2027-03><li class=prev><a href=https://sumo.or.jp/IrohaEventSchedule/index/2026-11>"))
        val last = "<ul class=mdNav5><li class=prev><a href=https://sumo.or.jp/IrohaEventSchedule/index/2027-02><span>02月</span></a></li><li class=now><span>03月</span></li></ul>"
        assertEquals(YearMonth.of(2027, 3), SumoPage.monthOf(last))
        assertTrue(!SumoPage.hasNext(last))
        // The same rows under two pages' names come once.
        val twice = Sumo.events(Sumo.merged(SumoPage.parse(html, YearMonth.of(2026, 12)) + SumoPage.parse(html, YearMonth.of(2027, 1))))
        assertEquals(1, twice[LocalDate.of(2026, 12, 5)]!!.size)
        val rows = SumoPage.parse(html, YearMonth.of(2026, 12))
        assertEquals(3, rows.size)
        assertEquals("第1回 何か & 大相撲", rows[0].title)
        assertEquals(LocalDate.of(2026, 12, 5), rows[0].from)
        assertEquals("https://sumo.or.jp/IrohaKyokaiInformation/detail?id=1&x=2", rows[0].link)
        assertEquals(listOf("場所：国技館", "TEL:03-0000-0000"), rows[0].remark)
        assertEquals("何かの会", rows[1].title)
        assertEquals(LocalDate.of(2026, 12, 31), rows[1].from)
        assertEquals(LocalDate.of(2027, 1, 2), rows[1].to)
        // What a download brings takes the place of the carried rows of the same page, and only of that page.
        val back = rows.map { Sumo.parseLine(it.line())!! }
        assertEquals(rows.map { it.line() }, back.map { it.line() })
        val merged = Sumo.events(Sumo.merged(rows))
        assertEquals(listOf("初場所番付発表"), merged[LocalDate.of(2026, 12, 21)]!!.map { it.title })
        assertEquals(listOf("第1回 何か & 大相撲"), merged[LocalDate.of(2026, 12, 5)]!!.map { it.title })
        assertEquals("初場所初日", merged[LocalDate.of(2027, 1, 10)]!!.first().title)
    }

    // In English and Czech an entry has a name of its own; in Japanese it keeps the association's.
    @Test fun names() {
        val first = Sumo.on(LocalDate.of(2027, 1, 10)).first()
        assertEquals("初場所初日", first.name("ja"))
        assertEquals("Hatsu basho: day 1, the opening day", first.name("en"))
        assertEquals("Hacu bašo: 1. den, zahajovací", first.name("cs"))
        assertEquals("Day 1", first.word("en")); assertEquals("初日", first.word("ja"))
        assertEquals("Hatsu basho: day 15, the final day", Sumo.on(LocalDate.of(2027, 1, 24)).first().name("en"))
        assertEquals("Hacu bašo: posvěcení dohjó", Sumo.on(LocalDate.of(2027, 1, 9)).first().name("cs"))
        Sumo.all().values.flatten().forEach { e -> listOf("en", "cs").forEach { l -> assertTrue(e.title, e.name(l) != e.title && e.word(l) != e.short) } }
    }
}
