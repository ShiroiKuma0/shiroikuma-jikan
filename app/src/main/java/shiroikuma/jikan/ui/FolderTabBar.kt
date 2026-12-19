package shiroikuma.jikan.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.gestures.rememberScrollableState
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import shiroikuma.jikan.R
import shiroikuma.jikan.sk.SkRole
import shiroikuma.jikan.sk.SkSize
import shiroikuma.jikan.sk.SkUi
import shiroikuma.jikan.sk.skIconSize
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/** How far a tab's sides lean, and by how much neighbouring tabs overlap. */
private val LEAN = 10.dp

/**
 * The tab bar: paper tabs standing on a line, each as wide as its icon and label; those that do
 * not fit go on to a further line, so that every tab is in sight. The open tab stands in front
 * and the line breaks under it. A tap opens a tab; a long press lifts it, and the tabs reorder
 * live under the finger, across the lines. The gear at the right end opens the UI page.
 *
 * The bar takes at most the share [SkSize.TAB_SHARE] of [room], the height of the screen it stands
 * on. Where the tabs would need more lines than that, the lines grow wider than the screen instead
 * and are moved sideways together, by a finger or by the arrow that stands at each side where
 * more tabs lie; the open tab is brought into sight.
 *
 * With [preview] the bar is only drawn: nothing can be opened or moved.
 */
@Composable
fun FolderTabBar(preview: Boolean = false, room: Dp = Dp.Unspecified, onOpenUi: () -> Unit) {
    val incoming = Tabs.visible()
    val current = Tabs.current()
    var order by remember { mutableStateOf(incoming) }
    var dragging by remember { mutableStateOf<JikanTab?>(null) }
    // The tab whose menu is open: a long touch let go without a move opens it.
    var menu by remember { mutableStateOf<JikanTab?>(null) }
    // In root coordinates: the finger, where in the tab it took hold, and the tab's place in the row.
    var pointer by remember { mutableStateOf(Offset.Zero) }
    var grab by remember { mutableStateOf(Offset.Zero) }
    var slot by remember { mutableStateOf(Offset.Zero) }
    val bounds = remember { HashMap<JikanTab, Rect>() }
    LaunchedEffect(incoming) { if (dragging == null) order = incoming }
    // Where each line of tabs ends, from the top of the tabs.
    var lines by remember { mutableStateOf(listOf<Int>()) }
    // Sideways: how far the lines are moved, how far they can be, each tab's stretch in them, and the width in sight.
    var scroll by remember { mutableFloatStateOf(0f) }
    var extra by remember { mutableIntStateOf(0) }
    var spans by remember { mutableStateOf(listOf<IntRange>()) }
    var sight by remember { mutableIntStateOf(0) }
    val scroller = rememberScrollableState { delta ->
        val to = (scroll - delta).coerceIn(0f, extra.toFloat())
        val used = scroll - to
        scroll = to
        used
    }
    val scope = rememberCoroutineScope()
    val limit = if (preview || !room.isSpecified) Dp.Unspecified else room * (SkUi.size(SkSize.TAB_SHARE) / 100f) - TOP
    val margin = with(LocalDensity.current) { 28.dp.toPx() }
    LaunchedEffect(extra) { if (scroll > extra) scroll = extra.toFloat() }
    // The open tab comes into sight when another is opened or the lines are laid anew; a finger may then move them away again.
    LaunchedEffect(current, spans, extra, sight) {
        val span = spans.getOrNull(order.indexOf(current))
        if (span != null && extra > 0 && sight > 0 && dragging == null) {
            val to = when {
                span.first - margin < scroll -> span.first - margin
                span.last + margin > scroll + sight -> span.last + margin - sight
                else -> scroll
            }.coerceIn(0f, extra.toFloat())
            if (to != scroll) scroller.animateScrollBy(scroll - to)
        }
    }

    val line = SkUi.color(SkRole.TAB_INK)
    val frame = SkUi.dp(SkSize.TAB_FRAME)
    val labelSp = SkUi.size(SkSize.TAB_LABEL).sp
    val iconSize = skIconSize(labelSp)

    Box(
        Modifier.fillMaxWidth().background(SkUi.color(SkRole.TAB_GROUND))
            .scrollable(scroller, Orientation.Horizontal, enabled = extra > 0 && dragging == null)
            .drawBehind {
            // The lines the tabs stand on, one under each row; a tab behind redraws its own stretch, the open tab does not.
            val w = frame.toPx()
            val top = TOP.toPx()
            if (w > 0f) (lines.dropLast(1).map { top + it } + size.height).forEach { y -> drawLine(line, Offset(0f, y - w / 2), Offset(size.width, y - w / 2), w) }
        },
    ) {
        // The cog takes room in the top row only; the rows under it run the whole width.
        TabRows(
            Modifier.fillMaxWidth().padding(start = 6.dp, end = 6.dp, top = TOP).onSizeChanged { sight = it.width }, if (preview) 0.dp else 40.dp, limit, { scroll },
            { if (it != lines) lines = it }, { more, each -> if (more != extra) extra = more; if (each != spans) spans = each },
        ) {
            order.forEach { tab ->
                key(tab) {
                    val front = tab == current
                    val lifted = dragging == tab
                    val ink = SkUi.color(if (front) SkRole.TAB_INK else SkRole.TAB_INK_BEHIND)
                    val ground = SkUi.color(if (front) SkRole.TAB_FRONT_GROUND else SkRole.TAB_GROUND)
                    Row(
                        Modifier.zIndex(if (lifted) 2f else if (front) 1f else 0f)
                            .onGloballyPositioned {
                                val rect = it.boundsInRoot()
                                bounds[tab] = rect
                                if (dragging == tab) slot = rect.topLeft
                            }
                            .then(if (preview) Modifier else Modifier.pointerInput(tab) {
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false)
                                    val held = awaitLongPressOrCancellation(down.id)
                                    if (held == null) {
                                        // Let go before the long press: a tap, unless the bar was scrolled instead.
                                        val up = currentEvent.changes.firstOrNull { it.id == down.id }
                                        if (up != null && !up.pressed && (up.position - down.position).getDistance() < viewConfiguration.touchSlop) Tabs.open(tab)
                                    } else {
                                        val place = bounds[tab]?.topLeft ?: Offset.Zero
                                        slot = place
                                        grab = held.position
                                        pointer = place + held.position
                                        dragging = tab
                                        var moved = false
                                        drag(held.id) { change ->
                                            pointer += change.positionChange()
                                            change.consume()
                                            if ((pointer - place - grab).getDistance() > viewConfiguration.touchSlop) moved = true
                                            if (moved) order = reordered(order, tab, pointer, slot, bounds)
                                        }
                                        dragging = null
                                        if (moved) Tabs.storeVisibleOrder(order) else menu = tab
                                    }
                                }
                            })
                            .graphicsLayer { if (lifted) { translationX = pointer.x - grab.x - slot.x; translationY = pointer.y - grab.y - slot.y } }
                            .drawBehind {
                                val w = frame.toPx()
                                val lean = LEAN.toPx()
                                val r = 7.dp.toPx()
                                val h = size.height
                                val top = w / 2
                                val shape = Path().apply {
                                    moveTo(0f, h)
                                    lineTo(lean * 0.55f, top + r)
                                    quadraticTo(lean, top, lean + r, top)
                                    lineTo(size.width - lean - r, top)
                                    quadraticTo(size.width - lean, top, size.width - lean * 0.55f, top + r)
                                    lineTo(size.width, h)
                                }
                                drawPath(shape, ground)
                                if (w > 0f) {
                                    drawPath(shape, ink, style = Stroke(if (front || lifted) w else w * 0.625f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                                    if (!front) drawLine(line, Offset(0f, h - w / 2), Offset(size.width, h - w / 2), w)
                                }
                            }
                            .padding(start = LEAN + 8.dp, end = LEAN + 8.dp, top = 7.dp, bottom = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(tab.icon, null, tint = SkUi.color(tab.tint), modifier = Modifier.size(iconSize))
                        Spacer(Modifier.width(iconSize / 3))
                        Text(stringResource(tab.label), color = ink, fontSize = labelSp, fontWeight = if (front) FontWeight.Bold else null, maxLines = 1, softWrap = false)
                        shiroikuma.jikan.sk.SkMenu(menu == tab, { menu = null }) {
                            shiroikuma.jikan.sk.SkMenuHeader(stringResource(tab.label))
                            // The last tab of the bar cannot be hidden: a bar with none would leave nothing to open.
                            shiroikuma.jikan.sk.SkMenuItem(stringResource(R.string.tab_hide), { menu = null; Tabs.setShown(tab, false) }, icon = Icons.Rounded.VisibilityOff, tint = SkRole.ICON_BLOCK, enabled = order.size > 1)
                            shiroikuma.jikan.sk.SkMenuItem(stringResource(R.string.tabs_show_all), { menu = null; Tabs.showAll() }, icon = Icons.Rounded.Visibility, tint = SkRole.ICON_CALL, enabled = Tabs.hidden().isNotEmpty())
                            shiroikuma.jikan.sk.SkMenuDivider()
                            shiroikuma.jikan.sk.SkMenuItem(stringResource(R.string.sk_ui_title), { menu = null; onOpenUi() }, icon = Icons.Rounded.Settings, opens = true)
                        }
                    }
                }
            }
        }
        // An arrow at each side where more tabs lie, over the whole height of the lines; a tap moves them on.
        if (extra > 0) Row(Modifier.matchParentSize().padding(top = TOP)) {
            val ground = SkUi.color(SkRole.TAB_GROUND)
            if (scroll > 0.5f) Box(
                Modifier.fillMaxHeight().width(34.dp).background(Brush.horizontalGradient(listOf(ground, ground, ground.copy(alpha = 0f))))
                    .clickable { scope.launch { scroller.animateScrollBy(sight * 0.8f) } },
                contentAlignment = Alignment.CenterStart,
            ) { Icon(Icons.Rounded.ChevronLeft, null, tint = line, modifier = Modifier.size(28.dp)) }
            Spacer(Modifier.weight(1f))
            // Clear of the cog: under it where there are two lines or more, beside it on a single one.
            if (scroll < extra - 0.5f) Box(
                Modifier.padding(top = if (lines.size > 1) 40.dp else 0.dp, end = if (lines.size > 1) 0.dp else 44.dp).fillMaxHeight().width(34.dp)
                    .background(Brush.horizontalGradient(listOf(ground.copy(alpha = 0f), ground, ground)))
                    .clickable { scope.launch { scroller.animateScrollBy(-sight * 0.8f) } },
                contentAlignment = Alignment.CenterEnd,
            ) { Icon(Icons.Rounded.ChevronRight, null, tint = line, modifier = Modifier.size(28.dp)) }
        }
        if (!preview) {
            Icon(
                Icons.Rounded.Settings, stringResource(R.string.sk_ui_title), tint = SkUi.color(SkRole.ICON_BUTTON),
                // In the top row, at the right, however many rows there are; tabs moved sideways pass behind it.
                modifier = Modifier.align(Alignment.TopEnd).padding(end = 4.dp, top = TOP - 2.dp).clip(CircleShape)
                    .then(if (extra > 0) Modifier.background(SkUi.color(SkRole.TAB_GROUND)) else Modifier)
                    .combinedClickable(onLongClick = onOpenUi, onClick = onOpenUi).padding(8.dp).size(24.dp),
            )
        }
    }
}

/** The room above the tabs. */
private val TOP = 6.dp

/**
 * The tabs in rows: each row is filled from the left, neighbours overlapping by [LEAN], and a tab that does not fit begins the next row.
 * The first row is shorter by [cog], the room of the cog at its right. Rows that would stand higher than [limit] are not added: the
 * rows are laid as wide as it takes to hold every tab in the rows there is room for, and stand moved to the left by [scroll].
 * [onRows] hears where each row ends; [onSpans] how far the rows reach past the width, and each tab's stretch in them.
 */
@Composable
private fun TabRows(modifier: Modifier, cog: Dp, limit: Dp, scroll: () -> Float, onRows: (List<Int>) -> Unit, onSpans: (Int, List<IntRange>) -> Unit, content: @Composable () -> Unit) {
    Layout(content, modifier) { measurables, constraints ->
        val overlap = LEAN.roundToPx()
        val cogPx = cog.roundToPx()
        val tabs = measurables.map { it.measure(constraints.copy(minWidth = 0, minHeight = 0)) }
        fun rowsAt(width: Int): List<List<Placeable>> {
            val rows = ArrayList<MutableList<Placeable>>()
            var x = 0
            tabs.forEach { p ->
                if (rows.isEmpty() || x + p.width > width - (if (rows.size == 1) cogPx else 0)) { rows += ArrayList<Placeable>(); x = 0 }
                rows.last() += p
                x += p.width - overlap
            }
            return rows
        }
        val tall = tabs.maxOfOrNull { it.height } ?: 0
        val most = if (limit.isSpecified && tall > 0) (limit.roundToPx() / tall).coerceAtLeast(1) else Int.MAX_VALUE
        var rows = rowsAt(constraints.maxWidth)
        if (rows.size > most) {
            // The narrowest width at which the tabs need no more rows than there is room for.
            var low = constraints.maxWidth
            var high = tabs.sumOf { it.width } + cogPx
            while (low < high) {
                val mid = (low + high) / 2
                if (rowsAt(mid).size <= most) high = mid else low = mid + 1
            }
            rows = rowsAt(low)
        }
        val spans = ArrayList<IntRange>()
        var reach = 0
        rows.forEachIndexed { i, row ->
            var px = 0
            row.forEach { spans += px until px + it.width; px += it.width - overlap }
            reach = maxOf(reach, px + overlap + (if (i == 0) cogPx else 0))
        }
        val more = (reach - constraints.maxWidth).coerceAtLeast(0)
        onSpans(more, spans)
        val heights = rows.map { row -> row.maxOf { it.height } }
        var sum = 0
        onRows(heights.map { sum += it; sum })
        layout(constraints.maxWidth, heights.sum()) {
            val moved = scroll().roundToInt().coerceIn(0, more)
            var y = 0
            rows.forEachIndexed { i, row ->
                var px = -moved
                row.forEach { it.place(px, y + heights[i] - it.height); px += it.width - overlap }
                y += heights[i]
            }
        }
    }
}

/**
 * Where the dragged tab belongs with the finger at [at]: on a neighbour of its own row it takes
 * that neighbour's place once past its middle, on a tab of another row at once. [slot] is where
 * the dragged tab lies in its row.
 */
private fun reordered(order: List<JikanTab>, tab: JikanTab, at: Offset, slot: Offset, bounds: Map<JikanTab, Rect>): List<JikanTab> {
    val from = order.indexOf(tab)
    val target = order.firstOrNull { it != tab && bounds[it]?.contains(at) == true } ?: return order
    val to = order.indexOf(target)
    val rect = bounds.getValue(target)
    val sameRow = kotlin.math.abs(slot.y - rect.top) < rect.height / 2
    if (sameRow && (if (to > from) at.x < rect.center.x else at.x > rect.center.x)) return order
    return order.toMutableList().apply { removeAt(from); add(to, tab) }
}
