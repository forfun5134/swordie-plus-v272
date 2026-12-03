package net.swordie.ms.connection.packet

import net.swordie.ms.connection.OutPacket
import net.swordie.ms.handlers.header.OutHeader

/** The NPC notice box at the screen edge (client 0x145f8dbe0; mode 1 takes a listed notice away by its id). */
object NpcNoticePacket {

    private const val SHOW = 0

    /** The value GMS v272 sends after the id in every notice (63 on GMS v272). */
    private const val GMS_VALUE = 100

    /** id 0 for a notice that only shows; GMS gives listed notices an id counted from 1 per session. */
    @JvmRecord
    data class Notice(val npc: Int, val title: String?, val durationMs: Int, val text: String?, val id: Int, val listed: Boolean)

    @JvmStatic
    fun show(notice: Notice): OutPacket {
        val out = OutPacket(OutHeader.NPC_NOTICE)
        out.encodeInt(SHOW)
        out.encodeInt(notice.npc)
        out.encodeString(notice.title)
        out.encodeInt(notice.durationMs)
        out.encodeString(notice.text)
        out.encodeInt(notice.id)
        out.encodeInt(if (notice.listed) 1 else 0)
        out.encodeInt(GMS_VALUE)
        out.encodeByte(false)
        out.encodeByte(false)
        out.encodeByte(false)
        out.encodeInt(0)
        out.encodeByte(false)
        return out
    }
}
