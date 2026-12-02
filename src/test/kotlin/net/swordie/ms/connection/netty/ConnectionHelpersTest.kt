package net.swordie.ms.connection.netty

import net.swordie.ms.connection.OutPacket
import net.swordie.ms.handlers.header.OutHeader
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNotSame
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

/**
 * The connection helpers: the send trail kept for client reports, the logout hand-over, the field gate mode, the shape
 * log's key and the login packet order.
 */
class ConnectionHelpersTest {

    @Test
    fun `the send trail keeps the last packets and drains them once`() {
        val trail = SendTrail()
        for (i in 0 until SendTrail.CAPACITY + 5) {
            val header = if (i == SendTrail.CAPACITY + 4) OutHeader.SET_FIELD.value.toInt() else 100 + i
            trail.record(header, 10 + i, 5000 + i, 1000L + i)
        }

        val lines = trail.drain(2000L).substring(1).split("\n")
        assertEquals(SendTrail.CAPACITY, lines.size, "the ring keeps the last CAPACITY packets")

        // the newest packet is last and knows its header, opcode, length and field
        val newest = SendTrail.CAPACITY + 4
        val last = lines.last()
        assertTrue(last.contains("(-${2000 - (1000L + newest)} ms)"), last)
        assertTrue(last.contains(OutHeader.SET_FIELD.name), last)
        assertTrue(last.contains("len ${10 + newest}"), last)
        assertTrue(last.contains("field ${5000 + newest}"), last)

        assertEquals("", trail.drain(2000L), "a drained trail is empty")
        assertEquals(1000L + newest, trail.getLastMillis())
    }

    @Test
    fun `a connection boundary shows up in the trail`() {
        val trail = SendTrail()
        trail.record(7, 2, 0, 100L)
        trail.markConnection(200L)
        val lines = trail.drain(300L).split("\n").filter { it.isNotBlank() }
        assertEquals("-- new connection --", lines.last().trim().substringAfter(") "))
    }

    @Test
    fun `trails are kept per login and swept when idle`() {
        val trails = SendTrails()
        val now = 10_000_000L
        val idle = trails.get(1, now)
        val busy = trails.get(2, now)
        busy.record(OutHeader.MESSAGE.value.toInt(), 4, 1, now)

        assertSame(idle, trails.get(1, now + 1), "an active trail is the same object")

        // exactly at the keep time the trail is still there; past it, it is dropped and replaced
        trails.get(2, now + SendTrails.KEEP_MILLIS)
        assertEquals(2, trails.size())
        assertEquals(1, trails.size(), "the idle login's trail was swept")
        assertTrue(idle.isDropped())
        assertNotSame(idle, trails.get(1, now + SendTrails.KEEP_MILLIS))
    }

    @Test
    fun `the field gate mode reads property, variable and file in that order`() {
        assertFalse(FieldGateMode.resolveHold(null, null, "log"))
        assertTrue(FieldGateMode.resolveHold(null, null, "hold"))
        assertTrue(FieldGateMode.resolveHold("hold", null, "log"))
        assertFalse(FieldGateMode.resolveHold("log", null, "hold"))
        assertTrue(FieldGateMode.resolveHold(null, "HOLD", "log"))
        assertTrue(FieldGateMode.resolveHold(" ", "", "hold"))
        assertFalse(FieldGateMode.resolveHold(null, null, null))

        val before = FieldGateMode.isHold()
        try {
            FieldGateMode.setHold(true)
            assertTrue(FieldGateMode.isHold())
        } finally {
            FieldGateMode.setHold(before)
        }
    }

    @Test
    fun `a logout blocks the next login until it finished`() {
        assertEquals(0, LogoutsInProgress.await(9101, 1_000), "nothing to wait for")

        var ran = false
        LogoutsInProgress.run(9102) { ran = true }
        assertTrue(ran)
        assertEquals(0, LogoutsInProgress.await(9102, 1_000), "already done")

        val closing = Thread { LogoutsInProgress.run(9103) { Thread.sleep(300) } }
        closing.start()
        Thread.sleep(50)
        assertEquals(-1, LogoutsInProgress.await(9103, 1), "still saving")
        val waited = LogoutsInProgress.await(9103, 5_000)
        assertTrue(waited >= 0, "waited $waited")
        closing.join()
    }

    @Test
    fun `the shape log key keeps unmapped headers apart by name`() {
        assertNotEquals(OutShapeLog.Key(65535, "A_HEADER"), OutShapeLog.Key(65535, "B_HEADER"))
        assertEquals(OutShapeLog.Key(1741, null), OutShapeLog.Key(1741, null))
        assertEquals("(65535, A_HEADER)", OutShapeLog.Key(65535, "A_HEADER").toString())
    }

    @Test
    fun `the shape log key sorts by opcode then name`() {
        val keys = sortedSetOf(
            OutShapeLog.Key(65535, "B"), OutShapeLog.Key(65535, "A"),
            OutShapeLog.Key(40, null), OutShapeLog.Key(65535, null),
        )
        assertEquals(
            listOf(OutShapeLog.Key(40, null), OutShapeLog.Key(65535, "A"), OutShapeLog.Key(65535, "B"),
                OutShapeLog.Key(65535, null)),
            keys.toList(),
        )
    }

    @Test
    fun `login packets follow the order file and unlisted ones stay behind their predecessor`() {
        val order = mapOf(
            "EVENT_NAME_TAG" to listOf(0), "SET_FIELD" to listOf(1), "HOUR_CHANGED" to listOf(2),
            "MESSAGE" to listOf(3, 5), "FORCED_STAT_RESET" to listOf(4),
        )
        val sent = listOf(
            OutPacket(OutHeader.SET_FIELD), OutPacket(OutHeader.MESSAGE),
            OutPacket(OutHeader.USER_PAIR_LIST), OutPacket(OutHeader.MESSAGE),
            OutPacket(OutHeader.EVENT_NAME_TAG), OutPacket(OutHeader.HOUR_CHANGED),
            OutPacket(OutHeader.FORCED_STAT_RESET),
        )
        val names = LoginOrder.sort(sent, order).map { OutHeader.getOutHeaderByOp(it.getHeader()).name }
        assertEquals(
            listOf("EVENT_NAME_TAG", "SET_FIELD", "HOUR_CHANGED", "MESSAGE", "USER_PAIR_LIST",
                "FORCED_STAT_RESET", "MESSAGE"),
            names,
        )
    }

    @Test
    fun `packets without a named header keep their own order`() {
        // 0xFFFF is the "no such header" opcode, so every packet in this list is unlisted and stays put
        val sent = listOf(OutPacket(0x1234), OutPacket(0x5678), OutPacket(0x9ABC))
        assertEquals(sent, LoginOrder.sort(sent, emptyMap()))
    }

    @Test
    fun `metrics count and sort by total time`() {
        val metrics = PacketMetrics()
        metrics.reset()
        metrics.received("FAST", 1_000_000)
        metrics.received("SLOW", 9_000_000)
        metrics.received("SLOW", 1_000_000)

        val rows = metrics.receivedRows(0)
        assertEquals("SLOW", rows[0]["header"])
        assertEquals(2L, rows[0]["count"])
        assertEquals(10.0, rows[0]["totalMs"] as Double)
        assertEquals(5.0, rows[0]["avgMs"] as Double)
        assertEquals("FAST", rows[1]["header"])

        assertEquals(1, metrics.receivedRows(1).size, "top limits the rows")
        assertTrue(metrics.receivedRows(0).none { it["header"] == "SLOW" && it.containsKey("lastFailure") })

        metrics.sent("MESSAGE")
        metrics.sent("MESSAGE")
        assertEquals(2L, metrics.sentRows(0).first()["count"])
    }

    @Test
    fun `metrics remember the last failure and expose prometheus text`() {
        val metrics = PacketMetrics()
        metrics.reset()
        metrics.received("ATTACK", 1_000_000)
        metrics.failed("ATTACK", IllegalStateException("boom"))

        val row = metrics.receivedRows(0).first()
        assertEquals(1L, row["failures"])
        @Suppress("UNCHECKED_CAST")
        val failure = row["lastFailure"] as Map<String, Any>
        assertEquals("java.lang.IllegalStateException", failure["type"])
        assertEquals("boom", failure["message"])

        val text = metrics.prometheus()
        assertTrue(text.contains("packet_in_total{header=\"ATTACK\"} 1"), text)
        assertTrue(text.contains("packet_in_failures_total{header=\"ATTACK\"} 1"), text)
        assertTrue(text.contains("packet_out_total"), text)

        metrics.reset()
        assertTrue(metrics.receivedRows(0).isEmpty())
        assertNull(metrics.sentRows(1).firstOrNull())
    }

    @Test
    fun `a read past the end of a packet is recognised through its causes`() {
        assertTrue(InLayoutLog.isPastEnd(IndexOutOfBoundsException("past the end")))
        assertTrue(InLayoutLog.isPastEnd(RuntimeException(IndexOutOfBoundsException())))
        assertFalse(InLayoutLog.isPastEnd(IllegalStateException("not that")))
        assertFalse(InLayoutLog.isPastEnd(null))
    }
}
