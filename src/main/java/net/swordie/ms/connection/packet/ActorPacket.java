package net.swordie.ms.connection.packet;

import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.util.FileTime;

import java.util.Collection;

/**
 * The v271 client's actor replication (the WZ2 actor system: ALynnController, AKannaController, AUserController ...).
 * <p>
 * Object stream (0x146676560): per object int id (0 ends the stream), int class hash, byte mode. Mode 4 destroys the
 * object (+ 1 byte). Modes 1/2/3 create or update it (1: + int, 2: + int + 8 bytes; 3: nothing more), then records:
 * the first record's type is the mode, each next one is a byte (0 ends the object). A create/update record is a
 * component list (byte index + 1, int net id; byte 0 ends), the properties as (u16 slot + 1, value) ended by u16 0,
 * then length-prefixed sub-blocks ended by u16 0.
 * <p>
 * Slots count the replicated properties of the class and its bases in order, an array property taking one slot per
 * element. The AActor base fills slots 1-19: 8 Location (2 floats), 16 NetOwnerID (int user, int character),
 * 17 role (byte, the client's own role: 1 simulated, 2 autonomous), 18 bReplicateMovement, 19 bHidden.
 * An object reference is int object id, int 0.
 * <p>
 * RPC calls (USER_ACTOR_REPLICATION with byte 9, read by 0x146685760): per call u16 length of the rest, int object,
 * u16 RPC index, arguments. RPC indexes count the class's bases first: AActor + UObject have 50.
 */
public class ActorPacket {

    public static final int LYNN_CONTROLLER_HASH = 0x243ff351;
    public static final int USER_CONTROLLER_HASH = 0x825ad512;
    public static final int SKILL_AFFECTED_AREA_HASH = 0x352dd199;
    /**
     * ASkillMonolithManager: the field's Monolith (Frenzy Totem) manager. The client refuses to cast 80011261 (and
     * Chains of Resentment 80012584) without it, sending nothing, so the server sends it on every field entry as GMS
     * does. AActor slots 1 and 8-19 as in a stream of its own, slot 20 bSummonableField, slot 21 three bytes.
     */
    public static final int MONOLITH_MANAGER_HASH = 0xB7F7589B;
    /** The manager's object id on a field's channel, apart from the ids {@code Field.nextFieldActorId} counts up. */
    public static final int MONOLITH_MANAGER_ID = 0x30000001;
    private static final short SLOT_MONOLITH_SUMMONABLE_FIELD = 20;
    private static final short SLOT_MONOLITH_LAST = 21;
    private static final int MONOLITH_LAST_SLOT_SIZE = 3;
    public static final int BASE_RPC_COUNT = 50;
    public static final byte ROLE_SIMULATED = 1;
    public static final byte ROLE_AUTONOMOUS = 2;
    private static final byte MODE_UPDATE = 3;
    private static final byte MODE_DESTROY = 4;
    private static final byte RPC_CALLS = 9;
    private static final short USER_CONTROLLER_SLOT_FIRST_LONG = 9;
    private static final short USER_CONTROLLER_SLOT_LAST = 20;
    private static final int NO_TARGET = -1;
    /** The byte GMS puts before an object stream; the stream runs to the end of the packet. */
    private static final byte OBJECT_STREAM = 0x0B;
    /** CWvsContext::OnExtraSystemResult's key for the replication clock messages. */
    private static final int CLOCK_KEY = 0x3f7d24b3; // wire B3 24 7D 3F, as GMS
    private static final long CLOCK_EPOCH = System.currentTimeMillis();

    public static void beginObject(OutPacket outPacket, int objectId, int classHash) {
        beginObject(outPacket, objectId, classHash, new int[0]);
    }

    /** An object with its components' net ids, in component order. */
    public static void beginObject(OutPacket outPacket, int objectId, int classHash, int[] componentIds) {
        outPacket.encodeInt(objectId);
        outPacket.encodeInt(classHash);
        outPacket.encodeByte(MODE_UPDATE);
        for (int i = 0; i < componentIds.length; i++) {
            outPacket.encodeByte(i + 1);
            outPacket.encodeInt(componentIds[i]);
        }
        outPacket.encodeByte(0);
    }

    /** One property: its slot and the value already in wire form. */
    public static void encodeProperty(OutPacket outPacket, int slot, byte[] value) {
        outPacket.encodeShort(slot);
        outPacket.encodeArr(value);
    }

    public static void endObject(OutPacket outPacket) {
        outPacket.encodeShort(0); // properties
        outPacket.encodeShort(0); // sub-blocks
        outPacket.encodeByte(0); // records
    }

    public static void destroyObject(OutPacket outPacket, int objectId, int classHash) {
        outPacket.encodeInt(objectId);
        outPacket.encodeInt(classHash);
        outPacket.encodeByte(MODE_DESTROY);
        outPacket.encodeByte(0);
    }

    /** AActor slots 16-19 for an actor owned by the given user. */
    public static void encodeActorBase(OutPacket outPacket, int userId, int charId, byte role) {
        encodeActorBase(outPacket, userId, charId, role, false);
    }

    public static void encodeActorBase(OutPacket outPacket, int userId, int charId, byte role,
                                       boolean replicateMovement) {
        outPacket.encodeShort(16);
        outPacket.encodeInt(userId);
        outPacket.encodeInt(charId);
        outPacket.encodeShort(17);
        outPacket.encodeByte(role);
        outPacket.encodeShort(18);
        outPacket.encodeByte(replicateMovement);
        outPacket.encodeShort(19);
        outPacket.encodeByte(0);
    }

    public static void encodeActorBase(OutPacket outPacket, int userId, int charId) {
        encodeActorBase(outPacket, userId, charId, ROLE_SIMULATED);
    }

    /**
     * The user's AUserController as GMS sends it: slot 1 an empty reference, slots 8-15 only in a stream of its own
     * (left out inside SET_FIELD), 16-19 the base, 20 no object (-1).
     */
    public static void encodeUserController(OutPacket outPacket, int objectId, int userId, int charId,
                                            boolean standalone) {
        beginObject(outPacket, objectId, USER_CONTROLLER_HASH);
        encodeObjectRef(outPacket, 1, 0);
        if (standalone) {
            encodeStandaloneSlots(outPacket);
        }
        encodeActorBase(outPacket, userId, charId);
        outPacket.encodeShort(USER_CONTROLLER_SLOT_LAST);
        outPacket.encodeInt(NO_TARGET);
        endObject(outPacket);
    }

    public static void encodeStandaloneSlots(OutPacket outPacket) {
        encodeLocation(outPacket, 0, 0);
        outPacket.encodeShort(USER_CONTROLLER_SLOT_FIRST_LONG);
        outPacket.encodeLong(0);
        for (int slot = 10; slot <= 13; slot++) {
            outPacket.encodeShort(slot);
            outPacket.encodeInt(0);
        }
        for (int slot = 14; slot <= 15; slot++) {
            outPacket.encodeShort(slot);
            outPacket.encodeByte(0);
        }
    }

    /** AActor slot 8: the replicated location. */
    public static void encodeLocation(OutPacket outPacket, float x, float y) {
        outPacket.encodeShort(8);
        outPacket.encodeInt(Float.floatToIntBits(x));
        outPacket.encodeInt(Float.floatToIntBits(y));
    }

    public static void encodeObjectRef(OutPacket outPacket, int slot, int objectId) {
        outPacket.encodeShort(slot);
        outPacket.encodeInt(objectId);
        outPacket.encodeInt(0);
    }

    public static OutPacket create(ActorOwner source, int charId, int[] ids, byte[] objects) {
        return stream(charId, objects).setActorNote(new ActorNote(ActorNote.Kind.CREATE, charId, ids, source));
    }

    public static OutPacket update(ActorOwner source, int charId, int[] ids, byte[] objects) {
        return stream(charId, objects).setActorNote(new ActorNote(ActorNote.Kind.UPDATE, charId, ids, source));
    }

    public static OutPacket destroy(int charId, Collection<Integer> ids) {
        OutPacket objects = new OutPacket();
        int[] gone = new int[ids.size()];
        int i = 0;
        for (int id : ids) {
            destroyObject(objects, id, 0);
            gone[i++] = id;
        }
        return stream(charId, objects.getData())
                .setActorNote(new ActorNote(ActorNote.Kind.DESTROY, charId, gone, null));
    }

    /** The field's ASkillMonolithManager, an actor of no one; {@code summonable} lets a Monolith be placed. */
    public static void encodeMonolithManager(OutPacket outPacket, int objectId, boolean summonable) {
        beginObject(outPacket, objectId, MONOLITH_MANAGER_HASH);
        encodeObjectRef(outPacket, 1, 0);
        encodeStandaloneSlots(outPacket);
        encodeActorBase(outPacket, 0, 0);
        outPacket.encodeShort(SLOT_MONOLITH_SUMMONABLE_FIELD);
        outPacket.encodeByte(summonable);
        outPacket.encodeShort(SLOT_MONOLITH_LAST);
        outPacket.encodeArr(new byte[MONOLITH_LAST_SLOT_SIZE]);
        endObject(outPacket);
    }

    /** GMS marks towns and instances summonable as well (nearly every field entry on v272). */
    public static OutPacket monolithManager() {
        return monolithManager(MONOLITH_MANAGER_ID, true);
    }

    static OutPacket monolithManager(int objectId, boolean summonable) {
        OutPacket objects = new OutPacket();
        encodeMonolithManager(objects, objectId, summonable);
        return fieldStream(objects.getData());
    }

    /** An object stream on the field's actor channel (FIELD_ACTOR_REPLICATION): no character id. */
    public static OutPacket fieldStream(byte[] objects) {
        OutPacket outPacket = fieldChannel(OBJECT_STREAM);
        outPacket.encodeArr(objects);
        return outPacket;
    }

    /** One RPC call on an object of the field's actor channel; {@code rpcIndex} counts the bases' functions too. */
    public static OutPacket fieldActorRpc(int objectId, int rpcIndex, byte[] args) {
        OutPacket outPacket = fieldChannel(RPC_CALLS);
        outPacket.encodeShort(Integer.BYTES + Short.BYTES + args.length);
        outPacket.encodeInt(objectId);
        outPacket.encodeShort(rpcIndex);
        outPacket.encodeArr(args);
        return outPacket;
    }

    private static OutPacket fieldChannel(byte kind) {
        OutPacket outPacket = new OutPacket(OutHeader.FIELD_ACTOR_REPLICATION);
        outPacket.encodeByte(kind);
        return outPacket;
    }

    public static OutPacket stream(int charId, byte[] objects) {
        OutPacket outPacket = new OutPacket(OutHeader.USER_ACTOR_REPLICATION);
        outPacket.encodeInt(charId);
        outPacket.encodeByte(OBJECT_STREAM);
        outPacket.encodeArr(objects);
        return outPacket;
    }

    /** One RPC call on an object of a user's channel; {@code rpcIndex} counts the bases' functions too. */
    public static OutPacket userActorRpc(int charId, int objectId, int rpcIndex, byte[] args) {
        OutPacket outPacket = new OutPacket(OutHeader.USER_ACTOR_REPLICATION);
        outPacket.encodeInt(charId);
        outPacket.encodeByte(RPC_CALLS);
        outPacket.encodeShort(4 + 2 + args.length);
        outPacket.encodeInt(objectId);
        outPacket.encodeShort(rpcIndex);
        outPacket.encodeArr(args);
        return outPacket.setActorNote(new ActorNote(ActorNote.Kind.RPC, charId, new int[]{objectId}, null));
    }

    /** Seconds on the replication clock the client keeps after {@link #clockSync()}. */
    public static double clockNow() {
        return (System.currentTimeMillis() - CLOCK_EPOCH) / 1000D;
    }

    /**
     * Sets the client's replication clock, which time properties such as ALynnController.PeckingBladeAssaultEndTime
     * are compared with: key, u16 1, double seconds, 8 bytes.
     */
    public static OutPacket clockSync() {
        return clockSync(clockNow(), FileTime.currentTime());
    }

    static OutPacket clockSync(double seconds, FileTime now) {
        OutPacket outPacket = new OutPacket(OutHeader.EXTRA_SYSTEM_RESULT);
        outPacket.encodeInt(CLOCK_KEY);
        outPacket.encodeShort(1);
        outPacket.encodeDouble(seconds);
        outPacket.encodeFT(now);
        return outPacket;
    }
}
