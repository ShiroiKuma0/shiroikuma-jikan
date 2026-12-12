package shiroikuma.jikan.koyomi

import java.time.LocalDate
import java.time.Month
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import shiroikuma.jikan.jtext.JapaneseText

/**
 * 大相撲: what the 日本相撲協会's 大相撲スケジュール lists, day by day. The days of a 本場所 are named
 * as the old calendar of Sumō names them — 初場所初日, 初場所二日 … 初場所中日 … 初場所千秋楽 — and
 * so are its 土俵祭, the day its 番付 is published and the day its advance sale opens; a 巡業 and
 * every other entry keep the name the association gives them.
 *
 * It all follows from [Row]s, the lines of the association's monthly pages. The app carries the
 * rows known when it was built ([SUMO_ROWS]); pages downloaded on the device ([use]) replace the
 * carried rows of the months they cover.
 */
object Sumo {
    /** One line of a monthly page: the page it stands on ("2027-01"), first and last day, the entry as written, its link, and the lines of 備考. */
    class Row(val page: String, val from: LocalDate, val to: LocalDate, val title: String, val link: String, val remark: List<String>) {
        /** The row as one line of a text file; [parseLine] reads it back. */
        fun line(): String = listOf(page, from.toString(), to.toString(), title, link, remark.joinToString(UNIT)).joinToString("\t")
    }

    private const val UNIT = "\u001f"

    internal fun row(page: String, from: String, to: String, title: String, link: String, vararg remark: String) = Row(page, LocalDate.parse(from), LocalDate.parse(to), title, link, remark.toList())

    /** A line written by [Row.line], or null when it is not one. */
    fun parseLine(line: String): Row? = runCatching {
        val f = line.split('\t')
        Row(f[0], LocalDate.parse(f[1]), LocalDate.parse(f[2]), f[3], f[4], f.getOrElse(5) { "" }.split(UNIT).filter { it.isNotBlank() })
    }.getOrNull()

    /** One entry of one day: its name, a word short enough for a square of the month, its reading, the page that tells more, and what to say about it. */
    class Event internal constructor(val date: LocalDate, val title: String, val short: String, val reading: String, val link: String, internal val rank: Int,
        private val named: (String) -> Pair<String, String>? = { null }, private val text: (String) -> List<String>) {
        /** The name in the app's language: [title] in Japanese; in English and Czech a translation, with what cannot be translated — a town, a person's name — left as written. */
        fun name(language: String): String = if (language == "ja") title else named(language)?.first ?: title
        /** The word for a square of the month, in the app's language. */
        fun word(language: String): String = if (language == "ja") short else named(language)?.second ?: short
        /** The lines of the description, in Japanese, Czech or English. */
        fun description(language: String): List<String> = text(language)
    }

    private class Words(val ja: String, val en: String, val cs: String) {
        fun of(language: String): String = when (language) { "ja" -> ja; "cs" -> cs; else -> en }
    }

    /** The halls of the 本場所, by a part of the name the association writes, in English and Czech. */
    private val VENUES = listOf(
        "エディオンアリーナ大阪" to ("Edion Arena Ōsaka (Ōsaka Prefectural Gymnasium)" to "Edion Arena Ósaka (Ósacká prefekturní sportovní hala)"),
        "IGアリーナ" to ("IG Arena, Nagoya" to "IG Arena, Nagoja"), "福岡国際センター" to ("Fukuoka Kokusai Center, Fukuoka" to "Fukuoka Kokusai Center, Fukuoka"),
        "ワン・バンコク・フォーラム" to ("One Bangkok Forum, Bangkok, Thailand" to "One Bangkok Forum, Bangkok, Thajsko"),
        "国技館" to ("Ryōgoku Kokugikan, Tōkyō" to "Rjógoku Kokugikan, Tókjó"))

    /** The name of a 本場所 by the month it begins in, its reading, how it is written in Latin letters in English and Czech, and the Czech adjective of the month. */
    private val NAMES = mapOf(
        1 to arrayOf("初場所", "はつばしょ", "Hatsu basho", "Hacu bašo", "Lednový"), 3 to arrayOf("春場所", "はるばしょ", "Haru basho", "Haru bašo", "Březnový"),
        5 to arrayOf("夏場所", "なつばしょ", "Natsu basho", "Nacu bašo", "Květnový"), 7 to arrayOf("名古屋場所", "なごやばしょ", "Nagoya basho", "Nagoja bašo", "Červencový"),
        9 to arrayOf("秋場所", "あきばしょ", "Aki basho", "Aki bašo", "Zářijový"), 11 to arrayOf("九州場所", "きゅうしゅうばしょ", "Kyūshū basho", "Kjúšú bašo", "Listopadový"))
    private val MONTH_WORDS = mapOf("一" to 1, "三" to 3, "五" to 5, "七" to 7, "九" to 9, "十一" to 11)
    private val BASHO_ROW = Regex("^(十一|一|三|五|七|九)月場所(開催|番付発表|前売り開始|「土俵祭」)$")

    const val DAYS = 15
    private val DAY_READINGS = listOf("しょにち", "ふつか", "みっか", "よっか", "いつか", "むいか", "なのか", "なかび", "ここのか", "とおか", "じゅういちにち", "じゅうににち", "じゅうさんにち", "じゅうよっか", "せんしゅうらく")

    /** How the [n]th day of fifteen is called: 初日, 二日 … 七日, 中日, 九日 … 十四日, 千秋楽. */
    fun dayName(n: Int): String = when (n) { 1 -> "初日"; 8 -> "中日"; DAYS -> "千秋楽"; else -> JapaneseText.numeral(n) + "日" }

    /** 初場所, 春場所, 夏場所, 名古屋場所, 秋場所 or 九州場所, by the month of the first day. */
    fun bashoName(month: Int): String = NAMES[month]?.get(0) ?: "${JapaneseText.numeral(month)}月場所"

    private val EN: DateTimeFormatter = DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.ENGLISH)
    private val CS: DateTimeFormatter = DateTimeFormatter.ofPattern("EEEE d. M. yyyy", Locale.forLanguageTag("cs"))

    private fun date(date: LocalDate, language: String): String = when (language) { "ja" -> JapaneseText.westernDate(date); "cs" -> date.format(CS); else -> date.format(EN) }

    /** 場所：… of a row, without the label; in English and Czech the hall's name where it is one of the known ones. */
    private fun venue(row: Row, language: String): String? {
        val ja = row.remark.firstOrNull { it.startsWith("場所：") }?.removePrefix("場所：") ?: return null
        if (language == "ja") return ja
        val known = VENUES.firstOrNull { ja.contains(it.first) } ?: return ja
        return if (language == "cs") known.second.second else known.second.first
    }

    /** A 本場所 as its rows tell it: the row of its days and, where the pages have them, those of 土俵祭, 番付発表 and 前売り開始. */
    private class Basho(val month: Int, val days: Row, val dohyo: Row?, val banzuke: Row?, val tickets: Row?)

    private val DOHYO = Words("本場所の初日の前日に土俵を清め、場所の無事を祈る儀式。", "The dohyō blessing (土俵祭, dohyō-matsuri) on the eve of the tournament: the dohyō is consecrated and a safe tournament prayed for.",
        "Posvěcení dohjó (土俵祭, dohjó-macuri) v předvečer turnaje: dohjó se posvětí a prosí se o turnaj bez nehod.")
    private val BANZUKE = Words("新しい番付が発表される日。", "The new ranking (番付, banzuke) is published.", "Vyhlašuje se nový žebříček (番付, banzuke).")
    private val TICKETS = Words("入場券の前売りが始まる日。", "The advance sale of tickets opens.", "Začíná předprodej vstupenek.")

    /** What the association's own pages say beyond the row, by a part of the row's link or name: a line on what it is, and lines kept in Japanese. */
    private class Extra(val key: String, val note: Words, val lines: List<String> = emptyList())
    private val EXTRAS = listOf(
        Extra("detail?id=737", Words("遠藤の引退と年寄・北陣の襲名を披露する引退相撲。", "Retirement Sumō of Endō, who takes the elder name Kitajin.", "Rozlučkové Sumó zápasníka Endóa, který přijímá starší jméno Kitadžin.")),
        Extra("detail?id=768", Words("福祉のための慈善の花相撲。", "The 59th NHK charity Sumō, an exhibition day for welfare.", "59. dobročinné Sumó NHK, exhibiční den ve prospěch sociální péče."),
            listOf("開場：午後0時10分　開始：午後1時　終演予定：午後5時30分")),
        Extra("detail?id=769", Words("一日限りの勝ち抜き戦。", "The 51st Grand Sumō Tournament, a knock-out held on a single day.", "51. Velký turnaj Sumó, jednodenní vyřazovací soutěž."),
            listOf("開場：11時　打出し（終了）：17時30分　※予定")),
        Extra("バンコク公演", Words("日・タイ修好140周年記念　大相撲バンコク公演。", "Grand Sumō in Bangkok, for 140 years of friendship between Japan and Thailand.", "Velké Sumó v Bangkoku ke 140 letům přátelství Japonska a Thajska.")),
    )

    private fun bashoLines(b: Basho, language: String, own: String): List<String> {
        val first = b.days.from
        val n = NAMES.getValue(b.month)
        val head = when (language) {
            "ja" -> (JapaneseText.eraYear(first)?.let { (era, y) -> era.name + (if (y == 1) "元" else JapaneseText.numeral(y)) + "年" } ?: "${first.year}年") + "${JapaneseText.numeral(b.month)}月場所（${n[0]}）"
            "cs" -> "${n[4]} turnaj ${first.year} (${n[0]}, ${n[3]})"
            else -> "${Month.of(b.month).getDisplayName(TextStyle.FULL, Locale.ENGLISH)} Tournament ${first.year} (${n[0]}, ${n[2]})"
        }
        val labels = when (language) {
            "ja" -> arrayOf("会場：", "土俵祭：", "初日：", "千秋楽：", "番付発表：", "前売り開始：")
            "cs" -> arrayOf("Místo: ", "Posvěcení dohjó: ", "První den: ", "Poslední den: ", "Vyhlášení žebříčku: ", "Začátek předprodeje: ")
            else -> arrayOf("Venue: ", "Dohyō blessing: ", "First day: ", "Last day: ", "Ranking published: ", "Advance sale opens: ")
        }
        return listOfNotNull(head, own, venue(b.days, language)?.let { labels[0] + it }, b.dohyo?.let { labels[1] + date(it.from, language) }, labels[2] + date(first, language),
            labels[3] + date(b.days.to, language), b.banzuke?.let { labels[4] + date(it.from, language) }, b.tickets?.let { labels[5] + date(it.from, language) })
    }

    private fun dayLine(n: Int, of: Int, language: String): String = when (language) {
        "ja" -> "${JapaneseText.numeral(n)}日目（全${JapaneseText.numeral(of)}日）"
        "cs" -> "$n. den z $of" + when (n) { 1 -> " — zahajovací den"; of -> " — závěrečný den"; 8 -> " — prostřední den"; else -> "" }
        else -> "Day $n of $of" + when (n) { 1 -> " — the opening day"; of -> " — the final day"; 8 -> " — the middle day"; else -> "" }
    }

    /** The kinds of entry beside the 本場所, by the short word: the name and the square's word in English and Czech. */
    private val KINDS = mapOf(
        "引退" to (("Retirement Sumō" to "Farewell") to ("Rozlučkové Sumó" to "Rozlučka")),
        "福祉" to (("Charity Sumō" to "Charity") to ("Dobročinné Sumó" to "Charita")),
        "大会" to (("One-day tournament" to "Knock-out") to ("Jednodenní turnaj" to "Turnaj")),
        "公演" to (("Grand Sumō abroad" to "Abroad") to ("Velké Sumó v zahraničí" to "Zahraničí")),
        "奉納" to (("Sumō offered at a shrine" to "Shrine") to ("Sumó obětované ve svatyni" to "Svatyně")),
        "行事" to (("Event" to "Event") to ("Akce" to "Akce")))
    private val SEASONS = mapOf('春' to ("Spring" to "Jarní"), '夏' to ("Summer" to "Letní"), '秋' to ("Autumn" to "Podzimní"), '冬' to ("Winter" to "Zimní"))

    /** A 巡業 or another entry in English or Czech: the kind translated, the association's own words after it. */
    private fun named(title: String, language: String): Pair<String, String> {
        val cs = language == "cs"
        if (title.contains("巡業")) {
            val season = SEASONS[title.firstOrNull()]?.let { if (cs) it.second else it.first }
            val place = title.substringAfter("：", "")
            val name = if (cs) (season?.let { "$it turné" } ?: "Turné") else (season?.let { "$it tour" } ?: "Tour")
            return (name + if (place.isEmpty()) " ($title)" else ": $place") to (if (cs) "Turné" else "Tour")
        }
        val kind = KINDS.getValue(shortOf(title)).let { if (cs) it.second else it.first }
        return "${kind.first}: $title" to kind.second
    }

    /** A day of a 本場所, or what belongs to one, in English or Czech. */
    private fun bashoNamed(n: Array<String>, language: String, en: Pair<String, String>, cs: Pair<String, String>): Pair<String, String> =
        if (language == "cs") "${n[3]}: ${cs.first}" to cs.second else "${n[2]}: ${en.first}" to en.second

    private fun shortOf(title: String): String = when {
        title.contains("巡業") -> "巡業"; title.contains("引退") -> "引退"; title.contains("福祉") -> "福祉"; title.contains("トーナメント") -> "大会"; title.contains("公演") -> "公演"
        title.contains("奉納") -> "奉納"; else -> "行事"
    }

    /** Every entry of [rows] by its day. */
    internal fun events(rows: List<Row>): Map<LocalDate, List<Event>> {
        // The rows of the 本場所, by month name and kind.
        val parts = rows.mapNotNull { r -> BASHO_ROW.find(r.title.replace(" ", ""))?.let { Triple(MONTH_WORDS.getValue(it.groupValues[1]), it.groupValues[2], r) } }
        fun before(month: Int, kind: String, first: LocalDate) = parts.firstOrNull { it.first == month && it.second == kind && !it.third.from.isAfter(first) && it.third.from.isAfter(first.minusDays(100)) }?.third
        val basho = parts.filter { it.second == "開催" }.map { (month, _, r) -> Basho(month, r, before(month, "「土俵祭」", r.from), before(month, "番付発表", r.from), before(month, "前売り開始", r.from)) }
        val out = ArrayList<Event>()
        val bashoRows = parts.map { it.third }.toSet()
        parts.forEach { (month, kind, r) ->
            val n = NAMES.getValue(month)
            val b = basho.firstOrNull { it.month == month && !it.days.from.isBefore(r.from) && it.days.from.isBefore(r.from.plusDays(100)) }
            fun lines(language: String, own: String) = if (b != null) bashoLines(b, language, own) else listOf(own) + r.remark
            when (kind) {
                "開催" -> {
                    val length = (r.to.toEpochDay() - r.from.toEpochDay()).toInt() + 1
                    for (i in 1..length) {
                        // 千秋楽 is the last day however many there are; the other names hold for the usual fifteen.
                        val name = if (i == length) dayName(DAYS) else if (i >= DAYS) JapaneseText.numeral(i) + "日" else dayName(i)
                        val reading = if (i == length) DAY_READINGS[DAYS - 1] else DAY_READINGS.getOrElse(i - 1) { "" }
                        out += Event(r.from.plusDays(i - 1L), n[0] + name, name, if (reading.isEmpty()) "" else n[1] + reading, r.link, 0, { l ->
                            bashoNamed(n, l, "day $i" + (when (i) { 1 -> ", the opening day"; length -> ", the final day"; 8 -> ", the middle day"; else -> "" }) to "Day $i",
                                "$i. den" + (when (i) { 1 -> ", zahajovací"; length -> ", závěrečný"; 8 -> ", prostřední"; else -> "" }) to "$i. den")
                        }) { lines(it, dayLine(i, length, it)) }
                    }
                }
                "「土俵祭」" -> out += Event(r.from, n[0] + "土俵祭", "土俵祭", n[1] + "どひょうまつり", r.link, 1, { bashoNamed(n, it, "dohyō blessing" to "Dohyō", "posvěcení dohjó" to "Dohjó") }) { lines(it, DOHYO.of(it)) }
                "番付発表" -> out += Event(r.from, n[0] + "番付発表", "番付", n[1] + "ばんづけはっぴょう", r.link, 2, { bashoNamed(n, it, "ranking published" to "Ranking", "vyhlášení žebříčku" to "Žebříček") }) { lines(it, BANZUKE.of(it)) }
                else -> out += Event(r.from, n[0] + "前売り開始", "前売", n[1] + "まえうりかいし", r.link, 3, { bashoNamed(n, it, "advance sale opens" to "Tickets", "začátek předprodeje" to "Lístky") }) { lines(it, TICKETS.of(it)) }
            }
        }
        rows.filter { it !in bashoRows }.forEach { r ->
            val tour = r.title.contains("巡業")
            val extra = EXTRAS.firstOrNull { r.link.contains(it.key) || r.title.contains(it.key) }
            var day = r.from
            while (!day.isAfter(r.to)) {
                out += Event(day, r.title, shortOf(r.title), "", r.link, if (tour) 5 else 4, { named(r.title, it) }) { language ->
                    val place = r.title.substringAfter("：", "")
                    val head = when {
                        extra != null -> extra.note.of(language)
                        !tour || language == "ja" -> null
                        language == "cs" -> "Turné (巡業)" + if (place.isEmpty()) "" else ": $place"
                        else -> "Regional tour (巡業)" + if (place.isEmpty()) "" else ": $place"
                    }
                    val span = if (r.to == r.from) null else when (language) { "ja" -> "期間："; "cs" -> "Koná se: "; else -> "Held: " } + date(r.from, language) + " – " + date(r.to, language)
                    val known = if (language == "ja") null else venue(r, language)?.takeIf { v -> r.remark.none { it == "場所：$v" } }?.let { (if (language == "cs") "Místo: " else "Venue: ") + it }
                    (listOfNotNull(head, known, span) + r.remark + extra?.lines.orEmpty()).ifEmpty { listOf(date(r.from, language)) }
                }
                day = day.plusDays(1)
            }
        }
        return out.sortedBy { it.rank }.groupBy { it.date }
    }

    /** The carried rows, with those of every page in [downloaded] put in place of the carried rows of the same page. */
    internal fun merged(downloaded: List<Row>): List<Row> {
        val pages = downloaded.map { it.page }.toSet()
        // A row comes once, whatever page brought it.
        return (SUMO_ROWS.filter { it.page !in pages } + downloaded).distinctBy { Triple(it.from, it.to, it.title) }
    }

    @Volatile private var byDay: Map<LocalDate, List<Event>> = events(SUMO_ROWS)

    /** Takes the rows of downloaded pages into the calendar; an empty list leaves the carried rows alone. */
    fun use(downloaded: List<Row>) { byDay = events(merged(downloaded)) }

    /** Every entry, by its day. */
    fun all(): Map<LocalDate, List<Event>> = byDay

    /** What Sumō has on [date]; empty on most days and outside what the pages hold. */
    fun on(date: LocalDate): List<Event> = byDay[date].orEmpty()
}

/** Reads a monthly page of the association's 大相撲スケジュール (sumo.or.jp/IrohaEventSchedule/index/2027-01), as served or as a browser saved it. */
object SumoPage {
    const val SITE = "https://sumo.or.jp"
    fun url(page: YearMonth): String = "$SITE/IrohaEventSchedule/index/$page"

    private val TABLE = Regex("<table[^>]*mdTable4[^>]*>(.*?)</table>", RegexOption.DOT_MATCHES_ALL)
    private val TR = Regex("<tr\\b.*?</tr>", RegexOption.DOT_MATCHES_ALL)
    private val TD = Regex("<td\\b[^>]*>(.*?)</td>", RegexOption.DOT_MATCHES_ALL)
    private val IMG = Regex("<img src='[^']*'[^>]*>|<img[^>]*>")
    private val TAG = Regex("<[^>]+>")
    private val BR = Regex("<br\\s*/?>", RegexOption.IGNORE_CASE)
    private val HREF = Regex("<a[^>]*href=[\"']?([^\"' >]+)")
    private val DAY = Regex("(\\d{1,2})月(\\d{1,2})日")
    private val ENTITY = Regex("&(#x?[0-9a-fA-F]+|[a-z]+);")

    private val NEIGHBOUR = Regex("<li class=\"?(prev|next)\"?[^>]*>\\s*<a[^>]*IrohaEventSchedule/index/(\\d{4}-\\d{2})")
    private val CANONICAL = Regex("<link[^>]*rel=\"?canonical\"?[^>]*IrohaEventSchedule/index/(\\d{4}-\\d{2})")

    /**
     * The month a page is of, as the page itself says: its canonical address, or else the month
     * after the one its "previous" arrow leads to, or before the one its "next" arrow leads to.
     * The address asked for is not proof — the site may answer with another month's page. Null
     * when the page says neither.
     */
    fun monthOf(html: String): YearMonth? =
        CANONICAL.find(html)?.let { runCatching { YearMonth.parse(it.groupValues[1]) }.getOrNull() }
            ?: NEIGHBOUR.find(html)?.let { m ->
                runCatching { YearMonth.parse(m.groupValues[2]).let { if (m.groupValues[1] == "prev") it.plusMonths(1) else it.minusMonths(1) } }.getOrNull()
            }

    /** True when the page leads on to a later month. */
    fun hasNext(html: String): Boolean = NEIGHBOUR.findAll(html).any { it.groupValues[1] == "next" }

    /** True when [html] is a page of the schedule — with rows or without — and not the answer the site gives a request it turns away. */
    fun isSchedule(html: String): Boolean = html.contains("相撲カレンダー") || TABLE.containsMatchIn(html)

    private fun text(html: String): String = ENTITY.replace(TAG.replace(IMG.replace(html, ""), "")) { m ->
        val e = m.groupValues[1]
        when {
            e == "amp" -> "&"; e == "lt" -> "<"; e == "gt" -> ">"; e == "quot" -> "\""; e == "nbsp" -> " "
            e.startsWith("#x") || e.startsWith("#X") -> e.drop(2).toIntOrNull(16)?.let { String(Character.toChars(it)) } ?: m.value
            e.startsWith("#") -> e.drop(1).toIntOrNull()?.let { String(Character.toChars(it)) } ?: m.value
            else -> m.value
        }
    }.replace(Regex("[\\s　 ]+"), " ").trim()

    /** The rows of the page of [page]; empty when the month has none. */
    fun parse(html: String, page: YearMonth): List<Sumo.Row> {
        val table = TABLE.find(html)?.groupValues?.get(1) ?: return emptyList()
        return TR.findAll(table).mapNotNull { tr ->
            val cells = TD.findAll(tr.value).map { it.groupValues[1] }.toList()
            if (cells.size < 2) return@mapNotNull null
            val days = DAY.findAll(text(cells[0])).map { it.groupValues[1].toInt() to it.groupValues[2].toInt() }.toList()
            val title = text(cells[1])
            if (days.isEmpty() || title.isEmpty()) return@mapNotNull null
            runCatching {
                val (m1, d1) = days.first(); val (m2, d2) = days.last()
                // A row belongs to its page's year; one that begins in the last months on a January page began the year before, and one that ends in an earlier month ends the year after.
                val from = LocalDate.of(page.year - (if (m1 > page.monthValue + 6) 1 else 0), m1, d1)
                val to = LocalDate.of(from.year + (if (m2 < m1) 1 else 0), m2, d2)
                val link = HREF.find(cells[1])?.groupValues?.get(1).orEmpty().let { if (it.startsWith("/")) SITE + it else it }.replace("&amp;", "&")
                val remark = BR.split(cells.getOrElse(2) { "" }).map { text(it) }.filter { it.isNotEmpty() && it != "詳しくはこちら" }
                Sumo.Row(page.toString(), from, to, title, link, remark)
            }.getOrNull()
        }.toList()
    }
}
