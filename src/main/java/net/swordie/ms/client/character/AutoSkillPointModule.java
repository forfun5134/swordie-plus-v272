package net.swordie.ms.client.character;

import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.constants.JobConstants;
import net.swordie.ms.constants.SkillConstants;
import net.swordie.ms.enums.Stat;
import net.swordie.ms.handlers.user.UserStatHandler;
import net.swordie.ms.loaders.DataTable;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.loaders.StringData;
import net.swordie.ms.loaders.containerclasses.SkillStringInfo;
import net.swordie.ms.scripts.ScriptManagerImpl;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Supplier;

/**
 * The skill window's SP Auto-Assign: with quest-ex record 26031 instantsp=1 (on for new characters) the server spends
 * the SP of every job advancement reached at each level up, job advancement and when it's turned on, in the order of
 * resources/data/auto-sp-order.tsv. The client flips it with USER_RUN_SCRIPT type 117; GMS turns it off at once and
 * asks a yes/no question before turning it on, like the AP toggle ({@link AutoAbilityModule}).
 */
public final class AutoSkillPointModule {
    public static final int QUEST_ID = 26031;
    public static final String KEY = "instantsp";
    public static final short RUN_SCRIPT_TOGGLE = 117;
    public static final String ASK_SCRIPT = "autoAssignSp";
    static final int CHAT_LISTED_SKILLS = 5;
    private static final int MASTERY_JOB_LEVEL = 4;
    private static final int HYPER_PASSIVE = 1;
    private static final int HYPER_ACTIVE = 2;
    static final String CHAT_PREFIX = "Auto-Assign allocated points and obtained the following skill: ";

    record Step(int skillId, int level) {
    }

    private static final Supplier<Map<Integer, List<Integer>>> HYPER_ORDER = DataTable.cached("auto-hyper-order", t -> {
        Map<Integer, List<Integer>> byJob = new HashMap<>();
        for (DataTable.Row r : t.rows()) {
            byJob.computeIfAbsent(r.i("job"), j -> new ArrayList<>()).add(r.i("skill"));
        }
        return byJob;
    });

    private static final Supplier<Map<Integer, List<Step>>> ORDER = DataTable.cached("auto-sp-order", t -> {
        Map<Integer, List<Step>> byJob = new HashMap<>();
        for (DataTable.Row r : t.rows()) {
            byJob.computeIfAbsent(r.i("job"), j -> new ArrayList<>()).add(new Step(r.i("skill"), r.i("level")));
        }
        return byJob;
    });

    private AutoSkillPointModule() {
    }

    public static boolean isOn(Char chr) {
        return AutoAbilityModule.isOn(chr, QUEST_ID, KEY);
    }

    public static void toggle(Char chr) {
        AutoAbilityModule.toggle(chr, QUEST_ID, KEY, ASK_SCRIPT);
    }

    /** Script autoAssignSp: the GMS question before turning it on; once on, the unspent SP is assigned at once. */
    public static void askEnable(ScriptManagerImpl sm, Char chr) {
        sm.setSpeakerID(AutoAbilityModule.SPEAKER);
        if (sm.sendAskYesNo("Would you like to enable the Auto-Assign option?\r\n"
                + "SP will be automatically assigned based on the current Job each time you level up.\r\n\r\n"
                + "#r* Points are auto-assigned to the 5 Hyper Passive Skills. The recommended Passive Skill may "
                + "change based on your character's level.")) {
            AutoAbilityModule.set(chr, QUEST_ID, KEY, true);
            assign(chr);
        }
    }

    /** New characters start with it on, as on GMS. */
    public static void setDefaultOn(Char chr) {
        AutoAbilityModule.setDefaultOn(chr, QUEST_ID, KEY);
    }

    public static void onLevelUp(Char chr) {
        if (isOn(chr)) {
            assign(chr);
        }
    }

    public static void onJobAdvance(Char chr) {
        onLevelUp(chr);
    }

    static void assign(Char chr) {
        int job = chr.getJob();
        List<Skill> touched = new ArrayList<>();
        List<Integer> learned = new ArrayList<>();
        List<Skill> hyper = new ArrayList<>();
        boolean spent = false;
        if (!JobConstants.isBeginnerJob(job) && !JobConstants.isZero(job)) {
            spent = spend(chr, touched, learned);
        }
        if (!JobConstants.isBeginnerJob(job)) {
            spendHyper(chr, hyper);
        }
        if (spent) {
            Map<Stat, Object> stats = new HashMap<>();
            stats.put(Stat.sp, JobConstants.isExtendSpJob(job)
                    ? chr.getAvatarData().getCharacterStat().getExtendSP()
                    : (short) chr.getAvatarData().getCharacterStat().getSp());
            chr.write(WvsContext.statChanged(chr, stats));
        }
        List<Skill> records = new ArrayList<>();
        for (Skill s : touched) {
            records.add(0, record(s));
        }
        chr.write(WvsContext.changeSkillRecordResult(records, chr.nextStatChangePoint()));
        List<Skill> hyperRecords = new ArrayList<>();
        for (Skill s : hyper) {
            hyperRecords.add(0, hyperRecord(s));
            learned.add(s.getSkillId());
        }
        chr.write(WvsContext.changeSkillRecordResult(hyperRecords, chr.nextStatChangePoint()));
        if (!learned.isEmpty()) {
            chr.write(WvsContext.message(MessagePacket.newSkillMessage(learned)));
        }
        touched.addAll(hyper);
        if (!touched.isEmpty()) {
            chr.chatMessage(chatLine(touched));
        }
        if (spent || !hyper.isEmpty()) {
            HyperBlink.onSkillsChanged(chr);
        }
    }

    /**
     * The Hyper Skill points the level gave and are left: each Hyper Active Skill at its reqLev, then the class's
     * passives of auto-hyper-order.tsv, actives first as GMS sends them.
     */
    static void spendHyper(Char chr, List<Skill> raised) {
        short level = chr.getLevel();
        int active = SkillConstants.getTotalActiveHyperSpByLevel(level) - chr.getSpentActiveHyperSkillSp();
        int passive = SkillConstants.getTotalPassiveHyperSpByLevel(chr, level) - chr.getSpentPassiveHyperSkillSp();
        if (active <= 0 && passive <= 0) {
            return;
        }
        List<SkillInfo> actives = new ArrayList<>();
        List<SkillInfo> passives = new ArrayList<>();
        for (Skill s : SkillData.getSkillsByJob((short) chr.getJob())) {
            SkillInfo si = SkillData.getSkillInfoById(s.getSkillId());
            if (si != null && si.getHyper() == HYPER_ACTIVE) {
                actives.add(si);
            } else if (si != null && si.getHyper() == HYPER_PASSIVE) {
                passives.add(si);
            }
        }
        Comparator<SkillInfo> byLevel = Comparator.comparingInt((SkillInfo si) -> SkillData.getReqLevel(si.getSkillId()))
                .thenComparingInt(SkillInfo::getSkillId);
        actives.sort(byLevel);
        passives.sort(byLevel);
        List<Integer> order = HYPER_ORDER.get().get((int) chr.getJob());
        List<Integer> passiveIds = order != null ? order : passives.stream().map(SkillInfo::getSkillId).toList();
        for (SkillInfo si : actives) {
            if (active > 0 && learnHyper(chr, si.getSkillId(), level, raised)) {
                active--;
            }
        }
        for (int id : passiveIds) {
            if (passive > 0 && learnHyper(chr, id, level, raised)) {
                passive--;
            }
        }
    }

    private static boolean learnHyper(Char chr, int skillId, short level, List<Skill> raised) {
        if (SkillData.getReqLevel(skillId) > level || chr.getSkillLevel(skillId) > 0) {
            return false;
        }
        Skill skill = chr.getSkill(skillId, true);
        if (skill == null) {
            return false;
        }
        chr.removeFromBaseStatCache(skill);
        skill.setCurrentLevel(1);
        chr.addToBaseStatCache(skill);
        chr.addSkill(skill);
        raised.add(skill);
        return true;
    }

    /** A Hyper Skill's record: GMS sends level 1 of master level 1. */
    private static Skill hyperRecord(Skill learned) {
        Skill shown = SkillData.getSkillDeepCopyById(learned.getSkillId());
        if (shown == null) {
            return learned;
        }
        shown.setCurrentLevel(learned.getCurrentLevel());
        shown.setMasterLevel(learned.getCurrentLevel());
        return shown;
    }

    /** Spends the SP of each job advancement reached; touched ends in the order the skills were last raised. */
    private static boolean spend(Char chr, List<Skill> touched, List<Integer> learned) {
        var cs = chr.getAvatarData().getCharacterStat();
        boolean extendSp = JobConstants.isExtendSpJob(chr.getJob());
        Map<Integer, Skill> raised = new LinkedHashMap<>();
        Set<Integer> newSkills = new LinkedHashSet<>();
        int reached = JobConstants.getJobLevel(chr.getJob());
        boolean spent = false;
        for (int jobLevel = 1; jobLevel <= reached; jobLevel++) {
            int sp = extendSp ? cs.getExtendSP().getSpByJobLevel((byte) jobLevel) : cs.getSp();
            if (sp <= 0) {
                continue;
            }
            int left = spend(chr, chr.getSpSkillsForJobLevel(jobLevel), sp, raised, newSkills);
            if (left == sp) {
                continue;
            }
            spent = true;
            if (extendSp) {
                cs.getExtendSP().setSpToJobLevel(jobLevel, left);
            } else {
                cs.setSp(left);
            }
        }
        touched.addAll(raised.values());
        learned.addAll(newSkills);
        return spent;
    }

    private static int spend(Char chr, List<Skill> skills, int sp, Map<Integer, Skill> raised, Set<Integer> newSkills) {
        Map<Integer, Skill> byId = new HashMap<>();
        for (Skill s : skills) {
            byId.put(s.getSkillId(), s);
        }
        List<Step> steps = steps(skills);
        while (sp > 0) {
            Step next = null;
            int cap = 0;
            for (Step step : steps) {
                Skill s = byId.get(step.skillId());
                if (s == null || !reqMet(chr, step.skillId())) {
                    continue;
                }
                cap = Math.min(step.level(), maxLevel(s));
                if (s.getCurrentLevel() < cap) {
                    next = step;
                    break;
                }
            }
            if (next == null) {
                break;
            }
            Skill current = byId.get(next.skillId());
            int from = current.getCurrentLevel();
            int to = Math.min(cap, from + sp);
            Skill updated = raise(chr, current, to);
            byId.put(updated.getSkillId(), updated);
            raised.remove(updated.getSkillId());
            raised.put(updated.getSkillId(), updated);
            if (from <= 0) {
                newSkills.add(updated.getSkillId());
            }
            sp -= to - from;
        }
        return sp;
    }

    /** The table's steps of the skills' jobs; a job without rows gets every skill to level 1, then each to its max. */
    static List<Step> steps(List<Skill> skills) {
        Set<Integer> jobs = new TreeSet<>();
        for (Skill s : skills) {
            jobs.add(s.getRootId());
        }
        List<Step> steps = new ArrayList<>();
        List<Skill> unlisted = new ArrayList<>();
        for (int job : jobs) {
            List<Step> rows = ORDER.get().get(job);
            if (rows != null) {
                steps.addAll(rows);
            } else {
                skills.stream().filter(s -> s.getRootId() == job).forEach(unlisted::add);
            }
        }
        unlisted.sort(Comparator.comparingInt(Skill::getSkillId));
        for (Skill s : unlisted) {
            steps.add(new Step(s.getSkillId(), 1));
        }
        for (Skill s : unlisted) {
            steps.add(new Step(s.getSkillId(), Integer.MAX_VALUE));
        }
        return steps;
    }

    private static boolean reqMet(Char chr, int skillId) {
        SkillInfo si = SkillData.getSkillInfoById(skillId);
        if (si == null || si.getReqSkills() == null) {
            return si != null;
        }
        for (Map.Entry<Integer, Integer> req : si.getReqSkills().entrySet()) {
            if (chr.getSkillLevel(req.getKey()) < req.getValue()) {
                return false;
            }
        }
        return true;
    }

    private static int maxLevel(Skill learned) {
        Skill data = SkillData.getSkillDeepCopyById(learned.getSkillId());
        return data == null ? learned.getMaxLevel() : UserStatHandler.spMaxLevel(data, learned);
    }

    /** Sets the skill (and the skills that share its level) as a skill-up request would. */
    private static Skill raise(Char chr, Skill learned, int level) {
        Skill skill = SkillData.getSkillDeepCopyById(learned.getSkillId());
        if (skill == null) {
            skill = learned;
        }
        skill.setCurrentLevel(level);
        for (int extraId : SkillConstants.getAutoLevelSkillsBySkillID(skill.getSkillId())) {
            Skill extra = chr.getSkill(extraId, true);
            if (extra != null) {
                extra.setCurrentLevel(level);
            }
        }
        chr.addSkill(skill);
        if (SkillConstants.isTimerSkill(skill.getSkillId()) && chr.getJobHandler() != null) {
            chr.getJobHandler().updateTimerSkill();
        }
        return skill;
    }

    /** The skill as the record shows it: GMS sends a master level only for 4th job skills (Skill.wz masterLevel). */
    private static Skill record(Skill raised) {
        SkillInfo si = SkillData.getSkillInfoById(raised.getSkillId());
        Skill shown = SkillData.getSkillDeepCopyById(raised.getSkillId());
        if (si == null || shown == null) {
            return raised;
        }
        shown.setCurrentLevel(raised.getCurrentLevel());
        shown.setMasterLevel(JobConstants.getJobLevel(si.getRootId()) >= MASTERY_JOB_LEVEL ? si.getMasterLevel() : 0);
        return shown;
    }

    /** GMS: the skills in the order they were last raised, the first five, then "...". */
    static String chatLine(List<Skill> touched) {
        StringBuilder sb = new StringBuilder(CHAT_PREFIX);
        for (int i = 0; i < touched.size(); i++) {
            if (i == CHAT_LISTED_SKILLS) {
                sb.append(", ...");
                break;
            }
            Skill s = touched.get(i);
            SkillStringInfo name = StringData.getSkillStringById(s.getSkillId());
            sb.append(i == 0 ? "" : ", ")
                    .append(name == null ? String.valueOf(s.getSkillId()) : name.getName())
                    .append(" Level ").append(s.getCurrentLevel());
        }
        return sb.toString();
    }
}
