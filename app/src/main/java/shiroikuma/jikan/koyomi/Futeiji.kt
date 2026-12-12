package shiroikuma.jikan.koyomi

/**
 * 不定時法, the unequal hours of the Edo period: the day from 明け六つ to 暮れ六つ and the night
 * from 暮れ六つ to the next 明け六つ are each divided into six equal parts, so that a part of the
 * day and a part of the night differ in length and both change through the year.
 *
 * The bells count 六, 五, 四, 九, 八, 七 from dawn, and again from dusk. A zodiac hour (卯 at dawn,
 * 酉 at dusk, 午 at noon, 子 at midnight) has its bell in its middle; with [bellIsStart] it begins
 * at its bell instead, which is how the hours are often explained today. Either way a zodiac hour
 * has four quarters — 丑三つ is the third quarter of 丑.
 *
 * Pure arithmetic: where dawn and dusk come from (the sun 7°21′40″ below the horizon) is the
 * caller's business.
 */
object Futeiji {
    /** The sun's altitude at 明け六つ and 暮れ六つ, in degrees: −7°21′40″, the 寛政暦's definition. */
    const val ALTITUDE = -(7 + 21 / 60.0 + 40 / 3600.0)

    val BELLS = intArrayOf(6, 5, 4, 9, 8, 7)
    const val SIGNS = "子丑寅卯辰巳午未申酉戌亥"
    // The names in common use, each with a published reading (see Jiten). 国立天文台's 暦Wiki words four of them otherwise —
    // 朝四つ, 夜五つ, 暁九つ, 暁八つ — which the list of the hours mentions beside them.
    private val DAY_NAMES = arrayOf("明け六つ", "朝五つ", "昼四つ", "昼九つ", "昼八つ", "夕七つ")
    private val NIGHT_NAMES = arrayOf("暮れ六つ", "宵五つ", "夜四つ", "夜九つ", "夜八つ", "暁七つ")
    private const val DAWN_SIGN = 3
    private const val DUSK_SIGN = 9

    /**
     * A moment in the unequal hours. [unit] counts the parts since dawn or dusk, 0 to 5, and
     * [part] is how far through that part the moment is, 0 to 1. [sign] is the zodiac hour, 0 for
     * 子, and [quarter] its quarter, 1 to 4. [unitMillis] is the length of one part now.
     */
    class Moment(val night: Boolean, val unit: Int, val part: Double, val sign: Int, val quarter: Int, val unitMillis: Double) {
        val bell: Int get() = BELLS[unit]
        /** 昼九つ, 暁七つ … : the bell that rang last. */
        val bellName: String get() = (if (night) NIGHT_NAMES else DAY_NAMES)[unit]
        val signName: String get() = SIGNS[sign].toString()
    }

    /** [t] within the half day that runs from [start] to [end]; [night] says which half it is. */
    fun at(t: Long, start: Long, end: Long, night: Boolean, bellIsStart: Boolean = false): Moment {
        val length = (end - start) / 6.0
        val along = ((t - start) / length).coerceIn(0.0, 5.999999)
        val unit = along.toInt()
        val part = along - unit
        val base = (if (night) DUSK_SIGN else DAWN_SIGN) + unit
        // With the bell in the middle, the second half of a part already belongs to the next zodiac hour.
        val late = !bellIsStart && part >= 0.5
        val sign = (base + if (late) 1 else 0) % 12
        val quarter = if (bellIsStart) (part * 4).toInt() + 1 else ((part * 4).toInt() + 2) % 4 + 1
        return Moment(night, unit, part, sign, quarter, length)
    }

    /** The six bells of a half day: when each rings. */
    fun bells(start: Long, end: Long): LongArray = LongArray(6) { start + ((end - start) / 6.0 * it).toLong() }

    fun bellName(night: Boolean, unit: Int): String = (if (night) NIGHT_NAMES else DAY_NAMES)[unit]

    /** The zodiac hour whose bell is number [unit] of the half day. */
    fun bellSign(night: Boolean, unit: Int): Int = ((if (night) DUSK_SIGN else DAWN_SIGN) + unit) % 12
}
