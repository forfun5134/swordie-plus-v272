package net.swordie.ms.client.jobs.common;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.character.skills.SkillStat;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.constants.SkillConstants;
import net.swordie.ms.loaders.DataTable;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.instance.Instance;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

/**
 * 6th job Origin and Ascent skills (a 6th job book, ids x1500 and up). Their cast is a skill request that pays the
 * cooldown, and the hits that follow come in as attacks of the same id for the cast's updatableTime: those don't pay it
 * again (refusing them would drop the slashes and leave only the later hits). Other skills whose cast pays a cooldown
 * get the same window for their own hits.
 * <p>
 * Ascent skills (Skill.wz common/6thCount) also follow GMS in boss runs: the entry gives each that many uses, none of
 * them starting the cooldown (Out SIXTH_SKILL_COUNT; the client counts them down). Outside a boss run they only have
 * the Skill.wz cooldown.
 */
public final class SixthJobSkills {

    private static final int SIXTH_JOB_BOOK_DIGIT = 4;
    private static final int FIRST_ORIGIN_INDEX = 1500;
    private static final int SKILL_INDEX_RANGE = 10_000;
    private static final int FIRST_NON_JOB_SKILL = 400_000_000;
    /** how long the hits of a cast may come when the skill gives no updatableTime / ndTime */
    private static final int DEFAULT_CAST_MS = 10_000;
    /** same, for other skills whose cast pays the cooldown before its hits arrive (HEXA Cleave's daggers) */
    private static final int DEFAULT_OTHER_CAST_MS = 3_000;

    /** One character's 6th job state: the boss run's Ascent uses and the casts whose hits may still come. */
    public static final class State {
        private Object runInstance;
        private Map<Integer, Integer> usesLeft;
        private int takenFor;
        private final Map<Integer, Long> castUntil = new HashMap<>();

        /** Starts a run with these uses; false when that instance's run already started. */
        synchronized boolean startRun(Object instance, Map<Integer, Integer> counts) {
            if (usesLeft != null && runInstance == instance) {
                return false;
            }
            runInstance = instance;
            usesLeft = new HashMap<>(counts);
            return true;
        }

        /** Gives the instance's run these uses again, whether or not it already started. */
        synchronized void refill(Object instance, Map<Integer, Integer> counts) {
            runInstance = instance;
            usesLeft = new HashMap<>(counts);
        }

        /** Takes one use in the current instance: true when one was left. Leaving the run ends it. */
        synchronized boolean takeUse(Object currentInstance, int skillId) {
            takenFor = 0;
            if (usesLeft != null && runInstance != currentInstance) {
                usesLeft = null;
                runInstance = null;
                return false;
            }
            Integer left = usesLeft == null ? null : usesLeft.get(skillId);
            if (left == null || left <= 0) {
                return false;
            }
            usesLeft.put(skillId, left - 1);
            takenFor = skillId;
            return true;
        }

        /** Whether the last take was a use of this skill; the cast that took it asks once, so it is cleared. */
        synchronized boolean tookUse(int skillId) {
            boolean took = takenFor == skillId;
            takenFor = 0;
            return took;
        }

        synchronized void cast(int skillId, long until) {
            castUntil.put(skillId, until);
        }

        synchronized boolean inCast(int skillId, long now) {
            Long until = castUntil.get(skillId);
            return until != null && now <= until;
        }
    }

    /** resources/data/skill-holding-ms.tsv: how long a cast holds the caster still (the action's length). */
    private static final Supplier<Map<Integer, Integer>> HOLDING_MS = DataTable.cached("skill-holding-ms", t -> {
        Map<Integer, Integer> m = new HashMap<>();
        for (DataTable.Row r : t.rows()) {
            m.put(r.i("skill"), r.i("ms"));
        }
        return Map.copyOf(m);
    });

    private SixthJobSkills() {
    }

    /** The Holding time in ms of a cast of this skill, 0 when it doesn't hold the caster. */
    public static int holdingMs(int skillId) {
        return HOLDING_MS.get().getOrDefault(skillId, 0);
    }

    /** A 6th job book (job id ending in 4), Origin/Ascent range; not 5th job (400xxxxxx) or common (500xxxxxx). */
    public static boolean isOriginOrAscent(int skillId) {
        return (skillId / 10000) % 10 == SIXTH_JOB_BOOK_DIGIT && skillId % 10000 >= FIRST_ORIGIN_INDEX
                && skillId < FIRST_NON_JOB_SKILL;
    }

    /** The Origin skill of a 6th job book (the first of its Origin/Ascent range). */
    public static boolean isOrigin(int skillId) {
        return isOriginOrAscent(skillId) && skillId % SKILL_INDEX_RANGE == FIRST_ORIGIN_INDEX;
    }

    /**
     * A cast that went through: its hits may come for the skill's updatableTime (or ndTime). Origin/Ascent skills, and
     * any other skill whose cast has a cooldown.
     */
    public static void onCast(Char chr, int skillId, int slv) {
        boolean sixth = isOriginOrAscent(skillId);
        SkillInfo si = SkillData.getSkillInfoById(skillId);
        if (!sixth && (si == null || !si.hasCooltime())) {
            return;
        }
        int ms = 0;
        if (si != null && slv > 0) {
            ms = Math.max(si.getValue(SkillStat.updatableTime, slv), si.getValue(SkillStat.ndTime, slv));
        }
        int fallback = sixth ? DEFAULT_CAST_MS : DEFAULT_OTHER_CAST_MS;
        chr.getSixthJobState().cast(SkillConstants.getCorrectCooltimeSkillID(skillId),
                System.currentTimeMillis() + (ms > 0 ? ms : fallback));
    }

    /** Whether an attack of the skill is a hit of a cast that already paid. */
    public static boolean isCastHit(Char chr, int skillId) {
        return chr.getSixthJobState().inCast(SkillConstants.getCorrectCooltimeSkillID(skillId),
                System.currentTimeMillis());
    }

    /** A boss entry: the Char's Ascent skills get their uses for this run (once per run). */
    public static void onBossEntry(Char chr) {
        Instance instance = chr == null ? null : chr.getInstance();
        if (instance == null) {
            return;
        }
        Map<Integer, Integer> counts = ascentCounts(chr);
        if (counts.isEmpty() || !chr.getSixthJobState().startRun(instance, counts)) {
            return;
        }
        sendCounts(chr, counts);
    }

    /**
     * A boss waiting room entered inside a run: every Ascent skill gets its full uses back, as GMS refills them on each
     * entry. A waiting room outside an instance gives none, the run's instance grants them.
     */
    public static void onWaitingRoomEntry(Char chr) {
        Instance instance = chr.getInstance();
        if (instance == null) {
            return;
        }
        Map<Integer, Integer> counts = ascentCounts(chr);
        if (counts.isEmpty()) {
            return;
        }
        chr.getSixthJobState().refill(instance, counts);
        sendCounts(chr, counts);
    }

    /** An Ascent skill (or one of its hits) that has Skill.wz 6thCount uses in a boss run. */
    public static boolean hasRunUses(int skillId) {
        int id = SkillConstants.getCorrectCooltimeSkillID(skillId);
        return isOriginOrAscent(id) && SkillData.getSixthCount(id) > 0;
    }

    private static Map<Integer, Integer> ascentCounts(Char chr) {
        Map<Integer, Integer> counts = new HashMap<>();
        for (Skill skill : new ArrayList<>(chr.getSkills())) {
            int id = skill.getSkillId();
            if (!isOriginOrAscent(id)) {
                continue;
            }
            int count = SkillData.getSixthCount(id);
            if (count > 0 && chr.hasSkill(id)) {
                counts.put(id, count);
            }
        }
        return counts;
    }

    private static void sendCounts(Char chr, Map<Integer, Integer> counts) {
        chr.write(WvsContext.sixthSkillCount(counts));
        chr.write(WvsContext.sixthSkillCountOther(Collections.emptyMap()));
    }

    /** After SET_FIELD: a boss run's maps let the client count Ascent uses (and show them), other maps don't. */
    public static void onFieldEnter(Char chr, Field field) {
        Instance instance = chr.getInstance();
        boolean bossRun = instance != null && field.getInstance() == instance && instance.isBossRun();
        chr.write(WvsContext.bossFieldInfo(bossRun, field.getId()));
    }

    /**
     * A cast of the skill. In a boss run with uses left it takes one and is true (that cast has no cooldown); false once
     * they are spent and for any skill this doesn't count.
     */
    public static boolean useWithoutCooldown(Char chr, int skillId) {
        return chr.getSixthJobState().takeUse(chr.getInstance(), skillId);
    }

    /**
     * The same cast asked again (the cooldown check, then the cooldown start): the use it already took counts, and a
     * second one is taken only when the first ask never came.
     */
    public static boolean isFreeUse(Char chr, int skillId) {
        return chr.getSixthJobState().tookUse(skillId) || useWithoutCooldown(chr, skillId);
    }
}
