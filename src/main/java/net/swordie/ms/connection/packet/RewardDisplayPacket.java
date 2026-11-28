package net.swordie.ms.connection.packet;

import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.eventlist.RewardDisplay.DisplayList;
import net.swordie.ms.eventlist.RewardDisplay.Entry;
import net.swordie.ms.eventlist.RewardDisplay.EntryKind;
import net.swordie.ms.handlers.header.OutHeader;

/** The UI.wz values the hook swaps in the client's reward windows; a client without the hook ignores the packet. */
public final class RewardDisplayPacket {
    /** A client that announced no display format. */
    public static final int NO_FORMAT = 0;
    /** The only format so far: revision, then path, kind and value per entry. */
    public static final int FORMAT = 1;

    private RewardDisplayPacket() {
    }

    public static OutPacket of(DisplayList list) {
        OutPacket out = new OutPacket(OutHeader.REWARD_DISPLAY);
        out.encodeInt(FORMAT);
        out.encodeInt(list.revision());
        out.encodeShort(list.entries().size());
        for (Entry entry : list.entries()) {
            out.encodeString(entry.path());
            out.encodeByte(entry.kind().ordinal());
            if (entry.kind() == EntryKind.NUMBER) {
                out.encodeLong(entry.number());
            } else {
                out.encodeString(entry.text());
            }
        }
        return out;
    }
}
