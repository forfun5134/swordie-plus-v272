package net.swordie.ms.client.character;

import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.constants.BossConstants;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.util.Util;

/**
 * The Hard Hilla medals that read more than the kill from record 3990 (Quest.wz Check/1):
 * Phoenix of Azwan (3983) wants "NeverDie" = 1 ("without being knocked out even once"), and Light of Azwan (3985)
 * wants "clearTime" &lt;= 420 seconds. Savior of Azwan (3982) and Hilla Specialist (3984) are rows of
 * story-boss-records.tsv. The fight is an instance: its start time and the lives everyone entered with tell both.
 */
public final class HardHillaMedals {

    public static final int RECORD = 3990;
    public static final int PHOENIX_OF_AZWAN = 3983;
    public static final int LIGHT_OF_AZWAN = 3985;

    private HardHillaMedals() {
    }

    public static void onMobKilled(Mob mob) {
        if (mob.getTemplateId() != BossConstants.HILLA_HARD) {
            return;
        }
        for (Char chr : SwordieCoinRewards.creditedInField(mob)) {
            QuestManager qm = chr.getQuestManager();
            var instance = chr.getInstance();
            if (qm == null || instance == null
                    || !qm.hasQuestInProgress(PHOENIX_OF_AZWAN) && !qm.hasQuestInProgress(LIGHT_OF_AZWAN)) {
                continue;
            }
            Quest record = qm.getOrCreateQuestById(RECORD);
            if (record == null) {
                continue;
            }
            record.convertQRValueToProperties();
            boolean changed = false;
            int lives = instance.getStartDeathCount();
            if (qm.hasQuestInProgress(PHOENIX_OF_AZWAN) && lives > 0 && chr.getDeathCount() >= lives) {
                record.setProperty("NeverDie", "1");
                changed = true;
            }
            if (qm.hasQuestInProgress(LIGHT_OF_AZWAN) && instance.getStartTime() > 0) {
                long seconds = Math.max(1, (Util.getCurrentTimeLong() - instance.getStartTime()) / 1000);
                String best = record.getProperty("clearTime");
                long previous = best != null && best.matches("[0-9]{1,9}") ? Long.parseLong(best) : Long.MAX_VALUE;
                if (seconds < previous) {
                    record.setProperty("clearTime", String.valueOf(seconds));
                    changed = true;
                }
            }
            if (changed) {
                chr.write(WvsContext.message(MessagePacket.questRecordExMessage(record)));
            }
        }
    }
}
