package net.swordie.ms.client.character;

import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.quest.requirement.QuestStartItemRequirement;
import net.swordie.ms.client.character.quest.requirement.QuestStartJobRequirement;
import net.swordie.ms.client.character.quest.requirement.QuestStartRequirement;
import net.swordie.ms.loaders.DataTable;
import net.swordie.ms.loaders.QuestData;
import net.swordie.ms.loaders.containerclasses.QuestInfo;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * Class medals: a job medal quest completes with its medal once the job and level meet its start check, as GMS does
 * at the job advancements and the story skip (Hero 2 19:52:02.379: 29900 and 29901 with 1142107 and 1142108).
 */
public final class JobMedalModule {

    private static final Logger log = LogManager.getLogger(JobMedalModule.class);

    /** A row of resources/data/job-medal-quests.tsv; story: the class's quests give the medal, the quest records it. */
    record MedalQuest(int quest, int medal, int level, boolean story, Set<Integer> jobs) {
    }

    private static final Supplier<List<MedalQuest>> QUESTS = DataTable.cached("job-medal-quests",
            t -> t.rows().stream().map(r -> new MedalQuest(r.i("quest"), r.i("medal"), r.i("level"),
                    r.i("story") != 0, Arrays.stream(r.str("jobs").split(",")).map(String::trim)
                    .filter(s -> !s.isEmpty()).map(Integer::parseInt).collect(Collectors.toUnmodifiableSet())))
                    .toList());

    private JobMedalModule() {
    }

    /** @return whether the quest is one of the job medal quests */
    public static boolean isJobMedalQuest(int questId) {
        return QUESTS.get().stream().anyMatch(q -> q.quest() == questId);
    }

    /** The table's part of the start check: the job, the level, and the medal in hand when the story gives it. */
    static boolean mayStart(Char chr, MedalQuest q) {
        return q.jobs().contains((int) chr.getJob()) && chr.getLevel() >= q.level()
                && (!q.story() || chr.hasItem(q.medal()));
    }

    /** Called by the story skip, a level up and the medal quest script. @return the quests completed now */
    public static int check(Char chr) {
        QuestManager qm = chr.getQuestManager();
        if (qm == null) {
            return 0;
        }
        int done = 0;
        for (MedalQuest q : QUESTS.get()) {
            if (!mayStart(chr, q) || qm.hasQuestCompleted(q.quest())) {
                continue;
            }
            QuestInfo qi = QuestData.getQuestInfoById(q.quest());
            if (qi == null || !meetsStart(chr, qi)) {
                continue;
            }
            boolean held = chr.hasItem(q.medal());
            if (!held && !chr.canHold(q.medal(), 1)) {
                continue;
            }
            try {
                if (!held) {
                    chr.addItemToInventory(q.medal(), 1);
                }
                qm.completeQuest(q.quest(), false);
                done++;
            } catch (Exception e) {
                log.error("Could not give the job medal " + q.medal() + " (quest " + q.quest() + ") to "
                        + chr.getName(), e);
            }
        }
        return done;
    }

    /**
     * Check 0 with its job list always applied. A medal listed there without a count is the reward; one with a count
     * comes from the class's story, and the quest only completes once the character has it.
     */
    static boolean meetsStart(Char chr, QuestInfo qi) {
        boolean hasJobList = false;
        for (QuestStartRequirement req : qi.getQuestStartRequirements()) {
            if (req instanceof QuestStartItemRequirement item && item.getId() == qi.getMedalItemId()
                    && item.getQuantity() <= 0) {
                continue;
            }
            if (req instanceof QuestStartJobRequirement) {
                hasJobList = true;
            }
            if (!req.hasRequirements(chr)) {
                return false;
            }
        }
        return hasJobList;
    }
}
