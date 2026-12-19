package shiroikuma.jikan.timeset

import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import kotlin.math.abs

/**
 * The internet clock: SNTP (RFC 4330) asked of several servers. Pure Kotlin apart from the socket;
 * the arithmetic is unit-tested.
 */
object Ntp {
    /** The servers asked, each once per measurement. */
    val SERVERS = listOf("time.cloudflare.com", "0.pool.ntp.org", "1.pool.ntp.org", "2.pool.ntp.org")

    /** Seconds between 1900-01-01, where NTP counts from, and 1970-01-01. */
    private const val EPOCH_GAP = 2_208_988_800L
    private const val PACKET = 48

    /** One server's answer: how far the true time is ahead of this device's clock, and the round trip, in milliseconds. */
    data class Sample(val offset: Double, val delay: Double)

    /**
     * A measurement: [offset] is true time minus this device's clock in milliseconds (positive: the
     * device is behind), [spread] half the range of the answers kept, [servers] how many answered.
     */
    data class Reading(val offset: Double, val spread: Double, val servers: Int, val at: Long)

    /** A request: client mode, version 4, the transmit time set to [sentMillis]. */
    fun request(sentMillis: Long): ByteArray = ByteArray(PACKET).also {
        it[0] = 0x23
        write(it, 40, sentMillis)
    }

    /** Writes Unix milliseconds as an NTP timestamp of 32 bits of seconds and 32 of fraction. */
    fun write(packet: ByteArray, at: Int, millis: Long) {
        val seconds = Math.floorDiv(millis, 1000L) + EPOCH_GAP
        val fraction = Math.floorMod(millis, 1000L) * 0x1_0000_0000L / 1000L
        for (i in 0..3) packet[at + i] = (seconds shr (24 - 8 * i)).toByte()
        for (i in 0..3) packet[at + 4 + i] = (fraction shr (24 - 8 * i)).toByte()
    }

    /** An NTP timestamp as Unix milliseconds, with its fraction. */
    fun read(packet: ByteArray, at: Int): Double {
        var seconds = 0L
        var fraction = 0L
        for (i in 0..3) seconds = (seconds shl 8) or (packet[at + i].toLong() and 0xFF)
        for (i in 0..3) fraction = (fraction shl 8) or (packet[at + 4 + i].toLong() and 0xFF)
        // Seconds below 2^31 belong to the era that begins in 2036.
        if (seconds and 0x8000_0000L == 0L) seconds += 0x1_0000_0000L
        return (seconds - EPOCH_GAP) * 1000.0 + fraction * 1000.0 / 0x1_0000_0000L
    }

    /**
     * What an [answer] says, sent at [sent] and received at [received] by this device's clock.
     * Null for an answer that is no server's, is unsynchronised, or is a "kiss of death".
     */
    fun sample(answer: ByteArray, sent: Double, received: Double): Sample? {
        if (answer.size < PACKET) return null
        val leap = (answer[0].toInt() shr 6) and 3
        val mode = answer[0].toInt() and 7
        val stratum = answer[1].toInt() and 0xFF
        if (leap == 3 || (mode != 4 && mode != 5) || stratum == 0 || stratum > 15) return null
        val arrived = read(answer, 32)
        val left = read(answer, 40)
        // A server that has no time of its own leaves the transmit time empty.
        if ((40..47).all { answer[it].toInt() == 0 }) return null
        return Sample(((arrived - sent) + (left - received)) / 2, (received - sent) - (left - arrived))
    }

    /**
     * One figure from several answers: the answers further than a second from the middle one are
     * dropped as wrong, and the rest is averaged. Null without an answer.
     */
    fun combine(samples: List<Sample>, at: Long): Reading? {
        if (samples.isEmpty()) return null
        val sorted = samples.map { it.offset }.sorted()
        val middle = sorted[sorted.size / 2]
        val kept = sorted.filter { abs(it - middle) <= 1000.0 }
        return Reading(kept.average(), (kept.last() - kept.first()) / 2, kept.size, at)
    }

    /** Asks one server; null when it does not answer within [timeout] milliseconds. Blocks. */
    fun ask(host: String, timeout: Int = 2500): Sample? = runCatching {
        DatagramSocket().use { socket ->
            socket.soTimeout = timeout
            val address = InetAddress.getByName(host)
            val wall = System.currentTimeMillis()
            val tick = System.nanoTime()
            val out = request(wall)
            socket.send(DatagramPacket(out, out.size, address, 123))
            val buffer = ByteArray(PACKET)
            val packet = DatagramPacket(buffer, buffer.size)
            socket.receive(packet)
            val received = wall + (System.nanoTime() - tick) / 1e6
            if (packet.length < PACKET) return@use null
            // The server repeats the request's transmit time; an answer to another request is not ours.
            if (!buffer.copyOfRange(24, 32).contentEquals(out.copyOfRange(40, 48))) return@use null
            sample(buffer, wall.toDouble(), received)
        }
    }.getOrNull()

    /** Asks every server, at the same time. Blocks for at most the timeout. */
    fun measure(): Reading? {
        val samples = java.util.Collections.synchronizedList(ArrayList<Sample>())
        val threads = SERVERS.map { host -> Thread { ask(host)?.let { samples.add(it) } }.also { it.start() } }
        threads.forEach { it.join(3000) }
        return combine(samples.toList(), System.currentTimeMillis())
    }
}
