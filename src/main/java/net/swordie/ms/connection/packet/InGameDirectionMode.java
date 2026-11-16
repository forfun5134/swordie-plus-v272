package net.swordie.ms.connection.packet;

import net.swordie.ms.connection.OutPacket;

/**
 * A SET_IN_GAME_DIRECTION_MODE (client 0x1453a96f0): leave = lock off and the black frame flag; enter = lock on,
 * the black frame, force mouse over, show UI, no skip button, the skip key. Without the skip button flag (0) the
 * client shows a skip button (outside some maps) whose click sends the key back (In SCENE_SKIP_REQUEST).
 */
public record InGameDirectionMode(boolean lockUI, boolean blackFrame, boolean forceMouseOver, boolean showUI,
                                  String skipKey) {

    /** Enter or leave; the UI shows when not locked. */
    public static InGameDirectionMode of(boolean lockUI, boolean blackFrame, boolean forceMouseOver) {
        return new InGameDirectionMode(lockUI, blackFrame, forceMouseOver, !lockUI, null);
    }

    public static InGameDirectionMode of(boolean lockUI, boolean blackFrame, boolean forceMouseOver, boolean showUI) {
        return new InGameDirectionMode(lockUI, blackFrame, forceMouseOver, showUI, null);
    }

    /** GMS story scenes: locked, no mouse over, no UI, the skip button with its key ("skip_<id>"). */
    public static InGameDirectionMode withSkip(boolean blackFrame, String skipKey) {
        return new InGameDirectionMode(true, blackFrame, false, false, skipKey);
    }

    public void encode(OutPacket outPacket) {
        outPacket.encodeByte(lockUI);
        outPacket.encodeByte(blackFrame);
        if (lockUI) {
            outPacket.encodeByte(forceMouseOver);
            outPacket.encodeByte(showUI);
            outPacket.encodeByte(skipKey == null); // no skip button
            outPacket.encodeString(skipKey == null ? "" : skipKey);
        }
    }
}
