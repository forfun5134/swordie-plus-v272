package net.swordie.ms.client.character;

import net.swordie.ms.client.character.challenger.ChallengerWorld;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.quest.QuestNpcVisibility;
import net.swordie.ms.client.character.quest.QuietQuests;
import net.swordie.ms.enums.ChatType;
import net.swordie.ms.loaders.StringData;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Quanah World's Grandis story skip (GMS v272 notes: "Grandis area quests will be skipped and Lv. 5 Sacred Symbol
 * Coupons are given when characters reach Lv. 265, 270, 275, and 280. Carcion area story quests will be skipped when
 * characters reach Lv. 285"). Quest.wz 69529-69533 [Quanah] Cutting Edge Tech carry it: auto-started and auto-accepted
 * from the area's level in worlds 40 and 42 only (Check worldList), completed by the player in the quest window, and
 * "upon quest completion, the area story quest will be skipped". The quest and coupon of each area are the
 * quanah_quest and quanah_coupon columns of resources/data/story-skip-areas.tsv.
 */
public final class QuanahStorySkip {

    private static final Logger log = LogManager.getLogger(QuanahStorySkip.class);

    private QuanahStorySkip() {
    }

    public static boolean isQuanahWorld(Char chr) {
        return chr != null && chr.getAccount() != null && ChallengerWorld.isLeapTarget(chr.getAccount().getWorldId());
    }

    static ArcaneRiverSkipModule.Area areaOf(int questId) {
        for (ArcaneRiverSkipModule.Area area : ArcaneRiverSkipModule.GRANDIS_AREAS) {
            if (questId != 0 && area.getQuanahQuest() == questId) {
                return area;
            }
        }
        return null;
    }

    /**
     * The end script of a Cutting Edge Tech quest: gives the area's coupon, completes its story quests that are still
     * open (no rewards) and then the quest itself.
     *
     * @return whether the quest was completed
     */
    public static boolean complete(Char chr, int questId) {
        ArcaneRiverSkipModule.Area area = areaOf(questId);
        QuestManager qm = chr.getQuestManager();
        if (area == null || !isQuanahWorld(chr) || !qm.hasQuestInProgress(questId) || chr.getLevel() < area.getLevel()) {
            return false;
        }
        int coupon = area.getQuanahCoupon();
        if (coupon != 0) {
            if (!chr.canHold(coupon, 1)) {
                chr.chatMessage(ChatType.SystemNotice, "Please make a free slot in your Use inventory for the "
                        + StringData.getItemStringById(coupon) + ", then complete the quest again.");
                return false;
            }
            chr.addItemToInventory(coupon, 1);
        }
        int count = 0;
        QuietQuests.begin(chr);
        try {
            for (int q : ArcaneRiverSkipModule.getSkippable(chr, area)) {
                if (qm.hasQuestInProgress(q)) {
                    qm.removeQuest(q);
                }
                if (qm.completeQuestSilently(q)) {
                    count++;
                }
            }
        } finally {
            QuietQuests.end(chr, false);
        }
        qm.completeQuest(questId);
        QuestNpcVisibility.refresh(chr);
        QuietQuests.reloadSoon(chr);
        log.info(String.format("Char %d (%s) skipped the %s story in Quanah World (%d quests).", chr.getId(),
                chr.getName(), area.getName(), count));
        return true;
    }
}
