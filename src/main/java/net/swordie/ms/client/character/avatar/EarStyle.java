package net.swordie.ms.client.character.avatar;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.constants.JobConstants;

import java.util.Map;

public enum EarStyle {
    Normal,
    Elf,
    Flora,
    Flora2,
    None,
    ;

    /** Quest-ex record the client takes the local character's ears from (272.1 0x1407d2d00); it redraws on a change (0x145ff4e80). */
    public static final int RECORD = 7784;
    public static final String SWAP_KEY = "sw";

    /**
     * The record's value for these ears on this class (inverse of 272.1 0x1407f7d30): the class's own ears are 0, plain
     * ears on a class with its own are that class's value.
     */
    public static int swapValue(int job, EarStyle ear) {
        EarStyle own = defaultEar(job);
        if (own == Normal || (ear != Normal && ear != own)) {
            return ear.ordinal();
        }
        return ear == own ? 0 : own.ordinal();
    }

    /** Writes the record for these ears and sends it. */
    public static void writeRecord(Char chr, EarStyle ear) {
        Quest record = chr.getQuestManager().putExKeys(RECORD, Map.of(SWAP_KEY, String.valueOf(swapValue(chr.getJob(), ear))));
        chr.write(WvsContext.message(MessagePacket.questRecordExMessage(record)));
    }

    /** At login: saved ears that are not the class's own get their record when it is missing or differs. */
    public static void syncRecord(Char chr) {
        EarStyle ear = chr.getAvatarData().getAvatarLook().getEarStyle();
        if (ear == null || ear == defaultEar(chr.getJob())) {
            return;
        }
        Quest record = chr.getQuestManager().getQuestById(RECORD);
        String have = record == null ? null : record.getProperty(SWAP_KEY);
        if (!String.valueOf(swapValue(chr.getJob(), ear)).equals(have)) {
            writeRecord(chr, ear);
        }
    }

    /** The class's own ears (272.1 0x1407f7c30): Mercedes elf, Illium Flora, Ark, Adele and Khali High Flora. */
    public static EarStyle defaultEar(int job) {
        if (JobConstants.isMercedes(job)) {
            return Elf;
        }
        if (JobConstants.isIllium(job)) {
            return Flora;
        }
        if (JobConstants.isArk(job) || JobConstants.isAdele(job) || JobConstants.isKhali(job)) {
            return Flora2;
        }
        return Normal;
    }
}
