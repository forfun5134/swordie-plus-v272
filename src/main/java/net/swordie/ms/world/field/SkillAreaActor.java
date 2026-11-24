package net.swordie.ms.world.field;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.ActorPacket;
import net.swordie.ms.handlers.executors.EventManager;
import net.swordie.ms.util.Position;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ScheduledFuture;

/**
 * A skill's area as the client's AMapleSkillAffectedArea, an object of the field's actor channel
 * (FIELD_ACTOR_REPLICATION): the client draws it and, for an attacking area, sends its hits as attacks of the area's
 * skill. Everyone in the map gets it, a player who comes in later when they enter. About every 1.1 s GMS resends the
 * field time (slot 12), the first time with the location; when the area's time is up or its owner is gone or dead it
 * sends the end flag (slot 29), and one update later it destroys the object.
 */
public class SkillAreaActor {

    /** Slot 12 counts the field's time in 30 ms steps. */
    public static final int FIELD_TICK_MS = 30;
    public static final long NET_UPDATE_MS = 1100;

    private static final int SLOT_OWNER_REF = 1;
    /** The AActor base slots GMS's create fills with zeros, by width: 8-byte, int and byte slots. */
    private static final int[] ZERO_LONG_SLOTS = {2, 3, 4};
    private static final int SLOT_FLOAT_PAIR = 5;
    private static final int SLOT_SHORT = 6;
    private static final int SLOT_LONG_BEFORE_PLACE = 7;
    private static final int SLOT_LONG_AFTER_PLACE = 9;
    private static final int FIRST_INT_SLOT = 10;
    private static final int LAST_INT_SLOT = 13;
    private static final int FIRST_BYTE_SLOT = 14;
    private static final int LAST_BYTE_SLOT = 15;
    private static final int SLOT_ATTACK_DELAY = 27;
    private static final long MS_PER_SECOND = 1000;
    private static final int SLOT_FIELD_TICK = 12;
    private static final int SLOT_SKILL = 20;
    private static final int SLOT_LEVEL = 21;
    private static final int SLOT_TARGETS = 22;
    private static final int SLOT_INTERVAL = 23;
    private static final int SLOT_PROGRESS = 24;
    private static final int SLOT_LIFE = 25;
    private static final int SLOT_DIRECTION = 26;
    private static final int SLOT_ACTIVE = 28;
    private static final int SLOT_ENDING = 29;
    private static final int SLOT_HITS = 30;
    private static final int SLOT_ASSET = 31;
    private static final float CREATE_SCALE = 1f;
    /** What GMS's create carries in every slot the area does not use. */
    private static final int EMPTY = 0;

    /**
     * What a kind of area sends besides its skill, level, place and direction. The attack delay is the skill's
     * attackDelay in seconds: the client's first hit comes that long after the create, and the area lasts that much
     * longer than its life.
     */
    public record Kind(int skillId, int targets, float interval, float lifeSec, int hits, long assetKey,
                       double attackDelaySec) {

        public Kind(int skillId, int targets, float interval, float lifeSec, int hits, long assetKey) {
            this(skillId, targets, interval, lifeSec, hits, assetKey, 0);
        }

        public long lastsMs() {
            return (long) ((lifeSec + attackDelaySec) * MS_PER_SECOND);
        }
    }

    private final Field field;
    private final int objectId;
    private final Char owner;
    private final Kind kind;
    private final int slv;
    private final Position position;
    private final int direction;
    private final long createdAt = System.currentTimeMillis();
    private final Set<Integer> receivers = ConcurrentHashMap.newKeySet();
    private volatile boolean ending;
    private volatile boolean gone;
    private boolean locationResent;
    private ScheduledFuture timer;

    private SkillAreaActor(Field field, Char owner, Kind kind, int slv, Position position, int direction) {
        this.field = field;
        this.objectId = field.nextFieldActorId();
        this.owner = owner;
        this.kind = kind;
        this.slv = slv;
        this.position = position;
        this.direction = direction;
    }

    /** Creates the area in the owner's map for everyone there. */
    public static SkillAreaActor spawn(Char owner, Kind kind, int slv, Position position, int direction) {
        Field field = owner.getField();
        if (field == null || position == null) {
            return null;
        }
        SkillAreaActor area = new SkillAreaActor(field, owner, kind, slv, position.deepCopy(), direction);
        field.addSkillAreaActor(area);
        for (Char chr : field.getChars()) {
            area.showTo(chr);
        }
        area.timer = EventManager.addFixedRateEvent(area::update, NET_UPDATE_MS, NET_UPDATE_MS);
        return area;
    }

    public int getObjectId() {
        return objectId;
    }

    public Kind getKind() {
        return kind;
    }

    public boolean isEnding() {
        return ending || gone;
    }

    /** Sends the whole object to a character that has just come into the map (or was there at the create). */
    public void showTo(Char chr) {
        if (gone || chr.getField() != field) {
            return;
        }
        receivers.add(chr.getId());
        chr.write(ActorPacket.fieldStream(encodeCreate(field.getFieldTick())));
    }

    /** Sends the end flag now; the object is destroyed one update later. */
    public void end() {
        if (ending || gone) {
            return;
        }
        ending = true;
        OutPacket objects = new OutPacket();
        ActorPacket.beginObject(objects, objectId, ActorPacket.SKILL_AFFECTED_AREA_HASH);
        objects.encodeShort(SLOT_ENDING);
        objects.encodeByte(true);
        ActorPacket.endObject(objects);
        send(objects.getData());
    }

    private void update() {
        if (gone) {
            return;
        }
        if (ending) {
            destroy();
            return;
        }
        boolean ownerGone = owner.getClient() == null || owner.getField() != field || owner.isDead();
        if (ownerGone || System.currentTimeMillis() - createdAt >= kind.lastsMs()) {
            end();
            return;
        }
        OutPacket objects = new OutPacket();
        ActorPacket.beginObject(objects, objectId, ActorPacket.SKILL_AFFECTED_AREA_HASH);
        if (!locationResent) {
            locationResent = true;
            ActorPacket.encodeLocation(objects, position.getX(), position.getY());
        }
        objects.encodeShort(SLOT_FIELD_TICK);
        objects.encodeInt(field.getFieldTick());
        ActorPacket.endObject(objects);
        send(objects.getData());
    }

    private void destroy() {
        gone = true;
        EventManager.stopTimer(timer);
        field.removeSkillAreaActor(this);
        OutPacket objects = new OutPacket();
        ActorPacket.destroyObject(objects, objectId, ActorPacket.SKILL_AFFECTED_AREA_HASH);
        send(objects.getData());
        receivers.clear();
    }

    private void send(byte[] objects) {
        for (Char chr : field.getChars()) {
            if (receivers.contains(chr.getId())) {
                chr.write(ActorPacket.fieldStream(objects));
            }
        }
    }

    byte[] encodeCreate(int fieldTick) {
        OutPacket out = new OutPacket();
        ActorPacket.beginObject(out, objectId, ActorPacket.SKILL_AFFECTED_AREA_HASH);
        ActorPacket.encodeObjectRef(out, SLOT_OWNER_REF, EMPTY);
        for (int slot : ZERO_LONG_SLOTS) {
            out.encodeShort(slot);
            out.encodeLong(EMPTY);
        }
        out.encodeShort(SLOT_FLOAT_PAIR);
        encodeFloat(out, EMPTY);
        encodeFloat(out, CREATE_SCALE);
        out.encodeShort(SLOT_SHORT);
        out.encodeShort(EMPTY);
        out.encodeShort(SLOT_LONG_BEFORE_PLACE);
        out.encodeLong(EMPTY);
        ActorPacket.encodeLocation(out, position.getX(), position.getY());
        out.encodeShort(SLOT_LONG_AFTER_PLACE);
        out.encodeLong(EMPTY);
        for (int slot = FIRST_INT_SLOT; slot <= LAST_INT_SLOT; slot++) {
            out.encodeShort(slot);
            out.encodeInt(slot == SLOT_FIELD_TICK ? fieldTick : EMPTY);
        }
        for (int slot = FIRST_BYTE_SLOT; slot <= LAST_BYTE_SLOT; slot++) {
            out.encodeShort(slot);
            out.encodeByte(EMPTY);
        }
        ActorPacket.encodeActorBase(out, owner.getUserId(), owner.getId(), ActorPacket.ROLE_SIMULATED, true);
        out.encodeShort(SLOT_SKILL);
        out.encodeInt(kind.skillId());
        out.encodeShort(SLOT_LEVEL);
        out.encodeInt(slv);
        out.encodeShort(SLOT_TARGETS);
        out.encodeInt(kind.targets());
        out.encodeShort(SLOT_INTERVAL);
        encodeFloat(out, kind.interval());
        out.encodeShort(SLOT_PROGRESS);
        encodeFloat(out, EMPTY);
        out.encodeShort(SLOT_LIFE);
        encodeFloat(out, kind.lifeSec());
        out.encodeShort(SLOT_DIRECTION);
        out.encodeByte(direction);
        out.encodeShort(SLOT_ATTACK_DELAY);
        out.encodeLong(Double.doubleToLongBits(kind.attackDelaySec()));
        out.encodeShort(SLOT_ACTIVE);
        out.encodeByte(true);
        out.encodeShort(SLOT_ENDING);
        out.encodeByte(ending);
        out.encodeShort(SLOT_HITS);
        out.encodeInt(kind.hits());
        out.encodeShort(SLOT_ASSET);
        out.encodeLong(kind.assetKey());
        ActorPacket.endObject(out);
        return out.getData();
    }

    private static void encodeFloat(OutPacket out, float value) {
        out.encodeInt(Float.floatToIntBits(value));
    }
}
