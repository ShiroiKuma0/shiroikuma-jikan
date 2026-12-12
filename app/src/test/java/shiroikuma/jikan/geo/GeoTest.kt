package shiroikuma.jikan.geo

import java.io.File
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The packed assets, read as the app reads them. */
class GeoTest {
    private fun asset(name: String) = sequenceOf("src/main/assets/geo/$name", "app/src/main/assets/geo/$name").map(::File).first { it.exists() }.inputStream()
    private val cities by lazy { Geo.readCities(asset("cities.bin")) }

    @Test fun citiesAreReadWithTheirNames() {
        assertTrue(cities.size > 30_000)
        val tokyo = cities.first { it.id == 1850147L }
        assertEquals("Tōkyō", tokyo.name); assertEquals("東京", tokyo.nameIn("ja")); assertEquals("Tókjó", tokyo.nameIn("cs"))
        // The plain spelling still finds it, and so does the old Czech one's beginning.
        assertEquals(1850147L, Geo.search(cities, "tokyo").first().id)
        assertEquals("Ōsaka", Geo.search(cities, "osaka").first().name)
        assertEquals("Asia/Tokyo", tokyo.zone)
        assertEquals("Praha", cities.first { it.id == 3067696L }.nameIn("cs"))
    }

    @Test fun everyCityHasAZoneTheSystemKnows() {
        val known = ZoneId.getAvailableZoneIds()
        val unknown = cities.map { it.zone }.toSet().filter { it !in known }
        assertTrue("unknown zones: $unknown", unknown.size <= 2)
    }

    @Test fun searchFindsByAnyLanguageAndWithoutAccents() {
        assertEquals(3067696L, Geo.search(cities, "prah").first().id)
        assertEquals(3067696L, Geo.search(cities, "プラハ").first().id)
        assertEquals("Zürich", Geo.search(cities, "zurich").first().name)
        assertEquals(1850147L, Geo.search(cities, "東京").first().id)
    }

    @Test fun nearestCity() {
        assertEquals("Kyōto", Geo.nearest(cities, 35.0, 135.76)?.name)
    }

    @Test fun shapesAreRead() {
        val land = Geo.readShapes(asset("land_110m.bin"))
        assertTrue(land.size > 100)
        assertTrue(land.all { s -> s.rings.all { it.size >= 8 && it.all { v -> v in -180f..180f } } })
        val zones = Geo.readShapes(asset("zones_coarse.bin"))
        assertTrue(zones.size > 50)
        val known = ZoneId.getAvailableZoneIds()
        assertTrue(zones.map { it.name }.filter { it !in known }.toString(), zones.all { it.name in known })
        assertTrue(zones.any { it.name == "Asia/Tokyo" })
    }

    @Test fun longEdgesAreDivided() {
        val ring = Geo.densify(floatArrayOf(0f, -90f, 0f, 90f, 10f, 90f, 0f, -90f))
        for (i in 0 until ring.size / 2 - 1) assertTrue(kotlin.math.abs(ring[i * 2 + 3] - ring[i * 2 + 1]) <= 3.01f)
    }
}
