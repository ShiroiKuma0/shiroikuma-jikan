package shiroikuma.jikan.geo

import java.io.BufferedReader
import java.io.DataInputStream
import java.io.InputStream
import java.io.InputStreamReader
import java.text.Normalizer
import java.util.zip.GZIPInputStream
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.max

/**
 * A shape of the map: a zone, or one polygon of land with its holes. Every ring is a closed line
 * of longitudes and latitudes in degrees, interleaved.
 */
class Shape(val name: String, val rings: List<FloatArray>) {
    /** West, south, east, north. */
    val bounds: FloatArray = floatArrayOf(180f, 90f, -180f, -90f).also { b ->
        rings.forEach { r ->
            for (i in r.indices step 2) {
                if (r[i] < b[0]) b[0] = r[i]; if (r[i] > b[2]) b[2] = r[i]
                if (r[i + 1] < b[1]) b[1] = r[i + 1]; if (r[i + 1] > b[3]) b[3] = r[i + 1]
            }
        }
    }
}

/** A city of the list. [ja] and [cs] are empty where the name is the same or unknown. */
data class City(
    val id: Long, val name: String, val ascii: String, val ja: String, val cs: String, val country: String,
    val lat: Double, val lon: Double, val population: Long, val zone: String,
) {
    /** The name in [language]; the plain name where that language has none. */
    fun nameIn(language: String): String = when (language) {
        "ja" -> ja.ifEmpty { name }
        "cs" -> cs.ifEmpty { name }
        else -> name
    }

    @Volatile private var foldedNames: Array<String>? = null

    /** The four names as a search compares them. Folded once and kept: folding is the costly part of a search. */
    fun folded(): Array<String> = foldedNames ?: arrayOf(Geo.fold(name), Geo.fold(ascii), Geo.fold(ja), Geo.fold(cs)).also { foldedNames = it }
}

object Geo {
    /** Reads a ring file as `.scratch/geo/pack.py` writes it. */
    fun readShapes(input: InputStream): List<Shape> = DataInputStream(input.buffered(1 shl 16)).use { d ->
        val magic = ByteArray(4).also { d.readFully(it) }
        require(String(magic, Charsets.US_ASCII) == "SKG1") { "not a ring file" }
        List(d.readInt()) {
            val name = d.readUTF()
            Shape(name, List(d.readInt()) {
                val n = d.readInt()
                val bytes = ByteArray(n * 4).also { d.readFully(it) }
                FloatArray(n * 2) { i ->
                    val v = ((bytes[i * 2].toInt() shl 8) or (bytes[i * 2 + 1].toInt() and 0xFF)).toShort()
                    if (i % 2 == 0) v * 180f / 32767f else v * 90f / 32767f
                }
            })
        }
    }

    /**
     * Japanese cities the source writes without their long vowels, by GeoNames id: the name with
     * macrons for English, and the Czech transcription. The plain spelling stays what a search finds.
     */
    private val LONG_VOWELS: Map<Long, Pair<String, String>> = mapOf(
        1850147L to ("Tōkyō" to "Tókjó"), 1853909L to ("Ōsaka" to "Ósaka"), 1859171L to ("Kōbe" to "Kóbe"), 1857910L to ("Kyōto" to "Kjóto"),
        1859307L to ("Kitakyūshū" to "Kitakjúšú"), 1862752L to ("Higashiōsaka" to "Higašiósaka"), 1859146L to ("Kōchi" to "Kóči"), 1859100L to ("Kōfu" to "Kófu"))

    /** The names of city [id] as the app writes them, or null where the source's own hold. */
    fun longVowels(id: Long): Pair<String, String>? = LONG_VOWELS[id]

    /** Reads the city list, largest first. */
    fun readCities(gzip: InputStream): List<City> = BufferedReader(InputStreamReader(GZIPInputStream(gzip, 1 shl 16), Charsets.UTF_8)).useLines { lines ->
        lines.mapNotNull { line ->
            val c = line.split('\t')
            if (c.size < 10) null
            else {
                val id = c[0].toLong(); val own = LONG_VOWELS[id]
                City(id, own?.first ?: c[1], if (own != null && c[2].isEmpty()) c[1] else c[2], c[3], own?.second ?: c[4], c[5], c[6].toDouble(), c[7].toDouble(), c[8].toLongOrNull() ?: 0, c[9])
            }
        }.toList()
    }

    /** Lower case, without accents: what a search compares. */
    fun fold(text: String): String {
        val lower = text.trim().lowercase()
        // Plain ASCII has no accents to take off.
        if (lower.all { it.code < 0x80 }) return lower
        return Normalizer.normalize(lower, Normalizer.Form.NFD).replace(MARKS, "")
    }

    private val MARKS = Regex("\\p{Mn}+")

    /**
     * The cities whose name in any of the three languages starts with [query], then those that
     * contain it; within each, the largest first. At most [limit]. [wanted] is asked along the way;
     * once it says no, the search stops and what it returns is of no use.
     */
    fun search(cities: List<City>, query: String, limit: Int = 60, wanted: () -> Boolean = { true }): List<City> {
        val q = fold(query)
        if (q.isEmpty()) return cities.take(limit)
        val starts = ArrayList<City>()
        val contains = ArrayList<City>()
        for ((i, c) in cities.withIndex()) {
            if (i and 0x3FF == 0 && !wanted()) return emptyList()
            val names = c.folded()
            when {
                names.any { it.isNotEmpty() && it.startsWith(q) } -> starts.add(c)
                names.any { it.contains(q) } -> if (contains.size < limit) contains.add(c)
            }
            if (starts.size >= limit) break
        }
        return (starts + contains).take(limit)
    }

    /** How many cities have [query] in a name, in any of the three languages. -1 once [wanted] says no. */
    fun count(cities: List<City>, query: String, wanted: () -> Boolean = { true }): Int {
        val q = fold(query)
        if (q.isEmpty()) return cities.size
        var n = 0
        for ((i, c) in cities.withIndex()) {
            if (i and 0x3FF == 0 && !wanted()) return -1
            if (c.folded().any { it.contains(q) }) n++
        }
        return n
    }

    /** The city nearest to a place, by distance on the sphere; null for an empty list. */
    fun nearest(cities: List<City>, lat: Double, lon: Double): City? {
        val k = cos(Math.toRadians(lat))
        return cities.minByOrNull { c ->
            var dl = abs(c.lon - lon); if (dl > 180) dl = 360 - dl
            val dx = dl * k; val dy = c.lat - lat
            dx * dx + dy * dy
        }
    }

    /**
     * [ring] with points added so that no edge is longer than [step] degrees. A long edge is
     * straight on the flat map, and must stay on that line when it is bent around the globe.
     */
    fun densify(ring: FloatArray, step: Float = 3f): FloatArray {
        val out = ArrayList<Float>(ring.size + 16)
        val n = ring.size / 2
        for (i in 0 until n) {
            val x0 = ring[i * 2]; val y0 = ring[i * 2 + 1]
            out.add(x0); out.add(y0)
            if (i + 1 < n) {
                val x1 = ring[i * 2 + 2]; val y1 = ring[i * 2 + 3]
                val parts = ceil(max(abs(x1 - x0), abs(y1 - y0)) / step).toInt()
                for (k in 1 until parts) { out.add(x0 + (x1 - x0) * k / parts); out.add(y0 + (y1 - y0) * k / parts) }
            }
        }
        return out.toFloatArray()
    }

    /** Whether the edge between two points only closes a shape at the edge of the map, and is no coast or border. */
    fun isSeam(lon0: Float, lat0: Float, lon1: Float, lat1: Float): Boolean =
        (abs(lon0) > 179.98f && abs(lon1) > 179.98f && lon0 * lon1 > 0) || (lat0 < -89.9f && lat1 < -89.9f) || (lat0 > 89.9f && lat1 > 89.9f)
}
