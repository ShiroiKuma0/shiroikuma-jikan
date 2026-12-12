package shiroikuma.jikan.astro

import io.github.cosinekitty.astronomy.Aberration
import io.github.cosinekitty.astronomy.Body
import io.github.cosinekitty.astronomy.Direction
import io.github.cosinekitty.astronomy.EquatorEpoch
import io.github.cosinekitty.astronomy.Observer
import io.github.cosinekitty.astronomy.Refraction
import io.github.cosinekitty.astronomy.Time
import io.github.cosinekitty.astronomy.equator
import io.github.cosinekitty.astronomy.horizon
import io.github.cosinekitty.astronomy.illumination
import io.github.cosinekitty.astronomy.moonPhase
import io.github.cosinekitty.astronomy.searchAltitude
import io.github.cosinekitty.astronomy.searchHourAngle
import io.github.cosinekitty.astronomy.searchMoonPhase
import io.github.cosinekitty.astronomy.searchRiseSet
import io.github.cosinekitty.astronomy.seasons

/** Sun and moon as the screens need them: a thin layer over Astronomy Engine, in milliseconds and degrees. */
object Sky {
    private fun time(millis: Long) = Time.fromMillisecondsSince1970(millis)

    /** The next time after [from] at which the sun passes [altitude] going up ([rising]) or down; null where it does not within [days]. */
    fun sunAt(from: Long, lat: Double, lon: Double, altitude: Double, rising: Boolean, days: Double = 1.0): Long? =
        searchAltitude(Body.Sun, Observer(lat, lon, 0.0), if (rising) Direction.Rise else Direction.Set, time(from), days, altitude)?.toMillisecondsSince1970()

    /** The next rising or setting of the sun or the moon. */
    fun riseSet(moon: Boolean, from: Long, lat: Double, lon: Double, rising: Boolean, days: Double = 1.0): Long? =
        searchRiseSet(if (moon) Body.Moon else Body.Sun, Observer(lat, lon, 0.0), if (rising) Direction.Rise else Direction.Set, time(from), days)?.toMillisecondsSince1970()

    /** The next time the sun stands due south or north at its highest: local noon by the sun. */
    fun noon(from: Long, lat: Double, lon: Double): Long =
        searchHourAngle(Body.Sun, Observer(lat, lon, 0.0), 0.0, time(from)).time.toMillisecondsSince1970()

    /** Altitude and azimuth in degrees, with the usual refraction; azimuth from north through east. */
    fun where(moon: Boolean, at: Long, lat: Double, lon: Double): DoubleArray {
        val t = time(at)
        val observer = Observer(lat, lon, 0.0)
        val eq = equator(if (moon) Body.Moon else Body.Sun, t, observer, EquatorEpoch.OfDate, Aberration.Corrected)
        val h = horizon(t, observer, eq.ra, eq.dec, Refraction.Normal)
        return doubleArrayOf(h.altitude, h.azimuth)
    }

    /** The moon's phase angle: 0 new, 90 first quarter, 180 full, 270 last quarter. */
    fun moonPhaseAngle(at: Long): Double = moonPhase(time(at))

    /** The lit part of the moon's disc, 0 to 1. */
    fun moonLit(at: Long): Double = illumination(Body.Moon, time(at)).phaseFraction

    /** The next time after [from] at which the moon's phase angle is [angle]. */
    fun nextMoonPhase(from: Long, angle: Double): Long? = searchMoonPhase(angle, time(from), 40.0)?.toMillisecondsSince1970()

    /** The last new moon at or before [at]: the moon's age is counted from it. */
    fun lastNewMoon(at: Long): Long? {
        var found: Long? = null
        var from = at - 31L * 86_400_000
        while (true) {
            val next = nextMoonPhase(from, 0.0) ?: return found
            if (next > at) return found
            found = next
            from = next + 86_400_000
        }
    }

    /** The sun's ecliptic longitude of date in degrees, 0 at the March equinox. */
    fun sunLongitude(at: Long): Double = io.github.cosinekitty.astronomy.sunPosition(time(at)).elon

    /** The time within [days] after [from] at which the sun's longitude is [longitude]. */
    fun sunLongitudeAt(longitude: Double, from: Long, days: Double): Long? =
        io.github.cosinekitty.astronomy.searchSunLongitude(longitude, time(from), days)?.toMillisecondsSince1970()

    /** March equinox, June solstice, September equinox, December solstice of [year]. */
    fun seasonsOf(year: Int): LongArray = seasons(year).let {
        longArrayOf(it.marchEquinox.toMillisecondsSince1970(), it.juneSolstice.toMillisecondsSince1970(), it.septemberEquinox.toMillisecondsSince1970(), it.decemberSolstice.toMillisecondsSince1970())
    }
}
