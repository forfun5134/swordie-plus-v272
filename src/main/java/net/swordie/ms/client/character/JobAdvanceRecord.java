package net.swordie.ms.client.character;

import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.model.MessagePacket;

/** Quest-ex record 1073: the level each job advancement was taken at, "16100=10;16110=30;16111=60;16112=100". */
public final class JobAdvanceRecord {
    public static final int QUEST_ID = 1073;

    private JobAdvanceRecord() {
    }

    /** @return the record with this advancement added, or unchanged when the job is already in it */
    static String with(String record, int job, int level) {
        String entry = job + "=" + level;
        if (record == null || record.isEmpty()) {
            return entry;
        }
        for (String part : record.split(";")) {
            if (part.startsWith(job + "=")) {
                return record;
            }
        }
        return record + ";" + entry;
    }

    public static void add(Char chr, int job) {
        QuestManager qm = chr.getQuestManager();
        if (qm == null) {
            return;
        }
        Quest q = qm.getQuestById(QUEST_ID);
        if (q == null) {
            qm.setHiddenRecord(QUEST_ID, "");
            q = qm.getQuestById(QUEST_ID);
        }
        String before = q.getQRValue();
        String after = with(before, job, chr.getLevel());
        if (after.equals(before)) {
            return;
        }
        q.setQrValue(after);
        if (chr.getField() != null) {
            chr.write(WvsContext.message(MessagePacket.questRecordExMessage(q)));
        }
    }
}
