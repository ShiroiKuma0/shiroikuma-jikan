package shiroikuma.jikan.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import shiroikuma.jikan.R
import shiroikuma.jikan.sk.SkRole
import shiroikuma.jikan.sk.SkSize
import shiroikuma.jikan.sk.SkUi
import shiroikuma.jikan.sk.skIconSize

/** How far a tab's sides lean, and by how much neighbouring tabs overlap. */
private val LEAN = 10.dp

/**
 * The tab bar: paper tabs standing on one line, each as wide as its icon and label, scrolling
 * sideways when they do not fit. The open tab stands in front and the line breaks under it. A tap
 * opens a tab; a long press lifts it, and the tabs reorder live under the finger. The gear at the
 * right end, which does not scroll, opens the UI page.
 *
 * With [preview] the bar is only drawn: nothing can be opened or moved.
 */
@Composable
fun FolderTabBar(preview: Boolean = false, onOpenUi: () -> Unit) {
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

    val line = SkUi.color(SkRole.TAB_INK)
    val frame = SkUi.dp(SkSize.TAB_FRAME)
    val labelSp = SkUi.size(SkSize.TAB_LABEL).sp
    val iconSize = skIconSize(labelSp)

    Row(
        Modifier.fillMaxWidth().background(SkUi.color(SkRole.TAB_GROUND)).drawBehind {
            // The line the tabs stand on; a tab behind redraws its own stretch, the open tab does not.
            val w = frame.toPx()
            if (w > 0f) drawLine(line, Offset(0f, size.height - w / 2), Offset(size.width, size.height - w / 2), w)
        },
        verticalAlignment = Alignment.Bottom,
    ) {
        Row(
            Modifier.weight(1f).horizontalScroll(rememberScrollState()).padding(start = 6.dp, end = 6.dp, top = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(-LEAN), verticalAlignment = Alignment.Bottom,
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
                                            if (moved) order = reordered(order, tab, pointer.x, bounds)
                                        }
                                        dragging = null
                                        if (moved) Tabs.storeVisibleOrder(order) else menu = tab
                                    }
                                }
                            })
                            .graphicsLayer { if (lifted) translationX = pointer.x - grab.x - slot.x }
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
        if (!preview) {
            Icon(
                Icons.Rounded.Settings, stringResource(R.string.sk_ui_title), tint = SkUi.color(SkRole.ICON_BUTTON),
                modifier = Modifier.padding(end = 4.dp, bottom = 4.dp).clip(CircleShape).combinedClickable(onLongClick = onOpenUi, onClick = onOpenUi).padding(8.dp).size(24.dp),
            )
        }
    }
}

/** Where the dragged tab belongs with the finger at [x]: past the middle of a neighbour, it takes that neighbour's place. */
private fun reordered(order: List<JikanTab>, tab: JikanTab, x: Float, bounds: Map<JikanTab, Rect>): List<JikanTab> {
    val from = order.indexOf(tab)
    val target = order.firstOrNull { it != tab && bounds[it]?.let { b -> x >= b.left && x <= b.right } == true } ?: return order
    val to = order.indexOf(target)
    val middle = bounds.getValue(target).center.x
    if (if (to > from) x < middle else x > middle) return order
    return order.toMutableList().apply { removeAt(from); add(to, tab) }
}
