package net.swordie.ms.world.field.instance.instancehelper.boss;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.packet.field.BossFieldSetInfoPacket;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.constants.BossConstants;
import net.swordie.ms.constants.SkillConstants;
import net.swordie.ms.handlers.executors.EventManager;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.life.mob.MobPatternDriver;
import net.swordie.ms.util.Position;
import net.swordie.ms.world.field.Field;

import java.util.ArrayList;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Kai, the returning boss (GMS v272 notes, BossParty.img 36): Normal only (level 235), solo only, 20 minutes,
 * death count 10. One HP (two phases; Normal 63T less the v272 cut of ~90.4% each); at 50% Kai becomes Transcended
 * Kai with the HP he has left (BossFieldSetInfo.img/bossChrono: HP 50% -> mob change 8881860 -> 8881864, Phase 2).
 * Then the Chrono Module Type-F on the Terrace. The clear pays nothing itself: v272 only counts it for the Challenger
 * World and Item Burning Plus missions (they read the Type-F kill).
 * <p>
 * Chrono Gauge (user context Gauge 0-1000, drawn by the client from Out 971): +24/s from 8 s after entering while
 * Chrono Rend and Time Distortion are off and the player lives; Chrono Rend (80004040, Skill.wz t 0.6 / v 30 /
 * v2 1000) costs 90, then 30 every second after 3 s, and goes off when used again or when the gauge runs out
 * (2 s cooldown after). Each pattern hit costs 30 (Normal) / 60 (Hard). Chrono Step (80004039: 3 charges, one per
 * 5 s, 0.5 s dodge) is the client's own skill.
 * <p>
 * The patterns (Mob.wz patternSys 1088-1090) are not in the v271 client data; the Out 679 pattern blob
 * (test.patternFile) brings rebuilt ones. Chrono Energy (1089) runs Time Distortion and the field hazards: the
 * distortion opens Kai's distortion attacks (1088/1090 004-006) and blocks his normal ones for 20 s, 58 s after it
 * spawns and then every 70 s. The server spawns Chrono Energy with Kai and again at the transformation (so the next
 * distortion comes ~59 s later), and mirrors the window in TimeDistortionOn (no gauge regen, hits cost no gauge).
 * Without the blob the fallback attacks run and count as the pattern hits.
 * <p>
 * Fever count (BossFieldSetInfo.img/bossChrono, as on GMS): each Time Distortion shows the fever UI (1895) and sets
 * FeverCount to 0; it then rises 18 every 30 ms for 20 s (50 every 100 ms for 30 s after a revive), stops on death,
 * and a hit by one of the distortion attacks takes that pattern's share while it is below 10000. When the distortion
 * ends (also when Kai transcends during one) every cooldown left drops by 10 s at 6000, 20 s at 8000 and 40 s at
 * 10000. The stun at 10000 is Kai's own pattern (1088/007), which the pattern blob does not carry, so it is not run.
 */
public class KaiInstanceHelper extends StagedBossHelper {

    private static final int CHRONO_STEP = 80004039;
    private static final int CHRONO_REND = 80004040;
    private static final int REND_COST = 90;
    private static final int REND_DRAIN = 30;
    private static final long REND_DRAIN_AFTER_MS = 3_000;
    private static final long REND_COOLDOWN_MS = 2_000;
    private static final int GAUGE_REGEN = 24;
    private static final long REGEN_AFTER_MS = 8_000;
    private static final Position BOSS_POS = new Position(300, 45);
    private static final int CHRONO_ENERGY = 1; // + base: the invincible part with pattern category 1089
    private static final long DISTORTION_FIRST_MS = 58_000; // 1089/000 startCooltimeMS
    private static final long DISTORTION_CYCLE_MS = 70_000; // 1089/000 cooltimeMS
    private static final long DISTORTION_MS = 20_000;
    static final int FEVER_UI = 1895;
    static final int FEVER_MAX = 10_000;
    // fever count tiers at the distortion's end: 10 s off the cooldowns from 6000, 20 s from 8000, 40 s at the top
    private static final int FEVER_TIER_10S = 6000;
    private static final int FEVER_TIER_20S = 8000;
    private static final int[] FEVER_CUT_MS = {10_000, 20_000, 40_000};
    private static final int KAI_PATTERNS = 1088;
    private static final int TRANSCENDED_PATTERNS = 1090;
    private static final String FEVER = "FeverCount";
    // {amount, everyMs, forMs}: from the distortion's start, and after a revive inside one
    static final int[] FEVER_RISE = {18, 30, 20_000};
    static final int[] FEVER_RISE_REVIVED = {50, 100, 30_000};
    // fever lost per distortion attack hit {Normal, Hard}: 1088 (Kai) / 1090 (Transcended Kai) patterns 004-006
    private static final int[][] FEVER_LOSS_1088 = {{750, 1500}, {500, 1000}, {1000, 2000}};
    private static final int[][] FEVER_LOSS_1090 = {{375, 750}, {750, 1500}, {500, 1000}};

    private volatile int mode = -1;
    private Stage[] stages;
    private volatile boolean transcended;
    private volatile Mob energy;
    private volatile long energySince;
    private volatile boolean distorted;
    private final Map<Integer, Long> entered = new ConcurrentHashMap<>();
    private final Map<Integer, Long> rendSince = new ConcurrentHashMap<>();
    private final Map<Integer, Long> rendReadyAt = new ConcurrentHashMap<>();
    // a player's running fever rise: {amount, everyMs, last step at, ends at}
    private final Map<Integer, long[]> feverRise = new ConcurrentHashMap<>();
    private final FieldSetContext ctx = new FieldSetContext()
            .field("Phase", 1, 1, 2)
            .user("Gauge", 0, 0, 1000).user("BulletTime", 0, 0, 1).user("TimeDistortionOn", 0, 0, 1)
            .user("FeverCount", 0, 0, 10000).user("Alive", 1, 0, 1).user("YaChaFeverCount", 0, 0, 5)
            .user("0", 0, 0, 3);

    private int mode() {
        if (mode < 0) {
            Object prop = getInstance() == null ? null : getInstance().getProperty(BossConstants.KAI_MODE_KEY);
            int m = prop instanceof Number n ? n.intValue() : -1;
            if (m < 0 && getInstance() != null) {
                m = getInstance().getEnterFieldId() == BossConstants.KAI_FIELDS[1][0] ? 1 : 0;
            }
            mode = Math.max(0, Math.min(1, m));
        }
        return mode;
    }

    private int base() {
        return BossConstants.KAI_BASE[mode()];
    }

    private long totalHp() {
        return BossConstants.KAI_HP[mode()] * 2;
    }

    @Override
    protected synchronized Stage[] stages() {
        if (stages == null) {
            stages = new Stage[]{stageOf(base())};
        }
        return stages;
    }

    /** As on GMS, entering the fight tells the player how the Chrono Gauge fills and drains. */
    static final String CHRONO_GAUGE_LINE = "Your Chrono Gauge charges over time, but taking damage from Kai's attacks"
            + " will drain it!";

    @Override
    protected String entryLine(int index) {
        return index == 0 ? CHRONO_GAUGE_LINE : null;
    }

    private Stage stageOf(int holder) {
        return new Stage(BossConstants.KAI_FIELDS[mode()][0], holder, totalHp(), new int[0], 0, BOSS_POS.getX(),
                BOSS_POS.getY());
    }

    @Override
    protected Set<Integer> getBossIds() {
        return Set.of(base(), base() + 4);
    }

    private boolean inFight(Field field) {
        return field != null && field.getId() == BossConstants.KAI_FIELDS[mode()][0];
    }

    @Override
    protected void startMechanics() {
        super.startMechanics();
        later(1000, this::spawnEnergy); // after Kai (spawned at 500 ms)
        every(1000, this::tick);
    }

    private void spawnEnergy() {
        if (energy != null) {
            despawn(energy);
        }
        energy = spawnAdd(base() + CHRONO_ENERGY, BOSS_POS, -1);
        energySince = System.currentTimeMillis();
        setDistortion(false);
    }

    /** Whether Chrono Energy's Time Distortion runs now (its 1089/000 timing). */
    private boolean inDistortion(long now) {
        if (energy == null) {
            return false;
        }
        long t = now - energySince - DISTORTION_FIRST_MS;
        return t >= 0 && t % DISTORTION_CYCLE_MS < DISTORTION_MS;
    }

    private void setDistortion(boolean on) {
        if (distorted == on) {
            return;
        }
        distorted = on;
        Field field = getField();
        if (field == null) {
            return;
        }
        long now = System.currentTimeMillis();
        for (Char chr : new ArrayList<>(field.getChars())) {
            ctx.set(chr, "TimeDistortionOn", on ? 1 : 0);
            if (on) {
                ctx.set(chr, FEVER, 0);
                chr.write(BossFieldSetInfoPacket.uiVisible(FEVER_UI, true));
                if (chr.getHP() > 0) {
                    startFever(chr, FEVER_RISE, now);
                }
            } else {
                endFever(chr, now);
            }
        }
    }

    void startFever(Char chr, int[] rise, long now) {
        feverRise.put(chr.getId(), new long[]{rise[0], rise[1], now, now + rise[2]});
        chr.write(FieldPacket.fieldSetContextUserTimedAdd(chr.getId(), FEVER, rise[0], rise[1], rise[2]));
    }

    /** Adds the steps of a player's fever rise up to now. */
    void stepFever(Char chr, long now) {
        long[] rise = feverRise.get(chr.getId());
        if (rise == null) {
            return;
        }
        long until = Math.min(now, rise[3]);
        long steps = Math.max(0, (until - rise[2]) / rise[1]);
        if (steps > 0) {
            ctx.add(chr, FEVER, (int) Math.min(FEVER_MAX, steps * rise[0]));
            rise[2] += steps * rise[1];
        }
    }

    private void stopFever(Char chr, long now) {
        stepFever(chr, now);
        if (feverRise.remove(chr.getId()) != null) {
            chr.write(FieldPacket.fieldSetContextUserTimedStop(chr.getId(), FEVER));
        }
    }

    /** The distortion ended: the fever UI goes and the cooldowns drop by the fever count reached. */
    void endFever(Char chr, long now) {
        stopFever(chr, now);
        chr.write(BossFieldSetInfoPacket.uiVisible(FEVER_UI, false));
        int fever = ctx.get(chr, FEVER);
        int cut = cooldownCutMs(fever);
        if (cut > 0) {
            cutCooldowns(chr, cut);
        }
        chr.chatMessage(feverNotice(fever));
    }

    int fever(Char chr) {
        return ctx.get(chr, FEVER);
    }

    /** The cooldown cut a fever count buys when the distortion ends (6000 / 8000 / 10000, as on GMS). */
    static int cooldownCutMs(int fever) {
        if (fever >= FEVER_MAX) {
            return FEVER_CUT_MS[2];
        } else if (fever >= FEVER_TIER_20S) {
            return FEVER_CUT_MS[1];
        } else if (fever >= FEVER_TIER_10S) {
            return FEVER_CUT_MS[0];
        }
        return 0;
    }

    static String feverNotice(int fever) {
        return switch (cooldownCutMs(fever)) {
            case 40_000 -> "Kai's Sequencer releases a ton of time energy, reducing your skill cooldowns by 40 sec.";
            case 20_000 -> "Kai's Sequencer releases time energy, reducing your skill cooldowns by 20 sec.";
            case 10_000 -> "Kai's Sequencer releases time energy, reducing your skill cooldowns by 10 sec.";
            default -> "Failing to stop the time distortion allowed Kai's Sequencer to be restored.";
        };
    }

    /** Every cooldown the player has left drops by ms (to 0 at most), each sent with its new time left as on GMS. */
    static void cutCooldowns(Char chr, int ms) {
        for (int skillId : new ArrayList<>(chr.getSkillCoolTimes().keySet())) {
            if (skillId <= 0 || SkillConstants.isInternalCooltime(skillId)) {
                continue;
            }
            long left = chr.getRemainingCoolTime(skillId);
            if (left > 0) {
                chr.addSkillCoolTime(skillId, (int) Math.max(0, left - ms));
            }
        }
    }

    /** The fever a hit by this pattern run takes (global id category * 100000 + mode * 1000 + id), 0 for others. */
    static int feverLoss(int run) {
        int category = run / 100_000;
        int mode = run / 1000 % 100;
        int id = run % 1000;
        int[][] table = category == KAI_PATTERNS ? FEVER_LOSS_1088
                : category == TRANSCENDED_PATTERNS ? FEVER_LOSS_1090 : null;
        if (table == null || id < 4 || id > 6 || mode > 1) {
            return 0;
        }
        return table[id - 4][mode];
    }

    private void tick() {
        Field field = getField();
        if (field == null) {
            return;
        }
        if (!transcended && holderHpPermille() <= 500 && getBoss() != null) {
            transcend();
        }
        long now = System.currentTimeMillis();
        setDistortion(inDistortion(now));
        for (Char chr : new ArrayList<>(field.getChars())) {
            boolean alive = chr.getHP() > 0;
            boolean revived = alive && ctx.get(chr, "Alive") == 0;
            ctx.set(chr, "Alive", alive ? 1 : 0);
            if (distorted) {
                stepFever(chr, now);
                if (revived && !feverRise.containsKey(chr.getId())) {
                    startFever(chr, FEVER_RISE_REVIVED, now);
                }
            }
            Long since = rendSince.get(chr.getId());
            if (since != null) {
                if (now - since >= REND_DRAIN_AFTER_MS && ctx.add(chr, "Gauge", -REND_DRAIN) <= 0) {
                    rendOff(chr);
                }
            } else if (alive && ctx.get(chr, "TimeDistortionOn") == 0
                    && now - entered.getOrDefault(chr.getId(), now) >= REGEN_AFTER_MS) {
                ctx.add(chr, "Gauge", GAUGE_REGEN);
            }
        }
        ctx.flush(field, false);
    }

    /** Kai at 50%: Transcended Kai takes his place with the HP left. */
    private void transcend() {
        Field field = getField();
        Mob kai = getBoss();
        if (field == null || kai == null || kai.getTemplateId() != base()) {
            return;
        }
        transcended = true;
        long hp = kai.getHp();
        Position pos = kai.getPosition() == null ? BOSS_POS : kai.getPosition().deepCopy();
        synchronized (this) {
            stages[0] = stageOf(base() + 4);
        }
        despawn(kai);
        if (energy != null) {
            despawn(energy);
            energy = null;
        }
        setDistortion(false);
        ctx.set("Phase", 2);
        notice("Kai transcends time itself...");
        EventManager.addEvent(() -> {
            if (isBossDead() || getField() == null) {
                return;
            }
            Mob next = getField().spawnMob(base() + 4, pos.getX(), pos.getY(), false, totalHp());
            if (next != null) {
                next.setHp(Math.max(1, hp));
            }
            spawnEnergy(); // its Time Distortion restarts from 58 s
        }, 1500);
    }

    @Override
    public void onSkillUse(Char chr, int skillId, int slv) {
        super.onSkillUse(chr, skillId, slv);
        if (skillId != CHRONO_REND || !inFight(chr.getField())) {
            return;
        }
        if (rendSince.containsKey(chr.getId())) {
            rendOff(chr);
        } else if (System.currentTimeMillis() >= rendReadyAt.getOrDefault(chr.getId(), 0L)
                && ctx.get(chr, "Gauge") >= REND_COST) {
            ctx.add(chr, "Gauge", -REND_COST);
            ctx.set(chr, "BulletTime", 1);
            rendSince.put(chr.getId(), System.currentTimeMillis());
            chr.write(FieldPacket.temporarySkillActive(CHRONO_REND, true));
        }
        ctx.flush(getField(), false);
    }

    private void rendOff(Char chr) {
        if (rendSince.remove(chr.getId()) != null) {
            ctx.set(chr, "BulletTime", 0);
            rendReadyAt.put(chr.getId(), System.currentTimeMillis() + REND_COOLDOWN_MS);
            chr.write(FieldPacket.temporarySkillActive(CHRONO_REND, false));
        }
    }

    @Override
    protected void onFallbackHit(Char chr, FallbackAttack attack) {
        ctx.add(chr, "Gauge", mode() == 1 ? -60 : -30);
    }

    /** Most of Kai's attacks cost 30 / 60 gauge; in a distortion his attacks cost fever count instead. */
    @Override
    protected void onPatternHit(Char chr, int mobTemplateId) {
        if (ctx.get(chr, "TimeDistortionOn") == 0) {
            ctx.add(chr, "Gauge", mode() == 1 ? -60 : -30);
        } else {
            Mob kai = getBoss();
            loseFever(chr, kai == null ? -1 : MobPatternDriver.lastRun(kai), System.currentTimeMillis());
        }
        ctx.flush(getField(), false);
    }

    /** A distortion attack hit: below 10000 the fever count loses that pattern's share. */
    void loseFever(Char chr, int run, long now) {
        stepFever(chr, now);
        if (ctx.get(chr, FEVER) < FEVER_MAX) {
            ctx.add(chr, FEVER, -feverLoss(run));
        }
    }

    @Override
    public void onChrDeath(Char chr) {
        super.onChrDeath(chr);
        rendOff(chr);
        stopFever(chr, System.currentTimeMillis());
        ctx.set(chr, "Alive", 0);
    }

    @Override
    public void onWarp(Char chr, Field oldField, Field newField) {
        super.onWarp(chr, oldField, newField);
        if (inFight(newField)) {
            entered.putIfAbsent(chr.getId(), System.currentTimeMillis());
            ctx.join(chr);
            ctx.set(chr, "TimeDistortionOn", distorted ? 1 : 0);
            EventManager.addEvent(() -> ctx.send(chr), 1000); // after the client sets the field up
        } else if (inFight(oldField)) {
            rendOff(chr);
            feverRise.remove(chr.getId());
        }
    }

    @Override
    protected int[] fieldSkills() {
        return new int[]{CHRONO_STEP, CHRONO_REND};
    }

    @Override
    protected int fieldSkillSet() {
        return 113;
    }

    /** Fallback attacks (no client data: estimates in % of max HP, GMS: every attack is a share of max HP). */
    @Override
    protected FallbackAttack[] fallbackAttacks(int stage, int fighterId) {
        boolean hard = mode() == 1;
        if (fighterId == base()) {
            return new FallbackAttack[]{new FallbackAttack(hard ? 25 : 20, 9_000, 1200, 350),
                    new FallbackAttack(30, 14_000, 1500, 300), new FallbackAttack(hard ? 50 : 40, 24_000, 2000, 0)};
        }
        return new FallbackAttack[]{new FallbackAttack(hard ? 30 : 25, 8_000, 1100, 350),
                new FallbackAttack(35, 12_000, 1400, 300), new FallbackAttack(20, 15_000, 1000, 500),
                new FallbackAttack(hard ? 60 : 50, 22_000, 2000, 0)};
    }

    @Override
    protected int rewardFieldId() {
        return BossConstants.KAI_FIELDS[mode()][1];
    }

    @Override
    public boolean usesField(int fieldId) {
        for (int[] mode : BossConstants.KAI_FIELDS) {
            for (int id : mode) {
                if (id == fieldId) {
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    protected int chestId() {
        return BossConstants.KAI_BASE[mode()] + BossConstants.KAI_CHEST;
    }

    @Override
    protected Position chestPos() {
        return new Position(100, 165);
    }

    @Override
    protected String bossName() {
        return "Kai";
    }
}
