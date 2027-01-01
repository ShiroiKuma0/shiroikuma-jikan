package shiroikuma.jikan.ui.koyomi

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ShoppingBasket
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import shiroikuma.jikan.R
import shiroikuma.jikan.koyomi.Czech
import shiroikuma.jikan.sk.SkRole
import shiroikuma.jikan.sk.SkUi

// The mark of a Czech holiday on which the law closes the shops (zákon č. 223/2016 Sb.): a basket crossed out from the top
// right to the bottom left, chosen by 白い熊 from a preview on 2026-12-31. Light red where the shops are closed all day — pure
// red was hard to read on black (白い熊, 2027-01-01) —, orange where they close at 12 o'clock.

internal fun shopsRole(shops: Czech.Shops): SkRole = if (shops == Czech.Shops.CLOSED) SkRole.KOYOMI_CZ_SHOPS else SkRole.KOYOMI_CZ_SHOPS_NOON

/** The crossed-out basket in a square of [edge] pixels at [at]; the [ground] parts the stroke from the basket. */
internal fun DrawScope.shopsBasket(basket: Painter, color: Color, ground: Color, at: Offset, edge: Float) {
    translate(at.x, at.y) { with(basket) { draw(Size(edge, edge), colorFilter = ColorFilter.tint(color)) } }
    val from = Offset(at.x + edge * 0.95f, at.y + edge * 0.05f); val to = Offset(at.x + edge * 0.05f, at.y + edge * 0.95f)
    drawLine(ground, from, to, edge * 0.225f, StrokeCap.Butt)
    drawLine(color, from, to, edge * 0.11f, StrokeCap.Round)
}

/**
 * What a square of the month draws into its top right corner for [shops]: the basket, and "12" under it where the shops
 * close at noon. The square keeps its size: the basket is as tall as the figures of the day's number and level with them,
 * and smaller only where the room beside the number is too narrow for that.
 */
@Composable
internal fun shopsCorner(shops: Czech.Shops?, inMonth: Boolean, isChosen: Boolean): (DrawScope.(BesideNumber) -> Unit)? {
    if (shops == null) return null
    val basket = rememberVectorPainter(Icons.Rounded.ShoppingBasket)
    val color = SkUi.color(if (inMonth) shopsRole(shops) else SkRole.KOYOMI_OTHER)
    val ground = SkUi.color(if (isChosen) SkRole.KOYOMI_CHOSEN else SkRole.KOYOMI_GROUND)
    val measurer = rememberTextMeasurer()
    return { number ->
        // the basket itself is 19 of the 24 units of its icon tall, and begins 2 below the top
        val edge = minOf(number.tall * 24f / 19f, number.room - 6.dp.toPx()).coerceAtLeast(11.dp.toPx())
        val at = Offset(size.width - 4.dp.toPx() - edge, number.top + (number.tall - edge * 19f / 24f) / 2f - edge * 2f / 24f)
        shopsBasket(basket, color, ground, at, edge)
        if (shops == Czech.Shops.FROM_NOON) {
            val noon = measurer.measure("12", TextStyle(color = color, fontSize = (edge * 0.47f).toSp(), fontWeight = FontWeight.Bold), maxLines = 1)
            drawText(noon, topLeft = Offset(at.x + edge - noon.size.width, at.y + edge - 2.dp.toPx()))
        }
    }
}

/** The basket and, written out, what the law orders for the shops: in the list of the year, under the chosen day and in a holiday's dialog. */
@Composable
internal fun ShopsLine(shops: Czech.Shops, textSp: Int, modifier: Modifier = Modifier, ground: SkRole = SkRole.GROUND, gap: Dp = 6.dp, edge: Dp? = null) {
    val color = SkUi.color(shopsRole(shops)); val under = SkUi.color(ground)
    val basket = rememberVectorPainter(Icons.Rounded.ShoppingBasket)
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Canvas(Modifier.size(edge ?: with(LocalDensity.current) { (textSp * 1.25f).sp.toDp() })) { shopsBasket(basket, color, under, Offset.Zero, size.minDimension) }
        Spacer(Modifier.width(gap))
        Text(stringResource(if (shops == Czech.Shops.CLOSED) R.string.svatky_shops_closed else R.string.svatky_shops_noon), color = color, fontSize = textSp.sp, fontWeight = FontWeight.Medium)
    }
}
