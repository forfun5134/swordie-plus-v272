package net.swordie.ms.client.character;

import net.swordie.ms.ServerConstants;
import net.swordie.ms.client.character.challenger.ChallengerWorld;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.constants.FeatureValues;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.jwzlib.WzFile;
import net.swordie.ms.jwzlib.WzObject;
import net.swordie.ms.jwzlib.WzProperty;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.concurrent.ConcurrentHashMap;
import java.util.*;

/**
 * The boss window (Etc.wz/BossParty.img) only allows teleporting to a boss once its prerequisite quests
 * ("QuestDemand") are complete on the client. On a Challenger World, or with the setting
 * {@link ServerFeatures.Feature#BOSS_UI_IGNORE_QUESTS} on, the server reports those quests as completed to the client
 * only (nothing is saved), so every teleport button works.
 * <p>
 * The teleport destinations are also the only maps the boss window may warp to.
 */
public class BossUiAccess {

    /**
     * Whether the boss window's quest bypass is on for this character: a Challenger World (GMS v272 lets its characters
     * Move to Boss without the story quests), else its world's setting boss_ui_ignore_quests. The client gets the fake
     * completions with the character data (login, channel change), so a change shows for a player after that.
     */
    public static boolean isBypassOn(Char chr) {
        return isBypassOn(chr, ServerFeatures.forCharacter(chr));
    }

    /**
     * @param settings the character's world's settings: a character not attached to its account (a Champion Raid
     *                 member) gets them from its owner
     */
    public static boolean isBypassOn(Char chr, FeatureValues settings) {
        // bots that enter every boss need the client's own quest checks (boss window, lobby entry portals such as
        // Malefic Star's ymir_enterGate) to agree
        return ChallengerWorld.isChallenger(settings)
                || chr != null && settings.on(ServerFeatures.Feature.BOSS_UI_IGNORE_QUESTS)
                || ContentAccess.unlocksAll(chr);
    }

    /** The required quests the character's client was told are completed this session. */
    private static final CharState.Key<Set<Integer>> SHOWN = CharState.key();

    /** On login: the character data just carried the completions due now. */
    public static void onLogin(Char chr) {
        if (chr == null || chr.getQuestManager() == null) {
            return;
        }
        Set<Integer> shown = java.util.concurrent.ConcurrentHashMap.newKeySet();
        shown.addAll(getQuestsToShowCompleted(chr));
        chr.getSession().put(SHOWN, shown);
    }

    /**
     * On map changes: tells the client about completions that became due since login (reached a boss's level), so
     * the boss portals open without logging in again. Client only, nothing is saved.
     */
    public static void showNewlyDue(Char chr) {
        if (chr == null || chr.getQuestManager() == null) {
            return;
        }
        List<Integer> due = getQuestsToShowCompleted(chr);
        if (due.isEmpty()) {
            return;
        }
        Set<Integer> shown = chr.getSession().computeIfAbsent(SHOWN, ConcurrentHashMap::newKeySet);
        for (int questId : due) {
            if (!shown.add(questId)) {
                continue;
            }
            var fake = net.swordie.ms.loaders.QuestData.createQuestFromId(questId);
            if (fake == null) {
                continue;
            }
            fake.setStatus(net.swordie.ms.enums.QuestStatus.Completed);
            fake.setCompletedTime(net.swordie.ms.util.FileTime.currentTime());
            chr.write(net.swordie.ms.connection.packet.WvsContext.message(
                    net.swordie.ms.connection.packet.model.MessagePacket.questRecordMessage(fake)));
        }
    }

    /**
     * Whether the character is high enough for the boss that asks for this quest. Characters below it aren't sent the
     * fake completion, otherwise the client unlocks follow-up auto-start quests (e.g. 3528 after 3521) and lists them as
     * In Progress.
     */
    private static boolean levelFor(Char chr, int questId) {
        return chr == null || chr.getLevel() >= getRequiredQuests().getOrDefault(questId, 0);
    }

    /** Every map the boss window teleports to (BossParty.img enterFieldID). */
    private static Set<Integer> teleportMaps() {
        Set<Integer> maps = new HashSet<>();
        for (Map<Integer, int[]> byDifficulty : bosses().values()) {
            for (int[] entry : byDifficulty.values()) {
                maps.add(entry[0]);
            }
        }
        return maps;
    }

    public static boolean isTeleportMap(int mapId) {
        return teleportMaps().contains(mapId);
    }

    /**
     * @return the required quests to report as completed to this character's client: the ones it hasn't completed
     * and hasn't started (a quest in progress keeps its real state, so its progress still shows)
     */
    public static List<Integer> getQuestsToShowCompleted(Char chr) {
        return getQuestsToShowCompleted(chr, ServerFeatures.forCharacter(chr));
    }

    public static List<Integer> getQuestsToShowCompleted(Char chr, FeatureValues settings) {
        if (!isBypassOn(chr, settings)) {
            return Collections.emptyList();
        }
        QuestManager qm = chr.getQuestManager();
        List<Integer> res = new ArrayList<>();
        for (int questId : getRequiredQuests().keySet()) {
            if (!qm.hasQuestCompleted(questId) && !qm.hasQuestInProgress(questId) && levelFor(chr, questId)) {
                res.add(questId);
            }
        }
        return res;
    }

    /**
     * Whether the client is shown this quest as completed by the boss-window bypass (not saved in {@link QuestManager}):
     * follow-up quests the client unlocks because of it must agree.
     */
    public static boolean isShownCompleted(Char chr, int questId) {
        if (chr == null || chr.getQuestManager() == null) {
            return false;
        }
        Integer reqLevel = getRequiredQuests().get(questId);
        if (reqLevel == null || chr.getLevel() < reqLevel) {
            return false;
        }
        QuestManager qm = chr.getQuestManager();
        return !qm.hasQuestCompleted(questId) && !qm.hasQuestInProgress(questId) && isBypassOn(chr);
    }

    // ------------------------------------------------------------------------------------------------ boss list

    private static final Logger log = LogManager.getLogger(BossUiAccess.class);

    /** BossParty.img: boss (window order) -> difficulty -> {enterFieldID, levelMin} */
    private static Map<Integer, Map<Integer, int[]>> bosses;
    /** BossParty.img recordInfo/clear/mobID: every monster whose kill clears a difficulty, in id order */
    private static final Set<Integer> clearMobs = new TreeSet<>();
    /** BossParty.img QuestDemand/0: each quest the boss window asks for -> the lowest levelMin that asks for it */
    private static final Map<Integer, Integer> requiredQuests = new TreeMap<>();

    private static synchronized Map<Integer, Map<Integer, int[]>> bosses() {
        if (bosses != null) {
            return bosses;
        }
        bosses = new HashMap<>();
        try {
            WzObject<?, ?> root = new WzFile(ServerConstants.WZ_DIR + "/Etc.wz").getChild("BossParty.img");
            if (root == null) {
                log.warn("Etc.wz has no BossParty.img: the boss window's Enter button does nothing");
                return bosses;
            }
            for (WzObject<?, ?> boss : root) {
                Map<Integer, int[]> byDifficulty = new HashMap<>();
                for (WzObject<?, ?> entry : boss) {
                    int field = intOf(entry.getChild("enterFieldID"));
                    int levelMin = intOf(entry.getChild("levelMin"));
                    if (field > 0) {
                        byDifficulty.put(intOf(entry.getChild("difficulty")),
                                new int[]{field, levelMin, intOf(entry.getChildByPath("recordInfo/enter/maxCnt"))});
                    }
                    WzObject<?, ?> demand = entry.getChildByPath("QuestDemand/0");
                    if (demand != null) {
                        for (WzObject<?, ?> quest : demand) {
                            if (quest.getName().matches("\\d+")) {
                                requiredQuests.merge(Integer.parseInt(quest.getName()), levelMin, Math::min);
                            }
                        }
                    }
                    WzObject<?, ?> mobIds = entry.getChildByPath("recordInfo/clear/mobID");
                    if (mobIds != null) {
                        for (WzObject<?, ?> mob : mobIds) {
                            if (intOf(mob) > 0) {
                                clearMobs.add(intOf(mob));
                            }
                        }
                    }
                }
                if (!byDifficulty.isEmpty()) {
                    bosses.put(Integer.parseInt(boss.getName()), byDifficulty);
                }
            }
        } catch (Exception e) {
            log.error("Could not read BossParty.img", e);
        }
        return bosses;
    }

    private static int intOf(WzObject<?, ?> node) {
        return node instanceof WzProperty<?> prop ? prop.getIntValue() : 0;
    }

    /** @return each quest the boss window asks for (BossParty.img QuestDemand) and the lowest level asking for it */
    public static synchronized Map<Integer, Integer> getRequiredQuests() {
        bosses();
        return Collections.unmodifiableMap(requiredQuests);
    }

    /** @return the monsters whose kill the boss window counts as a clear (BossParty.img recordInfo), in id order */
    public static synchronized Set<Integer> getClearMobs() {
        bosses();
        return Collections.unmodifiableSet(clearMobs);
    }

    /** @return the difficulties the boss window offers for this boss with their minimum levels, in difficulty order */
    public static Map<Integer, Integer> getLevelMins(int bossOrder) {
        Map<Integer, Integer> res = new TreeMap<>();
        Map<Integer, int[]> byDifficulty = bosses().get(bossOrder);
        if (byDifficulty != null) {
            byDifficulty.forEach((difficulty, entry) -> res.put(difficulty, entry[1]));
        }
        return res;
    }

    /** @return how many entries a day the boss window gives this boss and difficulty (recordInfo/enter/maxCnt), or def when it names none */
    public static int getEnterLimit(int bossOrder, int difficulty, int def) {
        int[] entry = getEntry(bossOrder, difficulty);
        return entry == null || entry[2] <= 0 ? def : entry[2];
    }

    /** @return {enterFieldID, levelMin, daily entries (0: none named)} of the boss window's entry for this boss and difficulty, or null */
    public static int[] getEntry(int bossOrder, int difficulty) {
        Map<Integer, int[]> byDifficulty = bosses().get(bossOrder);
        return byDifficulty == null ? null : byDifficulty.get(difficulty);
    }
}
