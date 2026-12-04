package net.swordie.ms.world.auction.cash

import net.swordie.ms.client.character.items.Item
import net.swordie.ms.world.auction.AuctionEnum

/**
 * @author Sjonnie
 * Created on 1/18/2019.
 */
enum class AuctionBoostType : AuctionEnum {
    All,
    Cube,
    Scroll;

    override fun getSubByVal(`val`: Int): AuctionEnum? = null

    override fun isMatching(item: Item?): Boolean = false

    companion object {
        @JvmStatic
        fun getByVal(`val`: Int): AuctionEnum = if (`val` >= 0 && `val` < AuctionBoostType.entries.size) AuctionBoostType.entries[`val`] else All
    }
}
