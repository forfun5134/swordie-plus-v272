package net.swordie.ms.connection.packet;

import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.handlers.header.OutHeader;

/** The NPC notice box at the screen edge (client 0x145f8dbe0; mode 1 takes a listed notice away by its id). */
public final class NpcNoticePacket {
    private static final int SHOW = 0;
    /** The value GMS v272 sends after the id in every notice (63 of 63 in the v272 logs). */
    private static final int GMS_VALUE = 100;

    /** id 0 for a notice that only shows; GMS gives listed notices an id counted from 1 per session. */
    public record Notice(int npc, String title, int durationMs, String text, int id, boolean listed) {
    }

    private NpcNoticePacket() {
    }

    public static OutPacket show(Notice notice) {
        OutPacket out = new OutPacket(OutHeader.NPC_NOTICE);
        out.encodeInt(SHOW);
        out.encodeInt(notice.npc());
        out.encodeString(notice.title());
        out.encodeInt(notice.durationMs());
        out.encodeString(notice.text());
        out.encodeInt(notice.id());
        out.encodeInt(notice.listed() ? 1 : 0);
        out.encodeInt(GMS_VALUE);
        out.encodeByte(false);
        out.encodeByte(false);
        out.encodeByte(false);
        out.encodeInt(0);
        out.encodeByte(false);
        return out;
    }
}
