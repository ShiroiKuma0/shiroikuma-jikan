package shiroikuma.jikan.ui.world

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.Looper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddLocationAlt
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.EditLocationAlt
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SortByAlpha
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.core.content.ContextCompat
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import kotlin.math.abs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import shiroikuma.jikan.R
import shiroikuma.jikan.astro.Sun
import shiroikuma.jikan.geo.City
import shiroikuma.jikan.geo.Geo
import shiroikuma.jikan.sk.RowNote
import shiroikuma.jikan.sk.SkDialog
import shiroikuma.jikan.sk.SkDivider
import shiroikuma.jikan.sk.SkMenu
import shiroikuma.jikan.sk.SkMenuDivider
import shiroikuma.jikan.sk.SkMenuItem
import shiroikuma.jikan.sk.SkMenuToggle
import shiroikuma.jikan.sk.SkPill
import shiroikuma.jikan.sk.SkRole
import shiroikuma.jikan.sk.SkSize
import shiroikuma.jikan.sk.SkToast
import shiroikuma.jikan.sk.SkUi
import shiroikuma.jikan.sk.ToggleRow
import shiroikuma.jikan.sk.skIconSize
import shiroikuma.jikan.sk.skPillShape
import shiroikuma.jikan.ui.AppState
import shiroikuma.jikan.ui.ChoiceRow
import shiroikuma.jikan.ui.appLocale
import shiroikuma.jikan.ui.rememberSecondTick

/**
 * 世界時間: the cities as rows of daylight bands, on the flat map, or on the globe. One moment is
 * shared by all three — now, or up to twelve hours either way while a band is dragged sideways.
 */
@Composable
fun WorldScreen() {
    val now by rememberSecondTick()
    var scrub by remember { mutableLongStateOf(0L) }
    val at = now + scrub
    val stored = AppState.string(WorldStore.CLOCKS)
    val clocks = remember(stored) { WorldStore.parse(stored) }
    val view = AppState.int(WorldStore.VIEW, 0)
    var adding by remember { mutableStateOf(false) }
    var detail by remember { mutableStateOf<Clock?>(null) }
    val onScrub: (Long) -> Unit = { scrub = (scrub + it).coerceIn(-DAY / 2, DAY / 2) }

    Column(Modifier.fillMaxSize().background(SkUi.color(SkRole.GROUND))) {
        Header(view, scrub, at, clocks, onNow = { scrub = 0 }, onAdd = { adding = true })
        when (view) {
            0 -> {
                WorldList(clocks, at, onScrub, Modifier.fillMaxWidth().weight(1f), onOpen = { detail = it })
                GlobeSheet(clocks, at)
            }
            else -> {
                WorldMap(globe = view == 2, clocks = clocks, at = at, modifier = Modifier.fillMaxWidth().weight(1f), onScrub = onScrub)
                // Under the map the first city's band: drag it sideways to move the shared moment.
                clocks.firstOrNull()?.let { first ->
                    BandRow(first, at, Modifier.padding(8.dp).pointerInput(Unit) {
                        detectHorizontalDragGestures { change, dx -> change.consume(); onScrub(-(dx / size.width * DAY).toLong()) }
                    }, plain = true)
                }
            }
        }
    }
    if (adding) AddDialog(clocks, onDismiss = { adding = false })
    detail?.let { c -> DetailDialog(c, at, onRemove = { WorldStore.store(clocks.filter { it != c }); detail = null }, onDismiss = { detail = null }) }
}

/** "+3:20", "−0:45". */
private fun scrubText(ms: Long): String {
    val minutes = abs(ms) / 60_000
    return "%s%d:%02d".format(Locale.ROOT, if (ms < 0) "−" else "+", minutes / 60, minutes % 60)
}

@Composable
private fun Header(view: Int, scrub: Long, at: Long, clocks: List<Clock>, onNow: () -> Unit, onAdd: () -> Unit) {
    val locale = appLocale()
    var menu by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().padding(start = 8.dp, end = 4.dp, top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        ViewChip(stringResource(R.string.world_view_list), Icons.AutoMirrored.Rounded.ViewList, view == 0) { AppState.set(WorldStore.VIEW, 0) }
        Spacer(Modifier.width(6.dp))
        ViewChip(stringResource(R.string.world_view_map), Icons.Rounded.Map, view == 1) { AppState.set(WorldStore.VIEW, 1) }
        Spacer(Modifier.width(6.dp))
        ViewChip(stringResource(R.string.world_view_globe), Icons.Rounded.Public, view == 2) { AppState.set(WorldStore.VIEW, 2) }
        Spacer(Modifier.weight(1f))
        Icon(Icons.Rounded.Add, stringResource(R.string.world_add), tint = SkUi.color(SkRole.ICON_BUTTON),
            modifier = Modifier.clip(CircleShape).clickable(onClick = onAdd).padding(8.dp).size(24.dp))
        Box {
            Icon(Icons.Rounded.MoreVert, stringResource(R.string.world_more), tint = SkUi.color(SkRole.ICON_BUTTON),
                modifier = Modifier.clip(CircleShape).clickable { menu = true }.padding(8.dp).size(24.dp))
            SkMenu(menu, onDismiss = { menu = false }) {
                SkMenuItem(stringResource(R.string.world_sort_time), { WorldStore.store(clocks.sortedBy { -it.zoneId.rules.getOffset(Instant.ofEpochMilli(at)).totalSeconds }); menu = false },
                    icon = Icons.Rounded.Schedule, tint = SkRole.ICON_CALL)
                SkMenuItem(stringResource(R.string.world_sort_name), { WorldStore.store(clocks.sortedBy { Geo.fold(it.nameIn(locale.language)) }); menu = false },
                    icon = Icons.Rounded.SortByAlpha, tint = SkRole.ICON_CALL)
                SkMenuItem(stringResource(R.string.world_sort_longitude), { WorldStore.store(clocks.sortedBy { it.lon }); menu = false },
                    icon = Icons.Rounded.SwapHoriz, tint = SkRole.ICON_CALL)
                SkMenuDivider()
                SkMenuToggle(stringResource(R.string.world_zones), AppState.bool(WorldStore.ZONES, true), { AppState.set(WorldStore.ZONES, it) }, icon = Icons.Rounded.GridOn)
            }
        }
    }
    // The shared moment, as this device's own clock has it; the pill brings it back to now.
    Row(Modifier.fillMaxWidth().padding(start = 12.dp, end = 8.dp, top = 2.dp, bottom = 4.dp).heightIn(min = 34.dp), verticalAlignment = Alignment.CenterVertically) {
        val moment = Instant.ofEpochMilli(at).atZone(ZoneId.systemDefault())
        Text(DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT).withLocale(locale).format(moment),
            color = SkUi.color(if (scrub == 0L) SkRole.TEXT_NOTE else SkRole.TEXT_BODY), fontSize = SkUi.size(SkSize.NOTE_SIZE).sp, modifier = Modifier.weight(1f))
        if (scrub != 0L) SkPill(stringResource(R.string.world_back_to_now, scrubText(scrub)), icon = Icons.Rounded.History, iconTint = SkUi.color(SkRole.ICON_CALL),
            textSize = SkUi.size(SkSize.NOTE_SIZE).sp, onClick = onNow)
    }
}

/** One of the three views: the chosen one has the thick frame and the bold label. */
@Composable
private fun ViewChip(label: String, icon: ImageVector, chosen: Boolean, onClick: () -> Unit) {
    val shape = skPillShape()
    val size = SkUi.size(SkSize.NOTE_SIZE).sp
    Row(
        Modifier.clip(shape).background(SkUi.color(SkRole.CHIP_GROUND))
            .border(if (chosen) SkUi.dp(SkSize.PILL_MAIN) else SkUi.dp(SkSize.PILL_REGULAR), SkUi.color(if (chosen) SkRole.CHIP_ON else SkRole.CHIP_OFF), shape)
            .clickable(onClick = onClick).padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = SkUi.color(if (chosen) SkRole.CHIP_ON else SkRole.CHIP_OFF), modifier = Modifier.size(skIconSize(size)))
        Spacer(Modifier.width(5.dp))
        Text(label, color = SkUi.color(SkRole.CHIP_TEXT), fontSize = size, fontWeight = if (chosen) FontWeight.Bold else null, maxLines = 1)
    }
}

/**
 * The rows. A drag sideways on a row moves the shared moment; a pinch changes the rows' height; a tap on a row opens the city; a long press
 * lifts a row, which then moves up and down among the others — let go where it was lifted, it opens the row's menu instead.
 */
@Composable
private fun WorldList(clocks: List<Clock>, at: Long, onScrub: (Long) -> Unit, modifier: Modifier = Modifier, onOpen: (Clock) -> Unit) {
    var order by remember { mutableStateOf(clocks) }
    var dragging by remember { mutableStateOf<Clock?>(null) }
    var pointerY by remember { mutableStateOf(0f) }
    var grabY by remember { mutableStateOf(0f) }
    var slotY by remember { mutableStateOf(0f) }
    var menu by remember { mutableStateOf<Clock?>(null) }
    val bounds = remember { HashMap<Clock, Rect>() }
    LaunchedEffect(clocks) { if (dragging == null) order = clocks }

    Column(
        modifier
            // Two fingers pinched apart or together make the bands taller or lower; the height is the measure of the UI page.
            .pointerInput(Unit) {
                awaitEachGesture {
                    var height = 0f
                    do {
                        val event = awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Initial)
                        if (event.changes.count { it.pressed } >= 2) {
                            if (height == 0f) height = SkUi.size(SkSize.BAND_HEIGHT).toFloat()
                            height = (height * event.calculateZoom()).coerceIn(SkSize.BAND_HEIGHT.min.toFloat(), SkSize.BAND_HEIGHT.max.toFloat())
                            val whole = height.toInt()
                            if (whole != SkUi.size(SkSize.BAND_HEIGHT)) SkUi.setSize(SkSize.BAND_HEIGHT, whole)
                            event.changes.forEach { it.consume() }
                        } else height = 0f
                    } while (event.changes.any { it.pressed })
                }
            }
            .verticalScroll(rememberScrollState()).padding(horizontal = 8.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        order.forEach { clock ->
            key(clock.id, clock.lat, clock.lon) {
                val lifted = dragging == clock
                Box(
                    Modifier.zIndex(if (lifted) 1f else 0f)
                        // A drag sideways on a band moves the shared moment; beside the bands it is left to the tabs.
                        .pointerInput(Unit) { detectHorizontalDragGestures { change, dx -> change.consume(); onScrub(-(dx / size.width * DAY).toLong()) } }
                        .onGloballyPositioned {
                            val rect = it.boundsInRoot()
                            bounds[clock] = rect
                            if (dragging == clock) slotY = rect.top
                        }
                        .pointerInput(clock) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                val held = awaitLongPressOrCancellation(down.id)
                                if (held == null) {
                                    val up = currentEvent.changes.firstOrNull { it.id == down.id }
                                    if (up != null && !up.pressed && !up.isConsumed && (up.position - down.position).getDistance() < viewConfiguration.touchSlop) onOpen(clock)
                                } else {
                                    val top = bounds[clock]?.top ?: 0f
                                    slotY = top
                                    grabY = held.position.y
                                    pointerY = top + held.position.y
                                    dragging = clock
                                    var moved = false
                                    drag(held.id) { change ->
                                        if ((change.position - held.position).getDistance() > viewConfiguration.touchSlop) moved = true
                                        pointerY += change.positionChange().y
                                        change.consume()
                                        order = reordered(order, clock, pointerY, bounds)
                                    }
                                    dragging = null
                                    if (moved) WorldStore.store(order) else menu = clock
                                }
                            }
                        }
                        .graphicsLayer { if (lifted) { translationY = pointerY - grabY - slotY; scaleX = 1.02f; scaleY = 1.02f } },
                ) {
                    BandRow(clock, at)
                    SkMenu(menu == clock, onDismiss = { menu = null }) {
                        SkMenuItem(stringResource(R.string.world_remove_clock), { menu = null; WorldStore.store(clocks.filter { it != clock }) },
                            icon = Icons.Rounded.Delete, destructive = true)
                    }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

private fun reordered(order: List<Clock>, clock: Clock, y: Float, bounds: Map<Clock, Rect>): List<Clock> {
    val from = order.indexOf(clock)
    val target = order.firstOrNull { it != clock && bounds[it]?.let { b -> y >= b.top && y <= b.bottom } == true } ?: return order
    val to = order.indexOf(target)
    val middle = bounds.getValue(target).center.y
    if (if (to > from) y < middle else y > middle) return order
    return order.toMutableList().apply { removeAt(from); add(to, clock) }
}

/**
 * The globe under the list. Put away it is a handle at the bottom; the handle is pulled up to
 * bring the globe out, dragged to make it taller or lower, and tapped to put it away or bring it
 * back at the height it had.
 */
@Composable
private fun GlobeSheet(clocks: List<Clock>, at: Long) {
    val density = androidx.compose.ui.platform.LocalDensity.current.density
    val cap = (androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp - 260).coerceAtLeast(160).toFloat()
    var height by remember { androidx.compose.runtime.mutableFloatStateOf(WorldStore.float(WorldStore.SHEET, 0f)) }
    fun settle() {
        if (height < 90f) height = 0f else WorldStore.setFloat(WorldStore.SHEET_LAST, height)
        WorldStore.setFloat(WorldStore.SHEET, height)
    }
    Box(
        Modifier.fillMaxWidth().height(28.dp)
            .pointerInput(cap) {
                detectVerticalDragGestures(onDragEnd = { settle() }, onDragCancel = { settle() }) { change, dy ->
                    change.consume()
                    height = (height - dy / density).coerceIn(0f, cap)
                }
            }
            .pointerInput(cap) {
                detectTapGestures {
                    height = if (height > 0f) 0f else WorldStore.float(WorldStore.SHEET_LAST, 340f).coerceIn(160f, cap)
                    WorldStore.setFloat(WorldStore.SHEET, height)
                }
            },
    ) {
        SkDivider(Modifier.align(Alignment.TopCenter))
        Box(Modifier.align(Alignment.Center).width(64.dp).height(6.dp).clip(CircleShape).background(SkUi.color(SkRole.WORLD_HANDLE)))
    }
    if (height > 0f) WorldMap(globe = true, clocks = clocks, at = at, modifier = Modifier.fillMaxWidth().height(height.dp.coerceAtMost(cap.dp)))
}

// ---------------------------------------------------------------- a city in detail

private fun coordinates(lat: Double, lon: Double): String =
    "%.4f° %s, %.4f° %s".format(Locale.ROOT, abs(lat), if (lat < 0) "S" else "N", abs(lon), if (lon < 0) "W" else "E")

@Composable
private fun DetailDialog(clock: Clock, at: Long, onRemove: () -> Unit, onDismiss: () -> Unit) {
    val locale = appLocale()
    val zone = clock.zoneId
    val instant = Instant.ofEpochMilli(at)
    val local = instant.atZone(zone)
    val rules = zone.rules
    val time = DateTimeFormatter.ofPattern("HH:mm", Locale.ROOT)
    val midnight = local.toLocalDate().atStartOfDay(zone).toInstant().toEpochMilli()
    // The sun of the city's own day: from its midnight, within one day.
    val sun = remember(clock, midnight) {
        val rise = runCatching { Sun.nextRise(midnight, clock.lat, clock.lon) }.getOrNull()
        val set = runCatching { Sun.nextSet(midnight, clock.lat, clock.lon) }.getOrNull()
        Triple(rise, set, Sun.altitude(midnight + DAY / 2, clock.lat, clock.lon))
    }
    val rows = buildList {
        add(R.string.world_d_time to DateTimeFormatter.ofLocalizedDateTime(FormatStyle.FULL, FormatStyle.MEDIUM).withLocale(locale).format(local.toLocalDateTime()))
        add(R.string.world_d_zone to zone.id)
        add(R.string.world_d_offset to utcOffset(rules.getOffset(instant).totalSeconds))
        val next = rules.nextTransition(instant)
        add(R.string.world_d_dst to when {
            rules.isFixedOffset || next == null -> stringResource(R.string.world_d_dst_none)
            rules.isDaylightSavings(instant) -> stringResource(R.string.world_d_dst_on)
            else -> stringResource(R.string.world_d_dst_off)
        })
        if (next != null) add(R.string.world_d_next_change to DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT).withLocale(locale)
            .format(next.dateTimeBefore) + " → " + utcOffset(next.offsetAfter.totalSeconds))
        val (rise, set, noonAltitude) = sun
        if (rise == null && set == null) {
            add(R.string.world_d_sun to stringResource(if (noonAltitude > 0) R.string.world_d_sun_up else R.string.world_d_sun_down))
        } else {
            add(R.string.world_d_sunrise to (rise?.let { time.format(Instant.ofEpochMilli(it).atZone(zone)) } ?: "—"))
            add(R.string.world_d_sunset to (set?.let { time.format(Instant.ofEpochMilli(it).atZone(zone)) } ?: "—"))
            if (rise != null && set != null && set > rise) add(R.string.world_d_daylight to ((set - rise) / 60_000).let { "%d:%02d".format(Locale.ROOT, it / 60, it % 60) })
        }
        add(R.string.world_d_place to coordinates(clock.lat, clock.lon))
        val country = Locale("", clock.country).getDisplayCountry(locale)
        if (country.isNotEmpty()) add(R.string.world_d_country to country)
        add(R.string.world_d_tzdata to runCatching { android.icu.util.TimeZone.getTZDataVersion() }.getOrDefault("—"))
    }
    SkDialog(
        onDismiss = onDismiss, title = clock.nameIn(locale.language), icon = Icons.Rounded.Place, iconTint = SkUi.color(SkRole.ICON_VIEW), wide = true,
        buttons = {
            SkPill(stringResource(R.string.world_remove), destructive = true, icon = Icons.Rounded.Delete, onClick = onRemove)
            SkPill(stringResource(R.string.sk_close), main = true, onClick = onDismiss)
        },
    ) {
        Row(Modifier.verticalScroll(rememberScrollState())) {
            Column(Modifier.width(IntrinsicSize.Max)) {
                rows.forEach { (label, _) -> Text(stringResource(label), color = SkUi.color(SkRole.TEXT_NOTE), fontSize = 13.sp, lineHeight = 22.sp, maxLines = 1, softWrap = false) }
            }
            Spacer(Modifier.width(12.dp))
            SelectionContainer {
                Column { rows.forEach { (_, value) -> Text(value, color = SkUi.color(SkRole.DIALOG_TEXT), fontSize = 14.sp, lineHeight = 22.sp, maxLines = 1, softWrap = false) } }
            }
        }
    }
}

// ---------------------------------------------------------------- adding a city

@SuppressLint("MissingPermission")
internal fun deviceLocation(context: Context, onResult: (Location?) -> Unit) {
    val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return onResult(null)
    val provider = listOf(LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER).firstOrNull { runCatching { manager.isProviderEnabled(it) }.getOrDefault(false) }
        ?: return onResult(null)
    runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) manager.getCurrentLocation(provider, null, context.mainExecutor) { onResult(it) }
        else @Suppress("DEPRECATION") manager.requestSingleUpdate(provider, { onResult(it) }, Looper.getMainLooper())
    }.onFailure { onResult(null) }
}

/**
 * The search over the city list: the field in the filter look — magnifier, the count of what was
 * found against all, a cross that empties it — and the cities found beneath, the largest first.
 */
@Composable
internal fun CityPicker(height: androidx.compose.ui.unit.Dp = 260.dp, onPick: (City) -> Unit) {
    val context = LocalContext.current
    val locale = appLocale()
    var query by remember { mutableStateOf("") }
    var cities by remember { mutableStateOf<List<City>?>(null) }
    LaunchedEffect(Unit) { cities = GeoData.cities(context) }
    // The search runs beside the UI, and a new letter drops the search of the one before it; until an answer is in, the last one stays.
    var results by remember { mutableStateOf<List<City>?>(null) }
    var count by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(cities, query) {
        val all = cities ?: return@LaunchedEffect
        results = withContext(Dispatchers.Default) { Geo.search(all, query, 40) { isActive } }
        // The count needs the whole list, so it follows the rows instead of holding them up.
        count = if (query.isBlank()) null else withContext(Dispatchers.Default) { Geo.count(all, query) { isActive } }
    }
    val found = results
    val now = remember { Instant.now() }
    shiroikuma.jikan.sk.SkSearchField(query, { query = it }, stringResource(R.string.world_search_hint), Modifier.fillMaxWidth(), found = count, total = cities?.size)
    Spacer(Modifier.height(6.dp))
    val shape = RoundedCornerShape(12.dp)
    Column(Modifier.fillMaxWidth().height(height).border(SkUi.dp(SkSize.DIALOG_FRAME), SkUi.color(SkRole.DIALOG_FRAME), shape).clip(shape).verticalScroll(rememberScrollState())) {
        when {
            found == null -> RowNote(stringResource(R.string.world_loading))
            found.isEmpty() -> RowNote(stringResource(R.string.world_nothing_found))
            else -> found.forEachIndexed { i, city ->
                if (i > 0) SkDivider(Modifier.padding(horizontal = 10.dp))
                Row(Modifier.fillMaxWidth().clickable { onPick(city) }.padding(horizontal = 10.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Place, null, tint = SkUi.color(SkRole.ICON_VIEW), modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        Text(city.nameIn(locale.language), color = SkUi.color(SkRole.DIALOG_TEXT), fontSize = SkUi.size(SkSize.LABEL_SIZE).sp, maxLines = 1)
                        Text(Locale("", city.country).getDisplayCountry(locale), color = SkUi.color(SkRole.TEXT_NOTE), fontSize = SkUi.size(SkSize.NOTE_SIZE).sp, maxLines = 1)
                    }
                    val offset = runCatching { ZoneId.of(city.zone).rules.getOffset(now).totalSeconds }.getOrNull()
                    if (offset != null) Text(utcOffset(offset), color = SkUi.color(SkRole.TEXT_NOTE), fontSize = SkUi.size(SkSize.NOTE_SIZE).sp, maxLines = 1,
                        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace)
                }
            }
        }
    }
}

@Composable
private fun AddDialog(clocks: List<Clock>, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val locale = appLocale()
    val scope = rememberCoroutineScope()
    var manual by remember { mutableStateOf(false) }

    fun add(clock: Clock) { WorldStore.store(clocks + clock); onDismiss() }

    val looking = stringResource(R.string.world_location_looking)
    val failed = stringResource(R.string.world_location_failed)
    val locate = {
        SkToast.show(looking)
        deviceLocation(context) { location ->
            if (location == null) SkToast.show(failed, long = true)
            else scope.launch {
                val near = Geo.nearest(GeoData.cities(context), location.latitude, location.longitude)
                // The device is there, so its own zone is the place's zone.
                add(Clock(-System.currentTimeMillis(), near?.name.orEmpty(), near?.ja.orEmpty(), near?.cs.orEmpty(), near?.country.orEmpty(),
                    location.latitude, location.longitude, ZoneId.systemDefault().id))
            }
        }
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { granted ->
        if (granted.values.any { it }) locate() else SkToast.show(failed, long = true)
    }

    SkDialog(
        onDismiss = onDismiss, title = stringResource(R.string.world_add), icon = Icons.Rounded.AddLocationAlt, iconTint = SkUi.color(SkRole.ICON_VIEW), wide = true,
        buttons = { SkPill(stringResource(R.string.sk_cancel), onClick = onDismiss) },
    ) {
        CityPicker { add(Clock.of(it)) }
        Spacer(Modifier.height(8.dp))
        SkPill(stringResource(R.string.world_from_device), fillWidth = true, icon = Icons.Rounded.MyLocation, iconTint = SkUi.color(SkRole.ICON_CALL)) {
            val have = listOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION)
                .any { ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED }
            if (have) locate() else permission.launch(arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION))
        }
        Spacer(Modifier.height(6.dp))
        SkPill(stringResource(R.string.world_enter_place), fillWidth = true, opens = true, icon = Icons.Rounded.EditLocationAlt, iconTint = SkUi.color(SkRole.ICON_VIEW)) { manual = true }
    }
    if (manual) ManualDialog(onDismiss = { manual = false }) { name, lat, lon ->
        scope.launch {
            val near = Geo.nearest(GeoData.cities(context), lat, lon)
            // A place has no zone of its own in the list: it takes that of the nearest city.
            add(Clock(-System.currentTimeMillis(), name.ifBlank { near?.name.orEmpty() }, if (name.isBlank()) near?.ja.orEmpty() else "", if (name.isBlank()) near?.cs.orEmpty() else "",
                near?.country.orEmpty(), lat, lon, near?.zone ?: ZoneId.systemDefault().id))
        }
    }
}

@Composable
private fun ManualDialog(onDismiss: () -> Unit, onAdd: (String, Double, Double) -> Unit) {
    var name by remember { mutableStateOf("") }
    var lat by remember { mutableStateOf("") }
    var lon by remember { mutableStateOf("") }
    fun number(text: String, limit: Double) = text.trim().replace(',', '.').replace('−', '-').toDoubleOrNull()?.takeIf { abs(it) <= limit }
    val la = number(lat, 90.0)
    val lo = number(lon, 180.0)
    SkDialog(
        onDismiss = onDismiss, title = stringResource(R.string.world_enter_place), icon = Icons.Rounded.EditLocationAlt, iconTint = SkUi.color(SkRole.ICON_VIEW),
        buttons = {
            SkPill(stringResource(R.string.sk_cancel), onClick = onDismiss)
            SkPill(stringResource(R.string.world_add_place), main = true, enabled = la != null && lo != null) { if (la != null && lo != null) { onAdd(name, la, lo); onDismiss() } }
        },
    ) {
        SkField(name, { name = it }, stringResource(R.string.world_place_name), Modifier.fillMaxWidth())
        Spacer(Modifier.height(6.dp))
        SkField(lat, { lat = it }, stringResource(R.string.world_place_lat), Modifier.fillMaxWidth(), number = true)
        Spacer(Modifier.height(6.dp))
        SkField(lon, { lon = it }, stringResource(R.string.world_place_lon), Modifier.fillMaxWidth(), number = true)
        Spacer(Modifier.height(6.dp))
        Text(stringResource(R.string.world_place_note), color = SkUi.color(SkRole.TEXT_NOTE), fontSize = SkUi.size(SkSize.NOTE_SIZE).sp)
    }
}

// ---------------------------------------------------------------- on the UI page

/** The rows of the UI page's "World clock" section that are not colours or measures. */
@Composable
internal fun WorldSettings() {
    ChoiceRow(R.string.clock_format, listOf(R.string.clock_format_24, R.string.clock_format_12, R.string.clock_format_words), AppState.int(WorldStore.FORMAT, 0), Icons.Rounded.Schedule, level = 1) {
        AppState.set(WorldStore.FORMAT, it)
    }
    ToggleRow(stringResource(R.string.world_zones), AppState.bool(WorldStore.ZONES, true), description = stringResource(R.string.world_zones_note), icon = Icons.Rounded.GridOn) {
        AppState.set(WorldStore.ZONES, it)
    }
}

/** One band, as the list draws it. */
@Composable
internal fun WorldPreview() {
    val now by rememberSecondTick()
    BandRow(remember { WorldStore.parse("").first() }, now)
}

/** The sample of the UI page for the map: the flat map itself at the present moment, with the world clock's places. */
@Composable
internal fun MapPreview() {
    val now by rememberSecondTick()
    val clocks = remember(AppState.string(WorldStore.CLOCKS)) { WorldStore.parse(AppState.string(WorldStore.CLOCKS)) }
    WorldMap(false, clocks, now / 60_000 * 60_000, Modifier.fillMaxWidth().height(170.dp), interactive = false)
}
