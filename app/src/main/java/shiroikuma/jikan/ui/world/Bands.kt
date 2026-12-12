package shiroikuma.jikan.ui.world

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import java.time.Instant
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.Locale
import shiroikuma.jikan.R
import shiroikuma.jikan.astro.Sun
import shiroikuma.jikan.sk.SkRole
import shiroikuma.jikan.sk.SkSize
import shiroikuma.jikan.sk.SkUi
import shiroikuma.jikan.sk.skPillShape
import shiroikuma.jikan.ui.appLocale
import shiroikuma.jikan.ui.timeLine
import androidx.compose.ui.res.stringResource

internal const val HOUR = 3_600_000L
internal const val DAY = 24 * HOUR

/** The sun's altitudes at which the sky of a band changes colour, from night to high sun. */
private val SKY_STOPS = doubleArrayOf(-14.0, -9.0, -4.0, -1.5, 0.5, 12.0, 32.0)
private val SKY_ROLES = arrayOf(SkRole.BAND_NIGHT, SkRole.BAND_DEEP, SkRole.BAND_TWILIGHT, SkRole.BAND_DUSK, SkRole.BAND_HORIZON, SkRole.BAND_LOW, SkRole.BAND_HIGH)

/** The seven colours of the sky as they are set now. */
internal fun skyRamp(): IntArray = IntArray(SKY_ROLES.size) { SkUi.argb(SKY_ROLES[it]) }

/** The colour of the sky with the sun at [altitude] degrees. */
internal fun skyColor(altitude: Double, ramp: IntArray): Int {
    if (altitude <= SKY_STOPS[0]) return ramp[0]
    for (i in 1 until SKY_STOPS.size) {
        if (altitude <= SKY_STOPS[i]) {
            val f = ((altitude - SKY_STOPS[i - 1]) / (SKY_STOPS[i] - SKY_STOPS[i - 1])).toFloat()
            return mix(ramp[i - 1], ramp[i], f)
        }
    }
    return ramp[ramp.size - 1]
}

internal fun mix(a: Int, b: Int, f: Float): Int {
    fun ch(shift: Int) = (((a shr shift) and 0xFF) + (((b shr shift) and 0xFF) - ((a shr shift) and 0xFF)) * f).toInt().coerceIn(0, 255)
    return (ch(24) shl 24) or (ch(16) shl 16) or (ch(8) shl 8) or ch(0)
}

/** "UTC+09:00", "UTC−03:30", "UTC±00:00". */
internal fun utcOffset(seconds: Int): String {
    if (seconds == 0) return "UTC±00:00"
    val a = kotlin.math.abs(seconds)
    return "UTC%s%02d:%02d".format(Locale.ROOT, if (seconds < 0) "−" else "+", a / 3600, a % 3600 / 60)
}

/** "+8 h", "−5:30 h", "" for no difference. */
internal fun hoursApart(seconds: Int): String {
    if (seconds == 0) return ""
    val a = kotlin.math.abs(seconds)
    val sign = if (seconds < 0) "−" else "+"
    return if (a % 3600 == 0) "$sign${a / 3600} h" else "%s%d:%02d h".format(Locale.ROOT, sign, a / 3600, a % 3600 / 60)
}

/**
 * One city's band: the 24 hours around the shared moment [at], coloured by where the sun stands
 * over the city. Along its bottom a tick at every hour of the city's own clock and a number on a
 * small black plate at every third; a sun on a line at the city's noon and a crescent on a line at its midnight; the
 * line of the shared moment through the middle. The city's name and its time stand on black
 * plates at the two ends.
 */
@Composable
internal fun BandRow(clock: Clock, at: Long, modifier: Modifier = Modifier, plain: Boolean = false) {
    val locale = appLocale()
    val zone = clock.zoneId
    val here = ZoneId.systemDefault()
    val instant = Instant.ofEpochMilli(at)
    val local = instant.atZone(zone)
    val ramp = skyRamp()
    val text = SkUi.color(SkRole.BAND_TEXT)
    val casing = SkUi.color(SkRole.BAND_OUTLINE)
    val mark = SkUi.color(SkRole.BAND_MARK)
    val nowLine = SkUi.color(SkRole.NOW_LINE)
    val measurer = rememberTextMeasurer(cacheSize = 48)
    val plate = SkUi.color(SkRole.BAND_PLATE)
    val base = androidx.compose.material3.LocalTextStyle.current
    val minute = at / 60_000
    val colors = remember(clock.lat, clock.lon, minute, ramp.contentHashCode()) {
        List(73) { i -> Color(skyColor(Sun.altitude(at + ((i / 72.0 - 0.5) * DAY).toLong(), clock.lat, clock.lon), ramp)) }
    }
    val shape = RoundedCornerShape(10.dp)
    Box(modifier.fillMaxWidth().height(SkUi.dp(SkSize.BAND_HEIGHT)).clip(shape).border(SkUi.dp(SkSize.CARD_FRAME), SkUi.color(SkRole.CARD_FRAME), shape)) {
        Canvas(Modifier.fillMaxSize()) {
            drawRect(Brush.horizontalGradient(colors))
            val start = at - DAY / 2
            var hour = Instant.ofEpochMilli(start).atZone(zone).truncatedTo(ChronoUnit.HOURS).plusHours(1)
            while (hour.toInstant().toEpochMilli() < at + DAY / 2) {
                val x = (hour.toInstant().toEpochMilli() - start).toFloat() / DAY * size.width
                val h = hour.hour
                // Noon and midnight: a line from the mark at the top down to the ticks.
                if (h == 12) {
                    val c = Offset(x, 14.dp.toPx())
                    drawLine(casing, Offset(x, 20.dp.toPx()), Offset(x, size.height), 4.5.dp.toPx())
                    drawSun(c, 5.5.dp.toPx(), casing, 1.5.dp.toPx())
                    drawLine(mark, Offset(x, 20.dp.toPx()), Offset(x, size.height), 2.dp.toPx())
                    drawSun(c, 5.5.dp.toPx(), mark, 0f)
                }
                if (h == 0) {
                    val c = Offset(x, 13.dp.toPx())
                    drawLine(mark, Offset(x, 23.dp.toPx()), Offset(x, size.height), 2.dp.toPx())
                    drawCrescent(c, 9.dp.toPx(), mark, casing, 1.5.dp.toPx())
                }
                val tall = (if (h % 6 == 0) 10 else if (h % 3 == 0) 7 else 4).dp.toPx()
                drawLine(casing, Offset(x, size.height - tall), Offset(x, size.height), 4.dp.toPx())
                drawLine(text, Offset(x, size.height - tall), Offset(x, size.height), 1.5.dp.toPx())
                if (h % 3 == 0) {
                    val style = base.merge(TextStyle(fontSize = if (h % 6 == 0) 16.sp else 13.sp, color = text, fontWeight = FontWeight.Bold))
                    val label = h.toString()
                    val layout = measurer.measure(label, style)
                    val corner = Offset(x + 6.dp.toPx(), size.height - layout.size.height - 2.dp.toPx())
                    if (corner.x + layout.size.width < size.width - 4.dp.toPx()) {
                        // A small black plate under every number, so that it reads on the yellow day as on the night.
                        val pad = 3.dp.toPx()
                        drawRoundRect(plate, Offset(corner.x - pad, corner.y + 1.dp.toPx()), Size(layout.size.width + pad * 2, layout.size.height - 2.dp.toPx()), CornerRadius(5.dp.toPx()))
                        drawText(layout, topLeft = corner)
                    }
                }
                hour = hour.plusHours(1)
            }
            val cx = size.width / 2
            drawLine(casing, Offset(cx, 0f), Offset(cx, size.height), 5.dp.toPx())
            drawLine(nowLine, Offset(cx, 0f), Offset(cx, size.height), 2.5.dp.toPx())
        }
        val label = SkUi.size(SkSize.LABEL_SIZE)
        val apart = zone.rules.getOffset(instant).totalSeconds - here.rules.getOffset(instant).totalSeconds
        Plate(Modifier.align(Alignment.TopStart).fillMaxWidth(0.47f), Alignment.Start) {
            Text(clock.nameIn(locale.language), color = text, fontSize = (label + 3).sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (!plain) Text(listOf(Locale("", clock.country).getDisplayCountry(locale), hoursApart(apart)).filter { it.isNotEmpty() }.joinToString(" · "),
                color = text, fontSize = (label - 3).sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Plate(Modifier.align(Alignment.TopEnd).fillMaxWidth(0.47f), Alignment.End) {
            Text(timeLine(local, shiroikuma.jikan.ui.AppState.int(WorldStore.FORMAT, 0)), color = text, fontSize = (label + 7).sp, fontWeight = FontWeight.Bold, maxLines = 1)
            val days = ChronoUnit.DAYS.between(instant.atZone(here).toLocalDate(), local.toLocalDate()).toInt()
            if (days != 0 && !plain) Text(
                stringResource(if (days < 0) R.string.world_yesterday else R.string.world_tomorrow), fontSize = (label - 2).sp, fontWeight = FontWeight.Bold, maxLines = 1,
                color = SkUi.color(if (days < 0) SkRole.DAY_YESTERDAY else SkRole.DAY_TOMORROW),
            )
        }
    }
}

/** A plate at one end of a band: solid, thinly framed, as wide as what stands on it. */
@Composable
private fun Plate(modifier: Modifier, side: Alignment.Horizontal, content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(8.dp)
    Box(modifier.padding(4.dp), contentAlignment = if (side == Alignment.Start) Alignment.TopStart else Alignment.TopEnd) {
        Column(
            Modifier.clip(shape).background(SkUi.color(SkRole.BAND_PLATE)).border(SkUi.dp(SkSize.CARD_FRAME), SkUi.color(SkRole.BAND_PLATE_FRAME), shape)
                .padding(horizontal = 8.dp, vertical = 1.dp),
            horizontalAlignment = side,
        ) { content() }
    }
}

/** A sun: a disc with eight rays; [grow] makes every part thicker, for the casing under it. */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawSun(c: Offset, r: Float, color: Color, grow: Float) {
    drawCircle(color, r + grow, c)
    for (k in 0 until 8) {
        val a = k * Math.PI / 4
        val dir = Offset(kotlin.math.cos(a).toFloat(), kotlin.math.sin(a).toFloat())
        drawLine(color, c + dir * (r * 1.45f), c + dir * (r * 2.1f + grow), r * 0.42f + grow * 2, androidx.compose.ui.graphics.StrokeCap.Round)
    }
}

/** A crescent open to the right, with a casing around it. */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawCrescent(c: Offset, r: Float, color: Color, casing: Color, edge: Float) {
    val disc = androidx.compose.ui.graphics.Path().apply { addOval(androidx.compose.ui.geometry.Rect(c, r)) }
    val bite = androidx.compose.ui.graphics.Path().apply { addOval(androidx.compose.ui.geometry.Rect(Offset(c.x + r * 0.62f, c.y - r * 0.22f), r)) }
    val moon = androidx.compose.ui.graphics.Path.combine(androidx.compose.ui.graphics.PathOperation.Difference, disc, bite)
    drawPath(moon, casing, style = Stroke(edge * 2, join = StrokeJoin.Round))
    drawPath(moon, color)
}

/** A one-line field of the theme: an outlined pill to write in. */
@Composable
internal fun SkField(value: String, onChange: (String) -> Unit, placeholder: String, modifier: Modifier = Modifier, number: Boolean = false) {
    val shape = skPillShape()
    val size = SkUi.size(SkSize.LABEL_SIZE).sp
    BasicTextField(
        value, onChange, modifier, singleLine = true,
        textStyle = TextStyle(color = SkUi.color(SkRole.FIELD_TEXT), fontSize = size),
        cursorBrush = SolidColor(SkUi.color(SkRole.FIELD_TEXT)),
        keyboardOptions = if (number) KeyboardOptions(keyboardType = KeyboardType.Text) else KeyboardOptions.Default,
        decorationBox = { inner ->
            Box(Modifier.fillMaxWidth().border(SkUi.dp(SkSize.PILL_REGULAR), SkUi.color(SkRole.FIELD_FRAME), shape).padding(horizontal = 14.dp, vertical = 9.dp)) {
                if (value.isEmpty()) Text(placeholder, color = SkUi.color(SkRole.TEXT_NOTE), fontSize = size, maxLines = 1)
                inner()
            }
        },
    )
}
