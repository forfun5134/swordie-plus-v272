package net.swordie.ms.client.jobs.sengoku;

import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.ActorPacket;
import net.swordie.ms.loaders.DataTable;
import net.swordie.ms.util.Util;
import net.swordie.ms.util.Position;

import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;

/**
 * The full property snapshot GMS sends when it creates Kanna's actors: the fixed part from
 * resources/data/kanna-actors.tsv, the per-character part from the given state.
 */
final class KannaActorSnapshot {

    static final int CONTROLLER = 5;
    private static final int TAIL = 0;

    private static final int CONTROLLER_OWNER = 1;
    private static final int SHIKIGAMI_OWNER = 1;
    private static final int SHIKIGAMI_LOCATION = 8;
    private static final int SHIKIGAMI_FOOTHOLD = 12;
    private static final int MOVE_SEQUENCE = 45;
    private static final int SHIKIGAMI_CONTROLLER = 60;
    private static final int SUMMONER_LAST_ATTACK = 62;
    private static final int TARGET_MOB = 63;
    private static final int NET_OWNER = 16;
    private static final int ROLE = 17;
    private static final int REPLICATE_MOVEMENT = 18;
    private static final int HIDDEN = 19;
    private static final int CONTROLLER_SHIKIGAMIS = 20;
    private static final int CONTROLLER_FINAL_ATTACK = 25;
    static final int SUMMONED_HAKU = 69;
    private static final int FIRST_STANDALONE_SLOT = 8;
    private static final int LAST_STANDALONE_SLOT = 15;

    private static final Supplier<Map<Integer, Map<Integer, byte[]>>> FIXED = DataTable.cached("kanna-actors", t -> {
        Map<Integer, Map<Integer, byte[]>> byType = new HashMap<>();
        for (DataTable.Row r : t.rows()) {
            byType.computeIfAbsent(r.i("type"), k -> new TreeMap<>())
                    .put(r.i("slot"), Util.getByteArrayByString(r.str("value").trim()));
        }
        return byType;
    });

    /**
     * What differs per character and moment for one Shikigami; GMS also carries the move sequence the client goes on
     * from, the summoner's last attack time and the target mob into a new map.
     */
    record Actor(int objectId, int[] componentIds, int controllerId, int userId, int charId, byte role,
                 boolean hidden, boolean summonedHaku, float x, float y, int foothold, int moveSequence,
                 double lastAttack, int targetMob) {

        Actor(int objectId, int[] componentIds, int controllerId, int userId, int charId, byte role, boolean hidden,
              boolean summonedHaku, Position position, int foothold) {
            this(objectId, componentIds, controllerId, userId, charId, role, hidden, summonedHaku,
                    position == null ? 0 : position.getX(), position == null ? 0 : position.getY(), foothold, 0, 0, 0);
        }
    }

    private KannaActorSnapshot() {
    }

    static void encodeShikigami(OutPacket out, int type, int classHash, Actor a) {
        Map<Integer, byte[]> props = new TreeMap<>(FIXED.get().get(type));
        byte[] tail = props.remove(TAIL);
        props.put(SHIKIGAMI_OWNER, ref(a.controllerId()));
        props.put(SHIKIGAMI_LOCATION, floats(a.x(), a.y()));
        props.put(SHIKIGAMI_FOOTHOLD, ints(a.foothold()));
        props.put(MOVE_SEQUENCE, ints(a.moveSequence()));
        props.put(SUMMONER_LAST_ATTACK, doubles(a.lastAttack()));
        props.put(TARGET_MOB, ints(a.targetMob()));
        props.put(NET_OWNER, ints(a.userId(), a.charId()));
        props.put(ROLE, new byte[]{a.role()});
        props.put(REPLICATE_MOVEMENT, new byte[]{1});
        props.put(HIDDEN, new byte[]{(byte) (a.hidden() ? 1 : 0)});
        props.put(SHIKIGAMI_CONTROLLER, ref(a.controllerId()));
        if (type == Kanna.HAKU_FOX || type == Kanna.HAKU_HUMAN) {
            props.put(SUMMONED_HAKU, new byte[]{(byte) (a.summonedHaku() ? 1 : 0)});
        }
        ActorPacket.beginObject(out, a.objectId(), classHash, a.componentIds());
        write(out, props, tail);
    }

    static void encodeController(OutPacket out, int objectId, int classHash, int userId, int charId, byte role,
                                 int[] shikigamiIds, boolean finalAttack) {
        encodeController(out, objectId, classHash, userId, charId, role, shikigamiIds, finalAttack, true, true);
    }

    static void encodeRemoteController(OutPacket out, int objectId, int classHash, int userId, int charId, byte role,
                                       int[] shikigamiIds) {
        encodeController(out, objectId, classHash, userId, charId, role, shikigamiIds, false, false, false);
    }

    /** The controller inside SET_FIELD and USER_ENTER_FIELD: GMS leaves out slots 8-15 there. */
    static void encodeEntryController(OutPacket out, int objectId, int classHash, int userId, int charId, byte role,
                                      int[] shikigamiIds, boolean finalAttack) {
        encodeController(out, objectId, classHash, userId, charId, role, shikigamiIds, finalAttack, false, true);
    }

    private static void encodeController(OutPacket out, int objectId, int classHash, int userId, int charId,
                                         byte role, int[] shikigamiIds, boolean finalAttack, boolean standalone,
                                         boolean own) {
        Map<Integer, byte[]> props = new TreeMap<>(FIXED.get().get(CONTROLLER));
        if (!standalone) {
            props.keySet().removeIf(slot -> slot >= FIRST_STANDALONE_SLOT && slot <= LAST_STANDALONE_SLOT);
        }
        byte[] tail = props.remove(TAIL);
        props.put(NET_OWNER, ints(userId, charId));
        props.put(ROLE, new byte[]{role});
        props.put(REPLICATE_MOVEMENT, new byte[]{0});
        props.put(HIDDEN, new byte[]{0});
        for (int i = 0; i < shikigamiIds.length; i++) {
            props.put(CONTROLLER_SHIKIGAMIS + i, ref(shikigamiIds[i]));
        }
        if (own) {
            props.put(CONTROLLER_FINAL_ATTACK, new byte[]{(byte) (finalAttack ? 1 : 0)});
        } else {
            props.remove(CONTROLLER_FINAL_ATTACK);
        }
        ActorPacket.beginObject(out, objectId, classHash);
        write(out, props, tail);
    }

    private static void write(OutPacket out, Map<Integer, byte[]> props, byte[] tail) {
        props.forEach((slot, value) -> ActorPacket.encodeProperty(out, slot, value));
        out.encodeShort(0);
        out.encodeArr(tail);
    }

    private static byte[] ref(int objectId) {
        return ints(objectId, 0);
    }

    private static byte[] ints(int... values) {
        OutPacket p = new OutPacket();
        for (int v : values) {
            p.encodeInt(v);
        }
        return p.getData();
    }

    private static byte[] doubles(double value) {
        OutPacket p = new OutPacket();
        p.encodeDouble(value);
        return p.getData();
    }

    private static byte[] floats(float... values) {
        OutPacket p = new OutPacket();
        for (float v : values) {
            p.encodeInt(Float.floatToIntBits(v));
        }
        return p.getData();
    }
}
