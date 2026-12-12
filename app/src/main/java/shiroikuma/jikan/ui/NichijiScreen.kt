package shiroikuma.jikan.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.drawBehind
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.DataUsage
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Numbers
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle as ZoneTextStyle
import java.time.temporal.ChronoUnit
import java.time.temporal.IsoFields
import java.util.Locale
import shiroikuma.jikan.R
import shiroikuma.jikan.jtext.JapaneseText
import shiroikuma.jikan.sk.SkDivider
import shiroikuma.jikan.sk.SkRole
import shiroikuma.jikan.sk.SkSize
import shiroikuma.jikan.sk.SkToast
import shiroikuma.jikan.sk.SkUi
import shiroikuma.jikan.sk.skIconSize
import shiroikuma.jikan.sk.skPillShape

/**
 * 日時: this moment written every way the app knows — in Japanese words, in digits, as dates and
 * as counts. A tap on a line copies its value.
 */
@Composable
fun NichijiScreen() {
    val now by rememberSecondTick()
    val time = zoned(now)
    val date = time.toLocalDate()
    val locale = appLocale()
    val iso = DateTimeFormatter.ISO_LOCAL_DATE
    Column(Modifier.fillMaxSize().background(SkUi.color(SkRole.GROUND)).verticalScroll(rememberScrollState()).padding(bottom = 32.dp)) {
        // The moment itself, large, in words.
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(JapaneseText.clock(time.toLocalTime(), seconds = true), color = SkUi.color(SkRole.TEXT_HEADING), fontSize = (SkUi.size(SkSize.HEADING_SIZE) * 1.6f).sp,
                fontWeight = FontWeight.Bold, fontFamily = headingFamily())
            Text(JapaneseText.imperialDate(date) ?: JapaneseText.westernDate(date), color = SkUi.color(SkRole.TEXT_NOTE), fontSize = SkUi.size(SkSize.LABEL_SIZE).sp,
                modifier = Modifier.padding(top = 4.dp))
        }
        Progress(stringResource(R.string.nichiji_day_passed), (time.toLocalTime().toSecondOfDay() / 86_400f))
        Progress(stringResource(R.string.nichiji_year_passed), ((date.dayOfYear - 1) * 86_400f + time.toLocalTime().toSecondOfDay()) / (date.lengthOfYear() * 86_400f))

        Group(stringResource(R.string.nichiji_group_time), Icons.Rounded.Schedule, SkRole.SEC_BASE)
        Line(R.string.nichiji_ja_words, JapaneseText.clock(time.toLocalTime()), Icons.Rounded.Translate)
        Line(R.string.nichiji_ja_words_seconds, JapaneseText.clock(time.toLocalTime(), seconds = true), Icons.Rounded.Translate)
        Line(R.string.nichiji_ja_24, JapaneseText.clock24(time.toLocalTime()), Icons.Rounded.Translate)
        Line(R.string.nichiji_24, "%02d:%02d:%02d".format(Locale.ROOT, time.hour, time.minute, time.second), Icons.Rounded.Schedule)
        Line(R.string.nichiji_12, "%d:%02d:%02d %s".format(Locale.ROOT, ((time.hour + 11) % 12) + 1, time.minute, time.second, if (time.hour < 12) "AM" else "PM"), Icons.Rounded.Schedule)
        Line(R.string.nichiji_utc, DateTimeFormatter.ofPattern("HH:mm:ss", Locale.ROOT).format(time.withZoneSameInstant(ZoneOffset.UTC)), Icons.Rounded.Public)
        Line(R.string.nichiji_zone, time.zone.id + " · UTC" + (if (time.offset.totalSeconds == 0) "±00:00" else time.offset.id) + " · " + time.zone.getDisplayName(ZoneTextStyle.FULL, locale), Icons.Rounded.Public)

        Group(stringResource(R.string.nichiji_group_date), Icons.Rounded.CalendarMonth, SkRole.SEC_WORDS)
        Line(R.string.nichiji_ja_date, JapaneseText.westernDate(date), Icons.Rounded.Translate)
        Line(R.string.nichiji_ja_date_digits, JapaneseText.westernDate(date, digitYear = true), Icons.Rounded.Translate)
        JapaneseText.imperialDate(date)?.let { Line(R.string.nichiji_imperial, it, Icons.Rounded.Translate) }
        Line(R.string.nichiji_long, DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(locale).format(time), Icons.Rounded.Event)
        Line(R.string.nichiji_iso, iso.format(date), Icons.Rounded.Event)
        Line(R.string.nichiji_iso_full, DateTimeFormatter.ISO_OFFSET_DATE_TIME.format(time.truncatedTo(ChronoUnit.SECONDS)), Icons.Rounded.Event)

        Group(stringResource(R.string.nichiji_group_counts), Icons.Rounded.Numbers, SkRole.SEC_FRAME)
        Line(R.string.nichiji_week, "%d-W%02d-%d".format(Locale.ROOT, date.get(IsoFields.WEEK_BASED_YEAR), date.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR), date.dayOfWeek.value), Icons.Rounded.Tag)
        Line(R.string.nichiji_day_of_year, stringResource(R.string.nichiji_of, date.dayOfYear, date.lengthOfYear()), Icons.Rounded.Tag)
        Line(R.string.nichiji_days_left, (date.lengthOfYear() - date.dayOfYear).toString(), Icons.Rounded.Tag)
        Line(R.string.nichiji_unix, (now / 1000).toString(), Icons.Rounded.DataUsage)
        Line(R.string.nichiji_julian, "%.5f".format(Locale.ROOT, now / 86_400_000.0 + 2_440_587.5), Icons.Rounded.DataUsage)

        // The day in the calendars of the world that count their years otherwise, worded by the system in the app's language.
        Group(stringResource(R.string.nichiji_group_world), Icons.Rounded.Public, SkRole.SEC_REACH)
        val zone = time.zone.id
        val world = remember(date, locale, zone) {
            WORLD_CALENDARS.map { c ->
                c to when (c.system) {
                    "julian" -> julianDate(now, zone)
                    "koki" -> "皇紀${date.year + 660}年${date.monthValue}月${date.dayOfMonth}日"
                    else -> worldDate(now, zone, locale.language, c.system)
                }
            }.filter { it.second.isNotEmpty() }
        }
        world.forEach { (calendar, value) -> CalendarLine(calendar, value, locale.language) }
    }
}

/**
 * A calendar that counts its years otherwise than the Western one: the line's label, what is said about it when the line is unfolded,
 * the system's name for it ("julian" and "koki" are reckoned here), and its article in the English, Japanese and Czech Wikipedia
 * (empty where the Czech one has none: the English one is opened then). The articles were found to exist on 2026-12-12.
 */
private class WorldCalendar(val label: Int, val info: Int, val system: String, val en: String, val ja: String, val cs: String) {
    fun address(language: String): String {
        val (site, title) = when { language == "ja" -> "ja" to ja; language == "cs" && cs.isNotEmpty() -> "cs" to cs; else -> "en" to en }
        return "https://$site.wikipedia.org/wiki/" + android.net.Uri.encode(title.replace(' ', '_'))
    }
}

private val WORLD_CALENDARS = listOf(
    WorldCalendar(R.string.nichiji_cal_chinese, R.string.nichiji_cal_chinese_info, "chinese", "Chinese calendar", "中国暦", "Čínský kalendář"),
    WorldCalendar(R.string.nichiji_cal_dangi, R.string.nichiji_cal_dangi_info, "dangi", "Korean calendar", "檀君紀元", ""),
    WorldCalendar(R.string.nichiji_cal_roc, R.string.nichiji_cal_roc_info, "roc", "Republic of China calendar", "民国紀元", ""),
    WorldCalendar(R.string.nichiji_cal_buddhist, R.string.nichiji_cal_buddhist_info, "buddhist", "Buddhist calendar", "仏滅紀元", "Buddhistický kalendář"),
    WorldCalendar(R.string.nichiji_cal_indian, R.string.nichiji_cal_indian_info, "indian", "Indian national calendar", "インド国定暦", "Indický národní kalendář"),
    WorldCalendar(R.string.nichiji_cal_hebrew, R.string.nichiji_cal_hebrew_info, "hebrew", "Hebrew calendar", "ユダヤ暦", "Židovský kalendář"),
    WorldCalendar(R.string.nichiji_cal_islamic, R.string.nichiji_cal_islamic_info, "islamic-umalqura", "Islamic calendar", "ヒジュラ暦", "Islámský kalendář"),
    WorldCalendar(R.string.nichiji_cal_islamic_civil, R.string.nichiji_cal_islamic_civil_info, "islamic-civil", "Tabular Islamic calendar", "ヒジュラ暦", "Islámský kalendář"),
    WorldCalendar(R.string.nichiji_cal_persian, R.string.nichiji_cal_persian_info, "persian", "Solar Hijri calendar", "イラン暦", "Solární kalendář Hidžry"),
    WorldCalendar(R.string.nichiji_cal_coptic, R.string.nichiji_cal_coptic_info, "coptic", "Coptic calendar", "コプト暦", ""),
    WorldCalendar(R.string.nichiji_cal_ethiopic, R.string.nichiji_cal_ethiopic_info, "ethiopic", "Ethiopian calendar", "エチオピア暦", "Etiopský kalendář"),
    WorldCalendar(R.string.nichiji_cal_ethiopic_alem, R.string.nichiji_cal_ethiopic_alem_info, "ethiopic-amete-alem", "Ethiopian calendar", "エチオピア暦", "Etiopský kalendář"),
    WorldCalendar(R.string.nichiji_cal_julian, R.string.nichiji_cal_julian_info, "julian", "Julian calendar", "ユリウス暦", "Juliánský kalendář"),
    WorldCalendar(R.string.nichiji_cal_koki, R.string.nichiji_cal_koki_info, "koki", "Japanese imperial year", "神武天皇即位紀元", ""),
)

/**
 * A line of a calendar of the world: a tap on the value copies it, as on every line; the mark at the right unfolds what the
 * calendar is, with a pill that opens its Wikipedia article in the browser.
 */
@Composable
private fun CalendarLine(calendar: WorldCalendar, value: String, language: String) {
    val context = LocalContext.current
    val copied = stringResource(R.string.nichiji_copied)
    val noBrowser = stringResource(R.string.sk_about_no_browser)
    val labelSize = SkUi.size(SkSize.LABEL_SIZE)
    var open by androidx.compose.runtime.saveable.rememberSaveable(calendar.system) { androidx.compose.runtime.mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().padding(start = 28.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Row(Modifier.weight(1f).clickable {
            (context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager)?.setPrimaryClip(ClipData.newPlainText(null, value))
            SkToast.show(copied)
        }.padding(vertical = SkUi.dp(SkSize.ROW_PADDING) + 2.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Public, null, tint = SkUi.color(SkRole.ICON_VIEW), modifier = Modifier.size(skIconSize(labelSize.sp)))
            Spacer(Modifier.width(10.dp))
            Column {
                Text(stringResource(calendar.label), color = SkUi.color(SkRole.LIST_SECONDARY), fontSize = SkUi.size(SkSize.NOTE_SIZE).sp)
                Text(value, color = SkUi.color(SkRole.LIST_PRIMARY), fontSize = (labelSize + 2).sp)
            }
        }
        Text(if (open) "⌄" else "›", color = SkUi.color(SkRole.TEXT_HEADING), fontSize = (labelSize + 8).sp, fontWeight = FontWeight.Bold,
            modifier = Modifier.clickable { open = !open }.padding(horizontal = 16.dp, vertical = 6.dp))
    }
    if (open) {
        val rule = SkUi.color(SkRole.TEXT_NOTE)
        Column(Modifier.fillMaxWidth().padding(start = 56.dp, end = 16.dp, bottom = 8.dp).drawBehind { drawLine(rule, Offset(0f, 0f), Offset(0f, size.height), 2.dp.toPx()) }.padding(start = 10.dp)) {
            Text(stringResource(calendar.info), color = rule, fontSize = SkUi.size(SkSize.NOTE_SIZE).sp)
            Spacer(Modifier.height(6.dp))
            shiroikuma.jikan.sk.SkPill(stringResource(R.string.nichiji_wikipedia), opens = true, icon = Icons.AutoMirrored.Rounded.OpenInNew) {
                try { context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(calendar.address(language))).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
                catch (_: android.content.ActivityNotFoundException) { SkToast.show(noBrowser, long = true) }
            }
        }
    }
}

/** The day of [now] in the system's [calendar], written out in [language]; empty where the system does not know the calendar. */
private fun worldDate(now: Long, zone: String, language: String, calendar: String): String = runCatching {
    val format = android.icu.text.DateFormat.getDateInstance(android.icu.text.DateFormat.LONG, android.icu.util.ULocale("$language@calendar=$calendar"))
    format.timeZone = android.icu.util.TimeZone.getTimeZone(zone)
    format.format(java.util.Date(now))
}.getOrDefault("")

/** The day of [now] in the Julian calendar, which the Western one replaced: thirteen days behind in this century. */
private fun julianDate(now: Long, zone: String): String = java.util.GregorianCalendar(java.util.TimeZone.getTimeZone(zone)).run {
    gregorianChange = java.util.Date(Long.MAX_VALUE)
    timeInMillis = now
    "%04d-%02d-%02d".format(Locale.ROOT, get(java.util.Calendar.YEAR), get(java.util.Calendar.MONTH) + 1, get(java.util.Calendar.DAY_OF_MONTH))
}

/** A group's heading: its icon in the colour of what the group is, the title bold and underlined, a line above. */
@Composable
private fun Group(title: String, icon: ImageVector, tint: SkRole) {
    val size = SkUi.size(SkSize.HEADING_SIZE)
    val ink = SkUi.color(SkRole.TEXT_HEADING)
    Spacer(Modifier.height(SkUi.dp(SkSize.GROUP_SPACING)))
    SkDivider()
    Row(Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = SkUi.color(tint), modifier = Modifier.size(skIconSize(size.sp)))
        Spacer(Modifier.width(8.dp))
        Column(Modifier.width(IntrinsicSize.Max)) {
            Text(title, color = ink, fontSize = size.sp, fontWeight = FontWeight(SkUi.size(SkSize.HEADING_WEIGHT)), maxLines = 1, softWrap = false)
            Box(Modifier.fillMaxWidth().padding(top = 2.dp).height(2.5.dp).background(ink))
        }
    }
}

/** One way of writing the moment: what it is called, small, and the value under it. A tap copies the value. */
@Composable
private fun Line(label: Int, value: String, icon: ImageVector) {
    val context = LocalContext.current
    val copied = stringResource(R.string.nichiji_copied)
    val labelSize = SkUi.size(SkSize.LABEL_SIZE)
    Row(
        Modifier.fillMaxWidth().clickable {
            (context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager)?.setPrimaryClip(ClipData.newPlainText(null, value))
            SkToast.show(copied)
        }.padding(start = 28.dp, end = 16.dp, top = SkUi.dp(SkSize.ROW_PADDING) + 2.dp, bottom = SkUi.dp(SkSize.ROW_PADDING) + 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = SkUi.color(SkRole.ICON_VIEW), modifier = Modifier.size(skIconSize(labelSize.sp)))
        Spacer(Modifier.width(10.dp))
        Column {
            Text(stringResource(label), color = SkUi.color(SkRole.LIST_SECONDARY), fontSize = SkUi.size(SkSize.NOTE_SIZE).sp)
            Text(value, color = SkUi.color(SkRole.LIST_PRIMARY), fontSize = (labelSize + 2).sp)
        }
    }
}

/** How much of a span has passed: an outlined bar that fills, with the share in figures. */
@Composable
private fun Progress(label: String, share: Float) {
    val shape = skPillShape()
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = SkUi.color(SkRole.LIST_SECONDARY), fontSize = SkUi.size(SkSize.NOTE_SIZE).sp, modifier = Modifier.width(96.dp), maxLines = 1)
        Box(Modifier.weight(1f).height(12.dp).clip(shape).border(SkUi.dp(SkSize.PILL_REGULAR), SkUi.color(SkRole.PROGRESS), shape)) {
            Box(Modifier.fillMaxHeight().fillMaxWidth(share.coerceIn(0f, 1f)).background(SkUi.color(SkRole.PROGRESS)))
        }
        Text("%.1f %%".format(Locale.ROOT, share * 100), color = SkUi.color(SkRole.LIST_PRIMARY), fontSize = SkUi.size(SkSize.NOTE_SIZE).sp,
            modifier = Modifier.padding(start = 8.dp).width(56.dp), maxLines = 1)
    }
}
