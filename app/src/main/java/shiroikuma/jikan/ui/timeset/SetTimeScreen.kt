package shiroikuma.jikan.ui.timeset

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import kotlin.math.cos
import kotlin.math.log10
import kotlin.math.sin
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import shiroikuma.jikan.R
import shiroikuma.jikan.geo.City
import shiroikuma.jikan.geo.Geo
import shiroikuma.jikan.sk.SK_DISABLED
import shiroikuma.jikan.sk.SkDialog
import shiroikuma.jikan.sk.SkPill
import shiroikuma.jikan.sk.SkRole
import shiroikuma.jikan.sk.SkSize
import shiroikuma.jikan.sk.SkToast
import shiroikuma.jikan.sk.SkUi
import shiroikuma.jikan.sk.skPillShape
import shiroikuma.jikan.timeset.Ntp
import shiroikuma.jikan.timeset.SystemClock
import shiroikuma.jikan.ui.AppState
import shiroikuma.jikan.ui.appLocale
import shiroikuma.jikan.ui.clockFamily
import shiroikuma.jikan.ui.rememberSecondTick
import shiroikuma.jikan.ui.world.CityPicker
import shiroikuma.jikan.ui.world.GeoData
import shiroikuma.jikan.ui.world.WorldStore
import shiroikuma.jikan.ui.world.deviceLocation

/** When the clock was last synchronised, in milliseconds, and how far it was off before, in milliseconds. */
private const val LAST_SYNC = "settime_last_sync"
private const val LAST_OFF = "settime_last_off"

/** A zone offered under the belt: what it is called, and its id. */
private class Candidate(val label: String, val zone: String)

/** The offsets in use now, each with the zones of its largest cities. */
private class Belt(val offsets: List<Int>, val cities: Map<Int, List<City>>)

/** "+1", "+5:30", "±0": an offset from UTC as the belt writes it. */
internal fun beltOffset(seconds: Int): String {
    val a = abs(seconds)
    val sign = if (seconds < 0) "−" else if (seconds > 0) "+" else "±"
    return if (a % 3600 == 0) "$sign${a / 3600}" else "%s%d:%02d".format(Locale.ROOT, sign, a / 3600, a % 3600 / 60)
}

/** How far the phone's clock is off, as the phone is: negative behind, positive ahead. [offset] is true time minus the phone's, in milliseconds. */
internal fun offText(offset: Double, seconds: String, millis: String): String {
    val off = -offset
    val sign = if (off < 0) "−" else "+"
    return if (abs(off) < 999.5) millis.format(sign + abs(off).roundToInt()) else seconds.format(sign + "%.2f".format(Locale.ROOT, abs(off) / 1000))
}

/**
 * Where the hand of the gauge stands for [offset], true time minus the phone's in milliseconds: −1 at the left end with the phone
 * ten seconds behind or more, 0 with it exact, +1 at the right end with it as far ahead. The scale is drawn together towards the
 * ends, so that a few milliseconds move the hand and ten seconds still have their place.
 */
internal fun gaugeTurn(offset: Double): Float {
    val off = -offset / 1000
    val part = (log10(1 + abs(off) / 0.01) / log10(1 + 10 / 0.01)).coerceAtMost(1.0)
    return (if (off < 0) -part else part).toFloat()
}

/**
 * The phone's own clock, and the means to set it: the zone, the date and the time by hand, or the
 * time from internet clocks. What is chosen is set only by "Set"; until then the phone keeps what it has.
 */
@Composable
fun SetTimeScreen() {
    val context = LocalContext.current
    val locale = appLocale()
    val scope = rememberCoroutineScope()
    val now by rememberSecondTick()
    val systemZone = remember(now / 1000) { ZoneId.systemDefault() }

    // What is chosen and not yet set; null where the phone's own value stands.
    var zone by remember { mutableStateOf<String?>(null) }
    var date by remember { mutableStateOf<LocalDate?>(null) }
    var time by remember { mutableStateOf<LocalTime?>(null) }
    val changed = zone != null || date != null || time != null
    val shownZone = zone?.let { runCatching { ZoneId.of(it) }.getOrNull() } ?: systemZone
    val live = Instant.ofEpochMilli(now).atZone(shownZone)
    val shownDate = date ?: live.toLocalDate()
    val shownTime = time ?: live.toLocalTime().withNano(0)

    var reading by remember { mutableStateOf<Ntp.Reading?>(null) }
    var measuring by remember { mutableStateOf(false) }
    var answered by remember { mutableStateOf(true) }
    var busy by remember { mutableStateOf(false) }
    val access = remember(now / 2000, busy) { SystemClock.access(context) }
    var search by remember { mutableStateOf(false) }

    val clocks = remember(AppState.string(WorldStore.CLOCKS)) { WorldStore.parse(AppState.string(WorldStore.CLOCKS)) }
    var cities by remember { mutableStateOf<List<City>?>(null) }
    LaunchedEffect(Unit) { cities = GeoData.cities(context) }
    var belt by remember { mutableStateOf<Belt?>(null) }
    LaunchedEffect(cities, now / 3_600_000) {
        val all = cities ?: return@LaunchedEffect
        belt = withContext(Dispatchers.Default) { belt(all, Instant.ofEpochMilli(now)) }
    }

    fun measure() {
        if (measuring) return
        measuring = true
        scope.launch {
            val r = withContext(Dispatchers.IO) { Ntp.measure() }
            reading = r; answered = r != null; measuring = false
        }
    }
    LaunchedEffect(Unit) { measure() }

    val missing = stringResource(R.string.settime_shizuku_missing)
    val stopped = stringResource(R.string.settime_shizuku_stopped)
    val refused = stringResource(R.string.settime_shizuku_refused)
    val done = stringResource(R.string.settime_done)
    val failed = stringResource(R.string.settime_failed)
    val synced = stringResource(R.string.settime_synced)
    val noAnswer = stringResource(R.string.settime_no_answer_long)
    val secondsText = stringResource(R.string.settime_seconds)
    val millisText = stringResource(R.string.settime_millis)

    /** Runs [action] once Shizuku lets this app through; says why where it does not. */
    fun privileged(action: () -> Unit) {
        when (SystemClock.access(context)) {
            SystemClock.Access.READY -> action()
            SystemClock.Access.UNASKED -> SystemClock.ask { if (it) action() else SkToast.show(refused, long = true) }
            SystemClock.Access.STOPPED -> SkToast.show(stopped, long = true)
            SystemClock.Access.MISSING -> SkToast.show(missing, long = true)
        }
    }

    fun set() = privileged {
        busy = true
        val z = zone; val d = date; val t = time; val into = shownZone
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    if (z != null) SystemClock.setZone(z).getOrThrow()
                    if (d != null || t != null) SystemClock.setTime {
                        // A time that was not touched goes on running; only what was chosen is fixed.
                        val nowThere = Instant.now().atZone(into)
                        LocalDateTime.of(d ?: nowThere.toLocalDate(), t ?: nowThere.toLocalTime()).atZone(into).toInstant().toEpochMilli()
                    }.getOrThrow()
                }
            }
            busy = false
            result.onSuccess { zone = null; date = null; time = null; reading = null; SkToast.show(done); measure() }
                .onFailure { SkToast.show(failed.format(it.message.orEmpty()), long = true) }
        }
    }

    fun synchronise() = privileged {
        busy = true
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val first = Ntp.measure() ?: return@runCatching null
                    SystemClock.setTime { System.currentTimeMillis() + first.offset.roundToLong() }.getOrThrow()
                    // What the command itself took shows in a second measurement, and is taken out once.
                    var after = Ntp.measure()
                    if (after != null && abs(after.offset) > 30) {
                        val rest = after.offset.roundToLong()
                        SystemClock.setTime { System.currentTimeMillis() + rest }.getOrThrow()
                        after = Ntp.measure()
                    }
                    first to after
                }
            }
            busy = false
            result.onSuccess { pair ->
                if (pair == null) { answered = false; SkToast.show(noAnswer, long = true); return@onSuccess }
                AppState.set(LAST_SYNC, System.currentTimeMillis().toString())
                AppState.set(LAST_OFF, pair.first.offset.roundToLong().toString())
                reading = pair.second; answered = pair.second != null
                if (date != null || time != null) { date = null; time = null }
                SkToast.show(synced.format(pair.second?.let { offText(it.offset, secondsText, millisText) } ?: "?"))
            }.onFailure { SkToast.show(failed.format(it.message.orEmpty()), long = true) }
        }
    }

    val looking = stringResource(R.string.world_location_looking)
    val lost = stringResource(R.string.world_location_failed)
    val locate = {
        SkToast.show(looking)
        deviceLocation(context) { location ->
            if (location == null) SkToast.show(lost, long = true)
            else scope.launch {
                val near = Geo.nearest(GeoData.cities(context), location.latitude, location.longitude)
                if (near == null) SkToast.show(lost, long = true) else zone = near.zone.takeIf { it != systemZone.id }
            }
        }
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { granted ->
        if (granted.values.any { it }) locate() else SkToast.show(lost, long = true)
    }
    val here = {
        val have = listOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION)
            .any { ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED }
        if (have) locate() else permission.launch(arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION))
    }

    fun zoneName(id: String): String =
        clocks.firstOrNull { it.zone == id }?.nameIn(locale.language)
            ?: cities?.firstOrNull { it.zone == id }?.nameIn(locale.language)
            ?: id.substringAfterLast('/').replace('_', ' ')

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = maxWidth >= 560.dp
        // The page fits itself to the height it has, so that nothing has to be scrolled where that can be had: the internet clock
        // takes what the other blocks leave, and while even its least is too much the blocks above are drawn tighter, a step at a time.
        val density = LocalDensity.current
        val ready = access == SystemClock.Access.READY
        var above by remember { mutableIntStateOf(0) }
        var below by remember { mutableIntStateOf(0) }
        var tight by remember(maxWidth, maxHeight, ready) { mutableIntStateOf(0) }
        // The gauge of the internet clock takes the height the rest leaves; the wheels keep their three rows.
        // It begins at the height it should have; the blocks above are drawn tighter before it goes under that, and it goes
        // down to its least only once they are as tight as they get.
        // That holds for the wide page. The narrow one is longer than its screen whatever is done, so there the gauge keeps
        // one good size and only the blocks above are drawn tighter.
        val least = 138.dp
        val wanted = 190.dp
        val most = 224.dp
        var high by remember(maxWidth, maxHeight, ready) { mutableStateOf(wanted) }
        val room = maxHeight
        LaunchedEffect(above, below, tight) {
            if (above == 0 || below == 0) return@LaunchedEffect
            val slack = room - 12.dp - 6.dp - with(density) { (above + below).toDp() }
            if (!wide) { if (slack < (-0.5).dp && tight < 2) tight++ }
            else if (slack > 1.dp && high < most) high = minOf(most, high + slack)
            else if (slack < (-0.5).dp) {
                val floor = if (tight < 2) wanted else least
                if (high > floor) high = maxOf(floor, high + slack) else if (tight < 2) tight++
            }
        }
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 8.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Column(Modifier.fillMaxWidth().onSizeChanged { above = it.height }, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            // The phone's clock, as the system has it now.
            val system = Instant.ofEpochMilli(now).atZone(systemZone)
            Card(SkRole.SETTIME_CLOCK_FRAME) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.Bottom) {
                    val big = if (wide) (if (tight >= 2) 50 else 64) else (if (tight >= 2) 36 else 44)
                    Text("%02d:%02d".format(system.hour, system.minute), color = SkUi.color(SkRole.SETTIME_CLOCK), fontSize = big.sp, fontFamily = clockFamily(), fontWeight = FontWeight.Bold, maxLines = 1)
                    Text(":%02d".format(system.second), color = SkUi.color(SkRole.SETTIME_SECONDS), fontSize = (big / 2).sp, fontFamily = clockFamily(), fontWeight = FontWeight.Bold, maxLines = 1,
                        modifier = Modifier.padding(bottom = (big / 9).dp))
                }
                val dateText = DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(locale).format(system)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    Text("$dateText · ", color = SkUi.color(SkRole.SETTIME_CLOCK), fontSize = SkUi.size(SkSize.NOTE_SIZE).sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                    Text(zoneName(systemZone.id) + " " + shiroikuma.jikan.ui.world.utcOffset(system.offset.totalSeconds), color = SkUi.color(SkRole.SETTIME_ZONE), fontSize = SkUi.size(SkSize.NOTE_SIZE).sp, maxLines = 1)
                    // Drawn tighter, the wide page says on this line that nothing is changed.
                    if (tight >= 1 && wide && !changed) Text(" · " + stringResource(R.string.settime_now_has), color = SkUi.color(SkRole.TEXT_NOTE), fontSize = SkUi.size(SkSize.NOTE_SIZE).sp, maxLines = 1)
                }
                if (tight >= 1 && !changed) Unit
                else if (changed) {
                    val will = LocalDateTime.of(shownDate, shownTime)
                    val text = DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.MEDIUM).withLocale(locale).format(will) + " · " + zoneName(shownZone.id)
                    Text(stringResource(R.string.settime_will_set, text), color = SkUi.color(SkRole.SETTIME_CHANGED), fontSize = SkUi.size(SkSize.NOTE_SIZE).sp, fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 2.dp))
                } else Text(stringResource(R.string.settime_now_has), color = SkUi.color(SkRole.TEXT_NOTE), fontSize = SkUi.size(SkSize.NOTE_SIZE).sp, textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(top = 2.dp))
            }

            // Faded until something is chosen; then "Set" is the one action of the page.
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SkPill(stringResource(R.string.sk_cancel), if (wide) Modifier.weight(1f) else Modifier, icon = Icons.Rounded.Close, destructive = true, enabled = changed && !busy, centered = true) { zone = null; date = null; time = null }
                SkPill(stringResource(R.string.settime_set_all), Modifier.weight(if (wide) 2.2f else 1f), main = true, icon = Icons.Rounded.Check, iconTint = SkUi.color(SkRole.ICON_CALL), enabled = changed && !busy, centered = true) { set() }
            }
            if (access != SystemClock.Access.READY) Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.WarningAmber, null, tint = SkUi.color(SkRole.SETTIME_OFF), modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(when (access) { SystemClock.Access.MISSING -> missing; SystemClock.Access.STOPPED -> stopped; else -> stringResource(R.string.settime_shizuku_unasked) },
                    color = SkUi.color(SkRole.TEXT_NOTE), fontSize = SkUi.size(SkSize.NOTE_SIZE).sp, modifier = Modifier.weight(1f))
                if (access == SystemClock.Access.UNASKED) SkPill(stringResource(R.string.settime_shizuku_allow), textSize = SkUi.size(SkSize.NOTE_SIZE).sp) { SystemClock.ask { if (!it) SkToast.show(refused, long = true) } }
                else if (access == SystemClock.Access.STOPPED) SkPill(stringResource(R.string.settime_shizuku_open), opens = true, textSize = SkUi.size(SkSize.NOTE_SIZE).sp) {
                    SystemClock.manager(context)?.let { context.packageManager.getLaunchIntentForPackage(it) }?.let { runCatching { context.startActivity(it) } }
                }
            }

            // The internet clock: a gauge of how far the phone is off, the figures of the measurement, and the button that puts it right.
            Card(SkRole.SETTIME_NET) {
                val r = reading
                val tone = SkUi.color(when { r == null -> SkRole.SETTIME_BESIDE; abs(r.offset) < 500 -> SkRole.SETTIME_EXACT; abs(r.offset) < 5000 -> SkRole.SETTIME_OFF; else -> SkRole.SETTIME_FAR })
                val last = AppState.string(LAST_SYNC).toLongOrNull()
                // The gauge, the figures and the button share one height; the gauge is as large as that height lets it be.
                val large = wide && high >= 174.dp
                // On the narrow page the button is as wide as the dial of the gauge, where the card has the room for both.
                val dial = 76.dp
                val button = if (wide) (high - 10.dp).coerceIn(96.dp, 176.dp) else minOf(dial * 2, this@BoxWithConstraints.maxWidth - 36.dp - (dial * 2 + GAUGE_SIDES) - 12.dp).coerceAtLeast(96.dp)
                val gauge: @Composable () -> Unit = {
                    Gauge(
                        if (wide) null else dial, large, r?.let { gaugeTurn(it.offset) }, tone,
                        when { measuring && r == null -> "…"; r == null -> "—"; else -> offText(r.offset, secondsText, millisText) },
                        stringResource(when { r == null && !answered -> R.string.settime_no_answer; r == null -> R.string.settime_measuring; abs(r.offset) < 500 -> R.string.settime_exact; r.offset > 0 -> R.string.settime_behind; else -> R.string.settime_ahead }),
                        stringResource(R.string.settime_behind), stringResource(R.string.settime_ahead), enabled = !measuring && !busy,
                    ) { measure() }
                }
                val sync: @Composable () -> Unit = {
                    Circle(button, SkUi.color(SkRole.SETTIME_SYNC), enabled = !busy, onClick = { synchronise() }) {
                        Icon(Icons.Rounded.Sync, null, tint = SkUi.color(SkRole.SETTIME_SYNC), modifier = Modifier.size(button / 3))
                        Text(stringResource(R.string.settime_sync), color = SkUi.color(SkRole.PILL_TEXT), fontSize = (if (button >= 150.dp) 20 else if (button >= 110.dp) 14 else 12).sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }
                val figures = listOf(
                    Triple(R.string.settime_fig_accuracy, r?.let { "±" + it.spread.roundToInt().coerceAtLeast(1) + " ms" } ?: "—", SkRole.SETTIME_NET),
                    Triple(R.string.settime_fig_servers, r?.servers?.toString() ?: "—", SkRole.SETTIME_ZONE),
                    Triple(R.string.settime_fig_last, last?.let { DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT).withLocale(locale).format(Instant.ofEpochMilli(it).atZone(systemZone)) } ?: "—", SkRole.SETTIME_DATE),
                    Triple(R.string.settime_fig_last_off, AppState.string(LAST_OFF).toLongOrNull()?.takeIf { last != null }?.let { offText(it.toDouble(), secondsText, millisText) } ?: "—", SkRole.ICON_BLOCK),
                )
                if (wide) Row(Modifier.fillMaxWidth().height(high), verticalAlignment = Alignment.CenterVertically) {
                    gauge()
                    Rule()
                    Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Head(Icons.Rounded.Hub, stringResource(R.string.settime_net), SkRole.SETTIME_NET)
                        figures.chunked(2).forEach { pair ->
                            Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                // The left figures are the long ones; the right ones give their width to the gauge and the button.
                                pair.forEachIndexed { i, it -> Figure(stringResource(it.first), it.second, it.third, large, Modifier.weight(if (i == 0) 1.55f else 1f).fillMaxHeight()) }
                            }
                        }
                    }
                    Rule()
                    sync()
                } else {
                    Head(Icons.Rounded.Hub, stringResource(R.string.settime_net), SkRole.SETTIME_NET)
                    // Side by side, with the same room left, between and right of them.
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) { gauge(); sync() }
                    figures.chunked(2).forEach { pair ->
                        Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            pair.forEachIndexed { i, it -> Figure(stringResource(it.first), it.second, it.third, false, Modifier.weight(if (i == 0) 1.55f else 1f)) }
                        }
                    }
                }
            }

            // The zone: a belt of the offsets in use, and under it the cities of the chosen one.
            Card(SkRole.SETTIME_ZONE) {
                Head(Icons.Rounded.Public, stringResource(R.string.settime_zone_title), SkRole.SETTIME_ZONE)
                val offset = live.offset.totalSeconds
                val b = belt
                val offsets = (b?.offsets ?: emptyList()).let { if (offset in it) it else (it + offset).sorted() }
                val candidates = remember(b, offset, shownZone.id, clocks, locale) {
                    val at = Instant.ofEpochMilli(now)
                    val own = listOf(Candidate(zoneName(shownZone.id), shownZone.id))
                    val mine = clocks.filter { it.zoneId.rules.getOffset(at).totalSeconds == offset }.map { Candidate(it.nameIn(locale.language), it.zone) }
                    val large = b?.cities?.get(offset).orEmpty().map { Candidate(it.nameIn(locale.language), it.zone) }
                    (own + mine + large).distinctBy { it.zone }.take(8)
                }
                val scroll = rememberScrollState()
                val cell = if (wide) 50.dp else 44.dp
                val cellPx = with(LocalDensity.current) { (cell + 3.dp).toPx() }
                val chosen = offsets.indexOf(offset)
                LaunchedEffect(chosen, offsets.size, scroll.viewportSize) {
                    if (chosen >= 0 && scroll.viewportSize > 0) scroll.animateScrollTo((chosen * cellPx + cellPx / 2 - scroll.viewportSize / 2).roundToInt().coerceAtLeast(0))
                }
                val tones = listOf(SkRole.ICON_MESSAGE, SkRole.ICON_CONTACT, SkRole.ICON_CALL, SkRole.ICON_SHARE, SkRole.ICON_BLOCK)
                Row(Modifier.fillMaxWidth().height(if (tight >= 2) 62.dp else 72.dp).horizontalScroll(scroll), horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
                    offsets.forEachIndexed { i, seconds ->
                        val on = seconds == offset
                        val shape = RoundedCornerShape(8.dp)
                        val there = Instant.ofEpochMilli(now).atOffset(java.time.ZoneOffset.ofTotalSeconds(seconds))
                        Column(
                            Modifier.width(cell).height(if (tight >= 2) (if (on) 60.dp else 48.dp) else (if (on) 70.dp else 56.dp)).clip(shape)
                                .border(if (on) SkUi.dp(SkSize.PILL_MAIN) else SkUi.dp(SkSize.PILL_REGULAR), SkUi.color(tones[i % tones.size]), shape)
                                .clickable {
                                    val pick = clocks.firstOrNull { it.zoneId.rules.getOffset(Instant.ofEpochMilli(now)).totalSeconds == seconds }?.zone ?: b?.cities?.get(seconds)?.firstOrNull()?.zone
                                    if (pick != null) zone = pick.takeIf { it != systemZone.id }
                                },
                            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
                        ) {
                            val ink = SkUi.color(if (on) SkRole.SETTIME_VALUE else SkRole.SETTIME_BESIDE)
                            Text(beltOffset(seconds), color = ink, fontSize = 12.sp, fontWeight = if (on) FontWeight.Bold else FontWeight.Normal, maxLines = 1)
                            Text("%02d:%02d".format(there.hour, there.minute), color = ink, fontSize = 10.sp, fontWeight = if (on) FontWeight.Bold else FontWeight.Normal, maxLines = 1)
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    candidates.forEach { c -> Chip(c.label, SkRole.SETTIME_ZONE, on = c.zone == shownZone.id) { zone = c.zone.takeIf { it != systemZone.id } } }
                    Chip(stringResource(R.string.settime_here), SkRole.ICON_CALL, icon = Icons.Rounded.MyLocation) { here() }
                    Chip(stringResource(R.string.settime_search), SkRole.PILL_FRAME, icon = Icons.Rounded.Search) { search = true }
                }
            }

          }
            // Date and time: wheels of three rows, running with the clock until one is touched.
            val rows = 3
            val line = if (wide) 30.dp else 27.dp
            Row(Modifier.fillMaxWidth().onSizeChanged { below = it.height }, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                val liveDate = live.toLocalDate()
                val liveTime = live.toLocalTime()
                Card(SkRole.SETTIME_DATE, Modifier.weight(1f)) {
                    Head(Icons.Rounded.CalendarMonth, stringResource(R.string.settime_date), SkRole.SETTIME_DATE, shownDate.dayOfWeek.getDisplayName(TextStyle.SHORT, locale))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(if (wide) 6.dp else 2.dp)) {
                        val tone = SkUi.color(SkRole.SETTIME_DATE)
                        fun put(d: LocalDate) { date = d }
                        Wheel(YEARS, shownDate.year - FIRST_YEAR, false, rows, line, tone, shownDate.year != liveDate.year, stringResource(R.string.settime_year), wide, 1.35f, { (FIRST_YEAR + it).toString() }) {
                            put(YearMonth.of(FIRST_YEAR + it, shownDate.monthValue).let { m -> m.atDay(minOf(shownDate.dayOfMonth, m.lengthOfMonth())) })
                        }
                        Wheel(12, shownDate.monthValue - 1, true, rows, line, tone, shownDate.monthValue != liveDate.monthValue, stringResource(R.string.settime_month), wide, 1f,
                            { if (locale.language == "ja") "${it + 1}月" else java.time.Month.of(it + 1).getDisplayName(TextStyle.SHORT, locale).trimEnd('.') }) {
                            put(YearMonth.of(shownDate.year, it + 1).let { m -> m.atDay(minOf(shownDate.dayOfMonth, m.lengthOfMonth())) })
                        }
                        Wheel(shownDate.lengthOfMonth(), shownDate.dayOfMonth - 1, true, rows, line, tone, shownDate.dayOfMonth != liveDate.dayOfMonth, stringResource(R.string.settime_day), wide, 1f, { (it + 1).toString() }) {
                            put(shownDate.withDayOfMonth(it + 1))
                        }
                    }
                }
                Card(SkRole.SETTIME_TIME, Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.weight(1f)) { Head(Icons.Rounded.Schedule, stringResource(R.string.settime_time), SkRole.SETTIME_TIME) }
                        Chip(stringResource(R.string.settime_now), SkRole.SETTIME_TIME, enabled = time != null || date != null) { time = null; date = null }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(if (wide) 6.dp else 2.dp)) {
                        val tone = SkUi.color(SkRole.SETTIME_TIME)
                        val two: (Int) -> String = { "%02d".format(it) }
                        Wheel(24, shownTime.hour, true, rows, line, tone, time != null && shownTime.hour != liveTime.hour, stringResource(R.string.settime_hour), wide, 1f, two) { time = shownTime.withHour(it) }
                        Wheel(60, shownTime.minute, true, rows, line, tone, time != null && shownTime.minute != liveTime.minute, stringResource(R.string.settime_minute), wide, 1f, two) { time = shownTime.withMinute(it) }
                        Wheel(60, shownTime.second, true, rows, line, tone, time != null, stringResource(R.string.settime_second), wide, 1f, two) { time = shownTime.withSecond(it) }
                    }
                }
            }
        }
    }

    if (search) SkDialog(
        onDismiss = { search = false }, title = stringResource(R.string.settime_zone_title), icon = Icons.Rounded.Public, iconTint = SkUi.color(SkRole.SETTIME_ZONE), wide = true,
        buttons = { SkPill(stringResource(R.string.sk_cancel), onClick = { search = false }) },
    ) {
        CityPicker(height = 320.dp) { zone = it.zone.takeIf { z -> z != systemZone.id }; search = false }
    }
}

private const val FIRST_YEAR = 2000
private const val YEARS = 100

/** What the gauge needs beside its radius: in height the room over the arc and the names of its ends, in width the room at both sides. */
private val GAUGE_OVER = 34.dp
private val GAUGE_SIDES = 44.dp

/** The offsets from UTC that cities have at [at], and for each the largest cities, one per zone. The list is in the order of size. */
private fun belt(cities: List<City>, at: Instant): Belt {
    val offsetOf = HashMap<String, Int?>()
    val byOffset = HashMap<Int, MutableList<City>>()
    val seen = HashSet<String>()
    for (c in cities) {
        if (!seen.add(c.zone)) continue
        val offset = offsetOf.getOrPut(c.zone) { runCatching { ZoneId.of(c.zone).rules.getOffset(at).totalSeconds }.getOrNull() } ?: continue
        byOffset.getOrPut(offset) { ArrayList() }.let { if (it.size < 8) it.add(c) }
    }
    return Belt(byOffset.keys.sorted(), byOffset)
}

/** A framed block of the page in the colour of what it sets. */
@Composable
private fun Card(role: SkRole, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Column(modifier.clip(shape).border(SkUi.dp(SkSize.PILL_REGULAR), SkUi.color(role), shape).padding(horizontal = 10.dp, vertical = 7.dp), content = content)
}

/** The heading of a block: its icon and name in its colour, and a note at the right. */
@Composable
private fun Head(icon: ImageVector, title: String, role: SkRole, note: String? = null) {
    Row(Modifier.fillMaxWidth().padding(bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = SkUi.color(role), modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(6.dp))
        Text(title, color = SkUi.color(role), fontSize = SkUi.size(SkSize.NOTE_SIZE).sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        if (note != null) Text(note, color = SkUi.color(SkRole.TEXT_NOTE), fontSize = SkUi.size(SkSize.NOTE_SIZE).sp, maxLines = 1)
    }
}

/** The line that sets the parts of a block apart. */
@Composable
private fun Rule() = Box(Modifier.padding(horizontal = 12.dp).fillMaxHeight().width(1.dp).background(SkUi.color(SkRole.SETTIME_NET).copy(alpha = 0.5f)))

/** One figure of the measurement in its own frame: what it is, and its value. */
@Composable
private fun Figure(label: String, value: String, role: SkRole, large: Boolean, modifier: Modifier) {
    val shape = RoundedCornerShape(10.dp)
    Column(modifier.clip(shape).border(SkUi.dp(SkSize.PILL_REGULAR), SkUi.color(role), shape).padding(horizontal = 9.dp, vertical = 4.dp), verticalArrangement = Arrangement.Center) {
        // The lines stand close: the frame is no higher than its two lines need.
        Text(label, color = SkUi.color(SkRole.TEXT_NOTE), fontSize = (if (large) 12 else 10).sp, lineHeight = 1.2.em, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(value, color = SkUi.color(SkRole.SETTIME_VALUE), fontSize = (if (large) 19 else 14).sp, lineHeight = 1.2.em, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/**
 * The gauge of the difference: a half circle with a hand, green where the phone is exact, then the
 * colour of "off", then of "far off" towards both ends; left is behind, right ahead. [turn] is where
 * the hand stands, −1 … +1, or null while nothing is measured. Under it the difference in figures.
 * A tap measures again.
 */
@Composable
private fun Gauge(radius: Dp?, large: Boolean, turn: Float?, tone: Color, value: String, caption: String, behind: String, ahead: String, enabled: Boolean, onClick: () -> Unit) {
    val exact = SkUi.color(SkRole.SETTIME_EXACT)
    val off = SkUi.color(SkRole.SETTIME_OFF)
    val far = SkUi.color(SkRole.SETTIME_FAR)
    val hand = SkUi.color(SkRole.SETTIME_CLOCK)
    val ink = SkUi.color(SkRole.TEXT_NOTE)
    val measurer = rememberTextMeasurer()
    Column((if (radius == null) Modifier.fillMaxHeight() else Modifier).alpha(if (enabled) 1f else SK_DISABLED).clip(RoundedCornerShape(14.dp)).clickable(enabled = enabled, onClick = onClick), horizontalAlignment = Alignment.CenterHorizontally) {
        // With a radius the dial has that size. Without one it has the height the two lines of text leave, and is as wide as a half circle of that height.
        Canvas(if (radius != null) Modifier.size(radius * 2 + GAUGE_SIDES, radius + GAUGE_OVER) else Modifier.weight(1f).layout { measurable, constraints ->
            val h = constraints.maxHeight
            val w = minOf(constraints.maxWidth, (h - GAUGE_OVER.roundToPx()) * 2 + GAUGE_SIDES.roundToPx()).coerceAtLeast(0)
            val placed = measurable.measure(Constraints.fixed(w, h))
            layout(w, h) { placed.place(0, 0) }
        }) {
            val r = minOf(size.height - GAUGE_OVER.toPx(), (size.width - GAUGE_SIDES.toPx()) / 2).coerceAtLeast(1f)
            val scale = r >= 70.dp.toPx()
            val band = r * 0.09f
            val hub = Offset(size.width / 2, size.height - GAUGE_OVER.toPx() + band / 2 + 2.dp.toPx())
            val gap = 1.6f
            // From the middle outwards on each side: exact up to half a second, off up to five, far off beyond.
            val e = gaugeTurn(-500.0) * 90
            val o = gaugeTurn(-5000.0) * 90
            fun arc(from: Float, to: Float, color: Color) = drawArc(color, 270f + from, to - from, false, Offset(hub.x - r, hub.y - r), androidx.compose.ui.geometry.Size(r * 2, r * 2), style = Stroke(band))
            arc(-90f, -o - gap, far); arc(-o + gap, -e - gap, off); arc(-e + gap, e - gap, exact); arc(e + gap, o - gap, off); arc(o + gap, 90f, far)
            fun at(part: Float, reach: Float) = Math.toRadians(part * 90.0).let { Offset(hub.x + (sin(it) * reach).toFloat(), hub.y - (cos(it) * reach).toFloat()) }
            val small = androidx.compose.ui.text.TextStyle(color = ink, fontSize = (r * 0.115f).toSp())
            val numbers = androidx.compose.ui.graphics.Path()
            listOf(-10000.0 to "+10 s", -1000.0 to "+1 s", -100.0 to "+0.1", 0.0 to "0", 100.0 to "−0.1", 1000.0 to "−1 s", 10000.0 to "−10 s").forEach { (ms, text) ->
                val part = gaugeTurn(ms)
                drawLine(ink, at(part, r - band * 1.3f), at(part, r - band * 2.1f), 1.5.dp.toPx())
                // The scale is written only where the gauge is large enough to read it.
                if (scale) {
                    val laid = measurer.measure(text, small)
                    val middle = at(part, r - band * 3.6f)
                    val corner = Offset(middle.x - laid.size.width / 2f, middle.y - laid.size.height / 2f + (if (abs(part) > 0.99f) -laid.size.height * 0.45f else 0f))
                    drawText(laid, topLeft = corner)
                    // What the number covers, a little wider than its figures and no higher than they are.
                    numbers.addRect(androidx.compose.ui.geometry.Rect(corner.x - 1.5.dp.toPx(), corner.y + laid.size.height * 0.12f, corner.x + laid.size.width + 1.5.dp.toPx(), corner.y + laid.size.height * 0.88f))
                }
            }
            // The hand is whole, except where it would cross a number of the scale: there it stops close before the number and goes on close behind it.
            if (turn != null) clipPath(numbers, ClipOp.Difference) { drawLine(hand, hub, at(turn, r - band * 1.6f), 3.dp.toPx(), StrokeCap.Round) }
            drawCircle(if (turn != null) hand else ink, 5.dp.toPx(), hub)
            val ends = androidx.compose.ui.text.TextStyle(color = ink, fontSize = (if (large) 12 else 10).sp)
            listOf(-1f to behind, 1f to ahead).forEach { (side, text) ->
                val laid = measurer.measure(text, ends)
                drawText(laid, topLeft = Offset((hub.x + side * r - laid.size.width / 2f).coerceIn(0f, size.width - laid.size.width), hub.y + 6.dp.toPx()))
            }
        }
        // Under a dial of its own size the two stand on one line, so that the block is no higher than it must be.
        if (radius != null) Row(verticalAlignment = Alignment.CenterVertically) {
            Text(value, color = tone, fontSize = 16.sp, lineHeight = 1.2.em, fontWeight = FontWeight.Bold, maxLines = 1)
            Text(" · $caption", color = SkUi.color(SkRole.TEXT_NOTE), fontSize = 11.sp, lineHeight = 1.2.em, maxLines = 1)
        } else {
            Text(value, color = tone, fontSize = (if (large) 22 else 16).sp, lineHeight = 1.2.em, fontWeight = FontWeight.Bold, maxLines = 1)
            Text(caption, color = SkUi.color(SkRole.TEXT_NOTE), fontSize = (if (large) 12 else 10).sp, lineHeight = 1.2.em, maxLines = 1)
        }
    }
}

/** A round button: an outlined circle, never filled. */
@Composable
private fun Circle(size: Dp, color: Color, enabled: Boolean, onClick: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.size(size).alpha(if (enabled) 1f else SK_DISABLED).clip(CircleShape).border(SkUi.dp(SkSize.PILL_MAIN), color, CircleShape).clickable(enabled = enabled, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center, content = content,
    )
}

/** A choice under the belt: thin while it is one of several, thick and bold once chosen. */
@Composable
private fun Chip(label: String, role: SkRole, on: Boolean = false, icon: ImageVector? = null, enabled: Boolean = true, onClick: () -> Unit) {
    val shape = skPillShape()
    Row(
        Modifier.alpha(if (enabled) 1f else SK_DISABLED).clip(shape).border(SkUi.dp(if (on) SkSize.PILL_MAIN else SkSize.PILL_REGULAR), SkUi.color(role), shape)
            .clickable(enabled = enabled, onClick = onClick).padding(horizontal = 11.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) { Icon(icon, null, tint = SkUi.color(role), modifier = Modifier.size(16.dp)); Spacer(Modifier.width(5.dp)) }
        Text(label, color = SkUi.color(SkRole.PILL_TEXT), fontSize = SkUi.size(SkSize.NOTE_SIZE).sp, fontWeight = if (on) FontWeight.Bold else FontWeight.Normal, maxLines = 1)
    }
}

/**
 * One wheel: the chosen value between two lines, its neighbours dim above and below. It is turned
 * by dragging, runs on after a flick, and steps by one on a tap above or below the middle.
 * A [cyclic] wheel goes round; [changed] writes the chosen value in the colour of what is not yet set.
 */
@Composable
private fun RowScope.Wheel(
    count: Int, index: Int, cyclic: Boolean, rows: Int, line: Dp, color: Color, changed: Boolean, unit: String, wide: Boolean, share: Float,
    label: (Int) -> String, onIndex: (Int) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val pos = remember { Animatable(index.toFloat()) }
    var dragging by remember { mutableStateOf(false) }
    val current by rememberUpdatedState(index)
    val report by rememberUpdatedState(onIndex)
    val n by rememberUpdatedState(count)
    fun at(p: Float): Int = if (cyclic) Math.floorMod(p.roundToInt(), n) else p.roundToInt().coerceIn(0, n - 1)
    fun tell() { val i = at(pos.value); if (i != current) report(i) }
    // A wheel that does not go round stops at its ends, also when it was flicked.
    LaunchedEffect(cyclic, count) { if (cyclic) pos.updateBounds(null, null) else pos.updateBounds(0f, count - 1f) }
    // The clock, "Now" or a shorter month moved the value: the wheel follows, unless a finger holds it.
    LaunchedEffect(index, count) { if (!dragging && !pos.isRunning && at(pos.value) != index) pos.snapTo(index.toFloat()) }
    val linePx = with(LocalDensity.current) { line.toPx() }
    val middle = if (wide) 26 else 20
    val lineColor = if (changed) SkUi.color(SkRole.SETTIME_CHANGED) else color
    val beside = if (wide) 17 else 14
    Column(Modifier.weight(share), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.fillMaxWidth().height(line * rows).clipToBounds()
                .drawBehind {
                    val y = size.height / 2
                    val w = 2.dp.toPx()
                    listOf(y - linePx * 0.62f, y + linePx * 0.62f).forEach { drawLine(lineColor, Offset(0f, it), Offset(this.size.width, it), w) }
                }
                .pointerInput(cyclic) {
                    val tracker = VelocityTracker()
                    detectVerticalDragGestures(
                        onDragStart = { dragging = true; tracker.resetTracking(); scope.launch { pos.stop() } },
                        onDragCancel = { dragging = false; scope.launch { pos.animateTo(pos.value.roundToInt().toFloat()); tell() } },
                        onDragEnd = {
                            dragging = false
                            val speed = -tracker.calculateVelocity().y / linePx
                            scope.launch {
                                if (abs(speed) > 2f) pos.animateDecay(speed, exponentialDecay(frictionMultiplier = 1.6f)) { tell() }
                                pos.animateTo(pos.value.roundToInt().toFloat())
                                tell()
                            }
                        },
                    ) { change, dy ->
                        tracker.addPosition(change.uptimeMillis, change.position)
                        val to = (pos.value - dy / linePx).let { if (cyclic) it else it.coerceIn(0f, n - 1f) }
                        scope.launch { pos.snapTo(to); tell() }
                    }
                }
                .pointerInput(cyclic) {
                    detectTapGestures { where ->
                        val step = if (where.y < this.size.height / 2 - linePx * 0.62f) -1 else if (where.y > this.size.height / 2 + linePx * 0.62f) 1 else 0
                        if (step != 0) scope.launch {
                            val to = (pos.value.roundToInt() + step).let { if (cyclic) it else it.coerceIn(0, n - 1) }
                            pos.animateTo(to.toFloat()); tell()
                        }
                    }
                },
        ) {
            val base = pos.value.roundToInt()
            val part = pos.value - base
            for (k in -(rows / 2 + 1)..(rows / 2 + 1)) {
                val i = base + k
                if (!cyclic && i !in 0 until count) continue
                val distance = abs(k - part)
                val isMiddle = distance < 0.5f
                Text(
                    label(Math.floorMod(i, count)),
                    color = SkUi.color(if (isMiddle) (if (changed) SkRole.SETTIME_CHANGED else SkRole.SETTIME_VALUE) else SkRole.SETTIME_BESIDE),
                    fontSize = (if (isMiddle) middle else beside).sp, fontWeight = if (isMiddle) FontWeight.Bold else FontWeight.Normal, maxLines = 1, softWrap = false,
                    modifier = Modifier.align(Alignment.Center).offset { IntOffset(0, ((k - part) * linePx * (if (rows > 3) 1f else 1.08f)).roundToInt()) }
                        .alpha((1.25f - distance * 0.3f).coerceIn(0.35f, 1f)),
                )
            }
        }
        Text(unit, color = color, fontSize = (if (wide) 11 else 10).sp, maxLines = 1)
    }
}
