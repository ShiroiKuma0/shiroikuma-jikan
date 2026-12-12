package shiroikuma.jikan.ui.sky

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Brightness2
import androidx.compose.material.icons.rounded.Brightness5
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Height
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Timelapse
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.Instant
import java.time.format.DateTimeFormatter
import kotlin.math.abs
import kotlin.math.cos
import shiroikuma.jikan.R
import shiroikuma.jikan.astro.Sky
import shiroikuma.jikan.sk.SkRole
import shiroikuma.jikan.sk.SkSize
import shiroikuma.jikan.sk.SkUi
import shiroikuma.jikan.sk.SubHeader
import shiroikuma.jikan.sk.ValueRow
import shiroikuma.jikan.ui.appLocale
import shiroikuma.jikan.ui.rememberSecondTick

/** Sun and moon at the chosen place: where they stand, when they rise and set, the twilights, the moon's phase and what comes next. */
@Composable
fun SunMoonScreen() {
    val now by rememberSecondTick()
    val clock = Place.current()
    val locale = appLocale()
    val minute = now / 60_000
    val none = stringResource(R.string.sky_none)
    fun hm(millis: Long?): String = millis?.let { Instant.ofEpochMilli(it).atZone(clock.zoneId).let { t -> "%02d:%02d".format(t.hour, t.minute) } } ?: none
    val dayTime = remember(locale) { DateTimeFormatter.ofPattern("M/d (EEE) HH:mm", locale) }
    fun dated(millis: Long?): String = millis?.let { Instant.ofEpochMilli(it).atZone(clock.zoneId).format(dayTime) } ?: none
    val degrees = stringResource(R.string.sky_degrees)

    // Today's events are those of the local day, found once a minute at most.
    val start = remember(minute / 10, clock.id) { Instant.ofEpochMilli(now).atZone(clock.zoneId).toLocalDate().atStartOfDay(clock.zoneId).toInstant().toEpochMilli() }
    class Day(val rise: Long?, val set: Long?, val noon: Long, val twilight: List<Pair<Long?, Long?>>, val moonRise: Long?, val moonSet: Long?)
    val day = remember(start, clock.id) {
        Day(Sky.riseSet(false, start, clock.lat, clock.lon, true), Sky.riseSet(false, start, clock.lat, clock.lon, false), Sky.noon(start, clock.lat, clock.lon),
            listOf(-6.0, -12.0, -18.0).map { Sky.sunAt(start, clock.lat, clock.lon, it, true) to Sky.sunAt(start, clock.lat, clock.lon, it, false) },
            Sky.riseSet(true, start, clock.lat, clock.lon, true), Sky.riseSet(true, start, clock.lat, clock.lon, false))
    }
    val sun = remember(minute, clock.id) { Sky.where(false, now, clock.lat, clock.lon) }
    val moon = remember(minute, clock.id) { Sky.where(true, now, clock.lat, clock.lon) }
    val phase = remember(minute) { Sky.moonPhaseAngle(now) }
    val lit = remember(minute) { Sky.moonLit(now) }
    val newMoon = remember(minute / 60) { Sky.lastNewMoon(now) }
    val quarters = remember(minute / 60) { listOf(0.0, 90.0, 180.0, 270.0).map { it to Sky.nextMoonPhase(now, it) }.sortedBy { it.second ?: Long.MAX_VALUE } }
    val seasons = remember(start) { val y = Instant.ofEpochMilli(now).atZone(clock.zoneId).year; (Sky.seasonsOf(y).toList().mapIndexed { i, t -> i to t } + Sky.seasonsOf(y + 1).toList().mapIndexed { i, t -> i to t }).filter { it.second > now }.take(4) }
    val phaseNames = listOf(R.string.moon_new, R.string.moon_waxing_crescent, R.string.moon_first_quarter, R.string.moon_waxing_gibbous, R.string.moon_full, R.string.moon_waning_gibbous, R.string.moon_last_quarter, R.string.moon_waning_crescent)
    val phaseName = stringResource(phaseNames[(((phase + 22.5) % 360) / 45).toInt().coerceIn(0, 7)])
    val quarterNames = mapOf(0.0 to R.string.moon_new, 90.0 to R.string.moon_first_quarter, 180.0 to R.string.moon_full, 270.0 to R.string.moon_last_quarter)
    val seasonNames = listOf(R.string.season_march, R.string.season_june, R.string.season_september, R.string.season_december)

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 8.dp)) {
        PlacePill()
        SubHeader(stringResource(R.string.sky_sun))
        ValueRow(stringResource(R.string.sky_altitude), String.format(degrees, sun[0]), level = 2, icon = Icons.Rounded.Height)
        ValueRow(stringResource(R.string.sky_azimuth), String.format(degrees, sun[1]), level = 2, icon = Icons.Rounded.Explore, tint = SkRole.ICON_CONTACT)
        ValueRow(stringResource(R.string.sky_sunrise), hm(day.rise), level = 2, icon = Icons.Rounded.WbTwilight, tint = SkRole.ICON_SHARE)
        ValueRow(stringResource(R.string.sky_noon), hm(day.noon), level = 2, icon = Icons.Rounded.WbSunny)
        ValueRow(stringResource(R.string.sky_sunset), hm(day.set), level = 2, icon = Icons.Rounded.NightsStay, tint = SkRole.ICON_MESSAGE)
        ValueRow(stringResource(R.string.sky_day_length), if (day.rise != null && day.set != null && day.set > day.rise) span((day.set - day.rise).toDouble()) else none, level = 2, icon = Icons.Rounded.Timelapse)
        listOf(R.string.sky_twilight_civil, R.string.sky_twilight_nautical, R.string.sky_twilight_astronomical).forEachIndexed { i, title ->
            ValueRow(stringResource(title), hm(day.twilight[i].first) + " – " + hm(day.twilight[i].second), level = 2, icon = Icons.Rounded.Brightness5, tint = SkRole.ICON_SHARE)
        }
        seasons.forEach { (which, at) -> ValueRow(stringResource(seasonNames[which]), dated(at), level = 2, icon = Icons.Rounded.Public, tint = SkRole.ICON_CALL) }

        SubHeader(stringResource(R.string.sky_moon))
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            MoonDisc(phase, Modifier.padding(start = 24.dp, end = 20.dp).size(112.dp), south = clock.lat < 0)
            Column {
                Text(phaseName, color = SkUi.color(SkRole.LIST_PRIMARY), fontSize = (SkUi.size(SkSize.HEADING_SIZE) + 4).sp, fontWeight = FontWeight.Bold)
                Text(stringResource(R.string.moon_lit, lit * 100), color = SkUi.color(SkRole.LIST_SECONDARY), fontSize = SkUi.size(SkSize.LABEL_SIZE).sp)
                newMoon?.let { Text(stringResource(R.string.moon_age, (now - it) / 86_400_000.0), color = SkUi.color(SkRole.LIST_SECONDARY), fontSize = SkUi.size(SkSize.LABEL_SIZE).sp) }
            }
        }
        ValueRow(stringResource(R.string.sky_altitude), String.format(degrees, moon[0]), level = 2, icon = Icons.Rounded.Height)
        ValueRow(stringResource(R.string.sky_azimuth), String.format(degrees, moon[1]), level = 2, icon = Icons.Rounded.Explore, tint = SkRole.ICON_CONTACT)
        ValueRow(stringResource(R.string.sky_moonrise), hm(day.moonRise), level = 2, icon = Icons.Rounded.Brightness2, tint = SkRole.ICON_SHARE)
        ValueRow(stringResource(R.string.sky_moonset), hm(day.moonSet), level = 2, icon = Icons.Rounded.Brightness2, tint = SkRole.ICON_MESSAGE)
        quarters.forEach { (angle, at) -> ValueRow(stringResource(quarterNames.getValue(angle)), dated(at), level = 2, icon = Icons.Rounded.NightsStay, tint = SkRole.ICON_CALL) }
    }
}

/**
 * The moon at a phase angle (0 new, 180 full): a half disc on the lit side, widened or narrowed by half an ellipse.
 * Seen from the northern half of the earth the lit side is on the right while the moon waxes; from the southern half ([south]) it is on the left.
 */
@Composable
internal fun MoonDisc(phase: Double, modifier: Modifier, south: Boolean = false) {
    val litColor = SkUi.color(SkRole.MOON_LIT); val dark = SkUi.color(SkRole.MOON_DARK); val rim = SkUi.color(SkRole.MOON_RIM)
    Canvas(modifier) {
    val r = size.minDimension / 2 - 2.dp.toPx()
    val c = Offset(size.width / 2, size.height / 2)
    drawCircle(dark, r, c)
    val waxing = phase < 180
    val side = if (waxing != south) 1 else -1
    val k = cos(Math.toRadians(phase)).toFloat()          // 1 new, 0 quarter, −1 full
    val path = Path()
    val steps = 48
    for (i in 0..steps) { val y = -r + 2 * r * i / steps; val x = kotlin.math.sqrt((r * r - y * y).coerceAtLeast(0f)) * side; if (i == 0) path.moveTo(c.x + x, c.y + y) else path.lineTo(c.x + x, c.y + y) }
    for (i in steps downTo 0) { val y = -r + 2 * r * i / steps; val x = kotlin.math.sqrt((r * r - y * y).coerceAtLeast(0f)) * k * side; path.lineTo(c.x + x, c.y + y) }
    path.close()
    if (abs(k) < 0.999f || k < 0) drawPath(path, litColor)
    drawCircle(rim, r, c, style = Stroke(1.5.dp.toPx()))
}
}

/** The sample of the UI page: the moon at five phases. */
@Composable
fun SkyPreview() {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceEvenly) {
        listOf(40.0, 90.0, 135.0, 180.0, 270.0).forEach { MoonDisc(it, Modifier.size(46.dp)) }
    }
}
