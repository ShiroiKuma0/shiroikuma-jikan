package shiroikuma.jikan.ui.world

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.Instant
import java.time.ZoneId
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import shiroikuma.jikan.astro.Sun
import shiroikuma.jikan.geo.Geo
import shiroikuma.jikan.geo.Shape
import shiroikuma.jikan.sk.SkRole
import shiroikuma.jikan.sk.SkSize
import shiroikuma.jikan.sk.SkUi
import shiroikuma.jikan.ui.AppState
import shiroikuma.jikan.ui.appLocale

private const val RAD = (Math.PI / 180.0).toFloat()

/** One shape made ready for drawing: as paths of the flat map, and as points on the unit sphere for the globe. */
private class Item(shape: Shape, zone: Boolean) {
    val name = shape.name

    /** The rings as they were read: longitude and latitude in pairs. */
    val source = shape.rings
    val bounds = shape.bounds

    /** Longitude and latitude as x and y; the map's transform turns the latitude upside down. */
    val fill = Path().apply { fillType = Path.FillType.EVEN_ODD }
    val stroke = Path()

    /** Per ring: x, y, z on the unit sphere, and whether the edge from a point to the next is drawn. */
    val rings: List<FloatArray>
    val edges: List<BooleanArray>
    val centre = FloatArray(3)
    val radius: Float

    init {
        // Where a zone is cut at the edge of the map and goes on at the other edge, the cut is no border.
        val east = ArrayList<ClosedFloatingPointRange<Float>>()
        val west = ArrayList<ClosedFloatingPointRange<Float>>()
        if (zone) shape.rings.forEach { r ->
            for (i in 0 until r.size / 2 - 1) {
                val x0 = r[i * 2]; val x1 = r[i * 2 + 2]
                if (abs(x0) > 179.98f && abs(x1) > 179.98f && x0 * x1 > 0) (if (x0 > 0) east else west).add(min(r[i * 2 + 1], r[i * 2 + 3])..max(r[i * 2 + 1], r[i * 2 + 3]))
            }
        }
        fun drawn(x0: Float, y0: Float, x1: Float, y1: Float): Boolean {
            if (!Geo.isSeam(x0, y0, x1, y1)) return true
            if (!zone || abs(x0) <= 179.98f) return false
            val middle = (y0 + y1) / 2
            return (if (x0 > 0) west else east).none { middle in it }
        }
        val vectors = ArrayList<FloatArray>()
        val flags = ArrayList<BooleanArray>()
        shape.rings.forEach { r ->
            val n = r.size / 2
            fill.moveTo(r[0], r[1])
            for (i in 1 until n) fill.lineTo(r[i * 2], r[i * 2 + 1])
            fill.close()
            var pen = false
            for (i in 0 until n - 1) {
                if (drawn(r[i * 2], r[i * 2 + 1], r[i * 2 + 2], r[i * 2 + 3])) {
                    if (!pen) stroke.moveTo(r[i * 2], r[i * 2 + 1])
                    stroke.lineTo(r[i * 2 + 2], r[i * 2 + 3]); pen = true
                } else pen = false
            }
            val d = Geo.densify(r)
            val m = d.size / 2
            vectors.add(FloatArray(m * 3).also { v ->
                for (i in 0 until m) {
                    val lon = d[i * 2] * RAD; val lat = d[i * 2 + 1] * RAD
                    v[i * 3] = cos(lat) * cos(lon); v[i * 3 + 1] = cos(lat) * sin(lon); v[i * 3 + 2] = sin(lat)
                }
            })
            flags.add(BooleanArray(m) { i -> i + 1 < m && drawn(d[i * 2], d[i * 2 + 1], d[i * 2 + 2], d[i * 2 + 3]) })
        }
        rings = vectors
        edges = flags
        var sx = 0f; var sy = 0f; var sz = 0f
        vectors.forEach { v -> for (i in v.indices step 3) { sx += v[i]; sy += v[i + 1]; sz += v[i + 2] } }
        val l = sqrt(sx * sx + sy * sy + sz * sz)
        if (l > 1e-6f) { centre[0] = sx / l; centre[1] = sy / l; centre[2] = sz / l } else centre[2] = 1f
        var least = 1f
        vectors.forEach { v -> for (i in v.indices step 3) least = min(least, v[i] * centre[0] + v[i + 1] * centre[1] + v[i + 2] * centre[2]) }
        radius = if (l > 1e-6f) acos(least.coerceIn(-1f, 1f)) else Math.PI.toFloat()
    }
}

/** The layers of the map, made ready once and kept while the app runs. */
private object Layers {
    private val ready = ConcurrentHashMap<String, List<Item>>()
    fun get(name: String): List<Item>? = ready[name]
    suspend fun load(context: Context, name: String) {
        if (ready.containsKey(name)) return
        val shapes = GeoData.shapes(context, name)
        ready[name] = withContext(Dispatchers.Default) { shapes.map { Item(it, name.startsWith("zones")) } }
    }
}

private val zoneIds = ConcurrentHashMap<String, ZoneId>()
private fun offsetOf(zone: String, instant: Instant): Int =
    zoneIds.getOrPut(zone) { runCatching { ZoneId.of(zone) }.getOrDefault(ZoneId.of("UTC")) }.rules.getOffset(instant).totalSeconds

/** How much of the day's picture shows where the sun stands at [altitude]: 0 at night, 1 by day, a soft step between. */
private fun dayShare(altitude: Double): Float {
    val d = ((altitude + 9.0) / 12.0).coerceIn(0.0, 1.0)
    return (d * d * (3 - 2 * d)).toFloat()
}

/** The belt of sunrise and sunset: the band's sky colour, strongest just under the horizon. */
private fun beltColor(altitude: Double, ramp: IntArray): Int {
    val a = (exp(-((altitude + 1.0) / 4.5).let { it * it }) * 0.75 * 255).toInt().coerceIn(0, 255)
    return (a shl 24) or (skyColor(altitude, ramp) and 0xFFFFFF)
}

private fun offsetLabel(hours: Int): String = if (hours == 0) "0" else if (hours > 0) "+$hours" else "−${-hours}"

/** The colours and widths of a frame, read from the roles once per frame. */
private class Look(density: Float, fontScale: Float) {
    fun c(role: SkRole) = SkUi.argb(role)
    val ground = c(SkRole.GROUND)
    val seaDay = c(SkRole.MAP_SEA_DAY); val seaNight = c(SkRole.MAP_SEA_NIGHT)
    val landDay = c(SkRole.MAP_LAND_DAY); val landNight = c(SkRole.MAP_LAND_NIGHT)
    val coastDay = c(SkRole.MAP_COAST_DAY); val coastNight = c(SkRole.MAP_COAST_NIGHT)
    val border = c(SkRole.MAP_ZONE_BORDER)
    val ownSeaDay = c(SkRole.MAP_OWN_SEA_DAY); val ownSeaNight = c(SkRole.MAP_OWN_SEA_NIGHT); val ownLandNight = c(SkRole.MAP_OWN_LAND_NIGHT)
    val rim = c(SkRole.MAP_RIM); val meridian = c(SkRole.MAP_MERIDIAN)
    val label = c(SkRole.MAP_LABEL); val labelOutline = c(SkRole.MAP_LABEL_OUTLINE); val city = c(SkRole.MAP_CITY)
    val coastWidth = SkUi.size(SkSize.MAP_COAST) / 100f * density
    val zoneWidth = SkUi.size(SkSize.MAP_ZONE) / 100f * density
    val textSize = SkUi.size(SkSize.MAP_LABEL) * density * fontScale
    val dp = density
    val ramp = skyRamp()
}

private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeJoin = Paint.Join.ROUND; strokeCap = Paint.Cap.ROUND }
private val maskPaint = Paint(Paint.FILTER_BITMAP_FLAG).apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN) }
private val bitmapPaint = Paint(Paint.FILTER_BITMAP_FLAG)
private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER; isFakeBoldText = true }

private fun Canvas.fill(path: Path, color: Int) { fillPaint.color = color; fillPaint.shader = null; drawPath(path, fillPaint) }
private fun Canvas.line(path: Path, color: Int, width: Float) {
    if (width <= 0f) return
    linePaint.color = color; linePaint.strokeWidth = width; linePaint.pathEffect = null; drawPath(path, linePaint)
}

/** Text with an outline, its middle at [x]; with [framed] a frame in the zone-border colour around it. */
private fun Canvas.label(text: String, x: Float, y: Float, look: Look, framed: Boolean = false, align: Paint.Align = Paint.Align.CENTER) {
    textPaint.textSize = look.textSize; textPaint.textAlign = align
    if (framed) {
        val w = textPaint.measureText(text) / 2 + 4 * look.dp
        val box = RectF(x - w, y - look.textSize, x + w, y + look.textSize * 0.35f)
        fillPaint.shader = null; fillPaint.color = look.labelOutline; drawRoundRect(box, 4 * look.dp, 4 * look.dp, fillPaint)
        linePaint.pathEffect = null; linePaint.color = look.border; linePaint.strokeWidth = 1.5f * look.dp; drawRoundRect(box, 4 * look.dp, 4 * look.dp, linePaint)
    }
    textPaint.style = Paint.Style.STROKE; textPaint.strokeWidth = 3 * look.dp; textPaint.strokeJoin = Paint.Join.ROUND; textPaint.color = look.labelOutline
    drawText(text, x, y, textPaint)
    textPaint.style = Paint.Style.FILL; textPaint.color = look.label
    drawText(text, x, y, textPaint)
}

private fun Canvas.cityMark(name: String, x: Float, y: Float, look: Look) {
    fillPaint.shader = null; fillPaint.color = look.labelOutline; drawCircle(x, y, 5.5f * look.dp, fillPaint)
    fillPaint.color = look.city; drawCircle(x, y, 3.5f * look.dp, fillPaint)
    label(name, x + 8 * look.dp, y + look.textSize * 0.35f, look, align = Paint.Align.LEFT)
}

/** The small pictures laid over the vector layers: how much of the day shows, and the belt. */
private class Shade(val w: Int, val h: Int) {
    val mask: Bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val belt: Bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val maskPixels = IntArray(w * h)
    val beltPixels = IntArray(w * h)

    /** What the pictures were last made for; the flat map's change only with the minute and the colours. */
    var stamp = Long.MIN_VALUE
    fun commit() { mask.setPixels(maskPixels, 0, w, 0, 0, w, h); belt.setPixels(beltPixels, 0, w, 0, 0, w, h) }
}

/**
 * The flat map or the globe, with the day and the night side, the belt of sunrise and sunset,
 * the time zones and the cities. Dragged to move or turn, pinched to zoom, tapped twice to see
 * the whole again. Lines and labels keep their size on the screen at every zoom.
 */
@Composable
internal fun WorldMap(globe: Boolean, clocks: List<Clock>, at: Long, modifier: Modifier = Modifier, interactive: Boolean = true, onScrub: ((Long) -> Unit)? = null) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val language = appLocale().language
    val zones = AppState.bool(WorldStore.ZONES, true)
    val home = clocks.firstOrNull()

    var lon by remember(globe) { mutableFloatStateOf(WorldStore.float(if (globe) WorldStore.GLOBE_LON else WorldStore.MAP_LON, home?.lon?.toFloat() ?: 0f)) }
    var lat by remember(globe) { mutableFloatStateOf(WorldStore.float(if (globe) WorldStore.GLOBE_LAT else WorldStore.MAP_LAT, if (globe) (home?.lat?.toFloat() ?: 0f).coerceIn(-60f, 60f) else 0f)) }
    var zoom by remember(globe) { mutableFloatStateOf(WorldStore.float(if (globe) WorldStore.GLOBE_ZOOM else WorldStore.MAP_ZOOM, 1f).coerceIn(1f, 64f)) }
    var touched by remember { mutableIntStateOf(0) }
    var moving by remember { mutableStateOf(false) }
    // A long touch and then a drag sideways moves the shared moment, the whole width a day; until the finger lifts the view itself stays put.
    var scrubbing by remember { mutableStateOf(false) }
    val scrubBy by androidx.compose.runtime.rememberUpdatedState(onScrub)
    var loaded by remember { mutableIntStateOf(0) }

    // The coarse layers first, so that something shows at once; the finer ones behind them.
    LaunchedEffect(Unit) {
        for (name in listOf("land_110m", "zones_coarse", "land_50m", "zones_fine", "land_10m")) { Layers.load(context, name); loaded++ }
    }
    // A view that has come to rest is remembered, and drawn with the finest shapes its zoom calls for.
    LaunchedEffect(touched) {
        if (touched == 0) return@LaunchedEffect
        delay(280)
        moving = false
        WorldStore.setFloat(if (globe) WorldStore.GLOBE_LON else WorldStore.MAP_LON, lon)
        WorldStore.setFloat(if (globe) WorldStore.GLOBE_LAT else WorldStore.MAP_LAT, lat)
        WorldStore.setFloat(if (globe) WorldStore.GLOBE_ZOOM else WorldStore.MAP_ZOOM, zoom)
    }

    val shade = remember { arrayOfNulls<Shade>(1) }
    val fontScale = density.fontScale
    val minute = at / 60_000

    Box(
        modifier.clipToBounds().background(SkUi.color(SkRole.GROUND))
            .pointerInput(globe, interactive) {
                if (!interactive) return@pointerInput
                detectDragGesturesAfterLongPress(onDragStart = { scrubbing = true }, onDragEnd = { scrubbing = false }, onDragCancel = { scrubbing = false }) { change, drag ->
                    change.consume(); scrubBy?.invoke(-(drag.x / size.width * 86_400_000L).toLong())
                }
            }
            .pointerInput(globe, interactive) {
                if (!interactive) return@pointerInput
                detectTapGestures(onDoubleTap = { zoom = 1f; if (!globe) lat = 0f; touched++ })
            }
            .pointerInput(globe, interactive) {
                if (!interactive) return@pointerInput
                detectTransformGestures { centroid, pan, gestureZoom, _ ->
                    if (scrubbing) return@detectTransformGestures
                    moving = true; touched++
                    val w = size.width.toFloat(); val h = size.height.toFloat()
                    if (globe) {
                        val r = min(w, h) * 0.46f * zoom
                        lon = wrap(lon - pan.x / r / RAD)
                        lat = (lat + pan.y / r / RAD).coerceIn(-90f, 90f)
                        zoom = (zoom * gestureZoom).coerceIn(1f, 64f)
                    } else {
                        // The place under the fingers stays under them while the map grows or shrinks.
                        val before = w / 360f * zoom
                        val worldX = lon + (centroid.x - w / 2) / before
                        val worldY = lat - (centroid.y - h / 2) / before
                        zoom = (zoom * gestureZoom).coerceIn(1f, 64f)
                        val s = w / 360f * zoom
                        lon = wrap(worldX - (centroid.x + pan.x - w / 2) / s)
                        val reach = max(0f, 90f - h / 2 / s)
                        lat = (worldY + (centroid.y + pan.y - h / 2) / s).coerceIn(-reach, reach)
                    }
                }
            }
            .drawBehind {
                // Read here, so that a change of any of them draws the map again.
                loaded; minute
                val look = Look(density.density, fontScale)
                val c = drawContext.canvas.nativeCanvas
                val w = size.width; val h = size.height
                if (w <= 0f || h <= 0f) return@drawBehind
                val instant = Instant.ofEpochMilli(at)
                val own = ZoneId.systemDefault().rules.getOffset(instant).totalSeconds
                val sun = Sun.subsolar(at)
                if (globe) drawGlobe(c, w, h, lon, lat, zoom, moving, zones, look, sun, instant, own, clocks, language, shade)
                else drawFlat(c, w, h, lon, lat, zoom, moving, zones, look, sun, instant, own, clocks, language, shade)
            },
    )
}

private fun wrap(lon: Float): Float { var l = lon % 360f; if (l > 180f) l -= 360f; if (l < -180f) l += 360f; return l }

/** The finest land the zoom calls for among what is ready; a view in motion makes do with the middle one. */
private fun landFor(pixelsPerDegree: Float, moving: Boolean): List<Item>? {
    val wanted = when {
        pixelsPerDegree < 6f -> listOf("land_110m")
        pixelsPerDegree < 40f || moving -> listOf("land_50m", "land_110m")
        else -> listOf("land_10m", "land_50m", "land_110m")
    }
    return wanted.firstNotNullOfOrNull { Layers.get(it) }
}

private fun zonesFor(pixelsPerDegree: Float, moving: Boolean): List<Item>? =
    (if (pixelsPerDegree > 12f && !moving) Layers.get("zones_fine") else null) ?: Layers.get("zones_coarse")

// ---------------------------------------------------------------- the flat map

private fun drawFlat(
    c: Canvas, w: Float, h: Float, lon: Float, lat: Float, zoom: Float, moving: Boolean, zonesOn: Boolean, look: Look,
    sun: DoubleArray, instant: Instant, own: Int, clocks: List<Clock>, language: String, holder: Array<Shade?>,
) {
    val s = w / 360f * zoom
    val land = landFor(s, moving) ?: return
    val zones = if (zonesOn) zonesFor(s, moving) else null
    val shade = holder[0]?.takeIf { it.w == 360 && it.h == 180 } ?: Shade(360, 180).also { holder[0] = it }
    val stamp = instant.toEpochMilli() / 60_000 * 31 + look.ramp.contentHashCode()
    if (shade.stamp != stamp) {
        for (j in 0 until 180) for (i in 0 until 360) {
            val altitude = Sun.altitude(sun, 89.5 - j, -179.5 + i)
            shade.maskPixels[j * 360 + i] = ((dayShare(altitude) * 255).toInt() shl 24) or 0xFFFFFF
            shade.beltPixels[j * 360 + i] = beltColor(altitude, look.ramp)
        }
        shade.commit()
        shade.stamp = stamp
    }

    val west = lon - w / 2 / s; val east = lon + w / 2 / s
    val south = lat - h / 2 / s; val north = lat + h / 2 / s
    val ownZones = zones?.filter { offsetOf(it.name, instant) == own }.orEmpty()
    val ownPath = Path().apply { fillType = Path.FillType.WINDING; ownZones.forEach { addPath(it.fill) } }
    val top = max(0f, h / 2 - (90f - lat) * s)

    for (k in -1..1) {
        val shift = 360f * k
        if (180f + shift < west || -180f + shift > east) continue
        fun seen(item: Item) = item.bounds[2] + shift >= west && item.bounds[0] + shift <= east && item.bounds[3] >= south && item.bounds[1] <= north
        val seenLand = land.filter(::seen)
        val world = RectF(-180f, -90f, 180f, 90f)
        val screen = RectF(w / 2 + (-180f + shift - lon) * s, h / 2 - (90f - lat) * s, w / 2 + (180f + shift - lon) * s, h / 2 + (90f + lat) * s)

        fun layers(day: Boolean) {
            c.save()
            c.translate(w / 2 + (shift - lon) * s, h / 2 + lat * s)
            c.scale(s, -s)
            fillPaint.shader = null; fillPaint.color = if (day) look.seaDay else look.seaNight
            c.drawRect(world, fillPaint)
            if (ownZones.isNotEmpty()) c.fill(ownPath, if (day) look.ownSeaDay else look.ownSeaNight)
            seenLand.forEach { c.fill(it.fill, if (day) look.landDay else look.landNight) }
            if (!day && ownZones.isNotEmpty()) {
                c.save(); c.clipPath(ownPath)
                seenLand.forEach { c.fill(it.fill, look.ownLandNight) }
                c.restore()
            }
            seenLand.forEach { c.line(it.stroke, if (day) look.coastDay else look.coastNight, look.coastWidth / s) }
            c.restore()
        }
        layers(day = false)
        val visible = RectF(max(0f, screen.left), max(0f, screen.top), min(w, screen.right), min(h, screen.bottom))
        c.saveLayer(visible, null)
        layers(day = true)
        c.drawBitmap(shade.mask, null, screen, maskPaint)
        c.restore()
        c.drawBitmap(shade.belt, null, screen, bitmapPaint)

        if (zones != null) {
            c.save()
            c.translate(w / 2 + (shift - lon) * s, h / 2 + lat * s)
            c.scale(s, -s)
            zones.filter(::seen).forEach { c.line(it.stroke, look.border, look.zoneWidth / s) }
            c.restore()
            // Greenwich: dashed, in the meridian's colour over a dark casing.
            val gx = w / 2 + (shift - lon) * s
            if (gx in 0f..w) {
                linePaint.pathEffect = null; linePaint.color = look.labelOutline; linePaint.strokeWidth = 4 * look.dp
                c.drawLine(gx, screen.top, gx, screen.bottom, linePaint)
                linePaint.color = look.meridian; linePaint.strokeWidth = 2 * look.dp
                linePaint.pathEffect = DashPathEffect(floatArrayOf(8 * look.dp, 6 * look.dp), 0f)
                c.drawLine(gx, screen.top, gx, screen.bottom, linePaint)
                linePaint.pathEffect = null
            }
            // The offsets, pinned to the map's top edge above their meridians.
            for (hours in -11..12) {
                val x = w / 2 + (15f * hours + shift - lon) * s
                if (x > 0f && x < w) c.label(offsetLabel(hours), x, top + look.textSize + 5 * look.dp, look, framed = hours * 3600 == own)
            }
        }
        clocks.forEach { clock ->
            val x = w / 2 + (clock.lon.toFloat() + shift - lon) * s
            val y = h / 2 - (clock.lat.toFloat() - lat) * s
            if (x > -40 * look.dp && x < w && y > 0f && y < h) c.cityMark(clock.nameIn(language), x, y, look)
        }
    }
}

// ---------------------------------------------------------------- the globe

/**
 * Adds to [fill] and [stroke] what of [items] is on the near side of a globe of radius [r] at
 * ([cx], [cy]), turned by [m] (east, north and outward at the middle of the view). A point on the
 * far side is drawn on the rim, so that a shape closes along it.
 */
private fun project(
    items: List<Item>, m: FloatArray, cx: Float, cy: Float, r: Float, reach: Float, fill: Path?, stroke: Path?,
    viewLon: Float = 0f, viewLat: Float = 0f, pick: ((Item) -> Boolean)? = null,
) {
    // A ring that holds the point opposite the middle of the view comes out wound once around the
    // whole disc, which turns an even-odd fill inside out. Each such ring is counted, and an odd
    // count is put right by one more turn around the disc.
    var turns = 0
    for (item in items) {
        if (pick != null && !pick(item)) continue
        val toward = item.centre[0] * m[6] + item.centre[1] * m[7] + item.centre[2] * m[8]
        if (acos(toward.coerceIn(-1f, 1f)) > reach + item.radius) continue
        for (index in item.rings.indices) {
            val v = item.rings[index]
            val edge = item.edges[index]
            val n = v.size / 3
            var any = false
            var far = false
            for (i in 0 until n) {
                if (v[i * 3] * m[6] + v[i * 3 + 1] * m[7] + v[i * 3 + 2] * m[8] > 0f) any = true else far = true
                if (any && far) break
            }
            if (!any) continue
            val wound = fill != null && far
            var winding = 0.0
            var firstAngle = 0.0
            var lastAngle = 0.0
            var first = true
            var pen = false
            var lastX = cx; var lastY = cy
            for (i in 0 until n) {
                val px = v[i * 3]; val py = v[i * 3 + 1]; val pz = v[i * 3 + 2]
                var x = px * m[0] + py * m[1] + pz * m[2]
                var y = px * m[3] + py * m[4] + pz * m[5]
                val z = px * m[6] + py * m[7] + pz * m[8]
                val near = z >= 0f
                if (!near) {
                    val l = hypot(x, y)
                    if (l > 1e-5f) { x /= l; y /= l } else { x = (lastX - cx) / r; y = (cy - lastY) / r }
                }
                val sx = cx + r * x; val sy = cy - r * y
                if (fill != null) { if (first) fill.moveTo(sx, sy) else fill.lineTo(sx, sy) }
                if (wound) {
                    val angle = kotlin.math.atan2((sy - cy).toDouble(), (sx - cx).toDouble())
                    if (first) firstAngle = angle else winding += turn(angle - lastAngle)
                    lastAngle = angle
                }
                if (stroke != null) {
                    if (near && pen) stroke.lineTo(sx, sy)
                    pen = near && edge[i]
                    if (pen) stroke.moveTo(sx, sy)
                }
                first = false; lastX = sx; lastY = sy
            }
            fill?.close()
            if (wound) {
                winding += turn(firstAngle - lastAngle)
                if (kotlin.math.abs(winding) > Math.PI && !inside(item.source[index], viewLon, viewLat)) turns++
            }
        }
    }
    if (fill != null && turns % 2 == 1) fill.addCircle(cx, cy, r * 1.05f, Path.Direction.CW)
}

/** An angle's change brought into −π…π. */
private fun turn(d: Double): Double = if (d > Math.PI) d - 2 * Math.PI else if (d < -Math.PI) d + 2 * Math.PI else d

/** Whether the place lies inside the ring, on the flat sheet of longitude and latitude. */
private fun inside(ring: FloatArray, lon: Float, lat: Float): Boolean {
    var odd = false
    val n = ring.size / 2
    var j = n - 1
    for (i in 0 until n) {
        val xi = ring[i * 2]; val yi = ring[i * 2 + 1]; val xj = ring[j * 2]; val yj = ring[j * 2 + 1]
        if ((yi > lat) != (yj > lat) && lon < (xj - xi) * (lat - yi) / (yj - yi) + xi) odd = !odd
        j = i
    }
    return odd
}

private fun drawGlobe(
    c: Canvas, w: Float, h: Float, lon: Float, lat: Float, zoom: Float, moving: Boolean, zonesOn: Boolean, look: Look,
    sun: DoubleArray, instant: Instant, own: Int, clocks: List<Clock>, language: String, holder: Array<Shade?>,
) {
    val r = min(w, h) * 0.46f * zoom
    val cx = w / 2; val cy = h / 2
    val pixelsPerDegree = r * RAD
    val land = landFor(pixelsPerDegree, moving) ?: return
    val zones = if (zonesOn) zonesFor(pixelsPerDegree, moving) else null
    val la = lat * RAD; val lo = lon * RAD
    // East, north and outward at the middle of the view.
    val m = floatArrayOf(-sin(lo), cos(lo), 0f, -sin(la) * cos(lo), -sin(la) * sin(lo), cos(la), cos(la) * cos(lo), cos(la) * sin(lo), sin(la))
    val reach = asin(min(1f, hypot(w, h) / 2 / r))

    val landFill = Path().apply { fillType = Path.FillType.EVEN_ODD }
    val coast = Path()
    project(land, m, cx, cy, r, reach, landFill, coast, lon, lat)
    val ownFill = Path().apply { fillType = Path.FillType.EVEN_ODD }
    val borders = Path()
    if (zones != null) {
        project(zones, m, cx, cy, r, reach, null, borders)
        project(zones, m, cx, cy, r, reach, ownFill, null, lon, lat) { offsetOf(it.name, instant) == own }
    }

    // How much of the day shows, cell by cell over the view: the sun's direction against each point of the sphere.
    val gw = 72; val gh = max(8, (gw * h / w).toInt())
    val shade = holder[0]?.takeIf { it.w == gw && it.h == gh } ?: Shade(gw, gh).also { holder[0] = it }
    val sLat = sun[0] * Math.PI / 180; val sLon = sun[1] * Math.PI / 180
    val vx = (cos(sLat) * cos(sLon)).toFloat(); val vy = (cos(sLat) * sin(sLon)).toFloat(); val vz = sin(sLat).toFloat()
    val ex = vx * m[0] + vy * m[1] + vz * m[2]; val ny = vx * m[3] + vy * m[4] + vz * m[5]; val oz = vx * m[6] + vy * m[7] + vz * m[8]
    for (j in 0 until gh) for (i in 0 until gw) {
        var x = ((i + 0.5f) * w / gw - cx) / r
        var y = (cy - (j + 0.5f) * h / gh) / r
        val d = x * x + y * y
        var z = 0f
        if (d > 1f) { val l = sqrt(d); x /= l; y /= l } else z = sqrt(1f - d)
        val altitude = Math.toDegrees(asin((x * ex + y * ny + z * oz).coerceIn(-1f, 1f)).toDouble())
        shade.maskPixels[j * gw + i] = ((dayShare(altitude) * 255).toInt() shl 24) or 0xFFFFFF
        shade.beltPixels[j * gw + i] = beltColor(altitude, look.ramp)
    }
    shade.commit()

    val disc = Path().apply { addCircle(cx, cy, r, Path.Direction.CW) }
    val view = RectF(0f, 0f, w, h)
    c.save()
    c.clipPath(disc)
    fun layers(day: Boolean) {
        fillPaint.shader = null; fillPaint.color = if (day) look.seaDay else look.seaNight
        c.drawRect(view, fillPaint)
        if (zones != null) c.fill(ownFill, if (day) look.ownSeaDay else look.ownSeaNight)
        c.fill(landFill, if (day) look.landDay else look.landNight)
        if (!day && zones != null) { c.save(); c.clipPath(ownFill); c.fill(landFill, look.ownLandNight); c.restore() }
        c.line(coast, if (day) look.coastDay else look.coastNight, look.coastWidth)
    }
    layers(day = false)
    c.saveLayer(view, null)
    layers(day = true)
    c.drawBitmap(shade.mask, null, view, maskPaint)
    c.restore()
    c.drawBitmap(shade.belt, null, view, bitmapPaint)

    /** Where a place is on the screen; null on the far side, or nearer the rim than [least]. */
    fun spot(placeLat: Float, placeLon: Float, least: Float = 0f): FloatArray? {
        val pl = placeLat * RAD; val po = placeLon * RAD
        val px = cos(pl) * cos(po); val py = cos(pl) * sin(po); val pz = sin(pl)
        if (px * m[6] + py * m[7] + pz * m[8] <= least) return null
        return floatArrayOf(cx + r * (px * m[0] + py * m[1] + pz * m[2]), cy - r * (px * m[3] + py * m[4] + pz * m[5]))
    }

    if (zones != null) {
        c.line(borders, look.border, look.zoneWidth)
        // Greenwich, from pole to pole, where it is on the near side.
        val greenwich = Path()
        var pen = false
        var p = -90f
        while (p <= 90f) {
            val at = spot(p, 0f)
            if (at == null) pen = false else { if (pen) greenwich.lineTo(at[0], at[1]) else greenwich.moveTo(at[0], at[1]); pen = true }
            p += 2f
        }
        c.line(greenwich, look.labelOutline, 4 * look.dp)
        linePaint.color = look.meridian; linePaint.strokeWidth = 2 * look.dp
        linePaint.pathEffect = DashPathEffect(floatArrayOf(8 * look.dp, 6 * look.dp), 0f)
        c.drawPath(greenwich, linePaint)
        linePaint.pathEffect = null
    }
    // The globe's roundness: darker toward the rim.
    fillPaint.shader = RadialGradient(cx, cy, r, intArrayOf(look.ground and 0xFFFFFF, look.ground and 0xFFFFFF, (look.ground and 0xFFFFFF) or 0x66000000),
        floatArrayOf(0f, 0.72f, 1f), Shader.TileMode.CLAMP)
    c.drawRect(view, fillPaint)
    fillPaint.shader = null
    c.restore()

    // The rim of atmosphere.
    linePaint.pathEffect = null; linePaint.color = look.rim
    for ((gap, width, alpha) in listOf(Triple(1f, 2f, 255), Triple(3.5f, 4f, 90), Triple(7f, 6f, 40))) {
        linePaint.strokeWidth = width * look.dp; linePaint.alpha = alpha
        c.drawCircle(cx, cy, r + gap * look.dp, linePaint)
    }
    linePaint.alpha = 255

    if (zones != null) {
        // The offsets ride the equator, or the nearest parallel that is on the near side.
        for (hours in -11..12) {
            val at = listOf(0f, 20f, -20f, 40f, -40f, 60f, -60f).firstNotNullOfOrNull { spot(it, 15f * hours, 0.22f) } ?: continue
            if (at[0] > 0f && at[0] < w && at[1] > 0f && at[1] < h) c.label(offsetLabel(hours), at[0], at[1] + look.textSize * 0.35f, look, framed = hours * 3600 == own)
        }
    }
    clocks.forEach { clock ->
        val at = spot(clock.lat.toFloat(), clock.lon.toFloat(), 0.05f) ?: return@forEach
        if (at[0] > 0f && at[0] < w && at[1] > 0f && at[1] < h) c.cityMark(clock.nameIn(language), at[0], at[1], look)
    }
}
