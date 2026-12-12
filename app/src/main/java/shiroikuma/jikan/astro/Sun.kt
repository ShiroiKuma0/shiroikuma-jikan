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
import io.github.cosinekitty.astronomy.searchRiseSet
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/**
 * The sun, two ways. The quick formulas (the low-precision ones of the Astronomical Almanac, good
 * to a few hundredths of a degree) colour bands and maps, thousands of points a frame; the exact
 * times of rising and setting come from Astronomy Engine.
 */
object Sun {
    private const val RAD = Math.PI / 180.0

    /** Where the sun stands overhead at [millis]: latitude and longitude in degrees. */
    fun subsolar(millis: Long): DoubleArray {
        val d = millis / 86_400_000.0 - 10_957.5                      // days since J2000.0
        val g = (357.529 + 0.98560028 * d) * RAD
        val l = (280.459 + 0.98564736 * d + 1.915 * sin(g) + 0.020 * sin(2 * g)) * RAD
        val e = (23.439 - 0.00000036 * d) * RAD
        val ra = atan2(cos(e) * sin(l), cos(l)) / RAD
        val dec = asin(sin(e) * sin(l)) / RAD
        val gmst = (18.697374558 + 24.06570982441908 * d) * 15.0     // degrees
        var lon = (ra - gmst) % 360.0
        if (lon > 180) lon -= 360.0
        if (lon < -180) lon += 360.0
        return doubleArrayOf(dec, lon)
    }

    /** The sun's altitude in degrees at a place, given [subsolar] of the instant. No refraction. */
    fun altitude(subsolar: DoubleArray, lat: Double, lon: Double): Double {
        val s = sin(lat * RAD) * sin(subsolar[0] * RAD) + cos(lat * RAD) * cos(subsolar[0] * RAD) * cos((lon - subsolar[1]) * RAD)
        return asin(s.coerceIn(-1.0, 1.0)) / RAD
    }

    fun altitude(millis: Long, lat: Double, lon: Double): Double = altitude(subsolar(millis), lat, lon)

    /** The altitude as Astronomy Engine has it, without refraction: what the quick formula is tested against. */
    fun altitudeExact(millis: Long, lat: Double, lon: Double): Double {
        val time = Time.fromMillisecondsSince1970(millis)
        val observer = Observer(lat, lon, 0.0)
        val eq = equator(Body.Sun, time, observer, EquatorEpoch.OfDate, Aberration.Corrected)
        return horizon(time, observer, eq.ra, eq.dec, Refraction.None).altitude
    }

    /** The next sunrise after [fromMillis], within [days]; null where the sun does not rise in that span. */
    fun nextRise(fromMillis: Long, lat: Double, lon: Double, days: Double = 1.0): Long? =
        searchRiseSet(Body.Sun, Observer(lat, lon, 0.0), Direction.Rise, Time.fromMillisecondsSince1970(fromMillis), days)?.toMillisecondsSince1970()

    /** The next sunset after [fromMillis], within [days]; null where the sun does not set in that span. */
    fun nextSet(fromMillis: Long, lat: Double, lon: Double, days: Double = 1.0): Long? =
        searchRiseSet(Body.Sun, Observer(lat, lon, 0.0), Direction.Set, Time.fromMillisecondsSince1970(fromMillis), days)?.toMillisecondsSince1970()
}
