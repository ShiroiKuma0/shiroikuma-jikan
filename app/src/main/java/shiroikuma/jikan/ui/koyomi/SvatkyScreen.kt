package shiroikuma.jikan.ui.koyomi

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.Month
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import shiroikuma.jikan.R
import shiroikuma.jikan.jtext.JapaneseText
import shiroikuma.jikan.koyomi.Czech
import shiroikuma.jikan.sk.SkDialog
import shiroikuma.jikan.sk.SkDivider
import shiroikuma.jikan.sk.SkPill
import shiroikuma.jikan.sk.SkRole
import shiroikuma.jikan.sk.SkSize
import shiroikuma.jikan.sk.SkUi
import shiroikuma.jikan.sk.ValueRow
import shiroikuma.jikan.sk.rowIconGutter
import shiroikuma.jikan.sk.skIndent
import shiroikuma.jikan.ui.AppState
import shiroikuma.jikan.ui.appLocale
import shiroikuma.jikan.ui.headingFamily
import shiroikuma.jikan.ui.rememberSecondTick

/** The day another tab asks Svátky to open on: the work calendar sets it when one of its holidays is tapped. */
object SvatkyFocus {
    var date by mutableStateOf<LocalDate?>(null)
}

/** The months of the list that stand open, as numbers. */
private const val SVATKY_OPEN = "svatky_open"

/** What a Czech holiday is: its name, in another language what it is called there, its kind, its date and a line on what it marks. */
@Composable
internal fun CzechHolidayDialog(holiday: Czech.Holiday, onDismiss: () -> Unit) {
    val locale = appLocale()
    val language = locale.language
    val label = SkUi.size(SkSize.LABEL_SIZE)
    val role = if (holiday.significant) SkRole.KOYOMI_CZ_SIGNIFICANT else SkRole.KOYOMI_CZ_HOLIDAY
    SkDialog(onDismiss = onDismiss, title = holiday.name, icon = if (holiday.significant) Icons.Rounded.Flag else Icons.Rounded.Celebration, iconTint = SkUi.color(role), buttons = { SkPill(stringResource(R.string.sk_close)) { onDismiss() } }) {
        if (language != "cs") Text(holiday.label(language), color = SkUi.color(SkRole.DIALOG_TEXT), fontSize = label.sp, fontWeight = FontWeight.Bold)
        Text(if (language == "ja") JapaneseText.westernDate(holiday.date) else holiday.date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(locale)), color = SkUi.color(SkRole.DIALOG_TEXT), fontSize = label.sp, modifier = Modifier.padding(top = 4.dp))
        Text(stringResource(kindOf(holiday)), color = SkUi.color(role), fontSize = label.sp, modifier = Modifier.padding(top = 4.dp))
        if (!holiday.significant) Czech.shops(holiday.date)?.let {
            ShopsLine(it, label, Modifier.padding(top = 4.dp), ground = SkRole.DIALOG_GROUND)
            Text(stringResource(R.string.svatky_shops_law), color = SkUi.color(SkRole.TEXT_NOTE), fontSize = SkUi.size(SkSize.NOTE_SIZE).sp)
        }
        Text(holiday.note(language), color = SkUi.color(SkRole.DIALOG_TEXT), fontSize = label.sp, modifier = Modifier.padding(top = 4.dp))
    }
}

private fun kindOf(h: Czech.Holiday): Int = if (h.significant) R.string.svatky_significant else if (h.state) R.string.svatky_state else R.string.svatky_other

/** Svátky: a month of the Czech calendar with whose name day each day is and the holidays marked; under it the chosen day, and the whole year as a list that folds by month. */
@Composable
fun SvatkyScreen() {
    val locale = appLocale()
    val language = locale.language
    val now by rememberSecondTick()
    val today = remember(now / 60_000) { LocalDate.now() }
    var month by remember { mutableStateOf(YearMonth.from(LocalDate.now())) }
    var chosen by remember { mutableStateOf(LocalDate.now()) }
    var shown by remember { mutableStateOf<Czech.Holiday?>(null) }
    shown?.let { CzechHolidayDialog(it) { shown = null } }
    // The work calendar's tap on a holiday lands here: its month, its day, its description.
    val focus = SvatkyFocus.date
    LaunchedEffect(focus) { if (focus != null) { month = YearMonth.from(focus); chosen = focus; shown = Czech.holiday(focus); SvatkyFocus.date = null } }
    val label = SkUi.size(SkSize.LABEL_SIZE)
    val holidayInk = SkUi.color(SkRole.KOYOMI_CZ_HOLIDAY)
    val significantInk = SkUi.color(SkRole.KOYOMI_CZ_SIGNIFICANT)

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(8.dp)) {
        PeriodBar(monthTitle(month, locale), { month = month.minusMonths(1) }) { month = month.plusMonths(1) }
        Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.Center) {
            SkPill(stringResource(R.string.koyomi_today), main = true, icon = Icons.Rounded.Today, iconTint = SkUi.color(SkRole.ICON_CALL)) { month = YearMonth.from(today); chosen = today }
        }
        val weekStart = weekStart()
        WeekdayLine(weekStart)
        MonthSquares(month, weekStart) { date, inMonth ->
            val holiday = Czech.holiday(date)
            DaySquare(date, inMonth, date == today, date == chosen, if (holiday != null) SkRole.KOYOMI_CZ_HOLIDAY else dayRole(date.dayOfWeek, false), { chosen = date; if (!inMonth) month = YearMonth.from(date) }, corner = shopsCorner(Czech.shops(date), inMonth, date == chosen)) {
                Text(Czech.names(date).ifEmpty { holiday?.name.orEmpty() }, color = SkUi.color(if (!inMonth) SkRole.KOYOMI_OTHER else SkRole.KOYOMI_SMALL), fontSize = (label - 5).sp, lineHeight = (label - 3).sp,
                    maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
                // A významný den is a working day: the number keeps its colour, a flag-coloured mark stands under the name.
                if (Czech.significant(date) != null) Text("◆", color = if (inMonth) significantInk else SkUi.color(SkRole.KOYOMI_OTHER), fontSize = (label - 6).sp, maxLines = 1)
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(if (language == "ja") JapaneseText.westernDate(chosen) else chosen.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(locale)),
            color = SkUi.color(SkRole.KOYOMI_TITLE), fontSize = (SkUi.size(SkSize.HEADING_SIZE) + 2).sp, fontWeight = FontWeight.Bold, fontFamily = headingFamily())
        Czech.names(chosen).let { if (it.isNotEmpty()) ValueRow(stringResource(R.string.svatky_name_day), it, icon = Icons.Rounded.Face, tint = SkRole.ICON_CONTACT) }
        Czech.holiday(chosen)?.let { h -> ValueRow(stringResource(if (h.state) R.string.svatky_state else R.string.svatky_other), h.name + "  ›", icon = Icons.Rounded.Celebration, tint = SkRole.ICON_DELETE, onClick = { shown = h }) }
        // What the law orders for the shops on that day, under the holiday and in line with it.
        Czech.shops(chosen)?.let { ShopsLine(it, label, Modifier.padding(start = skIndent(1), top = 2.dp, bottom = 2.dp), gap = rowIconGutter() / 3, edge = rowIconGutter() / 1.5f) }
        Czech.significant(chosen)?.let { h -> ValueRow(stringResource(R.string.svatky_significant), h.name + "  ›", icon = Icons.Rounded.Flag, tint = SkRole.ICON_CALL, onClick = { shown = h }) }

        // The whole year of the month shown, a heading to a month; a tap on a heading folds or unfolds it.
        val year = month.year
        val open = AppState.list(SVATKY_OPEN).mapNotNull { it.toIntOrNull() }.toSet().ifEmpty { setOf(today.monthValue) }
        val stamp = remember(locale) { DateTimeFormatter.ofPattern(when (language) { "ja" -> "d日（E）"; "cs" -> "d. M. EEE"; else -> "d MMM, EEE" }, locale) }
        val dateWidth = stampWidth(stamp, label)
        // The list goes from year to year by itself: twelve months at a step, the month above following.
        Spacer(Modifier.height(16.dp))
        PeriodBar(stringResource(R.string.svatky_list, year), { month = month.minusYears(1); chosen = chosen.minusYears(1) }, R.string.year_previous, R.string.year_next) { month = month.plusYears(1); chosen = chosen.plusYears(1) }
        Spacer(Modifier.height(4.dp))
        for (m in 1..12) {
            val unfolded = m in open
            val ym = YearMonth.of(year, m)
            Row(Modifier.fillMaxWidth().clickable { AppState.set(SVATKY_OPEN, (if (unfolded) open - m else open + m).ifEmpty { setOf(0) }.map { it.toString() }) }.padding(horizontal = 4.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(if (unfolded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null, tint = SkUi.color(SkRole.ICON_BUTTON))
                Spacer(Modifier.width(8.dp))
                Text(if (language == "ja") "${m}月" else Month.of(m).getDisplayName(TextStyle.FULL_STANDALONE, locale).replaceFirstChar { it.titlecase(locale) }, color = SkUi.color(SkRole.KOYOMI_SEKKI), fontSize = (label + 1).sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                val count = Czech.holidays(year).keys.count { it.monthValue == m }
                val marked = Czech.significantDays(year).count { it.date.monthValue == m }
                if (marked > 0) Text("◆ $marked", color = significantInk, fontSize = (label - 2).sp, modifier = Modifier.padding(end = 10.dp))
                if (count > 0) Text(stringResource(R.string.svatky_count, count), color = holidayInk, fontSize = (label - 2).sp)
            }
            SkDivider()
            if (unfolded) for (d in 1..ym.lengthOfMonth()) {
                val date = ym.atDay(d)
                val holiday = Czech.holiday(date)
                val significant = Czech.significant(date)
                Row(Modifier.fillMaxWidth().clickable { chosen = date; month = ym; (holiday ?: significant)?.let { shown = it } }.padding(start = 8.dp, end = 6.dp, top = 1.dp, bottom = 1.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(date.format(stamp), color = if (holiday != null) holidayInk else SkUi.color(dayRole(date.dayOfWeek, false)), fontSize = label.sp, fontWeight = if (date == today) FontWeight.Bold else FontWeight.Normal, maxLines = 1, softWrap = false, modifier = Modifier.width(dateWidth))
                    Column(Modifier.weight(1f)) {
                        Czech.names(date).let { if (it.isNotEmpty()) Text(it, color = SkUi.color(SkRole.LIST_PRIMARY), fontSize = label.sp, fontWeight = if (date == today) FontWeight.Bold else FontWeight.Normal) }
                        if (holiday != null) Text(holiday.name + "  ›", color = holidayInk, fontSize = (label - 1).sp, fontWeight = FontWeight.Bold)
                        Czech.shops(date)?.let { ShopsLine(it, label - 2) }
                        if (significant != null) Text("◆ " + significant.name + "  ›", color = significantInk, fontSize = (label - 1).sp, modifier = if (holiday == null) Modifier else Modifier.clickable { shown = significant })
                    }
                }
            }
        }
    }
}
