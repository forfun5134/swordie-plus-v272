package net.swordie.ms.life.pet;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.model.MessagePacket;

import java.util.Map;

/**
 * Two of the pet window's check boxes, which the client keeps in quest-ex 12334: Auto-Feed Pet (key
 * {@code autoEat}, on when absent) and Disable Auto Buff Skill in Town (key {@code preventAutoBuff}, off when absent).
 * The client reads both at map entry (272 0x1407d4400 via 0x145f198a0) and sends a change as
 * USER_CASH_PET_SKILL_SETTING_REQUEST {@code int tick, int flag, byte on} (272 0x145f381f0, flag 0x100 or 0x80 from
 * 0x144aee1c0). The Item Pouch box goes through USER_CASH_PET_PICK_UP_ON_OFF_REQUEST instead. GMS keeps the record
 * as {@code preventAutoBuff=1}.
 */
public final class PetSkillSettings {

    public static final int QUEST_EX = 12334;
    public static final int AUTO_EAT = 0x100;
    public static final int PREVENT_AUTO_BUFF = 0x80;

    private PetSkillSettings() {
    }

    /** The record key for the client's flag, or null for a flag it doesn't send here. */
    public static String key(int flag) {
        return switch (flag) {
            case AUTO_EAT -> "autoEat";
            case PREVENT_AUTO_BUFF -> "preventAutoBuff";
            default -> null;
        };
    }

    /** Keeps the box the player changed, so the client finds it the same after a map change or relog. */
    public static void set(Char chr, int flag, boolean on) {
        String key = key(flag);
        if (key == null) {
            return;
        }
        Quest quest = chr.getQuestManager().putExKeys(QUEST_EX, Map.of(key, on ? "1" : "0"));
        chr.write(WvsContext.message(MessagePacket.questRecordExMessage(quest)));
    }
}
