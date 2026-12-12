package shiroikuma.jikan.koyomi

import java.time.LocalDate
import java.util.concurrent.ConcurrentHashMap
import shiroikuma.jikan.astro.Sky

/**
 * The Japanese calendars of a day: 二十四節気 and 七十二候 from the sun's longitude, 旧暦 from 朔
 * and 中気 reckoned in Japan's standard time, and what follows from them — 六曜, 干支 and the 暦注
 * that could be checked.
 *
 * 旧暦 follows the 天保暦's rules with today's astronomy, as every printed 旧暦 does: a month
 * begins on the day of 朔, the month that holds 冬至 is the 11th, and when thirteen months lie
 * between two such months, the first of them without a 中気 is the leap month. For 2033–2034,
 * where the 天保暦's own rules contradict each other, this gives 閏11月, the reading the
 * 日本カレンダー暦文化振興協会 recommends.
 */
object Koyomi {
    private const val DAY = 86_400_000L
    private const val JST = 9 * 3_600_000L

    val SEKKI = arrayOf("小寒", "大寒", "立春", "雨水", "啓蟄", "春分", "清明", "穀雨", "立夏", "小満", "芒種", "夏至",
        "小暑", "大暑", "立秋", "処暑", "白露", "秋分", "寒露", "霜降", "立冬", "小雪", "大雪", "冬至")

    /** 七十二候 in the 略本暦's wording, from 立春. */
    val KO = arrayOf(
        "東風解凍", "黄鶯睍睆", "魚上氷", "土脉潤起", "霞始靆", "草木萌動", "蟄虫啓戸", "桃始笑", "菜虫化蝶",
        "雀始巣", "桜始開", "雷乃発声", "玄鳥至", "鴻雁北", "虹始見", "葭始生", "霜止出苗", "牡丹華",
        "蛙始鳴", "蚯蚓出", "竹笋生", "蚕起食桑", "紅花栄", "麦秋至", "蟷螂生", "腐草為蛍", "梅子黄",
        "乃東枯", "菖蒲華", "半夏生", "温風至", "蓮始開", "鷹乃学習", "桐始結花", "土潤溽暑", "大雨時行",
        "涼風至", "寒蝉鳴", "蒙霧升降", "綿柎開", "天地始粛", "禾乃登", "草露白", "鶺鴒鳴", "玄鳥去",
        "雷乃収声", "蟄虫坏戸", "水始涸", "鴻雁来", "菊花開", "蟋蟀在戸", "霜始降", "霎時施", "楓蔦黄",
        "山茶始開", "地始凍", "金盞香", "虹蔵不見", "朔風払葉", "橘始黄", "閉塞成冬", "熊蟄穴", "鱖魚群",
        "乃東生", "麋角解", "雪下出麦", "芹乃栄", "水泉動", "雉始雊", "款冬華", "水沢腹堅", "鶏始乳")

    val ROKUYO = arrayOf("大安", "赤口", "先勝", "友引", "先負", "仏滅")
    val MONTH_NAMES = arrayOf("睦月", "如月", "弥生", "卯月", "皐月", "水無月", "文月", "葉月", "長月", "神無月", "霜月", "師走")
    const val STEMS = "甲乙丙丁戊己庚辛壬癸"
    const val BRANCHES = "子丑寅卯辰巳午未申酉戌亥"

    /** The day in Japan, as days since 1970-01-01, that holds [millis]. */
    fun jstDay(millis: Long): Long = Math.floorDiv(millis + JST, DAY)
    /** The last instant of a day in Japan. */
    private fun endOf(day: Long): Long = (day + 1) * DAY - JST - 1

    /** An angle brought into 0 to 360. */
    private fun turn(degrees: Double): Double = ((degrees % 360.0) + 360.0) % 360.0

    private val sekkiCache = ConcurrentHashMap<Int, LongArray>()

    /** The 24 節気 of a Gregorian year as instants, from 小寒 (285°) to 冬至 (270°). */
    fun sekki(year: Int): LongArray = sekkiCache.getOrPut(year) {
        val january = LocalDate.of(year, 1, 1).toEpochDay() * DAY
        LongArray(24) { k ->
            val about = january + ((4.5 + k * 15.218) * DAY).toLong()
            Sky.sunLongitudeAt((285.0 + 15 * k) % 360, about - 6 * DAY, 12.0) ?: about
        }
    }

    /** The 節気 that begins on [day], as an index into [SEKKI], or −1. */
    fun sekkiOn(day: Long): Int {
        val year = LocalDate.ofEpochDay(day).year
        return sekki(year).indexOfFirst { jstDay(it) == day }
    }

    /** The 節気 whose span holds the end of [day], as an index into [SEKKI]. */
    fun sekkiOf(day: Long): Int = (turn(Sky.sunLongitude(endOf(day)) - 285.0) / 15).toInt().coerceIn(0, 23)

    /** The 候 whose span holds the end of [day], as an index into [KO]. */
    fun koOf(day: Long): Int = (turn(Sky.sunLongitude(endOf(day)) - 315.0) / 5).toInt().coerceIn(0, 71)

    /** A day of 旧暦. [year] is the Western year the lunar year is counted with; [monthLength] is 29 or 30. */
    data class Kyureki(val year: Int, val month: Int, val leap: Boolean, val day: Int, val monthLength: Int)

    /** The months from the one that holds 冬至 of the year before to the one that holds 冬至 of the year. */
    private class Sui(val starts: LongArray, val months: IntArray, val leaps: BooleanArray, val years: IntArray)

    private val suiCache = ConcurrentHashMap<Int, Sui>()

    private fun sui(year: Int): Sui = suiCache.getOrPut(year) {
        val solstice0 = jstDay(sekki(year - 1)[23])
        val solstice1 = jstDay(sekki(year)[23])
        val moons = ArrayList<Long>()
        var moon = Sky.lastNewMoon(endOf(solstice0))!!
        while (jstDay(moon) <= solstice1) {
            moons += jstDay(moon)
            moon = Sky.nextMoonPhase(moon + 20 * DAY, 0.0)!!
        }
        val starts = moons.toLongArray()            // the last entry is the 11th month of the next round
        val n = starts.size - 1
        val chuki = (sekki(year - 1).filterIndexed { i, _ -> i % 2 == 1 } + sekki(year).filterIndexed { i, _ -> i % 2 == 1 }).map { jstDay(it) }
        val months = IntArray(n); val leaps = BooleanArray(n); val years = IntArray(n)
        var number = 11
        var leapGiven = n != 13
        var turned = false
        for (i in 0 until n) {
            if (i > 0) {
                val bare = chuki.none { it >= starts[i] && it < starts[i + 1] }
                if (!leapGiven && bare) { leaps[i] = true; leapGiven = true } else { number = number % 12 + 1; if (number == 1) turned = true }
            }
            months[i] = number
            years[i] = if (turned) year else year - 1
        }
        Sui(starts, months, leaps, years)
    }

    /** 旧暦 of a day given as days since 1970-01-01. */
    fun kyureki(day: Long): Kyureki {
        val year = LocalDate.ofEpochDay(day).year
        val s = sui(year).let { if (day >= it.starts.last()) sui(year + 1) else it }
        val i = s.starts.indexOfLast { it <= day }.coerceIn(0, s.months.size - 1)
        return Kyureki(s.years[i], s.months[i], s.leaps[i], (day - s.starts[i]).toInt() + 1, (s.starts[i + 1] - s.starts[i]).toInt())
    }

    fun kyureki(date: LocalDate): Kyureki = kyureki(date.toEpochDay())

    /** 六曜 as an index into [ROKUYO]: the month and the day of 旧暦 added up, by sixes. */
    fun rokuyo(k: Kyureki): Int = (k.month + k.day) % 6

    /** A place in the cycle of sixty, 0 for 甲子. */
    fun kanshiName(index: Int): String = "" + STEMS[index % 10] + BRANCHES[index % 12]
    /** The day's 干支: 2000-01-01 was 戊午. */
    fun dayKanshi(day: Long): Int = Math.floorMod(day + 17, 60L).toInt()
    /** The year's 干支, for the year of 旧暦: 1984 was 甲子. */
    fun yearKanshi(year: Int): Int = Math.floorMod(year - 4, 60)

    /** 天赦日: 戊寅 from 立春, 甲午 from 立夏, 戊申 from 立秋, 甲子 from 立冬. */
    fun isTenshabi(day: Long): Boolean {
        val season = (turn(Sky.sunLongitude(endOf(day)) - 315.0) / 90).toInt().coerceIn(0, 3)
        return dayKanshi(day) == intArrayOf(14, 30, 44, 0)[season]
    }

    val CHOKU = arrayOf("建", "除", "満", "平", "定", "執", "破", "危", "成", "納", "開", "閉")

    /** The 節月 of a day, 0 for 寅 (from 立春) to 11 for 丑 (from 小寒); a 節月 begins on the day its 節 falls on. */
    fun setsugetsu(day: Long): Int = (turn(Sky.sunLongitude(endOf(day)) - 315.0) / 30).toInt().coerceIn(0, 11)

    /** The day's place among the twelve branches, 0 for 子. */
    fun dayBranch(day: Long): Int = dayKanshi(day) % 12

    /** 十二直 as an index into [CHOKU]: 建 on the day whose branch is the 節月's own. */
    fun choku(day: Long): Int = Math.floorMod(dayBranch(day) - (setsugetsu(day) + 2), 12)

    // By 節月 from 寅: the two branches of 一粒万倍日, and the one of 三隣亡.
    private val MANBAI = arrayOf(1 to 6, 2 to 9, 0 to 3, 3 to 4, 5 to 6, 6 to 9, 0 to 7, 3 to 8, 6 to 9, 9 to 10, 0 to 11, 0 to 3)
    private val SANRINBO = intArrayOf(11, 2, 6)

    fun isManbaibi(day: Long): Boolean = MANBAI[setsugetsu(day)].let { dayBranch(day) == it.first || dayBranch(day) == it.second }
    fun isSanrinbo(day: Long): Boolean = dayBranch(day) == SANRINBO[setsugetsu(day) % 3]

    /** One 年号: the period it is listed under, its name and reading, and the Western years it began and ended in (0 for none yet). */
    class Nengo(val period: String, val name: String, val reading: String, val from: Int, val to: Int)

    /** Reads the list of 年号: period, name, reading, first day and last day, tab-separated. */
    fun parseNengo(text: String): List<Nengo> = text.lineSequence().map { it.split('\t') }.filter { it.size >= 5 }
        .map { Nengo(it[0], it[1], it[2], it[3].take(4).toInt(), it[4].take(4).toInt()) }.toList()

    /** 不成就日: eight days apart, from a day that depends on the month of 旧暦. */
    fun isFujojubi(k: Kyureki): Boolean = (k.day - intArrayOf(3, 2, 1, 4, 5, 6)[(k.month - 1) % 6]).let { it >= 0 && it % 8 == 0 }
}
