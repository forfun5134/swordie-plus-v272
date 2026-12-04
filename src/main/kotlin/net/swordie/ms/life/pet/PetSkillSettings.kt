package net.swordie.ms.life.pet

import net.swordie.ms.client.character.Char
import net.swordie.ms.connection.packet.WvsContext
import net.swordie.ms.connection.packet.model.MessagePacket

/**
 * Two of the pet window's check boxes, which the client keeps in quest-ex 12334: Auto-Feed Pet (key
 * `autoEat`, on when absent) and Disable Auto Buff Skill in Town (key `preventAutoBuff`, off when absent).
 * The client reads both at map entry (272 0x1407d4400 via 0x145f198a0) and sends a change as
 * USER_CASH_PET_SKILL_SETTING_REQUEST `int tick, int flag, byte on` (272 0x145f381f0, flag 0x100 or 0x80 from
 * 0x144aee1c0). The Item Pouch box goes through USER_CASH_PET_PICK_UP_ON_OFF_REQUEST instead. GMS keeps the record
 * as `preventAutoBuff=1`.
 */
object PetSkillSettings {

    @JvmField
    val QUEST_EX: Int = 12334

    @JvmField
    val AUTO_EAT: Int = 0x100

    @JvmField
    val PREVENT_AUTO_BUFF: Int = 0x80

    /** The record key for the client's flag, or null for a flag it doesn't send here. */
    @JvmStatic
    fun key(flag: Int): String? = when (flag) {
        AUTO_EAT -> "autoEat"
        PREVENT_AUTO_BUFF -> "preventAutoBuff"
        else -> null
    }

    /** Keeps the box the player changed, so the client finds it the same after a map change or relog. */
    @JvmStatic
    fun set(chr: Char, flag: Int, on: Boolean) {
        val key = key(flag) ?: return
        val quest = chr.getQuestManager().putExKeys(QUEST_EX, mapOf<Any, Any>(key to if (on) "1" else "0"))
        chr.write(WvsContext.message(MessagePacket.questRecordExMessage(quest)))
    }
}
