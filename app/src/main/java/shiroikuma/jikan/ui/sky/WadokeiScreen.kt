package shiroikuma.jikan.ui.sky

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.drawscope.clipPath
import shiroikuma.jikan.ui.koyomi.JitenDialog
import shiroikuma.jikan.ui.koyomi.JitenList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.Instant
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import shiroikuma.jikan.R
import shiroikuma.jikan.jtext.JapaneseText
import shiroikuma.jikan.koyomi.Futeiji
import shiroikuma.jikan.sk.RowNote
import shiroikuma.jikan.sk.SkRole
import shiroikuma.jikan.sk.SkSize
import shiroikuma.jikan.sk.SkUi
import shiroikuma.jikan.sk.ToggleRow
import shiroikuma.jikan.sk.ValueRow
import shiroikuma.jikan.ui.AppState
import shiroikuma.jikan.ui.headingFamily
import shiroikuma.jikan.ui.rememberSecondTick

internal const val BELL_IS_START = "wadokei_bell_start"

private fun hm(millis: Long, clock: shiroikuma.jikan.ui.world.Clock): String = Instant.ofEpochMilli(millis).atZone(clock.zoneId).let { "%02d:%02d".format(it.hour, it.minute) }

internal fun span(millis: Double): String = (millis / 60_000).toLong().let { "%d:%02d".format(it / 60, it % 60) }

/**
 * 和時計: the day as the Edo period divided it. The dial is a day of 24 hours with midnight at the
 * bottom and noon at the top; its twelve parts — six of the day, six of the night — are as long
 * as they are today at the chosen place, each with its bell and its zodiac hour, and one hand
 * goes round once a day.
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun WadokeiScreen() {
    val now by rememberSecondTick()
    val clock = Place.current()
    val minute = now / 60_000
    val bellStart = AppState.bool(BELL_IS_START, false)
    val half = remember(minute / 5, clock.id) { halfDay(now, clock) }
    // The other half of the dial: the half day before this one and the one after it are as long as each other within a minute or two.
    val other = remember(half.start, half.end, clock.id) { halfDay(half.end + 60_000, clock) }
    val moment = Futeiji.at(now, half.start, half.end, half.night, bellStart)
    val family = headingFamily()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) { PlacePill() }
        var tapped by remember { mutableStateOf<Int?>(null) }
        tapped?.let { sign -> JitenDialog(JitenList.SIGNS, setOf(sign)) { tapped = null } }
        WadokeiDial(clock, now, half, other, bellStart, Modifier.fillMaxWidth().widthIn(max = 520.dp).aspectRatio(1f).padding(8.dp)) { tapped = it }
        val size = SkUi.size(SkSize.HEADING_SIZE)
// The zodiac hour with its quarter is the name of the moment; the bell stands under it. A tap opens the list of the twelve hours, a long touch copies.
        var jiten by remember { mutableStateOf<Set<Int>?>(null) }
        jiten?.let { current -> JitenDialog(JitenList.SIGNS, current) { jiten = null } }
        val copy = shiroikuma.jikan.sk.rememberCopy()
        val hour = moment.signName + "の刻 " + JapaneseText.numeral(moment.quarter) + "つ"
        Text(hour, color = SkUi.color(SkRole.WADOKEI_TEXT), fontSize = (size * 2.2f).sp, fontWeight = FontWeight.Bold, fontFamily = family, textAlign = TextAlign.Center,
            modifier = Modifier.combinedClickable(onLongClick = { copy(hour) }) { jiten = setOf(moment.sign) }.padding(horizontal = 16.dp))
        Text(moment.bellName + "  ›", color = SkUi.color(SkRole.WADOKEI_SUB), fontSize = (size * 1.3f).sp, fontFamily = family, textAlign = TextAlign.Center,
            modifier = Modifier.combinedClickable(onLongClick = { copy(moment.bellName) }) { jiten = setOf(moment.sign) }.padding(horizontal = 16.dp).padding(bottom = 8.dp))
        val next = half.start + (moment.unitMillis * (moment.unit + 1)).toLong()
        val nextNight = if (moment.unit == 5) !half.night else half.night
        ValueRow(stringResource(R.string.wadokei_next_bell), Futeiji.bellName(nextNight, (moment.unit + 1) % 6) + "  " + hm(next, clock), icon = Icons.Rounded.Notifications, tint = SkRole.ICON_BLOCK)
        val dayHalf = if (half.night) other else half
        val nightHalf = if (half.night) half else other
        ValueRow(stringResource(R.string.wadokei_dawn), hm(dayHalf.start, clock), icon = Icons.Rounded.WbTwilight, tint = SkRole.ICON_SHARE)
        ValueRow(stringResource(R.string.wadokei_dusk), hm(dayHalf.end, clock), icon = Icons.Rounded.NightsStay, tint = SkRole.ICON_MESSAGE)
        ValueRow(stringResource(R.string.wadokei_day_unit), span((dayHalf.end - dayHalf.start) / 6.0), icon = Icons.Rounded.WbSunny)
        ValueRow(stringResource(R.string.wadokei_night_unit), span((nightHalf.end - nightHalf.start) / 6.0), icon = Icons.Rounded.Straighten, tint = SkRole.ICON_MESSAGE)
        if (half.fixed) RowNote(stringResource(R.string.wadokei_fixed), warn = true)
    }
}

/** The one choice of the 和時計, on the UI page. */
@Composable
fun WadokeiSettings() {
    ToggleRow(stringResource(R.string.wadokei_bell_start), AppState.bool(BELL_IS_START, false), description = stringResource(R.string.wadokei_bell_start_note), level = 2, icon = Icons.Rounded.Notifications) { AppState.set(BELL_IS_START, it) }
}

/** The dial: the two halves of the day as they are today at [clock], with bells, zodiac hours, the clock's own hours and the hand. */
@Composable
internal fun WadokeiDial(clock: shiroikuma.jikan.ui.world.Clock, now: Long, half: HalfDay, other: HalfDay, bellStart: Boolean, modifier: Modifier, onSign: ((Int) -> Unit)? = null) {
    val measurer = rememberTextMeasurer()
    val family = headingFamily()
    val day = SkUi.color(SkRole.WADOKEI_DAY); val night = SkUi.color(SkRole.WADOKEI_NIGHT); val line = SkUi.color(SkRole.WADOKEI_LINE)
    val hand = SkUi.color(SkRole.WADOKEI_HAND); val now24 = SkUi.color(SkRole.WADOKEI_NOW)
    // A tap on the dial names the zodiac hour that holds the tapped time of day.
    val taps = if (onSign == null) Modifier else Modifier.pointerInput(half.start, other.start, bellStart) {
        detectTapGestures { p ->
            val deg = Math.toDegrees(kotlin.math.atan2((p.y - size.height / 2).toDouble(), (p.x - size.width / 2).toDouble()))
            val second = ((((deg - 90) % 360) + 360) % 360 / 360 * 86_400).toLong()
            val midnight = Instant.ofEpochMilli(now).atZone(clock.zoneId).toLocalDate().atStartOfDay(clock.zoneId).toInstant().toEpochMilli()
            for (h in listOf(half, other)) for (shift in -1..1) {
                val t = midnight + second * 1000 + shift * 86_400_000L
                if (t >= h.start && t < h.end) { onSign(Futeiji.at(t, h.start, h.end, h.night, bellStart).sign); return@detectTapGestures }
            }
        }
    }
    Canvas(modifier.then(taps)) {
        val r = min(size.width, size.height) / 2
        val c = Offset(size.width / 2, size.height / 2)
        val ring = r * 0.30f
        // Clock time to an angle: midnight at the bottom, noon at the top, clockwise.
        fun angle(millis: Long): Float {
            val local = Instant.ofEpochMilli(millis).atZone(clock.zoneId)
            return (local.toLocalTime().toSecondOfDay() / 86_400f) * 360f + 90f
        }
        fun point(deg: Float, radius: Float) = Offset(c.x + radius * cos(Math.toRadians(deg.toDouble())).toFloat(), c.y + radius * sin(Math.toRadians(deg.toDouble())).toFloat())
        fun wedge(h: HalfDay) = androidx.compose.ui.graphics.Path().apply {
            moveTo(c.x, c.y); arcTo(androidx.compose.ui.geometry.Rect(c.x - r, c.y - r, c.x + r, c.y + r), angle(h.start), ((h.end - h.start) / 86_400_000f) * 360f, false); close()
        }
        val dayWedge = wedge(if (half.night) other else half)
        val nightWedge = wedge(if (half.night) half else other)
        // A word is drawn over the day's ground in the night's colour and over the night's in the day's, so that one across dawn or dusk stays whole.
        fun words(layout: androidx.compose.ui.text.TextLayoutResult, topLeft: Offset) {
            clipPath(dayWedge) { drawText(layout, color = night, topLeft = topLeft) }
            clipPath(nightWedge) { drawText(layout, color = day, topLeft = topLeft) }
        }
        // The two grounds first, then lines and words, so that neither half paints over the other's words.
        listOf(half, other).forEach { h ->
            val sweep = ((h.end - h.start) / 86_400_000f) * 360f
            drawArc(if (h.night) night else day, angle(h.start), sweep, false, Offset(c.x - r + ring / 2, c.y - r + ring / 2), Size(2 * r - ring, 2 * r - ring), style = Stroke(ring))
        }
        listOf(half, other).forEach { h ->
            val bells = Futeiji.bells(h.start, h.end)
            val sweep = ((h.end - h.start) / 86_400_000f) * 360f
            bells.forEachIndexed { i, at ->
                val a = angle(at)
                drawLine(line, point(a, r - ring), point(a, r), if (i == 0) 4.dp.toPx() else 1.5.dp.toPx())
                val mid = a + sweep / 12
                val on = if (h.night) day else night
                val bell = measurer.measure(JapaneseText.numeral(Futeiji.BELLS[i]), TextStyle(color = on, fontSize = (r * 0.10f).toSp(), fontWeight = FontWeight.Bold, fontFamily = family))
                // The bell's number stands at its bell; the zodiac hour in the middle of its own span.
                val at1 = point(a + (if (bellStart) sweep / 12 else 0f), r - ring * 0.30f)
                words(bell, Offset(at1.x - bell.size.width / 2, at1.y - bell.size.height / 2))
                val sign = measurer.measure(Futeiji.SIGNS[Futeiji.bellSign(h.night, i)].toString(), TextStyle(color = on, fontSize = (r * 0.085f).toSp(), fontFamily = family))
                val at2 = point(if (bellStart) mid else a, r - ring * 0.72f)
                words(sign, Offset(at2.x - sign.size.width / 2, at2.y - sign.size.height / 2))
            }
        }
        drawCircle(line, r, c, style = Stroke(2.dp.toPx())); drawCircle(line, r - ring, c, style = Stroke(2.dp.toPx()))
        // The clock's own hours, small, inside the ring.
        for (hour in 0 until 24 step 3) {
            val a = hour / 24f * 360f + 90f
            val label = measurer.measure(hour.toString(), TextStyle(color = now24, fontSize = (r * 0.06f).toSp()))
            val p = point(a, r - ring - r * 0.07f)
            drawText(label, topLeft = Offset(p.x - label.size.width / 2, p.y - label.size.height / 2))
        }
        val a = angle(now)
        drawLine(hand, c, point(a, r - ring * 0.1f), 4.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
        drawCircle(hand, 7.dp.toPx(), c)
    }
}

/** The sample of the UI page: the dial, small, with the two lines under it. */
@Composable
fun WadokeiPreview() {
    val now by rememberSecondTick()
    val clock = Place.current()
    val bellStart = AppState.bool(BELL_IS_START, false)
    val half = remember(now / 300_000, clock.id) { halfDay(now, clock) }
    val other = remember(half.start, half.end, clock.id) { halfDay(half.end + 60_000, clock) }
    val moment = Futeiji.at(now, half.start, half.end, half.night, bellStart)
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        WadokeiDial(clock, now, half, other, bellStart, Modifier.padding(4.dp).size(190.dp))
        Column(Modifier.padding(start = 10.dp)) {
            Text(moment.bellName, color = SkUi.color(SkRole.WADOKEI_TEXT), fontSize = (SkUi.size(SkSize.HEADING_SIZE) * 1.5f).sp, fontWeight = FontWeight.Bold, fontFamily = headingFamily())
            Text(String.format(stringResource(R.string.wadokei_quarter), moment.signName, JapaneseText.numeral(moment.quarter)), color = SkUi.color(SkRole.WADOKEI_SUB), fontSize = SkUi.size(SkSize.HEADING_SIZE).sp, fontFamily = headingFamily())
        }
    }
}
