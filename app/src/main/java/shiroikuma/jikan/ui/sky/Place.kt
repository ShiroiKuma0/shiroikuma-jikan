package shiroikuma.jikan.ui.sky

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Place
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import shiroikuma.jikan.R
import shiroikuma.jikan.koyomi.Futeiji
import shiroikuma.jikan.astro.Sky
import shiroikuma.jikan.sk.SkDialog
import shiroikuma.jikan.sk.SkPill
import shiroikuma.jikan.sk.SkRole
import shiroikuma.jikan.sk.SkUi
import shiroikuma.jikan.ui.AppState
import shiroikuma.jikan.ui.appLocale
import shiroikuma.jikan.ui.world.Clock
import shiroikuma.jikan.ui.world.WorldStore

/** The place the sky is reckoned for: one of the world clock's rows, the first until another is chosen. */
object Place {
    private const val KEY = "sky_place"
    fun all(): List<Clock> = WorldStore.parse(AppState.string(WorldStore.CLOCKS))
    fun current(): Clock = all().let { list -> list.firstOrNull { it.id.toString() == AppState.string(KEY) } ?: list.first() }
    fun choose(clock: Clock) = AppState.set(KEY, clock.id.toString())
}

/** The pill that names the place and opens the list to choose another. */
@Composable
internal fun PlacePill() {
    var open by remember { mutableStateOf(false) }
    val language = appLocale().language
    val current = Place.current()
    SkPill(current.nameIn(language), opens = true, icon = Icons.Rounded.Place, iconTint = SkUi.color(SkRole.ICON_CONTACT)) { open = true }
    if (open) SkDialog(onDismiss = { open = false }, title = stringResource(R.string.sky_place), icon = Icons.Rounded.Place, buttons = { SkPill(stringResource(R.string.sk_cancel)) { open = false } }) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Place.all().forEach { clock -> SkPill(clock.nameIn(language), main = clock.id == current.id, fillWidth = true, icon = Icons.Rounded.Place, iconTint = SkUi.color(SkRole.ICON_CONTACT)) { Place.choose(clock); open = false } }
        }
    }
}

/**
 * The half day [at] lies in, by the unequal hours: from 明け六つ to 暮れ六つ or from 暮れ六つ to the
 * next 明け六つ. Where the sun does not reach that depth below the horizon — high latitudes in
 * summer — or never comes up to it, [fixed] is true and the halves are 6:00 to 18:00 by the clock.
 */
class HalfDay(val start: Long, val end: Long, val night: Boolean, val fixed: Boolean)

fun halfDay(at: Long, clock: Clock): HalfDay {
    val day = 86_400_000L
    fun cross(from: Long, rising: Boolean) = Sky.sunAt(from, clock.lat, clock.lon, Futeiji.ALTITUDE, rising, 1.2)
    val dawnBefore = cross(at - day - day / 5, true)?.let { first -> cross(first + 60_000, true)?.takeIf { it <= at } ?: first.takeIf { it <= at } }
    val duskBefore = cross(at - day - day / 5, false)?.let { first -> cross(first + 60_000, false)?.takeIf { it <= at } ?: first.takeIf { it <= at } }
    val dawnAfter = cross(at, true)
    val duskAfter = cross(at, false)
    if (dawnBefore != null && duskBefore != null && dawnAfter != null && duskAfter != null && at - maxOf(dawnBefore, duskBefore) < day && minOf(dawnAfter, duskAfter) - at < day) {
        return if (dawnBefore > duskBefore) HalfDay(dawnBefore, duskAfter, night = false, fixed = false) else HalfDay(duskBefore, dawnAfter, night = true, fixed = false)
    }
    val local = java.time.Instant.ofEpochMilli(at).atZone(clock.zoneId)
    val six = local.toLocalDate().atTime(6, 0).atZone(clock.zoneId).toInstant().toEpochMilli()
    val h12 = day / 2
    return when {
        at < six -> HalfDay(six - h12, six, night = true, fixed = true)
        at < six + h12 -> HalfDay(six, six + h12, night = false, fixed = true)
        else -> HalfDay(six + h12, six + day, night = true, fixed = true)
    }
}
