package net.swordie.ms.connection.packet

import net.swordie.ms.connection.OutPacket
import net.swordie.ms.eventlist.RewardDisplay.DisplayList
import net.swordie.ms.eventlist.RewardDisplay.EntryKind
import net.swordie.ms.handlers.header.OutHeader

/** The UI.wz values the hook swaps in the client's reward windows; a client without the hook ignores the packet. */
object RewardDisplayPacket {

    /** A client that announced no display format. */
    const val NO_FORMAT: Int = 0

    /** The only format so far: revision, then path, kind and value per entry. */
    const val FORMAT: Int = 1

    @JvmStatic
    fun of(list: DisplayList): OutPacket {
        val out = OutPacket(OutHeader.REWARD_DISPLAY)
        out.encodeInt(FORMAT)
        out.encodeInt(list.revision())
        out.encodeShort(list.entries().size)
        for (entry in list.entries()) {
            out.encodeString(entry.path())
            out.encodeByte(entry.kind().ordinal)
            if (entry.kind() == EntryKind.NUMBER) {
                out.encodeLong(entry.number())
            } else {
                out.encodeString(entry.text())
            }
        }
        return out
    }
}
