package net.swordie.ms.client.character.quest;

import net.swordie.ms.ServerConstants;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.loaders.QuestData;
import net.swordie.ms.loaders.containerclasses.QuestInfo;
import org.apache.logging.log4j.LogManager;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;
import net.swordie.ms.client.character.home.HomeEpisodes;

/**
 * The quest record ids GMS v272 sends in a login's CharacterData (resources/data/gms-record-ids-272.tsv): the quest
 * ex records (F16) and the quests in progress (F9). A record this server keeps that GMS never sends stays on the
 * server and isn't put in the packet.
 */
public final class GmsRecordIds {
    private static final String FILE = "gms-record-ids-272.tsv";
    private static final Set<Integer> EX = new HashSet<>();
    private static final Set<Integer> QUEST = new HashSet<>();

    static {
        try {
            for (String line : Files.readAllLines(Path.of(ServerConstants.RESOURCES_DIR, "data", FILE),
                    StandardCharsets.UTF_8)) {
                if (line.isBlank() || line.startsWith("#")) {
                    continue;
                }
                String[] c = line.split("\t");
                (c[0].equals("ex") ? EX : QUEST).add(Integer.parseInt(c[1]));
            }
        } catch (IOException e) {
            LogManager.getLogger(GmsRecordIds.class).error("Could not read " + FILE, e);
        }
    }

    private GmsRecordIds() {
    }

    /** @return whether a quest ex record of this id is one GMS sends (an empty file lets every record through) */
    public static boolean sendsAsQuestEx(int id) {
        return EX.isEmpty() || EX.contains(id);
    }

    /**
     * @return whether a login sends this record as quest-ex: the ids GMS sends, a quest in progress holding keys
     * a script set (setQuestEx, e.g. 65980's chk=1 or 36735's dir=end), and a record that shows a hidden quest NPC
     * (QuestNpcVisibility, e.g. Rondo's 36300 key 07). The client checks a hand-in's quest-ex condition (Check.img
     * infoex) and an NPC's Npc.wz condition against this list, so without it a relog loses the hand-in or hides the
     * NPC again. It is the value the live QUEST_RECORD_EX message already sent.
     */
    public static boolean sendsAtLogin(Quest quest) {
        if (sendsAsQuestEx(quest.getQRKey())) {
            return true;
        }
        String value = quest.exMessageValue();
        if (value == null || value.isEmpty()) {
            return false;
        }
        return QuestNpcVisibility.isShowRecord(quest.getQRKey())
                || HomeEpisodes.isStepRecord(quest.getQRKey())
                || quest.getStatus() == QuestStatus.Started && value.contains("=");
    }

    /** @return whether this id is a hidden record GMS carries in the quest ex list only, not among the quests in progress */
    public static boolean isQuestExOnly(int id) {
        if (EX.isEmpty() || !EX.contains(id) || QUEST.contains(id)) {
            return false;
        }
        QuestInfo qi = QuestData.getQuestInfoById(id);
        return qi == null || qi.isHiddenInQuestLog();
    }

    /** @return whether this started record belongs in quest-ex only rather than the quests-in-progress list */
    public static boolean isQuestExOnly(Quest quest) {
        return !quest.keepsExBesideRecord() && isQuestExOnly(quest.getQRKey());
    }

    /**
     * @return whether a started quest goes among a login's quests in progress: all but the hidden quest-ex-only
     * records, and a self-start quest even when the sample logins only carried its extra data.
     */
    public static boolean sendsInProgressAtLogin(Quest quest) {
        if (quest.getStatus() != QuestStatus.Started) {
            return false;
        }
        if (!isQuestExOnly(quest)) {
            return true;
        }
        QuestInfo info = QuestData.getQuestInfoById(quest.getQRKey());
        if (info != null && info.getStartScript() != null && !info.getStartScript().isEmpty()
                && quest.getQRKey() >= HAT_MISSION_FIRST
                && quest.getQRKey() <= HAT_MISSION_LAST) {
            // the hat's missions are hidden from the quest log and the sample logins only had them done (quest ex),
            // but one in progress must reach the client as in progress, or after a relog the client offers it again
            // and the server answers "You're already on this quest" (102441)
            return true;
        }
        return info != null && info.isSelfStart();
    }

    /** Hyper Blink's World Inside the Hat: its mission quests (Quest.wz 102425-102449). */
    private static final int HAT_MISSION_FIRST = 102425;
    private static final int HAT_MISSION_LAST = 102449;
}
