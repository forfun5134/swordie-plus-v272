package net.swordie.ms.client.character.quest;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.handlers.executors.EventManager;
import net.swordie.ms.handlers.script.QuestHandler;
import net.swordie.ms.loaders.QuestData;
import net.swordie.ms.loaders.containerclasses.QuestInfo;
import net.swordie.ms.scripts.ScriptManagerImpl;
import net.swordie.ms.scripts.ScriptType;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.function.IntFunction;
import java.util.function.IntPredicate;
import java.util.stream.IntStream;

/**
 * House rule (2026-11-28): story quests of a long-gone GMS event, played here as ordinary story. The client hides a
 * quest whose Quest.wz dates are past from its quest list, its lightbulbs and NPC chat, so it neither offers nor
 * hands one in, and registering it (TryRegisterAutoStartQuest) doesn't help. A quest already in progress still shows.
 * So the server does both itself:
 * <ul>
 * <li>talking to a quest's start NPC starts it, and talking to its end NPC hands it in once it is done;</li>
 * <li>a lightbulb quest (autoStart) is offered once per login, on a map change or a finished quest, when no other
 * script is running; an autoComplete quest hands itself in once it is done.</li>
 * </ul>
 * Each runs the quest's own start or end script, or with none, its Quest.wz dialogue (scripts/quest/revivedQuest.py).
 * Covered: The Asura Crisis 65507-65542 (dates 2020-10-07 to 2020-11-10), less its blocked quests; 65548, the
 * repeatable Mitsuhide boss quest, is left as it is.
 */
public final class RevivedStoryQuests {

    private static final Logger log = LogManager.getLogger(RevivedStoryQuests.class);

    static final List<Integer> QUESTS = IntStream.rangeClosed(65507, 65542).boxed().toList();

    static final String DIALOGUE_SCRIPT = "revivedQuest";

    private static final long CHECK_DELAY_MS = 800, RETRY_MS = 1500;
    private static final int RETRIES = 20; // a running scene or talk: look again for half a minute

    /** lightbulb quests already offered to this login (a new login is a new Char) */
    private static final Map<Char, Set<Integer>> offered = Collections.synchronizedMap(new WeakHashMap<>());

    /** A quest to start (start) or hand in (!start). */
    record Step(int questId, boolean start) {
    }

    private RevivedStoryQuests() {
    }

    public static boolean covers(int questId) {
        return questId >= QUESTS.get(0) && questId <= QUESTS.get(QUESTS.size() - 1);
    }

    private static boolean done(Char chr, QuestManager qm, int questId) {
        Quest quest = qm.getQuestById(questId);
        return quest != null && quest.isComplete(chr) && qm.meetsCompleteRequirements(questId);
    }

    /** What talking to this NPC does: the first covered quest it hands in or starts, or null. */
    static Step npcStep(Char chr, QuestManager qm, int npc, List<Integer> quests, IntFunction<QuestInfo> info) {
        for (int q : quests) {
            QuestInfo qi = info.apply(q);
            if (qi == null || qi.isBlocked()) {
                continue;
            }
            if (qm.hasQuestInProgress(q)) {
                if (qi.getEndNpc() == npc && done(chr, qm, q)) {
                    return new Step(q, false);
                }
            } else if (qi.getStartNpc() == npc && qm.canStartQuestQuietly(q)) {
                return new Step(q, true);
            }
        }
        return null;
    }

    /**
     * What the server does by itself, or null: a lightbulb quest not offered yet, a done autoComplete quest, and,
     * because the client answers a click on a scriptless NPC itself (Princess Sakuno sends no USER_SELECT_NPC), a
     * quest whose start NPC stands in this map (once per visit) or a done one whose end NPC does.
     */
    static Step autoStep(Char chr, QuestManager qm, List<Integer> quests, IntFunction<QuestInfo> info,
                         Set<Integer> alreadyOffered, IntPredicate npcHere) {
        for (int q : quests) {
            QuestInfo qi = info.apply(q);
            if (qi == null || qi.isBlocked()) {
                continue;
            }
            if (qm.hasQuestInProgress(q)) {
                if ((qi.isAutoComplete() || npcHere.test(qi.getEndNpc())) && done(chr, qm, q)) {
                    return new Step(q, false);
                }
            } else if ((isLightbulb(qi) || npcHere.test(qi.getStartNpc())) && !alreadyOffered.contains(q)
                    && qm.canStartQuestQuietly(q)) {
                return new Step(q, true);
            }
        }
        return null;
    }

    /**
     * A quest the game offers by itself. These quests mark it with Check normalAutoStart; their autoStart sits in
     * QuestInfo, which the loader doesn't read, so isAutoStart() alone is false for every one of them.
     */
    static boolean isLightbulb(QuestInfo qi) {
        return qi.isAutoStart() || qi.isNormalAutoStart();
    }

    /** NpcHandler: true when this talk started or handed in a covered quest. */
    public static boolean onNpcTalk(Char chr, int npc) {
        QuestManager qm = chr.getQuestManager();
        if (qm == null || chr.isTalkingToNpc()) {
            return false;
        }
        Step step;
        try {
            step = npcStep(chr, qm, npc, QUESTS, QuestData::getQuestInfoById);
        } catch (Exception e) {
            log.error("RevivedStoryQuests: NPC " + npc, e);
            return false;
        }
        if (step == null) {
            return false;
        }
        run(chr, step, npc);
        return true;
    }

    /**
     * A map change: an NPC quest declined in the last map is offered again here (lightbulbs wait for the next
     * login), then the usual check.
     */
    public static void onFieldEnter(Char chr) {
        if (chr == null) {
            return;
        }
        Set<Integer> mine = offered.get(chr);
        if (mine != null) {
            mine.removeIf(q -> {
                QuestInfo qi = QuestData.getQuestInfoById(q);
                return qi == null || !isLightbulb(qi);
            });
        }
        check(chr);
    }

    /** A covered quest finished or moved on (or a map change): look for a quest to open shortly. */
    public static void check(Char chr) {
        if (chr == null || chr.getQuestManager() == null) {
            return;
        }
        EventManager.addEvent(() -> tryAuto(chr, RETRIES), CHECK_DELAY_MS);
    }

    private static void tryAuto(Char chr, int retriesLeft) {
        try {
            if (!chr.isOnline() || chr.getField() == null) {
                return;
            }
            Set<Integer> mine = offered.computeIfAbsent(chr, c -> Collections.synchronizedSet(new HashSet<>()));
            var field = chr.getField();
            IntPredicate npcHere = npc -> npc > 0 && field.getNpcs().stream().anyMatch(n -> n.getTemplateId() == npc);
            Step step = autoStep(chr, chr.getQuestManager(), QUESTS, QuestData::getQuestInfoById, mine, npcHere);
            if (step == null) {
                return;
            }
            if (busy(chr)) {
                if (retriesLeft > 0) {
                    EventManager.addEvent(() -> tryAuto(chr, retriesLeft - 1), RETRY_MS);
                }
                return;
            }
            if (step.start()) {
                mine.add(step.questId()); // a "no" waits for the next login (lightbulb) or map change (NPC quest)
            }
            QuestInfo qi = QuestData.getQuestInfoById(step.questId());
            int npc = qi == null ? 0 : step.start() ? qi.getStartNpc() : qi.getEndNpc();
            run(chr, step, npcHere.test(npc) ? npc : 0);
        } catch (Exception e) {
            log.error("RevivedStoryQuests: auto check of char " + chr.getId(), e);
        }
    }

    private static boolean busy(Char chr) {
        var sm = chr.getScriptManager();
        return chr.isTalkingToNpc() || sm == null || sm.isActive(ScriptType.Npc) || sm.isActive(ScriptType.Quest)
                || sm.isActive(ScriptType.Field) || sm.isActive(ScriptType.FirstEnterField)
                || sm.isActive(ScriptType.Portal);
    }

    private static void run(Char chr, Step step, int npc) {
        QuestInfo qi = QuestData.getQuestInfoById(step.questId());
        if (qi == null) {
            return;
        }
        String script = step.start() ? qi.getStartScript() : qi.getEndScript();
        if (script == null || script.isEmpty()) {
            script = step.questId() + (step.start() ? ScriptManagerImpl.QUEST_START_SCRIPT_END_TAG
                    : ScriptManagerImpl.QUEST_COMPLETE_SCRIPT_END_TAG);
        }
        if (chr.getScriptManager().hasScript(script, ScriptType.Quest)) {
            QuestHandler.openQuestScript(chr, qi, step.start(), npc);
        } else {
            chr.getScriptManager().startScript(step.questId(), DIALOGUE_SCRIPT, ScriptType.Quest,
                    Map.<String, Object>of("startQuest", step.start(), "resignQuest", false, "questNpc", npc));
        }
    }
}
