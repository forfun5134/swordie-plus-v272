package net.swordie.ms.client.guild;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.constants.FieldConstants;

/**
 * The guild window's Guild HQ button (USER_FIELD_TRANSFER_REQUEST 26015). GMS answers with quest 26015 "link",
 * quest-ex 26015 "returnMap=&lt;map&gt;" and quest 26010 "&lt;map&gt;" before the warp, and the exit takes the
 * character back to that map.
 */
public final class GuildBaseReturn {

    public static final int TRANSFER_KEY = 26015;
    /** The client's return-map record; kept with the character, so the exit reads it back. */
    private static final int RETURN_RECORD = 26010;
    private static final int TOWN_FIELD = 200000300;
    private static final int TOWN_PORTAL = 11;

    private GuildBaseReturn() {
    }

    /** The v272 guild window (UI_BUTTON_REQUEST ui 1257) and its Guild Base, Flag Race and Culvert buttons. */
    public static final int GUILD_WINDOW = 1257;
    public static final int BASE_BUTTON = 1208;
    public static final int FLAG_RACE_BUTTON = 1220;
    public static final int CULVERT_BUTTON = 1221;

    /**
     * A button of the v272 guild window. GMS answers Guild Base with quest 26010 "&lt;map&gt;", CLOSE_UI 1257 and the warp.
     * Flag Race and Culvert would go to their lobbies, but neither runs here.
     */
    public static boolean onButton(Char chr, int ui, int button) {
        if (ui != GUILD_WINDOW) {
            return false;
        }
        switch (button) {
            case BASE_BUTTON -> baseButton(chr);
            case FLAG_RACE_BUTTON -> notHere(chr, "Flag Race");
            case CULVERT_BUTTON -> notHere(chr, "The Sharenian Culvert");
            default -> {
                return false;
            }
        }
        return true;
    }

    private static void notHere(Char chr, String content) {
        chr.chatMessage(content + " isn't available on this server yet.");
        chr.dispose();
    }

    private static void baseButton(Char chr) {
        if (chr.getGuild() == null) {
            chr.dispose();
            return;
        }
        if (chr.getFieldID() == GameConstants.GUILD_BASE) {
            chr.write(FieldPacket.closeUI(GUILD_WINDOW));
            leave(chr);
            return;
        }
        if (FieldConstants.teleportWouldBreak(chr, chr.getField())) {
            chr.chatMessage("You may not warp to that map.");
            chr.dispose();
            return;
        }
        int from = chr.getFieldID();
        chr.getQuestManager().setHiddenRecord(RETURN_RECORD, String.valueOf(from));
        chr.write(WvsContext.message(MessagePacket.questRecordMessage(started(RETURN_RECORD, String.valueOf(from)))));
        chr.write(FieldPacket.closeUI(GUILD_WINDOW));
        chr.warp(GameConstants.GUILD_BASE);
    }

    public static void enter(Char chr) {
        int from = chr.getFieldID();
        if (from != GameConstants.GUILD_BASE) {
            chr.getQuestManager().setHiddenRecord(RETURN_RECORD, String.valueOf(from));
            chr.write(WvsContext.message(MessagePacket.questRecordMessage(started(TRANSFER_KEY, "link"))));
            chr.write(WvsContext.message(MessagePacket.questRecordExMessage(TRANSFER_KEY, "returnMap=" + from)));
            chr.write(WvsContext.message(MessagePacket.questRecordMessage(started(RETURN_RECORD, String.valueOf(from)))));
        }
        chr.warp(GameConstants.GUILD_BASE);
    }

    /**
     * The exit (portal out_guild, or the transfer request again from inside): back where the character came from.
     * GMS completes quest 26010 just before the warp (1111-night 2234 Channel 1.txt 23:50:17.488 and 23:52:21).
     */
    public static void leave(Char chr) {
        int to = chr.getQuestManager().getHiddenRecordInt(RETURN_RECORD, 0);
        Field field = to > 0 && to != GameConstants.GUILD_BASE ? chr.getOrCreateFieldByCurrentInstanceType(to) : null;
        if (field != null && !FieldConstants.teleportWouldBreak(chr, field)) {
            chr.write(WvsContext.message(MessagePacket.questRecordMessage(returnDone())));
            chr.warp(field);
        } else {
            Field town = chr.getOrCreateFieldByCurrentInstanceType(TOWN_FIELD);
            if (town == null) {
                chr.dispose();
                return;
            }
            chr.write(WvsContext.message(MessagePacket.questRecordMessage(returnDone())));
            chr.warp(town, town.getInfo().getPortalByID(TOWN_PORTAL));
        }
    }

    /** Quest 26010 completed now, as GMS sends it on the way out; the server keeps the map for the next exit. */
    static Quest returnDone() {
        Quest q = new Quest();
        q.setQRKey(RETURN_RECORD);
        q.setStatus(QuestStatus.Completed);
        q.setCompletedTime(FileTime.currentTime());
        return q;
    }

    private static Quest started(int id, String value) {
        Quest q = new Quest();
        q.setQRKey(id);
        q.setStatus(QuestStatus.Started);
        q.setQrValue(value);
        return q;
    }
}
