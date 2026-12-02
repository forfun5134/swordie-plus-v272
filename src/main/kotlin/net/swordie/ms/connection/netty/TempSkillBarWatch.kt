package net.swordie.ms.connection.netty

import net.swordie.ms.ServerConstants
import net.swordie.ms.handlers.header.InHeader
import net.swordie.ms.handlers.header.OutHeader
import org.apache.logging.log4j.LogManager
import java.util.Collections
import java.util.WeakHashMap
import java.util.concurrent.ConcurrentHashMap

/**
 * While a client has a temporary skill bar (boss/cutscene skills, out 2317) open, logs each in-opcode it sends once
 * per ten seconds, so the opcode a bar key press uses shows up in the console.
 */
object TempSkillBarWatch {

    private val log = LogManager.getRootLogger()
    private const val REPEAT_MS = 10_000L

    private val active: MutableMap<NettyClient, MutableMap<Short, Long>> =
        Collections.synchronizedMap(WeakHashMap())

    /** Called for every out packet; its data starts with the opcode, then the bar's int set index (0 clears it). */
    fun onOut(c: NettyClient?, data: ByteArray) {
        if (c == null || data.size < 6 || OutHeader.UPDATE_TEMPORARY_SKILL_BAR.value == ServerConstants.UNVERIFIED_OP) {
            return
        }
        val op = (data[0].toInt() and 0xFF) or ((data[1].toInt() and 0xFF) shl 8)
        if (op != (OutHeader.UPDATE_TEMPORARY_SKILL_BAR.value.toInt() and 0xFFFF)) {
            return
        }
        val index = (data[2].toInt() and 0xFF) or ((data[3].toInt() and 0xFF) shl 8) or
            ((data[4].toInt() and 0xFF) shl 16) or ((data[5].toInt() and 0xFF) shl 24)
        if (index != 0) {
            active[c] = ConcurrentHashMap()
        } else {
            active.remove(c)
        }
    }

    fun onIn(c: NettyClient?, op: Short, length: Int) {
        if (c == null) {
            return
        }
        val seen = active[c] ?: return
        val now = System.currentTimeMillis()
        val last = seen[op]
        if (last != null && now - last < REPEAT_MS) {
            return
        }
        seen[op] = now
        log.info("[TempSkillBar] in opcode {} ({}), {} bytes", op, InHeader.getInHeaderByOp(op), length)
    }
}
