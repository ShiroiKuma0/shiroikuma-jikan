package shiroikuma.jikan.koyomi

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import shiroikuma.jikan.astro.Sky

/**
 * 国民の祝日. From 1955 to 2050 they are read from a table — 1955 to 1969 from the Cabinet Office's
 * list (内閣府, syukujitsu.csv), 1970 to 2050 from holiday-jp/holiday_jp (MIT); past
 * it they follow from today's law — the fixed days, the Mondays, the two equinoxes, 振替休日 and
 * the day between two holidays. From the law's first day, 20 July 1948, to 1954 they follow from
 * the law as it then was: nine days, the two equinoxes on the day the sun reaches them in Japan.
 */
object Holidays {
    const val TABLE_FIRST = 1955
    const val TABLE_LAST = 2050
    const val SUBSTITUTE = "振替休日"

    /** Reads the table: one line per day, the date, a tab, the name. */
    fun parse(text: String): Map<LocalDate, String> = text.lineSequence().filter { it.length > 11 }.associate { LocalDate.parse(it.substring(0, 10)) to it.substring(11) }

    /** The holidays of [year] by today's law. */
    fun byLaw(year: Int): Map<LocalDate, String> {
        fun monday(month: Int, nth: Int) = LocalDate.of(year, month, 1).with(TemporalAdjusters.dayOfWeekInMonth(nth, DayOfWeek.MONDAY))
        val seasons = Sky.seasonsOf(year)
        val days = sortedMapOf(
            LocalDate.of(year, 1, 1) to "元日", monday(1, 2) to "成人の日", LocalDate.of(year, 2, 11) to "建国記念の日", LocalDate.of(year, 2, 23) to "天皇誕生日",
            LocalDate.ofEpochDay(Koyomi.jstDay(seasons[0])) to "春分の日", LocalDate.of(year, 4, 29) to "昭和の日", LocalDate.of(year, 5, 3) to "憲法記念日",
            LocalDate.of(year, 5, 4) to "みどりの日", LocalDate.of(year, 5, 5) to "こどもの日", monday(7, 3) to "海の日", LocalDate.of(year, 8, 11) to "山の日",
            monday(9, 3) to "敬老の日", LocalDate.ofEpochDay(Koyomi.jstDay(seasons[2])) to "秋分の日", monday(10, 2) to "スポーツの日",
            LocalDate.of(year, 11, 3) to "文化の日", LocalDate.of(year, 11, 23) to "勤労感謝の日")
        val out = days.toSortedMap()
        // A holiday on a Sunday is made up for on the next day that is not one.
        // The table names that day after the holiday right before it.
        days.keys.filter { it.dayOfWeek == DayOfWeek.SUNDAY }.forEach { date ->
            var next = date.plusDays(1)
            while (next in days) next = next.plusDays(1)
            out[next] = "${days[next.minusDays(1)]} $SUBSTITUTE"
        }
        // A day between two holidays is a day off.
        days.keys.forEach { date -> val between = date.plusDays(1); if (between !in out && date.plusDays(2) in days && between.dayOfWeek != DayOfWeek.SUNDAY) out[between] = "休日" }
        return out
    }

    /** The first day of 国民の祝日に関する法律 (昭和23年法律第178号). */
    val LAW_FROM: LocalDate = LocalDate.of(1948, 7, 20)

    /** The holidays of a year from 1948 to 1954, by the law of 1948: no day in lieu existed yet. */
    fun early(year: Int): Map<LocalDate, String> {
        if (year < LAW_FROM.year || year >= TABLE_FIRST) return emptyMap()
        val seasons = Sky.seasonsOf(year)
        return sortedMapOf(
            LocalDate.of(year, 1, 1) to "元日", LocalDate.of(year, 1, 15) to "成人の日", LocalDate.ofEpochDay(Koyomi.jstDay(seasons[0])) to "春分の日",
            LocalDate.of(year, 4, 29) to "天皇誕生日", LocalDate.of(year, 5, 3) to "憲法記念日", LocalDate.of(year, 5, 5) to "こどもの日",
            LocalDate.ofEpochDay(Koyomi.jstDay(seasons[2])) to "秋分の日", LocalDate.of(year, 11, 3) to "文化の日", LocalDate.of(year, 11, 23) to "勤労感謝の日").filterKeys { it >= LAW_FROM }
    }

    private val lawCache = HashMap<Int, Map<LocalDate, String>>()

    /** The holiday on [date], from [table] within its years and from the law before and after them. */
    fun on(date: LocalDate, table: Map<LocalDate, String>): String? =
        when {
            date.year < TABLE_FIRST -> synchronized(lawCache) { lawCache.getOrPut(date.year) { early(date.year) } }[date]
            date.year <= TABLE_LAST -> table[date]
            else -> synchronized(lawCache) { lawCache.getOrPut(date.year) { byLaw(date.year) } }[date]
        }

    private val NAMES = mapOf(
        "元日" to ("New Year’s Day" to "Nový rok"), "成人の日" to ("Coming of Age Day" to "Den dospělosti"), "建国記念の日" to ("National Foundation Day" to "Den založení státu"),
        "天皇誕生日" to ("The Emperor’s Birthday" to "Císařovy narozeniny"), "春分の日" to ("Vernal Equinox Day" to "Den jarní rovnodennosti"), "昭和の日" to ("Shōwa Day" to "Den Šówa"),
        "憲法記念日" to ("Constitution Memorial Day" to "Den ústavy"), "みどりの日" to ("Greenery Day" to "Den zeleně"), "こどもの日" to ("Children’s Day" to "Den dětí"),
        "海の日" to ("Marine Day" to "Den moře"), "山の日" to ("Mountain Day" to "Den hor"), "敬老の日" to ("Respect for the Aged Day" to "Den úcty ke starším"),
        "秋分の日" to ("Autumnal Equinox Day" to "Den podzimní rovnodennosti"), "体育の日" to ("Health and Sports Day" to "Den sportu"), "スポーツの日" to ("Sports Day" to "Den sportu"),
        "体育の日（スポーツの日）" to ("Sports Day" to "Den sportu"), "文化の日" to ("Culture Day" to "Den kultury"), "勤労感謝の日" to ("Labour Thanksgiving Day" to "Den díků za práci"),
        "休日" to ("Day off between holidays" to "Volno mezi svátky"), "休日（祝日扱い）" to ("Day off" to "Den volna"), "大喪の礼" to ("Funeral of the Shōwa Emperor" to "Pohřeb císaře Šówa"),
        "即位礼正殿の儀" to ("Enthronement ceremony" to "Obřad nastolení císaře"), "結婚の儀" to ("Wedding of the Crown Prince" to "Svatba korunního prince"))

    /** The name as the table has it, and behind it what it means in English or Czech. */
    fun label(name: String, language: String): String {
        if (language == "ja") return name
        val substitute = name.endsWith(" $SUBSTITUTE")
        val base = name.removeSuffix(" $SUBSTITUTE")
        val pair = NAMES[base] ?: return name
        val meaning = if (language == "cs") pair.second else pair.first
        return "$name — $meaning" + if (substitute) (if (language == "cs") ", náhradní volno" else ", day in lieu") else ""
    }
}
