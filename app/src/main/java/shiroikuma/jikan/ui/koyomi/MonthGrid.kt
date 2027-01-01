package shiroikuma.jikan.ui.koyomi

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.runtime.remember
import androidx.compose.material3.LocalTextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import shiroikuma.jikan.R
import shiroikuma.jikan.jtext.JapaneseText
import shiroikuma.jikan.sk.SkPill
import shiroikuma.jikan.sk.SkRole
import shiroikuma.jikan.sk.SkSize
import shiroikuma.jikan.sk.SkUi
import shiroikuma.jikan.sk.skPillWidth
import shiroikuma.jikan.ui.appLocale
import shiroikuma.jikan.ui.headingFamily

/** What the calendars beside 暦 share: the line that names a month or a year between its two arrows, the line of weekdays, and the squares of a month. */

internal fun monthTitle(month: YearMonth, locale: Locale): String =
    if (locale.language == "ja") "${month.year}年${month.monthValue}月" else month.format(DateTimeFormatter.ofPattern("LLLL yyyy", locale)).replaceFirstChar { it.titlecase(locale) }

internal fun weekdayWord(day: DayOfWeek, locale: Locale): String = if (locale.language == "ja") JapaneseText.weekday(day).take(1) else day.getDisplayName(TextStyle.SHORT, locale)

/** How wide the dates of a list written with [stamp] are at [size] sp, so that what follows them stands in one column and no date breaks. */
@Composable
internal fun stampWidth(stamp: DateTimeFormatter, size: Int): Dp {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val style = LocalTextStyle.current.copy(fontSize = size.sp, fontWeight = FontWeight.Bold)
    return remember(stamp, size, style) {
        // A week of two-digit days in a two-digit month: the widest a date gets.
        with(density) { (0..6).maxOf { measurer.measure(LocalDate.of(2027, 11, 22).plusDays(it.toLong()).format(stamp), style, maxLines = 1).size.width }.toDp() } + 12.dp
    }
}

/** The days a month's squares show, whole weeks from [weekStart]. */
internal fun monthDays(month: YearMonth, weekStart: DayOfWeek): List<LocalDate> {
    val first = month.atDay(1)
    val lead = (first.dayOfWeek.value - weekStart.value + 7) % 7
    return List((lead + month.lengthOfMonth() + 6) / 7 * 7) { first.minusDays(lead.toLong()).plusDays(it.toLong()) }
}

@Composable
internal fun PeriodBar(title: String, onPrevious: () -> Unit, previous: Int = R.string.koyomi_previous, next: Int = R.string.koyomi_next, onNext: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        SkPill(stringResource(previous), icon = Icons.AutoMirrored.Rounded.ArrowBack, onClick = onPrevious)
        Text(title, color = SkUi.color(SkRole.KOYOMI_TITLE), fontSize = (SkUi.size(SkSize.HEADING_SIZE) + 4).sp, fontWeight = FontWeight.Bold, fontFamily = headingFamily(), textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f))
        SkPill(stringResource(next), icon = Icons.AutoMirrored.Rounded.ArrowForward, onClick = onNext)
    }
}

@Composable
internal fun WeekdayLine(weekStart: DayOfWeek) {
    val locale = appLocale()
    Row(Modifier.fillMaxWidth().padding(top = 8.dp)) {
        for (i in 0 until 7) {
            val day = weekStart.plus(i.toLong())
            Text(weekdayWord(day, locale), color = SkUi.color(dayRole(day, false)), fontSize = SkUi.size(SkSize.LABEL_SIZE).sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, maxLines = 1, modifier = Modifier.weight(1f))
        }
    }
}

/** The squares of [month], a week to a line, every square of a line as tall as its tallest. */
@Composable
internal fun MonthSquares(month: YearMonth, weekStart: DayOfWeek, square: @Composable RowScope.(LocalDate, Boolean) -> Unit) {
    monthDays(month, weekStart).chunked(7).forEach { week ->
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max)) { week.forEach { square(it, YearMonth.from(it) == month) } }
    }
}

/** What a corner mark is told about the day's number, in pixels: the [room] beside it, and the [top] and height ([tall]) of its figures. */
internal class BesideNumber(val room: Float, val top: Float, val tall: Float)

/** One square: the day's number in [number], and under it whatever the calendar has to say. */
@Composable
internal fun RowScope.DaySquare(
    date: LocalDate, inMonth: Boolean, isToday: Boolean, isChosen: Boolean, number: SkRole, onClick: () -> Unit,
    /** Drawn over the square, which keeps its size; it is told where the day's number stands. */
    corner: (DrawScope.(BesideNumber) -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(8.dp)
    val numberStyle = LocalTextStyle.current.copy(fontSize = (SkUi.size(SkSize.HEADING_SIZE) + 2).sp, fontWeight = FontWeight.Bold, fontFamily = headingFamily())
    val measurer = rememberTextMeasurer()
    val laid = if (corner == null) null else remember(date.dayOfMonth, numberStyle, measurer) { measurer.measure(date.dayOfMonth.toString(), numberStyle, maxLines = 1) }
    // how tall the font draws a "1": its line is taller than that
    val face = LocalFontFamilyResolver.current.resolve(numberStyle.fontFamily, FontWeight.Bold).value as? android.graphics.Typeface
    val figure = with(LocalDensity.current) { numberStyle.fontSize.toPx() }.let { px ->
        remember(face, px) { android.graphics.Rect().also { android.graphics.Paint().apply { typeface = face; textSize = px }.getTextBounds("1", 0, 1, it) } }
    }
    Column(
        Modifier.weight(1f).fillMaxHeight().padding(1.dp).clip(shape)
            .background(SkUi.color(if (isChosen) SkRole.KOYOMI_CHOSEN else SkRole.KOYOMI_GROUND))
            .border(if (isToday) skPillWidth(true) else 1.dp, SkUi.color(if (isToday) SkRole.KOYOMI_TODAY else SkRole.KOYOMI_LINE), shape)
            .then(if (corner == null || laid == null) Modifier else Modifier.drawWithContent { drawContent(); corner(BesideNumber((size.width - laid.size.width) / 2f, 3.dp.toPx() + laid.firstBaseline + figure.top, figure.height().toFloat())) })
            .clickable(onClick = onClick).padding(vertical = 3.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(date.dayOfMonth.toString(), color = SkUi.color(if (inMonth) number else SkRole.KOYOMI_OTHER), fontSize = (SkUi.size(SkSize.HEADING_SIZE) + 2).sp, fontWeight = FontWeight.Bold, fontFamily = headingFamily(), maxLines = 1)
        content()
    }
}
