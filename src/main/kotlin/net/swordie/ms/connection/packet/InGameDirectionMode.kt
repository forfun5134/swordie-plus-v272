package net.swordie.ms.connection.packet

import net.swordie.ms.connection.OutPacket

/**
 * A SET_IN_GAME_DIRECTION_MODE (client 0x1453a96f0): leave = lock off and the black frame flag; enter = lock on,
 * the black frame, force mouse over, show UI, no skip button, the skip key. Without the skip button flag (0) the
 * client shows a skip button (outside some maps) whose click sends the key back (In SCENE_SKIP_REQUEST).
 */
@JvmRecord
data class InGameDirectionMode(
    val lockUI: Boolean,
    val blackFrame: Boolean,
    val forceMouseOver: Boolean,
    val showUI: Boolean,
    val skipKey: String?,
) {
    fun encode(outPacket: OutPacket) {
        outPacket.encodeByte(lockUI)
        outPacket.encodeByte(blackFrame)
        if (lockUI) {
            outPacket.encodeByte(forceMouseOver)
            outPacket.encodeByte(showUI)
            outPacket.encodeByte(skipKey == null) // no skip button
            outPacket.encodeString(if (skipKey == null) "" else skipKey)
        }
    }

    companion object {
        /** Enter or leave; the UI shows when not locked. */
        @JvmStatic
        fun of(lockUI: Boolean, blackFrame: Boolean, forceMouseOver: Boolean): InGameDirectionMode =
            InGameDirectionMode(lockUI, blackFrame, forceMouseOver, !lockUI, null)

        @JvmStatic
        fun of(lockUI: Boolean, blackFrame: Boolean, forceMouseOver: Boolean, showUI: Boolean): InGameDirectionMode =
            InGameDirectionMode(lockUI, blackFrame, forceMouseOver, showUI, null)

        /** GMS story scenes: locked, no mouse over, no UI, the skip button with its key ("skip_<id>"). */
        @JvmStatic
        fun withSkip(blackFrame: Boolean, skipKey: String?): InGameDirectionMode =
            InGameDirectionMode(true, blackFrame, false, false, skipKey)
    }
}
