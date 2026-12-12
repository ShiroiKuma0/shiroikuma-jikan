package shiroikuma.jikan.ui.koyomi

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.Month
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale
import shiroikuma.jikan.R
import shiroikuma.jikan.koyomi.Czech
import shiroikuma.jikan.sk.SkDivider
import shiroikuma.jikan.sk.SkPill
import shiroikuma.jikan.sk.SkRole
import shiroikuma.jikan.sk.SkSize
import shiroikuma.jikan.sk.SkUi
import shiroikuma.jikan.ui.JikanTab
import shiroikuma.jikan.ui.Tabs
import shiroikuma.jikan.ui.appLocale
import shiroikuma.jikan.ui.headingFamily
import shiroikuma.jikan.ui.rememberSecondTick

private val QUARTERS = listOf("I.", "II.", "III.", "IV.")
private const val FULL_DAY = 8.0
private const val SHORT_DAY = 7.5

/** 160, or 157,5 as the language writes it. */
private fun hours(value: Double, locale: Locale): String = if (value % 1.0 == 0.0) value.toInt().toString() else String.format(locale, "%.1f", value)

/** Working days, with the paid holidays beside them: "20 +1*". */
private fun days(count: Czech.Count): String = count.days.toString() + if (count.paid > 0) " +${count.paid}*" else ""

/** The hours at [perDay] a day, and after them those with the paid holidays where there are any: "160 · 168**". */
private fun hoursPair(count: Czech.Count, perDay: Double, locale: Locale): String =
    hours(count.hours(perDay), locale) + if (count.paid > 0) " · " + hours(count.hours(perDay, true), locale) + "**" else ""

/**
 * The Czech „pracovní kalendář“: a year, month by month — the weeks from Monday with their
 * number and their working days, the three dekády, the month's working days and hours at 8 and at
 * 7.5 hours a day, and after every third month the quarter. A tap on a holiday opens it in Svátky.
 */
@Composable
fun WorkCalendarScreen() {
    val locale = appLocale()
    val now by rememberSecondTick()
    val today = remember(now / 60_000) { LocalDate.now() }
    var year by remember { mutableIntStateOf(LocalDate.now().year) }
    val label = SkUi.size(SkSize.LABEL_SIZE)
    val note = SkUi.color(SkRole.KOYOMI_SMALL)
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(8.dp)) {
        PeriodBar(stringResource(R.string.work_title, year), { year-- }, R.string.year_previous, R.string.year_next) { year++ }
        Row(Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 8.dp), horizontalArrangement = Arrangement.Center) {
            SkPill(stringResource(R.string.koyomi_today), main = true, icon = Icons.Rounded.Today, iconTint = SkUi.color(SkRole.ICON_CALL)) { year = today.year }
        }
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val columns = (maxWidth / 330.dp).toInt().coerceIn(1, 3)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                (1..12).chunked(columns).forEach { line ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        line.forEach { MonthCard(YearMonth.of(year, it), today, locale, Modifier.weight(1f)) }
                        repeat(columns - line.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
        val whole = remember(year) { Czech.year(year) }
        Text(stringResource(R.string.work_year, whole.days, hours(whole.hours(FULL_DAY), locale), hours(whole.hours(SHORT_DAY), locale), hours(whole.hours(FULL_DAY, true), locale), hours(whole.hours(SHORT_DAY, true), locale)),
            color = SkUi.color(SkRole.KOYOMI_DAY), fontSize = label.sp, modifier = Modifier.padding(top = 12.dp))
        // How many hours a number of working days makes, at 8 and at 7.5 hours a day.
        Row(Modifier.fillMaxWidth().padding(top = 10.dp)) {
            Column(Modifier.weight(2.4f)) {
                Text(stringResource(R.string.work_days), color = note, fontSize = (label - 2).sp, maxLines = 1)
                Text(stringResource(R.string.work_hours_of, hours(FULL_DAY, locale)), color = note, fontSize = (label - 2).sp, maxLines = 1)
                Text(stringResource(R.string.work_hours_of, hours(SHORT_DAY, locale)), color = note, fontSize = (label - 2).sp, maxLines = 1)
            }
            for (n in 1..9) Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(n.toString(), color = SkUi.color(SkRole.KOYOMI_DAY), fontSize = (label - 2).sp, fontWeight = FontWeight.Bold)
                Text(hours(n * FULL_DAY, locale), color = SkUi.color(SkRole.KOYOMI_DAY), fontSize = (label - 2).sp)
                Text(hours(n * SHORT_DAY, locale), color = SkUi.color(SkRole.KOYOMI_DAY), fontSize = (label - 2).sp)
            }
        }
        Text(stringResource(R.string.work_note_paid), color = note, fontSize = (label - 2).sp, modifier = Modifier.padding(top = 10.dp))
        Text(stringResource(R.string.work_note_fund), color = note, fontSize = (label - 2).sp)
        Text(stringResource(R.string.work_note_tap), color = note, fontSize = (label - 2).sp)
    }
}

/** One month of the work calendar. */
@Composable
private fun MonthCard(month: YearMonth, today: LocalDate, locale: Locale, modifier: Modifier) {
    val label = SkUi.size(SkSize.LABEL_SIZE)
    val small = (label - 2).sp
    val weeks = remember(month) { Czech.weeks(month) }
    val decades = remember(month) { Czech.decades(month) }
    val count = remember(month) { Czech.month(month) }
    val shape = RoundedCornerShape(10.dp)
    val ink = SkUi.color(SkRole.KOYOMI_DAY)
    val note = SkUi.color(SkRole.KOYOMI_SMALL)
    Column(modifier.border(1.dp, SkUi.color(SkRole.KOYOMI_LINE), shape).padding(8.dp)) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(month.monthValue.toString(), color = SkUi.color(SkRole.KOYOMI_TITLE), fontSize = (label + 10).sp, fontWeight = FontWeight.Bold, fontFamily = headingFamily())
            Spacer(Modifier.width(8.dp))
            Text(if (locale.language == "ja") "月" else Month.of(month.monthValue).getDisplayName(TextStyle.FULL_STANDALONE, locale).uppercase(locale), color = SkUi.color(SkRole.KOYOMI_TITLE), fontSize = (label + 2).sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 3.dp))
        }
        Row(Modifier.fillMaxWidth().padding(top = 4.dp)) {
            for (i in 0 until 7) { val day = DayOfWeek.MONDAY.plus(i.toLong()); Text(weekdayWord(day, locale), color = SkUi.color(dayRole(day, false)), fontSize = small, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, maxLines = 1, modifier = Modifier.weight(1f)) }
            Text(stringResource(R.string.work_col_week), color = note, fontSize = small, textAlign = TextAlign.Center, maxLines = 1, modifier = Modifier.weight(1.2f))
            Text(stringResource(R.string.work_col_days), color = note, fontSize = small, textAlign = TextAlign.Center, maxLines = 1, modifier = Modifier.weight(1.2f))
        }
        SkDivider()
        weeks.forEach { week ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                week.days.forEach { date ->
                    val holiday = date?.let { Czech.holiday(it) }
                    val role = when { holiday != null -> SkRole.KOYOMI_CZ_HOLIDAY; date == null -> SkRole.KOYOMI_OTHER; else -> dayRole(date.dayOfWeek, false) }
                    Text(date?.dayOfMonth?.toString().orEmpty(), color = SkUi.color(role), fontSize = label.sp, fontWeight = if (holiday != null || date == today) FontWeight.Bold else FontWeight.Normal, textAlign = TextAlign.Center, maxLines = 1,
                        modifier = Modifier.weight(1f).padding(1.dp).clip(RoundedCornerShape(6.dp)).then(if (date == today) Modifier.background(SkUi.color(SkRole.KOYOMI_CHOSEN)) else Modifier)
                            .then(if (holiday != null) Modifier.clickable {
                                // Svátky tells what the day is; a hidden tab comes back for it.
                                SvatkyFocus.date = date; Tabs.setShown(JikanTab.SVATKY, true); Tabs.open(JikanTab.SVATKY)
                            } else Modifier).padding(vertical = 3.dp))
                }
                Text(week.number.toString(), color = ink, fontSize = small, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.weight(1.2f))
                Text(if (week.working == 0) "–" else week.working.toString(), color = ink, fontSize = small, textAlign = TextAlign.Center, modifier = Modifier.weight(1.2f))
            }
        }
        SkDivider()
        Row(Modifier.fillMaxWidth().padding(top = 3.dp)) {
            decades.forEach { (number, c) -> Text(stringResource(R.string.work_decade, number, c.days), color = ink, fontSize = small, textAlign = TextAlign.Center, maxLines = 1, modifier = Modifier.weight(1f)) }
        }
        Stat(stringResource(R.string.work_days), days(count), bold = true)
        Stat(stringResource(R.string.work_hours_of, hours(FULL_DAY, locale)), hoursPair(count, FULL_DAY, locale))
        Stat(stringResource(R.string.work_hours_of, hours(SHORT_DAY, locale)), hoursPair(count, SHORT_DAY, locale))
        if (month.monthValue % 3 == 0) {
            val q = month.monthValue / 3
            val quarter = remember(month) { Czech.quarter(month.year, q) }
            SkDivider(Modifier.padding(top = 4.dp))
            Text(stringResource(R.string.work_quarter, QUARTERS[q - 1], q), color = SkUi.color(SkRole.KOYOMI_SEKKI), fontSize = label.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 3.dp))
            Stat(stringResource(R.string.work_days), days(quarter), bold = true)
            Stat(stringResource(R.string.work_hours_of, hours(FULL_DAY, locale)), hoursPair(quarter, FULL_DAY, locale))
            Stat(stringResource(R.string.work_hours_of, hours(SHORT_DAY, locale)), hoursPair(quarter, SHORT_DAY, locale))
        }
    }
}

@Composable
private fun Stat(name: String, value: String, bold: Boolean = false) {
    val size = (SkUi.size(SkSize.LABEL_SIZE) - 1).sp
    Row(Modifier.fillMaxWidth().padding(top = 2.dp)) {
        Text(name, color = SkUi.color(SkRole.KOYOMI_SMALL), fontSize = size, modifier = Modifier.weight(1f))
        Text(value, color = SkUi.color(SkRole.KOYOMI_DAY), fontSize = size, fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal)
    }
}
