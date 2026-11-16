package net.swordie.ms.client.character;

import net.swordie.ms.enums.FirstEnterRewardType;

/** Event rewards: into the inventory, or the gift box when there is no room. */
public final class EventGifts {

    private EventGifts() {
    }

    /** @param reason what the gift box shows, and the chat line names */
    public static void give(Char chr, int itemId, int count, String reason) {
        if (count <= 0) {
            return;
        }
        if (chr.canHold(itemId, count)) {
            chr.addItemToInventory(itemId, count);
            chr.chatMessage(String.format("You received a reward: %s.", reason));
            return;
        }
        chr.addFirstEnterReward(new FirstEnterReward(chr.getId(), itemId, count, FirstEnterRewardType.GameItem, reason));
        chr.checkFirstEnterReward();
        chr.chatMessage(String.format("Your inventory is full, so your reward (%s) went to your gift box.", reason));
    }
}
