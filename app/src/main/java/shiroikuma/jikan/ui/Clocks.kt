package shiroikuma.jikan.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sqrt
import kotlin.math.max
import kotlin.math.abs
import kotlin.math.sin
import kotlinx.coroutines.delay
import shiroikuma.jikan.jtext.JapaneseText
import shiroikuma.jikan.sk.SkFont
import shiroikuma.jikan.sk.SkFonts
import shiroikuma.jikan.sk.SkRole
import shiroikuma.jikan.sk.SkSize
import shiroikuma.jikan.sk.SkUi

/** The time in milliseconds, renewed at the start of every second. */
@Composable
fun rememberSecondTick(): State<Long> {
    val now = remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            now.longValue = System.currentTimeMillis()
            delay(1000 - now.longValue % 1000 + 2)
        }
    }
    return now
}

/** The time in milliseconds, renewed with every frame: for what moves smoothly. */
@Composable
fun rememberFrameTick(): State<Long> {
    val now = remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) { while (true) withFrameMillis { now.longValue = System.currentTimeMillis() } }
    return now
}

internal fun zoned(millis: Long): ZonedDateTime = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault())

/** The language the app shows, as the configuration of the screen says it. */
@Composable
internal fun appLocale(): Locale = LocalConfiguration.current.locales[0]

internal fun dateLine(time: ZonedDateTime, locale: Locale): String =
    if (locale.language == "ja") JapaneseText.westernDate(time.toLocalDate())
    else DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(locale).format(time)

/** The hours and minutes of [time] in [format] (0: 24-hour digits, 1: 12-hour digits, 2: Japanese text). */
internal fun timeLine(time: ZonedDateTime, format: Int): String = when (format) {
    1 -> "%d:%02d".format(Locale.ROOT, ((time.hour + 11) % 12) + 1, time.minute)
    2 -> JapaneseText.clock(time.toLocalTime())
    else -> "%02d:%02d".format(Locale.ROOT, time.hour, time.minute)
}

/** What stands under the time: the half of the day for 12-hour digits, and the seconds when [seconds] is on. */
internal fun secondLine(time: ZonedDateTime, format: Int, seconds: Boolean, locale: Locale): String {
    val half = when {
        format != 1 -> ""
        locale.language == "ja" -> if (time.hour < 12) "午前" else "午後"
        else -> if (time.hour < 12) "AM" else "PM"
    }
    val s = if (seconds && format != 2) "%02d".format(Locale.ROOT, time.second) else ""
    return listOf(half, s).filter { it.isNotEmpty() }.joinToString(" ")
}

// ---------------------------------------------------------------- drawing lines of text to fit

/** One line to draw: every digit takes the width of the widest, so that a ticking clock stands still. */
internal class FitLine(val text: String, val style: TextStyle)

private const val BASE_SP = 100

internal fun fitStyle(family: FontFamily, weight: FontWeight? = null) = TextStyle(
    fontFamily = family, fontWeight = weight, fontSize = BASE_SP.sp, lineHeight = BASE_SP.sp,
    platformStyle = PlatformTextStyle(includeFontPadding = false),
    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
)

private fun digitCell(measurer: TextMeasurer, style: TextStyle): Float =
    ('0'..'9').maxOf { measurer.measure(it.toString(), style, softWrap = false).size.width }.toFloat()

/** The width and height of [line] at the base size. */
internal fun measureFit(measurer: TextMeasurer, line: FitLine): Size {
    if (line.text.isEmpty()) return Size.Zero
    val cell = if (line.text.any { it.isDigit() }) digitCell(measurer, line.style) else 0f
    var w = 0f
    var h = 0f
    line.text.forEach { c ->
        val layout = measurer.measure(c.toString(), line.style, softWrap = false)
        w += if (c.isDigit()) cell else layout.size.width.toFloat()
        h = maxOf(h, layout.size.height.toFloat())
    }
    return Size(w, h)
}

/** Draws [line] scaled by [scale], its middle at [center]. */
internal fun DrawScope.drawFit(measurer: TextMeasurer, line: FitLine, base: Size, scale: Float, center: Offset, color: Color) {
    if (line.text.isEmpty() || scale <= 0f) return
    val cell = if (line.text.any { it.isDigit() }) digitCell(measurer, line.style) else 0f
    withTransform({
        translate(center.x - base.width * scale / 2, center.y - base.height * scale / 2)
        scale(scale, scale, pivot = Offset.Zero)
    }) {
        var x = 0f
        line.text.forEach { c ->
            val layout = measurer.measure(c.toString(), line.style, softWrap = false)
            val advance = if (c.isDigit()) cell else layout.size.width.toFloat()
            drawText(layout, color, Offset(x + (advance - layout.size.width) / 2, 0f))
            x += advance
        }
    }
}

@Composable
internal fun clockFamily(): FontFamily {
    val context = LocalContext.current
    val id = SkUi.font(SkFont.CLOCK)
    val revision = SkUi.fontRevision
    return remember(id, revision) { SkFonts.family(context, id) }
}

@Composable
internal fun headingFamily(): FontFamily {
    val context = LocalContext.current
    val id = SkUi.font(SkFont.HEADING)
    val revision = SkUi.fontRevision
    return remember(id, revision) { SkFonts.family(context, id) }
}

// ---------------------------------------------------------------- the big clock

/**
 * The big clock: the time as large as the space allows, with the seconds and the date under it
 * where they are switched on. Nothing else.
 */
@Composable
fun BigClockFace(modifier: Modifier = Modifier) {
    val now by rememberSecondTick()
    val time = zoned(now)
    val locale = appLocale()
    val format = AppState.int(AppState.BIG_FORMAT, 0)
    val digits = fitStyle(clockFamily())
    val words = fitStyle(headingFamily(), FontWeight.Bold)
    DigitsFace(
        FitLine(timeLine(time, format), if (format == 2) words else digits),
        FitLine(secondLine(time, format, AppState.bool(AppState.BIG_SECONDS, true), locale), digits),
        FitLine(if (AppState.bool(AppState.BIG_DATE, true)) dateLine(time, locale) else "", words),
        modifier,
    )
}

/**
 * Three lines fitted into the space, as the big clock has them: the [main] one as large as it
 * goes, a [second] one under it at nearly its height, and a small [third] one.
 * The stopwatch is drawn with it too.
 */
@Composable
internal fun DigitsFace(main: FitLine, second: FitLine, third: FitLine, modifier: Modifier = Modifier) {
    val measurer = rememberTextMeasurer(cacheSize = 64)
    val digitInk = SkUi.color(SkRole.CLOCK_DIGITS)
    val secondInk = SkUi.color(SkRole.CLOCK_SECONDS)
    val dateInk = SkUi.color(SkRole.CLOCK_DATE)
    Canvas(modifier.fillMaxSize()) {
        val mainBase = measureFit(measurer, main)
        val secondBase = measureFit(measurer, second)
        val dateBase = measureFit(measurer, third)
        val width = size.width * 0.94f
        // The shares of the height: the main line, then the smaller ones, with a little air between.
        val hasSecond = second.text.isNotEmpty()
        val hasDate = third.text.isNotEmpty()
        val shares = 1f + (if (hasSecond) 0.92f else 0f) + (if (hasDate) 0.22f else 0f)
        val mainScale = min(width / mainBase.width, size.height * 0.92f / shares / mainBase.height)
        val mainH = mainBase.height * mainScale
        val secondScale = if (hasSecond) min(mainH * 0.88f / secondBase.height, width / secondBase.width) else 0f
        val dateScale = if (hasDate) min(mainH * 0.16f / dateBase.height, width / dateBase.width) else 0f
        val secondH = if (hasSecond) mainH * 0.92f else 0f
        val dateH = if (hasDate) mainH * 0.22f else 0f
        var y = (size.height - mainH - secondH - dateH) / 2
        val cx = size.width / 2
        drawFit(measurer, main, mainBase, mainScale, Offset(cx, y + mainH / 2), digitInk)
        y += mainH
        if (hasSecond) { drawFit(measurer, second, secondBase, secondScale, Offset(cx, y + secondH / 2), secondInk); y += secondH }
        if (hasDate) drawFit(measurer, third, dateBase, dateScale, Offset(cx, y + dateH / 2), dateInk)
    }
}

// ---------------------------------------------------------------- the studio clock

/**
 * The studio clock: one smooth ring that fills as the minute passes, twelve marks inside it, and
 * the time in its middle.
 */
@Composable
fun StudioClockFace(modifier: Modifier = Modifier) {
    val now by rememberFrameTick()
    val time = zoned(now)
    val locale = appLocale()
    val format = AppState.int(AppState.STUDIO_FORMAT, 0).coerceIn(0, 1)
    val digits = fitStyle(clockFamily())
    val words = fitStyle(headingFamily(), FontWeight.Bold)
    val main = FitLine(timeLine(time, format), digits)
    val second = FitLine(secondLine(time, format, AppState.bool(AppState.STUDIO_SECONDS, true), locale), digits)
    val date = FitLine(if (AppState.bool(AppState.STUDIO_DATE, false)) dateLine(time, locale) else "", words)
    val measurer = rememberTextMeasurer(cacheSize = 64)
    val ring = SkUi.color(SkRole.STUDIO_RING)
    val track = SkUi.color(SkRole.STUDIO_TRACK)
    val marks = SkUi.color(SkRole.STUDIO_MARKS)
    val digitInk = SkUi.color(SkRole.CLOCK_DIGITS)
    val secondInk = SkUi.color(SkRole.CLOCK_SECONDS)
    val dateInk = SkUi.color(SkRole.CLOCK_DATE)
    val ringShare = SkUi.size(SkSize.STUDIO_RING) / 100f
    Canvas(modifier.fillMaxSize()) {
        val side = min(size.width, size.height) * 0.94f
        val stroke = side * ringShare
        val radius = (side - stroke) / 2
        val c = Offset(size.width / 2, size.height / 2)
        val box = Size(radius * 2, radius * 2)
        val corner = Offset(c.x - radius, c.y - radius)
        drawCircle(track, radius, c, style = Stroke(stroke))
        val sweep = ((time.second * 1000 + time.nano / 1_000_000) / 60_000f) * 360f
        if (sweep > 0f) drawArc(ring, -90f, sweep, false, corner, box, style = Stroke(stroke, cap = StrokeCap.Round))
        // Twelve marks inside the ring; the four quarters longer.
        val inner = radius - stroke
        for (i in 0 until 12) {
            val a = Math.toRadians(i * 30.0 - 90.0)
            val long = i % 3 == 0
            val from = inner - stroke * (if (long) 1.1f else 0.55f)
            val dir = Offset(cos(a).toFloat(), sin(a).toFloat())
            drawLine(marks, c + dir * from, c + dir * inner, stroke * (if (long) 0.38f else 0.26f), StrokeCap.Round)
        }
        // The lines are stacked around the middle and made as tall as the circle inside the marks
        // lets them be: the corners of the time must stay inside it, and its ends clear of the
        // long marks at three and nine.
        val reach = inner - stroke * 0.75f
        val clear = inner - stroke * 1.3f
        val mainBase = measureFit(measurer, main)
        val hasSecond = second.text.isNotEmpty()
        val hasDate = date.text.isNotEmpty()
        val total = 1f + (if (hasSecond) 1f else 0f) + (if (hasDate) 0.24f else 0f)
        val mainTop = -total / 2 + (if (hasDate) 0.24f else 0f)
        val far = max(abs(mainTop), abs(mainTop + 1f))
        val aspect = mainBase.width / mainBase.height
        val mainH = min(reach / sqrt(far * far + aspect * aspect / 4), clear * 2 / aspect)
        fun widthAt(y: Float) = 2 * sqrt(max(0f, reach * reach - y * y))
        drawFit(measurer, main, mainBase, mainH / mainBase.height, Offset(c.x, c.y + (mainTop + 0.5f) * mainH), digitInk)
        if (hasSecond) {
            val base = measureFit(measurer, second)
            val top = mainTop + 1.04f
            val scale = min(mainH * 0.94f / base.height, widthAt((top + 0.94f) * mainH) * 0.94f / base.width)
            drawFit(measurer, second, base, scale, Offset(c.x, c.y + (top + 0.47f) * mainH), secondInk)
        }
        if (hasDate) {
            val base = measureFit(measurer, date)
            val scale = min(mainH * 0.18f / base.height, widthAt(total / 2 * mainH) * 0.9f / base.width)
            drawFit(measurer, date, base, scale, Offset(c.x, c.y + (-total / 2 + 0.11f) * mainH), dateInk)
        }
    }
}

// ---------------------------------------------------------------- a clock as a screen

/** How far the picture wanders against burn-in, in a slow figure that repeats only after hours. */
@Composable
private fun burnInShift(now: Long): Offset {
    val minute = now / 60_000
    return Offset(sin(minute * 0.37).toFloat(), cos(minute * 0.23).toFloat())
}

/**
 * A clock filling its space. With [bedside] it is drawn dimmer and wanders a little against
 * burn-in; [onTap] is what a tap anywhere on it does.
 */
@Composable
fun ClockSurface(studio: Boolean, bedside: Boolean, modifier: Modifier = Modifier, awakeKey: String? = null, onTap: (() -> Unit)? = null) {
    val minute by rememberSecondTick()
    val shift = if (bedside && AppState.bool(AppState.BEDSIDE_SHIFT, true)) burnInShift(minute) else Offset.Zero
    val light = if (bedside) SkUi.size(SkSize.BEDSIDE_LIGHT) / 100f else 1f
    Box(
        modifier.fillMaxSize().background(SkUi.color(SkRole.CLOCK_GROUND))
            .then(if (onTap != null) Modifier.clickable(remember { MutableInteractionSource() }, indication = null, onClick = onTap) else Modifier),
    ) {
        val face = Modifier.padding(if (bedside) 14.dp else 0.dp).offset((shift.x * 12).dp, (shift.y * 12).dp).graphicsLayer { alpha = light }
        if (studio) StudioClockFace(face) else BigClockFace(face)
        // The stay-on switch of this clock, in the corner: lit while the clock keeps the screen awake.
        if (awakeKey != null && !bedside) {
            val awake = AppState.bool(awakeKey, false)
            val on = androidx.compose.ui.res.stringResource(shiroikuma.jikan.R.string.clock_awake_on)
            val off = androidx.compose.ui.res.stringResource(shiroikuma.jikan.R.string.clock_awake_off)
            androidx.compose.material3.Icon(
                androidx.compose.material.icons.Icons.Rounded.Lightbulb, androidx.compose.ui.res.stringResource(shiroikuma.jikan.R.string.clock_awake),
                tint = SkUi.color(if (awake) SkRole.CLOCK_AWAKE_ON else SkRole.CLOCK_AWAKE_OFF),
                modifier = Modifier.align(androidx.compose.ui.Alignment.TopEnd).padding(6.dp).clip(androidx.compose.foundation.shape.CircleShape)
                    .toggleable(awake, role = androidx.compose.ui.semantics.Role.Switch) {
                        AppState.set(awakeKey, it)
                        shiroikuma.jikan.sk.SkToast.show(if (it) on else off)
                    }.padding(10.dp).size(28.dp),
            )
        }
    }
}
