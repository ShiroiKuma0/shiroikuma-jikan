package shiroikuma.jikan.koyomi

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.IsoFields

/**
 * The Czech calendars: the public holidays (zákon č. 245/2000 Sb.), the name days, and the
 * counts of the „pracovní kalendář“ — working days and hours by week, by ten days (dekáda), by
 * month, by quarter and by year.
 */
object Czech {
    /** A day the law names: a státní svátek or an ostatní svátek, both days off, or — [significant] — a významný den, which is a working day. */
    class Holiday(val date: LocalDate, val name: String, val state: Boolean, private val en: String, private val ja: String, private val notes: Array<String>, val significant: Boolean = false) {
        /** The name in the app's language; the Czech one is the name itself. */
        fun label(language: String): String = when (language) { "ja" -> ja; "cs" -> name; else -> en }
        /** A line on what the day marks. */
        fun note(language: String): String = when (language) { "ja" -> notes[2]; "cs" -> notes[0]; else -> notes[1] }
    }

    /** Easter Sunday of the Gregorian calendar (the anonymous algorithm of Meeus, Jones and Butcher). */
    fun easter(year: Int): LocalDate {
        val a = year % 19; val b = year / 100; val c = year % 100
        val d = b / 4; val e = b % 4; val f = (b + 8) / 25; val g = (b - f + 1) / 3
        val h = (19 * a + b - d - g + 15) % 30
        val i = c / 4; val k = c % 4
        val l = (32 + 2 * e + 2 * i - h - k) % 7
        val m = (a + 11 * h + 22 * l) / 451
        val month = (h + l - 7 * m + 114) / 31
        return LocalDate.of(year, month, (h + l - 7 * m + 114) % 31 + 1)
    }

    /** Good Friday is a day off since 2016. */
    private const val GOOD_FRIDAY_FROM = 2016

    private val cache = HashMap<Int, Map<LocalDate, Holiday>>()

    /** The holidays of [year] by today's law; before 2016 without Good Friday. */
    fun holidays(year: Int): Map<LocalDate, Holiday> = synchronized(cache) {
        cache.getOrPut(year) {
            val easter = easter(year)
            fun d(m: Int, day: Int) = LocalDate.of(year, m, day)
            listOfNotNull(
                Holiday(d(1, 1), "Den obnovy samostatného českého státu, Nový rok", true, "Restoration Day of the Independent Czech State; New Year’s Day", "チェコ独立国家回復の日・元日",
                    arrayOf("1. ledna 1993 vznikla samostatná Česká republika.", "The independent Czech Republic came into being on 1 January 1993.", "1993年1月1日、チェコ共和国が独立国家として発足した。")),
                if (year >= GOOD_FRIDAY_FROM) Holiday(easter.minusDays(2), "Velký pátek", false, "Good Friday", "聖金曜日",
                    arrayOf("Pátek před Velikonocemi; dnem pracovního klidu od roku 2016.", "The Friday before Easter; a day off since 2016.", "復活祭の前の金曜日。2016年から休日。")) else null,
                Holiday(easter.plusDays(1), "Velikonoční pondělí", false, "Easter Monday", "復活祭の月曜日",
                    arrayOf("Pondělí po velikonoční neděli.", "The Monday after Easter Sunday.", "復活祭の日曜日の翌日。")),
                Holiday(d(5, 1), "Svátek práce", false, "Labour Day", "メーデー",
                    arrayOf("Mezinárodní den pracujících.", "International Workers’ Day.", "労働者の国際的な祝日。")),
                Holiday(d(5, 8), "Den vítězství", true, "Victory Day", "勝利の日",
                    arrayOf("Konec druhé světové války v Evropě roku 1945.", "The end of the Second World War in Europe in 1945.", "1945年、ヨーロッパで第二次世界大戦が終わった日。")),
                Holiday(d(7, 5), "Den slovanských věrozvěstů Cyrila a Metoděje", true, "Saints Cyril and Methodius Day", "スラヴの使徒キュリロスとメトディオスの日",
                    arrayOf("Příchod Cyrila a Metoděje na Velkou Moravu roku 863.", "The arrival of Cyril and Methodius in Great Moravia in 863.", "863年、キュリロスとメトディオスが大モラヴィアに来たことを記念する。")),
                Holiday(d(7, 6), "Den upálení mistra Jana Husa", true, "Jan Hus Day", "ヤン・フス焚刑の日",
                    arrayOf("Mistr Jan Hus byl upálen v Kostnici 6. července 1415.", "Jan Hus was burnt at the stake in Constance on 6 July 1415.", "1415年7月6日、ヤン・フスがコンスタンツで火刑に処された。")),
                Holiday(d(9, 28), "Den české státnosti", true, "Czech Statehood Day", "チェコ国家の日",
                    arrayOf("Den smrti svatého Václava, patrona českého státu.", "The day Saint Wenceslas, patron of the Czech state, was killed.", "チェコの守護聖人、聖ヴァーツラフの命日。")),
                Holiday(d(10, 28), "Den vzniku samostatného československého státu", true, "Independent Czechoslovak State Day", "チェコスロヴァキア独立記念日",
                    arrayOf("Vyhlášení samostatného Československa 28. října 1918.", "Independent Czechoslovakia was proclaimed on 28 October 1918.", "1918年10月28日、チェコスロヴァキアの独立が宣言された。")),
                Holiday(d(11, 17), "Den boje za svobodu a demokracii a Mezinárodní den studentstva", true, "Struggle for Freedom and Democracy Day and International Students’ Day", "自由と民主主義のための闘争の日・国際学生の日",
                    arrayOf("Studentské demonstrace proti nacistické okupaci roku 1939 a proti komunistickému režimu roku 1989.", "The students’ demonstrations against the Nazi occupation in 1939 and against the communist regime in 1989.",
                        "1939年のナチス占領に対する、そして1989年の共産党政権に対する学生デモを記念する。")),
                Holiday(d(12, 24), "Štědrý den", false, "Christmas Eve", "クリスマス・イヴ", arrayOf("Předvečer Vánoc.", "The eve of Christmas.", "降誕祭の前日。")),
                Holiday(d(12, 25), "1. svátek vánoční", false, "Christmas Day", "降誕祭第一日", arrayOf("Boží hod vánoční.", "The first day of Christmas.", "クリスマス当日。")),
                Holiday(d(12, 26), "2. svátek vánoční", false, "St Stephen’s Day", "降誕祭第二日", arrayOf("Svátek svatého Štěpána.", "The second day of Christmas, the feast of Saint Stephen.", "聖シュテファンの祝日。")),
            ).associateBy { it.date }
        }
    }

    fun holiday(date: LocalDate): Holiday? = holidays(date.year)[date]

    /** What the law orders for shops with a sales area over 200 m² on a holiday: closed all day, or from 12 o'clock on. */
    enum class Shops { CLOSED, FROM_NOON }

    /**
     * One state of zákon č. 223/2016 Sb., o prodejní době v maloobchodě (§ 1): from [since] on, sale is forbidden on the
     * days [closed] and, from 12.00 to 24.00, on the days [fromNoon]. A day is "MM-dd", or "easter+1" for one counted
     * from Easter Sunday.
     */
    private class ShopLaw(val since: LocalDate, val closed: Set<String>, val fromNoon: Set<String>)

    /**
     * The states of the law, the oldest first. An amendment is one more row with the day it takes effect; a repeal is a
     * row with two empty sets. Whether the law changed shows in its history:
     * https://e-sbirka.gov.cz/sbr-cache/dokumenty-sbirky/%2Fsb%2F2016%2F223/historie (read 2026-12-31: the version of
     * 2019-11-21 is in force; sněmovní tisky 129, a repeal, and 243, five more days, were pending).
     */
    private val SHOP_LAWS = listOf(
        ShopLaw(LocalDate.of(2016, 10, 1), setOf("01-01", "easter+1", "05-08", "09-28", "10-28", "12-25", "12-26"), setOf("12-24")),
    )

    /** What the law orders for the shops on [date]; null where it orders nothing, and before it took effect. */
    fun shops(date: LocalDate): Shops? {
        val law = SHOP_LAWS.lastOrNull { !date.isBefore(it.since) } ?: return null
        val fromEaster = java.time.temporal.ChronoUnit.DAYS.between(easter(date.year), date)
        val keys = listOf("%02d-%02d".format(date.monthValue, date.dayOfMonth), "easter%+d".format(fromEaster))
        return when {
            keys.any { it in law.closed } -> Shops.CLOSED
            keys.any { it in law.fromNoon } -> Shops.FROM_NOON
            else -> null
        }
    }

    /** A významný den: month, day, name, the day the law made it one, and the rest as for a holiday. */
    private class S(val month: Int, val day: Int, val name: String, since: String, val en: String, val ja: String, val cs: String, val noteEn: String, val noteJa: String) { val since: LocalDate = LocalDate.parse(since) }

    // As the Czech Wikipedia's „Státní svátky Česka“ lists them with the day each came into force, read on 2026-12-13.
    private val SIGNIFICANT = listOf(
        S(1, 16, "Den památky Jana Palacha", "2013-08-11", "Jan Palach Remembrance Day", "ヤン・パラフ追悼の日", "Sebeupálení Jana Palacha roku 1969.", "Jan Palach set himself on fire in 1969.", "1969年のヤン・パラフの焼身自殺を記憶する。"),
        S(1, 27, "Den památky obětí holocaustu a předcházení zločinům proti lidskosti", "2004-03-05", "Day of Remembrance of the Victims of the Holocaust and of the Prevention of Crimes against Humanity", "ホロコースト犠牲者追悼と人道に対する罪の防止の日", "Osvobození nacistického vyhlazovacího tábora Osvětim roku 1945.", "The liberation of the Nazi extermination camp at Auschwitz in 1945.", "1945年のアウシュヴィッツ絶滅収容所の解放を記憶する。"),
        S(3, 8, "Mezinárodní den žen", "2004-03-05", "International Women’s Day", "国際女性デー", "Demonstrace dělnic v Petrohradu roku 1917.", "The demonstration of women workers in Petrograd in 1917.", "1917年、ペトログラードでの女性労働者のデモに由来する。"),
        S(3, 9, "Den památky obětí vyhlazení terezínského rodinného tábora v Osvětimi-Březince", "2017-07-31", "Day of Remembrance of the Victims of the Extermination of the Terezín Family Camp at Auschwitz-Birkenau", "アウシュヴィッツ＝ビルケナウのテレジーン家族収容所犠牲者追悼の日", "Zavraždění Čechoslováků v terezínském rodinném táboře roku 1944.", "The murder of the Czechoslovaks of the Terezín family camp in 1944.", "1944年、テレジーン家族収容所でチェコスロヴァキア人が殺害されたことを記憶する。"),
        S(3, 12, "Den přístupu České republiky k Severoatlantické smlouvě (NATO)", "2000-08-09", "Day of the Czech Republic’s Accession to the North Atlantic Treaty (NATO)", "チェコ共和国の北大西洋条約（NATO）加盟の日", "Vstup České republiky do NATO roku 1999.", "The Czech Republic joined NATO in 1999.", "1999年、チェコ共和国がNATOに加盟した。"),
        S(3, 28, "Den narození Jana Ámose Komenského", "2013-08-11", "Birthday of Jan Amos Comenius", "ヤン・アーモス・コメンスキー生誕の日", "Narození Jana Amose Komenského roku 1592.", "Jan Amos Comenius was born in 1592.", "1592年、ヤン・アーモス・コメンスキー（コメニウス）が生まれた。"),
        S(3, 30, "Den české vlajky", "2026-05-13", "Czech Flag Day", "チェコ国旗の日", "Uzákonění československé vlajky roku 1920.", "The Czechoslovak flag was laid down by law in 1920.", "1920年、チェコスロヴァキアの国旗が法律で定められた。"),
        S(4, 7, "Den vzdělanosti", "2006-04-14", "Education Day", "学問の日", "Založení Univerzity Karlovy roku 1348.", "Charles University was founded in 1348.", "1348年、カレル大学が創立された。"),
        S(5, 1, "Den přistoupení České republiky k Evropské unii", "2025-01-01", "Day of the Czech Republic’s Accession to the European Union", "チェコ共和国の欧州連合加盟の日", "Vstup České republiky do Evropské unie roku 2004.", "The Czech Republic joined the European Union in 2004.", "2004年、チェコ共和国が欧州連合に加盟した。"),
        S(5, 5, "Květnové povstání českého lidu", "1990-05-10", "May Uprising of the Czech People", "チェコ人民の五月蜂起", "Povstání českého lidu proti nacistům roku 1945.", "The uprising of the Czech people against the Nazis in 1945.", "1945年、チェコの人々がナチスに対して蜂起した。"),
        S(5, 15, "Den rodin", "2006-04-14", "Day of Families", "家族の日", "Mezinárodní den rodin, vyhlášený roku 1993.", "The International Day of Families, proclaimed in 1993.", "1993年に定められた国際家族デー。"),
        S(5, 27, "Den národního vzdoru", "2022-05-01", "Day of National Defiance", "国民の抵抗の日", "Útok parašutistů na Reinharda Heydricha roku 1942.", "The paratroopers’ attack on Reinhard Heydrich in 1942.", "1942年、落下傘兵がラインハルト・ハイドリヒを襲撃した。"),
        S(6, 10, "Den památky obětí vyhlazení obce Lidice", "2006-04-14", "Day of Remembrance of the Victims of the Destruction of Lidice", "リディツェ村殲滅の犠牲者追悼の日", "Vyvraždění obce Lidice roku 1942.", "The massacre of the village of Lidice in 1942.", "1942年のリディツェ村の虐殺を記憶する。"),
        S(6, 18, "Den hrdinů druhého odboje", "2017-07-31", "Day of the Heroes of the Second Resistance", "第二次抵抗運動の英雄の日", "Boj parašutistů v kostele svatých Cyrila a Metoděje roku 1942.", "The paratroopers’ last fight in the Church of Saints Cyril and Methodius in 1942.", "1942年、聖キュリロス・メトディオス教会での落下傘兵の戦いを記憶する。"),
        S(6, 25, "Den odchodu okupačních vojsk", "2022-05-01", "Day of the Departure of the Occupying Forces", "占領軍撤退の日", "Odchod posledních sovětských vojáků z Československa roku 1991.", "The last Soviet soldiers left Czechoslovakia in 1991.", "1991年、最後のソ連兵がチェコスロヴァキアを去った。"),
        S(6, 27, "Den památky obětí komunistického režimu", "2004-03-05", "Day of Remembrance of the Victims of the Communist Regime", "共産主義体制の犠牲者追悼の日", "Poprava Milady Horákové roku 1950.", "Milada Horáková was executed in 1950.", "1950年、ミラダ・ホラーコヴァーが処刑された。"),
        S(8, 21, "Den památky obětí invaze a následné okupace vojsky Varšavské smlouvy", "2020-02-01", "Day of Remembrance of the Victims of the Invasion and Occupation by the Warsaw Pact Forces", "ワルシャワ条約機構軍の侵攻と占領の犠牲者追悼の日", "Invaze vojsk Varšavské smlouvy do Československa roku 1968.", "The Warsaw Pact forces invaded Czechoslovakia in 1968.", "1968年、ワルシャワ条約機構軍がチェコスロヴァキアに侵攻した。"),
        S(10, 8, "Památný den sokolstva", "2019-04-01", "Memorial Day of the Sokol Movement", "ソコル記念の日", "Rozpuštění Československé obce sokolské roku 1941.", "The Czechoslovak Sokol organisation was dissolved in 1941.", "1941年、チェコスロヴァキア・ソコル協会が解散させられた。"),
        S(10, 12, "Den samizdatu", "2025-01-01", "Samizdat Day", "サミズダートの日", "Protest československých vydavatelů samizdatu roku 1988.", "The protest of Czechoslovak samizdat publishers in 1988.", "1988年、チェコスロヴァキアの地下出版の発行者たちが抗議した。"),
        S(11, 11, "Den válečných veteránů", "2004-03-05", "War Veterans’ Day", "戦争退役軍人の日", "Konec první světové války roku 1918.", "The end of the First World War in 1918.", "1918年、第一次世界大戦が終わった。"),
    )

    /** The významný den on [date], from the day the law named it; a working day, marked apart from the holidays. */
    fun significant(date: LocalDate): Holiday? = SIGNIFICANT.firstOrNull { it.month == date.monthValue && it.day == date.dayOfMonth && !date.isBefore(it.since) }
        ?.let { Holiday(date, it.name, false, it.en, it.ja, arrayOf(it.cs, it.noteEn, it.noteJa), significant = true) }

    /** The významné dny of [year]. */
    fun significantDays(year: Int): List<Holiday> = SIGNIFICANT.mapNotNull { significant(LocalDate.of(year, it.month, it.day)) }

    /** Whose name day it is; empty on the one day that has none. */
    fun names(date: LocalDate): String = CZECH_NAMES[date.monthValue - 1][date.dayOfMonth - 1]

    private fun weekday(date: LocalDate) = date.dayOfWeek != DayOfWeek.SATURDAY && date.dayOfWeek != DayOfWeek.SUNDAY

    /** Working days, and beside them the holidays that fall on a weekday and are paid. */
    class Count(val days: Int, val paid: Int) {
        /** The hours worked at [perDay] hours a day; with [withPaid] the paid holidays count too. */
        fun hours(perDay: Double, withPaid: Boolean = false): Double = (days + if (withPaid) paid else 0) * perDay
    }

    /** From [from] to [to], both counted. */
    fun count(from: LocalDate, to: LocalDate): Count {
        var days = 0; var paid = 0
        var d = from
        while (!d.isAfter(to)) { if (weekday(d)) { if (holiday(d) == null) days++ else paid++ }; d = d.plusDays(1) }
        return Count(days, paid)
    }

    fun month(month: YearMonth): Count = count(month.atDay(1), month.atEndOfMonth())
    /** [quarter] from 1 to 4. */
    fun quarter(year: Int, quarter: Int): Count = count(LocalDate.of(year, quarter * 3 - 2, 1), YearMonth.of(year, quarter * 3).atEndOfMonth())
    fun year(year: Int): Count = count(LocalDate.of(year, 1, 1), LocalDate.of(year, 12, 31))

    /** A line of a month: the week's number (ISO 8601), its days from Monday to Sunday — null outside the month — and how many of them are worked. */
    class Week(val number: Int, val days: List<LocalDate?>, val working: Int)

    fun weeks(month: YearMonth): List<Week> {
        val out = ArrayList<Week>()
        var monday = month.atDay(1).with(DayOfWeek.MONDAY)
        while (!monday.isAfter(month.atEndOfMonth())) {
            val days = List(7) { monday.plusDays(it.toLong()).takeIf { d -> YearMonth.from(d) == month } }
            out += Week(monday.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR), days, days.count { it != null && weekday(it) && holiday(it) == null })
            monday = monday.plusDays(7)
        }
        return out
    }

    /** The three dekády of a month — days 1 to 10, 11 to 20, and 21 to the end — numbered through the year from 1 to 36. */
    fun decades(month: YearMonth): List<Pair<Int, Count>> = listOf(1 to 10, 11 to 20, 21 to month.lengthOfMonth()).mapIndexed { i, (a, b) ->
        ((month.monthValue - 1) * 3 + i + 1) to count(month.atDay(a), month.atDay(b))
    }
}
