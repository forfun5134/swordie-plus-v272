package net.swordie.ms.life.mob.boss.will;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat;
import net.swordie.ms.connection.packet.Effect;
import net.swordie.ms.connection.packet.MobPool;
import net.swordie.ms.connection.packet.UserLocal;
import net.swordie.ms.connection.packet.UserPacket;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.connection.packet.field.WillFieldPacket;
import net.swordie.ms.constants.BossConstants;
import net.swordie.ms.enums.ObstacleAtomCreateType;
import net.swordie.ms.enums.ObstacleAtomEnum;
import net.swordie.ms.enums.WeatherEffNoticeType;
import net.swordie.ms.handlers.executors.EventManager;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.life.mob.MobStat;
import net.swordie.ms.life.mob.skill.MobSkillID;
import net.swordie.ms.util.Position;
import net.swordie.ms.util.Rect;
import net.swordie.ms.util.Util;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.fieldeffect.FieldEffect;
import net.swordie.ms.world.field.obstacleatom.ObstacleAtomInfo;

import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.TimeUnit;

public class WillModule {
    private static final int UNLOCK_NOTICE_MS = 4000;
    private static final int PUPIL_NOTICE_MS = 28000;
    private static final int CHANCE_NOTICE_MS = 12000;
    private static final int MIRROR_NOTICE_MS = 26000;

    private static final int P1_DIMENSION_FH_DIFF = 2179;
    private static final int BLUE_FH_Y = 159;
    private static final int PURPLE_FH_Y = -2020;
    private static final int OBSTACLE_ATOM_HEIGHT = 600;
    private static final String PORTAL_TO_PURPLE = "ptup";
    private static final String PORTAL_TO_BLUE = "ptdown";

    private static final Rect BLUE_DIM_RECT = new Rect(-800, -1000, 700, 200);
    private static final Rect PURPLE_DIM_RECT = new Rect(-800, -1000 - P1_DIMENSION_FH_DIFF, 700, 200 - P1_DIMENSION_FH_DIFF);
    private static final Long HIT_OA_COOLTIME = 1100L; // GMS: a batch every 1.1-3.5 s
    private static final int LIGHT_FALL = 586;

    // light orb key -> whether it is a safe one; the client reports the key it was sent
    private static final String ORB_KINDS_PROP = "willOrbKinds";
    private static final AtomicInteger NEXT_ORB_KEY = new AtomicInteger(1);

    private static final String WEB_MASK_PROP = "NarrowWebMask";

    private static final int WILL_P2_TEST_SETS = 3;
    private static final int WILL_P2_TEST_START_DELAY = 1900; // GMS: the first legs come 1.9 s after the notice
    private static final int WILL_P2_TEST_SET_PERIOD = 5400; // GMS: a pattern every 5.4 s (5 s next delay plus a pause)
    private static final int LEG_HIT_DELAY = 1200;
    private static final int LEG_LAST_ROW_DELAY = 4500; // last row of a reflected pattern
    private static final int LEG_NEXT_DELAY = 9000;
    private static final int REFLECTED_LEG_NEXT_DELAY = 5000;
    private static final int LEG_HALF_WIDTH = 40;
    private static final int PLAIN_LEG_HALF_WIDTH = 60;
    private static final int LEG_TOP = -600;
    private static final int LEG_BOTTOM = 10;
    private static final String LEG_ID_PROP = "willNextLegId";
    private static final int RESULT_MARGIN = 500;

    private static final NarrowWeb[] NARROW_WEBS = new NarrowWeb[] {
new NarrowWeb(0, 2, new Position(-683, 395)),
            new NarrowWeb(1, 1, new Position(-701, 182)),
            new NarrowWeb(2, 2, new Position(702, -280)),
            new NarrowWeb(3, 0, new Position(-711, -254)),
            new NarrowWeb(4, 1, new Position(718, 432)),
            new NarrowWeb(5, 0, new Position(712, 310)),
            new NarrowWeb(6, 1, new Position(-577, -298)),
            new NarrowWeb(7, 0, new Position(552, 459)),
            new NarrowWeb(8, 0, new Position(531, -268)),
            new NarrowWeb(9, 1, new Position(699, -82)),
            new NarrowWeb(10, 0, new Position(-594, 261)),
            new NarrowWeb(11, 2, new Position(378, 480)),
            new NarrowWeb(12, 1, new Position(577, 345)),
            new NarrowWeb(13, 0, new Position(-506, 432)),
            new NarrowWeb(14, 1, new Position(-733, -122)),
            new NarrowWeb(15, 0, new Position(-626, -179)),
            new NarrowWeb(16, 0, new Position(604, -153)),
            new NarrowWeb(17, 1, new Position(-405, 484)),
            new NarrowWeb(18, 0, new Position(736, 56)),
            new NarrowWeb(19, 0, new Position(-749, 17)),
            new NarrowWeb(20, 2, new Position(-366, -325)),
            new NarrowWeb(21, 1, new Position(391, -307)),
            new NarrowWeb(22, 0, new Position(210, 429)),
            new NarrowWeb(23, 0, new Position(-197, -300)),
            new NarrowWeb(24, 1, new Position(458, -163)),
            new NarrowWeb(25, 0, new Position(-282, 488)),
            new NarrowWeb(26, 1, new Position(96, 482)),
            new NarrowWeb(27, 1, new Position(-485, -148)),
            new NarrowWeb(28, 0, new Position(-606, -75)),
            new NarrowWeb(29, 1, new Position(772, 169)),
            new NarrowWeb(30, 2, new Position(-84, 481)),
            new NarrowWeb(31, 1, new Position(-650, 45)),
            new NarrowWeb(32, 0, new Position(558, -58)),
            new NarrowWeb(33, 2, new Position(164, -308)),
            new NarrowWeb(34, 1, new Position(-61, -275)),
            new NarrowWeb(35, 0, new Position(649, 240)),
            new NarrowWeb(36, 1, new Position(626, 69)),
            new NarrowWeb(37, 0, new Position(-509, 329)),
            new NarrowWeb(38, 1, new Position(-213, -200)),
            new NarrowWeb(39, 0, new Position(-335, -147)),
            new NarrowWeb(40, 1, new Position(304, -169)),
            new NarrowWeb(41, 0, new Position(567, 203)),
            new NarrowWeb(42, 1, new Position(55, -142)),
            new NarrowWeb(43, 0, new Position(-86, -138)),
            new NarrowWeb(44, 1, new Position(-494, 14)),
            new NarrowWeb(45, 0, new Position(-555, 147)),
            new NarrowWeb(46, 1, new Position(496, 46)),
            new NarrowWeb(47, 0, new Position(404, -44)),
            new NarrowWeb(48, 0, new Position(186, -112)),
            new NarrowWeb(49, 1, new Position(-343, -45)),
            new NarrowWeb(50, 0, new Position(-218, -65)),
            new NarrowWeb(51, 2, new Position(-375, 205)),
            new NarrowWeb(52, 0, new Position(-401, 371)),
            new NarrowWeb(53, 1, new Position(-268, 375)),
            new NarrowWeb(54, 1, new Position(289, -7)),
            new NarrowWeb(55, 0, new Position(373, 90)),
            new NarrowWeb(56, 1, new Position(449, 293)),
    };

    private static final Rect WEB_CLEANSE_RECT = new Rect(-450, -450, 450, 450);

    /**
     * GMS, about every 1.1 s in phase 1: the HP resend, then the unlock once the countdown runs out, or the pupil test
     * as soon as both Wills sit on the HP block (both reached 50% at 16:26:48.974, the test came at 16:26:50.034).
     */
    public static void p1Tick(Field field) {
        boolean idle = !field.hasProperty(TEST_PROP) && !field.hasProperty(DESTROY_PROP);
        boolean cycle = idle && msToNextCycle(field) == 0;
        if (cycle) {
            field.removeProperty(WAIT_CYCLE_PROP);
        }
        Mob[] wills = idle ? p1Trio(field) : null;
        boolean blockTest = wills != null && !field.hasProperty(WAIT_CYCLE_PROP)
                && wills[1].isAtHpTriggerBlock() && wills[2].isAtHpTriggerBlock();
        if (blockTest) {
            syncP1Hp(field, wills);
        }
        resendP1Hp(field);
        if (blockTest) {
            doTriggerBlockTestPrepare(field);
        } else if (cycle && wills != null) {
            doNormalTest(field);
        }
    }

    /** The main, blue and purple Will, or null once one of them is gone. */
    private static Mob[] p1Trio(Field field) {
        int mode = Math.max(0, BossConstants.getWillMode(field.getId()));
        Mob main = mobOf(field, BossConstants.willP1(mode));
        Mob blue = mobOf(field, BossConstants.willBlueP1(mode));
        Mob purple = mobOf(field, BossConstants.willPurpleP1(mode));
        return main == null || blue == null || purple == null ? null : new Mob[]{main, blue, purple};
    }

    private static Mob mobOf(Field field, int templateId) {
        return field.getLifeByTemplateId(templateId) instanceof Mob m ? m : null;
    }

    /** The three Wills take the higher HP of the two dimensions. */
    private static void syncP1Hp(Field field, Mob[] wills) {
        long hp = Math.max(wills[1].getHp(), wills[2].getHp());
        for (Mob w : wills) {
            w.setHp(hp);
            field.broadcastPacket(FieldPacket.fieldEffect(FieldEffect.mobHPTagFieldEffect(w)));
        }
    }

    /** The dimension about to be destroyed (true: the lower, blue one), while the warning lasts. */
    private static final String DESTROY_PROP = "willDestroyBlue";

    /** Whether this character stands in the dimension Will is about to destroy. */
    public static boolean isInDoomedDimension(Field field, Char chr) {
        Object p = field.getProperty(DESTROY_PROP);
        return p instanceof Boolean b && chr.getPosition() != null && isInBlueDimension(chr.getPosition()) == b;
    }

    /** Over to the other dimension (the Moonlight portals between them). */
    public static void switchDimension(Char chr) {
        if (chr.getPosition() == null) {
            return;
        }
        boolean blue = isInBlueDimension(chr.getPosition());
        Position to = new Position(chr.getPosition().getX(), blue ? PURPLE_FH_Y : BLUE_FH_Y);
        chr.setPosition(to);
        chr.write(FieldPacket.teleport(to, chr));
    }

    /**
     * A player's moonlight in phase 1, as GMS: the transition, then the client walks the player to the other
     * dimension's portal (Full Clear Lucid and Will Easy Mode 16:24:30.751 down, 16:26:54.850 up).
     */
    public static void moonlightCrossing(Char chr) {
        if (chr.getPosition() == null || chr.getField() == null) {
            return;
        }
        String to = isInBlueDimension(chr.getPosition()) ? PORTAL_TO_PURPLE : PORTAL_TO_BLUE;
        var portal = chr.getField().getInfo().getPortalByName(to);
        if (portal != null) {
            chr.setPosition(new Position(portal.getX(), portal.getY()));
        }
        chr.write(WillFieldPacket.moonlightUseTransition(true));
        chr.write(UserLocal.teleportToPortal(to));
    }

    /** Whether the Beholder's eyes are out (Will's moonlight test) and nobody has caught a safe light orb yet. */
    public static boolean canCatchLight(Field field) {
        boolean safe = field.hasProperty(BossConstants.WILL_FIELD_SAFE_KEY)
                && (Boolean) field.getProperty(BossConstants.WILL_FIELD_SAFE_KEY);
        return !safe && field.getLifeByTemplateId(BossConstants.BEHOLDERS_EYE_PURPLE) != null;
    }

    /** The Beholder's eye in the same dimension as this character. */
    public static Mob eyeInDimensionOf(Field field, Char chr) {
        boolean blue = chr.getPosition() != null && isInBlueDimension(chr.getPosition());
        var life = field.getLifeByTemplateId(blue ? BossConstants.BEHOLDERS_EYE_BLUE : BossConstants.BEHOLDERS_EYE_PURPLE);
        return life instanceof Mob m ? m : null;
    }

    /** A character touches a safe light orb (the client reports the collision; a bot does it here). */
    public static void catchLight(Field field) {
        var kinds = (Map<Integer, Boolean>) field.getProperty(ORB_KINDS_PROP);
        if (kinds != null) {
            kinds.entrySet().stream().filter(Map.Entry::getValue).map(Map.Entry::getKey).findFirst()
                    .ifPresent(key -> onWillFieldAtomCollision(field, key));
        }
    }

    // GMS: every 2 minutes Will "unlocks his power" (WILL_P1_TIMER state 1), and at once when both Wills reach an HP
    // block. Away from a block a dimension is destroyed 4 s later; at a block the pupil test follows instead (state 2):
    // hit a pupil, light orbs fall in both dimensions, catch a safe one and Will breaks 8 s after the test ends ("Now's
    // your chance!"); 12 s later the Wills attack again.
    public static final int CYCLE_MS = 120_000;
    private static final String NEXT_CYCLE_PROP = "willNextCycle";
    private static final Rect GMS_BLUE_RECT = new Rect(-690, -442, 695, 160);
    private static final Rect GMS_PURPLE_RECT = new Rect(-690, -2621, 695, -2019);
    private static final int TEST_START_DELAY = 4350;
    private static final int DESTROY_DELAY = 4000;
    private static final int PUPIL_SPAWN_DELAY = 900;
    private static final int TEST_LENGTH = 15800;
    private static final int BREAK_DELAY = 8100;
    private static final int CHANCE_WINDOW_MS = 12000;
    private static final String TEST_END_PROP = "willPupilTestEnd";
    /** A test runs, from the unlock until the Wills attack again after "Now's your chance!". */
    private static final String TEST_PROP = "willTestRunning";
    /** A failed pupil test: the next try waits for the 2-minute unlock. */
    private static final String WAIT_CYCLE_PROP = "willWaitCycle";
    /** The last HP block is broken: phase 1 ends when the chance window does. */
    private static final String P1_OVER_PROP = "willP1Over";
    private static final int BARRIER_HALF_WIDTH = 204;
    public static final int HP_RESEND_MS = 1100;
    private static final List<Integer> P1_TEST_BLOCKED_ATTACKS = List.of(0, 1, 2, 3, 4, 5);
    private static final List<Integer> P2_TEST_BLOCKED_ATTACKS = List.of(0, 1, 2, 3, 4, 5, 6, 8);
    /** MOB_SKILL_ACTION's action at a test start (GMS sends -30 to the blue and purple Will, and to Will in phase 2). */
    private static final int TEST_START_ACTION = -30;
    private static final int BREAK_ATTACK_ACTION = 2;
    /** The phase 1 helper copies come in pairs, the purple dimension's one template after the blue one's. */
    private static final int PURPLE_DUMMY_OFFSET = 1;
    /** After a failed Mirror of Lies, no new one before this time (inferred: GMS logs have no failed one). */
    private static final String RETRY_AT_PROP = "willRetryAt";

    private static void removeBarriers(Field field) {
        int skill = MobSkillID.BossWillAttack.getVal();
        for (var aa : new java.util.ArrayList<>(field.getAffectedAreas())) {
            if (aa != null && aa.isMobOwnedAA() && aa.getSkillID() == skill) {
                field.removeLife(aa.getObjectId(), true);
            }
        }
    }

    /** GMS resends the HP blocks and the three Wills' HP about every second in phase 1; none once the last is broken. */
    public static void resendP1Hp(Field field) {
        int mode = Math.max(0, BossConstants.getWillMode(field.getId()));
        var order = new int[]{BossConstants.willP1(mode), BossConstants.willBlueP1(mode), BossConstants.willPurpleP1(mode)};
        var wills = new java.util.ArrayList<Mob>();
        for (int id : order) {
            var life = field.getLifeByTemplateId(id);
            if (life instanceof Mob m) {
                wills.add(m);
            }
        }
        if (wills.isEmpty()) {
            return;
        }
        var blocks = field.hasProperty(P1_OVER_PROP) ? Collections.<Integer>emptyList() : wills.get(0).getHpTriggerBlockPercs();
        field.broadcastPacket(WillFieldPacket.willTriggerBlockP1Hp(blocks, wills));
    }

    private static int msToNextCycle(Field field) {
        Object next = field.getProperty(NEXT_CYCLE_PROP);
        return next instanceof Long l ? (int) Math.max(0, l - System.currentTimeMillis()) : 0;
    }

    /** The phase 1 countdown as GMS sends it on entry (state 0) and at each step. */
    public static void sendCycleTimer(Field field, int state) {
        field.broadcastPacket(WillFieldPacket.p1Timer(state, state == 1 ? CYCLE_MS : state == 3 ? 0 : msToNextCycle(field)));
    }

    public static void setNextCycle(Field field, long delayMs) {
        field.setProperty(NEXT_CYCLE_PROP, System.currentTimeMillis() + delayMs);
    }

    private static List<Mob> mobsOf(Field field, int... templateIds) {
        var ids = Util.makeSet(templateIds);
        var list = new java.util.ArrayList<Mob>();
        for (var life : new java.util.ArrayList<>(field.getLifes().values())) {
            if (life instanceof Mob m && ids.contains(m.getTemplateId())) {
                list.add(m);
            }
        }
        return list;
    }

    private static List<Mob> p1Wills(Field field) {
        return mobsOf(field, BossConstants.REAL_WILL_P1, BossConstants.HARD_REAL_WILL_P1, BossConstants.EASY_REAL_WILL_P1,
                BossConstants.BLUE_WILL_P1, BossConstants.HARD_BLUE_WILL_P1, BossConstants.EASY_BLUE_WILL_P1,
                BossConstants.PURPLE_WILL_P1, BossConstants.HARD_PURPLE_WILL_P1, BossConstants.EASY_PURPLE_WILL_P1);
    }

    /** Will and his helper copies, the mobs GMS stops from attacking during a test (7 in phase 1, 3 in phase 2). */
    private static List<Mob> testMobs(Field field, int phase) {
        int mode = Math.max(0, BossConstants.getWillMode(field.getId()));
        int dummy1 = BossConstants.willDummy(mode, phase, 1);
        int dummy2 = BossConstants.willDummy(mode, phase, 2);
        if (phase == 1) {
            return mobsOf(field, BossConstants.willP1(mode), BossConstants.willBlueP1(mode), BossConstants.willPurpleP1(mode),
                    dummy1, dummy1 + PURPLE_DUMMY_OFFSET, dummy2, dummy2 + PURPLE_DUMMY_OFFSET);
        }
        return mobsOf(field, BossConstants.willP2(mode), dummy1, dummy2);
    }

    private static List<Mob> pupils(Field field) {
        return mobsOf(field, BossConstants.BEHOLDERS_EYE_BLUE, BossConstants.BEHOLDERS_EYE_PURPLE);
    }

    private static void unlockPower(Field field, boolean blue) {
        setNextCycle(field, CYCLE_MS);
        int mode = Math.max(0, BossConstants.getWillMode(field.getId()));
        // the flagged rect is the dimension the Beholder's eye watches (the safe one)
        var safe = new DestroyDimensionInfo(true, blue ? GMS_PURPLE_RECT : GMS_BLUE_RECT);
        var doomed = new DestroyDimensionInfo(false, blue ? GMS_BLUE_RECT : GMS_PURPLE_RECT);
        field.broadcastPacket(WillFieldPacket.useSkill(WillSkillPacket.destroyDimension(BossConstants.willP1(mode),
                Util.makeList(doomed, safe))));
        broadcastWeatherText(field, "Will is trying to unlock his power. Find your way to safety.", UNLOCK_NOTICE_MS);
        sendCycleTimer(field, 1);
    }

    private static void doNormalTest(Field field) {
        boolean blue = Util.getRandomBool();
        field.setProperty(DESTROY_PROP, blue);
        unlockPower(field, blue);
        field.addEvent(EventManager.addEvent(() -> destroyDimension(field, blue), DESTROY_DELAY));
    }

    /** GMS evens the Wills' HP when the dimension breaks (Full Clear Lucid and Will Easy Mode 16:24:56.376). */
    private static void destroyDimension(Field field, boolean blue) {
        field.removeProperty(DESTROY_PROP);
        Mob[] wills = p1Trio(field);
        if (wills != null) {
            syncP1Hp(field, wills);
        }
        field.getChars().forEach(chr -> {
            if (isInBlueDimension(chr.getPosition()) == blue) {
                chr.damagePerc(100);
                chr.write(UserPacket.effect(Effect.mobSkillSpecial(true, MobSkillID.BossWillAttack, 5)));
            }
        });
        sendCycleTimer(field, 0);
    }

    private static void doTriggerBlockTestPrepare(Field field) {
        field.setProperty(TEST_PROP, true);
        for (var will : p1Wills(field)) {
            will.setBlockEverything(true);
        }
        unlockPower(field, Util.getRandomBool());
        field.addEvent(EventManager.addEvent(() -> startPupilTest(field), TEST_START_DELAY));
    }

    private static void startPupilTest(Field field) {
        var wills = p1Wills(field);
        if (wills.isEmpty()) {
            field.removeProperty(TEST_PROP);
            return;
        }
        sendCycleTimer(field, 2);
        for (var mob : testMobs(field, 1)) {
            field.broadcastPacket(MobPool.mobAttackBlock(mob, P1_TEST_BLOCKED_ATTACKS));
        }
        broadcastWeatherText(field, "Attack the Pupil to redirect the moonlight. Use this to create the moonlight barrier.", PUPIL_NOTICE_MS);
        field.broadcastPacket(WillFieldPacket.beholderClear());
        int mode = Math.max(0, BossConstants.getWillMode(field.getId()));
        for (var w : wills) {
            if (w.getTemplateId() != BossConstants.willP1(mode)) {
                field.broadcastPacket(MobPool.skillAction(w, TEST_START_ACTION, true, false));
            }
        }
        field.setProperty(BossConstants.WILL_FIELD_FAIL_KEY, false);
        field.setProperty(BossConstants.WILL_FIELD_SAFE_KEY, false);
        field.addEvent(EventManager.addEvent(() -> {
            field.broadcastPacket(WillFieldPacket.useSkill(WillSkillPacket.teleport(BossConstants.willP1(mode), 1, true)));
            field.spawnMob(BossConstants.BEHOLDERS_EYE_BLUE, 0, BLUE_FH_Y, false, Long.MAX_VALUE);
            field.spawnMob(BossConstants.BEHOLDERS_EYE_PURPLE, 0, PURPLE_FH_Y, false, Long.MAX_VALUE);
        }, PUPIL_SPAWN_DELAY));
        field.setProperty(TEST_END_PROP, System.currentTimeMillis() + TEST_LENGTH);
        field.addEvent(EventManager.addEvent(() -> doTriggerBlockTest(field), TEST_LENGTH));
    }

    private static void doTriggerBlockTest(Field field) {
        var success = field.hasProperty(BossConstants.WILL_FIELD_SAFE_KEY)
                && (Boolean) field.getProperty(BossConstants.WILL_FIELD_SAFE_KEY);
        field.setProperty(BossConstants.WILL_FIELD_SAFE_KEY, false);

        field.getChars().forEach(chr -> {
            chr.write(UserPacket.effect(Effect.mobSkillSpecial(true, MobSkillID.BossWillAttack, WillSkillType.P1Trigger.getVal())));
            if (!success) {
                chr.damagePerc(100);
            }
        });
        removeBarriers(field);
        pupils(field).forEach(m -> m.die(false));
        field.broadcastPacket(WillFieldPacket.useSkill(WillSkillPacket.teleport(0, 0, false)));
        field.removeProperty(ORB_KINDS_PROP);
        field.broadcastPacket(WillFieldPacket.clearObstacles());
        sendCycleTimer(field, 0);

        if (!success) {
            // the HP block stays: the next cycle tries again
            field.setProperty(WAIT_CYCLE_PROP, true);
            releaseTestMobs(field, 1);
            field.removeProperty(TEST_PROP);
            return;
        }
        field.addEvent(EventManager.addEvent(() -> willBreaks(field), BREAK_DELAY));
    }

    /**
     * GMS: the moonlight effect, the blue and purple Will's break action, and the HP bar opens to the next block; the
     * Wills stay blocked from attacking for the chance window. After the last block the bar shows none and the Wills
     * keep their HP until the window ends (Full Clear Lucid and Will Easy Mode 16:28:17.913-16:28:31.093).
     */
    private static void willBreaks(Field field) {
        var wills = p1Wills(field);
        if (wills.isEmpty()) {
            field.removeProperty(TEST_PROP);
            return;
        }
        int mode = Math.max(0, BossConstants.getWillMode(field.getId()));
        field.broadcastPacket(WillFieldPacket.moonlightShowEffect());
        for (var w : wills) {
            if (w.getTemplateId() != BossConstants.willP1(mode)) {
                field.broadcastPacket(MobPool.mobAttackAction(w.getObjectId(), BREAK_ATTACK_ACTION, false));
            }
        }
        broadcastWeatherText(field, "Now's your chance! Attack Will while he's open!", CHANCE_NOTICE_MS);
        var mainWill = wills.stream().filter(w -> w.getTemplateId() == BossConstants.willP1(mode)).findAny().orElse(wills.get(0));
        boolean over = mainWill.getHpTriggerBlockPercs().size() <= 1;
        if (over) {
            field.setProperty(P1_OVER_PROP, true);
        } else {
            wills.forEach(w -> w.getHpTriggerBlockPercs().poll());
        }
        resendP1Hp(field);
        if (over) {
            sendCycleTimer(field, 3);
        }
        wills.forEach(w -> field.broadcastPacket(FieldPacket.fieldEffect(FieldEffect.mobHPTagFieldEffect(w))));
        field.addEvent(EventManager.addEvent(() -> endChanceWindow(field, 1), CHANCE_WINDOW_MS));
    }

    /** The Wills attack again and the moonlight effect ends (GMS 12 s after the break: 16:27:18.314-16:27:30.370). */
    private static void endChanceWindow(Field field, int phase) {
        releaseTestMobs(field, phase);
        field.broadcastPacket(WillFieldPacket.moonlightShowEffectEnd());
        if (phase == 1 && field.hasProperty(P1_OVER_PROP)) {
            p1Wills(field).forEach(w -> w.die(false));
            return;
        }
        field.removeProperty(TEST_PROP);
    }

    private static void releaseTestMobs(Field field, int phase) {
        for (var mob : testMobs(field, phase)) {
            mob.setBlockEverything(false);
            field.broadcastPacket(MobPool.mobAttackBlock(mob, Collections.emptyList()));
        }
    }

    /** A player touched the light orb with this key (the client reports the key it was sent). */
    public static void onWillFieldAtomCollision(Field field, int key) {
        var kinds = (Map<Integer, Boolean>) field.getProperty(ORB_KINDS_PROP);
        if (kinds == null || !Boolean.TRUE.equals(kinds.get(key)) || !canCatchLight(field)) {
            return;
        }
        field.setProperty(BossConstants.WILL_FIELD_SAFE_KEY, true);
        // GMS: the orbs clear and the pupils raise the moonlight barrier
        field.removeProperty(ORB_KINDS_PROP);
        field.broadcastPacket(WillFieldPacket.clearObstacles());
        Object end = field.getProperty(TEST_END_PROP);
        int left = end instanceof Long l ? (int) Math.max(1000, l - System.currentTimeMillis()) : 6000;
        for (var mob : pupils(field)) {
            if (mob.getPosition() == null) {
                continue;
            }
            var aa = new net.swordie.ms.life.AffectedArea(0);
            aa.setAaType((byte) 1);
            aa.setSkillID(MobSkillID.BossWillAttack.getVal());
            aa.setSlv((short) WillSkillType.P1Trigger.getVal());
            aa.setMobOwnerOID(mob.getObjectId());
            aa.setMobOwnerTID(mob.getTemplateId());
            int x = mob.getPosition().getX();
            int fhY = isInBlueDimension(mob.getPosition()) ? BLUE_FH_Y : PURPLE_FH_Y;
            aa.setRect(new Rect(x - BARRIER_HALF_WIDTH, fhY - 280, x + BARRIER_HALF_WIDTH, fhY + 20));
            aa.setPosition(new Position(x, fhY - 1));
            aa.setDuration(left);
            field.spawnAffectedArea(aa);
        }
        for (var mob : pupils(field)) {
            var option = new Option(1, MobSkillID.BossWillAttack.getVal(), 0);
            option.slv = WillSkillType.P1Trigger.getVal();
            mob.getTemporaryStat().addMobSkillOptionsAndBroadCast(MobStat.Invincible, option);
        }
    }

    public static boolean isInBlueDimension(Position pos) {
        return pos.getY() > -1000;
    }

    public static boolean isPupil(Mob mob) {
        return mob.getTemplateId() == BossConstants.BEHOLDERS_EYE_BLUE || mob.getTemplateId() == BossConstants.BEHOLDERS_EYE_PURPLE;
    }

    /** A hit on a pupil: as GMS, a batch of light orbs falls in both dimensions (some safe, most harmful). */
    public static void handleBeholderEyeHit(Field field, Mob mob) {
        if (!isPupil(mob) || !canCatchLight(field)) {
            return;
        }
        var key = BossConstants.WILL_FIELD_P1_HIT_OA_KEY;
        if (!field.hasProperty(key) || ((Long) field.getProperty(key) + HIT_OA_COOLTIME) < System.currentTimeMillis()) {
            var kinds = (Map<Integer, Boolean>) field.getProperty(ORB_KINDS_PROP);
            if (kinds == null) {
                kinds = new ConcurrentHashMap<>();
                field.setProperty(ORB_KINDS_PROP, kinds);
            }
            for (int fhY : new int[]{PURPLE_FH_Y, BLUE_FH_Y}) {
                var atoms = new HashSet<ObstacleAtomInfo>();
                int n = Util.getRandom(3, 7);
                for (int i = 0; i < n; i++) {
                    boolean safe = Util.getRandom(99) < 35;
                    var atomType = safe ? ObstacleAtomEnum.WillTriggerTestSafe : ObstacleAtomEnum.WillTriggerTestDangerous;
                    int x = Util.getRandom(-616, 621);
                    int orbKey = NEXT_ORB_KEY.getAndIncrement();
                    kinds.put(orbKey, safe);
                    var oai = new ObstacleAtomInfo(atomType.getType(), orbKey, new Position(x, fhY - LIGHT_FALL),
                            new Position(x, fhY), 40, safe ? 0 : 60, 0, Util.getRandom(200, 1455), 6400,
                            Util.getRandom(70, 148), 3, LIGHT_FALL, 0);
                    oai.setFlag(safe);
                    oai.setSendKey(true);
                    oai.setNoHitRect(true);
                    atoms.add(oai);
                }
                field.broadcastPacket(FieldPacket.createObstacle(ObstacleAtomCreateType.NORMAL, null, null, atoms));
            }
            field.setProperty(key, System.currentTimeMillis());
        }
    }

    public static void spawnEye(Mob mob) {
        var field = mob.getField();
        var blue = isInBlueDimension(mob.getPosition());

        var x1 = -250;
        var y = -370;
        var x2 = 250;

        var attackBoundaries = new Rect(-690, -601, 695,160);
        if (!blue) {
            attackBoundaries.setTop(-2621);
            attackBoundaries.setBottom(-2019);
        }

        field.broadcastPacket(WillFieldPacket.willSummonSkill(0, mob.getTemplateId(), new Position(x1, y)));
        field.broadcastPacket(WillFieldPacket.willSummonSkill(0, mob.getTemplateId(), new Position(x2, y)));
        field.broadcastPacket(WillFieldPacket.willSummonSkill(1, mob.getTemplateId(), null,
                300, 100, 1800, 5, attackBoundaries));
    }

    // Phase 2 ---------------------------------------------------------------------------------------------------------

    public static boolean canUseConsumable(Char chr) {
        return System.currentTimeMillis() < chr.getBossInfo().getWillPotionUseTime();
    }

    /**
     * GMS, about every 1.1 s in phase 2: the Mirror of Lies as soon as Will sits on the HP block (the HP bar showed 50%
     * at 16:30:43.753, the test came at 16:30:45.720), then the blocks resent.
     */
    public static void p2Tick(Field field) {
        int mode = Math.max(0, BossConstants.getWillMode(field.getId()));
        Mob will = mobOf(field, BossConstants.willP2(mode));
        if (will == null) {
            return;
        }
        Object retry = field.getProperty(RETRY_AT_PROP);
        boolean waiting = retry instanceof Long at && System.currentTimeMillis() < at;
        if (!field.hasProperty(TEST_PROP) && !waiting && will.isAtHpTriggerBlock()) {
            prepareWillTest2(field, will);
        }
        field.broadcastPacket(WillFieldPacket.willTriggerBlockP2(will.getHpTriggerBlockPercs()));
    }

    private static void prepareWillTest2(Field field, Mob will) {
        field.setProperty(TEST_PROP, true);
        for (var mob : testMobs(field, 2)) {
            mob.setBlockEverything(true);
            field.broadcastPacket(MobPool.mobAttackBlock(mob, P2_TEST_BLOCKED_ATTACKS));
        }
        broadcastWeatherText(field, "The Mirror of Lies reverses attacks. When the crack appears, face the attack.", MIRROR_NOTICE_MS);
        field.broadcastPacket(WillFieldPacket.beholderClear());
        field.broadcastPacket(MobPool.skillAction(will, TEST_START_ACTION, true, false));
        field.setProperty(BossConstants.WILL_FIELD_FAIL_KEY, false);
        prepareWillTest2StrikeSets(field, will);
    }

    private static void prepareWillTest2StrikeSets(Field field, Mob will) {
        for (int i = 0; i < WILL_P2_TEST_SETS; i++) {
            field.addEvent(EventManager.addEvent(() -> {
                setRandomReflection(field);
                createReflectedDownwardStrike(field, will.getTemplateId());
            }, WILL_P2_TEST_START_DELAY + i * WILL_P2_TEST_SET_PERIOD));
        }
        // the result once the last legs have landed
        int resultDelay = WILL_P2_TEST_START_DELAY + (WILL_P2_TEST_SETS - 1) * WILL_P2_TEST_SET_PERIOD
                + LEG_LAST_ROW_DELAY + LEG_HIT_DELAY + RESULT_MARGIN;
        field.addEvent(EventManager.addEvent(() -> finishWillTest2(field, will), resultDelay));
    }

    private static void setRandomReflection(Field field) {
        var reflection = Util.getRandomBool();
        field.setProperty(BossConstants.WILL_FIELD_P2_REFLECTED, reflection);
    }

    /** GMS: the moonlight effect, Will's break action and "Now's your chance!" (16:31:04.692); attacks back 12 s later. */
    private static void finishWillTest2(Field field, Mob will) {
        field.removeProperty(BossConstants.WILL_FIELD_P2_REFLECTED);
        boolean failed = Boolean.TRUE.equals(field.getProperty(BossConstants.WILL_FIELD_FAIL_KEY));
        field.removeProperty(BossConstants.WILL_FIELD_FAIL_KEY);
        if (failed) {
            broadcastWeatherText(field, "You have failed the Mirror of Lies test! Will should be vulnerable again in some time...");
            field.setProperty(RETRY_AT_PROP, System.currentTimeMillis() + CYCLE_MS);
            releaseTestMobs(field, 2);
            field.removeProperty(TEST_PROP);
            return;
        }
        field.broadcastPacket(WillFieldPacket.moonlightShowEffect());
        field.broadcastPacket(MobPool.mobAttackAction(will.getObjectId(), BREAK_ATTACK_ACTION, false));
        broadcastWeatherText(field, "Now's your chance! Attack Will while he's open!", CHANCE_NOTICE_MS);
        will.getHpTriggerBlockPercs().poll();
        field.broadcastPacket(WillFieldPacket.willTriggerBlockP2(will.getHpTriggerBlockPercs()));
        field.addEvent(EventManager.addEvent(() -> endChanceWindow(field, 2), CHANCE_WINDOW_MS));
    }

    /** The ids of a packet's legs run on through the fight. */
    private static int takeLegIds(Field field, int count) {
        int first = field.hasProperty(LEG_ID_PROP) ? (int) field.getProperty(LEG_ID_PROP) : 1;
        field.setProperty(LEG_ID_PROP, first + count);
        return first;
    }

    /**
     * Phase 1: the client places a strike set on the dimension of the Will named in the packet (GMS names the blue and
     * the purple Will, one set each), so a dummy's set goes out under the Will of its own dimension.
     */
    private static int strikeTemplateId(Mob caster, Field field) {
        if (BossConstants.getWillPhase(field.getId()) != 1 || caster.getPosition() == null) {
            return caster.getTemplateId();
        }
        int mode = Math.max(0, BossConstants.getWillMode(field.getId()));
        return isInBlueDimension(caster.getPosition()) ? BossConstants.willBlueP1(mode) : BossConstants.willPurpleP1(mode);
    }

    public static void createDownwardStrike(Mob mob, Field field, WillSkillType willAttack) {
        var pattern = WillLegPattern.random(WillLegPattern.STRIKE, BossConstants.getWillPhase(field.getId()));
        if (pattern == null) {
            return;
        }
        field.broadcastPacket(WillFieldPacket.useSkill(
                WillSkillPacket.downwardStrikes(
                        strikeTemplateId(mob, field),
                        willAttack,
                        pattern.getHitType(),
                        LEG_HIT_DELAY,
                        LEG_NEXT_DELAY,
                        new Rect(-LEG_HALF_WIDTH, LEG_TOP, LEG_HALF_WIDTH, LEG_BOTTOM),
                        pattern.strikes(takeLegIds(field, pattern.legCount()))
                )
        ));
    }

    public static void createReflectedDownwardStrike(Field field, int templateId) {
        boolean reflected = field.hasProperty(BossConstants.WILL_FIELD_P2_REFLECTED) && (boolean)field.getProperty(BossConstants.WILL_FIELD_P2_REFLECTED);
        var pattern = WillLegPattern.random(WillLegPattern.REFLECTED, BossConstants.getWillPhase(field.getId()));
        if (pattern == null) {
            return;
        }
        int half = reflected ? LEG_HALF_WIDTH : PLAIN_LEG_HALF_WIDTH;
        field.broadcastPacket(WillFieldPacket.useSkill(
                WillSkillPacket.reflectedDownwardStrikes(
                        templateId,
                        reflected,
                        pattern.getHitType(),
                        LEG_HIT_DELAY,
                        REFLECTED_LEG_NEXT_DELAY,
                        new Rect(-half, LEG_TOP, half, LEG_BOTTOM),
                        pattern.strikes(takeLegIds(field, pattern.legCount()))
                )
        ));
    }

    // Phase 3 ---------------------------------------------------------------------------------------------------------

    public static NarrowWeb newNarrowWeb(int id) {
        return (NarrowWeb) NARROW_WEBS[id].deepCopy();
    }

    public static int narrowWebCount() {
        return NARROW_WEBS.length;
    }

    public static void spawnNarrowWeb(Field field) {
        spawnNarrowWebs(field, 1);
    }

    public synchronized static void spawnNarrowWebs(Field field, int count) {
        long webMask = field.hasProperty(WEB_MASK_PROP) ? (long) field.getProperty(WEB_MASK_PROP) : 0;
        for (int i = 0; i < NARROW_WEBS.length && count > 0; i++) {
            if ((webMask & (1L << i)) == 0) {
                webMask |= 1L << i;
                field.spawnLife(newNarrowWeb(i), null);
                count--;
            }
        }
        field.setProperty(WEB_MASK_PROP, webMask);
    }

    public synchronized static boolean removeWeb(Field field, int webId) {
        for (var life : field.getLifes().values()) {
            if (life instanceof NarrowWeb web && web.getId() == webId) {
                field.removeLife(web);
                field.setProperty(WEB_MASK_PROP, (long) field.getProperty(WEB_MASK_PROP) & ~(1L << webId));
                return true;
            }
        }
        return false;
    }

    public static void tickMoonlight(Field field) {
        for (var chr : field.getChars()) {
            var bossInfo = chr.getBossInfo();
            if (!bossInfo.isMoonlightFor(field)) {
                bossInfo.startMoonlight(field);
            }
            bossInfo.addMoonlight(BossConstants.WILL_MOONLIGHT_STEP);
        }
    }

    public static void broadcastWeatherText(Field field, String weatherText) {
        broadcastWeatherText(field, weatherText, 7500);
    }

    public static void broadcastWeatherText(Field field, String weatherText, int durationMs) {
        field.broadcastPacket(WvsContext.weatherEffectNotice(WeatherEffNoticeType.BossWill, weatherText, durationMs));
    }

    public static void createInfection(Field field) {
        var eligibleChars = new HashSet<Char>();
        for (var chr : field.getChars()) {
            if (chr.getBossInfo().getWillInfection() == null && !chr.isDead()) {
                eligibleChars.add(chr);
            }
        }

        if (eligibleChars.size() == 0) {
            return;
        }

        var randomChr = Util.getRandomFromCollection(eligibleChars);
        createWillInfection(randomChr);
    }

    private static void createWillInfection(Char chr) {
        var field = chr.getField();
        var tsm = chr.getTemporaryStatManager();

        long curDamage = 0L;
        var will = field.getLifeByTemplateIds(BossConstants.WILL_P3, BossConstants.HARD_WILL_P3, BossConstants.EASY_WILL_P3);
        if (will instanceof Mob) {
            curDamage = ((Mob) will).getDamageDone(chr);
        }

        var infection = new WillInfection(true, chr.getId(), false, chr.getPosition().deepCopy(), curDamage);
        chr.getBossInfo().setWillInfection(infection);
        field.spawnLife(infection, null);

        var option = new Option(100, MobSkillID.BossWillAttack.getVal(), WillSkillType.Infection.getVal(), BossConstants.WILL_INFECTION_TIME);
        tsm.putCharacterStatValue(CharacterTemporaryStat.IndiePMdR, option);

        EventManager.addEvent(() -> checkWillInfectionDamage(chr), BossConstants.WILL_INFECTION_DAMAGE_CHECK_TIME, TimeUnit.SECONDS);
        EventManager.addFixedRateEvent(() -> field.broadcastPacket(
                WillFieldPacket.infectionAttack(infection)),
                BossConstants.WILL_INFECTION_INITIAL_DELAY,
                BossConstants.WILL_INFECTION_DELAY,
                13
        );
        EventManager.addEvent(() -> field.removeLife(infection), BossConstants.WILL_INFECTION_TIME, TimeUnit.SECONDS);
    }

    private static void checkWillInfectionDamage(Char chr) {
        var field = chr.getField();
        var infection = chr.getBossInfo().getWillInfection();
        var curDamage = infection.getDamageDone();

        var newDamage = 0L;
        var will = field.getLifeByTemplateIds(BossConstants.WILL_P3, BossConstants.HARD_WILL_P3, BossConstants.EASY_WILL_P3);
        if (will instanceof Mob) {
            newDamage = ((Mob) will).getDamageDone(chr);
        }

        if (newDamage == curDamage) {
            chr.die();
            infection.setPosition(chr.getPosition().deepCopy());
            field.broadcastPacket(WillFieldPacket.infectionTransform(infection));
            createInfection(field);
        }
    }

}
