package net.swordie.ms.client.character.emoticons;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.loaders.QuestData;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.*;

/**
 * The v265 chat emoticon experiment the probe's emoticon/char-data system still measures; logins encode the section
 * with {@link ChatEmoticons}. What the v265 client reads:
 * <ul>
 *   <li>EMOTICON_RESULT is out-op 541 (CWvsContext 0x145518d30): Decode1 sub-type 0..7; sub-type 4 = B2 slot, then a
 *   14-byte record {int emoticon id (group * 10000 + n), FILETIME expiry, short slot}.</li>
 *   <li>CharacterData emoticon block (reader 0x140688ab0): int n; n x (int emoticon id, 14-byte record); then
 *   0x140688890: int m; m x (short, int); short.</li>
 * </ul>
 * The experiment state is kept in quest record {@link #QR} ("g=group;s=slot;all=0|1;on=0|1") on the GM.
 */
public class ChatEmoticonExperiment {
    private static final Logger log = LogManager.getLogger();
    public static final int OP_EMOTICON_RESULT = 541;
    public static final int QR = 500782;
    /** FILETIME the client compares the expiry with (0x1468639e0): 1900-01-01, Nexon's "no date" */
    public static final long NO_EXPIRY = ChatEmoticons.NO_EXPIRY;

    /** characters the probe's length test runs the experiment on (never saved) */
    public static final Set<Integer> PROBE_CHARS = java.util.concurrent.ConcurrentHashMap.newKeySet();

    /** UI.wz ChatEmoticon.img/Emoticon: group -> its emoticon ids */
    public static Map<Integer, List<Integer>> groups() {
        return ChatEmoticonData.groups();
    }

    /** The emoticon ids an experiment sends: the whole group, or only its first emoticon */
    public static List<Integer> ids(int group, boolean all) {
        List<Integer> ids = groups().getOrDefault(group, List.of());
        return all || ids.isEmpty() ? ids : ids.subList(0, 1);
    }

    private static void encodeRecord(OutPacket out, int id, int slot) {
        out.encodeInt(id);
        out.encodeLong(NO_EXPIRY);
        out.encodeShort(slot);
    }

    /** 541 sub-type 4 for one emoticon */
    public static OutPacket addRecord(int id, int slot) {
        OutPacket out = new OutPacket(OP_EMOTICON_RESULT);
        out.encodeByte(4);
        out.encodeShort(slot);
        encodeRecord(out, id, slot);
        return out;
    }

    /** The CharacterData block for these ids (empty list = the 10 zero bytes every character gets) */
    public static void encodeLoginBlock(OutPacket out, List<Integer> ids, int slot) {
        out.encodeInt(ids.size());
        for (int id : ids) {
            out.encodeInt(id);
            encodeRecord(out, id, slot);
        }
        out.encodeInt(0); // no (short, int) entries
        out.encodeShort(0);
    }

    /** The block CharEncoder writes: the experiment's records for a GM that turned it on, else zeros */
    public static void encodeLoginBlock(OutPacket out, Char chr) {
        Map<String, String> state;
        try {
            state = state(chr);
        } catch (RuntimeException e) {
            log.error("Chat emoticon experiment state of " + chr.getId(), e);
            state = null;
        }
        if (state == null || !"1".equals(state.get("on"))) {
            encodeLoginBlock(out, List.of(), 0);
            return;
        }
        int group = parse(state.get("g")), slot = parse(state.get("s"));
        encodeLoginBlock(out, ids(group, "1".equals(state.get("all"))), slot);
    }

    private static int parse(String s) {
        try {
            return s == null ? 0 : Integer.parseInt(s);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private static Map<String, String> state(Char chr) {
        if (!(isAdmin(chr) || chr != null && PROBE_CHARS.contains(chr.getId())) || chr.getQuestManager() == null) {
            return null;
        }
        Quest q = chr.getQuestManager().getQuestById(QR);
        if (q == null || q.getQRValue() == null || q.getQRValue().isEmpty()) {
            return null;
        }
        Map<String, String> map = new HashMap<>();
        for (String kv : q.getQRValue().split(";")) {
            String[] p = kv.split("=", 2);
            if (p.length == 2) {
                map.put(p[0], p[1]);
            }
        }
        return map;
    }

    public static boolean isAdmin(Char chr) {
        return chr != null && chr.getUser() != null
                && chr.getUser().getAccountType() == net.swordie.ms.enums.AccountType.Admin;
    }

    /** Turns the login-block experiment on (for the next login) or off. */
    public static void setLoginExperiment(Char chr, int group, int slot, boolean all, boolean on) {
        var qm = chr.getQuestManager();
        Quest q = qm.getQuestById(QR);
        if (q == null) {
            q = QuestData.createQuestFromId(QR);
            qm.addQuest(q);
        }
        q.setQrValue(String.format("g=%d;s=%d;all=%d;on=%d", group, slot, all ? 1 : 0, on ? 1 : 0));
    }
}
