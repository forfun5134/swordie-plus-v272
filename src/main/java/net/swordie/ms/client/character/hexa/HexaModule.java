package net.swordie.ms.client.character.hexa;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.challenger.ChallengerMissions;
import net.swordie.ms.client.character.erdalink.ErdaLinkModule;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.jobs.adventurer.warrior.Hero;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.HexaPacket;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.constants.HexaConstants;
import net.swordie.ms.constants.QuestConstants;
import net.swordie.ms.enums.ChatType;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.loaders.HexaCoreData;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.loaders.StringData;
import net.swordie.ms.loaders.containerclasses.SkillStringInfo;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.util.Util;
import net.swordie.orm.dao.HexaDao;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntFunction;

/**
 * HEXA Matrix (6th job): Sol Erda (quest record 1489: 0 = Sol Erda, 0exp = energy towards the next one), Sol Erda
 * Fragments (items), the job's skill/mastery/boost/common nodes and the HEXA Stat nodes.
 * <p>
 * The cores are kept per character (hexa_skills, hexa_stats) whatever the job; only the current job's cores are sent
 * and can be enhanced, so a reborn character that picks the same class again finds its cores as it left them.
 * Mechanics ported from the reference tree's UserHandler.handleHexaMatrixOperationRequest.
 */
public final class HexaModule {

    private static final Logger log = LogManager.getLogger(HexaModule.class);

    public static final HexaDao DAO = new HexaDao();
    static final String SIXTH_JOB_DONE = "The 6th Job Advancement has been completed.";
    static final String ORIGIN_OBTAINED = "%s skill obtained. Please check the Skill window.";

    // HEXA_MATRIX_OPERATION types

    private HexaModule() {
    }

    // ------------------------------------------------------------------------------------------------- 6th job

    public static boolean hasSixthJob(Char chr) {
        return chr.getQuestManager() != null && chr.getQuestManager().hasQuestCompleted(HexaConstants.SIXTH_JOB_QUEST);
    }

    /**
     * The 6th job at level 260 after the 5th, with the job's Origin skill node active (as the advancement gives it).
     * There is no scripted 6th job questline here, so this is the only way in. A reborn character that comes back
     * to 260 as another class gets that class's Origin node the same way.
     */
    public static void unlockSixthJob(Char chr) {
        var qm = chr.getQuestManager();
        int job = chr.getJob();
        if (chr.getLevel() < HexaConstants.SIXTH_JOB_LEVEL) {
            return;
        }
        if (!qm.hasQuestCompleted(QuestConstants.FIFTH_JOB_QUEST)
                || !HexaCoreData.hasJobCores(job) && !ErdaLinkModule.usesErdaLink(job)) {
            if (!hasSixthJob(chr)) {
                log.info(String.format("No 6th job for %s (job %d): 5th job done %b, HEXA cores %b, Erda Link %b",
                        chr.getName(), job, qm.hasQuestCompleted(QuestConstants.FIFTH_JOB_QUEST),
                        HexaCoreData.hasJobCores(job), ErdaLinkModule.usesErdaLink(job)));
            }
            return;
        }
        boolean first = !hasSixthJob(chr);
        if (first) {
            if (!qm.completeQuest(HexaConstants.SIXTH_JOB_QUEST, false)) {
                // 1488 has no quest data in the v265 files: mark it completed directly
                Quest q = qm.getQuestById(HexaConstants.SIXTH_JOB_QUEST);
                if (q == null) {
                    q = new Quest(HexaConstants.SIXTH_JOB_QUEST, QuestStatus.Completed);
                    qm.addQuest(q);
                }
                q.setStatus(QuestStatus.Completed);
                q.setCompletedTime(FileTime.currentTime());
                chr.write(WvsContext.message(MessagePacket.questRecordMessage(q)));
            }
        }
        if (ErdaLinkModule.usesErdaLink(job)) {
            ErdaLinkModule.unlock(chr, first);
            return;
        }
        if (chr.getHexaSkills().stream().anyMatch(hs -> HexaCoreData.isJobCore(job, hs.getCoreId()))) {
            if (first) {
                chr.write(HexaPacket.skillUpdate(jobSkills(chr), true));
            }
            return;
        }
        int origin = HexaCoreData.getJobCores(job).stream()
                .filter(id -> id / 10_000_000 == HexaCoreData.SKILL_CORE).findFirst().orElse(0);
        HexaCoreData.SkillCore originCore = origin == 0 ? null : putNode(chr, origin, 1);
        chr.write(HexaPacket.skillUpdate(jobSkills(chr), true));
        if (originCore != null) {
            applyNodeSkills(chr, originCore, 1);
        }
        if (first) {
            chr.write(WvsContext.message(MessagePacket.systemMessage(SIXTH_JOB_DONE)));
            SkillStringInfo name = originCore == null || originCore.connectSkills.isEmpty() ? null
                    : StringData.getSkillStringById(originCore.connectSkills.get(0));
            if (name != null) {
                chr.write(WvsContext.message(MessagePacket.systemMessage(String.format(ORIGIN_OBTAINED, name.getName()))));
            }
        }
        log.info("6th job Origin node for " + chr.getName() + " (job " + job + ")");
    }

    public static void onLogin(Char chr) {
        chr.write(HexaPacket.matrixInformation());
        try {
            restoreNodeSkills(chr);
        } catch (RuntimeException e) { // a bad node record must not stop the login (Char.login runs this inline)
            log.error("HEXA node skill restore failed for " + chr.getName(), e);
        }
    }

    /** Gives back the skills of the job's learned nodes that the character's skill record lacks or holds lower */
    public static void restoreNodeSkills(Char chr) {
        int job = chr.getJob();
        Map<HexaCoreData.SkillCore, Integer> learned = new LinkedHashMap<>();
        for (HexaSkill hs : new ArrayList<>(chr.getHexaSkills())) {
            HexaCoreData.SkillCore core = HexaCoreData.getSkillCore(hs.getCoreId());
            if (core != null && hs.getLevel() > 0 && HexaCoreData.isJobCore(job, core.id)) {
                learned.put(core, Math.min(core.maxLevel, hs.getLevel()));
            }
        }
        restoreNodeSkills(chr, learned);
    }

    /** learned: node -> its level. A skill listed by more than one node gets the highest of their levels, and a held
     * skill is only ever raised */
    static void restoreNodeSkills(Char chr, Map<HexaCoreData.SkillCore, Integer> learned) {
        Map<Integer, Skill> best = new LinkedHashMap<>();
        for (Map.Entry<HexaCoreData.SkillCore, Integer> e : learned.entrySet()) {
            HexaCoreData.SkillCore core = e.getKey();
            int level = e.getValue();
            for (int skillId : nodeSkillIds(core)) {
                Skill known = best.get(skillId);
                if (known != null && known.getCurrentLevel() >= level) {
                    continue;
                }
                Skill skill = nodeSkill(core, skillId, level);
                if (skill != null) {
                    best.put(skillId, skill);
                }
            }
        }
        List<Skill> missing = new ArrayList<>();
        for (Skill skill : best.values()) {
            Skill held = chr.getSkill(skill.getSkillId());
            if (held == null || held.getCurrentLevel() < skill.getCurrentLevel()) {
                missing.add(skill);
            }
        }
        if (!missing.isEmpty()) {
            log.info("Restored " + missing.size() + " HEXA node skill(s) for " + chr.getName());
            chr.addSkills(missing);
        }
    }

    // ------------------------------------------------------------------------------------------------- Sol Erda

    /** GMS keeps only the keys it has set: a character's first energy before any Sol Erda gives "0exp=20" */
    private static Quest getSolErdaQuest(Char chr) {
        return chr.getQuestManager().getOrCreateExRecord(HexaConstants.SOL_ERDA_QUEST);
    }

    public static int getSolErda(Char chr) {
        return getSolErdaQuest(chr).getIntProperty("0");
    }

    public static int getSolErdaMax(Char chr) {
        return HexaCoreData.getSolErdaSlotMax(chr.getLevel());
    }

    public static void addSolErda(Char chr, int amount) {
        Quest q = getSolErdaQuest(chr);
        int max = HexaCoreData.getSolErdaSlotMax(chr.getLevel());
        q.setProperty("0", Math.max(0, Math.min(max, q.getIntProperty("0") + amount)));
        sendRecord(chr, q);
    }

    /** Sol Erda energy: every gauge-full (1000) becomes a Sol Erda, up to what the level allows */
    public static void addSolErdaEnergy(Char chr, int energy) {
        if (energy <= 0) {
            return;
        }
        int gained = storeSolErdaEnergy(chr, energy);
        chr.chatMessage(ChatType.SystemNotice, gained > 0
                ? String.format("You gained %d Sol Erda energy and %d Sol Erda.", energy, gained)
                : String.format("You gained %d Sol Erda energy.", energy));
    }

    /**
     * Sets 0 (only when Sol Erda was gained), then 0exp, sending the record after each key that changed it, as GMS
     * does (one use from no record: "0=1", then "0=1;0exp=0"). @return the Sol Erda gained
     */
    private static int storeSolErdaEnergy(Char chr, int energy) {
        Quest q = getSolErdaQuest(chr);
        int gauge = HexaCoreData.getSolErdaGaugeMax();
        int max = HexaCoreData.getSolErdaSlotMax(chr.getLevel());
        long total = (long) q.getIntProperty("0exp") + energy;
        int gained = (int) (total / gauge);
        int solErda = q.getIntProperty("0");
        if (solErda + gained >= max) {
            gained = Math.max(0, max - solErda);
            total = solErda + gained >= max ? 0 : total % gauge;
        } else {
            total %= gauge;
        }
        if (gained > 0) {
            q.setProperty("0", solErda + gained);
            sendRecord(chr, q);
        }
        String before = q.getQRValue();
        q.setProperty("0exp", (int) total);
        if (!before.equals(q.getQRValue())) {
            sendRecord(chr, q);
        }
        return gained;
    }

    private static void sendRecord(Char chr, Quest q) {
        chr.write(WvsContext.message(MessagePacket.questRecordExMessage(q)));
    }

    /** Picking up or using a Sol Erda energy item; @return whether it was one */
    public static boolean useEnergyItem(Char chr, int itemId, int quantity) {
        int energy = HexaConstants.getSolErdaEnergy(itemId);
        if (energy <= 0) {
            return false;
        }
        addSolErdaEnergy(chr, energy * Math.max(1, quantity));
        return true;
    }

    /**
     * The client's "how many?" box for Sol Erda energy items (In ITEM_USE_COUNT_REQUEST): uses up to count of them,
     * but no more than it takes to fill Sol Erda, so none are wasted. Contributed by Dapsy (from the Discord).
     * Every outcome ends with HEXA_MATRIX_ITEM_USE_RESULT, which unlocks the client and shows its own line.
     */
    public static void useEnergyItems(Char chr, int itemId, int count) {
        int energy = HexaConstants.getSolErdaEnergy(itemId);
        if (energy <= 0) {
            log.warn(chr.getName() + " used " + count + " of item " + itemId + " (not Sol Erda energy): ignored");
            chr.write(HexaPacket.itemUseResult(SolErdaItemUseResult.FAILED, 0));
            return;
        }
        if (!hasSixthJob(chr)) {
            chr.write(HexaPacket.itemUseResult(SolErdaItemUseResult.NO_SIXTH_JOB, 0));
            return;
        }
        int owned = chr.getInventories().stream().flatMap(inv -> inv.getItems().stream())
                .filter(i -> i.getItemId() == itemId).mapToInt(Item::getQuantity).sum();
        if (owned <= 0 || count <= 0) {
            chr.write(HexaPacket.itemUseResult(SolErdaItemUseResult.FAILED, 0));
            return;
        }
        Quest q = getSolErdaQuest(chr);
        int uses = energyItemsToUse(q.getIntProperty("0"), q.getIntProperty("0exp"),
                HexaCoreData.getSolErdaSlotMax(chr.getLevel()), HexaCoreData.getSolErdaGaugeMax(), energy, Math.min(count, owned));
        if (uses <= 0) {
            chr.write(HexaPacket.itemUseResult(SolErdaItemUseResult.SOL_ERDA_FULL, 0));
            return;
        }
        chr.consumeItem(itemId, uses, false);
        storeSolErdaEnergy(chr, energy * uses);
        chr.write(HexaPacket.itemUseResult(SolErdaItemUseResult.SUCCESS, energy * uses));
    }

    /**
     * @return how many energy items to use: the ones asked for, but only as many as it takes to fill Sol Erda
     * (max Sol Erda, each worth gauge energy), never fewer than 0
     */
    static int energyItemsToUse(int solErda, int gaugeExp, int max, int gauge, int energy, int asked) {
        if (asked <= 0 || energy <= 0 || solErda >= max) {
            return 0;
        }
        long missing = (long) (max - solErda) * gauge - gaugeExp;
        long needed = (missing + energy - 1) / energy;
        return (int) Math.max(0, Math.min(asked, needed));
    }

    /**
     * !maxskills: every HEXA skill node of the character's job at its max level (unlocking the 6th job first if the
     * character qualifies). @return the nodes set, or -1 if the character can't have the 6th job.
     * Contributed by Dapsy (from the Discord).
     */
    public static int maxAllNodes(Char chr) {
        int job = chr.getJob();
        if (ErdaLinkModule.usesErdaLink(job) || !HexaCoreData.hasJobCores(job)) {
            return -1;
        }
        if (!hasSixthJob(chr)) {
            unlockSixthJob(chr);
            if (!hasSixthJob(chr)) {
                return -1;
            }
        }
        int set = 0;
        for (int coreId : HexaCoreData.getJobCores(job)) {
            HexaCoreData.SkillCore core = HexaCoreData.getSkillCore(coreId);
            if (core != null && getNodeLevel(chr, coreId) < core.maxLevel) {
                setNodeLevel(chr, coreId, core.maxLevel);
                set++;
            }
        }
        // a node already at its max keeps its level but not always its skills (a test character back on this class
        // had them dropped as another class's): give those back now, not at the next login
        restoreNodeSkills(chr);
        chr.write(HexaPacket.skillUpdate(chr));
        return set;
    }

    /** @return the Sol Erda Fragments the job's HEXA skill nodes took to reach their levels (the Origin node starts free) */
    public static int fragmentsSpent(Char chr) {
        int spent = 0;
        for (HexaSkill hs : jobSkills(chr)) {
            HexaCoreData.SkillCore core = HexaCoreData.getSkillCore(hs.getCoreId());
            if (core == null || hs.getLevel() <= 0) {
                continue;
            }
            int nodeType = core.getCategory() - 1;
            if (core.getCategory() != HexaCoreData.SKILL_CORE) {
                spent += known(HexaConstants.getActivateFragments(nodeType, core.subType));
            }
            for (int level = 1; level < hs.getLevel(); level++) {
                spent += known(HexaConstants.getUpgradeFragments(nodeType, core.subType, level));
            }
        }
        return spent;
    }

    private static int known(int cost) {
        return cost == Integer.MAX_VALUE ? 0 : cost;
    }

    public static long getFragments(Char chr) {
        long total = 0;
        for (int id : HexaConstants.SOL_ERDA_FRAGMENTS) {
            total += chr.getInventories().stream().flatMap(inv -> inv.getItems().stream())
                    .filter(i -> i.getItemId() == id).mapToLong(Item::getQuantity).sum();
        }
        return total;
    }

    /** Sol Erda Fragments of every kind the client counts (HexaConstants.SOL_ERDA_FRAGMENTS), in that order */
    public static void takeFragments(Char chr, int amount) {
        int need = amount;
        for (int id : HexaConstants.SOL_ERDA_FRAGMENTS) {
            int have = chr.getInventories().stream().flatMap(inv -> inv.getItems().stream())
                    .filter(i -> i.getItemId() == id).mapToInt(Item::getQuantity).sum();
            int take = Math.min(have, need);
            if (take > 0) {
                chr.consumeItem(id, take);
                need -= take;
            }
            if (need <= 0) {
                return;
            }
        }
    }

    /** @return whether the cost could be paid (it is paid if so) */
    private static boolean pay(Char chr, int solErda, int fragments) {
        int haveErda = getSolErda(chr);
        long haveFragments = getFragments(chr);
        if (solErda > haveErda || fragments > haveFragments) {
            chr.chatMessage(ChatType.SystemNotice, String.format("Not enough Sol Erda (%d/%d) or Sol Erda Fragments "
                    + "(%d/%d).", haveErda, solErda, haveFragments, fragments));
            return false;
        }
        takeFragments(chr, fragments);
        addSolErda(chr, -solErda);
        return true;
    }

    // ------------------------------------------------------------------------------------------------- nodes

    private static HexaSkill getSkill(Char chr, int coreId) {
        return chr.getHexaSkills().stream().filter(hs -> hs.getCoreId() == coreId).findFirst().orElse(null);
    }

    /**
     * The level a cast of a skill the character has no record of goes at: a HEXA-boosted skill (5000610xx) at its
     * boost node's level, a mastery node's skill (HEXA Dominion) at the node's; at most the level the client sent,
     * 0 when it has neither.
     */
    public static int boostedCastLevel(Char chr, int skillId, int sentLevel) {
        if (chr == null || sentLevel <= 0) {
            return 0;
        }
        if (!net.swordie.ms.constants.SkillConstants.isHexaBoostSkill(skillId)) {
            return masteryCastLevel(chr, skillId, sentLevel);
        }
        Skill boosted = getBoostedSkill(chr, skillId);
        return boosted == null ? 0 : Math.min(sentLevel, boosted.getCurrentLevel());
    }

    /**
     * A HEXA-boosted skill (5000610xx, the client casts it in place of the boost core's 5th job skill) as a skill at
     * the level of the core's skill the character learned; not kept or sent. Null without that core.
     */
    public static Skill getBoostedSkill(Char chr, int skillId) {
        int level = HexaCoreData.getBoostedSkillSources(skillId).stream().mapToInt(chr::getSkillLevel).max().orElse(0);
        Skill skill = level <= 0 ? null : SkillData.getSkillDeepCopyById(skillId);
        if (skill == null) {
            return null;
        }
        skill.setCurrentLevel(Math.min(level, skill.getMaxLevel()));
        skill.setMasterLevel(skill.getMaxLevel());
        return skill;
    }

    /**
     * The level of a skill a node of the job lists without giving it (connectSkillForDesc: HEXA Groundbreaker and HEXA
     * Storm Break with the Zero node 20000038): the skill's own record when it has one, else the highest such node's
     * among the nodes loaded at login (0 when none are).
     */
    public static int listedSkillLevel(Char chr, int skillId) {
        int own = chr.getSkillLevel(skillId);
        if (own > 0) {
            return own;
        }
        return chr.getLoadedHexaSkills().stream().filter(hs -> hs.getLevel() > 0).mapToInt(hs -> {
            HexaCoreData.SkillCore core = HexaCoreData.getSkillCore(hs.getCoreId());
            boolean lists = core != null && core.descSkills.contains(skillId) && HexaCoreData.isJobCore(chr.getJob(), core.id);
            return lists ? Math.min(core.maxLevel, hs.getLevel()) : 0;
        }).max().orElse(0);
    }

    /**
     * A learned mastery node's skill (HEXA Dominion) cast without a skill record: the level the node loaded at login
     * holds, at most the one sent.
     */
    private static int masteryCastLevel(Char chr, int skillId, int sentLevel) {
        return chr.getLoadedHexaSkills().stream().filter(hs -> hs.getLevel() > 0).mapToInt(hs -> {
            HexaCoreData.SkillCore core = HexaCoreData.getSkillCore(hs.getCoreId());
            boolean owns = core != null && core.getCategory() == HexaCoreData.MASTERY_CORE
                    && core.connectSkills.contains(skillId);
            return owns ? Math.min(sentLevel, Math.min(core.maxLevel, hs.getLevel())) : 0;
        }).max().orElse(0);
    }

    public static int getNodeLevel(Char chr, int coreId) {
        HexaSkill hs = getSkill(chr, coreId);
        return hs == null ? 0 : hs.getLevel();
    }

    /** Sets a node's level and gives its skills that level */
    public static void setNodeLevel(Char chr, int coreId, int level) {
        HexaCoreData.SkillCore core = putNode(chr, coreId, level);
        if (core != null) {
            applyNodeSkills(chr, core, level);
        }
    }

    /** Sets the node's level without its skills; @return its core, null when the data has none */
    private static HexaCoreData.SkillCore putNode(Char chr, int coreId, int level) {
        HexaCoreData.SkillCore core = HexaCoreData.getSkillCore(coreId);
        if (core == null) {
            return null;
        }
        HexaSkill hs = getSkill(chr, coreId);
        if (hs == null) {
            hs = new HexaSkill(coreId, level);
            chr.getHexaSkills().add(hs);
        } else {
            hs.setLevel(level);
        }
        return core;
    }

    // Final Blade attacks at the HEXA Beam Blade node's level; no node names it, so GMS lists no record for it
    private static final Map<Integer, List<Integer>> CAST_IN_PLACE = Map.of(Hero.HEXA_BEAM_BLADE, List.of(Hero.FINAL_BLADE));

    /** The node's skills and the skills the client casts in place of one of them */
    static List<Integer> nodeSkillIds(HexaCoreData.SkillCore core) {
        List<Integer> ids = new ArrayList<>(core.connectSkills);
        for (int skillId : core.connectSkills) {
            ids.addAll(CAST_IN_PLACE.getOrDefault(skillId, List.of()));
        }
        return ids;
    }

    private static void applyNodeSkills(Char chr, HexaCoreData.SkillCore core, int level) {
        List<Skill> skills = new ArrayList<>();
        for (int skillId : nodeSkillIds(core)) {
            Skill skill = nodeSkill(core, skillId, Math.min(core.maxLevel, level));
            if (skill != null) {
                skills.add(skill);
            }
        }
        if (!skills.isEmpty()) {
            chr.addSkills(skills);
        }
    }

    private static Skill nodeSkill(HexaCoreData.SkillCore core, int skillId, int level) {
        Skill skill = SkillData.getSkillDeepCopyById(skillId);
        if (skill == null) {
            log.warn("HEXA core " + core.id + " names skill " + skillId + ", which the data doesn't have");
            return null;
        }
        skill.setCurrentLevel(level);
        skill.setMasterLevel(core.maxLevel);
        skill.setMaxLevel(core.maxLevel);
        return skill;
    }

    private static HexaStat getStat(Char chr, int coreId) {
        return chr.getHexaStats().stream().filter(hs -> hs.getCoreId() == coreId).findFirst().orElse(null);
    }

    // ------------------------------------------------------------------------------------------------- requests

    public static void handleOperation(Char chr, InPacket inPacket) {
        int type = inPacket.decodeInt();
        if (!hasSixthJob(chr)) {
            chr.dispose();
            return;
        }
        HexaOperation op = HexaOperation.getByVal(type);
        if (op == null) {
            chr.write(HexaPacket.message(HexaMessage.done(type)));
            chr.dispose();
            return;
        }
        switch (op) {
            case ActivateNode -> activateNode(chr, inPacket.decodeInt());
            case EnhanceNode -> {
                int coreId = inPacket.decodeInt();
                int fromLevel = inPacket.decodeInt();
                int toLevel = inPacket.decodeInt();
                inPacket.decodeInt(); // the Sol Erda the client worked out
                inPacket.decodeInt(); // the fragments the client worked out
                enhanceNode(chr, coreId, fromLevel, toLevel);
            }
            case ActivateStat -> {
                int coreId = inPacket.decodeInt();
                int[] types = {inPacket.decodeInt(), inPacket.decodeInt(), inPacket.decodeInt()};
                activateStat(chr, coreId, types);
            }
            case EnhanceStat -> enhanceStat(chr, inPacket.decodeInt());
            case SaveToSubSlot -> saveToSubSlot(chr, inPacket.decodeInt());
            case SetUsingSlot -> {
                int coreId = inPacket.decodeInt();
                setUsingSlot(chr, coreId, inPacket.decodeInt());
            }
            case ResetStat -> resetStat(chr, inPacket.decodeInt());
            case ChangeStat -> {
                long meso = inPacket.decodeLong();
                int count = inPacket.decodeInt();
                List<int[]> changes = new ArrayList<>();
                for (int i = 0; i < count; i++) {
                    changes.add(new int[]{inPacket.decodeInt(), inPacket.decodeInt(), inPacket.decodeInt(),
                            inPacket.decodeInt()});
                }
                changeStats(chr, meso, changes);
            }
            default -> chr.write(HexaPacket.message(HexaMessage.done(type))); // nothing kept server side
        }
        ChallengerMissions.checkSeasonal(chr);
        chr.dispose();
    }

    private static void activateNode(Char chr, int coreId) {
        HexaCoreData.SkillCore core = HexaCoreData.getSkillCore(coreId);
        if (core == null || !HexaCoreData.isJobCore(chr.getJob(), coreId) || getNodeLevel(chr, coreId) > 0
                || ErdaLinkModule.usesErdaLink(chr.getJob())) {
            chr.write(HexaPacket.activationResult(false));
            return;
        }
        int nodeType = core.getCategory() - 1;
        if (!pay(chr, HexaConstants.getActivateSolErda(nodeType, core.subType),
                HexaConstants.getActivateFragments(nodeType, core.subType))) {
            chr.write(HexaPacket.activationResult(false));
            return;
        }
        setNodeLevel(chr, coreId, 1);
        chr.write(HexaPacket.skillUpdate(chr));
        chr.write(HexaPacket.message(HexaMessage.activated(HexaOperation.ActivateNode, coreId)));
        chr.write(HexaPacket.activationResult(true));
    }

    private static void enhanceNode(Char chr, int coreId, int fromLevel, int toLevel) {
        HexaCoreData.SkillCore core = HexaCoreData.getSkillCore(coreId);
        int level = getNodeLevel(chr, coreId);
        if (core == null || level == 0 || level != fromLevel || toLevel <= level || toLevel > core.maxLevel
                || !HexaCoreData.isJobCore(chr.getJob(), coreId) || ErdaLinkModule.usesErdaLink(chr.getJob())) {
            return;
        }
        int nodeType = core.getCategory() - 1;
        int solErda = 0;
        int fragments = 0;
        for (int i = level; i < toLevel; i++) {
            solErda += HexaConstants.getUpgradeSolErda(nodeType, core.subType, i);
            fragments += HexaConstants.getUpgradeFragments(nodeType, core.subType, i);
        }
        if (!pay(chr, solErda, fragments)) {
            return;
        }
        setNodeLevel(chr, coreId, toLevel);
        chr.write(HexaPacket.skillUpdate(chr));
        chr.write(HexaPacket.message(HexaMessage.enhanced(HexaOperation.EnhanceNode, coreId, toLevel)));
    }

    private static void activateStat(Char chr, int coreId, int[] types) {
        HexaCoreData.StatCore core = HexaCoreData.getStatCore(coreId);
        int[] unlock = HexaConstants.getStatCoreUnlock(coreId);
        boolean valid = core != null && unlock != null && getStat(chr, coreId) == null && chr.getLevel() >= core.reqLevel
                && (core.reqCore == 0 || getStat(chr, core.reqCore) != null)
                && types[0] != types[1] && types[0] != types[2] && types[1] != types[2];
        for (int t : types) {
            valid &= t >= 0 && t < HexaConstants.STAT_TYPES;
        }
        if (!valid || !pay(chr, unlock[1], unlock[2])) {
            chr.write(HexaPacket.activationResult(false));
            return;
        }
        HexaStat stat = new HexaStat(coreId);
        for (int i = 0; i < 3; i++) {
            stat.setType(i, types[i]);
        }
        chr.getHexaStats().add(stat);
        if (!chr.hasSkill(HexaConstants.HEXA_STAT_SKILL)) {
            chr.addSkill(HexaConstants.HEXA_STAT_SKILL, 1, 1);
        }
        chr.write(HexaPacket.statUpdate(chr));
        chr.write(HexaPacket.message(HexaMessage.activated(HexaOperation.ActivateStat, coreId)));
        chr.write(HexaPacket.activationResult(true));
    }

    private static void enhanceStat(Char chr, int coreId) {
        HexaCoreData.StatCore core = HexaCoreData.getStatCore(coreId);
        HexaStat stat = getStat(chr, coreId);
        if (core == null || stat == null || stat.getTotalLevel() >= core.maxLevel) {
            return;
        }
        int mainLevel = stat.getLevel(0);
        int idx = Math.min(mainLevel, HexaConstants.STAT_UPGRADE_FRAGMENTS.length - 1);
        if (!pay(chr, HexaConstants.STAT_UPGRADE_SOL_ERDA[idx], HexaConstants.STAT_UPGRADE_FRAGMENTS[idx])) {
            return;
        }
        // the main stat gets the level with its level's chance, otherwise one of the additional stats
        int target;
        double weight = mainLevel < HexaConstants.STAT_MAIN_WEIGHT.length ? HexaConstants.STAT_MAIN_WEIGHT[mainLevel] : 0;
        if (mainLevel < HexaConstants.STAT_MAX_LEVEL && Util.succeedProp((int) Math.round(weight * 100))) {
            target = 0;
        } else {
            List<Integer> options = new ArrayList<>();
            for (int i = 1; i < 3; i++) {
                if (stat.getLevel(i) < HexaConstants.STAT_MAX_LEVEL) {
                    options.add(i);
                }
            }
            target = options.isEmpty() ? 0 : options.get(Util.getRandom(options.size() - 1));
        }
        stat.setLevel(target, Math.min(HexaConstants.STAT_MAX_LEVEL, stat.getLevel(target) + 1));
        chr.write(HexaPacket.statUpdate(chr));
        chr.write(HexaPacket.message(HexaMessage.enhanced(HexaOperation.EnhanceStat, coreId, stat.getLevel(target))));
    }

    /** The client sends it only for a node at its max level (272 0x142d6b6e0, code 0xb below it) */
    private static void saveToSubSlot(Char chr, int coreId) {
        HexaCoreData.StatCore core = HexaCoreData.getStatCore(coreId);
        HexaStat stat = getStat(chr, coreId);
        if (core == null || stat == null || stat.getTotalLevel() < core.maxLevel) {
            return;
        }
        stat.saveToSubSlot();
        chr.write(HexaPacket.statUpdate(chr));
        chr.write(HexaPacket.message(HexaMessage.done(HexaOperation.SaveToSubSlot.getVal())));
    }

    /** The sub slot only once saved (272 0x142d6b7b0, code 0xc for an empty slot) */
    private static void setUsingSlot(Char chr, int coreId, int slot) {
        HexaStat stat = getStat(chr, coreId);
        if (stat == null || !stat.canUse(slot)) {
            return;
        }
        stat.setUsingSlot(slot);
        chr.write(HexaPacket.statUpdate(chr));
        chr.write(HexaPacket.message(HexaMessage.done(HexaOperation.SetUsingSlot.getVal())));
    }

    private static void resetStat(Char chr, int coreId) {
        HexaStat stat = getStat(chr, coreId);
        if (stat == null || chr.getMoney() < HexaConstants.STAT_RESET_MESO) {
            return;
        }
        chr.deductMoney(HexaConstants.STAT_RESET_MESO);
        for (int i = 0; i < 3; i++) {
            stat.setLevel(i, 0);
        }
        chr.write(HexaPacket.statUpdate(chr));
        chr.write(HexaPacket.message(HexaMessage.done(HexaOperation.ResetStat.getVal())));
    }

    /** {core, main type, additional type, additional type} per node */
    private static void changeStats(Char chr, long meso, List<int[]> changes) {
        List<int[]> applied = new ArrayList<>();
        long charge = statChangeCharge(core -> getStat(chr, core), changes, meso, applied);
        if (meso < 0 || charge > meso) {
            log.warn("HEXA stat change of char {} asked {} meso, charged {}", chr.getId(), meso, charge);
        }
        if (chr.getMoney() < charge) {
            return;
        }
        for (int[] change : applied) {
            HexaStat stat = getStat(chr, change[0]);
            for (int i = 0; i < 3; i++) {
                int t = change[i + 1];
                if (t >= 0 && t < HexaConstants.STAT_TYPES) {
                    stat.setType(i, t);
                }
            }
        }
        if (charge > 0) {
            chr.deductMoney(charge);
        }
        chr.write(HexaPacket.statUpdate(chr));
        chr.write(HexaPacket.message(HexaMessage.done(HexaOperation.ChangeStat.getVal())));
    }

    /** What a change costs by the nodes it really changes (collected in applied); the client's own figure only raises it. */
    static long statChangeCharge(IntFunction<HexaStat> stats, List<int[]> changes, long asked, List<int[]> applied) {
        long cost = 0;
        for (int[] change : changes) {
            HexaStat stat = stats.apply(change[0]);
            if (stat != null && statChangeDiffers(stat, change)) {
                applied.add(change);
                cost += HexaConstants.getStatChangeMeso(change[0]);
            }
        }
        return applied.isEmpty() ? 0 : Math.max(asked, cost);
    }

    static boolean statChangeDiffers(HexaStat stat, int[] change) {
        for (int i = 0; i < 3; i++) {
            int t = change[i + 1];
            if (t >= 0 && t < HexaConstants.STAT_TYPES && stat.getType(i) != t) {
                return true;
            }
        }
        return false;
    }

    /** Sol Erda Conversion: type 0 asks for the list, type 1 converts (item, Sol Erda to use) */
    public static void handleErdaConversion(Char chr, InPacket inPacket) {
        HexaErdaConversion.Type type = HexaErdaConversion.Type.getByVal(inPacket.decodeInt());
        if (type == HexaErdaConversion.Type.List) {
            chr.write(HexaPacket.erdaConversion(HexaErdaConversion.list()));
        } else if (type == HexaErdaConversion.Type.Convert) {
            int itemId = inPacket.decodeInt();
            int solErda = inPacket.decodeInt();
            int perErda = 0;
            for (int[] conversion : HexaConstants.ERDA_CONVERSIONS) {
                if (conversion[0] == itemId) {
                    perErda = conversion[1];
                }
            }
            int quantity = perErda * solErda;
            if (perErda > 0 && solErda > 0 && solErda <= getSolErda(chr) && chr.canHold(itemId, quantity)) {
                addSolErda(chr, -solErda);
                chr.addItemToInventory(itemId, quantity);
                chr.write(HexaPacket.erdaConversion(HexaErdaConversion.converted(solErda, itemId, quantity)));
            }
        }
        chr.dispose();
    }

    // ------------------------------------------------------------------------------------------------- encoding

    /** HEXA nodes of the current job: count, (core, level, enabled, disabled)..., byte, int */
    /** @return the character's nodes of its own job */
    public static List<HexaSkill> jobSkills(Char chr) {
        List<HexaSkill> skills = new ArrayList<>();
        if (chr.getId() != 0) {
            for (HexaSkill hs : chr.getHexaSkills()) {
                if (HexaCoreData.isJobCore(chr.getJob(), hs.getCoreId())) {
                    skills.add(hs);
                }
            }
        }
        return skills;
    }

    public static void encodeSkills(Char chr, OutPacket outPacket) {
        encodeSkills(jobSkills(chr), outPacket);
    }

    public static void encodeSkills(List<HexaSkill> skills, OutPacket outPacket) {
        outPacket.encodeInt(skills.size());
        for (HexaSkill hs : skills) {
            hs.encode(outPacket);
        }
        outPacket.encodeByte(0);
        outPacket.encodeInt(0);
    }

    /**
     * HEXA Stat nodes: per node its main and sub slot (core, slot, holds lines, 3 x (type, level)), then per node the
     * slot in use (272 0x1407ec950; the slot lookup 0x1405f96d0 reads the in-use list's second int)
     */
    public static void encodeStats(Char chr, OutPacket outPacket) {
        List<HexaStat> stats = chr.getId() != 0 ? chr.getHexaStats() : List.of();
        outPacket.encodeInt(stats.size());
        for (HexaStat stat : stats) {
            outPacket.encodeInt(stat.getCoreId());
            outPacket.encodeInt(stat.getCoreId());
            outPacket.encodeInt(HexaStat.MAIN_SLOT);
            outPacket.encodeInt(stat.canUse(HexaStat.MAIN_SLOT) ? 1 : 0);
            for (int i = 0; i < 3; i++) {
                outPacket.encodeInt(stat.getType(i));
                outPacket.encodeInt(stat.getLevel(i));
            }
            outPacket.encodeInt(stat.getCoreId());
            outPacket.encodeInt(HexaStat.SUB_SLOT);
            outPacket.encodeInt(stat.isSubSaved() ? 1 : 0);
            for (int i = 0; i < 3; i++) {
                outPacket.encodeInt(stat.getSubType(i));
                outPacket.encodeInt(stat.getSubLevel(i));
            }
        }
        outPacket.encodeInt(stats.size());
        for (HexaStat stat : stats) {
            outPacket.encodeInt(stat.getCoreId());
            outPacket.encodeInt(stat.getCoreId());
            outPacket.encodeInt(stat.getUsingSlot());
        }
        outPacket.encodeInt(0);
        outPacket.encodeInt(0);
    }
}
