package net.swordie.ms.connection.packet

import net.swordie.ms.connection.InPacket

/** The client's word from a mission guide: a watched quest record reached its value, or the guide was skipped. */
@JvmRecord
data class MissionGuideRequest(val type: Type?, val questId: Int, val step: Int) {

    enum class Type(private val v: Int) {
        STEP_MET(5),
        SKIP(6);

        fun getVal(): Int = v

        companion object {
            @JvmStatic
            fun of(`val`: Int): Type? = entries.firstOrNull { it.getVal() == `val` }
        }
    }

    companion object {
        private const val HEADER_BYTES = 3 * Int.SIZE_BYTES

        /** @return the request, or null when the type is unknown or the packet is short */
        @JvmStatic
        fun decode(`in`: InPacket): MissionGuideRequest? {
            if (`in`.getUnreadAmount() < HEADER_BYTES) {
                return null
            }
            val type = Type.of(`in`.decodeInt())
            `in`.decodeInt()
            val questId = `in`.decodeInt()
            if (type == null) {
                return null
            }
            val step = if (type == Type.STEP_MET && `in`.getUnreadAmount() >= Int.SIZE_BYTES) `in`.decodeInt() else 0
            return MissionGuideRequest(type, questId, step)
        }
    }
}
