package net.swordie.ms.client.character

import net.swordie.ms.enums.FirstEnterRewardType

/** Event rewards: into the inventory, or the gift box when there is no room. */
object EventGifts {

    /** @param reason what the gift box shows, and the chat line names */
    @JvmStatic
    fun give(chr: Char, itemId: Int, count: Int, reason: String) {
        if (count <= 0) {
            return
        }
        if (chr.canHold(itemId, count)) {
            chr.addItemToInventory(itemId, count)
            chr.chatMessage(String.format("You received a reward: %s.", reason))
            return
        }
        chr.addFirstEnterReward(FirstEnterReward(chr.id, itemId, count, FirstEnterRewardType.GameItem, reason))
        chr.checkFirstEnterReward()
        chr.chatMessage(String.format("Your inventory is full, so your reward (%s) went to your gift box.", reason))
    }
}
