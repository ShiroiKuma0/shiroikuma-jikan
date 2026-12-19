package shiroikuma.jikan.timeset

import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.Assert.assertTrue
import shiroikuma.jikan.ui.timeset.beltOffset
import shiroikuma.jikan.ui.timeset.gaugeTurn
import shiroikuma.jikan.ui.timeset.offText

class SetTimeTextTest {
    @Test fun belt() {
        assertEquals("+1", beltOffset(3600))
        assertEquals("±0", beltOffset(0))
        assertEquals("−9", beltOffset(-9 * 3600))
        assertEquals("+5:30", beltOffset(19800))
        assertEquals("−3:30", beltOffset(-12600))
        assertEquals("+12:45", beltOffset(45900))
    }

    @Test fun off() {
        // True time minus the phone's is +3 420 ms: the phone is behind, and is written with a minus.
        assertEquals("−3.42 s", offText(3420.0, "%1\$s s", "%1\$s ms"))
        assertEquals("+1.10 s", offText(-1100.0, "%1\$s s", "%1\$s ms"))
        assertEquals("−420 ms", offText(420.0, "%1\$s s", "%1\$s ms"))
        assertEquals("+12 ms", offText(-12.0, "%1\$s s", "%1\$s ms"))
    }

    @Test fun gauge() {
        // The phone behind stands left of the middle, ahead right of it; ten seconds are the ends.
        assertEquals(0f, gaugeTurn(0.0), 0f)
        assertEquals(-1f, gaugeTurn(10_000.0), 1e-6f)
        assertEquals(1f, gaugeTurn(-10_000.0), 1e-6f)
        assertEquals(-1f, gaugeTurn(86_400_000.0), 0f)
        assertEquals(-gaugeTurn(-420.0), gaugeTurn(420.0), 1e-6f)
        // A few milliseconds already move the hand, and it never turns back as the difference grows.
        assertTrue(gaugeTurn(7.0) < -0.05f && gaugeTurn(7.0) > -0.1f)
        val steps = listOf(1.0, 7.0, 100.0, 500.0, 1000.0, 5000.0, 9999.0).map { gaugeTurn(-it) }
        assertEquals(steps.sorted(), steps)
    }
}
