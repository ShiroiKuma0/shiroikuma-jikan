package shiroikuma.jikan.widget

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import shiroikuma.jikan.alarm.Alarms
import shiroikuma.jikan.jtext.JapaneseText
import shiroikuma.jikan.sk.SkLanguage
import shiroikuma.jikan.ui.AppState
import shiroikuma.jikan.ui.world.WorldStore
import shiroikuma.jikan.ui.world.utcOffset

/**
 * The values of this app for whoever draws them — 白い熊 自由作業盤's widgets above all, which tick
 * by the minute and are drawn there. Read-only: one row per value, in two columns, "key" and
 * "value", computed at the moment of the query. Nothing can be written.
 *
 * content://shiroikuma.jikan.values            every value
 * content://shiroikuma.jikan.values/<key>      one value
 */
class ValuesProvider : ContentProvider() {
    override fun onCreate(): Boolean = true

    private fun values(): List<Pair<String, String>> {
        val context = context ?: return emptyList()
        runCatching { AppState.init(context) }
        val now = ZonedDateTime.now()
        val out = mutableListOf<Pair<String, String>>()
        out += "time" to "%02d:%02d".format(now.hour, now.minute)
        out += "time_ja" to JapaneseText.clock(now.toLocalTime())
        out += "time_ja_24" to JapaneseText.clock24(now.toLocalTime())
        out += "date" to now.toLocalDate().toString()
        out += "date_ja" to JapaneseText.westernDate(now.toLocalDate())
        out += "date_ja_era" to JapaneseText.imperialDate(now.toLocalDate()).orEmpty()
        out += "weekday_ja" to JapaneseText.weekday(now.dayOfWeek)
        // Today's 暦, as Japan's calendars have it for this phone's date.
        runCatching {
            val day = now.toLocalDate().toEpochDay()
            val k = shiroikuma.jikan.koyomi.Koyomi.kyureki(day)
            out += "kyureki" to (if (k.leap) "閏" else "") + "${k.month}月${k.day}日"
            out += "kyureki_ja" to (if (k.leap) "閏" else "") + JapaneseText.numeral(k.month) + "月" + JapaneseText.numeral(k.day) + "日"
            out += "kyureki_month_name" to shiroikuma.jikan.koyomi.Koyomi.MONTH_NAMES[k.month - 1]
            out += "rokuyo" to shiroikuma.jikan.koyomi.Koyomi.ROKUYO[shiroikuma.jikan.koyomi.Koyomi.rokuyo(k)]
            out += "kanshi_year" to shiroikuma.jikan.koyomi.Koyomi.kanshiName(shiroikuma.jikan.koyomi.Koyomi.yearKanshi(k.year))
            out += "kanshi_day" to shiroikuma.jikan.koyomi.Koyomi.kanshiName(shiroikuma.jikan.koyomi.Koyomi.dayKanshi(day))
            out += "sekki" to shiroikuma.jikan.koyomi.Koyomi.SEKKI[shiroikuma.jikan.koyomi.Koyomi.sekkiOf(day)]
            out += "ko" to shiroikuma.jikan.koyomi.Koyomi.KO[shiroikuma.jikan.koyomi.Koyomi.koOf(day)]
        }
        // The countdowns, soonest first: name, whole days until the day (negative afterwards), and the moment.
        runCatching {
            val list = shiroikuma.jikan.ui.tools.Countdowns.parse(if (AppState.readable) AppState.string(shiroikuma.jikan.ui.tools.Countdowns.KEY) else "").sortedBy { it.at }
            out += "countdown_count" to list.size.toString()
            list.forEachIndexed { i, c ->
                out += "countdown_${i + 1}_name" to c.name
                out += "countdown_${i + 1}_days" to shiroikuma.jikan.ui.tools.Countdowns.days(c.at, System.currentTimeMillis(), ZoneId.systemDefault()).toString()
                out += "countdown_${i + 1}_millis" to c.at.toString()
            }
        }
        // 和時計 and the sky at the place chosen there: the first place of the world clock until another is picked.
        runCatching {
            if (AppState.readable) {
                val place = shiroikuma.jikan.ui.sky.Place.current()
                val t = System.currentTimeMillis()
                fun hm(millis: Long?): String = millis?.let { Instant.ofEpochMilli(it).atZone(place.zoneId).let { z -> "%02d:%02d".format(z.hour, z.minute) } }.orEmpty()
                val half = shiroikuma.jikan.ui.sky.halfDay(t, place)
                val other = shiroikuma.jikan.ui.sky.halfDay(half.end + 60_000, place)
                val m = shiroikuma.jikan.koyomi.Futeiji.at(t, half.start, half.end, half.night, AppState.bool("wadokei_bell_start", false))
                val dayHalf = if (half.night) other else half
                out += "sky_place" to place.nameIn("ja")
                out += "wadokei_hour" to m.signName + "の刻"
                out += "wadokei_quarter" to m.quarter.toString()
                out += "wadokei_text" to m.signName + "の刻 " + JapaneseText.numeral(m.quarter) + "つ"
                out += "wadokei_bell" to m.bellName
                out += "wadokei_next_bell" to shiroikuma.jikan.koyomi.Futeiji.bellName(if (m.unit == 5) !half.night else half.night, (m.unit + 1) % 6)
                out += "wadokei_next_bell_time" to hm(half.start + (m.unitMillis * (m.unit + 1)).toLong())
                out += "wadokei_dawn" to hm(dayHalf.start)
                out += "wadokei_dusk" to hm(dayHalf.end)
                out += "wadokei_fixed" to (if (half.fixed) "1" else "0")
                val start = Instant.ofEpochMilli(t).atZone(place.zoneId).toLocalDate().atStartOfDay(place.zoneId).toInstant().toEpochMilli()
                val sky = shiroikuma.jikan.astro.Sky
                out += "sunrise" to hm(sky.riseSet(false, start, place.lat, place.lon, true))
                out += "sunset" to hm(sky.riseSet(false, start, place.lat, place.lon, false))
                out += "moonrise" to hm(sky.riseSet(true, start, place.lat, place.lon, true))
                out += "moonset" to hm(sky.riseSet(true, start, place.lat, place.lon, false))
                out += "moon_phase_angle" to "%.1f".format(java.util.Locale.ROOT, sky.moonPhaseAngle(t))
                out += "moon_lit" to "%.0f".format(java.util.Locale.ROOT, sky.moonLit(t) * 100)
                out += "moon_age" to (sky.lastNewMoon(t)?.let { "%.1f".format(java.util.Locale.ROOT, (t - it) / 86_400_000.0) }.orEmpty())
                out += "moon_south" to (if (place.lat < 0) "1" else "0")
            }
        }
        val next = runCatching { Alarms.next(context) }.getOrNull()
        out += "alarm_next" to next?.let { Instant.ofEpochMilli(it.first).atZone(ZoneId.systemDefault()).let { t -> "%02d:%02d".format(t.hour, t.minute) } }.orEmpty()
        out += "alarm_next_millis" to (next?.first ?: 0L).toString()
        out += "alarm_next_label" to next?.second?.label.orEmpty()
        val language = runCatching { SkLanguage.tag(context) }.getOrDefault("").ifEmpty { context.resources.configuration.locales[0].language }.take(2)
        val clocks = WorldStore.parse(if (AppState.readable) AppState.string(WorldStore.CLOCKS) else "")
        out += "world_count" to clocks.size.toString()
        val today: LocalDate = now.toLocalDate()
        clocks.forEachIndexed { i, clock ->
            val there = now.withZoneSameInstant(clock.zoneId)
            val n = i + 1
            out += "world_${n}_name" to clock.nameIn(language)
            out += "world_${n}_country" to clock.country
            out += "world_${n}_zone" to clock.zone
            out += "world_${n}_time" to "%02d:%02d".format(there.hour, there.minute)
            out += "world_${n}_time_ja" to JapaneseText.clock(there.toLocalTime())
            out += "world_${n}_day" to (there.toLocalDate().toEpochDay() - today.toEpochDay()).toString()
            out += "world_${n}_offset" to utcOffset(there.offset.totalSeconds)
        }
        return out
    }

    override fun query(uri: Uri, projection: Array<out String>?, selection: String?, selectionArgs: Array<out String>?, sortOrder: String?): Cursor {
        val cursor = MatrixCursor(arrayOf("key", "value"))
        val one = uri.lastPathSegment
        values().forEach { (key, value) -> if (one == null || one == key) cursor.addRow(arrayOf(key, value)) }
        return cursor
    }

    override fun getType(uri: Uri): String = "vnd.android.cursor.dir/vnd.shiroikuma.jikan.value"
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0
    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?): Int = 0
}
