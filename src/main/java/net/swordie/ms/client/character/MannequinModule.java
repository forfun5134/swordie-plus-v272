package net.swordie.ms.client.character;

import net.swordie.ms.client.character.CharState.Key;
import net.swordie.ms.client.character.avatar.AvatarLook;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.db.DatabaseManager;
import net.swordie.ms.handlers.header.OutHeader;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static net.swordie.ms.client.character.CharState.key;

/**
 * Salon mannequins (v265): saved hair (type 0), face (1) and skin (2) looks per character.
 * <ul>
 *     <li>CharacterData holds three containers (client 0x14063f970): byte, byte (open slots, then expansions:
 *     inference), then 42 x (byte has, [byte flag, int style, int extra]).</li>
 *     <li>USER_MANNEQUIN 820 (0x1428bd920): int tick, byte type, byte action, byte slot; 2 = save the current look
 *     (byte v, byte f(v): 2 for a Zero/AB second look), 3 = delete (the slot's record), 4 = swap the slot with the
 *     current look (byte v, byte f(v)).</li>
 *     <li>MANNEQUIN_RESULT 417 (0x1454f28c0): byte type, byte, int code; 1/2 quiet, -6 full, -7 nothing saved, -8 the
 *     same look, -9 other gender, -10 can't be applied, -11 already saved, -100 can't do that now (0x1428b5020).</li>
 * </ul>
 * The list in the window comes from CharacterData, so a change is followed by a same-map warp with character data.
 */
public class MannequinModule {

    public static final int TYPES = 3;
    public static final int SLOTS = 42;
    /** Free slots per type (inference; there are slot-expansion coupons in GMS). */
    public static final int OPEN_SLOTS = 6;

    private static final int RES_OK = 1;
    private static final int RES_APPLIED = 2;
    private static final int RES_FULL = -6;
    private static final int RES_NONE = -7;
    private static final int RES_SAME = -8;
    private static final int RES_ALREADY = -11;
    private static final int RES_CANT = -100;

    private static final class Look {
        int flag;
        int style;
        int extra;
    }

    /** char id -> type * SLOTS + slot -> look */
    private static final Key<Map<Integer, Look>> LOOKS = key();

    private static Map<Integer, Look> looks(Char chr) {
        int id = chr.getId();
        return CharState.kept(id).computeIfAbsent(LOOKS, () -> {
            Map<Integer, Look> map = new ConcurrentHashMap<>();
            for (Map<String, Object> row : DatabaseManager.queryRows("SELECT type AS t, slot AS s, flag AS f, "
                    + "styleid AS i, extra AS e FROM char_mannequins WHERE charid = ?", id)) {
                Look l = new Look();
                l.flag = ((Number) row.get("f")).intValue();
                l.style = ((Number) row.get("i")).intValue();
                l.extra = ((Number) row.get("e")).intValue();
                map.put(((Number) row.get("t")).intValue() * SLOTS + ((Number) row.get("s")).intValue(), l);
            }
            return map;
        });
    }

    /** One CharacterData container. */
    public static void encode(Char chr, OutPacket out, int type) {
        Map<Integer, Look> map = chr == null || chr.getId() == 0 ? Map.of() : looks(chr);
        out.encodeByte(OPEN_SLOTS);
        out.encodeByte(0);
        for (int s = 0; s < SLOTS; s++) {
            Look l = map.get(type * SLOTS + s);
            out.encodeByte(l != null);
            if (l != null) {
                out.encodeByte(l.flag);
                out.encodeInt(l.style);
                out.encodeInt(l.extra);
            }
        }
    }

    private static int current(Char chr, int type) {
        AvatarLook al = chr.getAvatarData().getAvatarLook();
        return switch (type) {
            case 0 -> al.getHair();
            case 1 -> al.getFace();
            default -> al.getSkin();
        };
    }

    private static void save(Char chr, int type, int slot, Look l) {
        if (l == null) {
            DatabaseManager.executeQuery("DELETE FROM char_mannequins WHERE charid = ? AND type = ? AND slot = ?",
                    chr.getId(), type, slot);
        } else {
            DatabaseManager.executeQuery("INSERT INTO char_mannequins (charid, type, slot, flag, styleid, extra) VALUES "
                            + "(?, ?, ?, ?, ?, ?) ON DUPLICATE KEY UPDATE flag = VALUES(flag), styleid = VALUES(styleid), "
                            + "extra = VALUES(extra)", chr.getId(), type, slot, l.flag, l.style, l.extra);
        }
    }

    private static OutPacket result(int type, int action, int code) {
        OutPacket out = new OutPacket(OutHeader.MANNEQUIN_RESULT);
        out.encodeByte(type);
        out.encodeByte(action);
        out.encodeInt(code);
        return out;
    }

    /** USER_MANNEQUIN 820 */
    public static void handle(Char chr, InPacket in) {
        in.decodeInt(); // tick
        int type = in.decodeByte();
        int action = in.decodeByte();
        int slot = in.decodeByte();
        if (type < 0 || type >= TYPES || slot < 0 || slot >= OPEN_SLOTS || chr.isZeroBeta()) {
            chr.write(result(type, action, RES_CANT));
            chr.dispose();
            return;
        }
        Map<Integer, Look> map = looks(chr);
        int key = type * SLOTS + slot;
        int code;
        switch (action) {
            case 2 -> { // save the current look
                int v = in.getUnreadAmount() > 0 ? in.decodeByte() : 0;
                int cur = current(chr, type);
                boolean dup = map.entrySet().stream().anyMatch(e -> e.getKey() / SLOTS == type && e.getValue().style == cur);
                if (dup) {
                    code = RES_ALREADY;
                } else if (map.containsKey(key)) {
                    code = RES_FULL;
                } else {
                    Look l = new Look();
                    l.flag = v;
                    l.style = cur;
                    map.put(key, l);
                    save(chr, type, slot, l);
                    code = RES_OK;
                    HyperBlink.meet(chr, HyperBlink.LOOK_QUEST, HyperBlink.LOOK_KEY);
                }
            }
            case 3 -> { // delete
                if (map.remove(key) == null) {
                    code = RES_NONE;
                } else {
                    save(chr, type, slot, null);
                    code = RES_OK;
                }
            }
            case 4 -> { // swap with the current look
                Look l = map.get(key);
                int cur = current(chr, type);
                if (l == null) {
                    code = RES_NONE;
                } else if (l.style == cur) {
                    code = RES_SAME;
                } else {
                    int saved = l.style;
                    l.style = cur;
                    save(chr, type, slot, l);
                    chr.getScriptManager().changeCharacterLook(saved);
                    code = RES_APPLIED;
                }
            }
            default -> code = RES_CANT;
        }
        chr.write(result(type, action, code));
        if (code == RES_OK || code == RES_APPLIED) {
            // the window's list comes from CharacterData: resend it (same map)
            chr.warp(chr.getField(), true);
        }
        chr.dispose();
    }
}
