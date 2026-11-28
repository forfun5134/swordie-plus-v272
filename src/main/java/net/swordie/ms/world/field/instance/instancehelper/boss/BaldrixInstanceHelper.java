package net.swordie.ms.world.field.instance.instancehelper.boss;

import net.swordie.ms.constants.SkillConstants;
import net.swordie.ms.connection.packet.field.*;
import net.swordie.ms.connection.packet.field.kaling.*;
import net.swordie.ms.world.field.fieldskill.KalingSpiritParade;
import net.swordie.ms.world.field.fieldskill.HundunDarkCloud;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.handlers.PatternHotfixHandler;
import net.swordie.ms.constants.BossConstants;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.util.Position;
import net.swordie.ms.world.field.Field;

import java.util.ArrayList;
import java.util.Arrays;

/**
 * Baldrix (maplestorywiki.net, GMS): Normal, Hard; level 290, 30 minutes, 1-3 players.
 * Phase 1 Baldrix, phase 2 Magic-assimilating Baldrix, phase 3 Godslayer Baldrix, then the Concentrated Magical
 * Essence. Instead of a death count the party shares a Magic Erosion gauge: a death adds 200 (solo), 100 (2) or 70
 * (3) and the fight fails at 1000 (PatternSystem.img bossData/baldrix failGauge). As on GMS the client shows the
 * erosion so far in the pattern field's death count number (BOSS_PATTERN_FIELD_RESULT type 7). Phase 1 runs the
 * Overflowing Magic room gauges (see {@link #roomTick}). Sleipnir's and the Ancient God's rooms, the room penalties at
 * 750 and 1000, the possessed statues, the Magic Mirror, phase 2's three gauges and phase 3's Squeezing Magic aren't
 * run.
 */
public class BaldrixInstanceHelper extends StagedBossHelper {

    private volatile int mode = -1;
    private Stage[] stages;
    // GMS v272: phase 1 never moves itself, the server walks it with move orders; pattern
    // 000 (the strike) lands only by its facing and place
    private final MoveOrderWalk walk = new MoveOrderWalk();
    private static final long WALK_TICK_MS = 250;

    // Phase 1 Overflowing Magic (PatternSystem.img bossData/baldrix/<mode>/0/gauge/1phase, globalPattern/1phase/0): a
    // gauge per room, keyed by the room's field type (Baldrix 411, Sleipnir 412, the Ancient God 413), 0 to 1000
    static final int[] ROOM_IDS = {411, 412, 413};
    /** Ours fights phase 1 in Baldrix's room only. */
    static final int PLAYER_ROOM = 0;
    static final int ROOM_GAUGE_MAX = 1000;
    static final long ROOM_TICK_MS = 1000;
    static final long ROOM_START_MS = 3000;
    private static final int ROOM_RISE = 8;
    private static final int[] ROOM_FALL = {12, 10};
    /** The 2-minute sweep to another room; each gauge adds the erosion of the highest line it reached. */
    static final long SWEEP_MS = 120_000;
    private static final int[][] SWEEP_EROSION = {{1000, 90}, {750, 70}, {500, 50}, {250, 20}};
    /** Phase 1's PatternSystem categories: Baldrix 1041 to the Ancient God's 1053. */
    private static final int PHASE1_CATEGORY_FIRST = 1041;
    private static final int PHASE1_CATEGORY_LAST = 1053;
    private static final int KEY_PER_CATEGORY = 100_000;
    /** SkillData keys: what a hit adds to the room's gauge, and what it adds to the Magic Erosion. */
    private static final String HIT_GAUGE_KEY = "incGauge";
    private static final String HIT_EROSION_KEY = "incFailGauge";
    private final int[] roomGauge = new int[ROOM_IDS.length];
    private boolean roomsOn;
    private boolean roomsStarted;
    private long roomsTickFrom;
    private long nextSweepAt;

    private int mode() {
        if (mode < 0) {
            Object prop = getInstance() == null ? null : getInstance().getProperty(BossConstants.BALDRIX_MODE_KEY);
            int m = prop instanceof Number n ? n.intValue() : -1;
            if (m < 0 && getInstance() != null) {
                m = getInstance().getEnterFieldId() >= BossConstants.BALDRIX_FIELDS[1][0] ? 1 : 0;
            }
            mode = Math.max(0, Math.min(1, m));
        }
        return mode;
    }

    @Override
    protected synchronized Stage[] stages() {
        if (stages == null) {
            int m = mode();
            int[] f = BossConstants.BALDRIX_FIELDS[m];
            int b = BossConstants.BALDRIX_BASE[m];
            long[] hp = BossConstants.BALDRIX_HP[m];
            stages = new Stage[]{
                    new Stage(f[0], b + 1, hp[0], new int[0], 0, 0, 18),
                    new Stage(f[1], b + 14, hp[1], new int[]{b + 15}, 0, -87, -16),
                    new Stage(f[2], b + 21, hp[2], new int[0], 0, 12, -9)};
        }
        return stages;
    }

    /** As on GMS, entering Baldrix's room (phase 1) warns about his strong side. */
    static final String STRONG_SIDE_LINE = "Attacks dealt to Baldrix's strong side deal reduced Final Damage.";
    /** PatternSystem.img bossData/baldrix/common/weatherMsg/10, shown as on GMS about a second after phase 1 starts. */
    static final String MAGIC_RISE_LINE = "Baldrix's magic will slowly increase. If it reaches a certain point, all"
            + " party members will be at risk.";
    static final String MAGIC_RISE_NOTICE = "Soon I will control even here. Try as you might to resist. ";
    static final int BALDRIX_NOTICE_TYPE = 445;
    static final int BALDRIX_NOTICE_MS = 2500;
    static final long MAGIC_RISE_DELAY_MS = 1300;

    @Override
    protected String entryLine(int index) {
        return index == 0 ? STRONG_SIDE_LINE : null;
    }

    /** Phase 1's patterns (Baldrix's, Sleipnir's and the Ancient God's) show their data's chat line and notice. */
    @Override
    public void onPatternStarting(Mob mob, PatternHotfixHandler.PatternInfo pattern) {
        super.onPatternStarting(mob, pattern);
        int category = pattern.id() / KEY_PER_CATEGORY;
        if (category >= PHASE1_CATEGORY_FIRST && category <= PHASE1_CATEGORY_LAST) {
            patternMessage(pattern);
        }
    }

    @Override
    protected boolean walkedByServer(int index) {
        return index == 0;
    }

    @Override
    protected void startMechanics() {
        super.startMechanics();
        every(WALK_TICK_MS, this::walkTick);
        every(ROOM_TICK_MS, () -> roomTick(System.currentTimeMillis()));
    }

    @Override
    protected void onStageStarted(int index) {
        super.onStageStarted(index);
        startRooms(index == 0, System.currentTimeMillis());
        if (index == 0) {
            later(MAGIC_RISE_DELAY_MS, this::magicRiseWarning);
        }
    }

    /** Phase 1's opening warning about the rising magic: the chat line, then Baldrix's notice, as on GMS. */
    void magicRiseWarning() {
        if (stageIndex() == 0 && !isBossDead()) {
            systemNotice(MAGIC_RISE_LINE);
            bossNotice(BALDRIX_NOTICE_TYPE, MAGIC_RISE_NOTICE, BALDRIX_NOTICE_MS);
        }
    }

    /** Phase 1's room gauges start empty (stopped in the other phases); they move from ROOM_START_MS on. */
    synchronized void startRooms(boolean on, long now) {
        roomsOn = on;
        roomsStarted = false;
        Arrays.fill(roomGauge, 0);
        roomsTickFrom = now + ROOM_START_MS;
        nextSweepAt = now + SWEEP_MS;
        if (on) {
            broadcastRooms();
        }
    }

    /**
     * As on GMS, once a second the room with a player loses 12 (Hard 10) and each empty room gains 8, each change
     * shown on its own. Every 2 minutes the party is swept away: each gauge at 250 / 500 / 750 / 1000 or more adds
     * 20 / 50 / 70 / 90 to the Magic Erosion, and the gauges empty and start again ROOM_START_MS later.
     */
    synchronized void roomTick(long now) {
        if (!roomsOn || stageIndex() != 0) {
            return;
        }
        if (now >= nextSweepAt) {
            sweepRooms(now);
            return;
        }
        if (now < roomsTickFrom) {
            return;
        }
        roomsStarted = true;
        for (int i = 0; i < roomGauge.length; i++) {
            int value = i == PLAYER_ROOM ? Math.max(0, roomGauge[i] - ROOM_FALL[mode()])
                    : Math.min(ROOM_GAUGE_MAX, roomGauge[i] + ROOM_RISE);
            setRoomGauge(i, value);
        }
    }

    private void sweepRooms(long now) {
        int erosion = 0;
        for (int i = 0; i < roomGauge.length; i++) {
            erosion += sweepErosion(roomGauge[i]);
            setRoomGauge(i, 0);
        }
        nextSweepAt = now + SWEEP_MS;
        roomsTickFrom = now + ROOM_START_MS;
        addSharedGauge(erosion);
    }

    /** The Magic Erosion a room gauge adds at the sweep. */
    static int sweepErosion(int gauge) {
        for (int[] line : SWEEP_EROSION) {
            if (gauge >= line[0]) {
                return line[1];
            }
        }
        return 0;
    }

    /**
     * The client's report of a phase 1 pattern attack hitting this player (its global pattern key, and the sub attack
     * or -1): as on GMS the attack's SkillData incGauge (a sub attack's own) is added to the gauge of the player's
     * room, and an incFailGauge to the Magic Erosion.
     */
    public synchronized void onPatternAttackHit(Char chr, int patternKey, int sub) {
        int category = patternKey / KEY_PER_CATEGORY;
        if (!roomsOn || stageIndex() != 0 || chr.getField() != getField() || category < PHASE1_CATEGORY_FIRST
                || category > PHASE1_CATEGORY_LAST) {
            return;
        }
        PatternHotfixHandler.PatternInfo pattern = PatternHotfixHandler.pattern(patternKey);
        if (pattern == null) {
            return;
        }
        int rise = sub < 0 ? pattern.skill(HIT_GAUGE_KEY) : pattern.subSkill(sub, HIT_GAUGE_KEY);
        if (rise > 0) {
            setRoomGauge(PLAYER_ROOM, Math.min(ROOM_GAUGE_MAX, roomGauge[PLAYER_ROOM] + rise));
        }
        addSharedGauge(sub < 0 ? pattern.skill(HIT_EROSION_KEY) : 0);
    }

    synchronized int roomGauge(int room) {
        return roomGauge[room];
    }

    private void setRoomGauge(int room, int value) {
        if (roomGauge[room] != value) {
            roomGauge[room] = value;
            broadcastRooms();
        }
    }

    private void broadcastRooms() {
        Field field = getField();
        if (field != null) {
            field.broadcastPacket(roomGaugesPacket());
        }
    }

    private synchronized OutPacket roomGaugesPacket() {
        boolean[] occupied = new boolean[ROOM_IDS.length];
        occupied[PLAYER_ROOM] = true;
        return BossPatternFieldPacket.roomGauges(ROOM_IDS, roomGauge.clone(), occupied, roomsStarted);
    }

    private void walkTick() {
        Field field = getField();
        Stage first = stages()[0];
        if (stageIndex() != 0 || field == null || field.getId() != first.fieldId() || field.getChars().isEmpty()) {
            return;
        }
        for (Mob mob : new ArrayList<>(field.getMobs())) {
            if (mob.getTemplateId() == first.holderId() && !mob.isDead()) {
                walk.tick(field, mob, System.currentTimeMillis());
                return;
            }
        }
    }

    /**
     * Fallback attacks, from PatternSystem.img (fixDamR % max HP, cooltimeMS): Baldrix category 1041 (also used for
     * phase 2, whose own patterns have no data), Godslayer Baldrix 1060; Normal / Hard.
     */
    @Override
    protected FallbackAttack[] fallbackAttacks(int stage, int fighterId) {
        boolean hard = mode() == 1;
        if (stage < 2) {
            return new FallbackAttack[]{new FallbackAttack(20, hard ? 15_000 : 18_000, 1100, 350),
                    new FallbackAttack(30, 10_000, 1200, 300), new FallbackAttack(40, 10_000, 1200, 350),
                    new FallbackAttack(hard ? 80 : 60, 20_000, 3000, 400)};
        }
        return new FallbackAttack[]{new FallbackAttack(hard ? 30 : 25, 10_000, 1400, 300),
                new FallbackAttack(40, 24_000, 1700, 350), new FallbackAttack(30, 12_000, 1600, 300),
                new FallbackAttack(hard ? 35 : 25, 20_000, 1000, 300), new FallbackAttack(hard ? 60 : 50, 35_000, 2000, 500),
                new FallbackAttack(hard ? 80 : 70, 50_000, 2500, 600), new FallbackAttack(hard ? 35 : 25, 20_000, 1200, 300)};
    }

    @Override
    protected int rewardFieldId() {
        return BossConstants.BALDRIX_FIELDS[mode()][3];
    }

    @Override
    protected int chestId() {
        return BossConstants.BALDRIX_BASE[mode()] + 24;
    }

    @Override
    protected Position chestPos() {
        return new Position(-98, 498);
    }

    @Override
    protected int[] fieldSkills() {
        return new int[]{SkillConstants.BIFROST}; // Bifrost
    }

    @Override
    protected int fieldSkillCooldown() {
        return 10000;
    }

    @Override
    protected int fieldSkillSet() {
        return 85;
    }

    @Override
    protected String bossName() {
        return "Baldrix";
    }

    @Override
    protected Gauge gauge() {
        return Gauge.SHARED;
    }

    @Override
    protected String gaugeName() {
        return "Magic";
    }

    @Override
    protected int[] gaugeCost() {
        return new int[]{200, 100, 70};
    }

    @Override
    protected void sendGauge(Char chr, int value) {
        sendGaugeChange(chr, value);
        Field field = chr.getField();
        if (roomsOn && stageIndex() == 0 && field != null && field.getId() == stages()[0].fieldId()) {
            chr.write(roomGaugesPacket());
        }
    }

    @Override
    protected void sendGaugeChange(Char chr, int value) {
        chr.write(BossPatternFieldPacket.deathCount(Math.min(gaugeMax(), value), false));
    }
}
