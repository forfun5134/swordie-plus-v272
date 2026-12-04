package net.swordie.ms.connection.packet

import net.swordie.ms.connection.OutPacket
import net.swordie.ms.handlers.header.OutHeader

/** A guide's highlight on a window of the client, kept for the field it is sent in. */
object UIGuidePacket {

    enum class Mode(private val value: Int) {
        WATCH(1),
        HIGHLIGHT(3),
        CLEAR(4);

        fun getVal(): Int = value
    }

    /** The rectangle's corner is measured from the window's left top, the only anchor GMS sends. */
    private const val LEFT_TOP = "lt"

    private fun guide(fieldId: Int, mode: Mode): OutPacket {
        val out = OutPacket(OutHeader.FIELD_UI_GUIDE)
        out.encodeInt(fieldId)
        out.encodeInt(mode.getVal())
        return out
    }

    /** A rectangle (left, top, right, bottom) on the window; all zero marks the whole window. */
    @JvmStatic
    fun highlight(fieldId: Int, uiId: Int, left: Int, top: Int, right: Int, bottom: Int): OutPacket {
        val out = guide(fieldId, Mode.HIGHLIGHT)
        out.encodeString(LEFT_TOP)
        out.encodeInt(uiId)
        out.encodeInt(left)
        out.encodeInt(top)
        out.encodeInt(right)
        out.encodeInt(bottom)
        return out
    }

    /** The client answers with a MISSION_GUIDE_REQUEST once the quest record's key holds the value. */
    @JvmStatic
    fun watch(fieldId: Int, questId: Int, key: String?, value: String?): OutPacket {
        val out = guide(fieldId, Mode.WATCH)
        out.encodeInt(questId)
        out.encodeString(key)
        out.encodeString(value)
        return out
    }

    @JvmStatic
    fun clear(fieldId: Int): OutPacket = guide(fieldId, Mode.CLEAR)
}
