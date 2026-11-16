package net.swordie.ms.connection.packet;

import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.handlers.header.OutHeader;

/** A guide's highlight on a window of the client, kept for the field it is sent in. */
public final class UIGuidePacket {

    public enum Mode {
        WATCH(1),
        HIGHLIGHT(3),
        CLEAR(4);

        private final int val;

        Mode(int val) {
            this.val = val;
        }

        public int getVal() {
            return val;
        }
    }

    /** The rectangle's corner is measured from the window's left top, the only anchor GMS sends. */
    private static final String LEFT_TOP = "lt";

    private UIGuidePacket() {
    }

    private static OutPacket guide(int fieldId, Mode mode) {
        OutPacket out = new OutPacket(OutHeader.FIELD_UI_GUIDE);
        out.encodeInt(fieldId);
        out.encodeInt(mode.getVal());
        return out;
    }

    /** A rectangle (left, top, right, bottom) on the window; all zero marks the whole window. */
    public static OutPacket highlight(int fieldId, int uiId, int left, int top, int right, int bottom) {
        OutPacket out = guide(fieldId, Mode.HIGHLIGHT);
        out.encodeString(LEFT_TOP);
        out.encodeInt(uiId);
        out.encodeInt(left);
        out.encodeInt(top);
        out.encodeInt(right);
        out.encodeInt(bottom);
        return out;
    }

    /** The client answers with a MISSION_GUIDE_REQUEST once the quest record's key holds the value. */
    public static OutPacket watch(int fieldId, int questId, String key, String value) {
        OutPacket out = guide(fieldId, Mode.WATCH);
        out.encodeInt(questId);
        out.encodeString(key);
        out.encodeString(value);
        return out;
    }

    public static OutPacket clear(int fieldId) {
        return guide(fieldId, Mode.CLEAR);
    }
}
