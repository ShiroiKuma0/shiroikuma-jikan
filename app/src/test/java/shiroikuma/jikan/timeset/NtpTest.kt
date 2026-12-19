package shiroikuma.jikan.timeset

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class NtpTest {
    private fun answer(arrived: Long, left: Long, stratum: Int = 2, first: Int = 0x24): ByteArray = ByteArray(48).also {
        it[0] = first.toByte(); it[1] = stratum.toByte()
        Ntp.write(it, 32, arrived); Ntp.write(it, 40, left)
    }

    @Test fun timestampRoundTrip() {
        // 2026-12-19T12:00:00.250Z
        val millis = 1_797_681_600_250L
        val packet = ByteArray(48)
        Ntp.write(packet, 40, millis)
        assertEquals(millis.toDouble(), Ntp.read(packet, 40), 0.001)
    }

    @Test fun knownTimestamp() {
        // RFC 868 / NTP: 1970-01-01 is 2 208 988 800 s after 1900-01-01 = 0x83AA7E80.
        val packet = ByteArray(48)
        Ntp.write(packet, 0, 0L)
        assertEquals(listOf(0x83, 0xAA, 0x7E, 0x80, 0, 0, 0, 0), packet.take(8).map { it.toInt() and 0xFF })
    }

    @Test fun eraOf2036() {
        // 2040-01-01T00:00:00Z lies after the 32 bits of seconds have wrapped.
        val millis = 2_208_988_800_000L
        val packet = ByteArray(48)
        Ntp.write(packet, 0, millis)
        assertEquals(millis.toDouble(), Ntp.read(packet, 0), 0.001)
    }

    @Test fun deviceBehind() {
        // The device is 3 420 ms behind; 40 ms each way, 10 ms at the server.
        val sent = 1_000_000L
        val s = Ntp.sample(answer(sent + 3420 + 40, sent + 3420 + 50), sent.toDouble(), (sent + 90).toDouble())
        assertNotNull(s)
        assertEquals(3420.0, s!!.offset, 0.01)
        assertEquals(80.0, s.delay, 0.01)
    }

    @Test fun deviceAhead() {
        val sent = 5_000_000L
        val s = Ntp.sample(answer(sent - 1100 + 20, sent - 1100 + 20), sent.toDouble(), (sent + 40).toDouble())
        assertEquals(-1100.0, s!!.offset, 0.01)
    }

    @Test fun refused() {
        assertNull(Ntp.sample(answer(1, 2, stratum = 0), 0.0, 1.0))          // kiss of death
        assertNull(Ntp.sample(answer(1, 2, first = 0xE4), 0.0, 1.0))         // not synchronised
        assertNull(Ntp.sample(answer(1, 2, first = 0x23), 0.0, 1.0))         // a client's packet
        assertNull(Ntp.sample(ByteArray(20), 0.0, 1.0))
    }

    @Test fun combineDropsTheWrongOne() {
        val r = Ntp.combine(listOf(Ntp.Sample(3410.0, 50.0), Ntp.Sample(3430.0, 60.0), Ntp.Sample(3420.0, 40.0), Ntp.Sample(90_000.0, 40.0)), 7L)
        assertEquals(3420.0, r!!.offset, 0.01)
        assertEquals(10.0, r.spread, 0.01)
        assertEquals(3, r.servers)
        assertNull(Ntp.combine(emptyList(), 0L))
    }

    @Test fun requestIsClientVersion4() {
        val p = Ntp.request(1_797_681_600_250L)
        assertEquals(48, p.size)
        assertEquals(0x23, p[0].toInt())
        assertEquals(1_797_681_600_250.0, Ntp.read(p, 40), 0.001)
    }
}
