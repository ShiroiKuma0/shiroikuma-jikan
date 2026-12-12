package shiroikuma.jikan.ui.koyomi

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Brightness2
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.HistoryEdu
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import shiroikuma.jikan.sk.SkDialog
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.SportsKabaddi
import androidx.compose.material.icons.rounded.ViewWeek
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material.icons.rounded.Update
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import shiroikuma.jikan.R
import shiroikuma.jikan.jtext.JapaneseText
import shiroikuma.jikan.koyomi.Holidays
import shiroikuma.jikan.koyomi.Jiten
import shiroikuma.jikan.koyomi.Koyomi
import shiroikuma.jikan.koyomi.Sumo
import shiroikuma.jikan.sk.ActionRow
import shiroikuma.jikan.sk.SkPill
import shiroikuma.jikan.sk.SkToast
import shiroikuma.jikan.sk.SkRole
import shiroikuma.jikan.sk.SkSize
import shiroikuma.jikan.sk.SkUi
import shiroikuma.jikan.sk.ToggleRow
import shiroikuma.jikan.sk.ValueRow
import shiroikuma.jikan.ui.AppState
import shiroikuma.jikan.ui.ChoiceRow
import shiroikuma.jikan.ui.appLocale
import shiroikuma.jikan.ui.headingFamily
import shiroikuma.jikan.ui.rememberSecondTick

/** What one square of the month shows; worked out once per month. */
private class Cell(val date: LocalDate, val kyureki: Koyomi.Kyureki, val sekki: Int, val holiday: String?, val sumo: List<Sumo.Event> = Sumo.on(date))

/** The day a week begins with: 0 is Monday, 1 is Sunday. */
const val KOYOMI_WEEK_START = "koyomi_week_start"
/** Whether 大相撲 is shown in the month and under the chosen day. */
const val KOYOMI_SUMO = "koyomi_sumo"

internal fun weekStart(): DayOfWeek = if (AppState.int(KOYOMI_WEEK_START, 0) == 1) DayOfWeek.SUNDAY else DayOfWeek.MONDAY

/** The rows of the UI page's "Calendar" section that are not colours or measures. */
@Composable
fun KoyomiSettings() {
    ChoiceRow(R.string.koyomi_week_start, listOf(R.string.koyomi_week_monday, R.string.koyomi_week_sunday), AppState.int(KOYOMI_WEEK_START, 0), Icons.Rounded.ViewWeek, level = 1) { AppState.set(KOYOMI_WEEK_START, it) }
    ToggleRow(stringResource(R.string.koyomi_sumo), AppState.bool(KOYOMI_SUMO, true), description = stringResource(R.string.koyomi_sumo_note), icon = Icons.Rounded.SportsKabaddi) { AppState.set(KOYOMI_SUMO, it) }
    val locale = appLocale()
    val updated = AppState.string(SumoStore.UPDATED).toLongOrNull()
    val state = when {
        SumoStore.busy -> stringResource(R.string.koyomi_sumo_busy)
        updated != null -> stringResource(R.string.koyomi_sumo_updated, Instant.ofEpochMilli(updated).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT).withLocale(locale)))
        else -> stringResource(R.string.koyomi_sumo_never)
    }
    ActionRow(stringResource(R.string.koyomi_sumo_update), Icons.Rounded.CloudDownload, SkRole.ICON_CALL, description = stringResource(R.string.koyomi_sumo_update_note) + "\n" + state, enabled = !SumoStore.busy, onClick = rememberSumoUpdate())
}

/** What the two places that offer it do to update the Sumō calendar: download, and say in a toast how it ended. */
@Composable
internal fun rememberSumoUpdate(): () -> Unit {
    val context = LocalContext.current
    val done = stringResource(R.string.koyomi_sumo_done); val refused = stringResource(R.string.koyomi_sumo_refused); val failed = stringResource(R.string.koyomi_sumo_failed)
    return {
        SumoStore.update(context) { o ->
            SkToast.show(when { o.pages > 0 -> done.format(o.rows, o.pages, o.months); o.refused -> refused; else -> failed.format(o.error.orEmpty()) }, long = true)
        }
    }
}

/**
 * 暦: a month of the Western calendar, each day with its day of 旧暦, its 六曜 and — where one
 * begins — its 節気; under it everything about the chosen day.
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun KoyomiScreen() {
    val context = LocalContext.current
    val locale = appLocale()
    val now by rememberSecondTick()
    val today = remember(now / 60_000) { LocalDate.now() }
    var month by remember { mutableStateOf(YearMonth.from(LocalDate.now())) }
    var chosen by remember { mutableStateOf(LocalDate.now()) }
    val table = remember { runCatching { Holidays.parse(context.assets.open("holidays_jp.tsv").bufferedReader().readText()) }.getOrDefault(emptyMap()) }
    // Weeks begin on Monday, or on Sunday as on a Japanese wall calendar: set on the UI page.
    val weekStart = weekStart()
    val sumoOn = AppState.bool(KOYOMI_SUMO, true)
    val sumoVersion = SumoStore.version
    val cells = remember(month, weekStart, sumoVersion) {
        val first = month.atDay(1)
        val lead = (first.dayOfWeek.value - weekStart.value + 7) % 7
        val start = first.minusDays(lead.toLong())
        val weeks = (lead + month.lengthOfMonth() + 6) / 7
        List(weeks * 7) { start.plusDays(it.toLong()) }.map { Cell(it, Koyomi.kyureki(it), Koyomi.sekkiOn(it.toEpochDay()), Holidays.on(it, table)) }
    }
    var nengo by remember { mutableStateOf(false) }
    val copy = shiroikuma.jikan.sk.rememberCopy()
    var jiten by remember { mutableStateOf<Pair<JitenList, Set<Int>>?>(null) }
    jiten?.let { (list, current) -> JitenDialog(list, current) { jiten = null } }
    if (nengo) NengoDialog { nengo = false }
    var sumo by remember { mutableStateOf<List<Sumo.Event>?>(null) }
    sumo?.let { SumoDialog(it) { sumo = null } }
    val family = headingFamily()
    val heading = SkUi.size(SkSize.HEADING_SIZE)
    val label = SkUi.size(SkSize.LABEL_SIZE)
    val title = remember(month, locale) { if (locale.language == "ja") "${month.year}年${month.monthValue}月" else month.format(DateTimeFormatter.ofPattern("LLLL yyyy", locale)) }
    val era = remember(month) { JapaneseText.eraYear(month.atEndOfMonth())?.let { (e, y) -> e.name + (if (y == 1) "元" else y.toString()) + "年" }.orEmpty() }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 8.dp, vertical = 8.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            SkPill(stringResource(R.string.koyomi_previous), icon = Icons.AutoMirrored.Rounded.ArrowBack) { month = month.minusMonths(1) }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(title, color = SkUi.color(SkRole.KOYOMI_TITLE), fontSize = (heading + 4).sp, fontWeight = FontWeight.Bold, fontFamily = family, maxLines = 1)
                // The month's old name; a tap opens the list of all twelve with their readings, a long touch copies it.
                Text(Koyomi.MONTH_NAMES[month.monthValue - 1], color = SkUi.color(SkRole.KOYOMI_TITLE), fontSize = (heading + 10).sp, fontWeight = FontWeight.Bold, fontFamily = family, maxLines = 1,
                    modifier = Modifier.combinedClickable(onLongClick = { copy(Koyomi.MONTH_NAMES[month.monthValue - 1]) }) { jiten = JitenList.MONTHS to setOf(month.monthValue - 1) }.padding(horizontal = 12.dp))
                if (era.isNotEmpty()) Text(era, color = SkUi.color(SkRole.KOYOMI_SMALL), fontSize = label.sp, maxLines = 1)
            }
            SkPill(stringResource(R.string.koyomi_next), icon = Icons.AutoMirrored.Rounded.ArrowForward) { month = month.plusMonths(1) }
        }
        Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.Center) {
            SkPill(stringResource(R.string.koyomi_today), main = true, icon = Icons.Rounded.Today, iconTint = SkUi.color(SkRole.ICON_CALL)) { month = YearMonth.from(today); chosen = today }
            Spacer(Modifier.width(8.dp))
            SkPill(stringResource(R.string.koyomi_nengo), opens = true, icon = Icons.Rounded.HistoryEdu, iconTint = SkUi.color(SkRole.ICON_SHARE)) { nengo = true }
        }
        Row(Modifier.fillMaxWidth().padding(top = 8.dp)) {
            for (i in 0 until 7) {
                val day = weekStart.plus(i.toLong())
                Text(if (locale.language == "ja") JapaneseText.weekday(day).take(1) else day.getDisplayName(TextStyle.SHORT, locale), color = SkUi.color(dayRole(day, false)),
                    fontSize = label.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, maxLines = 1, modifier = Modifier.weight(1f))
            }
        }
        cells.chunked(7).forEach { week ->
            Row(Modifier.fillMaxWidth()) {
                week.forEach { cell ->
                    val inMonth = YearMonth.from(cell.date) == month
                    DayCell(cell, inMonth, cell.date == today, cell.date == chosen, Modifier.weight(1f), sumoOn, { chosen = cell.date; sumo = cell.sumo }) { chosen = cell.date; if (!inMonth) month = YearMonth.from(cell.date) }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        DayPanel(chosen, table, sumoOn, { sumo = listOf(it) }) { list, current -> jiten = list to current }
    }
}

internal fun dayRole(day: DayOfWeek, holiday: Boolean): SkRole = when {
    holiday || day == DayOfWeek.SUNDAY -> SkRole.KOYOMI_SUNDAY
    day == DayOfWeek.SATURDAY -> SkRole.KOYOMI_SATURDAY
    else -> SkRole.KOYOMI_DAY
}

/** Everything about one day, row by row. */
@Composable
private fun DayPanel(date: LocalDate, table: Map<LocalDate, String>, sumoOn: Boolean, openSumo: (Sumo.Event) -> Unit, open: (JitenList, Set<Int>) -> Unit) {
    val locale = appLocale()
    val language = locale.language
    val day = date.toEpochDay()
    val k = remember(date) { Koyomi.kyureki(date) }
    val none = stringResource(R.string.sky_none)
    val western = if (language == "ja") JapaneseText.westernDate(date) else date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(locale))
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(western, color = SkUi.color(SkRole.KOYOMI_TITLE), fontSize = (SkUi.size(SkSize.HEADING_SIZE) + 2).sp, fontWeight = FontWeight.Bold, fontFamily = headingFamily())
        Spacer(Modifier.width(8.dp))
    }
    Holidays.on(date, table)?.let { ValueRow(stringResource(R.string.koyomi_holiday), Holidays.label(it, language), icon = Icons.Rounded.Flag, tint = SkRole.ICON_DELETE) }
    val sumoVersion = SumoStore.version
    if (sumoOn) remember(date, sumoVersion) { Sumo.on(date) }.forEach { event -> ValueRow(stringResource(R.string.koyomi_sumo_row), event.name(language) + "  ›", icon = Icons.Rounded.SportsKabaddi, tint = SkRole.ICON_CALL, onClick = { openSumo(event) }) }
    JapaneseText.imperialDate(date)?.let { ValueRow(stringResource(R.string.koyomi_wareki), it, icon = Icons.Rounded.Event) }
    ValueRow(stringResource(R.string.koyomi_kyureki), stringResource(if (k.leap) R.string.koyomi_kyureki_leap else R.string.koyomi_kyureki_value, k.year, k.month, k.day, Koyomi.MONTH_NAMES[k.month - 1]) + "  ›", icon = Icons.Rounded.Brightness2, tint = SkRole.ICON_CONTACT, onClick = { open(JitenList.MONTHS, setOf(k.month - 1)) })
    ValueRow(stringResource(R.string.koyomi_rokuyo), Koyomi.ROKUYO[Koyomi.rokuyo(k)] + "  ›", icon = Icons.Rounded.Casino, tint = SkRole.ICON_SHARE, onClick = { open(JitenList.ROKUYO, setOf(Koyomi.rokuyo(k))) })
    ValueRow(stringResource(R.string.koyomi_kanshi_year), Koyomi.kanshiName(Koyomi.yearKanshi(k.year)) + "  ›", icon = Icons.Rounded.Pets, tint = SkRole.ICON_CALL, onClick = { open(JitenList.KANSHI, Koyomi.yearKanshi(k.year).let { setOf(it % 10, 10 + it % 12) }) })
    ValueRow(stringResource(R.string.koyomi_kanshi_day), Koyomi.kanshiName(Koyomi.dayKanshi(day)) + "  ›", icon = Icons.Rounded.Pets, tint = SkRole.ICON_MESSAGE, onClick = { open(JitenList.KANSHI, Koyomi.dayKanshi(day).let { setOf(it % 10, 10 + it % 12) }) })
    val sekki = remember(date) { Koyomi.sekkiOf(day) }
    ValueRow(stringResource(R.string.koyomi_sekki), Koyomi.SEKKI[sekki] + "  ›", icon = Icons.Rounded.Spa, tint = SkRole.ICON_SHARE, onClick = { open(JitenList.SEKKI, setOf(sekki)) })
    // The next 節気 with the minute it begins, in this phone's own time.
    val next = remember(date) {
        val from = date.plusDays(1).atStartOfDay(ZoneId.of("Asia/Tokyo")).toInstant().toEpochMilli()
        (Koyomi.sekki(date.year).mapIndexed { i, t -> i to t } + Koyomi.sekki(date.year + 1).mapIndexed { i, t -> i to t }).firstOrNull { it.second >= from }
    }
    val stamp = remember(locale) { DateTimeFormatter.ofPattern("M/d (EEE) HH:mm", locale) }
    ValueRow(stringResource(R.string.koyomi_sekki_next), next?.let { Koyomi.SEKKI[it.first] + "  " + Instant.ofEpochMilli(it.second).atZone(ZoneId.systemDefault()).format(stamp) } ?: none, icon = Icons.Rounded.Update)
    ValueRow(stringResource(R.string.koyomi_ko), remember(date) { Koyomi.KO[Koyomi.koOf(day)] } + "  ›", icon = Icons.Rounded.Eco, tint = SkRole.ICON_CALL, onClick = { open(JitenList.KO, setOf(Koyomi.koOf(day))) })
    ValueRow(stringResource(R.string.koyomi_choku), remember(date) { Koyomi.CHOKU[Koyomi.choku(day)] } + "  ›", icon = Icons.Rounded.Casino, tint = SkRole.ICON_CONTACT, onClick = { open(JitenList.CHOKU, setOf(Koyomi.choku(day))) })
    val notes = remember(date) { listOfNotNull(if (Koyomi.isTenshabi(day)) "天赦日" else null, if (Koyomi.isManbaibi(day)) "一粒万倍日" else null,
        if (Koyomi.isFujojubi(k)) "不成就日" else null, if (Koyomi.isSanrinbo(day)) "三隣亡" else null) }
    ValueRow(stringResource(R.string.koyomi_notes), notes.joinToString("・").ifEmpty { none }, icon = Icons.Rounded.AutoAwesome, tint = SkRole.ICON_BLOCK)
    ValueRow(stringResource(R.string.koyomi_month_length), stringResource(if (k.monthLength == 30) R.string.koyomi_month_long else R.string.koyomi_month_short), icon = Icons.Rounded.CalendarMonth)
}

/** Every 年号 from 大化, under the period it belongs to: name, reading, and the Western years it ran. */
@Composable
private fun NengoDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val list = remember { runCatching { Koyomi.parseNengo(context.assets.open("eras_jp.tsv").bufferedReader().readText()) }.getOrDefault(emptyList()) }
    // A period's heading goes before its first 年号.
    val rows = remember(list) { list.mapIndexed { i, n -> (if (i == 0 || list[i - 1].period != n.period) n.period else null) to n } }
    val label = SkUi.size(SkSize.LABEL_SIZE)
    SkDialog(onDismiss = onDismiss, title = stringResource(R.string.koyomi_nengo), icon = Icons.Rounded.HistoryEdu, buttons = { SkPill(stringResource(R.string.sk_close)) { onDismiss() } }) {
        LazyColumn(Modifier.fillMaxWidth().height(440.dp)) {
            items(rows) { (period, n) ->
                if (period != null) Text(period, color = SkUi.color(SkRole.KOYOMI_SEKKI), fontSize = label.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 10.dp, bottom = 2.dp))
                Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(n.name, color = SkUi.color(SkRole.KOYOMI_TITLE), fontSize = (label + 3).sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(64.dp))
                    Text(n.reading, color = SkUi.color(SkRole.KOYOMI_SMALL), fontSize = (label - 1).sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    Text(n.from.toString() + "–" + (if (n.to > 0) n.to.toString() else ""), color = SkUi.color(SkRole.KOYOMI_DAY), fontSize = label.sp)
                }
            }
        }
    }
}

/** What 大相撲 has on a day, one entry or several: each with its reading and its description; a long touch copies an entry. */
@Composable
internal fun SumoDialog(events: List<Sumo.Event>, onDismiss: () -> Unit) {
    val language = appLocale().language
    val label = SkUi.size(SkSize.LABEL_SIZE)
    val copy = shiroikuma.jikan.sk.rememberCopy()
    val context = LocalContext.current
    SkDialog(onDismiss = onDismiss, title = events.singleOrNull()?.name(language) ?: stringResource(R.string.koyomi_sumo_row), icon = Icons.Rounded.SportsKabaddi, iconTint = SkUi.color(SkRole.KOYOMI_SUMO),
        buttons = { SkPill(stringResource(R.string.sk_close)) { onDismiss() } }) {
        Column(Modifier.fillMaxWidth().heightIn(max = 440.dp).verticalScroll(rememberScrollState())) {
            events.forEachIndexed { i, event ->
                val lines = event.description(language)
                Column(Modifier.fillMaxWidth().combinedClickable(onLongClick = { copy(listOf(event.name(language), event.title).distinct().joinToString("\n") + "\n" + lines.joinToString("\n")) }) {}.padding(top = if (i > 0) 14.dp else 0.dp)) {
                    if (events.size > 1) Text(event.name(language), color = SkUi.color(SkRole.KOYOMI_TITLE), fontSize = (label + 3).sp, fontWeight = FontWeight.Bold, fontFamily = headingFamily())
                    // Under a translated name, the name as the old calendar of Sumō writes it.
                    if (event.name(language) != event.title) Text(event.title, color = SkUi.color(SkRole.KOYOMI_SUMO), fontSize = (label + 1).sp, fontWeight = FontWeight.Bold)
                    if (event.reading.isNotEmpty()) Text(event.reading, color = SkUi.color(SkRole.KOYOMI_READING), fontSize = (label - 2).sp)
                    lines.forEachIndexed { n, line -> Text(line, color = SkUi.color(SkRole.DIALOG_TEXT), fontSize = label.sp, fontWeight = if (n == 0) FontWeight.Bold else FontWeight.Normal, modifier = Modifier.padding(top = 4.dp)) }
                    // The page that tells more — the association's own, or the organiser's of a 巡業.
                    if (event.link.startsWith("http")) SkPill(stringResource(R.string.koyomi_sumo_open), Modifier.padding(top = 8.dp), opens = true, icon = Icons.Rounded.OpenInBrowser) {
                        runCatching { context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(event.link)).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
                    }
                }
            }
        }
    }
}

/**
 * One square of the month: the day, under it the 節気 that begins that day or else the day of 旧暦, and the 六曜;
 * with [sumoOn] a last line for 大相撲, which opens its description when tapped.
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun DayCell(cell: Cell, inMonth: Boolean, isToday: Boolean, isChosen: Boolean, modifier: Modifier, sumoOn: Boolean = false, onSumo: () -> Unit = {}, onClick: () -> Unit) {
    val family = headingFamily()
    val heading = SkUi.size(SkSize.HEADING_SIZE)
    val label = SkUi.size(SkSize.LABEL_SIZE)
    val shape = RoundedCornerShape(8.dp)
    val small = if (inMonth) SkUi.color(SkRole.KOYOMI_SMALL) else SkUi.color(SkRole.KOYOMI_OTHER)
    Column(
        modifier.padding(1.dp).clip(shape)
            .background(if (isChosen) SkUi.color(SkRole.KOYOMI_CHOSEN) else SkUi.color(SkRole.KOYOMI_GROUND))
            .border(if (isToday) shiroikuma.jikan.sk.skPillWidth(true) else 1.dp, if (isToday) SkUi.color(SkRole.KOYOMI_TODAY) else SkUi.color(SkRole.KOYOMI_LINE), shape)
            .clickable(onClick = onClick).padding(vertical = 3.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(cell.date.dayOfMonth.toString(), color = if (inMonth) SkUi.color(dayRole(cell.date.dayOfWeek, cell.holiday != null)) else SkUi.color(SkRole.KOYOMI_OTHER),
            fontSize = (heading + 2).sp, fontWeight = FontWeight.Bold, fontFamily = family, maxLines = 1)
        val k = cell.kyureki
        if (cell.sekki >= 0) Text(Koyomi.SEKKI[cell.sekki], color = if (inMonth) SkUi.color(SkRole.KOYOMI_SEKKI) else small, fontSize = (label - 3).sp, fontWeight = FontWeight.Bold, maxLines = 1)
        else Text(if (k.day == 1) (if (k.leap) "閏" else "") + "${k.month}月" else k.day.toString(), color = small, fontSize = (label - 3).sp, fontWeight = if (k.day == 1) FontWeight.Bold else FontWeight.Normal, maxLines = 1)
        Text(Koyomi.ROKUYO[Koyomi.rokuyo(k)], color = small, fontSize = (label - 4).sp, maxLines = 1, overflow = TextOverflow.Clip)
        // Every square keeps the line, so that the rows of the month stay level.
        if (sumoOn) {
            val word = cell.sumo.firstOrNull()?.let { it.word(appLocale().language) + if (cell.sumo.size > 1) "＋" else "" }.orEmpty()
            Text(word, color = if (inMonth) SkUi.color(SkRole.KOYOMI_SUMO) else small, fontSize = (label - 4).sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false, overflow = TextOverflow.Clip,
                textAlign = TextAlign.Center, modifier = if (word.isEmpty()) Modifier else Modifier.fillMaxWidth().clickable(onClick = onSumo))
        }
    }
}

/** The sample of the UI page: the week of 春分 2027 — a holiday, a 節気, a Saturday, a Sunday, days of 春場所 — with one day as today, one chosen and one of another month. */
@Composable
fun KoyomiPreview() {
    val context = LocalContext.current
    val table = remember { runCatching { Holidays.parse(context.assets.open("holidays_jp.tsv").bufferedReader().readText()) }.getOrDefault(emptyMap()) }
    val week = remember(table) { List(7) { LocalDate.of(2027, 3, 20).plusDays(it.toLong()) }.map { Cell(it, Koyomi.kyureki(it), Koyomi.sekkiOn(it.toEpochDay()), Holidays.on(it, table)) } }
    Column {
        Text("2027年3月", color = SkUi.color(SkRole.KOYOMI_TITLE), fontSize = (SkUi.size(SkSize.HEADING_SIZE) + 4).sp, fontWeight = FontWeight.Bold, fontFamily = headingFamily())
        Row(Modifier.fillMaxWidth()) { week.forEachIndexed { i, cell -> DayCell(cell, inMonth = i != 0, isToday = i == 2, isChosen = i == 3, Modifier.weight(1f), sumoOn = true) {} } }
    }
}
