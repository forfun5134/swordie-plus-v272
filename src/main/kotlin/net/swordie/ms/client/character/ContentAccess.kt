package net.swordie.ms.client.character

import net.swordie.ms.enums.BossCooldown
import net.swordie.ms.ext.ServerHooks

/**
 * One rule for what a character may enter without its story quests: players go by quest, as on the official servers;
 * bots that skip the stories ([ServerHooks.skipsStories]) enter every boss and area without them. Users: boss
 * entry NPCs and the boss window (BossPrereqModule, BossUiAccess), Monster Park, Princess No, the Cernium story
 * start, and the level-up unlocks (LevelUnlockModule).
 */
object ContentAccess {

    /** @return whether every boss and area is open to this character without the story quests */
    @JvmStatic
    fun unlocksAll(chr: Char?): Boolean =
        chr != null && chr.getQuestManager() != null && ServerHooks.skipsStories(chr)

    /** @return whether a gate that asks for this quest is open: the quest is done, or the character unlocks all */
    @JvmStatic
    fun questGateOpen(chr: Char?, questId: Int): Boolean =
        questId == 0 || unlocksAll(chr) ||
            (chr != null && chr.getQuestManager() != null && chr.getQuestManager().hasQuestCompleted(questId))

    /** @return the quest this character still needs before the boss, or 0 when the boss is open */
    @JvmStatic
    fun missingBossQuest(chr: Char?, bc: BossCooldown): Int = BossPrereqModule.getMissingQuest(chr, bc)
}
