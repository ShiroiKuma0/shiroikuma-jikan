package shiroikuma.jikan.jtext

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/**
 * Date and time written out in Japanese, with kanji numerals: 午前六時四十五分, 令和八年十二月十二日（土曜日）.
 * Pure Kotlin on java.time, so every format is tested on the PC.
 */
object JapaneseText {

    private val DIGITS = arrayOf("", "一", "二", "三", "四", "五", "六", "七", "八", "九")
    private const val MAX_NUMERAL = 9999

    /** 0 → 〇, 10 → 十, 29 → 二十九, 105 → 百五, 2026 → 二千二十六. Above 9999 or below 0: Arabic digits. */
    fun numeral(n: Int): String {
        if (n == 0) return "〇"
        if (n < 0 || n > MAX_NUMERAL) return n.toString()
        val sb = StringBuilder()
        var rest = n
        for ((unit, mark) in listOf(1000 to "千", 100 to "百", 10 to "十")) {
            val d = rest / unit
            rest %= unit
            // 一千, 一百 and 一十 are written without the 一 in everyday numbers
            if (d > 0) sb.append(if (d == 1) "" else DIGITS[d]).append(mark)
        }
        sb.append(DIGITS[rest])
        return sb.toString()
    }

    /** Each digit by itself, as a year is sometimes written: 2026 → 二〇二六. */
    fun digitByDigit(n: Int): String =
        n.toString().map { if (it == '0') "〇" else DIGITS[it - '0'] }.joinToString("")

    /**
     * The clock reading: 14:53 → 午後二時五十三分, 9:30 → 午前九時半, 9:00 → 午前九時;
     * noon and midnight are 正午 and 正子, their half hours 正午半 and 正子半.
     * With [seconds], a seconds part is added and 半 and the special words are not used,
     * so that the text does not change its shape from one second to the next.
     */
    fun clock(time: LocalTime, seconds: Boolean = false): String {
        val hour = time.hour
        val minute = time.minute
        if (!seconds) {
            when {
                hour == 12 && minute == 0 -> return "正午"
                hour == 12 && minute == 30 -> return "正午半"
                hour == 0 && minute == 0 -> return "正子"
                hour == 0 && minute == 30 -> return "正子半"
            }
        }
        val period = if (hour < 12) "午前" else "午後"
        val hour12 = when {
            hour == 0 -> 12
            hour <= 12 -> hour
            else -> hour - 12
        }
        val head = "$period${numeral(hour12)}時"
        if (seconds) return "$head${numeral(minute)}分${numeral(time.second)}秒"
        return head + when (minute) {
            0 -> ""
            30 -> "半"
            else -> "${numeral(minute)}分"
        }
    }

    /** The clock reading of [instant] on the wall clock of [zone]. */
    fun clock(instant: Instant, zone: ZoneId, seconds: Boolean = false): String =
        clock(instant.atZone(zone).toLocalTime(), seconds)

    /** The 24-hour reading: 14:53 → 十四時五十三分, 0:05 → 零時五分. */
    fun clock24(time: LocalTime, seconds: Boolean = false): String {
        val hour = if (time.hour == 0) "零" else numeral(time.hour)
        val sb = StringBuilder("${hour}時")
        if (time.minute != 0 || seconds) sb.append("${numeral(time.minute)}分")
        if (seconds) sb.append("${numeral(time.second)}秒")
        return sb.toString()
    }

    /**
     * A length of time: 6 → 六秒, 210 → 三分半, 403 → 六分四十三秒, 5400 → 一時間半.
     * A trailing half minute or half hour becomes 半 of the unit above it.
     */
    fun duration(totalSeconds: Long): String {
        if (totalSeconds <= 0) return "零秒"
        val hours = (totalSeconds / 3600).toInt()
        val minutes = (totalSeconds % 3600 / 60).toInt()
        val seconds = (totalSeconds % 60).toInt()
        return buildString {
            if (hours > 0) append("${numeral(hours)}時間")
            if (hours > 0 && minutes == 30 && seconds == 0) {
                append("半")
            } else {
                if (minutes > 0) append("${numeral(minutes)}分")
                if (minutes > 0 && seconds == 30) append("半") else if (seconds > 0) append("${numeral(seconds)}秒")
            }
        }
    }

    fun weekday(day: DayOfWeek): String = when (day) {
        DayOfWeek.MONDAY -> "月"
        DayOfWeek.TUESDAY -> "火"
        DayOfWeek.WEDNESDAY -> "水"
        DayOfWeek.THURSDAY -> "木"
        DayOfWeek.FRIDAY -> "金"
        DayOfWeek.SATURDAY -> "土"
        DayOfWeek.SUNDAY -> "日"
    } + "曜日"

    /** 十二月十二日 */
    fun monthDay(date: LocalDate): String = "${numeral(date.monthValue)}月${numeral(date.dayOfMonth)}日"

    /** 二千二十六年十二月十二日（土曜日）; with [digitYear] the year is 二〇二六年. */
    fun westernDate(date: LocalDate, withWeekday: Boolean = true, digitYear: Boolean = false): String {
        val year = if (digitYear) digitByDigit(date.year) else numeral(date.year)
        return "${year}年${monthDay(date)}" + if (withWeekday) "（${weekday(date.dayOfWeek)}）" else ""
    }

    /** One of the modern eras, each counted from its first day. */
    data class Era(val name: String, val start: LocalDate)

    /**
     * The eras since the solar calendar was adopted on 1873-01-01 (明治6). 明治 is listed from that day
     * only: before it, dates were lunisolar and a plain conversion would be wrong.
     */
    val MODERN_ERAS: List<Era> = listOf(
        Era("令和", LocalDate.of(2019, 5, 1)),
        Era("平成", LocalDate.of(1989, 1, 8)),
        Era("昭和", LocalDate.of(1926, 12, 25)),
        Era("大正", LocalDate.of(1912, 7, 30)),
        Era("明治", LocalDate.of(1873, 1, 1)),
    )
    private const val MEIJI_FIRST_YEAR = 1868

    /** The era of [date] and the year within it, or null before 1873-01-01. */
    fun eraYear(date: LocalDate): Pair<Era, Int>? {
        val era = MODERN_ERAS.firstOrNull { !date.isBefore(it.start) } ?: return null
        val firstYear = if (era.name == "明治") MEIJI_FIRST_YEAR else era.start.year
        return era to (date.year - firstYear + 1)
    }

    /** 令和八年十二月十二日（土曜日）; the first year of an era is 元年. Null before 1873-01-01. */
    fun imperialDate(date: LocalDate, withWeekday: Boolean = true): String? {
        val (era, year) = eraYear(date) ?: return null
        val y = if (year == 1) "元" else numeral(year)
        return "${era.name}${y}年${monthDay(date)}" + if (withWeekday) "（${weekday(date.dayOfWeek)}）" else ""
    }
}
