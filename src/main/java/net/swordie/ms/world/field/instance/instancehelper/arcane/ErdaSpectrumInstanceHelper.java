package net.swordie.ms.world.field.instance.instancehelper.arcane;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.info.AttackInfo;
import net.swordie.ms.client.character.skills.info.MobAttackInfo;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.field.ErdaSpectrumFieldPacket;
import net.swordie.ms.connection.packet.field.ErdaSpectrumFieldPacket.CollectorColour;
import net.swordie.ms.connection.packet.field.ErdaSpectrumFieldPacket.ErdaSpectrumState;
import net.swordie.ms.connection.packet.field.ErdaSpectrumFieldPacket.Phase1Gauge;
import net.swordie.ms.connection.packet.field.ErdaSpectrumFieldPacket.Phase2Gauge;
import net.swordie.ms.handlers.executors.EventManager;
import net.swordie.ms.life.Life;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.util.Position;
import net.swordie.ms.util.Util;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.instance.Instance;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Erda Spectrum (Vanishing Journey, Nina 3003145). The server owns every number the field UI shows and sends it as an
 * absolute snapshot: the v271 client resets its field state to 0 and its gauge to 0 on entry (0x143192fb0) and only
 * lets the harvest key send In 1638 with state 2 and a gauge charge of at least 1 (0x143194d90 / 0x143194370).
 * <ul>
 * <li>Land of Oblivion (450001400, field type 220, 10 min): every Erda monster defeated adds 1 charge. The harvest key
 * in the erdaCollector area (In 1638) turns the collector on (state 3); it burns 1 charge a second. Hitting it brings
 * out Erda Clusters of the collector's colour; while it is on the harvest key casts 80002683, which pushes them. The
 * client reports clusters inside the left / right gate (In 1640); a cluster in the gate of its colour scores 1,
 * purple 2. 10 points end the phase.</li>
 * <li>Land of Tranquility (450001500, field type 222, 150 s): two Arma Jr. walk out of the caves toward the centre.
 * Arma's Followers charge the Erda Condenser; its held laser (In 1639, keydown skill 80002685, 1 charge a second)
 * knocks an Arma Jr. back. One pushed back into its cave counts as a defeat; 5 clear the run, one reaching the centre
 * ends it.</li>
 * </ul>
 * The reward waits at Nina in 450001550 (record 34170 clear=1).
 */
public class ErdaSpectrumInstanceHelper extends ArcaneInstanceHelper {
    private static final Logger log = LogManager.getLogger(ErdaSpectrumInstanceHelper.class);
    public static final int FIELD = 450001400;
    public static final int FIELD_2 = 450001500;
    public static final int EXIT = 450001550;
    public static final int WEEKLY_QR = 34170;
    public static final int PHASE_1_SECONDS = 600;
    public static final int PHASE_2_SECONDS = 150;
    /** extinctMO/stageInfo/areaPoint (both maps): the charge an erdaGain gives a user standing in it when it ends */
    static final int AREA_POINT = 10;
    /** 450001400 extinctMO/hockeyPuck/maxPoint (v265 data) */
    public static final int GOAL_POINTS = 10;
    /** 450001500 extinctMO/stageInfo/maxDefeatCount (v265 data) */
    public static final int GOAL_PUSHES = 5;
    /** extinctMO/stageInfo/killPoint (v265 data) */
    static final int KILL_POINT = 1;
    /** hockeyPuck/point and hockeyPuck/specialPoint (v265 data) */
    static final int POINT = 1, SPECIAL_POINT = 2;
    /** 450001500 extinctMO/stageInfo/erdaCon: the least charge the client fires the laser with (0x143196280) */
    static final int ERDA_CON = 1;
    /** the client gauge clamps the charge to 0..9999 (0x1407fa3b0) */
    static final int MAX_CHARGE = 9999;
    /** In 1640 side: the left gate rect (+0x888) reports 1, the right one (+0x898) 0 (0x143195540) */
    public static final int SIDE_LEFT = 1, SIDE_RIGHT = 0;

    static final int COLLECTOR = 8641018;
    static final int RED_CLUSTER = 8641019;
    static final int BLUE_CLUSTER = 8641020;
    static final int PURPLE_CLUSTER = 8641021;
    /** the Erda monsters 450001400 spawns (its mob gens are 8641022-8641025) */
    static final int FIRST_ERDA_MOB = 8641022, LAST_ERDA_MOB = 8641025;
    static final int FOLLOWER = 8641029;
    /**
     * Arma Jr. per cave (450001500 mobGenPos left (-800, ...) / right (600, ...)). Both have noFlip; 8641030 (movePerHit
     * way 0) faces left, out of the right cave, 8641031 (way 1) faces right, out of the left one.
     */
    static final int ARMA_JR_LEFT = 8641031, ARMA_JR = 8641030;
    private static final int[] ARMA_OF_CAVE = {ARMA_JR_LEFT, ARMA_JR};
    /** Arma Jr.'s only selected skill, the condenser laser (keydown attack) */
    public static final int LASER_SKILL = 80002685;
    /** 450001400 extinctMO summonMob 8641018 (483, 40), on the y 47 floor */
    private static final int COLLECTOR_X = 483, GROUND_1 = 47;
    /** extinctMO/erdaCollector pos (416, 40), lt (0, 0), rb (120, 230) (v265 data), with lag slack */
    private static final int HARVEST_LEFT = 416, HARVEST_RIGHT = 536, HARVEST_SLACK = 100;
    private static final int CENTER_X = -88, GROUND_2 = 177;
    /** 450001500 extinctMO/erdaCollector pos (-138, -250), rb (120, 500) (v265 data) */
    private static final int HARVEST_LEFT_2 = -138, HARVEST_RIGHT_2 = -18;
    /** mobGenPos left (-800, ...) / right (600, ...) */
    private static final int[] CAVES_X = {-800, 600};
    /** mobGenPos *Top (y -160) on the y -149 floor, *Bottom (y 168) on the y 177 floor */
    private static final int[] CAVE_FLOORS = {-149, GROUND_2};
    private static final int CENTER_REACH = 60;
    /** how far an Arma Jr. has to have come out before going back in counts as a push */
    private static final int PUSH_MIN_ADVANCE = 30;
    /** how close to its cave a pushed Arma Jr. has to get */
    private static final int PUSH_HOME = 30;
    /** a laser hit this recent makes a return to the cave a push */
    private static final int PUSH_HIT_WINDOW_MS = 2000;
    private static final int CLUSTER_EVERY_MS = 1200;
    /** a cluster comes out this far plus up to the spread from the collector, either side */
    private static final int CLUSTER_MIN_OFFSET = 60, CLUSTER_SPREAD = 120;
    private static final int TICK_MS = 500;
    /** the second sync, once the client has the field loaded */
    private static final int SYNC_DELAY_MS = 1500;
    /** phase 1's end to the warp, and a pushed Arma Jr. to the next one */
    private static final int NEXT_DELAY_MS = 3000;
    private static final int WARP_OUT_MS = 4000;
    private static final int DRAIN_EVERY_MS = 1000;
    /** 450001400 extinctMO/hockeyPuck/puckTime: how long the collector stays red / blue and purple (v265 data) */
    static final int PUCK_TIME_MS = 5000, SPECIAL_PUCK_TIME_MS = 2500;
    /**
     * The colours after the first drain tick, in GMS's order (it starts red, the gauge's 0, for one tick, then
     * purple, blue, purple, red, ...).
     */
    static final CollectorColour[] COLOUR_CYCLE = {CollectorColour.Purple, CollectorColour.Blue, CollectorColour.Purple,
            CollectorColour.Red};
    /** GMS makes one gimmick every 10 to 11 s, both phases: an erdaLoss while the collector is on, else an erdaGain */
    static final int GIMMICK_EVERY_MS = 10_000;
    /** GMS's FIELD_GIMMICK_CREATE values: duration, then the rect around (x, y) */
    static final int LOSS_MS = 3000, LOSS_LEFT = -120, LOSS_TOP = -154, LOSS_RIGHT = 120, LOSS_BOTTOM = 5;
    static final int GAIN_MS = 2500, GAIN_LEFT = -120, GAIN_TOP = -128, GAIN_RIGHT = 120, GAIN_BOTTOM = 5;
    /** where GMS puts them: 450001400 x -282 + 300 k on the y 47 floor, 450001500 x -674 + 90 k on either floor */
    static final int GIMMICK_X_1 = -282, GIMMICK_STEP_1 = 300, GIMMICK_SPOTS_1 = 5;
    static final int GIMMICK_X_2 = -674, GIMMICK_STEP_2 = 90, GIMMICK_SPOTS_2 = 12;

    private int phase = 1;
    private int charge;
    private int points;
    /** false = red gate left / blue right, true = blue left / red right (GMS has both) */
    private final boolean gateSwap;
    private CollectorColour colour = CollectorColour.Red;
    private int cycleIndex = -1;
    private boolean collectorOn;
    private long nextDrain;
    private long nextColour;
    private Mob collector;
    private long lastCluster;
    /** the clusters out while the collector is on */
    private final Set<Integer> clusters = new HashSet<>();
    private int nextGimmickId = 1;
    private long nextGimmick;
    private int pushes;
    private boolean done;
    /** when the condenser laser was last charged for (0 = not held) */
    private long laserSince;
    /** Arma Jr. object id -> cave index */
    private final Map<Integer, Integer> armas = new HashMap<>();
    /** Arma Jr. object id -> farthest it has come out of its cave */
    private final Map<Integer, Integer> armaAdvance = new HashMap<>();
    /** Arma Jr. object id -> last laser hit */
    private final Map<Integer, Long> armaLaserHit = new HashMap<>();

    public ErdaSpectrumInstanceHelper() {
        this(Util.getRandom(1) == 1);
    }

    ErdaSpectrumInstanceHelper(boolean gateSwap) {
        this.gateSwap = gateSwap;
    }

    public static boolean isField(int fieldId) {
        return fieldId == FIELD;
    }

    @Override
    public boolean usesField(int fieldId) {
        return fieldId == FIELD || fieldId == FIELD_2;
    }

    @Override
    public void setup(Instance instance) {
        super.setup(instance);
        synchronized (this) {
            nextGimmick = System.currentTimeMillis() + GIMMICK_EVERY_MS;
        }
        addTimer(EventManager.addFixedRateEvent(this::tick, TICK_MS, TICK_MS));
        // the characters were warped in before setup; sync again once their client has the field loaded
        addTimer(EventManager.addEvent(this::syncAll, SYNC_DELAY_MS));
    }

    /** The field's own UI timer (ERDA_SPECTRUM_VALUES) is the only one GMS shows. */
    @Override
    public boolean showsClock() {
        return false;
    }

    /** The field UI's exit button (SPECIAL_GAME_EXIT with field type 220 / 222): out to Nina, no clear. */
    @Override
    public boolean leave(Char chr) {
        Instance instance = getInstance();
        if (instance == null) {
            return false;
        }
        synchronized (this) {
            if (instance.getChars().size() <= 1) {
                done = true;
                laserSince = 0;
            }
        }
        instance.removeChar(chr, EXIT, 0, true, false);
        return true;
    }

    @Override
    protected void startStage(int stageNumber) {
        // the phases are driven by the requests and tick()
    }

    private List<Char> chars() {
        Instance instance = getInstance();
        return instance == null ? List.of() : new ArrayList<>(instance.getChars());
    }

    // ------------------------------------------------------------------------------------------------- client sync

    /** Every field entry (first entry, revive, reconnect, the phase 2 warp) starts the client at state 0, charge 0. */
    @Override
    public synchronized void onWarp(Char chr, Field oldField, Field newField) {
        if (newField == null || !usesField(newField.getId()) || done) {
            return;
        }
        laserSince = 0;
        sync(chr);
    }

    synchronized void syncAll() {
        if (done) {
            return;
        }
        for (Char chr : chars()) {
            sync(chr);
        }
    }

    /** The whole field UI for one character, in GMS's order: gauge, then state and timer (222: timer, then state). */
    private void sync(Char chr) {
        Field field = chr.getField();
        if (field == null || field.getId() != (phase == 1 ? FIELD : FIELD_2)) {
            return; // the phase 2 warp syncs on arrival
        }
        Instance instance = getInstance();
        long left = instance == null ? 0 : instance.getRemainingTime();
        int fullMs = (phase == 1 ? PHASE_1_SECONDS : PHASE_2_SECONDS) * 1000;
        int timeMs = left > 0 && left <= fullMs ? (int) left : fullMs;
        chr.write(gaugePacket());
        if (phase == 1) {
            chr.write(ErdaSpectrumFieldPacket.state(state()));
            chr.write(ErdaSpectrumFieldPacket.values(timeMs, GOAL_POINTS));
        } else {
            chr.write(ErdaSpectrumFieldPacket.values(timeMs, -1));
            chr.write(ErdaSpectrumFieldPacket.state(state()));
        }
    }

    ErdaSpectrumState state() {
        if (phase == 1 && collectorOn) {
            return ErdaSpectrumState.CollectorOn;
        }
        return ErdaSpectrumState.Running;
    }

    private OutPacket gaugePacket() {
        if (phase == 1) {
            CollectorColour left = gateSwap ? CollectorColour.Blue : CollectorColour.Red;
            CollectorColour right = gateSwap ? CollectorColour.Red : CollectorColour.Blue;
            return ErdaSpectrumFieldPacket.gauge(collectorOn ? new Phase1Gauge(charge, left, right, points, colour)
                    : new Phase1Gauge(charge, null, null, points, colour));
        }
        return ErdaSpectrumFieldPacket.gauge(new Phase2Gauge(charge, pushes, GOAL_PUSHES));
    }

    private void sendGauge() {
        for (Char chr : chars()) {
            if (chr.getField() != null && chr.getField().getId() == (phase == 1 ? FIELD : FIELD_2)) {
                chr.write(gaugePacket());
            }
        }
    }

    private void sendState(ErdaSpectrumState state) {
        for (Char chr : chars()) {
            chr.write(ErdaSpectrumFieldPacket.state(state));
        }
    }

    private void tell(String msg) {
        for (Char chr : chars()) {
            chr.getScriptManager().progressMessageFont(3, 20, 0, 0, msg);
        }
    }

    private static boolean alive(Field field, Mob mob) {
        return mob != null && field.getLifeByObjectID(mob.getObjectId()) != null;
    }

    // ------------------------------------------------------------------------------------------------- phase 1

    synchronized int getCharge() {
        return charge;
    }

    synchronized int getPoints() {
        return points;
    }

    synchronized int getPhase() {
        return phase;
    }

    synchronized int getPushes() {
        return pushes;
    }

    synchronized boolean isCollectorOn() {
        return collectorOn;
    }

    boolean isGateSwap() {
        return gateSwap;
    }

    synchronized CollectorColour colour() {
        return colour;
    }

    static boolean isErdaMob(int templateId) {
        return templateId >= FIRST_ERDA_MOB && templateId <= LAST_ERDA_MOB;
    }

    @Override
    public synchronized void onMobDeath(Field field, Mob mob) {
        if (done) {
            return;
        }
        int t = mob.getTemplateId();
        if ((phase == 1 && field.getId() == FIELD && isErdaMob(t)) || (phase == 2 && field.getId() == FIELD_2 && t == FOLLOWER)) {
            charge = Math.min(MAX_CHARGE, charge + KILL_POINT);
            sendGauge();
        }
    }

    /** In 1638: the harvest key in the erdaCollector area. */
    public synchronized boolean activateCollector(Char chr) {
        Field field = chr.getField();
        if (done || phase != 1 || field == null || field.getId() != FIELD || collectorOn || charge <= 0
                || !inHarvestArea(chr.getPosition())) {
            // the client only asks with state 2 and charge >= 1: put it back in step with us
            sync(chr);
            return false;
        }
        long now = System.currentTimeMillis();
        collectorOn = true;
        nextDrain = now + DRAIN_EVERY_MS;
        colour = CollectorColour.Red;
        cycleIndex = -1;
        nextColour = nextDrain;
        lastCluster = 0;
        // the activation (80002682) is client side only: the Erda monsters leave at once while the collector runs
        // (leave type 3: the client fades them in 30 ms, 0x143fabfc8, not over their death animation)
        field.setRespawn(false);
        for (Mob mob : new ArrayList<>(field.getMobs())) {
            if (isErdaMob(mob.getTemplateId())) {
                field.removeMobAtOnce(mob);
            }
        }
        if (!alive(field, collector)) {
            collector = field.spawnMob(COLLECTOR, COLLECTOR_X, GROUND_1, false, 0);
        }
        sendGauge();
        sendState(ErdaSpectrumState.CollectorOn);
        tell("The Erda Collector has been activated. Attack the collector to extract Erda of the collector's color.");
        return true;
    }

    private static boolean inHarvestArea(Position pos) {
        return pos != null && pos.getX() >= HARVEST_LEFT - HARVEST_SLACK && pos.getX() <= HARVEST_RIGHT + HARVEST_SLACK;
    }

    @Override
    public void onMobDamaged(Mob mob, Char dealer, long damage) {
        Field field = mob.getField();
        synchronized (this) {
            if (done || phase != 1 || !collectorOn || collector == null || mob.getObjectId() != collector.getObjectId()
                    || field == null) {
                return;
            }
            long now = System.currentTimeMillis();
            if (now - lastCluster < CLUSTER_EVERY_MS) {
                return;
            }
            lastCluster = now;
            int x = COLLECTOR_X + (Util.getRandom(1) == 0 ? -1 : 1) * (CLUSTER_MIN_OFFSET + Util.getRandom(CLUSTER_SPREAD));
            Mob cluster = field.spawnMob(clusterOf(colour()), x, GROUND_1, false, 0);
            if (cluster != null) {
                clusters.add(cluster.getObjectId());
            }
        }
    }

    static int clusterOf(CollectorColour colour) {
        return switch (colour) {
            case Red -> RED_CLUSTER;
            case Blue -> BLUE_CLUSTER;
            case Purple -> PURPLE_CLUSTER;
        };
    }

    /**
     * Points a cluster scores in a gate: red and blue only in the gate the client draws in their colour
     * (0x143194560: gate swap 0 = red left, blue right), purple (no gate of its own) in either.
     *
     * @return the points, 0 for the wrong gate
     */
    static int pointsFor(int templateId, int side, boolean gateSwap) {
        boolean left = side == SIDE_LEFT;
        return switch (templateId) {
            case RED_CLUSTER -> left != gateSwap ? POINT : 0;
            case BLUE_CLUSTER -> left == gateSwap ? POINT : 0;
            case PURPLE_CLUSTER -> SPECIAL_POINT;
            default -> 0;
        };
    }

    /** In 1640: the mobs the client found inside a gate (it reports every mob there, every frame, while state is 3). */
    public synchronized void clustersInGate(Char chr, int side, int[] objectIds) {
        Field field = chr.getField();
        if (done || phase != 1 || !collectorOn || field == null || field.getId() != FIELD
                || (side != SIDE_LEFT && side != SIDE_RIGHT)) {
            return;
        }
        boolean scored = false;
        for (int objectId : objectIds) {
            if (!clusters.contains(objectId)) {
                continue; // an Erda monster or the collector in the rect, or a cluster already counted
            }
            Life life = field.getLifeByObjectID(objectId);
            if (!(life instanceof Mob cluster)) {
                clusters.remove(objectId);
                continue;
            }
            // the client's word for where it is: a cluster knocked across the collector into the far gate still has
            // the position it came out at here, and was turned away every frame (it stayed in the gate)
            clusters.remove(objectId);
            field.removeLife(objectId, true);
            int gained = pointsFor(cluster.getTemplateId(), side, gateSwap);
            if (gained > 0) {
                points = Math.min(GOAL_POINTS, points + gained);
                scored = true;
            }
        }
        if (!scored) {
            return;
        }
        sendGauge();
        if (points >= GOAL_POINTS) {
            endPhase1(field);
        }
    }

    // ------------------------------------------------------------------------------------------------- gimmicks

    /**
     * One erdaLoss (the collector is on) or erdaGain at one of GMS's spots in the current phase's field. A user in an
     * erdaLoss when it ends reports it (FIELD_GIMMICK_HIT); GMS changes nothing visible for it, so neither do we.
     */
    private void gimmick(Field field) {
        int id = nextGimmickId++;
        int x, y;
        if (phase == 1) {
            x = GIMMICK_X_1 + GIMMICK_STEP_1 * Util.getRandom(GIMMICK_SPOTS_1 - 1);
            y = GROUND_1;
        } else {
            x = GIMMICK_X_2 + GIMMICK_STEP_2 * Util.getRandom(GIMMICK_SPOTS_2 - 1);
            y = CAVE_FLOORS[Util.getRandom(CAVE_FLOORS.length - 1)];
        }
        if (phase == 1 && collectorOn) {
            field.broadcastPacket(ErdaSpectrumFieldPacket.erdaGimmick(ErdaSpectrumFieldPacket.GIMMICK_ERDA_LOSS, id,
                    LOSS_MS, LOSS_LEFT, LOSS_TOP, LOSS_RIGHT, LOSS_BOTTOM, x, y));
            return;
        }
        field.broadcastPacket(ErdaSpectrumFieldPacket.erdaGimmick(ErdaSpectrumFieldPacket.GIMMICK_ERDA_GAIN, id,
                GAIN_MS, GAIN_LEFT, GAIN_TOP, GAIN_RIGHT, GAIN_BOTTOM, x, y));
        int gainPhase = phase;
        addTimer(EventManager.addEvent(() -> gainEnded(field, gainPhase, x, y), GAIN_MS));
    }

    /** An erdaGain is over: every user standing in it adds areaPoint charge. */
    synchronized void gainEnded(Field field, int gainPhase, int x, int y) {
        if (done || phase != gainPhase) {
            return;
        }
        int gained = 0;
        for (Char chr : chars()) {
            if (chr.getField() == field && inGain(chr.getPosition(), x, y)) {
                gained += AREA_POINT;
            }
        }
        if (gained > 0) {
            charge = Math.min(MAX_CHARGE, charge + gained);
            sendGauge();
        }
    }

    static boolean inGain(Position pos, int x, int y) {
        return pos != null && pos.getX() >= x + GAIN_LEFT && pos.getX() <= x + GAIN_RIGHT
                && pos.getY() >= y + GAIN_TOP && pos.getY() <= y + GAIN_BOTTOM;
    }

    private void collectorOff(Field field) {
        collectorOn = false;
        colour = CollectorColour.Red;
        if (field != null) {
            field.setRespawn(true);
            if (alive(field, collector)) {
                field.removeLife(collector.getObjectId(), true);
            }
            // the client reports gates only in state 3: clusters left over can't score any more
            for (int id : clusters) {
                if (field.getLifeByObjectID(id) != null) {
                    field.removeLife(id, true);
                }
            }
        }
        clusters.clear();
        collector = null;
    }

    private void endPhase1(Field field) {
        collectorOff(field);
        phase = 2; // GMS carries the charge into phase 2
        sendState(ErdaSpectrumState.PhaseEnd);
        tell("The Erda must have attracted them. There was a quick ripple of red light, but then nothing...");
        addTimer(EventManager.addEvent(this::startPhase2, NEXT_DELAY_MS));
    }

    // ------------------------------------------------------------------------------------------------- phase 2

    private void startPhase2() {
        Field field;
        synchronized (this) {
            if (done) {
                return;
            }
            pushes = 0;
            laserSince = 0;
            getInstance().setTimeout(PHASE_2_SECONDS);
        }
        for (Char chr : chars()) {
            chr.warp(FIELD_2); // onWarp syncs the new field's UI
        }
        field = getInstance().getField(FIELD_2);
        if (field == null) {
            return;
        }
        synchronized (this) {
            for (int cave = 0; cave < CAVES_X.length; cave++) {
                spawnArma(field, cave);
            }
        }
        addTimer(EventManager.addEvent(this::syncAll, SYNC_DELAY_MS));
        for (Char chr : chars()) {
            chr.getScriptManager().progressMessageFont("Defeat Arma's Followers to charge the Erda Condenser, then hold "
                    + "its laser on an Arma Jr. to push it back into its cave. (0 / " + GOAL_PUSHES + ")");
        }
    }

    private void spawnArma(Field field, int cave) {
        int y = CAVE_FLOORS[Util.getRandom(CAVE_FLOORS.length - 1)];
        Mob arma = field.spawnMob(ARMA_OF_CAVE[cave], CAVES_X[cave], y, false, 0);
        if (arma != null) {
            armas.put(arma.getObjectId(), cave);
            armaAdvance.put(arma.getObjectId(), 0);
        }
    }

    /** In 1639: the condenser laser key pressed (on) or released. */
    public synchronized void laser(Char chr, int charId, boolean on, int skillId) {
        Field field = chr.getField();
        if (done || phase != 2 || field == null || field.getId() != FIELD_2 || charId != chr.getId()
                || skillId != LASER_SKILL) {
            return;
        }
        long now = System.currentTimeMillis();
        if (on) {
            if (charge < ERDA_CON || !inHarvestArea2(chr.getPosition())) {
                laserSince = 0;
                chr.write(gaugePacket()); // a charge below 1 makes the client drop the laser
                return;
            }
            if (laserSince == 0) {
                laserSince = now;
            }
            return;
        }
        if (laserSince != 0) {
            burnLaser(now, true);
            laserSince = 0;
        }
    }

    /** with lag slack */
    private static boolean inHarvestArea2(Position pos) {
        return pos != null && pos.getX() >= HARVEST_LEFT_2 - HARVEST_SLACK
                && pos.getX() <= HARVEST_RIGHT_2 + HARVEST_SLACK;
    }

    synchronized boolean isLaserHeld() {
        return laserSince != 0;
    }

    /**
     * 1 charge per started second of laser.
     *
     * @param release the key was let go: a started second still costs its charge
     */
    private void burnLaser(long now, boolean release) {
        long held = now - laserSince;
        int seconds = (int) (release ? Math.max(1, Math.ceil(held / (double) DRAIN_EVERY_MS)) : held / DRAIN_EVERY_MS);
        if (seconds <= 0) {
            return;
        }
        int used = Math.min(seconds, charge);
        charge -= used;
        laserSince += (long) seconds * DRAIN_EVERY_MS;
        if (charge < ERDA_CON) {
            laserSince = 0;
        }
        sendGauge();
    }

    /** The laser's hits: keydown skill 80002685 is the only one Arma Jr. takes (onlySelectedSkill). */
    @Override
    public synchronized void onAttack(Char chr, AttackInfo attackInfo) {
        if (done || phase != 2 || attackInfo.skillId != LASER_SKILL || laserSince == 0) {
            return;
        }
        long now = System.currentTimeMillis();
        for (MobAttackInfo mai : attackInfo.mobAttackInfo) {
            if (armas.containsKey(mai.mobId)) {
                armaLaserHit.put(mai.mobId, now);
                Field field = chr.getField();
                Life life = field == null ? null : field.getLifeByObjectID(mai.mobId);
                log.debug("Erda Spectrum: laser hit Arma Jr. {} at {} (cave {}, farthest out {})", mai.mobId,
                        life == null ? null : life.getPosition(), armas.get(mai.mobId), armaAdvance.get(mai.mobId));
            }
        }
    }

    synchronized void tick() {
        if (done) {
            return;
        }
        long now = System.currentTimeMillis();
        Instance instance = getInstance();
        if (instance == null) {
            return;
        }
        Field field = instance.getField(phase == 1 ? FIELD : FIELD_2);
        if (field != null && now >= nextGimmick) {
            nextGimmick = now + GIMMICK_EVERY_MS;
            gimmick(field);
        }
        if (phase == 1) {
            tickCollector(field, now);
            return;
        }
        if (field == null) {
            return;
        }
        if (laserSince != 0 && now - laserSince >= DRAIN_EVERY_MS) {
            burnLaser(now, false);
        }
        for (int id : new ArrayList<>(armas.keySet())) {
            Life life = field.getLifeByObjectID(id);
            if (life == null || life.getPosition() == null) {
                continue;
            }
            int x = life.getPosition().getX();
            if (Math.abs(x - CENTER_X) <= CENTER_REACH) {
                fail();
                return;
            }
            int cave = armas.get(id);
            int advance = Math.abs(x - CAVES_X[cave]);
            boolean outward = CAVES_X[cave] < CENTER_X ? x <= CAVES_X[cave] : x >= CAVES_X[cave];
            int best = Math.max(armaAdvance.getOrDefault(id, 0), outward ? 0 : advance);
            armaAdvance.put(id, best);
            boolean home = outward || advance <= PUSH_HOME;
            if (home && best >= PUSH_MIN_ADVANCE && now - armaLaserHit.getOrDefault(id, 0L) <= PUSH_HIT_WINDOW_MS) {
                pushed(field, id, cave);
                if (done) {
                    return;
                }
            }
        }
    }

    void tickCollector(Field field, long now) {
        if (!collectorOn) {
            return;
        }
        boolean changed = false;
        while (collectorOn && now >= nextDrain) {
            nextDrain += DRAIN_EVERY_MS;
            charge = Math.max(0, charge - 1);
            changed = true;
            if (charge == 0) {
                collectorOff(field);
                sendGauge();
                sendState(ErdaSpectrumState.Running);
                tell("The Erda Collector has run out of Erda. Defeat more Erda to charge it again.");
                return;
            }
        }
        if (now >= nextColour) {
            cycleIndex = (cycleIndex + 1) % COLOUR_CYCLE.length;
            colour = COLOUR_CYCLE[cycleIndex];
            nextColour = now + (colour == CollectorColour.Purple ? SPECIAL_PUCK_TIME_MS : PUCK_TIME_MS);
            changed = true;
        }
        if (changed) {
            sendGauge();
        }
    }

    private void pushed(Field field, int armaObjectId, int cave) {
        armas.remove(armaObjectId);
        armaAdvance.remove(armaObjectId);
        armaLaserHit.remove(armaObjectId);
        field.removeLife(armaObjectId, true);
        pushes++;
        sendGauge();
        tell("Arma Jr. is trying to hide behind the cave.");
        if (pushes >= GOAL_PUSHES) {
            clear(field);
            return;
        }
        for (Char chr : chars()) {
            chr.getScriptManager().progressMessageFont("Arma Jr. pushed back: " + pushes + " / " + GOAL_PUSHES);
        }
        addTimer(EventManager.addEvent(() -> {
            synchronized (this) {
                if (!done) {
                    spawnArma(field, cave);
                }
            }
        }, NEXT_DELAY_MS));
    }

    private void fail() {
        done = true;
        laserSince = 0;
        sendState(ErdaSpectrumState.PhaseEnd);
        tell("Arma Jr. reached the Erda Condenser... The investigation failed.");
        warpOut(WARP_OUT_MS);
    }

    private void clear(Field field) {
        done = true;
        laserSince = 0;
        for (int id : new ArrayList<>(armas.keySet())) {
            field.removeLife(id, true);
        }
        armas.clear();
        sendState(ErdaSpectrumState.Cleared);
        for (Char chr : chars()) {
            var sm = chr.getScriptManager();
            recordArcaneClear(chr, WEEKLY_QR);
            sm.setQRValue(WEEKLY_QR, "clear", "1");
            sm.showEffect("Map/Effect.img/killing/clear");
        }
        tell("You protected the Erda! Talk to Nina at the base for your reward.");
        warpOut(WARP_OUT_MS);
    }

    private void warpOut(int delayMs) {
        addTimer(EventManager.addEvent(() -> {
            for (Char chr : chars()) {
                getInstance().removeChar(chr, EXIT, 0, true, false);
            }
        }, delayMs));
    }
}
