package shiroikuma.jikan.ui.world

import android.content.Context
import java.time.ZoneId
import java.time.ZoneOffset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import shiroikuma.jikan.geo.City
import shiroikuma.jikan.geo.Geo
import shiroikuma.jikan.geo.Shape
import shiroikuma.jikan.ui.AppState

/** A row of the world clock: a city of the list, or a place 白い熊 entered. */
data class Clock(val id: Long, val name: String, val ja: String, val cs: String, val country: String, val lat: Double, val lon: Double, val zone: String) {
    fun nameIn(language: String): String = when (language) {
        "ja" -> ja.ifEmpty { name }
        "cs" -> cs.ifEmpty { name }
        else -> name
    }

    /** The zone; UTC where this system does not know the id. */
    val zoneId: ZoneId get() = runCatching { ZoneId.of(zone) }.getOrDefault(ZoneOffset.UTC)

    fun toJson(): JSONObject = JSONObject().put("id", id).put("name", name).put("ja", ja).put("cs", cs).put("cc", country).put("lat", lat).put("lon", lon).put("tz", zone)

    companion object {
        fun of(city: City) = Clock(city.id, city.name, city.ja, city.cs, city.country, city.lat, city.lon, city.zone)
        // A clock stored by an earlier build takes the names as the app writes them now.
        fun of(o: JSONObject) = Clock(o.optLong("id"), shiroikuma.jikan.geo.Geo.longVowels(o.optLong("id"))?.first ?: o.optString("name"), o.optString("ja"), shiroikuma.jikan.geo.Geo.longVowels(o.optLong("id"))?.second ?: o.optString("cs"), o.optString("cc"), o.optDouble("lat", 0.0), o.optDouble("lon", 0.0), o.optString("tz", "UTC"))
    }
}

/** The world clock's rows and view, kept in the app's own state. */
object WorldStore {
    const val CLOCKS = "world_clocks"

    /** 0 the list, 1 the map, 2 the globe. */
    const val VIEW = "world_view"
    const val ZONES = "world_zones"

    /** How a row writes the time: 0 24-hour digits, 1 12-hour digits, 2 Japanese words. */
    const val FORMAT = "world_format"
    const val MAP_LON = "world_map_lon"
    const val MAP_LAT = "world_map_lat"
    const val MAP_ZOOM = "world_map_zoom"
    const val GLOBE_LON = "world_globe_lon"
    const val GLOBE_LAT = "world_globe_lat"
    const val GLOBE_ZOOM = "world_globe_zoom"

    /** The height in dp of the globe under the list, 0 while it is put away; and the height it had last. */
    const val SHEET = "world_sheet"
    const val SHEET_LAST = "world_sheet_last"

    private val first = listOf(
        Clock(1850147, "Tōkyō", "東京", "Tókjó", "JP", 35.6895, 139.6917, "Asia/Tokyo"),
        Clock(3067696, "Prague", "プラハ", "Praha", "CZ", 50.0880, 14.4208, "Europe/Prague"),
        Clock(2643743, "London", "ロンドン", "Londýn", "GB", 51.5085, -0.1257, "Europe/London"),
        Clock(5128581, "New York City", "ニューヨーク", "New York", "US", 40.7143, -74.0060, "America/New_York"),
        Clock(5368361, "Los Angeles", "ロサンゼルス", "", "US", 34.0522, -118.2437, "America/Los_Angeles"),
        Clock(2147714, "Sydney", "シドニー", "", "AU", -33.8679, 151.2073, "Australia/Sydney"),
    )

    fun parse(json: String): List<Clock> {
        if (json.isEmpty()) return first
        return runCatching { JSONArray(json).let { a -> List(a.length()) { Clock.of(a.getJSONObject(it)) } } }.getOrDefault(first)
    }

    fun store(clocks: List<Clock>) = AppState.set(CLOCKS, JSONArray().apply { clocks.forEach { put(it.toJson()) } }.toString())

    fun float(key: String, default: Float): Float = AppState.string(key).toFloatOrNull() ?: default
    fun setFloat(key: String, value: Float) = AppState.set(key, value.toString())
}

/** The packed data of the map and the city list, read from the assets once, off the main thread. */
object GeoData {
    private val lock = Mutex()
    private var cities: List<City>? = null
    private val shapes = HashMap<String, List<Shape>>()

    // The file is gzip under a name that does not end in .gz: the packager unpacks and renames every asset that does.
    suspend fun cities(context: Context): List<City> = lock.withLock {
        cities ?: withContext(Dispatchers.IO) { context.assets.open("geo/cities.bin").use(Geo::readCities) }.also { cities = it }
    }

    /** [name] is "land_110m", "land_50m", "land_10m", "zones_coarse" or "zones_fine". */
    suspend fun shapes(context: Context, name: String): List<Shape> = lock.withLock {
        shapes[name] ?: withContext(Dispatchers.IO) { context.assets.open("geo/$name.bin").use(Geo::readShapes) }.also { shapes[name] = it }
    }
}
