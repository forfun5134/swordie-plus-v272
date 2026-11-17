package net.swordie.ms.client.character;

import net.swordie.ms.enums.BossCooldown;
import net.swordie.ms.ext.ServerHooks;

/**
 * One rule for what a character may enter without its story quests: players go by quest, as on the official servers;
 * bots that skip the stories ({@link ServerHooks#skipsStories}) enter every boss and area without them. Users: boss
 * entry NPCs and the boss window (BossPrereqModule, BossUiAccess), Monster Park, Princess No, the Cernium story
 * start, and the level-up unlocks (LevelUnlockModule).
 */
public final class ContentAccess {

    private ContentAccess() {
    }

    /** @return whether every boss and area is open to this character without the story quests */
    public static boolean unlocksAll(Char chr) {
        return chr != null && chr.getQuestManager() != null && ServerHooks.skipsStories(chr);
    }

    /** @return whether a gate that asks for this quest is open: the quest is done, or the character unlocks all */
    public static boolean questGateOpen(Char chr, int questId) {
        return questId == 0 || unlocksAll(chr)
                || (chr != null && chr.getQuestManager() != null && chr.getQuestManager().hasQuestCompleted(questId));
    }

    /** @return the quest this character still needs before the boss, or 0 when the boss is open */
    public static int missingBossQuest(Char chr, BossCooldown bc) {
        return BossPrereqModule.getMissingQuest(chr, bc);
    }
}
