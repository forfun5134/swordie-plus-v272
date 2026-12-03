package net.swordie.ms.world.events

/**
 * The player's pick for a reward that offers one: an item id the server checks against the milestone's choices. It
 * never carries stats; the server makes the item from its own data.
 *
 * @property itemId the chosen item, 0 for none
 */
@JvmRecord
data class RewardChoice(val itemId: Int) {

    /** @return whether the player picked nothing */
    fun isNone(): Boolean = itemId == 0

    companion object {
        @JvmField
        val NONE = RewardChoice(0)

        @JvmStatic
        fun of(itemId: Int): RewardChoice = RewardChoice(itemId)
    }
}
