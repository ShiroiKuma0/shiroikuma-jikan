package shiroikuma.jikan.ui.tools

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.KeyboardDoubleArrowLeft
import androidx.compose.material.icons.rounded.KeyboardDoubleArrowRight
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.HourglassBottom
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material.icons.rounded.Update
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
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
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.Period
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.abs
import org.json.JSONArray
import org.json.JSONObject
import shiroikuma.jikan.R
import shiroikuma.jikan.alarm.TimeTyped
import shiroikuma.jikan.alarm.Wheel
import shiroikuma.jikan.jtext.JapaneseText
import shiroikuma.jikan.sk.SkDialog
import shiroikuma.jikan.sk.SkPill
import shiroikuma.jikan.sk.SkRole
import shiroikuma.jikan.sk.SkSize
import shiroikuma.jikan.sk.SkUi
import shiroikuma.jikan.sk.SubHeader
import shiroikuma.jikan.sk.ValueRow
import shiroikuma.jikan.ui.AppState
import shiroikuma.jikan.ui.appLocale
import shiroikuma.jikan.ui.headingFamily
import shiroikuma.jikan.ui.rememberSecondTick
import shiroikuma.jikan.ui.world.Clock
import shiroikuma.jikan.ui.world.SkField
import shiroikuma.jikan.ui.world.WorldStore

/** A day or moment counted towards, or away from once it has passed. */
class Countdown(val id: Long, val name: String, val at: Long)

/** The countdowns, kept as one piece of JSON in the app's preferences, so that they travel in the export. */
object Countdowns {
    const val KEY = "countdowns"
    fun parse(text: String): List<Countdown> = runCatching { JSONArray(text).let { a -> List(a.length()) { a.getJSONObject(it) }.map { Countdown(it.getLong("id"), it.optString("name"), it.getLong("at")) } } }.getOrDefault(emptyList())
    fun all(): List<Countdown> = parse(AppState.string(KEY)).sortedBy { it.at }
    fun save(list: List<Countdown>) = AppState.set(KEY, JSONArray(list.map { JSONObject().put("id", it.id).put("name", it.name).put("at", it.at) }).toString())
    /** Whole days from the date of [now] to the date of [at], in [zone]: 0 on the day itself, negative afterwards. */
    fun days(at: Long, now: Long, zone: ZoneId): Long = ChronoUnit.DAYS.between(Instant.ofEpochMilli(now).atZone(zone).toLocalDate(), Instant.ofEpochMilli(at).atZone(zone).toLocalDate())
}

private fun dateText(date: LocalDate, locale: Locale): String =
    if (locale.language == "ja") JapaneseText.westernDate(date) else date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(locale))

/** 道具: the time converter, the date calculator and the countdowns, one under the other. */
@Composable
fun ToolsScreen() {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 8.dp)) {
        Converter()
        Calculator()
        CountdownList()
    }
}

/** A time at one place, shown at every place of the world clock. */
@Composable
private fun Converter() {
    val locale = appLocale()
    val clocks = remember(AppState.string(WorldStore.CLOCKS)) { WorldStore.parse(AppState.string(WorldStore.CLOCKS)) }
    val from = clocks.firstOrNull { it.id.toString() == AppState.string("tools_from") } ?: clocks.first()
    var date by remember { mutableStateOf(LocalDate.now(from.zoneId)) }
    var hour by remember { mutableIntStateOf(LocalTime.now(from.zoneId).hour) }
    var minute by remember { mutableIntStateOf(LocalTime.now(from.zoneId).minute) }
    var wheels by remember { mutableIntStateOf(0) }       // raised to set the wheels anew
    var places by remember { mutableStateOf(false) }
    var dates by remember { mutableStateOf(false) }
    SubHeader(stringResource(R.string.tools_converter))
    Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        SkPill(from.nameIn(locale.language), opens = true, icon = Icons.Rounded.Place, iconTint = SkUi.color(SkRole.ICON_CONTACT)) { places = true }
        SkPill(stringResource(R.string.tools_now), icon = Icons.Rounded.Update, iconTint = SkUi.color(SkRole.ICON_CALL)) {
            date = LocalDate.now(from.zoneId); hour = LocalTime.now(from.zoneId).hour; minute = LocalTime.now(from.zoneId).minute; wheels++
        }
    }
    Row(Modifier.padding(top = 6.dp)) { SkPill(dateText(date, locale), opens = true, icon = Icons.Rounded.Event) { dates = true } }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
        key(wheels) {
            Wheel(24, hour) { hour = it }
            Text(":", color = SkUi.color(SkRole.ALARM_TIME), fontSize = 34.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp))
            Wheel(60, minute) { minute = it }
        }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) { TimeTyped { h, m -> hour = h; minute = m; wheels++ } }
    val instant = remember(date, hour, minute, from.id) { LocalDateTime.of(date, LocalTime.of(hour, minute)).atZone(from.zoneId).toInstant() }
    val stamp = remember(locale) { DateTimeFormatter.ofPattern("HH:mm   M/d (EEE)", locale) }
    clocks.forEach { clock ->
        val there = instant.atZone(clock.zoneId)
        val offset = there.offset.totalSeconds.let { s -> "UTC" + (if (s < 0) "−" else "+") + abs(s) / 3600 + (if (abs(s) % 3600 != 0) ":%02d".format(abs(s) % 3600 / 60) else "") }
        ValueRow(clock.nameIn(locale.language) + "  " + offset, there.format(stamp), icon = Icons.Rounded.Public, tint = if (clock.id == from.id) SkRole.ICON_CALL else SkRole.ICON_CONTACT)
    }
    if (places) SkDialog(onDismiss = { places = false }, title = stringResource(R.string.sky_place), icon = Icons.Rounded.Place, buttons = { SkPill(stringResource(R.string.sk_cancel)) { places = false } }) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            clocks.forEach { clock -> SkPill(clock.nameIn(locale.language), main = clock.id == from.id, fillWidth = true, icon = Icons.Rounded.Place, iconTint = SkUi.color(SkRole.ICON_CONTACT)) { AppState.set("tools_from", clock.id.toString()); places = false } }
        }
    }
    if (dates) DateDialog(date, { dates = false }) { date = it; dates = false }
}

/** The span between two days, and a day a number of days away. */
@Composable
private fun Calculator() {
    val locale = appLocale()
    var first by remember { mutableStateOf(LocalDate.now()) }
    var second by remember { mutableStateOf(LocalDate.now().plusDays(100)) }
    var pick by remember { mutableIntStateOf(0) }
    var step by remember { mutableIntStateOf(100) }
    SubHeader(stringResource(R.string.tools_calculator))
    Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(R.string.tools_from), color = SkUi.color(SkRole.LIST_SECONDARY), fontSize = SkUi.size(SkSize.LABEL_SIZE).sp, modifier = Modifier.width(56.dp))
        SkPill(dateText(first, locale), opens = true, icon = Icons.Rounded.Event) { pick = 1 }
    }
    Row(Modifier.padding(top = 6.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(R.string.tools_to), color = SkUi.color(SkRole.LIST_SECONDARY), fontSize = SkUi.size(SkSize.LABEL_SIZE).sp, modifier = Modifier.width(56.dp))
        SkPill(dateText(second, locale), opens = true, icon = Icons.Rounded.Event) { pick = 2 }
    }
    val days = ChronoUnit.DAYS.between(first, second)
    val span = if (days >= 0) Period.between(first, second) else Period.between(second, first)
    ValueRow(stringResource(R.string.tools_days_between), stringResource(R.string.tools_days_value, days), icon = Icons.Rounded.DateRange, tint = SkRole.ICON_SHARE)
    ValueRow(stringResource(R.string.tools_weeks_between), stringResource(R.string.tools_weeks_value, abs(days) / 7, abs(days) % 7), icon = Icons.Rounded.DateRange, tint = SkRole.ICON_SHARE)
    ValueRow(stringResource(R.string.tools_span), stringResource(R.string.tools_span_value, span.years, span.months, span.days), icon = Icons.Rounded.CalendarMonth)
    Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        SkPill("−100") { step -= 100 }; SkPill("−10") { step -= 10 }; SkPill("−1") { step -= 1 }
        Text(stringResource(R.string.tools_days_value, step.toLong()), color = SkUi.color(SkRole.TOOLS_RESULT), fontSize = (SkUi.size(SkSize.LABEL_SIZE) + 2).sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, maxLines = 1, modifier = Modifier.weight(1f))
        SkPill("+1") { step += 1 }; SkPill("+10") { step += 10 }; SkPill("+100") { step += 100 }
    }
    ValueRow(stringResource(R.string.tools_days_later), dateText(first.plusDays(step.toLong()), locale), icon = Icons.Rounded.Today, tint = SkRole.ICON_CALL)
    if (pick != 0) DateDialog(if (pick == 1) first else second, { pick = 0 }) { if (pick == 1) first = it else second = it; pick = 0 }
}

@Composable
private fun CountdownList() {
    val locale = appLocale()
    val now by rememberSecondTick()
    val zone = ZoneId.systemDefault()
    val list = remember(AppState.string(Countdowns.KEY)) { Countdowns.all() }
    var editing by remember { mutableStateOf<Countdown?>(null) }
    SubHeader(stringResource(R.string.tools_countdowns))
    val context = androidx.compose.ui.platform.LocalContext.current
    val notify = AppState.bool(CountdownNote.ON, true)
    // The wake-up follows the list and the switch.
    androidx.compose.runtime.LaunchedEffect(AppState.string(Countdowns.KEY), notify) { CountdownNote.schedule(context) }
    shiroikuma.jikan.sk.ToggleRow(stringResource(R.string.countdown_notify), notify, stringResource(R.string.countdown_notify_note), icon = Icons.Rounded.NotificationsActive, tint = SkRole.ICON_BLOCK) { AppState.set(CountdownNote.ON, it) }
    Row(Modifier.padding(vertical = 6.dp)) { SkPill(stringResource(R.string.tools_countdown_add), main = true, opens = true, icon = Icons.Rounded.Add, iconTint = SkUi.color(SkRole.ICON_CALL)) { editing = Countdown(0, "", LocalDate.now().plusDays(30).atStartOfDay(zone).toInstant().toEpochMilli()) } }
    val stamp = remember(locale) { DateTimeFormatter.ofPattern("yyyy-MM-dd (EEE) HH:mm", locale) }
    list.forEach { c ->
        val days = Countdowns.days(c.at, now, zone)
        val left = (c.at - now) / 1000
        val past = left < 0
        // Within a day of the moment the seconds are counted; otherwise the days.
        val text = when {
            abs(left) < 86_400 -> (if (past) "+" else "") + "%d:%02d:%02d".format(abs(left) / 3600, abs(left) % 3600 / 60, abs(left) % 60)
            past -> stringResource(R.string.tools_days_ago, -days)
            else -> stringResource(R.string.tools_days_left, days)
        }
        Row(Modifier.fillMaxWidth().clickable { editing = c }.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            androidx.compose.material3.Icon(Icons.Rounded.HourglassBottom, null, tint = SkUi.color(if (past) SkRole.ICON_BLOCK else SkRole.ICON_SHARE), modifier = Modifier.padding(end = 8.dp).width(shiroikuma.jikan.sk.skIconSize((SkUi.size(SkSize.LABEL_SIZE) + 2).sp)))
            Column(Modifier.weight(1f)) {
                Text(c.name.ifEmpty { stringResource(R.string.tools_countdown_unnamed) }, color = SkUi.color(SkRole.LIST_PRIMARY), fontSize = (SkUi.size(SkSize.LABEL_SIZE) + 2).sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(Instant.ofEpochMilli(c.at).atZone(zone).format(stamp), color = SkUi.color(SkRole.LIST_SECONDARY), fontSize = SkUi.size(SkSize.NOTE_SIZE).sp)
            }
            Text(text, color = SkUi.color(if (past) SkRole.TOOLS_PAST else SkRole.TOOLS_COUNTDOWN), fontSize = (SkUi.size(SkSize.HEADING_SIZE) + 4).sp, fontWeight = FontWeight.Bold, fontFamily = headingFamily())
        }
    }
    editing?.let { c -> CountdownDialog(c, { editing = null }, { Countdowns.save(Countdowns.all().filter { it.id != c.id }); editing = null }) { saved -> Countdowns.save(Countdowns.all().filter { it.id != saved.id } + saved); editing = null } }
}

@Composable
private fun CountdownDialog(c: Countdown, onDismiss: () -> Unit, onDelete: () -> Unit, onSave: (Countdown) -> Unit) {
    val locale = appLocale()
    val zone = ZoneId.systemDefault()
    val start = remember { Instant.ofEpochMilli(c.at).atZone(zone) }
    var name by remember { mutableStateOf(c.name) }
    var date by remember { mutableStateOf(start.toLocalDate()) }
    var hour by remember { mutableIntStateOf(start.hour) }
    var minute by remember { mutableIntStateOf(start.minute) }
    var dates by remember { mutableStateOf(false) }
    var wheels by remember { mutableIntStateOf(0) }
    SkDialog(onDismiss = onDismiss, title = stringResource(R.string.tools_countdown), icon = Icons.Rounded.HourglassBottom, buttons = {
        if (c.id != 0L) SkPill(stringResource(R.string.alarm_delete), icon = Icons.Rounded.Delete, iconTint = SkUi.color(SkRole.ICON_DELETE)) { onDelete() }
        SkPill(stringResource(R.string.sk_cancel)) { onDismiss() }
        SkPill(stringResource(R.string.alarm_save), main = true) { onSave(Countdown(if (c.id == 0L) System.currentTimeMillis() else c.id, name.trim(), LocalDateTime.of(date, LocalTime.of(hour, minute)).atZone(zone).toInstant().toEpochMilli())) }
    }) {
        Column {
            SkField(name, { name = it.take(60) }, stringResource(R.string.tools_countdown_name), Modifier.fillMaxWidth())
            Row(Modifier.padding(top = 8.dp)) { SkPill(dateText(date, locale), opens = true, icon = Icons.Rounded.Event) { dates = true } }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                key(wheels) {
                    Wheel(24, hour) { hour = it }
                    Text(":", color = SkUi.color(SkRole.ALARM_TIME), fontSize = 34.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp))
                    Wheel(60, minute) { minute = it }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) { TimeTyped { h, m -> hour = h; minute = m; wheels++ } }
        }
    }
    if (dates) DateDialog(date, { dates = false }) { date = it; dates = false }
}

/** A date picked from the grid of its month, or typed as eight digits. */
@Composable
internal fun DateDialog(initial: LocalDate, onDismiss: () -> Unit, onPick: (LocalDate) -> Unit) {
    val locale = appLocale()
    var date by remember { mutableStateOf(initial) }
    var month by remember { mutableStateOf(YearMonth.from(initial)) }
    var typed by remember { mutableStateOf("") }
    val today = remember { LocalDate.now() }
    val label = SkUi.size(SkSize.LABEL_SIZE)
    val shape = androidx.compose.foundation.shape.RoundedCornerShape(10.dp)
    val heading = if (locale.language == "ja") "${month.year}年${month.monthValue}月" else month.atDay(1).format(DateTimeFormatter.ofPattern("LLLL yyyy", locale))
    // Weeks begin on Sunday, as in 暦; the colours of the days are 暦's too.
    fun ink(column: Int) = SkUi.color(when (column) { 0 -> SkRole.KOYOMI_SUNDAY; 6 -> SkRole.KOYOMI_SATURDAY; else -> SkRole.KOYOMI_DAY })
    SkDialog(onDismiss = onDismiss, title = dateText(date, locale), icon = Icons.Rounded.Event, buttons = {
        SkPill(stringResource(R.string.koyomi_today), icon = Icons.Rounded.Today) { date = today; month = YearMonth.from(today) }
        SkPill(stringResource(R.string.sk_cancel)) { onDismiss() }
        SkPill(stringResource(R.string.sk_ok), main = true) { onPick(date) }
    }) {
        Column {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                SkPill("", icon = Icons.Rounded.KeyboardDoubleArrowLeft) { month = month.minusYears(1) }
                SkPill("", icon = Icons.Rounded.ChevronLeft) { month = month.minusMonths(1) }
                Text(heading, color = SkUi.color(SkRole.TOOLS_RESULT), fontSize = (label + 2).sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                SkPill("", icon = Icons.Rounded.ChevronRight) { month = month.plusMonths(1) }
                SkPill("", icon = Icons.Rounded.KeyboardDoubleArrowRight) { month = month.plusYears(1) }
            }
            Row(Modifier.fillMaxWidth().padding(top = 6.dp)) {
                for (column in 0..6) Text(java.time.DayOfWeek.of(if (column == 0) 7 else column).getDisplayName(java.time.format.TextStyle.NARROW, locale), color = ink(column), fontSize = SkUi.size(SkSize.NOTE_SIZE).sp, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
            }
            val lead = month.atDay(1).dayOfWeek.value % 7
            for (week in 0 until 6) Row(Modifier.fillMaxWidth()) {
                for (column in 0..6) {
                    val n = week * 7 + column - lead + 1
                    if (n < 1 || n > month.lengthOfMonth()) Spacer(Modifier.weight(1f).height(38.dp))
                    else {
                        val d = month.atDay(n)
                        val frame = when (d) { date -> Modifier.border(shiroikuma.jikan.sk.skPillWidth(true), SkUi.color(SkRole.PILL_FRAME), shape); today -> Modifier.border(shiroikuma.jikan.sk.skPillWidth(false), SkUi.color(SkRole.KOYOMI_TODAY), shape); else -> Modifier }
                        Box(Modifier.weight(1f).height(38.dp).padding(2.dp).then(frame).clickable { date = d }, contentAlignment = Alignment.Center) {
                            Text(n.toString(), color = ink(column), fontSize = (label + 1).sp, fontWeight = if (d == date) FontWeight.Bold else FontWeight.Normal)
                        }
                    }
                }
            }
            SkField(typed, { t ->
                typed = t.filter { it.isDigit() }.take(8)
                if (typed.length == 8) runCatching { LocalDate.of(typed.substring(0, 4).toInt(), typed.substring(4, 6).toInt(), typed.substring(6, 8).toInt()) }.getOrNull()?.let { date = it; month = YearMonth.from(it) }
            }, stringResource(R.string.date_type), Modifier.fillMaxWidth().padding(top = 6.dp), number = true)
        }
    }
}

/** The sample of the UI page: a worked-out value, a countdown still running and one that has passed. */
@Composable
fun ToolsPreview() {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceEvenly) {
        Text(stringResource(R.string.tools_days_value, 100L), color = SkUi.color(SkRole.TOOLS_RESULT), fontSize = (SkUi.size(SkSize.LABEL_SIZE) + 6).sp, fontWeight = FontWeight.Bold)
        Text(stringResource(R.string.tools_days_left, 20L), color = SkUi.color(SkRole.TOOLS_COUNTDOWN), fontSize = (SkUi.size(SkSize.HEADING_SIZE) + 4).sp, fontWeight = FontWeight.Bold, fontFamily = headingFamily())
        Text(stringResource(R.string.tools_days_ago, 3L), color = SkUi.color(SkRole.TOOLS_PAST), fontSize = (SkUi.size(SkSize.HEADING_SIZE) + 4).sp, fontWeight = FontWeight.Bold, fontFamily = headingFamily())
    }
}
