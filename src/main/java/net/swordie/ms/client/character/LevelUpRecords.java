package net.swordie.ms.client.character;

import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.enums.QuestStatus;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

/** The records and Honor EXP GMS v272 keeps per EXP level-up. */
final class LevelUpRecords {

    /** Started, value "0", sent at every level gained (all 538 in the 272 logs come with a level-up). */
    static final int LEVEL_RECORD = 11620;
    private static final String LEVEL_RECORD_VALUE = "0";
    /** The minute (UTC) of the last level-up, sent with its first level when the minute changed. */
    static final int LAST_TIME_RECORD = 15710;
    private static final String LAST_TIME_KEY = "lasttime=";
    private static final DateTimeFormatter LAST_TIME = DateTimeFormatter.ofPattern("yy/MM/dd/HH/mm");
    /** Honor EXP for a level reached from Lv. 50: 100 x (level / 10 + 2). */
    private static final int HONOR_FROM_LEVEL = 50;
    private static final int HONOR_PER_STEP = 100;
    private static final int HONOR_LEVELS_PER_STEP = 10;
    private static final int HONOR_BASE_STEPS = 2;

    private LevelUpRecords() {
    }

    static Quest levelRecord() {
        Quest record = new Quest(LEVEL_RECORD, QuestStatus.Started);
        record.setQrValue(LEVEL_RECORD_VALUE);
        return record;
    }

    static String lastTimeValue(LocalDateTime nowUtc) {
        return LAST_TIME_KEY + nowUtc.format(LAST_TIME);
    }

    static int honorFor(int level) {
        return level < HONOR_FROM_LEVEL ? 0 : HONOR_PER_STEP * (level / HONOR_LEVELS_PER_STEP + HONOR_BASE_STEPS);
    }

    /** Keeps the level record as a started quest and sends it. */
    static void sendLevelRecord(Char chr) {
        QuestManager qm = chr.getQuestManager();
        Quest record = qm == null ? null : qm.getQuestById(LEVEL_RECORD);
        if (record == null) {
            record = levelRecord();
            if (qm != null) {
                qm.getQuests().put(LEVEL_RECORD, record);
            }
        }
        chr.write(WvsContext.message(MessagePacket.questRecordMessage(record)));
    }

    /** The level-up minute: kept and sent only when it changed since the last level-up. */
    static void sendLastTime(Char chr) {
        QuestManager qm = chr.getQuestManager();
        if (qm == null) {
            return;
        }
        String value = lastTimeValue(LocalDateTime.now(ZoneOffset.UTC));
        Quest record = qm.getQuestById(LAST_TIME_RECORD);
        if (record != null && value.equals(record.getQRValue())) {
            return;
        }
        if (record == null) {
            record = new Quest(LAST_TIME_RECORD, QuestStatus.NotStarted);
            qm.getQuests().put(LAST_TIME_RECORD, record);
        }
        record.setQrValue(value);
        chr.write(WvsContext.message(MessagePacket.questRecordExMessage(record)));
    }

    /** Adds the level's Honor EXP and sends the total. */
    static void addHonor(Char chr) {
        int honor = honorFor(chr.getLevel());
        if (honor > 0) {
            chr.setHonorExp((long) chr.getHonorExp() + honor);
        }
        chr.write(WvsContext.characterHonorExp(chr.getHonorExp()));
    }
}
