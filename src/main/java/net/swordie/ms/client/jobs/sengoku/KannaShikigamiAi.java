package net.swordie.ms.client.jobs.sengoku;

import net.swordie.ms.ServerSettings;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.ActorPacket;
import net.swordie.ms.handlers.executors.EventManager;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.loaders.StringData;
import net.swordie.ms.loaders.containerclasses.SkillStringInfo;
import net.swordie.ms.util.Position;
import net.swordie.ms.util.Rect;
import net.swordie.ms.world.field.Field;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ScheduledFuture;
import java.util.function.Consumer;
import java.util.function.DoubleSupplier;
import java.util.function.IntFunction;

/**
 * The server half of the Shikigami AI. The owner's client runs the AI of its actors but waits for the server on four
 * things: it acks every move batch the actor sends, picks the target mob (AKannaShikigami.TargetMobID), answers the
 * teleport next to the target, and starts the [Order] attacks.
 */
final class KannaShikigamiAi {

    private static final Logger log = LogManager.getLogger(KannaShikigamiAi.class);

    private static final int SLOT_HIDDEN = 19;
    private static final int SLOT_SUMMONER_LAST_ATTACK = 62;
    private static final int SLOT_TARGET_MOB = 63;
    private static final int SLOT_STAND_STARTED = 65;

    private static final int RPC_SERVER_MOVE = 60;
    private static final int RPC_CLIENT_MOVE_ACK = 61;
    private static final int RPC_CLIENT_TELEPORT_TO = 68;
    private static final int RPC_CLIENT_ATTACK_LEAP = 98;
    private static final int RPC_BROADCAST_PLAY_ACTION = 77;
    private static final int RPC_PLAY_SPECIAL_VOICE = 82;
    private static final int RPC_CLIENT_BEGIN_ATTACK = 83;
    private static final int RPC_NOTIFY_SUMMONED = 87;
    private static final int RPC_SERVER_SET_VISIBLE = 89;
    private static final int RPC_SERVER_START_MOVE_ACTION = 97;
    private static final int RPC_SERVER_TELEPORT_TO_TARGET_MOB = 93;
    private static final int RPC_SERVER_ATTACK_LEAP = 99;

    /** Offset of the batch counter in the move RPC's arguments (byte kind, byte count, byte, then the int). */
    private static final int MOVE_COUNTER_OFFSET = 3;
    /** A first batch has no earlier one to ack; the client counts in steps of this size. */
    private static final int MOVE_COUNTER_STEP = 17;
    private static final int PLAY_ACTION_KIND = 3;
    private static final String ORDER_ACTION = "order";
    private static final String ORDER_NAME_MARK = "[Order]";
    private static final float[] PLAY_ACTION_TIMES = {0f, 0f, 1f, 1f, 0f, 1f};
    private static final int BEGIN_ATTACK_ACTIVE = 1;
    private static final int BEGIN_ATTACK_PADDING = 10;
    private static final long TARGET_INTERVAL_MS = 1000;
    private static final String ELITE_TARGETS = "test.kannaEliteTargets";
    private static final long FOLLOW_INTERVAL_MS = 1000;
    private static final long FOLLOW_STAND_DELAY_MS = 300;
    private static final int FOLLOW_BEHIND = 50;
    private static final long OWNER_STAMP_INTERVAL_MS = 1000;
    /** Spinning Strike's attack box (Skill.wz lt/rb): where a Shikigami looks for its next mob. */
    private static final int SPINNING_STRIKE_ATTACK = 42101003;
    private static final int HEXA_SPINNING_STRIKE_ATTACK = 42141008;
    private static final int SHADE_FLETCHED_ARROW_ATTACK = 42121012;
    private static final int HEXA_SHADE_FLETCHED_ARROW_ATTACK = 42141016;
    private static final int PULVERIZING_STRIKE_ATTACK = 42121055;
    private static final int HEXA_PULVERIZING_STRIKE_ATTACK = 42141011;
    private static final int EXECUTE_ATTACK = 42121010;
    private static final int HEXA_EXECUTE_ATTACK = 42141024;
    private static final int SOUL_SEARING_VENOM_ATTACK = 400021156;
    private static final int TARGET_RANGE_SKILL = HEXA_SPINNING_STRIKE_ATTACK;

    /** stamps: the order also stamps every Shikigami's last attack time ([Order] skills, not [Spirit] ones). */
    private record Order(int shikigami, int attackSkill, boolean stamps) {
        Order(int shikigami, int attackSkill) {
            this(shikigami, attackSkill, true);
        }
    }

    private static final Map<Integer, Order> ORDERS = Map.ofEntries(
            Map.entry(Kanna.ORDER_SPINNING_STRIKE, new Order(Kanna.ONI, SPINNING_STRIKE_ATTACK)),
            Map.entry(Kanna.HEXA_ORDER_SPINNING_STRIKE, new Order(Kanna.ONI, HEXA_SPINNING_STRIKE_ATTACK)),
            Map.entry(Kanna.HEXA_ORDER_SPINNING_STRIKE_2, new Order(Kanna.ONI, HEXA_SPINNING_STRIKE_ATTACK)),
            Map.entry(Kanna.ORDER_SHADE_FLETCHED_ARROW, new Order(Kanna.TENGU, SHADE_FLETCHED_ARROW_ATTACK)),
            Map.entry(Kanna.HEXA_ORDER_SHADE_FLETCHED_ARROW, new Order(Kanna.TENGU, HEXA_SHADE_FLETCHED_ARROW_ATTACK)),
            Map.entry(Kanna.HEXA_ORDER_SHADE_FLETCHED_ARROW_2,
                    new Order(Kanna.TENGU, HEXA_SHADE_FLETCHED_ARROW_ATTACK)),
            Map.entry(Kanna.ORDER_PULVERIZING_STRIKE, new Order(Kanna.ONI, PULVERIZING_STRIKE_ATTACK)),
            Map.entry(Kanna.ORDER_PULVERIZING_STRIKE_2, new Order(Kanna.ONI, PULVERIZING_STRIKE_ATTACK)),
            Map.entry(Kanna.HEXA_ORDER_PULVERIZING_STRIKE, new Order(Kanna.ONI, HEXA_PULVERIZING_STRIKE_ATTACK)),
            Map.entry(Kanna.HEXA_ORDER_PULVERIZING_STRIKE_2, new Order(Kanna.ONI, HEXA_PULVERIZING_STRIKE_ATTACK)),
            Map.entry(Kanna.ORDER_EXECUTE, new Order(Kanna.OROCHI, EXECUTE_ATTACK)),
            Map.entry(Kanna.HEXA_ORDER_EXECUTE, new Order(Kanna.OROCHI, HEXA_EXECUTE_ATTACK)),
            Map.entry(Kanna.UNLEASH_SOUL_SEARING_VENOM, new Order(Kanna.OROCHI, SOUL_SEARING_VENOM_ATTACK, false)));
    private static final int[] SUMMONED = {Kanna.ONI, Kanna.TENGU, Kanna.OROCHI};

    private final Kanna kanna;
    private final Char chr;
    private final Map<Integer, Integer> lastMove = new HashMap<>();
    private final Map<Integer, Integer> target = new HashMap<>();
    private final Map<Integer, Position> targetPos = new HashMap<>();
    private final Map<Integer, Position> lastSpot = new HashMap<>();
    private final Set<Integer> stampOnShow = new HashSet<>();
    private final DoubleSupplier clock;
    private ScheduledFuture targeting;
    private ScheduledFuture following;
    private long lastOwnerStamp;
    private boolean loggedNoRange;
    private final Set<Integer> loggedUnhandledOrders = new HashSet<>();

    KannaShikigamiAi(Kanna kanna, Char chr, DoubleSupplier clock) {
        this.kanna = kanna;
        this.chr = chr;
        this.clock = clock;
    }

    /** An RPC from one of the actors; false when it is not one of the AI's. */
    boolean handle(int type, int objectId, int rpc, byte[] args) {
        switch (rpc) {
            case RPC_SERVER_MOVE:
                ackMove(objectId, args);
                return true;
            case RPC_SERVER_SET_VISIBLE:
                if (args.length >= 1) {
                    setVisible(type, args[0] != 0);
                }
                return true;
            case RPC_SERVER_TELEPORT_TO_TARGET_MOB:
                teleportToTarget(type);
                return true;
            case RPC_SERVER_ATTACK_LEAP:
                attackLeap(type, args);
                return true;
            case RPC_SERVER_START_MOVE_ACTION:
                sendUpdate(type, body -> encodeStandStarted(body, 0));
                return true;
            default:
                return false;
        }
    }

    /** The actor reports each move batch; the client keeps sending only when the one before it was acked. */
    private void ackMove(int objectId, byte[] args) {
        if (args.length < MOVE_COUNTER_OFFSET + Integer.BYTES) {
            return;
        }
        int counter = ByteBuffer.wrap(args).order(ByteOrder.LITTLE_ENDIAN).getInt(MOVE_COUNTER_OFFSET);
        Integer previous = lastMove.put(objectId, counter);
        int acked = previous != null ? previous : Math.max(0, counter - MOVE_COUNTER_STEP);
        OutPacket ack = new OutPacket();
        ack.encodeInt(acked);
        chr.write(ActorPacket.userActorRpc(chr.getId(), objectId, RPC_CLIENT_MOVE_ACK, ack.getData()));
    }

    /**
     * The owner's client shows or hides a Shikigami. Haku's show also starts its stand timer; a Shikigami's first show
     * after its summon stamps every Shikigami's last attack time, the later ones only clear bHidden.
     */
    private void setVisible(int type, boolean visible) {
        boolean haku = type == Kanna.HAKU_FOX || type == Kanna.HAKU_HUMAN;
        if (!visible) {
            if (haku) {
                sendUpdate(type, body -> {
                    ActorPacket.encodeProperty(body, SLOT_HIDDEN, new byte[]{1});
                    encodeStandStarted(body, 0);
                });
            } else {
                setHidden(type, true);
            }
            return;
        }
        double now = clock.getAsDouble();
        if (haku) {
            sendUpdate(type, body -> {
                ActorPacket.encodeProperty(body, SLOT_HIDDEN, new byte[]{0});
                encodeStandStarted(body, (float) now);
            });
            return;
        }
        boolean stamp = stampOnShow.remove(type);
        sendUpdates(t -> {
            if (t == type) {
                return body -> {
                    ActorPacket.encodeProperty(body, SLOT_HIDDEN, new byte[]{0});
                    if (stamp) {
                        encodeLastAttack(body, now);
                    }
                };
            }
            return stamp ? body -> encodeLastAttack(body, now) : null;
        });
    }

    /**
     * A Haku form comes out or goes away. GMS flips its bSummonedHaku and notifies it (87); one coming out is first put
     * behind its summoner and says its line (82). The owner's client then shows or hides it itself (89).
     */
    void setHakuSummoned(int type, boolean summoned) {
        Field field = chr.getField();
        if (field == null || chr.getClient() == null || !kanna.actorsLive()) {
            return;
        }
        int id = kanna.actorId(type);
        if (summoned && chr.getPosition() != null) {
            followPrepare(type);
            teleportToFollowSpot(type);
        }
        OutPacket body = new OutPacket();
        ActorPacket.beginObject(body, id, Kanna.SHIKIGAMI_HASH[type]);
        ActorPacket.encodeProperty(body, KannaActorSnapshot.SUMMONED_HAKU, new byte[]{(byte) (summoned ? 1 : 0)});
        ActorPacket.endObject(body);
        chr.write(kanna.actorUpdate(body.getData(), id));
        field.broadcastPacket(kanna.actorUpdate(body.getData(), id), chr);
        chr.write(ActorPacket.userActorRpc(chr.getId(), id, RPC_NOTIFY_SUMMONED, new byte[0]));
        if (summoned) {
            chr.write(ActorPacket.userActorRpc(chr.getId(), id, RPC_PLAY_SPECIAL_VOICE, new byte[]{1}));
        }
    }

    private static void encodeLastAttack(OutPacket body, double now) {
        body.encodeShort(SLOT_SUMMONER_LAST_ATTACK);
        body.encodeDouble(now);
    }

    private static void encodeStandStarted(OutPacket body, float time) {
        body.encodeShort(SLOT_STAND_STARTED);
        body.encodeInt(Float.floatToIntBits(time));
    }

    /** A cast of the Shikigami's summon skill: its next show stamps the last attack time. */
    void summoned(int type) {
        stampOnShow.add(type);
    }

    /**
     * The Shikigami appears next to its target mob. GMS answers every call: the client hid the Shikigami before asking
     * and waits for this, so a mob that died meanwhile gives its last spot, and no target at all the summoner's.
     */
    private void teleportToTarget(int type) {
        Field field = chr.getField();
        if (field == null || !kanna.actorsLive()) {
            return;
        }
        Position pos = targetSpot(type);
        if (pos == null) {
            pos = chr.getPosition();
        }
        if (pos == null) {
            return;
        }
        lastSpot.put(type, pos);
        chr.write(ActorPacket.userActorRpc(chr.getId(), kanna.actorId(type), RPC_CLIENT_TELEPORT_TO,
                teleportArgs(pos)));
    }

    /** Where the Shikigami's target mob stands now, or where it last stood; null without a target. */
    private Position targetSpot(int type) {
        Field field = chr.getField();
        if (field != null && field.getLifeByObjectID(target.getOrDefault(type, 0)) instanceof Mob mob
                && mob.getPosition() != null) {
            return mob.getPosition();
        }
        return targetPos.get(type);
    }

    /**
     * Oni's leap (call 99 with the attack skill's id): GMS answers every call with the prepared teleport next to the
     * target mob, the leap (skill, where the Oni was, where it lands) and the Oni hidden until its client shows it
     * again; the Oni's AI waits for it and stands still for good when it never comes.
     */
    private void attackLeap(int type, byte[] args) {
        Field field = chr.getField();
        if (field == null || !kanna.actorsLive() || args.length < Integer.BYTES) {
            return;
        }
        int skillId = ByteBuffer.wrap(args).order(ByteOrder.LITTLE_ENDIAN).getInt();
        Position from = lastSpot.getOrDefault(type, chr.getPosition());
        Position to = targetSpot(type);
        if (to == null) {
            to = from;
        }
        if (from == null || to == null) {
            return;
        }
        lastSpot.put(type, to);
        log.debug("[Kanna] {} Shikigami {} leaps with skill {} to {}", chr.getName(), type, skillId, to);
        int id = kanna.actorId(type);
        byte[] prepare = {0};
        byte[] teleport = teleportArgs(to);
        chr.write(ActorPacket.userActorRpc(chr.getId(), id, Kanna.RPC_BROADCAST_PREPARE_TELEPORT, prepare));
        chr.write(ActorPacket.userActorRpc(chr.getId(), id, RPC_CLIENT_TELEPORT_TO, teleport));
        chr.write(ActorPacket.userActorRpc(chr.getId(), id, RPC_CLIENT_ATTACK_LEAP, leapArgs(skillId, from, to)));
        field.broadcastPacket(ActorPacket.userActorRpc(chr.getId(), id, Kanna.RPC_BROADCAST_PREPARE_TELEPORT,
                prepare), chr);
        field.broadcastPacket(ActorPacket.userActorRpc(chr.getId(), id, RPC_CLIENT_TELEPORT_TO, teleport), chr);
        setHidden(type, true);
    }

    static byte[] leapArgs(int skillId, Position from, Position to) {
        OutPacket args = new OutPacket();
        args.encodeInt(skillId);
        args.encodeInt(Float.floatToIntBits(from.getX()));
        args.encodeInt(Float.floatToIntBits(from.getY()));
        args.encodeInt(Float.floatToIntBits(to.getX()));
        args.encodeInt(Float.floatToIntBits(to.getY()));
        return args.getData();
    }

    static byte[] teleportArgs(Position pos) {
        return teleportArgs(pos.getX(), pos.getY());
    }

    static byte[] teleportArgs(float x, float y) {
        OutPacket args = new OutPacket();
        args.encodeInt(Float.floatToIntBits(x));
        args.encodeInt(Float.floatToIntBits(y));
        return args.getData();
    }

    /** A new or re-entered actor is put next to its summoner, as a prepared teleport; everyone in the map is told. */
    void place(int type, Position pos) {
        Field field = chr.getField();
        if (pos == null || field == null || chr.getClient() == null || !kanna.actorsLive()) {
            return;
        }
        lastSpot.put(type, pos);
        int id = kanna.actorId(type);
        byte[] prepare = {0};
        byte[] teleport = teleportArgs(pos);
        chr.write(ActorPacket.userActorRpc(chr.getId(), id, Kanna.RPC_BROADCAST_PREPARE_TELEPORT, prepare));
        chr.write(ActorPacket.userActorRpc(chr.getId(), id, RPC_CLIENT_TELEPORT_TO, teleport));
        field.broadcastPacket(ActorPacket.userActorRpc(chr.getId(), id, Kanna.RPC_BROADCAST_PREPARE_TELEPORT,
                prepare), chr);
        field.broadcastPacket(ActorPacket.userActorRpc(chr.getId(), id, RPC_CLIENT_TELEPORT_TO, teleport), chr);
    }

    /** The owner's AI asked to be next to its summoner: one teleport, no prepare. */
    Position teleportTo(int type, Position pos) {
        return pos == null ? null : teleportTo(type, pos.getX(), pos.getY());
    }

    /** Haku's teleport calls are answered with its follow spot, as GMS does. */
    Position teleportToFollowSpot(int type) {
        float[] spot = followSpot();
        return spot == null ? null : teleportTo(type, spot[0], spot[1]);
    }

    private Position teleportTo(int type, float x, float y) {
        Field field = chr.getField();
        if (field == null || chr.getClient() == null || !kanna.actorsLive()) {
            return null;
        }
        Position pos = new Position(Math.round(x), Math.round(y));
        lastSpot.put(type, pos);
        int id = kanna.actorId(type);
        byte[] teleport = teleportArgs(x, y);
        chr.write(ActorPacket.userActorRpc(chr.getId(), id, RPC_CLIENT_TELEPORT_TO, teleport));
        field.broadcastPacket(ActorPacket.userActorRpc(chr.getId(), id, RPC_CLIENT_TELEPORT_TO, teleport), chr);
        return pos;
    }

    /**
     * GMS's follow spot: 50 px behind the way the summoner faces along the floor it stands on, kept on footholds of
     * that slope (5 px inside the last one); the summoner's own height while it is in the air.
     */
    private float[] followSpot() {
        Position pos = chr.getPosition();
        Field field = chr.getField();
        if (pos == null || field == null) {
            return null;
        }
        int x = pos.getX() + (chr.isLeft() ? FOLLOW_BEHIND : -FOLLOW_BEHIND);
        double[] spot = field.spotAlong(chr.getFoothold(), x);
        return spot == null ? new float[]{x, pos.getY()} : new float[]{(float) spot[0], onTheFloor(spot[1])};
    }

    /**
     * The float nearest to the floor's height, or the one just above it when the nearest lies below the line: the
     * client drops a Haku put below its foothold to the floor underneath, out of its range, and Haku then asks for
     * the same teleport again and again (GMS does this on such slopes).
     */
    static float onTheFloor(double floorY) {
        float y = (float) floorY;
        return y > floorY ? Math.nextDown(y) : y;
    }

    /** An [Order] or [Spirit] skill sends its Shikigami into the attack: the order animation, then the attack skill. */
    void onOrder(int skillId) {
        Order order = ORDERS.get(skillId);
        if (order == null) {
            logUnhandledOrder(skillId);
            return;
        }
        if (!kanna.isActorUp(order.shikigami())) {
            return;
        }
        int id = kanna.actorId(order.shikigami());
        OutPacket action = new OutPacket();
        action.encodeByte(PLAY_ACTION_KIND);
        action.encodeShort(ORDER_ACTION.length());
        for (char c : ORDER_ACTION.toCharArray()) {
            action.encodeShort(c);
        }
        for (float time : PLAY_ACTION_TIMES) {
            action.encodeInt(Float.floatToIntBits(time));
        }
        chr.write(ActorPacket.userActorRpc(chr.getId(), id, RPC_BROADCAST_PLAY_ACTION, action.getData()));
        OutPacket attack = new OutPacket();
        attack.encodeInt(order.attackSkill());
        attack.encodeByte(BEGIN_ATTACK_ACTIVE);
        attack.encodeByte(chr.isLeft());
        attack.encodeArr(new byte[BEGIN_ATTACK_PADDING]);
        attack.encodeInt(0);
        chr.write(ActorPacket.userActorRpc(chr.getId(), id, RPC_CLIENT_BEGIN_ATTACK, attack.getData()));
        if (!order.stamps()) {
            return;
        }
        double now = clock.getAsDouble();
        sendUpdates(t -> body -> encodeLastAttack(body, now));
    }

    private void logUnhandledOrder(int skillId) {
        SkillStringInfo name = StringData.getSkillStringById(skillId);
        if (name != null && name.getName() != null && name.getName().contains(ORDER_NAME_MARK)
                && loggedUnhandledOrders.add(skillId)) {
            log.warn("[Kanna] [Order] skill {} has no entry in the order table: no Shikigami command is sent", skillId);
        }
    }

    void ensureTargeting() {
        if (targeting == null) {
            targeting = EventManager.addFixedRateEvent(this::retarget, TARGET_INTERVAL_MS, TARGET_INTERVAL_MS);
        }
    }

    /** The Haku form that is out is put behind its summoner once a second, as GMS does; none while Haku is away. */
    void ensureFollowing() {
        if (following == null) {
            following = EventManager.addFixedRateEvent(this::followTick, FOLLOW_INTERVAL_MS, FOLLOW_INTERVAL_MS);
        }
    }

    private void followTick() {
        if (chr.getField() == null || chr.getClient() == null) {
            return;
        }
        if (follow()) {
            EventManager.addEvent(this::followStand, FOLLOW_STAND_DELAY_MS);
        }
    }

    /** The prepare (74) and the teleport (68) go out together: the client's Haku AI waits while a prepare is open. */
    boolean follow() {
        int form = kanna.hakuForm();
        if (form == Kanna.HAKU_AWAY || chr.getPosition() == null || !kanna.actorsLive()) {
            return false;
        }
        followPrepare(form);
        return teleportToFollowSpot(form) != null;
    }

    private void followPrepare(int type) {
        Field field = chr.getField();
        if (field == null || chr.getClient() == null || !kanna.actorsLive()) {
            return;
        }
        OutPacket prepare = ActorPacket.userActorRpc(chr.getId(), kanna.actorId(type),
                Kanna.RPC_BROADCAST_PREPARE_TELEPORT, new byte[]{0});
        chr.write(prepare);
        field.broadcastPacket(prepare, chr);
    }

    void followStand() {
        int form = kanna.hakuForm();
        if (form == Kanna.HAKU_AWAY) {
            return;
        }
        double now = clock.getAsDouble();
        sendUpdate(form, body -> encodeStandStarted(body, (float) now));
    }

    /** The owner attacked or cast: every Shikigami's last attack time moves up, at most once a second. */
    void onOwnerAttack() {
        long now = System.currentTimeMillis();
        if (now - lastOwnerStamp < OWNER_STAMP_INTERVAL_MS) {
            return;
        }
        lastOwnerStamp = now;
        double stamp = clock.getAsDouble();
        sendUpdates(t -> body -> encodeLastAttack(body, stamp));
    }

    private boolean anySummoned() {
        for (int type : SUMMONED) {
            if (kanna.isActorUp(type)) {
                return true;
            }
        }
        return false;
    }

    /** Each summoned Shikigami gets the nearest living mob in reach as its target; a change is sent to everyone. */
    private void retarget() {
        Field field = chr.getField();
        if (!anySummoned()) {
            stopTargeting();
            target.clear();
            targetPos.clear();
            stampOnShow.clear();
            return;
        }
        SkillInfo range = SkillData.getSkillInfoById(TARGET_RANGE_SKILL);
        if (field == null || chr.getClient() == null || chr.getPosition() == null) {
            return;
        }
        if (range == null || range.getFirstRect() == null) {
            if (!loggedNoRange) {
                loggedNoRange = true;
                log.warn("[Kanna] no attack box for skill {}: Shikigami get no targets", TARGET_RANGE_SKILL);
            }
            return;
        }
        Rect box = chr.getRectAround(range.getFirstRect());
        Mob nearest = nearestTarget(field.getMobsInRect(box), chr.getPosition(),
                ServerSettings.getBoolean(ELITE_TARGETS, false));
        int mobId = nearest == null ? 0 : nearest.getObjectId();
        for (int type : SUMMONED) {
            if (!kanna.isActorUp(type)) {
                target.remove(type);
                targetPos.remove(type);
                continue;
            }
            if (nearest != null) {
                targetPos.put(type, nearest.getPosition());
            }
            if (target.getOrDefault(type, 0) != mobId) {
                sendTarget(type, mobId);
            }
        }
    }

    void sendTarget(int type, int mobId) {
        trackTarget(type, mobId);
        sendUpdate(type, body -> {
            body.encodeShort(SLOT_TARGET_MOB);
            body.encodeInt(mobId);
        });
    }

    void trackTarget(int type, int mobId) {
        target.put(type, mobId);
    }

    /**
     * The nearest living mob the map's clients were already sent. GMS targets elites too; ours are left out unless
     * test.kannaEliteTargets is on (custom-overrides.md).
     */
    static Mob nearestTarget(Iterable<Mob> mobs, Position from, boolean elites) {
        Mob nearest = null;
        for (Mob mob : mobs) {
            if (mob.isAlive() && mob.isShownToField() && (elites || mob.getEliteType() == 0)
                    && (nearest == null || distance(mob, from) < distance(nearest, from))) {
                nearest = mob;
            }
        }
        return nearest;
    }

    private static int distance(Mob mob, Position from) {
        return Math.abs(mob.getPosition().getX() - from.getX());
    }

    void setHidden(int type, boolean hidden) {
        sendUpdate(type, body -> {
            body.encodeShort(SLOT_HIDDEN);
            body.encodeByte(hidden);
        });
    }

    private void sendUpdate(int type, Consumer<OutPacket> properties) {
        sendUpdates(t -> t == type ? properties : null);
    }

    /** One update with the properties {@code properties} gives each Shikigami; GMS lists all five, the others empty. */
    private void sendUpdates(IntFunction<Consumer<OutPacket>> properties) {
        Field field = chr.getField();
        if (field == null || chr.getClient() == null || !kanna.actorsLive()) {
            return;
        }
        OutPacket body = new OutPacket();
        for (int type = 0; type < Kanna.SHIKIGAMI_HASH.length; type++) {
            Consumer<OutPacket> props = properties.apply(type);
            ActorPacket.beginObject(body, kanna.actorId(type), Kanna.SHIKIGAMI_HASH[type]);
            if (props != null) {
                props.accept(body);
            }
            ActorPacket.endObject(body);
        }
        byte[] data = body.getData();
        chr.write(kanna.actorUpdate(data, kanna.shikigamiIds()));
        field.broadcastPacket(kanna.actorUpdate(data, kanna.shikigamiIds()), chr);
    }

    /** A Shikigami's summon ended or restarts; the actor and its move counter stay, as in GMS. */
    void forget(int type) {
        target.remove(type);
        targetPos.remove(type);
        stampOnShow.remove(type);
    }

    /** The actors are new (map change) or gone: move counters, targets and teleports start over. */
    void forgetAll() {
        lastMove.clear();
        lastSpot.clear();
        target.clear();
        targetPos.clear();
        stampOnShow.clear();
    }

    private void stopTargeting() {
        if (targeting != null) {
            targeting.cancel(false);
            targeting = null;
        }
    }

    void stop() {
        stopTargeting();
        if (following != null) {
            following.cancel(false);
            following = null;
        }
        lastOwnerStamp = 0;
        forgetAll();
    }
}
